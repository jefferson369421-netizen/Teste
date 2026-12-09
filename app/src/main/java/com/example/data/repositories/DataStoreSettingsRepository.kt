package com.example.data.repositories

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.config.AppConfig
import com.example.core.utils.SecurityHashUtils
import com.example.domain.entities.ActionButtonColor
import com.example.domain.entities.AppSettings
import com.example.domain.entities.BeepSoundProfile
import com.example.domain.entities.HardwareScannerBeepMode
import com.example.domain.entities.SaveButtonPosition
import com.example.domain.entities.SaveButtonSize
import com.example.domain.entities.SaveButtonVerticalPosition
import com.example.domain.entities.ThemeMode
import com.example.domain.entities.ThemePalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ct_settings_prefs",
)

class DataStoreSettingsRepository(
    private val context: Context,
) : SettingsRepository {

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cachedGuardHash: String = SecurityHashUtils.sha256("2222")

    init {
        repoScope.launch {
            context.settingsDataStore.data.collectLatest { prefs ->
                val stored = prefs[Keys.GUARD_PASS_HASH]
                if (!stored.isNullOrBlank()) {
                    cachedGuardHash = stored
                }
            }
        }
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PALETTE = stringPreferencesKey("theme_palette")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val SAVE_BTN_SIZE = stringPreferencesKey("save_button_size")
        val SAVE_BTN_POS = stringPreferencesKey("save_button_position")
        val SAVE_BTN_INLINE = booleanPreferencesKey("save_button_inline")
        val SAVE_BTN_VERTICAL_POS = stringPreferencesKey("save_button_vertical_position")
        val ACTION_BTN_COLOR = stringPreferencesKey("action_button_color")
        val ACTION_BTN_COLOR_STEPPER = booleanPreferencesKey("action_button_color_stepper")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val BEEP_SOUND_PROFILE = stringPreferencesKey("beep_sound_profile")
        val HARDWARE_BEEP_MODE = stringPreferencesKey("hardware_scanner_beep_mode")
        val APP_PIN_ENABLED = booleanPreferencesKey("app_pin_enabled")
        val APP_PIN_HASH = stringPreferencesKey("app_pin_hash")
        val GUARD_PASS_HASH = stringPreferencesKey("guard_password_hash")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val FIREBASE_ROOM_SLUG = stringPreferencesKey("firebase_room_slug")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }

    override val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
            val inlineLegacy = prefs[Keys.SAVE_BTN_INLINE] ?: true
            val verticalPos = prefs[Keys.SAVE_BTN_VERTICAL_POS]
                ?.let { runCatching { SaveButtonVerticalPosition.valueOf(it) }.getOrNull() }
                ?: if (inlineLegacy) SaveButtonVerticalPosition.INLINE else SaveButtonVerticalPosition.BOTTOM

            AppSettings(
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.DARK,
                palette = prefs[Keys.PALETTE]
                    ?.let { runCatching { ThemePalette.valueOf(it) }.getOrNull() }
                    ?: ThemePalette.INDIGO_TECH,
                fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f),
                saveButtonSize = prefs[Keys.SAVE_BTN_SIZE]
                    ?.let { runCatching { SaveButtonSize.valueOf(it) }.getOrNull() }
                    ?: SaveButtonSize.NORMAL,
                saveButtonPosition = prefs[Keys.SAVE_BTN_POS]
                    ?.let { runCatching { SaveButtonPosition.valueOf(it) }.getOrNull() }
                    ?: SaveButtonPosition.RIGHT,
                saveButtonInlineWithStepper = verticalPos == SaveButtonVerticalPosition.INLINE,
                saveButtonVerticalPosition = verticalPos,
                actionButtonColor = prefs[Keys.ACTION_BTN_COLOR]
                    ?.let { runCatching { ActionButtonColor.valueOf(it) }.getOrNull() }
                    ?: ActionButtonColor.GREEN,
                applyButtonColorToStepper = prefs[Keys.ACTION_BTN_COLOR_STEPPER] ?: false,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
                beepSoundProfile = prefs[Keys.BEEP_SOUND_PROFILE]
                    ?.let { runCatching { BeepSoundProfile.valueOf(it) }.getOrNull() }
                    ?: BeepSoundProfile.BIP_CAIXA,
                hardwareScannerBeepMode = prefs[Keys.HARDWARE_BEEP_MODE]
                    ?.let { runCatching { HardwareScannerBeepMode.valueOf(it) }.getOrNull() }
                    ?: HardwareScannerBeepMode.READER_ONLY,
                appPinEnabled = prefs[Keys.APP_PIN_ENABLED] ?: false,
                autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
                firebaseRoomSlug = prefs[Keys.FIREBASE_ROOM_SLUG] ?: "",
            )
    }

    override val hasCompletedOnboarding: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_DONE] ?: false
    }

    override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val current = settings.first()
        val updated = transform(current)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.PALETTE] = updated.palette.name
            prefs[Keys.FONT_SCALE] = updated.fontScale.coerceIn(0.85f, 1.35f)
            prefs[Keys.SAVE_BTN_SIZE] = updated.saveButtonSize.name
            prefs[Keys.SAVE_BTN_POS] = updated.saveButtonPosition.name
            prefs[Keys.SAVE_BTN_INLINE] = updated.saveButtonVerticalPosition == SaveButtonVerticalPosition.INLINE
            prefs[Keys.SAVE_BTN_VERTICAL_POS] = updated.saveButtonVerticalPosition.name
            prefs[Keys.ACTION_BTN_COLOR] = updated.actionButtonColor.name
            prefs[Keys.ACTION_BTN_COLOR_STEPPER] = updated.applyButtonColorToStepper
            prefs[Keys.SOUND_ENABLED] = updated.soundEnabled
            prefs[Keys.VIBRATION_ENABLED] = updated.vibrationEnabled
            prefs[Keys.BEEP_SOUND_PROFILE] = updated.beepSoundProfile.name
            prefs[Keys.HARDWARE_BEEP_MODE] = updated.hardwareScannerBeepMode.name
            prefs[Keys.APP_PIN_ENABLED] = updated.appPinEnabled
            prefs[Keys.AUTO_BACKUP_ENABLED] = updated.autoBackupEnabled
            prefs[Keys.FIREBASE_ROOM_SLUG] = updated.firebaseRoomSlug
        }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DONE] = completed
        }
    }

    override suspend fun verifyAppPin(pin: String): Boolean {
        val prefs = context.settingsDataStore.data.first()
        val storedHash = prefs[Keys.APP_PIN_HASH] ?: return false
        return SecurityHashUtils.sha256(pin) == storedHash
    }

    override suspend fun setAppPin(pin: String?) {
        context.settingsDataStore.edit { prefs ->
            if (pin.isNullOrBlank()) {
                prefs.remove(Keys.APP_PIN_HASH)
                prefs[Keys.APP_PIN_ENABLED] = false
            } else {
                prefs[Keys.APP_PIN_HASH] = SecurityHashUtils.sha256(pin)
                prefs[Keys.APP_PIN_ENABLED] = true
            }
        }
    }

    override suspend fun verifyGuardPassword(password: String): Boolean {
        val prefs = context.settingsDataStore.data.first()
        val storedHash = prefs[Keys.GUARD_PASS_HASH]
            ?: SecurityHashUtils.sha256("2222") // Padrão inicial configurável; substituído assim que o usuário altera
        cachedGuardHash = storedHash
        return SecurityHashUtils.sha256(password) == storedHash
    }

    override fun verifyGuardPasswordInstant(password: String): Boolean {
        return SecurityHashUtils.sha256(password) == cachedGuardHash
    }

    override suspend fun setGuardPassword(password: String): Boolean {
        val clean = password.trim()
        if (clean.length < AppConfig.MIN_GUARD_PASSWORD_LENGTH) return false
        val newHash = SecurityHashUtils.sha256(clean)
        cachedGuardHash = newHash
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.GUARD_PASS_HASH] = newHash
        }
        return true
    }
}
