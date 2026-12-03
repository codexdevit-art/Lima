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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatMessageEntity
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.HoloBorder
import com.example.ui.theme.HoloPanel
import com.example.ui.theme.HoloPanelElevated
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.VoidBlack

@Composable
fun AiChatScreen(
    messages: List<ChatMessageEntity>,
    streamingReply: String,
    isThinking: Boolean,
    errorMessage: String?,
    onSendChat: (String) -> Unit,
    onRunCommand: (String) -> Unit,
    onVoiceTap: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingReply) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(VoidBlack, DeepSpace, VoidBlack)))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "LIMA NEURAL CHAT",
                    style = MaterialTheme.typography.headlineLarge,
                    color = NeonCyan
                )
                Text(
                    text = "Streaming Gemini Brain • Bengali, Hindi & English",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )
            }
            IconButton(
                onClick = onClearHistory,
                modifier = Modifier.testTag("clear_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteSweep,
                    contentDescription = "Clear conversation history",
                    tint = NeonPink
                )
            }
        }

        if (errorMessage != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = EmergencyRed.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, EmergencyRed)
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmergencyRed,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && streamingReply.isBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = HoloPanel.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "LIMA Neural Link Active",
                                style = MaterialTheme.typography.titleLarge,
                                color = StarlightWhite
                            )
                            Text(
                                text = "Ask anything in বাংলা, हिन्दी, or English, or issue device commands like \"YouTube par Arijit Singh songs search karo\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubble(message = msg)
            }

            if (streamingReply.isNotBlank()) {
                item {
                    ChatBubble(
                        message = ChatMessageEntity(
                            isUser = false,
                            text = streamingReply,
                            actionBadge = "STREAMING"
                        )
                    )
                }
            } else if (isThinking) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = NeonCyan,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LIMA is thinking...",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledIconButton(
                onClick = onVoiceTap,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = HoloPanelElevated,
                    contentColor = NeonCyan
                ),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Filled.Mic, contentDescription = "Voice Input")
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        "Message LIMA AI...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                },
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = HoloBorder,
                    focusedTextColor = StarlightWhite,
                    unfocusedTextColor = StarlightWhite,
                    focusedContainerColor = HoloPanel.copy(alpha = 0.7f),
                    unfocusedContainerColor = HoloPanel.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field")
            )

            FilledIconButton(
                onClick = {
                    val text = inputText.trim()
                    if (text.isNotEmpty()) {
                        if (text.lowercase().startsWith("lima") ||
                            text.contains("kholo", ignoreCase = true) ||
                            text.contains("search", ignoreCase = true) ||
                            text.contains("volume", ignoreCase = true) ||
                            text.contains("flashlight", ignoreCase = true)
                        ) {
                            onRunCommand(text)
                        } else {
                            onSendChat(text)
                        }
                        inputText = ""
                    }
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = NeonCyan,
                    contentColor = VoidBlack
                ),
                modifier = Modifier
                    .size(50.dp)
                    .testTag("chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Message")
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessageEntity) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 330.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            color = if (message.isUser) ElectricBlue.copy(alpha = 0.28f) else HoloPanel.copy(alpha = 0.9f),
            border = BorderStroke(
                1.dp,
                if (message.isUser) NeonCyan.copy(alpha = 0.65f) else NeonPurple.copy(alpha = 0.55f)
            )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (message.actionBadge.isNotBlank()) {
                    Text(
                        text = message.actionBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonPink
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = StarlightWhite
                )
            }
        }
    }
}
