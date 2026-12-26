package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.prefs.UserPreferences
import com.example.data.remote.RemoteSyncState
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.formatLastSyncTimestamp
import com.example.util.ExternalLinkHelper
import com.example.util.LinkOpenResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PrivacyPolicyScreen(
    prefs: UserPreferences,
    syncState: RemoteSyncState,
    onAcceptPolicy: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val p = prefs.policy
    val acceptedCurrent = p.acceptedVersion == p.policyVersion
    var showTerms by remember { mutableStateOf(false) }
    var linkNotice by remember { mutableStateOf<String?>(null) }

    if (showTerms) {
        AlertDialog(
            onDismissRequest = { showTerms = false },
            title = { Text(stringResource(R.string.btn_terms)) },
            text = { Text(p.termsSummary, modifier = Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton({ showTerms = false }) { Text(stringResource(R.string.action_close)) } }
        )
    }

    linkNotice?.let { msg ->
        AlertDialog(
            onDismissRequest = { linkNotice = null },
            title = { Text(stringResource(R.string.nav_privacy)) },
            text = { Text(msg) },
            confirmButton = { TextButton({ linkNotice = null }) { Text(stringResource(R.string.action_ok)) } }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(stringResource(R.string.nav_privacy), style = MaterialTheme.typography.headlineMedium)
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                GlassBadge("Policy v${p.policyVersion}", MaterialTheme.colorScheme.primary)
                GlassBadge(
                    if (syncState.isOnline) "ONLINE" else "OFFLINE CACHED",
                    if (syncState.isOnline) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Updated: ${p.lastUpdatedDate} • Last synced: ${formatLastSyncTimestamp(syncState.lastSyncTimestampMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            PolicySection("1. Introduction", p.policyIntro)
            PolicySection("2. Information Collected & Not Collected", p.dataCollectedNote)
            PolicySection("3. Local Data Storage", "Calculation history, cached currency rates, preferences, pending feedback queue, and encrypted vault metadata remain strictly on your device in Room and DataStore. Android Auto Backup and device-to-device transfer are disabled for vault data.")
            PolicySection("4. Secure File Vault", "Imported files are encrypted locally with AES-256-GCM using a random 256-bit DEK wrapped via PBKDF2WithHmacSHA256 (120,000 iterations) and sealed with Android Keystore when available. Losing both your password and recovery code means encrypted files cannot be recovered.")
            PolicySection("5. Optional Questions & Bug Reports", "Only if you explicitly check consent and tap Submit inside Ask a Question or Bug Report does CalcX Pro upload your message, optional contact email, optional screenshot filename note, and (if toggled on) app/Android/device model details to our Firebase Firestore inbox for administrator review. Raw screenshots are never uploaded automatically.")
            PolicySection("6. File & Hardware Permissions", "The File Manager, File Vault, and Bug Report screenshot selector rely on Android's Storage Access Framework (SAF) and Photo Picker—CalcX Pro never requests broad storage scanning permissions. Vibration is used for optional keypad haptics, and optional biometrics use Android's system BiometricPrompt.")
            PolicySection("7. Internet Usage & Third Parties", "Internet access is used to refresh currency exchange rates from open.er-api.com, fetch remote app configuration/policies from Firebase Firestore, check optional GitHub Release metadata when requested, and send optional feedback you submit. No advertising SDKs or analytics trackers are included in this build.")
            PolicySection("8. Data Sharing & Deletion", "CalcX Pro (MR Calculator) does not sell your personal data. Deleting vault files securely overwrites and deletes the encrypted copy. Clearing history, deleting queued local feedback, or uninstalling removes local data. To request deletion of a submitted support ticket, contact the developer below.")
            PolicySection("9. Children's Privacy", "CalcX Pro does not knowingly collect personal information from children or create public user accounts.")
            PolicySection("10. Security & Policy Updates", "We may update this policy as new features are introduced. Changes are reflected in the version number and date above.")
            PolicySection("11. Contact", "Questions? Reach out at ${prefs.appMeta.contactEmail}.")
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            if (acceptedCurrent) {
                val dateStr = if (p.acceptedAtMs > 0) {
                    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(p.acceptedAtMs))
                } else ""
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.tertiary)
                    Text("Accepted v${p.policyVersion} ${if (dateStr.isNotEmpty()) "on $dateStr" else ""}", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Button(
                    onClick = onAcceptPolicy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Accept & Continue")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showTerms = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("View Terms & Conditions")
            }
            if (prefs.appMeta.privacyPolicyUrl.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        when (val res = ExternalLinkHelper.openHttpsLink(context, prefs.appMeta.privacyPolicyUrl)) {
                            LinkOpenResult.Opened -> Unit
                            LinkOpenResult.NotConfigured -> linkNotice = "External privacy policy link is not configured."
                            LinkOpenResult.InvalidUrl -> linkNotice = "Configured privacy policy URL is invalid."
                            is LinkOpenResult.NoHandler -> linkNotice = "No browser found to open: ${res.url}"
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Open Hosted Policy")
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PolicySection(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(3.dp))
    Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    Spacer(Modifier.height(10.dp))
}
