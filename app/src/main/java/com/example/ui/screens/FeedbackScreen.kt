package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.db.FeedbackQueueEntity
import com.example.data.remote.RemoteSyncState
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FeedbackScreen(
    isBugReport: Boolean,
    syncState: RemoteSyncState,
    queueItems: List<FeedbackQueueEntity>,
    onSubmit: (FeedbackQueueEntity, (Boolean, String) -> Unit) -> Unit,
    onRetryPending: ((Int) -> Unit) -> Unit,
    onDeleteLocal: (Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var isAnonymous by remember { mutableStateOf(false) }
    var includeDeviceInfo by remember { mutableStateOf(isBugReport) }
    var consentChecked by remember { mutableStateOf(false) }
    var selectedScreenshotName by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (records only filename metadata unless user explicitly shares externally)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedScreenshotName = uri.lastPathSegment?.take(80) ?: "screenshot_selected"
        }
    }

    val title = stringResource(if (isBugReport) R.string.bug_report_title else R.string.ask_question_title)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("feedback_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            GlassBadge(
                if (syncState.isOnline) "ONLINE" else "OFFLINE QUEUE",
                if (syncState.isOnline) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
            )
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                if (isBugReport) "Help us fix issues by describing what happened. Reports are queued locally if you are offline."
                else "Ask a question about CalcX Pro features, privacy, or troubleshooting.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = subject,
                onValueChange = { if (it.length <= 120) subject = it },
                label = { Text("Subject (${subject.length}/120)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("feedback_subject")
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = message,
                onValueChange = { if (it.length <= 2000) message = it },
                label = { Text(if (isBugReport) "Bug description" else "Your question") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth().testTag("feedback_message")
            )

            if (isBugReport) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = steps,
                    onValueChange = { if (it.length <= 1500) steps = it },
                    label = { Text("Steps to reproduce (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("feedback_steps")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Image, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (selectedScreenshotName.isBlank()) "Reference Screenshot (Optional)"
                        else "Attached ref: $selectedScreenshotName"
                    )
                }
                Text(
                    "Note: Private images are never uploaded silently. Only the screenshot reference note is attached.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Checkbox(checked = isAnonymous, onCheckedChange = { isAnonymous = it })
                Text("Submit anonymously (omit email)", style = MaterialTheme.typography.bodyMedium)
            }

            if (!isAnonymous) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { if (it.length <= 160) email = it },
                    label = { Text("Contact email (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Checkbox(checked = includeDeviceInfo, onCheckedChange = { includeDeviceInfo = it })
                Text("Include app version, Android version & device model", style = MaterialTheme.typography.bodyMedium)
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Checkbox(
                    checked = consentChecked,
                    onCheckedChange = { consentChecked = it },
                    modifier = Modifier.testTag("feedback_consent")
                )
                Text(
                    "I consent to submitting only the text entered above. File Vault contents are never included.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            statusText?.let { msg ->
                Spacer(Modifier.height(8.dp))
                Text(
                    msg,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    if (!consentChecked) {
                        isError = true
                        statusText = "Please confirm consent before submitting."
                        return@Button
                    }
                    isSubmitting = true
                    statusText = null
                    val entity = FeedbackQueueEntity(
                        type = if (isBugReport) "BUG_REPORT" else "QUESTION",
                        subject = subject,
                        message = message,
                        stepsToReproduce = steps,
                        contactEmail = email,
                        isAnonymous = isAnonymous,
                        includeDeviceInfo = includeDeviceInfo,
                        appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        androidVersion = if (includeDeviceInfo) "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})" else "",
                        deviceModel = if (includeDeviceInfo) "${Build.MANUFACTURER} ${Build.MODEL}" else "",
                        screenshotNote = selectedScreenshotName
                    )
                    onSubmit(entity) { ok, msg ->
                        isSubmitting = false
                        isError = !ok
                        statusText = msg
                        if (ok) {
                            subject = ""
                            message = ""
                            steps = ""
                            selectedScreenshotName = ""
                        }
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_feedback_submit")
            ) {
                Icon(Icons.Rounded.Send, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_submit))
            }
        }

        if (queueItems.isNotEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Submission History (${queueItems.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val pendingCount = queueItems.count { it.syncStatus == "PENDING" }
                    if (pendingCount > 0) {
                        TextButton(onClick = {
                            onRetryPending { synced ->
                                isError = false
                                statusText = if (synced > 0) "Synced $synced pending item(s)." else "Still offline or nothing synced."
                            }
                        }) {
                            Text("Sync ($pendingCount)")
                        }
                    }
                }
                val fmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
                queueItems.take(8).forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.subject, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${item.type.replace("_", " ")} • ${fmt.format(Date(item.createdAt))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        GlassBadge(
                            text = item.syncStatus,
                            color = if (item.syncStatus == "SENT") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                        )
                        IconButton(onClick = { onDeleteLocal(item.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
