package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.security.SecureTokenCrypto
import com.example.domain.model.FileUploadPolicy
import com.example.domain.model.LayoutDirectionMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.formStudioDataStore: DataStore<Preferences> by preferencesDataStore(name = "formstudio_settings")

enum class ThemeModePreference(val labelAr: String) {
    SYSTEM("تلقائي (النظام)"),
    LIGHT("فاتح"),
    DARK("داكن")
}

data class AppSettings(
    val gasWebAppUrl: String = "",
    val adminToken: String = "",
    val adminTokenNeedsReset: Boolean = false,
    val shortUrlEnabled: Boolean = true,
    val defaultMaxFiles: Int = 3,
    val defaultMaxFileMb: Int = 10,
    val defaultAllowedExtensions: String = FileUploadPolicy.DEFAULT_ALLOWED_EXTENSIONS.joinToString(", "),
    val uiDirection: LayoutDirectionMode = LayoutDirectionMode.RTL,
    val themeMode: ThemeModePreference = ThemeModePreference.SYSTEM,
    val favoriteThemeIds: Set<String> = emptySet(),
    val recentThemeIds: List<String> = emptyList(),
    val lastPingAtMs: Long = 0L
) {
    val isBackendConfigured: Boolean
        get() = gasWebAppUrl.isNotBlank() && adminToken.isNotBlank()

    fun buildDefaultFilePolicy(): FileUploadPolicy {
        val parsed = defaultAllowedExtensions
            .split(',')
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() && it !in FileUploadPolicy.BLOCKED_EXTENSIONS }
            .distinct()
        return FileUploadPolicy(
            maxFiles = defaultMaxFiles.coerceIn(1, 10),
            maxFileSizeMb = defaultMaxFileMb.coerceIn(1, 25),
            allowedExtensions = parsed.ifEmpty { FileUploadPolicy.DEFAULT_ALLOWED_EXTENSIONS }
        )
    }
}

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val GAS_URL = stringPreferencesKey("gas_web_app_url")
        val ADMIN_TOKEN_ENC = stringPreferencesKey("admin_token_encrypted")
        val SHORT_URL_ENABLED = booleanPreferencesKey("short_url_enabled")
        val MAX_FILES = intPreferencesKey("default_max_files")
        val MAX_FILE_MB = intPreferencesKey("default_max_file_mb")
        val ALLOWED_EXTS = stringPreferencesKey("default_allowed_extensions")
        val UI_DIR = stringPreferencesKey("ui_direction")
        val THEME_MODE = stringPreferencesKey("theme_mode_override")
        val FAVORITE_THEMES = stringPreferencesKey("favorite_theme_ids_csv")
        val RECENT_THEMES = stringPreferencesKey("recent_theme_ids_csv")
        val LAST_PING_AT = stringPreferencesKey("last_ping_at_ms")
    }

    val settingsFlow: Flow<AppSettings> = context.formStudioDataStore.data.map { prefs ->
        val encryptedToken = prefs[Keys.ADMIN_TOKEN_ENC].orEmpty()
        val decrypted = SecureTokenCrypto.decrypt(encryptedToken)
        val tokenNeedsReset = encryptedToken.isNotBlank() && decrypted.isBlank()
        val directionStr = prefs[Keys.UI_DIR] ?: LayoutDirectionMode.RTL.name
        val themeModeStr = prefs[Keys.THEME_MODE] ?: ThemeModePreference.SYSTEM.name
        val favSet = prefs[Keys.FAVORITE_THEMES].orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
        val recentList = prefs[Keys.RECENT_THEMES].orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotBlank() }
        AppSettings(
            gasWebAppUrl = prefs[Keys.GAS_URL].orEmpty(),
            adminToken = decrypted,
            adminTokenNeedsReset = tokenNeedsReset,
            shortUrlEnabled = prefs[Keys.SHORT_URL_ENABLED] ?: true,
            defaultMaxFiles = prefs[Keys.MAX_FILES] ?: 3,
            defaultMaxFileMb = prefs[Keys.MAX_FILE_MB] ?: 10,
            defaultAllowedExtensions = prefs[Keys.ALLOWED_EXTS]
                ?: FileUploadPolicy.DEFAULT_ALLOWED_EXTENSIONS.joinToString(", "),
            uiDirection = runCatching { LayoutDirectionMode.valueOf(directionStr) }
                .getOrDefault(LayoutDirectionMode.RTL),
            themeMode = runCatching { ThemeModePreference.valueOf(themeModeStr) }
                .getOrDefault(ThemeModePreference.SYSTEM),
            favoriteThemeIds = favSet,
            recentThemeIds = recentList,
            lastPingAtMs = prefs[Keys.LAST_PING_AT]?.toLongOrNull() ?: 0L
        )
    }

    suspend fun updateBackendConfig(gasUrl: String, adminToken: String) {
        context.formStudioDataStore.edit { prefs ->
            prefs[Keys.GAS_URL] = gasUrl.trim()
            prefs[Keys.ADMIN_TOKEN_ENC] = SecureTokenCrypto.encrypt(adminToken.trim())
        }
    }

    suspend fun updatePreferences(
        shortUrlEnabled: Boolean,
        maxFiles: Int,
        maxFileMb: Int,
        allowedExts: String,
        uiDirection: LayoutDirectionMode,
        themeMode: ThemeModePreference
    ) {
        context.formStudioDataStore.edit { prefs ->
            prefs[Keys.SHORT_URL_ENABLED] = shortUrlEnabled
            prefs[Keys.MAX_FILES] = maxFiles.coerceIn(1, 10)
            prefs[Keys.MAX_FILE_MB] = maxFileMb.coerceIn(1, 25)
            prefs[Keys.ALLOWED_EXTS] = allowedExts
            prefs[Keys.UI_DIR] = uiDirection.name
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun toggleFavoriteTheme(presetId: String) {
        context.formStudioDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_THEMES].orEmpty()
                .split(',')
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toMutableSet()
            if (presetId in current) current.remove(presetId) else current.add(presetId)
            prefs[Keys.FAVORITE_THEMES] = current.joinToString(",")
        }
    }

    suspend fun recordRecentTheme(presetId: String) {
        context.formStudioDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_THEMES].orEmpty()
                .split(',')
                .map { it.trim() }
                .filter { it.isNotBlank() && it != presetId }
            val updated = (listOf(presetId) + current).take(8)
            prefs[Keys.RECENT_THEMES] = updated.joinToString(",")
        }
    }

    suspend fun recordSuccessfulPing(timestampMs: Long = System.currentTimeMillis()) {
        context.formStudioDataStore.edit { prefs ->
            prefs[Keys.LAST_PING_AT] = timestampMs.toString()
        }
    }
}
