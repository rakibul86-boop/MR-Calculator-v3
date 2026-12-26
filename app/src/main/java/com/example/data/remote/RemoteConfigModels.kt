package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.OpenSourceLibrary
import com.example.data.prefs.AppMetadataConfig
import com.example.data.prefs.FeatureFlagsConfig
import com.example.data.prefs.PolicyConfig
import com.example.data.prefs.ThemeMode
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

@Keep
@IgnoreExtraProperties
data class RemoteAppConfigPayload(
    val configVersion: Int = 1,
    val displayAppName: String = "MR Calculator",
    val appDescription: String = "",
    val developerName: String = "MR Calculator Team",
    val developerInfo: String = "",
    val contactEmail: String = "support@mrcalculator.app",
    val websiteUrl: String = "",
    val aboutContent: String = "",
    val supportInfo: String = "",
    val copyrightText: String = "",
    val brandingTagline: String = "",
    val latestVersionName: String = "2.0",
    val latestVersionCode: Int = 2,
    val minSupportedVersion: String = "1.0",
    val releaseDate: String = "December 2026",
    val releaseNotes: String = "",
    val privacyPolicyVersion: String = "2.0",
    val privacyPolicyUpdated: String = "December 25, 2026",
    val privacyPolicyIntro: String = "",
    val privacyDataNote: String = "",
    val termsSummary: String = "",
    val announcementTitle: String = "",
    val announcementMessage: String = "",
    val announcementActive: Boolean = false,
    val maintenanceMode: Boolean = false,
    val maintenanceTitle: String = "Scheduled Maintenance",
    val maintenanceMessage: String = "",
    val defaultThemeMode: String = "LIGHT",
    val scientificEnabled: Boolean = true,
    val converterEnabled: Boolean = true,
    val toolsEnabled: Boolean = true,
    val historyEnabled: Boolean = true,
    val vaultEnabled: Boolean = true,
    val liquidGlassControlEnabled: Boolean = true,
    val themeOptionsEnabled: Boolean = true,
    val updatedBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    // V3 optional HTTPS links & release metadata
    val sourceCodeUrl: String = "",
    val githubRepoUrl: String = "",
    val githubReleasesUrl: String = "",
    val telegramSupportUrl: String = "",
    val telegramChannelUrl: String = "",
    val whatsappChannelUrl: String = "",
    val youtubeUrl: String = "",
    val bugReportUrl: String = "",
    val askQuestionUrl: String = "",
    val privacyPolicyUrl: String = "",
    val universalApkUrl: String = "",
    val arm64ApkUrl: String = "",
    val arm32ApkUrl: String = "",
    val x86_64ApkUrl: String = "",
    val x86ApkUrl: String = "",
    val sourceZipUrl: String = "",
    val releaseSha256: String = "",
    val releaseFileSize: String = "",
    val updateApiUrl: String = ""
)

data class ReleaseAssetInfo(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val contentType: String
)

data class GitHubReleaseInfo(
    val tagName: String,
    val releaseName: String,
    val body: String,
    val publishedAt: String,
    val htmlUrl: String,
    val sourceZipUrl: String,
    val assets: List<ReleaseAssetInfo>
)

