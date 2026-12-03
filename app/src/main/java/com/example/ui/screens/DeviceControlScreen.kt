package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CommandActionType
import com.example.model.DeviceTelemetry
import com.example.ui.components.HudGlassCard
import com.example.ui.theme.LimaThemeColors
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.StarlightWhite

@Composable
fun DeviceControlScreen(
    telemetry: DeviceTelemetry,
    statusLine: String,
    notificationSummaries: List<String>,
    onToggleFlashlight: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onMediaAction: (String) -> Unit,
    onQuickLaunchCommand: (String) -> Unit,
    onAccessibilityAction: (CommandActionType, String) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sliderVal by remember(telemetry.volumePercent) { mutableFloatStateOf(telemetry.volumePercent.toFloat()) }
    var tapOrTypeInput by remember { mutableStateOf("") }
    val palette = LimaThemeColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.voidBg, palette.deepSurface, palette.voidBg)))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "DEVICE CONTROL CENTER",
            style = MaterialTheme.typography.headlineLarge,
            color = palette.primaryGlow
        )
        Text(
            text = statusLine,
            style = MaterialTheme.typography.labelMedium,
            color = palette.tertiaryAccent
        )

        // Hardware Controls: Flashlight & Volume
        HudGlassCard(borderColor = palette.primaryGlow) {
            Text("HARDWARE & AUDIO", style = MaterialTheme.typography.labelLarge, color = palette.primaryGlow)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Flashlight / Torch", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                    Text(
                        if (telemetry.torchSupported) {
                            if (telemetry.torchOn) "Status: ON" else "Status: OFF"
                        } else {
                            "No flash hardware reported on this device"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
                Button(
                    onClick = onToggleFlashlight,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (telemetry.torchOn) palette.tertiaryAccent else palette.panelBg,
                        contentColor = StarlightWhite
                    ),
                    modifier = Modifier.testTag("toggle_flashlight_button")
                ) {
                    Icon(
                        imageVector = if (telemetry.torchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                        contentDescription = "Toggle Flashlight"
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (telemetry.torchOn) "ON" else "OFF")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = palette.primaryGlow, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Media Volume: ${sliderVal.toInt()}%", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
            }
            Slider(
                value = sliderVal,
                onValueChange = { sliderVal = it },
                onValueChangeFinished = { onVolumeChange(sliderVal.toInt()) },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.primaryGlow,
                    activeTrackColor = palette.primaryGlow,
                    inactiveTrackColor = palette.border
                ),
                modifier = Modifier.testTag("volume_slider")
            )
        }

        // Media Playback Deck
        HudGlassCard(borderColor = palette.secondaryGlow) {
            Text("MEDIA PLAYBACK DECK", style = MaterialTheme.typography.labelLarge, color = palette.secondaryGlow)
            Text(
                text = "Active Session: ${telemetry.activeMediaTitle}",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = { onMediaAction("previous") }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous track", tint = StarlightWhite)
                }
                IconButton(onClick = { onMediaAction("play") }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play media", tint = palette.successGlow)
                }
                IconButton(onClick = { onMediaAction("pause") }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Pause, contentDescription = "Pause media", tint = palette.tertiaryAccent)
                }
                IconButton(onClick = { onMediaAction("next") }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next track", tint = StarlightWhite)
                }
            }
        }

        // System Shortcuts
        HudGlassCard(borderColor = palette.electricAccent) {
            Text("SYSTEM LAUNCH INTENTS", style = MaterialTheme.typography.labelLarge, color = palette.electricAccent)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(onClick = { onQuickLaunchCommand("Open YouTube") }) {
                    Icon(Icons.Filled.SmartDisplay, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("YouTube")
                }
                FilledTonalButton(onClick = { onQuickLaunchCommand("Open Chrome") }) {
                    Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Chrome")
                }
                FilledTonalButton(onClick = { onQuickLaunchCommand("Open Camera") }) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Camera")
                }
                FilledTonalButton(onClick = { onQuickLaunchCommand("Open Gallery") }) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gallery")
                }
                FilledTonalButton(onClick = { onQuickLaunchCommand("Open Settings") }) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Settings")
                }
            }
        }

        // Accessibility Service Automation
        HudGlassCard(borderColor = if (telemetry.accessibilityEnabled) palette.successGlow else palette.tertiaryAccent) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Filled.AccessibilityNew,
                        contentDescription = null,
                        tint = if (telemetry.accessibilityEnabled) palette.successGlow else palette.tertiaryAccent
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Accessibility Automation", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                        Text(
                            if (telemetry.accessibilityEnabled) "Authorized & Connected" else "Disabled (User Authorization Needed)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (telemetry.accessibilityEnabled) palette.successGlow else palette.tertiaryAccent
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenAccessibilitySettings,
                    border = BorderStroke(1.dp, palette.primaryGlow),
                    modifier = Modifier.testTag("open_accessibility_settings_button")
                ) {
                    Text(if (telemetry.accessibilityEnabled) "Manage" else "Enable", color = palette.primaryGlow)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Password fields, lock screens, permission dialogs, and banking screens are strictly protected and never automated.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = { onAccessibilityAction(CommandActionType.ACCESSIBILITY_HOME, "") }) {
                    Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Home")
                }
                OutlinedButton(onClick = { onAccessibilityAction(CommandActionType.ACCESSIBILITY_BACK, "") }) {
                    Text("Back")
                }
                OutlinedButton(onClick = { onAccessibilityAction(CommandActionType.ACCESSIBILITY_SCROLL, "down") }) {
                    Text("Scroll Down")
                }
                OutlinedButton(onClick = { onAccessibilityAction(CommandActionType.ACCESSIBILITY_SCROLL, "up") }) {
                    Text("Scroll Up")
                }
                OutlinedButton(onClick = { onAccessibilityAction(CommandActionType.ACCESSIBILITY_READ_SCREEN, "") }) {
                    Text("Read Screen")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = tapOrTypeInput,
                onValueChange = { tapOrTypeInput = it },
                placeholder = { Text("Element label to tap OR text to enter...", color = MutedSlate) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primaryGlow,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = StarlightWhite,
                    unfocusedTextColor = StarlightWhite
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onAccessibilityAction(CommandActionType.ACCESSIBILITY_TAP, tapOrTypeInput) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tap Element")
                }
                Button(
                    onClick = { onAccessibilityAction(CommandActionType.ACCESSIBILITY_TYPE, tapOrTypeInput) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.secondaryGlow, contentColor = StarlightWhite),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Enter Text")
                }
            }
        }

        // Optional Notification Listener Card
        HudGlassCard(borderColor = palette.border) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = palette.primaryGlow)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Notification Reader", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                        Text(
                            if (telemetry.notificationAccessEnabled) "Authorized" else "Optional — Disabled",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (telemetry.notificationAccessEnabled) palette.successGlow else MutedSlate
                        )
                    }
                }
                OutlinedButton(onClick = onOpenNotificationSettings) {
                    Text(if (telemetry.notificationAccessEnabled) "Manage" else "Authorize")
                }
            }
            if (notificationSummaries.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                notificationSummaries.take(4).forEach { summary ->
                    Text("• $summary", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                }
            }
        }
    }
}
