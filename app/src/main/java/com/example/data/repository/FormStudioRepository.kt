package com.example.data.repository

import com.example.data.local.AppSettings
import com.example.data.local.AuditLogDao
import com.example.data.local.AuditLogEntity
import com.example.data.local.FormProjectDao
import com.example.data.local.FormProjectEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.ThemeModePreference
import com.example.data.remote.AppsScriptClient
import com.example.data.remote.BackendResult
import com.example.data.remote.FormStatsData
import com.example.data.remote.GoogleFormsParser
import com.example.domain.model.FormSchema
import com.example.domain.model.FormStatus
import com.example.domain.model.ImportResult
import com.example.domain.model.LayoutDirectionMode
import com.example.domain.model.contentFingerprint
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

sealed interface SchemaLoadResult {
    data class Success(val schema: FormSchema) : SchemaLoadResult
    data class Corrupted(val rawJson: String, val errorMessage: String) : SchemaLoadResult
}

class FormStudioRepository(
    private val projectDao: FormProjectDao,
    private val auditLogDao: AuditLogDao,
    private val settingsStore: SettingsDataStore,
    private val parser: GoogleFormsParser,
    private val appsScriptClient: AppsScriptClient
) {
    companion object {
        internal fun canReuseCachedShortUrl(existing: FormProjectEntity?, newLongUrl: String): Boolean {
            return !existing?.publishedShortUrl.isNullOrBlank() &&
                !existing?.publishedLongUrl.isNullOrBlank() &&
                existing?.publishedLongUrl == newLongUrl
        }
    }
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val schemaAdapter = moshi.adapter(FormSchema::class.java).indent("  ")

    val allProjects: Flow<List<FormProjectEntity>> = projectDao.observeAllProjects()
    val auditLogs: Flow<List<AuditLogEntity>> = auditLogDao.observeLogs()
    val settings: Flow<AppSettings> = settingsStore.settingsFlow

    fun serializeSchema(schema: FormSchema): String = schemaAdapter.toJson(schema)

    /**
     * Never silently replaces corrupt JSON with an empty FormSchema (Audit #10).
     */
    fun loadSchemaSafely(json: String): SchemaLoadResult {
        return try {
            val parsed = schemaAdapter.fromJson(json)
            if (parsed != null) SchemaLoadResult.Success(parsed.copy(theme = parsed.theme.migrated()))
            else SchemaLoadResult.Corrupted(json, "تعذر قراءة بنية النموذج (JSON فارغ أو غير صالح).")
        } catch (e: Exception) {
            SchemaLoadResult.Corrupted(json, e.localizedMessage ?: "خطأ في فك ترميز بنية JSON.")
        }
    }

    suspend fun getProject(formId: String): FormProjectEntity? = projectDao.getProjectById(formId)

    suspend fun saveSchema(schema: FormSchema): FormProjectEntity {
        val existing = projectDao.getProjectById(schema.formId)
        val updatedSchema = schema.copy(updatedAt = System.currentTimeMillis())
        val entity = FormProjectEntity(
            formId = updatedSchema.formId,
            title = updatedSchema.title,
            description = updatedSchema.description,
            schemaJson = serializeSchema(updatedSchema),
            templateName = updatedSchema.theme.resolvedPresetId.name,
            status = existing?.status ?: updatedSchema.status.name,
            sourceUrl = updatedSchema.sourceUrl ?: existing?.sourceUrl,
            publishedLongUrl = existing?.publishedLongUrl,
            publishedShortUrl = existing?.publishedShortUrl,
            responseSheetUrl = existing?.responseSheetUrl,
            driveFolderUrl = existing?.driveFolderUrl,
            responseCount = existing?.responseCount ?: 0,
            lastSubmissionAt = existing?.lastSubmissionAt,
            questionCount = updatedSchema.questions.size,
            schemaVersion = existing?.schemaVersion ?: updatedSchema.schemaVersion,
            publishedSchemaHash = existing?.publishedSchemaHash,
            updatedAt = updatedSchema.updatedAt,
            createdAt = existing?.createdAt ?: updatedSchema.createdAt
        )
        projectDao.upsertProject(entity)
        return entity
    }

    suspend fun deleteProject(formId: String) {
        projectDao.deleteById(formId)
        logEvent(formId, "DELETE", "SUCCESS", "تم حذف المشروع محليًا فقط (النسخة السحابية لم تُحذف).")
    }

    suspend fun duplicateProject(entity: FormProjectEntity, includeQuestions: Boolean): SchemaLoadResult {
        val loaded = loadSchemaSafely(entity.schemaJson)
        if (loaded is SchemaLoadResult.Corrupted) return loaded
        val orig = (loaded as SchemaLoadResult.Success).schema
        val newId = "fs_${java.util.UUID.randomUUID().toString().replace("-", "").take(12)}"
        val cloned = orig.copy(
            formId = newId,
            title = "${orig.title} (نسخة)",
            status = FormStatus.DRAFT,
            schemaVersion = 1,
            sourceUrl = null,
            sourceImportReport = null,
            questions = if (includeQuestions) orig.questions else emptyList(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        saveSchema(cloned)
        logEvent(newId, "CLONE", "SUCCESS", if (includeQuestions) "تم استنساخ المشروع بالكامل." else "تم استنساخ التصميم والإعدادات فقط.")
        return SchemaLoadResult.Success(cloned)
    }

    suspend fun importGoogleForm(url: String): ImportResult {
        val cfg = settings.first()
        val result = parser.importFromUrl(url, defaultFilePolicy = cfg.buildDefaultFilePolicy())
        when (result) {
            is ImportResult.Success -> {
                logEvent(
                    result.schema.formId,
                    "IMPORT",
                    if (result.report.warnings.isEmpty()) "SUCCESS" else "WARNING",
                    "استيراد نموذج: ${result.schema.title} (${result.report.totalDetected} عنصر، تحذيرات: ${result.report.warnings.size})"
                )
            }
            is ImportResult.Failure -> {
                logEvent(null, "IMPORT", "ERROR", "فشل الاستيراد: ${result.reason}")
            }
        }
        return result
    }

    suspend fun publishProject(schema: FormSchema): BackendResult<FormProjectEntity> {
        val cfg = settings.first()
        if (!cfg.isBackendConfigured) {
            return BackendResult.Err("يرجى إعداد رابط Apps Script ورمز ADMIN_TOKEN في شاشة الإعدادات قبل النشر.", "AUTH_MISSING")
        }

        val json = serializeSchema(schema)
        val publishRes = appsScriptClient.publishForm(
            gasWebAppUrl = cfg.gasWebAppUrl,
            adminToken = cfg.adminToken,
            formId = schema.formId,
            title = schema.title,
            schemaJson = json
        )

        return when (publishRes) {
            is BackendResult.Err -> {
                logEvent(schema.formId, "PUBLISH", "ERROR", "[${publishRes.code}] ${publishRes.messageAr}")
                publishRes
            }
            is BackendResult.Ok -> {
                val existing = projectDao.getProjectById(schema.formId)
                val shortUrl = if (canReuseCachedShortUrl(existing, publishRes.data.longUrl)) {
                    existing?.publishedShortUrl
                } else if (cfg.shortUrlEnabled) {
                    appsScriptClient.shortenWithIsGd(publishRes.data.longUrl).also { shortened ->
                        if (shortened == null) {
                            logEvent(schema.formId, "SHORTEN", "WARNING", "تعذر إنشاء رابط is.gd مختصر؛ تم الاحتفاظ بالرابط المباشر.")
                        }
                    }
                } else {
                    null
                }

                val resolvedStatus = publishRes.data.status
                    ?: if (existing?.status == FormStatus.PAUSED.name) FormStatus.PAUSED.name else FormStatus.PUBLISHED.name

                val updated = FormProjectEntity(
                    formId = schema.formId,
                    title = schema.title,
                    description = schema.description,
                    schemaJson = json,
                    templateName = schema.theme.resolvedPresetId.name,
                    status = resolvedStatus,
                    sourceUrl = schema.sourceUrl ?: existing?.sourceUrl,
                    publishedLongUrl = publishRes.data.longUrl,
                    publishedShortUrl = shortUrl,
                    responseSheetUrl = publishRes.data.responseSheetUrl,
                    driveFolderUrl = publishRes.data.driveFolderUrl,
                    responseCount = existing?.responseCount ?: 0,
                    lastSubmissionAt = existing?.lastSubmissionAt,
                    questionCount = schema.questions.size,
                    schemaVersion = publishRes.data.schemaVersion,
                    publishedSchemaHash = schema.contentFingerprint(),
                    updatedAt = System.currentTimeMillis(),
                    createdAt = existing?.createdAt ?: schema.createdAt
                )
                projectDao.upsertProject(updated)
                logEvent(schema.formId, "PUBLISH", "SUCCESS", "نشر/تحديث النموذج بنجاح (الإصدار v${updated.schemaVersion}).")
                BackendResult.Ok(updated)
            }
        }
    }

    /**
     * Never silently updates local publish status without cloud confirmation (Audit S22).
     */
    suspend fun togglePauseStatus(project: FormProjectEntity): BackendResult<FormProjectEntity> {
        val cfg = settings.first()
        if (!cfg.isBackendConfigured) {
            return BackendResult.Err("تعذر تغيير الحالة السحابية: إعدادات Apps Script غير مكتملة.", "AUTH_MISSING")
        }
        val targetStatus = if (project.status == FormStatus.PUBLISHED.name) FormStatus.PAUSED.name else FormStatus.PUBLISHED.name
        val res = appsScriptClient.setFormStatus(cfg.gasWebAppUrl, cfg.adminToken, project.formId, targetStatus)
        if (res is BackendResult.Err) {
            logEvent(project.formId, "UNPUBLISH", "ERROR", "[${res.code}] ${res.messageAr}")
            return res
        }
        val updated = project.copy(status = targetStatus, updatedAt = System.currentTimeMillis())
        projectDao.upsertProject(updated)
        logEvent(
            project.formId,
            if (targetStatus == FormStatus.PAUSED.name) "UNPUBLISH" else "PUBLISH",
            "SUCCESS",
            if (targetStatus == FormStatus.PAUSED.name) "تم إيقاف استقبال الردود على الخادم." else "تم إعادة تفعيل النموذج على الخادم."
        )
        return BackendResult.Ok(updated)
    }

    suspend fun refreshStats(project: FormProjectEntity, page: Int = 1, pageSize: Int = 25): BackendResult<FormStatsData> {
        val cfg = settings.first()
        if (!cfg.isBackendConfigured) {
            return BackendResult.Err("اضبط إعدادات Google Apps Script لعرض الردود المباشرة.", "AUTH_MISSING")
        }
        val res = appsScriptClient.fetchFormStats(cfg.gasWebAppUrl, cfg.adminToken, project.formId, page, pageSize)
        if (res is BackendResult.Ok) {
            projectDao.upsertProject(
                project.copy(
                    responseCount = res.data.responseCount,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        return res
    }

    suspend fun exportCsv(project: FormProjectEntity): BackendResult<String> {
        val cfg = settings.first()
        if (!cfg.isBackendConfigured) {
            return BackendResult.Err("اضبط إعدادات Google Apps Script لتصدير CSV.", "AUTH_MISSING")
        }
        val res = appsScriptClient.exportCsv(cfg.gasWebAppUrl, cfg.adminToken, project.formId)
        logEvent(
            project.formId,
            "EXPORT",
            if (res is BackendResult.Ok) "SUCCESS" else "ERROR",
            if (res is BackendResult.Ok) "تم تصدير الردود بصيغة CSV بأمان." else "فشل تصدير CSV."
        )
        return res
    }

    suspend fun testBackendConnection(gasUrl: String, adminToken: String): BackendResult<String> {
        val res = appsScriptClient.ping(gasUrl, adminToken)
        if (res is BackendResult.Ok) {
            settingsStore.recordSuccessfulPing()
        }
        logEvent(
            null,
            "SETTINGS",
            if (res is BackendResult.Ok) "SUCCESS" else "ERROR",
            if (res is BackendResult.Ok) "اختبار الاتصال بخلفية Apps Script: ناجح." else "فشل اختبار الاتصال بالخلفية."
        )
        return res
    }

    suspend fun saveBackendConfig(gasUrl: String, adminToken: String) {
        settingsStore.updateBackendConfig(gasUrl, adminToken)
        logEvent(null, "SETTINGS", "SUCCESS", "تم حفظ إعدادات الاتصال بخلفية Apps Script بأمان.")
    }

    suspend fun savePreferences(
        shortUrlEnabled: Boolean,
        maxFiles: Int,
        maxFileMb: Int,
        allowedExts: String,
        uiDirection: LayoutDirectionMode,
        themeMode: ThemeModePreference
    ) {
        settingsStore.updatePreferences(shortUrlEnabled, maxFiles, maxFileMb, allowedExts, uiDirection, themeMode)
    }

    suspend fun toggleFavoriteTheme(presetId: String) {
        settingsStore.toggleFavoriteTheme(presetId)
    }

    suspend fun recordRecentTheme(presetId: String) {
        settingsStore.recordRecentTheme(presetId)
    }

    /**
     * Produces a versioned, portable `.formstudio.json` backup without storing any secrets/tokens.
     */
    fun exportProjectBackupJson(schema: FormSchema): String {
        val wrapper = org.json.JSONObject()
            .put("format", "formstudio-backup")
            .put("backupVersion", 1)
            .put("engineVersion", com.example.data.renderer.FormHtmlRenderer.ENGINE_VERSION)
            .put("manifestVersion", com.example.data.renderer.FormHtmlRenderer.MANIFEST_VERSION)
            .put("exportedAt", System.currentTimeMillis())
            .put("schema", org.json.JSONObject(serializeSchema(schema.copy(theme = schema.theme.migrated()))))
        return wrapper.toString(2)
    }

    /**
     * Validates and imports a `.formstudio.json` backup (or raw FormSchema JSON) as a new draft copy.
     */
    suspend fun importProjectBackupJson(rawJson: String): SchemaLoadResult {
        val schemaJson = try {
            val root = org.json.JSONObject(rawJson)
            if (root.has("schema") && root.optJSONObject("schema") != null) {
                root.getJSONObject("schema").toString()
            } else {
                rawJson
            }
        } catch (_: Exception) {
            return SchemaLoadResult.Corrupted(rawJson, "ملف النسخة الاحتياطية ليس بصيغة JSON صالحة.")
        }

        return when (val loaded = loadSchemaSafely(schemaJson)) {
            is SchemaLoadResult.Corrupted -> loaded
            is SchemaLoadResult.Success -> {
                val orig = loaded.schema
                val newId = "fs_${java.util.UUID.randomUUID().toString().replace("-", "").take(12)}"
                val restored = orig.copy(
                    formId = newId,
                    title = orig.title.ifBlank { "نموذج مستعاد" },
                    status = FormStatus.DRAFT,
                    schemaVersion = 1,
                    theme = orig.theme.migrated(),
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
                saveSchema(restored)
                logEvent(newId, "IMPORT", "SUCCESS", "تم استيراد نسخة احتياطية للمشروع بنجاح: ${restored.title}")
                SchemaLoadResult.Success(restored)
            }
        }
    }

    suspend fun rollbackRevision(project: FormProjectEntity, targetVersion: Int): BackendResult<Int> {
        val cfg = settings.first()
        if (!cfg.isBackendConfigured) {
            return BackendResult.Err("إعدادات Apps Script غير مكتملة.", "AUTH_MISSING")
        }
        val res = appsScriptClient.rollbackRevision(cfg.gasWebAppUrl, cfg.adminToken, project.formId, targetVersion)
        if (res is BackendResult.Ok) {
            projectDao.upsertProject(
                project.copy(
                    schemaVersion = res.data,
                    publishedSchemaHash = null,
                    updatedAt = System.currentTimeMillis()
                )
            )
            logEvent(project.formId, "PUBLISH", "SUCCESS", "تم التراجع إلى الإصدار المنشور v${res.data}.")
        } else if (res is BackendResult.Err) {
            logEvent(project.formId, "PUBLISH", "ERROR", "[${res.code}] فشل التراجع: ${res.messageAr}")
        }
        return res
    }

    suspend fun clearAuditLogs() = auditLogDao.clearAll()

    suspend fun logEvent(formId: String?, action: String, status: String, message: String) {
        auditLogDao.insertLog(
            AuditLogEntity(
                formId = formId,
                action = action,
                status = status,
                message = message
            )
        )
    }
}
