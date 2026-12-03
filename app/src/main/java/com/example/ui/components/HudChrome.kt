package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AssistantMood
import com.example.model.DeviceTelemetry
import com.example.model.PendingConfirmation
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.LimaThemeColors
import com.example.ui.theme.StarlightWhite

@Composable
fun HudGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = LimaThemeColors.current.border,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LimaThemeColors.current
    Surface(
        modifier = modifier.animateContentSize(),
        shape = RoundedCornerShape(18.dp),
        color = palette.panelBg.copy(alpha = 0.78f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(borderColor.copy(alpha = 0.85f), palette.secondaryGlow.copy(alpha = 0.45f))
            )
        ),
        tonalElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun LimaTopHudBar(
    mood: AssistantMood,
    telemetry: DeviceTelemetry,
    clockTime: String,
    isEmergencyStopped: Boolean,
    onCycleTheme: () -> Unit,
    onEmergencyStop: () -> Unit,
    onResumeSystem: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LimaThemeColors.current
    val moodColor = when (mood) {
        AssistantMood.IDLE -> palette.primaryGlow
        AssistantMood.LISTENING -> palette.successGlow
        AssistantMood.THINKING -> palette.secondaryGlow
        AssistantMood.SPEAKING -> palette.tertiaryAccent
        AssistantMood.EMERGENCY_STOPPED -> EmergencyRed
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.deepSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(moodColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "LIMA AI",
                        style = MaterialTheme.typography.headlineMedium,
                        color = StarlightWhite,
                        maxLines = 1
                    )
                    Text(
                        text = "${mood.name.replace('_', ' ')} • $clockTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = moodColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onCycleTheme,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.panelBg)
                        .border(1.dp, palette.primaryGlow.copy(alpha = 0.55f), CircleShape)
                        .testTag("cycle_theme_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = "Switch HUD theme",
                        tint = palette.primaryGlow,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.panelBg)
                        .border(1.dp, palette.electricAccent.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (telemetry.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                        contentDescription = "Battery level ${telemetry.batteryPercent}%",
                        tint = if (telemetry.batteryPercent <= 20) EmergencyRed else palette.successGlow,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = StarlightWhite
                    )
                }

                if (isEmergencyStopped) {
                    Button(
                        onClick = onResumeSystem,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.successGlow,
                            contentColor = palette.voidBg
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("resume_system_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Resume LIMA AI",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RESUME", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Button(
                        onClick = onEmergencyStop,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmergencyRed.copy(alpha = 0.9f),
                            contentColor = StarlightWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("emergency_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Emergency Stop",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("STOP", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun SensitiveActionDialog(
    pending: PendingConfirmation,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val palette = LimaThemeColors.current
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = palette.deepSurface,
        titleContentColor = StarlightWhite,
        textContentColor = StarlightWhite,
        icon = {
            Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = "Security Confirmation",
                tint = palette.tertiaryAccent,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = pending.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = pending.description,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "LIMA AI requires your explicit approval before performing sensitive device or communication actions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.primaryGlow
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primaryGlow,
                    contentColor = palette.voidBg
                ),
                modifier = Modifier.testTag("confirm_sensitive_action_button")
            ) {
                Text("Authorize", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, EmergencyRed),
                modifier = Modifier.testTag("cancel_sensitive_action_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Cancel,
                    contentDescription = null,
                    tint = EmergencyRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Cancel", color = EmergencyRed)
            }
        }
    )
}
