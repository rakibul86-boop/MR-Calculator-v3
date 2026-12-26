package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.prefs.UserPreferences
import com.example.data.remote.RemoteSyncState
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.MaintenanceNoticeBanner
import com.example.ui.components.RemoteSyncStatusCard

@Composable
fun MoreHubScreen(
    prefs: UserPreferences,
    syncState: RemoteSyncState,
    onRefreshSync: () -> Unit,
    historyCount: Int,
    vaultCount: Int,
    onOpenVault: () -> Unit,
    onOpenFileManager: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAskQuestion: () -> Unit,
    onOpenBugReport: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSystemInfo: () -> Unit,
    onOpenAdmin: () -> Unit,
    onToggleLiquidGlass: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.hub_title), style = MaterialTheme.typography.headlineMedium)
            GlassBadge("V${BuildConfig.VERSION_NAME}", MaterialTheme.colorScheme.secondary)
        }
        Text(
            "Encrypted vault, file manager, history, downloads, support, legal disclosures & admin controls",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (prefs.appMeta.maintenanceMode) {
            MaintenanceNoticeBanner(
                title = prefs.appMeta.maintenanceTitle,
                message = prefs.appMeta.maintenanceMessage
            )
        }

        RemoteSyncStatusCard(syncState = syncState, onRefresh = onRefreshSync)

        // Hero Liquid Glass quick toggle card
        if (prefs.features.liquidGlassControlEnabled) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.liquid_glass_mode), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (prefs.liquidGlassEnabled) "Translucent glass, reflections & blur active"
                            else "Solid Material mode active (battery saver)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.liquidGlassEnabled,
                        onCheckedChange = onToggleLiquidGlass,
                        modifier = Modifier.testTag("hub_glass_toggle")
                    )
                }
            }
        }

        if (prefs.features.vaultEnabled) {
            HubActionCard(
                title = stringResource(R.string.vault_title),
                subtitle = if (prefs.vaultConfigured) "$vaultCount encrypted file(s) • AES-256-GCM" else "Hide & encrypt photos, videos, PDFs & docs",
                badge = if (prefs.vaultConfigured) "LOCKED" else "ENCRYPT",
                icon = Icons.Rounded.EnhancedEncryption,
                tint = MaterialTheme.colorScheme.tertiary,
                testTag = "hub_vault_card",
                onClick = onOpenVault
            )
        }

        HubActionCard(
            title = stringResource(R.string.file_manager_title),
            subtitle = "Browse Downloads & folders via Android SAF",
            badge = "SAF",
            icon = Icons.Rounded.FolderOpen,
            tint = MaterialTheme.colorScheme.primary,
            testTag = "hub_files_card",
            onClick = onOpenFileManager
        )

        if (prefs.features.historyEnabled) {
            HubActionCard(
                title = stringResource(R.string.history_title),
                subtitle = "$historyCount saved calculation(s) • Search & favorites",
                badge = null,
                icon = Icons.Rounded.History,
                tint = MaterialTheme.colorScheme.secondary,
                testTag = "hub_history_card",
                onClick = onOpenHistory
            )
        }

        HubActionCard(
            title = stringResource(R.string.download_center_title),
            subtitle = "Release notes, ABI details, SHA-256 & update checks",
            badge = "V3",
            icon = Icons.Rounded.Download,
            tint = MaterialTheme.colorScheme.primary,
            testTag = "hub_downloads_card",
            onClick = onOpenDownloads
        )

        HubActionCard(
            title = stringResource(R.string.ask_question_title),
            subtitle = "Ask support or queue a question while offline",
            badge = null,
            icon = Icons.Rounded.QuestionAnswer,
            tint = MaterialTheme.colorScheme.secondary,
            testTag = "hub_ask_question_card",
            onClick = onOpenAskQuestion
        )

        HubActionCard(
            title = stringResource(R.string.bug_report_title),
            subtitle = "Report a bug with optional device & screenshot note",
            badge = null,
            icon = Icons.Rounded.BugReport,
            tint = MaterialTheme.colorScheme.error,
            testTag = "hub_bug_report_card",
            onClick = onOpenBugReport
        )

        HubActionCard(
            title = stringResource(R.string.nav_settings),
            subtitle = "Theme, navigation style, language & security",
            badge = null,
            icon = Icons.Rounded.Settings,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            testTag = "hub_settings_card",
            onClick = onOpenSettings
        )

        HubActionCard(
            title = stringResource(R.string.nav_about),
            subtitle = "CalcX Pro (MR Calculator) v${BuildConfig.VERSION_NAME}",
            badge = null,
            icon = Icons.Rounded.Info,
            tint = MaterialTheme.colorScheme.primary,
            testTag = "hub_about_card",
            onClick = onOpenAbout
        )

        HubActionCard(
            title = stringResource(R.string.nav_licenses),
            subtitle = "Verified project libraries & license notices",
            badge = null,
            icon = Icons.Rounded.Gavel,
            tint = MaterialTheme.colorScheme.secondary,
            testTag = "hub_licenses_card",
            onClick = onOpenLicenses
        )

        HubActionCard(
            title = stringResource(R.string.nav_privacy),
            subtitle = "Policy v${prefs.policy.policyVersion} • Transparent disclosures",
            badge = null,
            icon = Icons.Rounded.PrivacyTip,
            tint = MaterialTheme.colorScheme.tertiary,
            testTag = "hub_privacy_card",
            onClick = onOpenPrivacy
        )

        HubActionCard(
            title = stringResource(R.string.nav_permissions),
            subtitle = "Declared permissions & live status",
            badge = null,
            icon = Icons.Rounded.AdminPanelSettings,
            tint = MaterialTheme.colorScheme.primary,
            testTag = "hub_permissions_card",
            onClick = onOpenPermissions
        )

        HubActionCard(
            title = stringResource(R.string.nav_sysinfo),
            subtitle = "Android version, display & storage metrics",
            badge = null,
            icon = Icons.Rounded.PermDeviceInformation,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            testTag = "hub_sysinfo_card",
            onClick = onOpenSystemInfo
        )

        HubActionCard(
            title = stringResource(R.string.nav_admin),
            subtitle = if (prefs.adminConfigured) "Authenticated cloud or local administrator only" else "Set up local administrator account",
            badge = "ADMIN",
            icon = Icons.Rounded.Security,
            tint = MaterialTheme.colorScheme.secondary,
            testTag = "hub_admin_card",
            onClick = onOpenAdmin
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun HubActionCard(
    title: String,
    subtitle: String,
    badge: String?,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    GlassCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tint.copy(alpha = 0.14f))
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (badge != null) GlassBadge(badge, tint)
                }
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
