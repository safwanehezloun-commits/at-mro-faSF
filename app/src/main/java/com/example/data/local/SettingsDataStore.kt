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

data class AppSettings(
    val gasWebAppUrl: String = "",
    val adminToken: String = "",
    val shortUrlEnabled: Boolean = true,
    val defaultMaxFiles: Int = 3,
    val defaultMaxFileMb: Int = 10,
    val defaultAllowedExtensions: String = FileUploadPolicy.DEFAULT_ALLOWED_EXTENSIONS.joinToString(", "),
    val uiDirection: LayoutDirectionMode = LayoutDirectionMode.RTL,
    val darkModeOverride: Boolean? = null
) {
    val isBackendConfigured: Boolean
        get() = gasWebAppUrl.isNotBlank() && adminToken.isNotBlank()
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
    }

    val settingsFlow: Flow<AppSettings> = context.formStudioDataStore.data.map { prefs ->
        val encryptedToken = prefs[Keys.ADMIN_TOKEN_ENC].orEmpty()
        val directionStr = prefs[Keys.UI_DIR] ?: LayoutDirectionMode.RTL.name
        AppSettings(
            gasWebAppUrl = prefs[Keys.GAS_URL].orEmpty(),
            adminToken = SecureTokenCrypto.decrypt(encryptedToken),
            shortUrlEnabled = prefs[Keys.SHORT_URL_ENABLED] ?: true,
            defaultMaxFiles = prefs[Keys.MAX_FILES] ?: 3,
            defaultMaxFileMb = prefs[Keys.MAX_FILE_MB] ?: 10,
            defaultAllowedExtensions = prefs[Keys.ALLOWED_EXTS]
                ?: FileUploadPolicy.DEFAULT_ALLOWED_EXTENSIONS.joinToString(", "),
            uiDirection = runCatching { LayoutDirectionMode.valueOf(directionStr) }
                .getOrDefault(LayoutDirectionMode.RTL)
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
        uiDirection: LayoutDirectionMode
    ) {
        context.formStudioDataStore.edit { prefs ->
            prefs[Keys.SHORT_URL_ENABLED] = shortUrlEnabled
            prefs[Keys.MAX_FILES] = maxFiles.coerceIn(1, 10)
            prefs[Keys.MAX_FILE_MB] = maxFileMb.coerceIn(1, 25)
            prefs[Keys.ALLOWED_EXTS] = allowedExts
            prefs[Keys.UI_DIR] = uiDirection.name
        }
    }
}
