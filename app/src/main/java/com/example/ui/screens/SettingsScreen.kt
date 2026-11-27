package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.prefs.KeyboardInputMode
import com.example.data.local.prefs.LanguageLayout
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CoralError
import com.example.ui.theme.KeyboardThemeStyle
import com.example.ui.viewmodel.TypingMasterUiState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: TypingMasterUiState,
    statusBanner: String?,
    onClearBanner: () -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetKeyboardTheme: (KeyboardThemeStyle) -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetVibrationEnabled: (Boolean) -> Unit,
    onSetHintsEnabled: (Boolean) -> Unit,
    onSetLanguageLayout: (LanguageLayout) -> Unit,
    onSetAccuracyThreshold: (Int) -> Unit,
    onSetDailyGoalMinutes: (Int) -> Unit,
    onSetDefaultKeyboard: (KeyboardInputMode) -> Unit,
    onSetAutoDetectExternalKeyboard: (Boolean) -> Unit,
    onSetShowExternalKeyGuide: (Boolean) -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var exportedJson by remember { mutableStateOf<String?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("Settings", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Personalize themes, feedback, learning goals & local backups",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (statusBanner != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = statusBanner,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onClearBanner) { Text("OK") }
                        }
                    }
                }
            }

            // App Theme
            item {
                SettingsSectionCard(title = "Appearance") {
                    Text("App Theme", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.settings.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Keyboard Theme", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KeyboardThemeStyle.entries.forEach { style ->
                            FilterChip(
                                selected = state.settings.keyboardTheme == style,
                                onClick = { onSetKeyboardTheme(style) },
                                label = { Text(style.displayName) },
                                modifier = Modifier.testTag("kb_theme_${style.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Feedback & Hints
            item {
                SettingsSectionCard(title = "Typing Feedback & Hints") {
                    SettingsToggleRow(
                        title = "Key Click Sound",
                        subtitle = "Audio tone feedback for keystrokes & mistakes",
                        checked = state.settings.soundEnabled,
                        tag = "toggle_sound",
                        onCheckedChange = onSetSoundEnabled
                    )
                    SettingsToggleRow(
                        title = "Haptic Vibration",
                        subtitle = "Subtle tactile pulse on keypress",
                        checked = state.settings.vibrationEnabled,
                        tag = "toggle_vibration",
                        onCheckedChange = onSetVibrationEnabled
                    )
                    SettingsToggleRow(
                        title = "Finger Zone Hints",
                        subtitle = "Color-coded touch-typing finger strips on keys",
                        checked = state.settings.hintsEnabled,
                        tag = "toggle_hints",
                        onCheckedChange = onSetHintsEnabled
                    )
                }
            }

            // Language & Keyboard Mode
            item {
                SettingsSectionCard(title = "Keyboard & Language") {
                    Text("Layout Language", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LanguageLayout.entries.forEach { layout ->
                            FilterChip(
                                selected = state.settings.languageLayout == layout,
                                onClick = { onSetLanguageLayout(layout) },
                                label = { Text(layout.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Default Input Keyboard", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KeyboardInputMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.settings.defaultKeyboard == mode,
                                onClick = { onSetDefaultKeyboard(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("kb_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    SettingsToggleRow(
                        title = "Auto-Detect External Keyboard",
                        subtitle = "Automatically switch to External mode when a physical keyboard is typed on",
                        checked = state.settings.autoDetectExternalKeyboard,
                        tag = "toggle_auto_external",
                        onCheckedChange = onSetAutoDetectExternalKeyboard
                    )
                    SettingsToggleRow(
                        title = "External Keyboard Visual Guide",
                        subtitle = "Show live next-key finger guide and keystroke flash on screen",
                        checked = state.settings.showExternalKeyGuide,
                        tag = "toggle_external_guide",
                        onCheckedChange = onSetShowExternalKeyGuide
                    )
                }
            }

            // Learning Goals
            item {
                SettingsSectionCard(title = "Learning Thresholds") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Chapter Unlock Accuracy Threshold: ${state.settings.accuracyThreshold}%",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = state.settings.accuracyThreshold.toFloat(),
                            onValueChange = { onSetAccuracyThreshold(it.roundToInt()) },
                            valueRange = 70f..98f,
                            steps = 27
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Daily Practice Goal: ${state.settings.dailyGoalMinutes} min/day",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = state.settings.dailyGoalMinutes.toFloat(),
                            onValueChange = { onSetDailyGoalMinutes(it.roundToInt()) },
                            valueRange = 5f..60f,
                            steps = 10
                        )
                    }
                }
            }

            // Local Backup & Reset
            item {
                SettingsSectionCard(title = "Data & Backup (Offline)") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    exportedJson = onExportJson()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_progress_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Upload, contentDescription = null)
                            Spacer(modifier = Modifier.padding(2.dp))
                            Text("Export")
                        }
                        OutlinedButton(
                            onClick = {
                                importText = ""
                                showImportDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_progress_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null)
                            Spacer(modifier = Modifier.padding(2.dp))
                            Text("Import")
                        }
                    }

                    Button(
                        onClick = { showResetDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_progress_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralError.copy(alpha = 0.14f),
                            contentColor = CoralError
                        )
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.padding(3.dp))
                        Text("Reset All Progress", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    // Export Dialog
    exportedJson?.let { json ->
        AlertDialog(
            onDismissRequest = { exportedJson = null },
            title = { Text("Exported Backup JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Copy or share this JSON backup to restore your lessons, tests, games, and settings anytime.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = json,
                        onValueChange = {},
                        readOnly = true,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(json))
                        exportedJson = null
                    }
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null)
                    Spacer(modifier = Modifier.padding(2.dp))
                    Text("Copy")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, json)
                                putExtra(Intent.EXTRA_SUBJECT, "Typing Master Progress Backup")
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Export Typing Master Progress"))
                        }
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(modifier = Modifier.padding(2.dp))
                        Text("Share")
                    }
                    TextButton(onClick = { exportedJson = null }) {
                        Text("Close")
                    }
                }
            }
        )
    }

    // Import Dialog
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Progress JSON") },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text("Paste exported JSON here") },
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportJson(importText)
                        showImportDialog = false
                    },
                    enabled = importText.isNotBlank()
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Reset Confirmation Dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset All Progress?") },
            text = {
                Text("This will erase all completed chapters, timed test history, game high scores, and streaks. Settings will remain intact.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetProgress()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralError)
                ) {
                    Text("Reset Progress")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
