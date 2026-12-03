package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DeviceTelemetry
import com.example.model.LimaSettings
import com.example.ui.components.HudGlassCard
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.HoloBorder
import com.example.ui.theme.MatrixGreen
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.VoidBlack

@Composable
fun SettingsScreen(
    settings: LimaSettings,
    telemetry: DeviceTelemetry,
    micPermissionGranted: Boolean,
    onRequestMicPermission: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onToggleTts: (Boolean) -> Unit,
    onTtsRateChange: (Float) -> Unit,
    onEmergencyStop: () -> Unit,
    onResumeSystem: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(VoidBlack, DeepSpace, VoidBlack)))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("SECURITY & SETTINGS", style = MaterialTheme.typography.headlineLarge, color = NeonCyan)

        // Emergency Stop Master Card
        HudGlassCard(borderColor = if (settings.emergencyStopped) EmergencyRed else NeonPink) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = EmergencyRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text("EMERGENCY SAFETY OVERRIDE", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (settings.emergencyStopped) {
                    "All voice capture, speech output, AI requests, and device automation are currently halted."
                } else {
                    "Instantly halts microphone, TTS audio, AI inference, and automated actions."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = if (settings.emergencyStopped) onResumeSystem else onEmergencyStop,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (settings.emergencyStopped) MatrixGreen else EmergencyRed,
                    contentColor = if (settings.emergencyStopped) VoidBlack else StarlightWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_emergency_button")
            ) {
                Text(if (settings.emergencyStopped) "RESUME LIMA AI" else "ENGAGE EMERGENCY STOP")
            }
        }

        // Permissions & Clear Explanations
        HudGlassCard(borderColor = NeonCyan) {
            Text("PERMISSIONS & AUTHORIZATIONS", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
            Spacer(modifier = Modifier.height(10.dp))

            // Microphone
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = if (micPermissionGranted) MatrixGreen else NeonPink)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Microphone", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                        Text(
                            stringResource(R.string.voice_permission_rationale),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                    }
                }
                if (!micPermissionGranted) {
                    OutlinedButton(onClick = onRequestMicPermission) {
                        Text("Grant", color = NeonCyan)
                    }
                } else {
                    Text("GRANTED", style = MaterialTheme.typography.labelSmall, color = MatrixGreen)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Accessibility
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AccessibilityNew, contentDescription = null, tint = if (telemetry.accessibilityEnabled) MatrixGreen else NeonPurple)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Accessibility Service", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                        Text(
                            stringResource(R.string.accessibility_explanation),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenAccessibilitySettings,
                    border = BorderStroke(1.dp, NeonCyan)
                ) {
                    Text(if (telemetry.accessibilityEnabled) "Disable/Manage" else "Open Settings", color = NeonCyan)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Notification Access
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = if (telemetry.notificationAccessEnabled) MatrixGreen else MutedSlate)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Notification Access", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                        Text(
                            stringResource(R.string.notification_explanation),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                    }
                }
                OutlinedButton(onClick = onOpenNotificationSettings) {
                    Text(if (telemetry.notificationAccessEnabled) "Manage" else "Open", color = StarlightWhite)
                }
            }
        }

        // Voice Output Settings
        HudGlassCard(borderColor = NeonPurple) {
            Text("TEXT-TO-SPEECH OUTPUT", style = MaterialTheme.typography.labelLarge, color = NeonPurple)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Spoken Voice Responses", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                Switch(checked = settings.ttsEnabled, onCheckedChange = onToggleTts)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Speech Speed: ${"%.1f".format(settings.ttsRate)}x", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
            Slider(
                value = settings.ttsRate,
                onValueChange = onTtsRateChange,
                valueRange = 0.7f..1.5f,
                colors = SliderDefaults.colors(
                    thumbColor = NeonPurple,
                    activeTrackColor = NeonPurple,
                    inactiveTrackColor = HoloBorder
                )
            )
        }

        // Privacy & Security Architecture Card
        HudGlassCard(borderColor = HoloBorder) {
            Text("PRIVACY & SECURITY GUARANTEES", style = MaterialTheme.typography.labelLarge, color = MatrixGreen)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "• Zero hardcoded API keys: Gemini runs securely via Firebase AI Logic with App Check attestation.\n" +
                    "• Local-only private memory & chat stored on-device with one-tap wipe controls.\n" +
                    "• No secret background audio recording.\n" +
                    "• Explicit user confirmation required before sending messages, deleting data, or purchases.\n" +
                    "• Never bypasses Android lock screens, permission prompts, or banking apps.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )
        }
    }
}
