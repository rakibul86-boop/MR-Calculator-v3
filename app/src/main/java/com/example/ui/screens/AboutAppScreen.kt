package com.example.ui.screens

import android.content.Intent
import android.os.Build
import android.os.StatFs
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.prefs.UserPreferences
import com.example.data.remote.RemoteSyncState
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.RemoteSyncStatusCard
import com.example.ui.theme.JetBrainsMono
import com.example.util.ExternalLinkHelper
import com.example.util.LinkOpenResult

@Composable
fun AboutAppScreen(
    prefs: UserPreferences,
    syncState: RemoteSyncState,
    onRefreshSync: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAskQuestion: () -> Unit,
    onOpenBugReport: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSystemInfo: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val pkgInfo = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    }
    val versionName = pkgInfo?.versionName ?: BuildConfig.VERSION_NAME
    val versionCode = if (pkgInfo != null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode.toInt()
        else @Suppress("DEPRECATION") pkgInfo.versionCode
    } else BuildConfig.VERSION_CODE
    val packageName = context.packageName
    val meta = prefs.appMeta

    val appStorageBytes = remember(context) {
        runCatching {
            val f = context.filesDir
            f.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }
    val freeStorageBytes = remember(context) {
        runCatching { StatFs(context.filesDir.absolutePath).availableBytes }.getOrDefault(0L)
    }

    var noticeDialog by remember { mutableStateOf<String?>(null) }
    val notConfiguredMsg = stringResource(R.string.msg_link_not_configured)
    val invalidUrlMsg = stringResource(R.string.msg_invalid_url)

    fun openUrl(url: String) {
        when (val res = ExternalLinkHelper.openHttpsLink(context, url)) {
            LinkOpenResult.Opened -> Unit
            LinkOpenResult.NotConfigured -> noticeDialog = notConfiguredMsg
            LinkOpenResult.InvalidUrl -> noticeDialog = invalidUrlMsg
            is LinkOpenResult.NoHandler -> noticeDialog = "No app or browser available to open:\n${res.url}"
        }
    }

    fun openEmail(subject: String) {
        when (val res = ExternalLinkHelper.openEmail(context, meta.contactEmail, subject)) {
            LinkOpenResult.Opened -> Unit
            LinkOpenResult.NotConfigured -> noticeDialog = notConfiguredMsg
            LinkOpenResult.InvalidUrl -> noticeDialog = invalidUrlMsg
            is LinkOpenResult.NoHandler -> noticeDialog = "No email app found. Contact: ${res.url}"
        }
    }

    noticeDialog?.let { msg ->
        AlertDialog(
            onDismissRequest = { noticeDialog = null },
            title = { Text(stringResource(R.string.about_title)) },
            text = { Text(msg) },
            confirmButton = {
                TextButton({ noticeDialog = null }) {
                    Text(stringResource(R.string.action_ok))
                }
            }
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
            IconButton(onClick = onBack, modifier = Modifier.testTag("about_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(stringResource(R.string.about_title), style = MaterialTheme.typography.headlineMedium)
        }

        // Hero identity card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.mr_calculator_logo_clear),
                    contentDescription = "CalcX Pro Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(84.dp).clip(RoundedCornerShape(22.dp))
                )
                Text(
                    meta.displayAppName.ifBlank { stringResource(R.string.app_name) },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    meta.brandingTagline.ifBlank { stringResource(R.string.app_alt_branding) },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassBadge("v$versionName (Build $versionCode)", MaterialTheme.colorScheme.primary)
                    GlassBadge("V3 PRO", MaterialTheme.colorScheme.secondary)
                }
                Text(
                    meta.appDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        RemoteSyncStatusCard(syncState = syncState, onRefresh = onRefreshSync)

        if (meta.updateAnnouncement.isNotBlank()) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            ) {
                Text(meta.announcementTitle.ifBlank { "Announcement" }, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(4.dp))
                Text(meta.updateAnnouncement, style = MaterialTheme.typography.bodyMedium)
            }
        }

        // All 16 Required About App Action Buttons
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Actions & Community", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            AboutActionRow(
                leftLabel = stringResource(R.string.btn_source_code), leftIcon = Icons.Rounded.Code,
                onLeft = { openUrl(meta.sourceCodeUrl.ifBlank { meta.githubRepoUrl }) },
                rightLabel = stringResource(R.string.btn_telegram_support), rightIcon = Icons.Rounded.SupportAgent,
                onRight = { openUrl(meta.telegramSupportUrl) }
            )
            AboutActionRow(
                leftLabel = stringResource(R.string.btn_ask_question), leftIcon = Icons.Rounded.QuestionAnswer,
                onLeft = onOpenAskQuestion,
                rightLabel = stringResource(R.string.btn_official_website), rightIcon = Icons.Rounded.Public,
                onRight = { openUrl(meta.officialWebsite) }
            )
            AboutActionRow(
                leftLabel = stringResource(R.string.action_check_updates), leftIcon = Icons.Rounded.SystemUpdate,
                onLeft = onOpenDownloads,
                rightLabel = stringResource(R.string.btn_telegram_channel), rightIcon = Icons.Rounded.Campaign,
                onRight = { openUrl(meta.telegramChannelUrl) }
            )
            AboutActionRow(
                leftLabel = stringResource(R.string.btn_whatsapp_channel), leftIcon = Icons.Rounded.Forum,
                onLeft = { openUrl(meta.whatsappChannelUrl) },
                rightLabel = stringResource(R.string.btn_youtube), rightIcon = Icons.Rounded.PlayCircleOutline,
                onRight = { openUrl(meta.youtubeUrl) }
            )
            AboutActionRow(
                leftLabel = stringResource(R.string.btn_github_repo), leftIcon = Icons.Rounded.FolderCopy,
                onLeft = { openUrl(meta.githubRepoUrl) },
                rightLabel = stringResource(R.string.btn_bug_report), rightIcon = Icons.Rounded.BugReport,
                onRight = onOpenBugReport
            )
            AboutActionRow(
                leftLabel = stringResource(R.string.btn_privacy_policy), leftIcon = Icons.Rounded.PrivacyTip,
                onLeft = onOpenPrivacy,
                rightLabel = stringResource(R.string.btn_terms), rightIcon = Icons.Rounded.Description,
                onRight = onOpenPrivacy
            )
            AboutActionRow(
                leftLabel = stringResource(R.string.nav_licenses), leftIcon = Icons.Rounded.Gavel,
                onLeft = onOpenLicenses,
                rightLabel = stringResource(R.string.action_share), rightIcon = Icons.Rounded.Share,
                onRight = {
                    runCatching {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Check out CalcX Pro (MR Calculator) v$versionName — advanced calculator, scientific lab, converter & encrypted file vault.")
                        }
                        context.startActivity(Intent.createChooser(intent, "Share CalcX Pro"))
                    }
                }
            )
            AboutActionRow(
                leftLabel = stringResource(R.string.action_rate), leftIcon = Icons.Rounded.StarRate,
                onLeft = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=$packageName")))
                    }.onFailure {
                        noticeDialog = "Store listing is not available on this device."
                    }
                },
                rightLabel = stringResource(R.string.btn_contact_dev), rightIcon = Icons.Rounded.Email,
                onRight = { openEmail("CalcX Pro v$versionName Contact") }
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onOpenDownloads,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_open_downloads")
            ) {
                Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.nav_downloads))
            }
        }

        // Complete Application, Device & Storage Info
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Application Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            InfoRow("App Name", "CalcX Pro (MR Calculator)")
            InfoRow("Version Name", versionName)
            InfoRow("Version Code", versionCode.toString())
            InfoRow("Package Name", packageName)
            InfoRow("Developer", meta.developerName)
            InfoRow("Release Date", meta.releaseDate)
            InfoRow("Last Updated", prefs.policy.lastUpdatedDate)
            InfoRow("Build Type", if (BuildConfig.DEBUG) "Debug" else "Release")
            InfoRow("Compatibility", "Android 7.0 – 16+")
            InfoRow("Min SDK / Target SDK", "API 24 / API 37")
            InfoRow("Device", "${Build.MANUFACTURER} ${Build.MODEL}")
            InfoRow("Android OS", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            InfoRow("App Data Storage", formatFileSize(appStorageBytes))
            InfoRow("Free Device Storage", formatFileSize(freeStorageBytes))
            InfoRow("Contact Email", meta.contactEmail)
            if (meta.officialWebsite.isNotBlank()) InfoRow("Website", meta.officialWebsite)
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Release Notes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(meta.releaseNotes, style = MaterialTheme.typography.bodyMedium)
            if (meta.aboutContent.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(meta.aboutContent, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(8.dp))
            Text(meta.developerInfo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(meta.copyrightText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            AboutNavLink(stringResource(R.string.nav_licenses), "Verified libraries & full license texts", Icons.Rounded.Gavel, onOpenLicenses)
            AboutNavLink(stringResource(R.string.nav_privacy), "Accurate local-first data disclosures", Icons.Rounded.PrivacyTip, onOpenPrivacy)
            AboutNavLink(stringResource(R.string.nav_permissions), "Declared permissions & live status", Icons.Rounded.AdminPanelSettings, onOpenPermissions)
            AboutNavLink(stringResource(R.string.nav_sysinfo), "Android version, screen & storage", Icons.Rounded.PermDeviceInformation, onOpenSystemInfo)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AboutActionRow(
    leftLabel: String,
    leftIcon: ImageVector,
    onLeft: () -> Unit,
    rightLabel: String,
    rightIcon: ImageVector,
    onRight: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onLeft,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Icon(leftIcon, null, Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(leftLabel, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
        OutlinedButton(
            onClick = onRight,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Icon(rightIcon, null, Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(rightLabel, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.42f))
        Text(value, fontFamily = JetBrainsMono, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(0.58f))
    }
}

@Composable
private fun AboutNavLink(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
