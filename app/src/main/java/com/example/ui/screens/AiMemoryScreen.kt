package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AiMemoryEntity
import com.example.ui.components.HudGlassCard
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.HoloBorder
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.VoidBlack

@Composable
fun AiMemoryScreen(
    memoryEnabled: Boolean,
    memories: List<AiMemoryEntity>,
    onToggleMemoryEnabled: (Boolean) -> Unit,
    onAddMemory: (category: String, content: String) -> Unit,
    onToggleMemoryItem: (id: Long, enabled: Boolean) -> Unit,
    onDeleteMemoryItem: (id: Long) -> Unit,
    onClearAllMemories: () -> Unit,
    onClearChatHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var newCategory by remember { mutableStateOf("Preference") }
    var newContent by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(VoidBlack, DeepSpace, VoidBlack)))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("AI MEMORY VAULT", style = MaterialTheme.typography.headlineLarge, color = NeonCyan)
                Text(
                    "Stored privately on your device with full user control.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )
            }
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
                modifier = Modifier.testTag("add_memory_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add")
            }
        }

        HudGlassCard(borderColor = NeonPurple) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enable AI Memory Context", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                    Text(
                        "When enabled, active memories personalize LIMA's responses.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
                Switch(
                    checked = memoryEnabled,
                    onCheckedChange = onToggleMemoryEnabled,
                    modifier = Modifier.testTag("memory_master_switch")
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onClearAllMemories,
                    border = BorderStroke(1.dp, EmergencyRed),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = EmergencyRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Wipe Memory", color = EmergencyRed)
                }
                OutlinedButton(
                    onClick = onClearChatHistory,
                    border = BorderStroke(1.dp, NeonPink),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Wipe Chat", color = NeonPink)
                }
            }
        }

        if (memories.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Memory, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(40.dp))
                    Text(
                        "No memories saved yet.",
                        style = MaterialTheme.typography.titleMedium,
                        color = StarlightWhite
                    )
                    Text(
                        "Say \"Remember that my favorite artist is Arijit Singh\" or tap Add above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(memories, key = { it.id }) { mem ->
                    HudGlassCard(borderColor = if (mem.isEnabled) NeonCyan else HoloBorder) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mem.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = NeonPurple)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(mem.content, style = MaterialTheme.typography.bodyLarge, color = StarlightWhite)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = mem.isEnabled,
                                    onCheckedChange = { onToggleMemoryItem(mem.id, it) }
                                )
                                IconButton(onClick = { onDeleteMemoryItem(mem.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete memory", tint = EmergencyRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = DeepSpace,
            title = { Text("Add AI Memory", color = StarlightWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newCategory,
                        onValueChange = { newCategory = it },
                        label = { Text("Category") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newContent,
                        onValueChange = { newContent = it },
                        label = { Text("Memory fact or preference") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newContent.isNotBlank()) {
                            onAddMemory(newCategory, newContent)
                            newContent = ""
                            showAddDialog = false
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
