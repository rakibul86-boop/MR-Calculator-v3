package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.db.FeedbackQueueDao
import com.example.data.db.FeedbackQueueEntity
import com.example.data.prefs.PreferencesRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class FeedbackRepository(
    private val context: Context,
    private val db: FirebaseFirestore,
    private val queueDao: FeedbackQueueDao,
    private val prefsRepo: PreferencesRepository
) {
    constructor(
        context: Context,
        queueDao: FeedbackQueueDao,
        prefsRepo: PreferencesRepository
    ) : this(
        context.applicationContext,
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        queueDao,
        prefsRepo
    )

    private val auth get() = Firebase.auth

    val localQueue: Flow<List<FeedbackQueueEntity>> = queueDao.getAllFeedback()

    suspend fun submitFeedback(
        item: FeedbackQueueEntity,
        isOnline: Boolean
    ): Result<String> {
        val prefs = prefsRepo.preferences.first()
        val nowMs = System.currentTimeMillis()
        if (!RemoteConfigParser.canSubmitFeedback(prefs.lastFeedbackSubmitMs, nowMs)) {
            val waitSecs = ((RemoteConfigParser.FEEDBACK_COOLDOWN_MS - (nowMs - prefs.lastFeedbackSubmitMs)) / 1000L).coerceAtLeast(1)
            return Result.failure(IllegalStateException("Please wait ${waitSecs}s before submitting again."))
        }

        val cleanSubject = item.subject.trim().take(120)
        val cleanMsg = item.message.trim().take(2000)
        if (cleanSubject.length < 3) {
            return Result.failure(IllegalArgumentException("Subject must be at least 3 characters."))
        }
        if (cleanMsg.length < 8) {
            return Result.failure(IllegalArgumentException("Message must be at least 8 characters."))
        }

        val sanitizedItem = item.copy(
            subject = cleanSubject,
            message = cleanMsg,
            stepsToReproduce = item.stepsToReproduce.trim().take(1500),
            contactEmail = if (item.isAnonymous) "" else item.contactEmail.trim().take(160),
            appVersion = item.appVersion.trim().take(40),
            androidVersion = if (item.includeDeviceInfo) item.androidVersion.trim().take(40) else "",
            deviceModel = if (item.includeDeviceInfo) item.deviceModel.trim().take(80) else "",
            screenshotNote = item.screenshotNote.trim().take(240),
            syncStatus = "PENDING"
        )

        val localId = queueDao.insert(sanitizedItem)
        prefsRepo.recordFeedbackSubmittedAt(nowMs)

        if (!isOnline) {
            return Result.success("Saved offline. It will sync automatically when you reconnect.")
        }

        return pushToFirestore(sanitizedItem.copy(id = localId))
            .map { "Thank you! Your submission has been received." }
            .recover {
                "Saved to offline queue. We will retry when a connection is available."
            }
    }

    suspend fun syncPendingQueue(): Int {
        val pending = queueDao.getPendingFeedback()
        var synced = 0
        for (item in pending) {
            val res = pushToFirestore(item)
            if (res.isSuccess) synced++
        }
        return synced
    }

    private suspend fun pushToFirestore(item: FeedbackQueueEntity): Result<String> {
        val docId = "fb_${System.currentTimeMillis()}_${item.id}"
        val path = "feedback_submissions/$docId"
        return try {
            val payload = mapOf(
                "type" to if (item.type == "BUG_REPORT") "BUG_REPORT" else "QUESTION",
                "subject" to item.subject.trim().take(120),
                "message" to item.message.trim().take(2000),
                "stepsToReproduce" to item.stepsToReproduce.trim().take(1500),
                "contactEmail" to item.contactEmail.trim().take(160),
                "isAnonymous" to item.isAnonymous,
                "appVersion" to item.appVersion.trim().take(40),
                "androidVersion" to item.androidVersion.trim().take(40),
                "deviceModel" to item.deviceModel.trim().take(80),
                "screenshotNote" to item.screenshotNote.trim().take(240),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("feedback_submissions").document(docId).set(payload).await()
            queueDao.updateStatus(item.id, "SENT", docId)
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchCloudFeedbackForAdmin(): Result<List<CloudFeedbackItem>> {
        return try {
            auth.currentUser ?: error("Admin authentication required.")
            val snap = db.collection("feedback_submissions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .await()
            val items = snap.toObjects(
                CloudFeedbackItem::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "feedback_submissions")
            Result.failure(e)
        }
    }

    suspend fun deleteLocalFeedback(id: Long) = queueDao.deleteById(id)
}

object UpdateChecker {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun fetchLatestGitHubRelease(
        githubRepoUrl: String,
        explicitApiUrl: String
    ): Result<GitHubReleaseInfo> = withContext(Dispatchers.IO) {
        val apiUrl = RemoteConfigParser.sanitizeHttpsUrl(explicitApiUrl)
            .ifBlank { RemoteConfigParser.deriveGitHubLatestReleaseApiUrl(githubRepoUrl) }
        if (apiUrl.isBlank()) {
            return@withContext Result.failure(IllegalStateException("No GitHub repository or update API URL configured by admin."))
        }
        try {
            val req = Request.Builder()
                .url(apiUrl)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "CalcX-Pro-Android-Updater/3.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Release server returned HTTP ${resp.code}"))
                }
                val body = resp.body?.string().orEmpty()
                val parsed = RemoteConfigParser.parseGitHubReleaseJson(body)
                    ?: return@withContext Result.failure(IllegalStateException("Invalid release JSON received"))
                Result.success(parsed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchRawJson(
        githubRepoUrl: String,
        explicitApiUrl: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiUrl = RemoteConfigParser.sanitizeHttpsUrl(explicitApiUrl)
            .ifBlank { RemoteConfigParser.deriveGitHubLatestReleaseApiUrl(githubRepoUrl) }
        if (apiUrl.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Update endpoint not configured."))
        }
        try {
            val req = Request.Builder()
                .url(apiUrl)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "CalcX-Pro-Android-Updater/3.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                }
                Result.success(resp.body?.string().orEmpty())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
