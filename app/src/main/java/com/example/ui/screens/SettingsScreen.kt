package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.model.DeviceTelemetry
import com.example.model.LimaSettings
import com.example.model.LimaThemePreset
import com.example.ui.components.HudGlassCard
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.LimaThemeColors
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.paletteForPreset

@Composable
fun SettingsScreen(
    settings: LimaSettings,
    telemetry: DeviceTelemetry,
    micPermissionGranted: Boolean,
    onRequestMicPermission: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onSelectTheme: (LimaThemePreset) -> Unit,
    onSaveCustomApiKey: (String) -> Unit,
    onToggleTts: (Boolean) -> Unit,
    onTtsRateChange: (Float) -> Unit,
    onEmergencyStop: () -> Unit,
    onResumeSystem: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LimaThemeColors.current
    var apiKeyDraft by remember(settings.customGeminiApiKey) { mutableStateOf(settings.customGeminiApiKey) }
    val buildKeyReady = BuildConfig.GEMINI_API_KEY.isNotBlank() && BuildConfig.GEMINI_API_KEY != "MY_GEMINI_API_KEY"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.voidBg, palette.deepSurface, palette.voidBg)))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("THEME & SETTINGS", style = MaterialTheme.typography.headlineLarge, color = palette.primaryGlow)

        // Interactive Theme Change System
        HudGlassCard(borderColor = palette.primaryGlow) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Palette, contentDescription = null, tint = palette.primaryGlow)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("HUD THEME MATRIX", style = MaterialTheme.typography.labelLarge, color = palette.primaryGlow)
                    Text(
                        "Active: ${settings.themePreset.displayName} • ${settings.themePreset.subtitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LimaThemePreset.entries.forEach { preset ->
                    val p = paletteForPreset(preset)
                    val selected = settings.themePreset == preset
                    val borderColor by animateColorAsState(
                        targetValue = if (selected) p.primaryGlow else palette.border,
                        animationSpec = tween(300),
                        label = "theme_card_border"
                    )
                    Surface(
                        modifier = Modifier
                            .width(142.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectTheme(preset) }
                            .testTag("theme_preset_${preset.name}"),
                        shape = RoundedCornerShape(16.dp),
                        color = p.panelBg,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(Modifier.size(14.dp).clip(CircleShape).background(p.primaryGlow))
                                    Box(Modifier.size(14.dp).clip(CircleShape).background(p.secondaryGlow))
                                    Box(Modifier.size(14.dp).clip(CircleShape).background(p.tertiaryAccent))
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Selected theme",
                                        tint = p.primaryGlow,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = StarlightWhite,
                                maxLines = 1
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlate,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Direct Gemini API Key Configuration (App Check Removed)
        HudGlassCard(borderColor = palette.secondaryGlow) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Key, contentDescription = null, tint = palette.secondaryGlow)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("GEMINI AI ENGINE (DIRECT API)", style = MaterialTheme.typography.labelLarge, color = palette.secondaryGlow)
                    Text(
                        when {
                            settings.customGeminiApiKey.isNotBlank() -> "Using custom Gemini API key saved on device"
                            buildKeyReady -> "Using GEMINI_API_KEY configured via Secrets panel"
                            else -> "No API key detected — set GEMINI_API_KEY in AI Studio Secrets or enter below"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (settings.customGeminiApiKey.isNotBlank() || buildKeyReady) palette.successGlow else palette.tertiaryAccent
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = apiKeyDraft,
                onValueChange = { apiKeyDraft = it },
                placeholder = { Text("Optional Gemini API key override...", color = MutedSlate) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primaryGlow,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = StarlightWhite,
                    unfocusedTextColor = StarlightWhite
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_api_key_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSaveCustomApiKey(apiKeyDraft) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryGlow, contentColor = palette.voidBg),
                    modifier = Modifier.weight(1f).testTag("save_api_key_button")
                ) {
                    Text("Save Key")
                }
                OutlinedButton(
                    onClick = {
                        apiKeyDraft = ""
                        onSaveCustomApiKey("")
                    },
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear", color = StarlightWhite)
                }
            }
        }

        // Emergency Stop Master Card
        HudGlassCard(borderColor = if (settings.emergencyStopped) EmergencyRed else palette.tertiaryAccent) {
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
                    containerColor = if (settings.emergencyStopped) palette.successGlow else EmergencyRed,
                    contentColor = if (settings.emergencyStopped) palette.voidBg else StarlightWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_emergency_button")
            ) {
                Text(if (settings.emergencyStopped) "RESUME LIMA AI" else "ENGAGE EMERGENCY STOP")
            }
        }

        // Permissions & Clear Explanations
        HudGlassCard(borderColor = palette.primaryGlow) {
            Text("PERMISSIONS & AUTHORIZATIONS", style = MaterialTheme.typography.labelLarge, color = palette.primaryGlow)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = if (micPermissionGranted) palette.successGlow else palette.tertiaryAccent)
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
                        Text("Grant", color = palette.primaryGlow)
                    }
                } else {
                    Text("GRANTED", style = MaterialTheme.typography.labelSmall, color = palette.successGlow)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AccessibilityNew, contentDescription = null, tint = if (telemetry.accessibilityEnabled) palette.successGlow else palette.secondaryGlow)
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
                    border = BorderStroke(1.dp, palette.primaryGlow)
                ) {
                    Text(if (telemetry.accessibilityEnabled) "Disable/Manage" else "Open Settings", color = palette.primaryGlow)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = if (telemetry.notificationAccessEnabled) palette.successGlow else MutedSlate)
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
        HudGlassCard(borderColor = palette.secondaryGlow) {
            Text("TEXT-TO-SPEECH OUTPUT", style = MaterialTheme.typography.labelLarge, color = palette.secondaryGlow)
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
                    thumbColor = palette.secondaryGlow,
                    activeTrackColor = palette.secondaryGlow,
                    inactiveTrackColor = palette.border
                )
            )
        }

        // Privacy & Security Architecture Card
        HudGlassCard(borderColor = palette.border) {
            Text("PRIVACY & SECURITY GUARANTEES", style = MaterialTheme.typography.labelLarge, color = palette.successGlow)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "• Direct Gemini API integration via Secrets / custom user key (Firebase App Check removed).\n" +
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
