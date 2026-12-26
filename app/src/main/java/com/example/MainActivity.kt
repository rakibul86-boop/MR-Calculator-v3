package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.prefs.AngleUnit
import com.example.data.prefs.NavigationStyle
import com.example.security.BiometricHelper
import com.example.ui.MainViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.screens.*
import com.example.ui.theme.LocalGlassStyle
import com.example.ui.theme.MrCalculatorTheme
import com.example.util.LocaleHelper
import com.example.util.findActivity
import kotlinx.coroutines.launch

object Routes {
    const val CALC = "calc"
    const val SCI = "sci"
    const val CONVERT = "convert"
    const val TOOLS = "tools"
    const val MORE = "more"
    const val VAULT = "vault"
    const val FILES = "files"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val DOWNLOADS = "downloads"
    const val ASK_QUESTION = "ask_question"
    const val BUG_REPORT = "bug_report"
    const val LICENSES = "licenses"
    const val PRIVACY = "privacy"
    const val PERMISSIONS = "permissions"
    const val SYSINFO = "sysinfo"
    const val ADMIN = "admin"
}

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val primaryTabs = listOf(
    NavTab(Routes.CALC, R.string.nav_calc_short, Icons.Rounded.Calculate, Icons.Outlined.Calculate),
    NavTab(Routes.SCI, R.string.nav_scientific_short, Icons.Rounded.Functions, Icons.Outlined.Functions),
    NavTab(Routes.CONVERT, R.string.nav_converter_short, Icons.Rounded.SwapHoriz, Icons.Outlined.SwapHoriz),
    NavTab(Routes.TOOLS, R.string.nav_tools_short, Icons.Rounded.GridView, Icons.Outlined.GridView),
    NavTab(Routes.MORE, R.string.nav_more, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard)
)

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val appUnlocked by viewModel.appUnlocked.collectAsStateWithLifecycle()

            val localizedContext = remember(prefs.languageCode) {
                LocaleHelper.wrapActivityContext(this, prefs.languageCode)
            }
            val layoutDirection = remember(prefs.languageCode) {
                if (LocaleHelper.isRtlLanguage(prefs.languageCode)) LayoutDirection.Rtl else LayoutDirection.Ltr
            }

            // Observe app lifecycle to automatically lock the vault on backgrounding
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                        Lifecycle.Event.ON_START -> viewModel.onAppResumed()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalLayoutDirection provides layoutDirection
            ) {
                MrCalculatorTheme(
                    themeMode = prefs.themeMode,
                    liquidGlassEnabled = prefs.liquidGlassEnabled
                ) {
                    LiquidGlassBackground {
                        if (!appUnlocked) {
                            AppLockOverlay(
                                viewModel = viewModel,
                                biometricEnabled = prefs.biometricEnabled
                            )
                        } else {
                            MrCalculatorApp(viewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLockOverlay(viewModel: MainViewModel, biometricEnabled: Boolean) {
    val context = LocalContext.current
    val session by viewModel.vaultSession.collectAsStateWithLifecycle()
    var pwd by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)) {
            Icon(Icons.Rounded.Lock, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.app_locked_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.app_locked_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = pwd,
                onValueChange = { pwd = it },
                label = { Text("Password / PIN") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            session.errorMessage?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { viewModel.unlockVault(pwd, isForAppLock = true) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text(stringResource(R.string.unlock_button)) }
            if (biometricEnabled && BiometricHelper.isBiometricAvailable(context)) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        context.findActivity()?.let { act ->
                            BiometricHelper.authenticate(act, "Unlock CalcX Pro", "Verify your identity", {
                                viewModel.unlockWithBiometricSuccess()
                            }, {})
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Fingerprint, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.use_biometric))
                }
            }
        }
    }
}

@Composable
private fun MrCalculatorApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.CALC
    val isPrimaryRoute = currentRoute in primaryTabs.map { it.route }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val calcState by viewModel.calcState.collectAsStateWithLifecycle()
    val sciState by viewModel.sciState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val vaultFiles by viewModel.vaultFiles.collectAsStateWithLifecycle()
    val vaultSession by viewModel.vaultSession.collectAsStateWithLifecycle()
    val cachedRates by viewModel.cachedRates.collectAsStateWithLifecycle()
    val rateStatus by viewModel.rateStatus.collectAsStateWithLifecycle()
    val adminSession by viewModel.adminSession.collectAsStateWithLifecycle()
    val adminLogs by viewModel.adminLogs.collectAsStateWithLifecycle()
    val syncState by viewModel.remoteSyncState.collectAsStateWithLifecycle()
    val openSourceLibraries by viewModel.openSourceLibraries.collectAsStateWithLifecycle()
    val feedbackQueue by viewModel.feedbackQueue.collectAsStateWithLifecycle()
    val updateCheckBusy by viewModel.updateCheckBusy.collectAsStateWithLifecycle()
    val updateCheckMessage by viewModel.updateCheckMessage.collectAsStateWithLifecycle()
    val latestRelease by viewModel.latestGitHubRelease.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val visibleTabs = remember(prefs.features) {
        primaryTabs.filter { tab ->
            when (tab.route) {
                Routes.SCI -> prefs.features.scientificEnabled
                Routes.CONVERT -> prefs.features.converterEnabled
                Routes.TOOLS -> prefs.features.toolsEnabled
                else -> true
            }
        }
    }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateFromDrawer(route: String) {
        scope.launch { drawerState.close() }
        if (route in primaryTabs.map { it.route }) {
            navigateTopTab(route)
        } else {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    val drawerContent: @Composable () -> Unit = {
        ModalDrawerSheet(
            modifier = Modifier.widthIn(max = 310.dp),
            drawerContainerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                Text(
                    text = "${stringResource(R.string.app_alt_branding)} • v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))

                DrawerNavItem(stringResource(R.string.nav_calc), Icons.Rounded.Calculate, currentRoute == Routes.CALC) { navigateFromDrawer(Routes.CALC) }
                if (prefs.features.scientificEnabled) {
                    DrawerNavItem(stringResource(R.string.nav_scientific), Icons.Rounded.Functions, currentRoute == Routes.SCI) { navigateFromDrawer(Routes.SCI) }
                }
                if (prefs.features.converterEnabled) {
                    DrawerNavItem(stringResource(R.string.nav_converter), Icons.Rounded.SwapHoriz, currentRoute == Routes.CONVERT) { navigateFromDrawer(Routes.CONVERT) }
                }
                if (prefs.features.toolsEnabled) {
                    DrawerNavItem(stringResource(R.string.nav_tools), Icons.Rounded.GridView, currentRoute == Routes.TOOLS) { navigateFromDrawer(Routes.TOOLS) }
                }
                if (prefs.features.historyEnabled) {
                    DrawerNavItem(stringResource(R.string.nav_history), Icons.Rounded.History, currentRoute == Routes.HISTORY) { navigateFromDrawer(Routes.HISTORY) }
                }
                if (prefs.features.vaultEnabled) {
                    DrawerNavItem(stringResource(R.string.nav_vault), Icons.Rounded.Lock, currentRoute == Routes.VAULT) { navigateFromDrawer(Routes.VAULT) }
                }
                DrawerNavItem(stringResource(R.string.nav_settings), Icons.Rounded.Settings, currentRoute == Routes.SETTINGS) { navigateFromDrawer(Routes.SETTINGS) }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))

                DrawerNavItem(stringResource(R.string.nav_downloads), Icons.Rounded.Download, currentRoute == Routes.DOWNLOADS) { navigateFromDrawer(Routes.DOWNLOADS) }
                DrawerNavItem(stringResource(R.string.nav_about), Icons.Rounded.Info, currentRoute == Routes.ABOUT) { navigateFromDrawer(Routes.ABOUT) }
                DrawerNavItem(stringResource(R.string.ask_question_title), Icons.Rounded.QuestionAnswer, currentRoute == Routes.ASK_QUESTION) { navigateFromDrawer(Routes.ASK_QUESTION) }
                DrawerNavItem(stringResource(R.string.bug_report_title), Icons.Rounded.BugReport, currentRoute == Routes.BUG_REPORT) { navigateFromDrawer(Routes.BUG_REPORT) }
                DrawerNavItem(stringResource(R.string.nav_more), Icons.Rounded.Dashboard, currentRoute == Routes.MORE) { navigateFromDrawer(Routes.MORE) }
            }
        }
    }

    val appScaffold: @Composable () -> Unit = {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp
            val navStyle = prefs.navigationStyle
            val glass = LocalGlassStyle.current
            val showStandardBottomBar = isPrimaryRoute && !useRail && navStyle == NavigationStyle.BOTTOM_BAR
            val showFloatingBottomBar = isPrimaryRoute && !useRail && navStyle == NavigationStyle.FLOATING
            val showDrawerHeader = isPrimaryRoute && !useRail && navStyle == NavigationStyle.DRAWER

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    if (showDrawerHeader) {
                        val activeTab = primaryTabs.firstOrNull { it.route == currentRoute }
                        Surface(
                            color = glass.navBarFill,
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("btn_open_drawer")
                                ) {
                                    Icon(Icons.Rounded.Menu, contentDescription = "Open navigation menu")
                                }
                                Text(
                                    text = activeTab?.let { stringResource(it.labelRes) } ?: stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { navController.navigate(Routes.SETTINGS) },
                                    modifier = Modifier.testTag("btn_drawer_settings")
                                ) {
                                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.nav_settings))
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    when {
                        showStandardBottomBar -> {
                            Surface(
                                color = glass.navBarFill,
                                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                                tonalElevation = 0.dp
                            ) {
                                NavigationBar(
                                    containerColor = Color.Transparent,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    visibleTabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        val label = stringResource(tab.labelRes)
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTopTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = label
                                                )
                                            },
                                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            modifier = Modifier.testTag("nav_${tab.route}")
                                        )
                                    }
                                }
                            }
                        }
                        showFloatingBottomBar -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(28.dp),
                                    color = glass.navBarFill,
                                    border = BorderStroke(1.dp, glass.borderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 520.dp)
                                        .shadow(10.dp, RoundedCornerShape(28.dp))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        visibleTabs.forEach { tab ->
                                            val selected = currentRoute == tab.route
                                            val label = stringResource(tab.labelRes)
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f) else Color.Transparent,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clickable { navigateTopTab(tab.route) }
                                                    .testTag("nav_float_${tab.route}")
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(
                                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = label,
                                                        tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && isPrimaryRoute) {
                        NavigationRail(containerColor = glass.navBarFill) {
                            Spacer(Modifier.height(12.dp))
                            visibleTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val label = stringResource(tab.labelRes)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.CALC,
                            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp)
                        ) {
                            composable(Routes.CALC) {
                                CalculatorScreen(
                                    state = calcState,
                                    prefs = prefs,
                                    onKeyInput = { viewModel.onKeyInput(it, false) },
                                    onExpressionEdited = { viewModel.onExpressionEdited(it, false) },
                                    onSmartParen = { viewModel.onSmartParenthesis(false) },
                                    onToggleSign = { viewModel.onToggleSign(false) },
                                    onClearAll = { viewModel.onClearAll(false) },
                                    onBackspace = { viewModel.onBackspace(false) },
                                    onEvaluate = { viewModel.onEvaluate(false) },
                                    onMemoryClear = { viewModel.memoryClear() },
                                    onMemoryRecall = { viewModel.memoryRecall(false) },
                                    onMemoryAdd = { viewModel.memoryAdd(false) },
                                    onMemorySubtract = { viewModel.memorySubtract(false) },
                                    onOpenScientific = { navigateTopTab(Routes.SCI) },
                                    onOpenConverter = { navigateTopTab(Routes.CONVERT) },
                                    onOpenTools = { navigateTopTab(Routes.TOOLS) },
                                    onOpenVault = { navController.navigate(Routes.VAULT) },
                                    onOpenHistory = { navController.navigate(Routes.HISTORY) },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                    onDismissAnnouncement = { viewModel.dismissAnnouncement(it) }
                                )
                            }
                            composable(Routes.SCI) {
                                ScientificScreen(
                                    state = sciState,
                                    prefs = prefs,
                                    onToggleAngleUnit = {
                                        viewModel.setAngleUnit(if (prefs.angleUnit == AngleUnit.DEG) AngleUnit.RAD else AngleUnit.DEG)
                                    },
                                    onKeyInput = { viewModel.onKeyInput(it, true) },
                                    onSmartParen = { viewModel.onSmartParenthesis(true) },
                                    onClearAll = { viewModel.onClearAll(true) },
                                    onBackspace = { viewModel.onBackspace(true) },
                                    onEvaluate = { viewModel.onEvaluate(true) }
                                )
                            }
                            composable(Routes.CONVERT) {
                                ConverterScreen(
                                    prefs = prefs,
                                    cachedRates = cachedRates,
                                    rateStatus = rateStatus,
                                    commonCurrencies = viewModel.container.currencyRepository.commonCurrencies,
                                    onRefreshCurrency = { viewModel.refreshCurrencyRates() }
                                )
                            }
                            composable(Routes.TOOLS) {
                                SpecialToolsScreen()
                            }
                            composable(Routes.MORE) {
                                MoreHubScreen(
                                    prefs = prefs,
                                    syncState = syncState,
                                    onRefreshSync = { viewModel.syncRemoteConfigNow() },
                                    historyCount = history.size,
                                    vaultCount = vaultFiles.size,
                                    onOpenVault = { navController.navigate(Routes.VAULT) },
                                    onOpenFileManager = { navController.navigate(Routes.FILES) },
                                    onOpenHistory = { navController.navigate(Routes.HISTORY) },
                                    onOpenDownloads = { navController.navigate(Routes.DOWNLOADS) },
                                    onOpenAskQuestion = { navController.navigate(Routes.ASK_QUESTION) },
                                    onOpenBugReport = { navController.navigate(Routes.BUG_REPORT) },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                                    onOpenLicenses = { navController.navigate(Routes.LICENSES) },
                                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                                    onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                                    onOpenSystemInfo = { navController.navigate(Routes.SYSINFO) },
                                    onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                                    onToggleLiquidGlass = { viewModel.setLiquidGlass(it) }
                                )
                            }
                            composable(Routes.VAULT) {
                                FileVaultScreen(
                                    viewModel = viewModel,
                                    prefs = prefs,
                                    session = vaultSession,
                                    files = vaultFiles,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.FILES) {
                                FileManagerScreen(onBack = { navController.popBackStack() })
                            }
                            composable(Routes.HISTORY) {
                                HistoryScreen(
                                    history = history,
                                    onReuse = { entry ->
                                        viewModel.reuseHistoryEntry(entry)
                                        navigateTopTab(Routes.CALC)
                                    },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onDelete = { viewModel.deleteHistoryItem(it) },
                                    onClearAll = { viewModel.clearHistory() },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    viewModel = viewModel,
                                    prefs = prefs,
                                    syncState = syncState,
                                    onRefreshSync = { viewModel.syncRemoteConfigNow() },
                                    onOpenHistory = { navController.navigate(Routes.HISTORY) },
                                    onOpenVault = { navController.navigate(Routes.VAULT) },
                                    onOpenDownloads = { navController.navigate(Routes.DOWNLOADS) },
                                    onOpenAskQuestion = { navController.navigate(Routes.ASK_QUESTION) },
                                    onOpenBugReport = { navController.navigate(Routes.BUG_REPORT) },
                                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                                    onOpenLicenses = { navController.navigate(Routes.LICENSES) },
                                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                                    onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                                    onOpenSystemInfo = { navController.navigate(Routes.SYSINFO) },
                                    onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.ABOUT) {
                                AboutAppScreen(
                                    prefs = prefs,
                                    syncState = syncState,
                                    onRefreshSync = { viewModel.syncRemoteConfigNow() },
                                    onOpenDownloads = { navController.navigate(Routes.DOWNLOADS) },
                                    onOpenAskQuestion = { navController.navigate(Routes.ASK_QUESTION) },
                                    onOpenBugReport = { navController.navigate(Routes.BUG_REPORT) },
                                    onOpenLicenses = { navController.navigate(Routes.LICENSES) },
                                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                                    onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                                    onOpenSystemInfo = { navController.navigate(Routes.SYSINFO) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.DOWNLOADS) {
                                DownloadCenterScreen(
                                    prefs = prefs,
                                    syncState = syncState,
                                    latestRelease = latestRelease,
                                    isCheckingUpdate = updateCheckBusy,
                                    updateMessage = updateCheckMessage,
                                    onCheckUpdates = { viewModel.checkForUpdatesNow(BuildConfig.VERSION_NAME) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.ASK_QUESTION) {
                                FeedbackScreen(
                                    isBugReport = false,
                                    syncState = syncState,
                                    queueItems = feedbackQueue,
                                    onSubmit = { item, cb -> viewModel.submitFeedbackItem(item, cb) },
                                    onRetryPending = { cb -> viewModel.syncPendingFeedbackNow(cb) },
                                    onDeleteLocal = { id -> viewModel.deleteLocalFeedback(id) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.BUG_REPORT) {
                                FeedbackScreen(
                                    isBugReport = true,
                                    syncState = syncState,
                                    queueItems = feedbackQueue,
                                    onSubmit = { item, cb -> viewModel.submitFeedbackItem(item, cb) },
                                    onRetryPending = { cb -> viewModel.syncPendingFeedbackNow(cb) },
                                    onDeleteLocal = { id -> viewModel.deleteLocalFeedback(id) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.LICENSES) {
                                OpenSourceLicensesScreen(
                                    libraries = openSourceLibraries,
                                    syncState = syncState,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.PRIVACY) {
                                PrivacyPolicyScreen(
                                    prefs = prefs,
                                    syncState = syncState,
                                    onAcceptPolicy = { viewModel.acceptPrivacyPolicy() },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(Routes.PERMISSIONS) {
                                AppPermissionsScreen(onBack = { navController.popBackStack() })
                            }
                            composable(Routes.SYSINFO) {
                                SystemInfoScreen(onBack = { navController.popBackStack() })
                            }
                            composable(Routes.ADMIN) {
                                AdminPanelScreen(
                                    viewModel = viewModel,
                                    prefs = prefs,
                                    syncState = syncState,
                                    session = adminSession,
                                    logs = adminLogs,
                                    historyCount = history.size,
                                    vaultCount = vaultFiles.size,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (prefs.navigationStyle == NavigationStyle.DRAWER) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = drawerContent,
            gesturesEnabled = isPrimaryRoute
        ) {
            appScaffold()
        }
    } else {
        appScaffold()
    }
}

@Composable
private fun DrawerNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        icon = { Icon(icon, contentDescription = null) },
        selected = selected,
        onClick = onClick,
        modifier = Modifier.padding(vertical = 2.dp)
    )
}
