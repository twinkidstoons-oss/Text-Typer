package com.example.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.KeyboardThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class KeyboardInputMode(val label: String) {
    VIRTUAL("In-App Virtual"),
    NATIVE("Native Mobile"),
    EXTERNAL("External / Physical")
}

enum class LanguageLayout(val label: String, val code: String) {
    US_QWERTY("English (US QWERTY)", "en-US"),
    UK_QWERTY("English (UK QWERTY)", "en-GB")
}

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val keyboardTheme: KeyboardThemeStyle = KeyboardThemeStyle.INDIGO_GLOW,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val hintsEnabled: Boolean = true,
    val languageLayout: LanguageLayout = LanguageLayout.US_QWERTY,
    val accuracyThreshold: Int = 85,
    val dailyGoalMinutes: Int = 15,
    val defaultKeyboard: KeyboardInputMode = KeyboardInputMode.VIRTUAL,
    val autoDetectExternalKeyboard: Boolean = true,
    val showExternalKeyGuide: Boolean = true
)

private val Context.typingSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "typing_master_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val KEYBOARD_THEME = stringPreferencesKey("keyboard_theme")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val HINTS_ENABLED = booleanPreferencesKey("hints_enabled")
        val LANGUAGE_LAYOUT = stringPreferencesKey("language_layout")
        val ACCURACY_THRESHOLD = intPreferencesKey("accuracy_threshold")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val DEFAULT_KEYBOARD = stringPreferencesKey("default_keyboard")
        val AUTO_DETECT_EXTERNAL = booleanPreferencesKey("auto_detect_external")
        val SHOW_EXTERNAL_KEY_GUIDE = booleanPreferencesKey("show_external_key_guide")
    }

    val settingsFlow: Flow<AppSettings> = context.typingSettingsDataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.SYSTEM,
            keyboardTheme = prefs[Keys.KEYBOARD_THEME]?.let { runCatching { KeyboardThemeStyle.valueOf(it) }.getOrNull() }
                ?: KeyboardThemeStyle.INDIGO_GLOW,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            hintsEnabled = prefs[Keys.HINTS_ENABLED] ?: true,
            languageLayout = prefs[Keys.LANGUAGE_LAYOUT]?.let { runCatching { LanguageLayout.valueOf(it) }.getOrNull() }
                ?: LanguageLayout.US_QWERTY,
            accuracyThreshold = (prefs[Keys.ACCURACY_THRESHOLD] ?: 85).coerceIn(70, 98),
            dailyGoalMinutes = (prefs[Keys.DAILY_GOAL_MINUTES] ?: 15).coerceIn(5, 60),
            defaultKeyboard = prefs[Keys.DEFAULT_KEYBOARD]?.let { runCatching { KeyboardInputMode.valueOf(it) }.getOrNull() }
                ?: KeyboardInputMode.VIRTUAL,
            autoDetectExternalKeyboard = prefs[Keys.AUTO_DETECT_EXTERNAL] ?: true,
            showExternalKeyGuide = prefs[Keys.SHOW_EXTERNAL_KEY_GUIDE] ?: true
        )
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        context.typingSettingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateKeyboardTheme(style: KeyboardThemeStyle) {
        context.typingSettingsDataStore.edit { it[Keys.KEYBOARD_THEME] = style.name }
    }

    suspend fun updateSoundEnabled(enabled: Boolean) {
        context.typingSettingsDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun updateVibrationEnabled(enabled: Boolean) {
        context.typingSettingsDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun updateHintsEnabled(enabled: Boolean) {
        context.typingSettingsDataStore.edit { it[Keys.HINTS_ENABLED] = enabled }
    }

    suspend fun updateLanguageLayout(layout: LanguageLayout) {
        context.typingSettingsDataStore.edit { it[Keys.LANGUAGE_LAYOUT] = layout.name }
    }

    suspend fun updateAccuracyThreshold(threshold: Int) {
        context.typingSettingsDataStore.edit {
            it[Keys.ACCURACY_THRESHOLD] = threshold.coerceIn(70, 98)
        }
    }

    suspend fun updateDailyGoalMinutes(minutes: Int) {
        context.typingSettingsDataStore.edit {
            it[Keys.DAILY_GOAL_MINUTES] = minutes.coerceIn(5, 60)
        }
    }

    suspend fun updateDefaultKeyboard(mode: KeyboardInputMode) {
        context.typingSettingsDataStore.edit { it[Keys.DEFAULT_KEYBOARD] = mode.name }
    }

    suspend fun updateAutoDetectExternalKeyboard(enabled: Boolean) {
        context.typingSettingsDataStore.edit { it[Keys.AUTO_DETECT_EXTERNAL] = enabled }
    }

    suspend fun updateShowExternalKeyGuide(enabled: Boolean) {
        context.typingSettingsDataStore.edit { it[Keys.SHOW_EXTERNAL_KEY_GUIDE] = enabled }
    }

    suspend fun applyAll(settings: AppSettings) {
        context.typingSettingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.KEYBOARD_THEME] = settings.keyboardTheme.name
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.VIBRATION_ENABLED] = settings.vibrationEnabled
            prefs[Keys.HINTS_ENABLED] = settings.hintsEnabled
            prefs[Keys.LANGUAGE_LAYOUT] = settings.languageLayout.name
            prefs[Keys.ACCURACY_THRESHOLD] = settings.accuracyThreshold.coerceIn(70, 98)
            prefs[Keys.DAILY_GOAL_MINUTES] = settings.dailyGoalMinutes.coerceIn(5, 60)
            prefs[Keys.DEFAULT_KEYBOARD] = settings.defaultKeyboard.name
            prefs[Keys.AUTO_DETECT_EXTERNAL] = settings.autoDetectExternalKeyboard
            prefs[Keys.SHOW_EXTERNAL_KEY_GUIDE] = settings.showExternalKeyGuide
        }
    }

    suspend fun resetToDefaults() {
        applyAll(AppSettings())
    }
}
