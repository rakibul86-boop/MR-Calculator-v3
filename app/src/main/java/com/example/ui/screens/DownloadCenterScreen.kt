package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.prefs.UserPreferences
import com.example.data.remote.GitHubReleaseInfo
import com.example.data.remote.RemoteConfigParser
import com.example.data.remote.RemoteSyncState
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.formatLastSyncTimestamp
import com.example.ui.theme.JetBrainsMono
import com.example.util.ExternalLinkHelper
import com.example.util.LinkOpenResult

@Composable
fun DownloadCenterScreen(
    prefs: UserPreferences,
    syncState: RemoteSyncState,
    latestRelease: GitHubReleaseInfo?,
    isCheckingUpdate: Boolean,
    updateMessage: String?,
    onCheckUpdates: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val meta = prefs.appMeta
    var noticeDialog by remember { mutableStateOf<String?>(null) }

    val notConfiguredMsg = stringResource(R.string.msg_link_not_configured)
    val invalidUrlMsg = stringResource(R.string.msg_invalid_url)

    fun launchUrl(url: String) {
        when (val res = ExternalLinkHelper.openHttpsLink(context, url)) {
            LinkOpenResult.Opened -> Unit
            LinkOpenResult.NotConfigured -> noticeDialog = notConfiguredMsg
            LinkOpenResult.InvalidUrl -> noticeDialog = invalidUrlMsg
            is LinkOpenResult.NoHandler -> noticeDialog = "No browser or app found to open:\n${res.url}"
        }
    }

    noticeDialog?.let { msg ->
        AlertDialog(
            onDismissRequest = { noticeDialog = null },
            title = { Text(stringResource(R.string.download_center_title)) },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { noticeDialog = null }) {
                    Text(stringResource(R.string.action_ok))
                }
            }
        )
    }

    val currentVer = BuildConfig.VERSION_NAME
    val candidateVer = latestRelease?.tagName ?: meta.latestVersionName
    val updateAvailable = RemoteConfigParser.isNewerVersion(currentVer, candidateVer)
    val deviceAbis = remember { ExternalLinkHelper.deviceAbiList().joinToString(", ") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 6.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("downloads_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(
                stringResource(R.string.download_center_title),
                style = MaterialTheme.typography.headlineMedium
            )
        }

        // Update Checker Summary Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (updateAvailable) "Update Available: $candidateVer" else "Version Status",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (updateAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Installed: v$currentVer (Build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                GlassBadge(
                    text = if (!syncState.isOnline) "OFFLINE" else if (updateAvailable) "UPDATE" else "CURRENT",
                    color = when {
                        !syncState.isOnline -> MaterialTheme.colorScheme.error
                        updateAvailable -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.tertiary
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            InfoRow("Latest Version", candidateVer)
            InfoRow("Release Date", latestRelease?.publishedAt?.take(10).orEmpty().ifBlank { meta.releaseDate })
            InfoRow("Last Checked", formatLastSyncTimestamp(prefs.lastUpdateCheckMs))
            InfoRow("Device ABIs", deviceAbis.ifBlank { "Unknown" })
            if (meta.releaseFileSize.isNotBlank()) InfoRow("Package Size", meta.releaseFileSize)
            if (meta.releaseSha256.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text("SHA-256 Checksum", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        meta.releaseSha256,
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(meta.releaseSha256))
                        noticeDialog = "SHA-256 checksum copied."
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.action_copy), modifier = Modifier.size(18.dp))
                    }
                }
            }
            updateMessage?.let { msg ->
                Spacer(Modifier.height(8.dp))
                Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onCheckUpdates,
                enabled = !isCheckingUpdate,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_check_updates_now")
            ) {
                if (isCheckingUpdate) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.SystemUpdate, null, Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_check_updates))
            }
        }

        // Release Notes
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Release Notes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(
                latestRelease?.body?.ifBlank { meta.releaseNotes } ?: meta.releaseNotes,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Updates open in your browser using Android's standard confirmation flow. CalcX Pro never silently installs APKs.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Verified GitHub Release Assets (when fetched live or cached)
        if (latestRelease != null && latestRelease.assets.isNotEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Published Release Assets (${latestRelease.tagName})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                latestRelease.assets.forEach { asset ->
                    DownloadItemRow(
                        title = asset.name,
                        subtitle = formatFileSize(asset.sizeBytes),
                        configured = true,
                        onClick = { launchUrl(asset.downloadUrl) }
                    )
                }
            }
        }

        // Configured APK & Source Download Links (from Remote Config / Admin Panel)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Android APK Packages", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(
                "CalcX Pro is built in pure Kotlin & Jetpack Compose. When GitHub Actions publishes verified APK builds, links appear active below.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            DownloadItemRow("Universal APK", "Works on all supported Android devices", meta.universalApkUrl.isNotBlank()) { launchUrl(meta.universalApkUrl) }
            DownloadItemRow("ARM64 APK (arm64-v8a)", "64-bit modern Android phones", meta.arm64ApkUrl.isNotBlank()) { launchUrl(meta.arm64ApkUrl) }
            DownloadItemRow("ARM32 APK (armeabi-v7a)", "32-bit ARM devices", meta.arm32ApkUrl.isNotBlank()) { launchUrl(meta.arm32ApkUrl) }
            DownloadItemRow("x86_64 APK", "64-bit emulators & compatible devices", meta.x86_64ApkUrl.isNotBlank()) { launchUrl(meta.x86_64ApkUrl) }
            DownloadItemRow("x86 APK", "32-bit Intel emulators", meta.x86ApkUrl.isNotBlank()) { launchUrl(meta.x86ApkUrl) }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Source Code & Repositories", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            DownloadItemRow("GitHub Repository", "Complete project source code", meta.githubRepoUrl.isNotBlank()) { launchUrl(meta.githubRepoUrl) }
            DownloadItemRow("GitHub Releases", "Official APK release archive", meta.githubReleasesUrl.isNotBlank()) { launchUrl(meta.githubReleasesUrl.ifBlank { latestRelease?.htmlUrl.orEmpty() }) }
            DownloadItemRow("Source Code ZIP", "Downloadable source archive", meta.sourceZipUrl.isNotBlank()) { launchUrl(meta.sourceZipUrl.ifBlank { latestRelease?.sourceZipUrl.orEmpty() }) }
            DownloadItemRow("Update Website", "Official download page", meta.officialWebsite.isNotBlank()) { launchUrl(meta.officialWebsite) }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Build Compatibility", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            InfoRow("Package Name", context.packageName)
            InfoRow("Minimum SDK", "API 24 (Android 7.0)")
            InfoRow("Target SDK", "API 37")
            InfoRow("Device Android", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DownloadItemRow(
    title: String,
    subtitle: String,
    configured: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (configured) 0.55f else 0.25f),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).heightIn(min = 52.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                if (configured) Icons.Rounded.Download else Icons.Rounded.LinkOff,
                contentDescription = null,
                tint = if (configured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    if (configured) subtitle else "Not configured yet",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            GlassBadge(
                text = if (configured) "OPEN" else "PENDING",
                color = if (configured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
