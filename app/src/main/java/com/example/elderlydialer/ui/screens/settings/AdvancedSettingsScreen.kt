package com.example.elderlydialer.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.elderlydialer.config.SettingsMode
import com.example.elderlydialer.ui.components.AppTopBar
import com.example.elderlydialer.ui.components.AutoSizeText
import androidx.compose.foundation.layout.ColumnScope

@Composable
fun AdvancedSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsModeViewModel = hiltViewModel()
) {
    val modes by viewModel.modes.collectAsState()
    val activeModeId by viewModel.activeModeId.collectAsState()

    var editingMode by remember { mutableStateOf<SettingsMode?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(
            title = "Advanced Settings",
            onBackClick = onBack
        )

        if (editingMode != null) {
            ModeEditor(
                mode = editingMode!!,
                onSave = { mode ->
                    viewModel.updateMode(mode)
                    editingMode = null
                },
                onCancel = { editingMode = null }
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Select a mode to apply:",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                modes.forEach { mode ->
                    val isActive = mode.id == activeModeId

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isActive) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                            .border(
                                width = if (isActive) 2.dp else 1.dp,
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { viewModel.setActiveMode(mode.id) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            AutoSizeText(
                                text = mode.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = "Press: ${mode.longPressCallMs}ms | Edit: ${mode.longPressEditMs}ms | Grid: ${mode.gridColumns} cols",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        if (!mode.isBuiltIn) {
                            IconButton(onClick = { viewModel.deleteMode(mode.id) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete mode",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        if (mode.isBuiltIn) {
                            IconButton(onClick = { viewModel.resetMode(mode.id) }) {
                                Icon(
                                    Icons.Default.RestartAlt,
                                    contentDescription = "Reset mode",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { editingMode = mode },
                            modifier = Modifier.height(40.dp)
                        ) {
                            Text("Edit", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (modes.size < 3) {
                    Button(
                        onClick = { viewModel.addCustomMode() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add Custom Mode (${modes.size}/3)")
                    }
                }
            }
        }
    }
}

@Composable
fun ColumnScope.ModeEditor(
    mode: SettingsMode,
    onSave: (SettingsMode) -> Unit,
    onCancel: () -> Unit
) {
    var editMode by remember { mutableStateOf(mode) }

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Editing: ${editMode.name}",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        // Long press call duration
        Column {
            Text("Long press to call: ${editMode.longPressCallMs}ms",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface)
            Slider(
                value = editMode.longPressCallMs.toFloat(),
                onValueChange = { editMode = editMode.copy(longPressCallMs = it.toLong()) },
                valueRange = 300f..3000f,
                steps = 26
            )
        }

        // Long press edit duration
        Column {
            Text("Long press to edit: ${editMode.longPressEditMs}ms",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface)
            Slider(
                value = editMode.longPressEditMs.toFloat(),
                onValueChange = { editMode = editMode.copy(longPressEditMs = it.toLong()) },
                valueRange = 1000f..8000f,
                steps = 69
            )
        }

        // Grid columns
        Column {
            Text("Grid columns: ${editMode.gridColumns}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface)
            Slider(
                value = editMode.gridColumns.toFloat(),
                onValueChange = { editMode = editMode.copy(gridColumns = it.toInt()) },
                valueRange = 2f..5f,
                steps = 2
            )
        }

        // Keypad sound
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Keypad sound", style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface)
            Switch(
                checked = editMode.keypadSoundEnabled,
                onCheckedChange = { editMode = editMode.copy(keypadSoundEnabled = it) }
            )
        }

        // Keypad vibration
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Keypad vibration", style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface)
            Switch(
                checked = editMode.keypadVibrationEnabled,
                onCheckedChange = { editMode = editMode.copy(keypadVibrationEnabled = it) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = { onSave(editMode) },
                modifier = Modifier.weight(1f)
            ) {
                Text("Save")
            }
        }
    }
}