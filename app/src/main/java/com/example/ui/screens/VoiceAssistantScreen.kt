package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatMessageEntity
import com.example.model.AssistantMood
import com.example.model.LimaSettings
import com.example.model.VoiceLanguage
import com.example.ui.components.HudGlassCard
import com.example.ui.components.VoiceWaveformBar
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.LimaThemeColors
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.StarlightWhite

@Composable
fun VoiceAssistantScreen(
    mood: AssistantMood,
    settings: LimaSettings,
    isListening: Boolean,
    isSpeaking: Boolean,
    voiceAmplitude: Float,
    partialTranscript: String,
    voiceError: String?,
    bengaliVoiceAvailable: Boolean,
    recentMessages: List<ChatMessageEntity>,
    onStartOrStopListening: () -> Unit,
    onInterruptSpeaking: () -> Unit,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onToggleContinuous: (Boolean) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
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
            text = "MULTILINGUAL VOICE CORE",
            style = MaterialTheme.typography.headlineLarge,
            color = palette.primaryGlow
        )
        Text(
            text = "Speak naturally in Bengali (বাংলা), Hindi (हिन्दी), or English. Microphone is active only when visibly engaged.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate
        )

        // Live Microphone Indicator Banner
        HudGlassCard(
            borderColor = if (isListening) palette.tertiaryAccent else palette.primaryGlow
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (isListening) palette.tertiaryAccent else MutedSlate)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isListening) "MICROPHONE LIVE — LISTENING" else "MICROPHONE STANDBY",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isListening) palette.tertiaryAccent else StarlightWhite
                    )
                }
                Text(
                    text = settings.voiceLanguage.nativeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primaryGlow
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            VoiceWaveformBar(mood = mood, amplitude = voiceAmplitude)
            Spacer(modifier = Modifier.height(10.dp))

            if (partialTranscript.isNotBlank()) {
                Text(
                    text = "\"$partialTranscript\"",
                    style = MaterialTheme.typography.titleMedium,
                    color = StarlightWhite
                )
            }
            if (!voiceError.isNullOrBlank()) {
                Text(
                    text = voiceError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmergencyRed
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartOrStopListening,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isListening) palette.tertiaryAccent else palette.primaryGlow,
                        contentColor = palette.voidBg
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("voice_screen_mic_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isListening) "STOP MIC" else "ACTIVATE VOICE",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onInterruptSpeaking,
                    enabled = isSpeaking,
                    border = BorderStroke(1.dp, if (isSpeaking) EmergencyRed else MutedSlate),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("voice_interrupt_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.VolumeOff,
                        contentDescription = "Interrupt Speaking",
                        tint = if (isSpeaking) EmergencyRed else MutedSlate
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "INTERRUPT",
                        color = if (isSpeaking) EmergencyRed else MutedSlate
                    )
                }
            }
        }

        // Language Selection
        HudGlassCard(borderColor = palette.electricAccent) {
            Text(
                text = "VOICE LANGUAGE",
                style = MaterialTheme.typography.labelLarge,
                color = palette.primaryGlow
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceLanguage.entries.forEach { lang ->
                    val selected = settings.voiceLanguage == lang
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectLanguage(lang) },
                        label = {
                            Text(
                                text = lang.nativeLabel,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.primaryGlow.copy(alpha = 0.25f),
                            selectedLabelColor = palette.primaryGlow,
                            containerColor = palette.panelBg
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.RecordVoiceOver,
                    contentDescription = null,
                    tint = if (bengaliVoiceAvailable) palette.successGlow else palette.secondaryGlow,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (bengaliVoiceAvailable) {
                        "Natural Bengali TTS voice pack detected on device."
                    } else {
                        "Bengali TTS pack not installed on this device; LIMA uses device TTS fallback."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate
                )
            }
        }

        // Continuous Mode & Wake Word
        HudGlassCard(borderColor = palette.secondaryGlow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Continuous Conversation Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = StarlightWhite
                    )
                    Text(
                        text = "Automatically re-arms mic after LIMA finishes speaking.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
                Switch(
                    checked = settings.continuousListening,
                    onCheckedChange = onToggleContinuous,
                    modifier = Modifier.testTag("continuous_mode_switch")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Wake Word Gate (\"Lima\" / \"লিমা\" / \"लीमा\")",
                        style = MaterialTheme.typography.titleMedium,
                        color = StarlightWhite
                    )
                    Text(
                        text = "In Continuous Mode, execute commands only when addressed by name.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
                Switch(
                    checked = settings.wakeWordEnabled,
                    onCheckedChange = onToggleWakeWord,
                    modifier = Modifier.testTag("wake_word_switch")
                )
            }
        }

        // Recent Voice Transcript History
        HudGlassCard(borderColor = palette.border) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = palette.primaryGlow,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "RECENT VOICE EXCHANGES",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primaryGlow
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (recentMessages.isEmpty()) {
                Text(
                    text = "Tap Activate Voice and say \"Lima, YouTube kholo\" or \"Volume kam karo\".",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate
                )
            } else {
                recentMessages.takeLast(6).forEach { msg ->
                    Text(
                        text = "${if (msg.isUser) "YOU" else "LIMA"}: ${msg.text}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (msg.isUser) palette.primaryGlow else StarlightWhite,
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }
            }
        }
    }
}
