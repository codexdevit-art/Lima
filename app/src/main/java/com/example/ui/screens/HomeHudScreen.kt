package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AssistantMood
import com.example.model.DeviceTelemetry
import com.example.ui.components.HudGlassCard
import com.example.ui.components.LimaHologramCanvas
import com.example.ui.components.VoiceWaveformBar
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.HoloBorder
import com.example.ui.theme.HoloPanel
import com.example.ui.theme.MatrixGreen
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.VoidBlack

@Composable
fun HomeHudScreen(
    mood: AssistantMood,
    voiceAmplitude: Float,
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    clockTime: String,
    clockDate: String,
    telemetry: DeviceTelemetry,
    statusLine: String,
    partialTranscript: String,
    errorMessage: String?,
    onVoiceTrigger: () -> Unit,
    onInterruptSpeaking: () -> Unit,
    onSubmitCommand: (String) -> Unit,
    onOpenApps: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var quickInput by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(VoidBlack, DeepSpace, VoidBlack)
                )
            )
            .verticalScroll(scrollState)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Live Clock, Date & Device Telemetry HUD Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = clockTime.ifBlank { "00:00:00" },
                    style = MaterialTheme.typography.displayMedium,
                    color = NeonCyan
                )
                Text(
                    text = clockDate,
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Wifi,
                        contentDescription = telemetry.networkStatus,
                        tint = NeonCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = telemetry.networkStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = StarlightWhite
                    )
                }
                Text(
                    text = if (telemetry.accessibilityEnabled) "AUTO-BRIDGE: ARMED" else "AUTO-BRIDGE: STANDBY",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (telemetry.accessibilityEnabled) MatrixGreen else NeonPurple
                )
                Text(
                    text = "VOL ${telemetry.volumePercent}% • ${if (telemetry.torchOn) "TORCH ON" else "TORCH OFF"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )
            }
        }

        // 2. Full-Body 3D Hologram Robot Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(370.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.radialGradient(
                        listOf(
                            HoloPanel.copy(alpha = 0.65f),
                            VoidBlack.copy(alpha = 0.95f)
                        )
                    )
                )
        ) {
            LimaHologramCanvas(
                mood = mood,
                voiceAmplitude = voiceAmplitude,
                modifier = Modifier.fillMaxSize()
            )

            // Top-left Core Status Pill
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(50),
                color = VoidBlack.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
            ) {
                Text(
                    text = "3D PARTICLE MATRIX • DRAG TO ORBIT",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            // Floating Voice Orb Button at Bottom Center of Hologram
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledIconButton(
                    onClick = onVoiceTrigger,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isListening) NeonPink else NeonCyan,
                        contentColor = VoidBlack
                    ),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("home_voice_activate_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = if (isListening) "Stop Listening" else "Activate Voice Assistant",
                        modifier = Modifier.size(28.dp)
                    )
                }

                if (isSpeaking) {
                    FilledIconButton(
                        onClick = onInterruptSpeaking,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = EmergencyRed,
                            contentColor = StarlightWhite
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_interrupt_tts_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VolumeOff,
                            contentDescription = "Interrupt LIMA speaking"
                        )
                    }
                }
            }
        }

        // 3. Reactive Voice Waveform + Status Line
        HudGlassCard(
            borderColor = if (errorMessage != null) EmergencyRed else NeonCyan,
            contentPadding = PaddingValues(12.dp)
        ) {
            VoiceWaveformBar(
                mood = mood,
                amplitude = voiceAmplitude
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when {
                    errorMessage != null -> "ERROR: $errorMessage"
                    partialTranscript.isNotBlank() -> "HEARING: \"$partialTranscript\""
                    isThinking -> "NEURAL CORE: Interpreting multilingual intent..."
                    else -> statusLine
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (errorMessage != null) EmergencyRed else StarlightWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 4. Quick Multilingual Command Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = quickInput,
                onValueChange = { quickInput = it },
                placeholder = {
                    Text(
                        "Ask LIMA in বাংলা, हिन्दी, or English...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = HoloBorder,
                    focusedTextColor = StarlightWhite,
                    unfocusedTextColor = StarlightWhite,
                    focusedContainerColor = HoloPanel.copy(alpha = 0.6f),
                    unfocusedContainerColor = HoloPanel.copy(alpha = 0.4f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_command_input")
            )
            FilledIconButton(
                onClick = {
                    if (quickInput.isNotBlank()) {
                        onSubmitCommand(quickInput)
                        quickInput = ""
                    }
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = ElectricBlue,
                    contentColor = StarlightWhite
                ),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("home_send_command_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send command"
                )
            }
        }

        // 5. Multilingual Example Command Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val samples = listOf(
                "Lima, YouTube kholo",
                "YouTube par Arijit Singh songs search karo",
                "Volume kam karo",
                "আমার জন্য আজকের একটা প্রোডাক্টিভিটি টিপস দাও",
                "Turn flashlight on"
            )
            samples.forEach { sample ->
                AssistChip(
                    onClick = { onSubmitCommand(sample) },
                    label = {
                        Text(
                            text = sample,
                            style = MaterialTheme.typography.labelSmall,
                            color = StarlightWhite
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = HoloPanel
                    ),
                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.55f))
                )
            }
        }

        // 6. Direct Subsystem Modules (Apps, AI Memory, Settings)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SubsystemTile(
                icon = Icons.Filled.Apps,
                title = "Apps",
                accent = NeonCyan,
                onClick = onOpenApps,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_nav_apps")
            )
            SubsystemTile(
                icon = Icons.Filled.Memory,
                title = "AI Memory",
                accent = NeonPurple,
                onClick = onOpenMemory,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_nav_memory")
            )
            SubsystemTile(
                icon = Icons.Filled.Settings,
                title = "Settings",
                accent = NeonPink,
                onClick = onOpenSettings,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_nav_settings")
            )
        }
    }
}

@Composable
private fun SubsystemTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = HoloPanel.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = StarlightWhite,
                maxLines = 1
            )
        }
    }
}
