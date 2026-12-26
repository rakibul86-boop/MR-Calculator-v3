package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.prefs.AngleUnit
import com.example.data.prefs.LockTimeout
import com.example.data.prefs.NavigationStyle
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.data.remote.RemoteSyncState
import com.example.ui.MainViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillTabs
import com.example.ui.components.RemoteSyncStatusCard
import com.example.util.SupportedLanguage

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    prefs: UserPreferences,
    syncState: RemoteSyncState,
    onRefreshSync: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAskQuestion: () -> Unit,
    onOpenBugReport: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSystemInfo: () -> Unit,
    onOpenAdmin: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var showChangePwd by remember { mutableStateOf(false) }
    var showLanguage by remember { mutableStateOf(false) }
    var noticeText by remember { mutableStateOf<String?>(null) }

    val currentLang = remember(prefs.languageCode) { SupportedLanguage.fromCode(prefs.languageCode) }

    if (showChangePwd) {
        ChangePasswordDialog(
            onDismiss = { showChangePwd = false },
            onSubmit = { curr, next, cb ->
                viewModel.changeVaultPassword(curr, next, prefs.vaultUsePinMode, cb)
            }
        )
    }

    noticeText?.let { msg ->
        AlertDialog(
            onDismissRequest = { noticeText = null },
            title = { Text(stringResource(R.string.app_name)) },
            text = { Text(msg) },
            confirmButton = { TextButton({ noticeText = null }) { Text(stringResource(R.string.action_ok)) } }
        )
    }

    if (showLanguage) {
        AlertDialog(
            onDismissRequest = { showLanguage = false },
            title = { Text(stringResource(R.string.language_dialog_title)) },
            text = {
                Column {
                    SupportedLanguage.entries.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    viewModel.setLanguage(lang.code)
                                    showLanguage = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = prefs.languageCode.equals(lang.code, ignoreCase = true),
                                onClick = {
                                    viewModel.setLanguage(lang.code)
                                    showLanguage = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("${lang.nativeName} (${lang.displayName})", style = MaterialTheme.typography.bodyLarge)
                                if (lang.isRtl) {
                                    Text("RTL Layout", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton({ showLanguage = false }) { Text(stringResource(R.string.action_close)) } }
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
            Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
        }

        // Appearance & White Liquid Glass
        if (prefs.features.themeOptionsEnabled || prefs.features.liquidGlassControlEnabled) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(stringResource(R.string.section_appearance), Icons.Rounded.Palette)
                if (prefs.features.themeOptionsEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.theme_title), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    GlassPillTabs(
                        items = listOf(
                            stringResource(R.string.theme_system),
                            stringResource(R.string.theme_light),
                            stringResource(R.string.theme_dark)
                        ),
                        selectedIndex = prefs.themeMode.ordinal,
                        onSelect = { viewModel.setThemeMode(ThemeMode.entries[it]) }
                    )
                }
                if (prefs.features.liquidGlassControlEnabled) {
                    Spacer(Modifier.height(12.dp))
                    ToggleRow(
                        title = stringResource(R.string.liquid_glass_mode),
                        subtitle = stringResource(R.string.liquid_glass_desc),
                        checked = prefs.liquidGlassEnabled,
                        testTag = "toggle_liquid_glass",
                        onCheckedChange = { viewModel.setLiquidGlass(it) }
                    )
                }
            }
        }

        // Navigation Bar V3
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader(stringResource(R.string.section_navigation), Icons.Rounded.ViewQuilt)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.nav_style_title), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            GlassPillTabs(
                items = listOf(
                    stringResource(R.string.nav_style_bottom),
                    stringResource(R.string.nav_style_drawer),
                    stringResource(R.string.nav_style_floating)
                ),
                selectedIndex = prefs.navigationStyle.ordinal,
                onSelect = { viewModel.setNavigationStyle(NavigationStyle.entries[it]) }
            )
            Spacer(Modifier.height(8.dp))
            NavRow(
                title = stringResource(R.string.language_title),
                subtitle = "${currentLang.nativeName} (${currentLang.displayName})${if (currentLang.isRtl) " • RTL" else ""}",
                icon = Icons.Rounded.Language
            ) { showLanguage = true }
        }

        // Calculator & Precision
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader(stringResource(R.string.section_calculator), Icons.Rounded.Calculate)
            Spacer(Modifier.height(8.dp))
            ToggleRow(stringResource(R.string.vibration_feedback), "Haptic pulse on button press", prefs.vibrationEnabled) {
                viewModel.setVibration(it)
            }
            ToggleRow(stringResource(R.string.sound_effects), "Subtle click audio on keypad", prefs.soundEnabled) {
                viewModel.setSound(it)
            }
            ToggleRow(stringResource(R.string.thousands_separator), "Format 1000 as 1,000", prefs.thousandsSeparator) {
                viewModel.setThousandsSeparator(it)
            }
            Spacer(Modifier.height(8.dp))
            Text("Decimal Precision: ${prefs.decimalPrecision}", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = prefs.decimalPrecision.toFloat(),
                onValueChange = { viewModel.setDecimalPrecision(it.toInt()) },
                valueRange = 2f..16f,
                steps = 13
            )
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.angle_unit), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            GlassPillTabs(
                items = listOf("Degrees (DEG)", "Radians (RAD)"),
                selectedIndex = prefs.angleUnit.ordinal,
                onSelect = { viewModel.setAngleUnit(AngleUnit.entries[it]) }
            )
            if (prefs.features.historyEnabled) {
                Spacer(Modifier.height(8.dp))
                NavRow(stringResource(R.string.history_title), "Search, favorite & clear saved items", Icons.Rounded.History, onOpenHistory)
            }
        }

        // Security & File Vault
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader(stringResource(R.string.section_security), Icons.Rounded.Shield)
            Spacer(Modifier.height(8.dp))
            if (prefs.features.vaultEnabled) {
                NavRow(
                    title = if (prefs.vaultConfigured) stringResource(R.string.nav_vault) else "Set Up File Vault",
                    subtitle = "AES-256-GCM encrypted local storage",
                    icon = Icons.Rounded.Lock,
                    onClick = onOpenVault
                )
            }
            if (prefs.vaultConfigured) {
                NavRow("Change Vault Password", "Re-wraps encryption key safely", Icons.Rounded.Password) {
                    showChangePwd = true
                }
                ToggleRow("App Lock", "Require password when opening app", prefs.appLockEnabled) {
                    viewModel.setAppLock(it)
                }
                ToggleRow("Biometric Quick Unlock", "Optional fingerprint / face check", prefs.biometricEnabled) {
                    viewModel.setBiometric(it)
                }
                ToggleRow("Delete Original After Import", "Only after SHA-256 verification", prefs.vaultAutoDeleteAfterImport) {
                    viewModel.setVaultAutoDelete(it)
                }
                Spacer(Modifier.height(8.dp))
                Text("Auto-Lock Timeout", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LockTimeout.entries.forEach { timeout ->
                        FilterChip(
                            selected = prefs.lockTimeout == timeout,
                            onClick = { viewModel.setLockTimeout(timeout) },
                            label = { Text(timeout.label.take(6)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
            NavRow(stringResource(R.string.nav_permissions), "Declared permissions & live status", Icons.Rounded.AdminPanelSettings, onOpenPermissions)
        }

        // Information, Legal & Support
        RemoteSyncStatusCard(syncState = syncState, onRefresh = onRefreshSync)

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader(stringResource(R.string.section_info_legal), Icons.Rounded.Info)
            Spacer(Modifier.height(6.dp))
            NavRow(stringResource(R.string.nav_downloads), "Version check, SHA-256, ABIs & releases", Icons.Rounded.Download, onOpenDownloads)
            NavRow(stringResource(R.string.ask_question_title), "Send a question or queue offline", Icons.Rounded.QuestionAnswer, onOpenAskQuestion)
            NavRow(stringResource(R.string.bug_report_title), "Report an issue with optional device info", Icons.Rounded.BugReport, onOpenBugReport)
            NavRow(stringResource(R.string.nav_about), "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Details & links", Icons.Rounded.Info, onOpenAbout)
            NavRow(stringResource(R.string.nav_licenses), "Verified libraries & full texts", Icons.Rounded.Gavel, onOpenLicenses)
            NavRow(stringResource(R.string.nav_privacy), "Policy v${prefs.policy.policyVersion} • Transparent disclosures", Icons.Rounded.PrivacyTip, onOpenPrivacy)
            NavRow(stringResource(R.string.nav_sysinfo), "Android version, display & storage", Icons.Rounded.PermDeviceInformation, onOpenSystemInfo)
            NavRow(stringResource(R.string.nav_admin), "Cloud Admin (Google) & Local Admin", Icons.Rounded.Security, onOpenAdmin)
            NavRow(stringResource(R.string.action_rate), "Leave a review on the store", Icons.Rounded.StarRate) {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}")))
                }.onFailure { noticeText = "Store listing is not available on this device." }
            }
            NavRow("Email Developer", "Share suggestions via email", Icons.Rounded.Feedback) {
                runCatching {
                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${prefs.appMeta.contactEmail}?subject=CalcX%20Pro%20v${BuildConfig.VERSION_NAME}%20Feedback"))
                    context.startActivity(intent)
                }.onFailure { noticeText = "No email app available on this device." }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionHeader(title: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun NavRow(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ChangePasswordDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, (Boolean, String) -> Unit) -> Unit
) {
    var curr by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var isErr by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Vault Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(curr, { curr = it }, label = { Text("Current Password / PIN") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                OutlinedTextField(next, { next = it }, label = { Text("New Password / PIN") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                OutlinedTextField(confirm, { confirm = it }, label = { Text("Confirm New") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                msg?.let { Text(it, color = if (isErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary) }
            }
        },
        confirmButton = {
            TextButton({
                if (next.length < 4) {
                    isErr = true; msg = "Min 4 characters"
                } else if (next != confirm) {
                    isErr = true; msg = "Passwords do not match"
                } else {
                    onSubmit(curr, next) { ok, res ->
                        isErr = !ok; msg = res
                        if (ok) onDismiss()
                    }
                }
            }) { Text("Update") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
    )
}