@Keep
@IgnoreExtraProperties
data class CloudFeedbackItem(
    @DocumentId val id: String = "",
    val type: String = "QUESTION",
    val subject: String = "",
    val message: String = "",
    val stepsToReproduce: String = "",
    val contactEmail: String = "",
    val isAnonymous: Boolean = false,
    val appVersion: String = "",
    val androidVersion: String = "",
    val deviceModel: String = "",
    val screenshotNote: String = "",
    val status: String = "OPEN",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudActivityLogItem(
    @DocumentId val id: String = "",
    val action: String = "",
    val detail: String = "",
    val actorEmail: String = "",
    val actorUid: String = "",
    val source: String = "WEB_ADMIN",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudConfigHistoryItem(
    @DocumentId val id: String = "",
    val versionNumber: Long = 0L,
    val changeSummary: String = "",
    val actorEmail: String = "",
    val createdAt: Timestamp? = null
)

data class RemoteSyncState(
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    val hasCachedRemoteConfig: Boolean = false,
    val configVersion: Int = 0,
    val lastSyncTimestampMs: Long = 0L,
    val statusLabel: String = "Offline (Cached)",
    val lastError: String? = null
)

/**
 * Pure-Kotlin validation and parsing helpers so remote config parsing & safety checks
 * are fully unit-testable on the JVM without requiring Android framework classes.
 */
object RemoteConfigParser {
    const val AUTHORIZED_ADMIN_EMAIL = "rakibul866988747@gmail.com"

    fun sanitizeHttpsUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            val uri = URI(trimmed)
            if (uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) trimmed else ""
        }.getOrDefault("")
    }

    fun parseThemeModeOrDefault(raw: String, fallback: ThemeMode = ThemeMode.LIGHT): ThemeMode {
        return ThemeMode.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: fallback
    }

    fun shouldApplyRemoteVersion(cachedVersion: Int, incomingVersion: Int): Boolean {
        return incomingVersion >= 1 && incomingVersion >= cachedVersion
    }

    fun parseFromMap(data: Map<String, Any?>, fallbackMeta: AppMetadataConfig, fallbackPolicy: PolicyConfig, fallbackFlags: FeatureFlagsConfig): Triple<RemoteAppConfigPayload, AppMetadataConfig, Pair<PolicyConfig, FeatureFlagsConfig>> {
        fun str(key: String, default: String, maxLen: Int): String =
            (data[key] as? String)?.trim()?.take(maxLen) ?: default

        fun bool(key: String, default: Boolean): Boolean =
            (data[key] as? Boolean) ?: default

        fun numInt(key: String, default: Int, minVal: Int = 1): Int =
            ((data[key] as? Number)?.toInt() ?: default).coerceAtLeast(minVal)

        val payload = RemoteAppConfigPayload(
            configVersion = numInt("configVersion", 1, 1),
            displayAppName = str("displayAppName", fallbackMeta.displayAppName, 60).ifBlank { "MR Calculator" },
            appDescription = str("appDescription", fallbackMeta.appDescription, 1000),
            developerName = str("developerName", fallbackMeta.developerName, 120),
            developerInfo = str("developerInfo", fallbackMeta.developerInfo, 500),
            contactEmail = str("contactEmail", fallbackMeta.contactEmail, 160),
            websiteUrl = sanitizeHttpsUrl(str("websiteUrl", fallbackMeta.officialWebsite, 300)),
            aboutContent = str("aboutContent", fallbackMeta.aboutContent, 2000),
            supportInfo = str("supportInfo", fallbackMeta.supportInfo, 500),
            copyrightText = str("copyrightText", fallbackMeta.copyrightText, 200),
            brandingTagline = str("brandingTagline", fallbackMeta.brandingTagline, 120),
            latestVersionName = str("latestVersionName", fallbackMeta.latestVersionName, 40),
            latestVersionCode = numInt("latestVersionCode", fallbackMeta.latestVersionCode, 1),
            minSupportedVersion = str("minSupportedVersion", fallbackMeta.minSupportedVersion, 40),
            releaseDate = str("releaseDate", fallbackMeta.releaseDate, 60),
            releaseNotes = str("releaseNotes", fallbackMeta.releaseNotes, 4000),
            privacyPolicyVersion = str("privacyPolicyVersion", fallbackPolicy.policyVersion, 30),
            privacyPolicyUpdated = str("privacyPolicyUpdated", fallbackPolicy.lastUpdatedDate, 60),
            privacyPolicyIntro = str("privacyPolicyIntro", fallbackPolicy.policyIntro, 1500),
            privacyDataNote = str("privacyDataNote", fallbackPolicy.dataCollectedNote, 2000),
            termsSummary = str("termsSummary", fallbackPolicy.termsSummary, 4000),
            announcementTitle = str("announcementTitle", fallbackMeta.announcementTitle, 120),
            announcementMessage = str("announcementMessage", fallbackMeta.updateAnnouncement, 1000),
            announcementActive = bool("announcementActive", fallbackMeta.announcementActive),
            maintenanceMode = bool("maintenanceMode", fallbackMeta.maintenanceMode),
            maintenanceTitle = str("maintenanceTitle", fallbackMeta.maintenanceTitle, 120).ifBlank { "Scheduled Maintenance" },
            maintenanceMessage = str("maintenanceMessage", fallbackMeta.maintenanceMessage, 1000),
            defaultThemeMode = parseThemeModeOrDefault(str("defaultThemeMode", "LIGHT", 12)).name,
            scientificEnabled = bool("scientificEnabled", fallbackFlags.scientificEnabled),
            converterEnabled = bool("converterEnabled", fallbackFlags.converterEnabled),
            toolsEnabled = bool("toolsEnabled", fallbackFlags.toolsEnabled),
            historyEnabled = bool("historyEnabled", fallbackFlags.historyEnabled),
            vaultEnabled = bool("vaultEnabled", fallbackFlags.vaultEnabled),
            liquidGlassControlEnabled = bool("liquidGlassControlEnabled", fallbackFlags.liquidGlassControlEnabled),
            themeOptionsEnabled = bool("themeOptionsEnabled", fallbackFlags.themeOptionsEnabled),
            updatedBy = str("updatedBy", "", 160),
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp,
            sourceCodeUrl = sanitizeHttpsUrl(str("sourceCodeUrl", fallbackMeta.sourceCodeUrl, 400)),
            githubRepoUrl = sanitizeHttpsUrl(str("githubRepoUrl", fallbackMeta.githubRepoUrl, 400)),
            githubReleasesUrl = sanitizeHttpsUrl(str("githubReleasesUrl", fallbackMeta.githubReleasesUrl, 400)),
            telegramSupportUrl = sanitizeHttpsUrl(str("telegramSupportUrl", fallbackMeta.telegramSupportUrl, 400)),
            telegramChannelUrl = sanitizeHttpsUrl(str("telegramChannelUrl", fallbackMeta.telegramChannelUrl, 400)),
            whatsappChannelUrl = sanitizeHttpsUrl(str("whatsappChannelUrl", fallbackMeta.whatsappChannelUrl, 400)),
            youtubeUrl = sanitizeHttpsUrl(str("youtubeUrl", fallbackMeta.youtubeUrl, 400)),
            bugReportUrl = sanitizeHttpsUrl(str("bugReportUrl", fallbackMeta.bugReportUrl, 400)),
            askQuestionUrl = sanitizeHttpsUrl(str("askQuestionUrl", fallbackMeta.askQuestionUrl, 400)),
            privacyPolicyUrl = sanitizeHttpsUrl(str("privacyPolicyUrl", fallbackMeta.privacyPolicyUrl, 400)),
            universalApkUrl = sanitizeHttpsUrl(str("universalApkUrl", fallbackMeta.universalApkUrl, 400)),
            arm64ApkUrl = sanitizeHttpsUrl(str("arm64ApkUrl", fallbackMeta.arm64ApkUrl, 400)),
            arm32ApkUrl = sanitizeHttpsUrl(str("arm32ApkUrl", fallbackMeta.arm32ApkUrl, 400)),
            x86_64ApkUrl = sanitizeHttpsUrl(str("x86_64ApkUrl", fallbackMeta.x86_64ApkUrl, 400)),
            x86ApkUrl = sanitizeHttpsUrl(str("x86ApkUrl", fallbackMeta.x86ApkUrl, 400)),
            sourceZipUrl = sanitizeHttpsUrl(str("sourceZipUrl", fallbackMeta.sourceZipUrl, 400)),
            releaseSha256 = str("releaseSha256", fallbackMeta.releaseSha256, 128),
            releaseFileSize = str("releaseFileSize", fallbackMeta.releaseFileSize, 40),
            updateApiUrl = sanitizeHttpsUrl(str("updateApiUrl", fallbackMeta.updateApiUrl, 400))
        )

        val meta = fallbackMeta.copy(
            displayAppName = payload.displayAppName,
            brandingTagline = payload.brandingTagline,
            aboutContent = payload.aboutContent,
            developerName = payload.developerName,
            developerInfo = payload.developerInfo,
            appDescription = payload.appDescription,
            contactEmail = payload.contactEmail,
            officialWebsite = payload.websiteUrl,
            copyrightText = payload.copyrightText,
            supportInfo = payload.supportInfo,
            releaseDate = payload.releaseDate,
            releaseNotes = payload.releaseNotes,
            latestVersionName = payload.latestVersionName,
            latestVersionCode = payload.latestVersionCode,
            minSupportedVersion = payload.minSupportedVersion,
            announcementTitle = payload.announcementTitle,
            updateAnnouncement = payload.announcementMessage,
            announcementActive = payload.announcementActive,
            maintenanceMode = payload.maintenanceMode,
            maintenanceTitle = payload.maintenanceTitle,
            maintenanceMessage = payload.maintenanceMessage,
            sourceCodeUrl = payload.sourceCodeUrl,
            githubRepoUrl = payload.githubRepoUrl,
            githubReleasesUrl = payload.githubReleasesUrl,
            telegramSupportUrl = payload.telegramSupportUrl,
            telegramChannelUrl = payload.telegramChannelUrl,
            whatsappChannelUrl = payload.whatsappChannelUrl,
            youtubeUrl = payload.youtubeUrl,
            bugReportUrl = payload.bugReportUrl,
            askQuestionUrl = payload.askQuestionUrl,
            privacyPolicyUrl = payload.privacyPolicyUrl,
            universalApkUrl = payload.universalApkUrl,
            arm64ApkUrl = payload.arm64ApkUrl,
            arm32ApkUrl = payload.arm32ApkUrl,
            x86_64ApkUrl = payload.x86_64ApkUrl,
            x86ApkUrl = payload.x86ApkUrl,
            sourceZipUrl = payload.sourceZipUrl,
            releaseSha256 = payload.releaseSha256,
            releaseFileSize = payload.releaseFileSize,
            updateApiUrl = payload.updateApiUrl
        )

        val policy = fallbackPolicy.copy(
            policyVersion = payload.privacyPolicyVersion,
            lastUpdatedDate = payload.privacyPolicyUpdated,
            policyIntro = payload.privacyPolicyIntro,
            dataCollectedNote = payload.privacyDataNote,
            termsSummary = payload.termsSummary
        )

        val flags = fallbackFlags.copy(
            scientificEnabled = payload.scientificEnabled,
            converterEnabled = payload.converterEnabled,
            toolsEnabled = payload.toolsEnabled,
            historyEnabled = payload.historyEnabled,
            vaultEnabled = payload.vaultEnabled,
            liquidGlassControlEnabled = payload.liquidGlassControlEnabled,
            themeOptionsEnabled = payload.themeOptionsEnabled
        )

        return Triple(payload, meta, policy to flags)
    }

    fun encodeLicensesJson(libs: List<OpenSourceLibrary>): String {
        val arr = JSONArray()
        libs.forEach { lib ->
            arr.put(
                JSONObject().apply {
                    put("name", lib.name)
                    put("version", lib.version)
                    put("organization", lib.organization)
                    put("licenseType", lib.licenseType)
                    put("copyrightNotice", lib.copyrightNotice)
                    put("licenseText", lib.licenseText)
                    put("licenseUrl", sanitizeHttpsUrl(lib.licenseUrl))
                }
            )
        }
        return arr.toString()
    }

    fun decodeLicensesJson(rawJson: String): List<OpenSourceLibrary> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").trim()
                    if (name.isEmpty()) continue
                    add(
                        OpenSourceLibrary(
                            name = name,
                            version = o.optString("version", ""),
                            organization = o.optString("organization", ""),
                            licenseType = o.optString("licenseType", ""),
                            copyrightNotice = o.optString("copyrightNotice", ""),
                            licenseText = o.optString("licenseText", ""),
                            licenseUrl = sanitizeHttpsUrl(o.optString("licenseUrl", ""))
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /** Derives GitHub latest release API endpoint from a configured repo URL (HTTPS only). */
    fun deriveGitHubLatestReleaseApiUrl(githubRepoUrl: String): String {
        val safe = sanitizeHttpsUrl(githubRepoUrl)
        if (safe.isEmpty()) return ""
        return runCatching {
            val uri = URI(safe)
            if (!uri.host.equals("github.com", ignoreCase = true)) return ""
            val segments = uri.path.trim('/').split('/').filter { it.isNotBlank() }
            if (segments.size < 2) return ""
            val owner = segments[0]
            val repo = segments[1].removeSuffix(".git")
            "https://api.github.com/repos/$owner/$repo/releases/latest"
        }.getOrDefault("")
    }

    fun parseGitHubReleaseJson(rawJson: String): GitHubReleaseInfo? {
        if (rawJson.isBlank()) return null
        return runCatching {
            val obj = JSONObject(rawJson)
            val tag = obj.optString("tag_name").trim()
            if (tag.isEmpty()) return null
            val assetsArr = obj.optJSONArray("assets") ?: JSONArray()
            val assets = buildList {
                for (i in 0 until assetsArr.length()) {
                    val a = assetsArr.optJSONObject(i) ?: continue
                    val name = a.optString("name").trim()
                    val url = sanitizeHttpsUrl(a.optString("browser_download_url"))
                    if (name.isNotEmpty() && url.isNotEmpty()) {
                        add(
                            ReleaseAssetInfo(
                                name = name,
                                downloadUrl = url,
                                sizeBytes = a.optLong("size", 0L),
                                contentType = a.optString("content_type", "")
                            )
                        )
                    }
                }
            }
            GitHubReleaseInfo(
                tagName = tag,
                releaseName = obj.optString("name", tag).trim().ifBlank { tag },
                body = obj.optString("body", "").take(4000),
                publishedAt = obj.optString("published_at", "").take(40),
                htmlUrl = sanitizeHttpsUrl(obj.optString("html_url")),
                sourceZipUrl = sanitizeHttpsUrl(obj.optString("zipball_url")),
                assets = assets
            )
        }.getOrNull()
    }

    fun extractNumericVersion(tagOrName: String): List<Int> {
        val cleaned = tagOrName.trim().removePrefix("v").removePrefix("V")
        return cleaned.split('.', '-', '_').mapNotNull { part ->
            part.takeWhile { it.isDigit() }.toIntOrNull()
        }
    }

    fun isNewerVersion(currentVersion: String, candidateVersion: String): Boolean {
        val cur = extractNumericVersion(currentVersion)
        val cand = extractNumericVersion(candidateVersion)
        if (cand.isEmpty()) return false
        val maxLen = maxOf(cur.size, cand.size)
        for (i in 0 until maxLen) {
            val c = cur.getOrElse(i) { 0 }
            val k = cand.getOrElse(i) { 0 }
            if (k != c) return k > c
        }
        return false
    }

    const val FEEDBACK_COOLDOWN_MS = 30_000L
    fun canSubmitFeedback(lastSubmitMs: Long, nowMs: Long): Boolean =
        lastSubmitMs <= 0L || (nowMs - lastSubmitMs) >= FEEDBACK_COOLDOWN_MS
}
