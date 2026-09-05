package com.example.elderlydialer.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.elderlydialer.config.SortMode
import com.example.elderlydialer.config.ThemeMode
import com.example.elderlydialer.ui.components.AppTopBar
import com.example.elderlydialer.ui.components.LargeButton
import com.example.elderlydialer.ui.components.LoadingState
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigateToAdvanced: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    SettingsScreenContent(
        state = state,
        onBackClick = onBack,
        onNavigateToAdvanced = onNavigateToAdvanced,
        onThemeSelected = viewModel::setThemeMode,
        onLargeGridChanged = viewModel::setLargeGridEnabled,
        onKeypadSoundChanged = viewModel::setKeypadSoundEnabled,
        onKeypadVibrationChanged = viewModel::setKeypadVibrationEnabled,
        onSortModeSelected = viewModel::setSortMode
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenContent(
    state: SettingsUiState,
    onBackClick: () -> Unit,
    onNavigateToAdvanced: () -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onLargeGridChanged: (Boolean) -> Unit,
    onKeypadSoundChanged: (Boolean) -> Unit,
    onKeypadVibrationChanged: (Boolean) -> Unit,
    onSortModeSelected: (SortMode) -> Unit
) {
    Scaffold(
        topBar = {
            AppTopBar(
                title = "Settings",
                onBackClick = onBackClick
            )
        }
    ) { paddingValues ->
        if (state.isLoading) {
            LoadingState()
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsSectionTitle("General")

                val controlsEnabled = !state.isAdvancedModeActive

                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (controlsEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ChoiceButton(
                        text = "System",
                        selected = state.themeMode == ThemeMode.SYSTEM,
                        onClick = { if (controlsEnabled) onThemeSelected(ThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f)
                    )

                    ChoiceButton(
                        text = "Light",
                        selected = state.themeMode == ThemeMode.LIGHT,
                        onClick = { if (controlsEnabled) onThemeSelected(ThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f)
                    )

                    ChoiceButton(
                        text = "Dark",
                        selected = state.themeMode == ThemeMode.DARK,
                        onClick = { if (controlsEnabled) onThemeSelected(ThemeMode.DARK) },
                        modifier = Modifier.weight(1f)
                    )
                }

                SettingSwitchRow(
                    label = "Large grid mode",
                    description = "Show larger contact cards with fewer columns.",
                    checked = state.largeGridEnabled,
                    onCheckedChange = { if (controlsEnabled) onLargeGridChanged(it) }
                )

                SettingsSectionTitle("Dialer")

                SettingSwitchRow(
                    label = "Keypad sound",
                    description = "Play a sound when pressing dial pad keys.",
                    checked = state.keypadSoundEnabled,
                    onCheckedChange = { if (controlsEnabled) onKeypadSoundChanged(it) }
                )

                SettingSwitchRow(
                    label = "Keypad vibration",
                    description = "Vibrate when pressing dial pad keys.",
                    checked = state.keypadVibrationEnabled,
                    onCheckedChange = { if (controlsEnabled) onKeypadVibrationChanged(it) }
                )

                SettingsSectionTitle("Contacts")

                Text(
                    text = "Default sort mode",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (controlsEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ChoiceButton(
                        text = "A-Z",
                        selected = state.sortMode == SortMode.ALPHABETICAL,
                        onClick = { if (controlsEnabled) onSortModeSelected(SortMode.ALPHABETICAL) },
                        modifier = Modifier.weight(1f)
                    )

                    ChoiceButton(
                        text = "Frequency",
                        selected = state.sortMode == SortMode.FREQUENCY,
                        onClick = { if (controlsEnabled) onSortModeSelected(SortMode.FREQUENCY) },
                        modifier = Modifier.weight(1f)
                    )
                }

                SettingsSectionTitle("Modes")

                LargeButton(
                    text = "Advanced Settings & Modes",
                    onClick = onNavigateToAdvanced
                )

                SettingsSectionTitle("Privacy")

                Text(
                    text = "All contacts, call history, and settings stay on this phone. No analytics, no cloud sync, no accounts.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
fun SettingSwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onCheckedChange(!checked) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = null
        )
    }
}

@Composable
fun ChoiceButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
fun SettingsScreenContentPreview() {
    ElderlyDialerTheme {
        SettingsScreenContent(
            state = SettingsUiState(
                isLoading = false
            ),
            onBackClick = {},
            onNavigateToAdvanced = {},
            onThemeSelected = {},
            onLargeGridChanged = {},
            onKeypadSoundChanged = {},
            onKeypadVibrationChanged = {},
            onSortModeSelected = {}
        )
    }
}