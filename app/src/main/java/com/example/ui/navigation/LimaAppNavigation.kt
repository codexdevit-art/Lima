package com.example.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.components.LimaTopHudBar
import com.example.ui.components.SensitiveActionDialog
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.AiMemoryScreen
import com.example.ui.screens.AppLauncherScreen
import com.example.ui.screens.DeviceControlScreen
import com.example.ui.screens.HomeHudScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.theme.LimaThemeColors
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.StarlightWhite
import com.example.viewmodel.LimaViewModel

enum class LimaDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    VOICE("voice", R.string.nav_voice, Icons.Filled.Mic, Icons.Outlined.Mic),
    CHAT("chat", R.string.nav_chat, Icons.Filled.Chat, Icons.Outlined.Chat),
    CONTROL("control", R.string.nav_control, Icons.Filled.Tune, Icons.Outlined.Tune),
    APPS("apps", R.string.nav_apps, Icons.Filled.Apps, Icons.Outlined.Apps),
    MEMORY("memory", R.string.nav_memory, Icons.Filled.Memory, Icons.Outlined.Memory),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun LimaAppNavigation(viewModel: LimaViewModel) {
    val palette = LimaThemeColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val mood by viewModel.mood.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val voiceAmplitude by viewModel.voiceAmplitude.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val bengaliVoiceAvailable by viewModel.bengaliVoiceAvailable.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val statusLine by viewModel.statusLine.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val pendingConfirmation by viewModel.pendingConfirmation.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val clockTime by viewModel.clockTime.collectAsStateWithLifecycle()
    val clockDate by viewModel.clockDate.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val notificationSummaries by viewModel.notificationSummaries.collectAsStateWithLifecycle()

    var micPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var showMicRationaleDialog by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micPermissionGranted = granted
        if (granted) {
            viewModel.startVoiceListening()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                micPermissionGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                viewModel.refreshTelemetry()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val handleVoiceAction: () -> Unit = {
        if (isListening) {
            viewModel.stopVoiceListening()
        } else if (micPermissionGranted) {
            viewModel.startVoiceListening()
        } else {
            showMicRationaleDialog = true
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedWidth = maxWidth >= 600.dp

        Scaffold(
            containerColor = palette.voidBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                LimaTopHudBar(
                    mood = mood,
                    telemetry = telemetry,
                    clockTime = clockTime,
                    isEmergencyStopped = settings.emergencyStopped,
                    onCycleTheme = { viewModel.cycleThemePreset() },
                    onEmergencyStop = { viewModel.triggerEmergencyStop() },
                    onResumeSystem = { viewModel.resumeFromEmergencyStop() }
                )
            },
            bottomBar = {
                if (!isExpandedWidth) {
                    val phoneTabs = listOf(
                        LimaDestination.HOME,
                        LimaDestination.VOICE,
                        LimaDestination.CHAT,
                        LimaDestination.CONTROL,
                        LimaDestination.SETTINGS
                    )
                    Surface(
                        color = palette.deepSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.55f))
                    ) {
                        NavigationBar(
                            containerColor = palette.deepSurface.copy(alpha = 0.96f),
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            phoneTabs.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = palette.primaryGlow,
                                        selectedTextColor = palette.primaryGlow,
                                        indicatorColor = palette.panelElevated,
                                        unselectedIconColor = MutedSlate,
                                        unselectedTextColor = MutedSlate
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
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
                if (isExpandedWidth) {
                    NavigationRail(
                        containerColor = palette.deepSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        LimaDestination.entries.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = palette.primaryGlow,
                                    selectedTextColor = palette.primaryGlow,
                                    indicatorColor = palette.panelElevated,
                                    unselectedIconColor = MutedSlate,
                                    unselectedTextColor = MutedSlate
                                ),
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = LimaDestination.HOME.route,
                        enterTransition = {
                            fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.97f, animationSpec = tween(260, easing = FastOutSlowInEasing))
                        },
                        exitTransition = {
                            fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing))
                        }
                    ) {
                        composable(LimaDestination.HOME.route) {
                            HomeHudScreen(
                                mood = mood,
                                voiceAmplitude = voiceAmplitude,
                                isListening = isListening,
                                isSpeaking = isSpeaking,
                                isThinking = isThinking,
                                clockTime = clockTime,
                                clockDate = clockDate,
                                telemetry = telemetry,
                                statusLine = statusLine,
                                partialTranscript = partialTranscript,
                                errorMessage = errorMessage,
                                onVoiceTrigger = handleVoiceAction,
                                onInterruptSpeaking = { viewModel.interruptSpeaking() },
                                onSubmitCommand = { viewModel.submitCommandOrQuery(it) },
                                onOpenApps = { navigateTo(LimaDestination.APPS.route) },
                                onOpenMemory = { navigateTo(LimaDestination.MEMORY.route) },
                                onOpenSettings = { navigateTo(LimaDestination.SETTINGS.route) }
                            )
                        }

                        composable(LimaDestination.VOICE.route) {
                            VoiceAssistantScreen(
                                mood = mood,
                                settings = settings,
                                isListening = isListening,
                                isSpeaking = isSpeaking,
                                voiceAmplitude = voiceAmplitude,
                                partialTranscript = partialTranscript,
                                voiceError = voiceError,
                                bengaliVoiceAvailable = bengaliVoiceAvailable,
                                recentMessages = messages,
                                onStartOrStopListening = handleVoiceAction,
                                onInterruptSpeaking = { viewModel.interruptSpeaking() },
                                onSelectLanguage = { viewModel.setVoiceLanguage(it) },
                                onToggleContinuous = { viewModel.setContinuousListening(it) },
                                onToggleWakeWord = { viewModel.setWakeWordEnabled(it) }
                            )
                        }

                        composable(LimaDestination.CHAT.route) {
                            AiChatScreen(
                                messages = messages,
                                streamingReply = streamingReply,
                                isThinking = isThinking,
                                errorMessage = errorMessage,
                                onSendChat = { viewModel.sendStreamingChat(it) },
                                onRunCommand = { viewModel.submitCommandOrQuery(it) },
                                onVoiceTap = handleVoiceAction,
                                onClearHistory = { viewModel.clearChatHistory() }
                            )
                        }

                        composable(LimaDestination.CONTROL.route) {
                            DeviceControlScreen(
                                telemetry = telemetry,
                                statusLine = statusLine,
                                notificationSummaries = notificationSummaries,
                                onToggleFlashlight = { viewModel.toggleFlashlightManual() },
                                onVolumeChange = { viewModel.setVolumeManual(it) },
                                onMediaAction = { viewModel.mediaControlManual(it) },
                                onQuickLaunchCommand = { viewModel.submitCommandOrQuery(it) },
                                onAccessibilityAction = { action, arg ->
                                    viewModel.executeDirectAccessibilityTest(action, arg)
                                },
                                onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                                onOpenNotificationSettings = { viewModel.openNotificationListenerSettings() }
                            )
                        }

                        composable(LimaDestination.APPS.route) {
                            AppLauncherScreen(
                                apps = installedApps,
                                onLaunchApp = { viewModel.launchInstalledApp(it) },
                                onRefreshApps = { viewModel.refreshInstalledApps() }
                            )
                        }

                        composable(LimaDestination.MEMORY.route) {
                            AiMemoryScreen(
                                memoryEnabled = settings.memoryEnabled,
                                memories = memories,
                                onToggleMemoryEnabled = { viewModel.setMemoryEnabled(it) },
                                onAddMemory = { cat, content -> viewModel.addMemory(cat, content) },
                                onToggleMemoryItem = { id, enabled -> viewModel.toggleMemoryItem(id, enabled) },
                                onDeleteMemoryItem = { viewModel.deleteMemoryItem(it) },
                                onClearAllMemories = { viewModel.clearAllMemories() },
                                onClearChatHistory = { viewModel.clearChatHistory() }
                            )
                        }

                        composable(LimaDestination.SETTINGS.route) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (!isExpandedWidth) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { navigateTo(LimaDestination.APPS.route) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Apps, contentDescription = null, tint = palette.primaryGlow)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("App Launcher", color = StarlightWhite)
                                        }
                                        OutlinedButton(
                                            onClick = { navigateTo(LimaDestination.MEMORY.route) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Memory, contentDescription = null, tint = palette.primaryGlow)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("AI Memory", color = StarlightWhite)
                                        }
                                    }
                                }
                                SettingsScreen(
                                    settings = settings,
                                    telemetry = telemetry,
                                    micPermissionGranted = micPermissionGranted,
                                    onRequestMicPermission = { showMicRationaleDialog = true },
                                    onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                                    onOpenNotificationSettings = { viewModel.openNotificationListenerSettings() },
                                    onSelectTheme = { viewModel.setThemePreset(it) },
                                    onSaveCustomApiKey = { viewModel.setCustomGeminiApiKey(it) },
                                    onToggleTts = { viewModel.setTtsEnabled(it) },
                                    onTtsRateChange = { viewModel.setTtsRate(it) },
                                    onEmergencyStop = { viewModel.triggerEmergencyStop() },
                                    onResumeSystem = { viewModel.resumeFromEmergencyStop() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingConfirmation?.let { pending ->
        SensitiveActionDialog(
            pending = pending,
            onConfirm = { viewModel.confirmPendingAction() },
            onCancel = { viewModel.cancelPendingAction() }
        )
    }

    if (showMicRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showMicRationaleDialog = false },
            containerColor = palette.deepSurface,
            title = { Text("Microphone Access", color = StarlightWhite) },
            text = {
                Text(
                    text = stringResource(R.string.voice_permission_rationale),
                    color = StarlightWhite
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMicRationaleDialog = false
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryGlow, contentColor = palette.voidBg)
                ) {
                    Text("Allow Microphone")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showMicRationaleDialog = false }) {
                    Text("Not Now")
                }
            }
        )
    }
}
