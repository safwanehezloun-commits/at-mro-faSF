package com.example.data.repository

import com.example.data.local.AppSettings
import com.example.data.local.AuditLogDao
import com.example.data.local.AuditLogEntity
import com.example.data.local.FormProjectDao
import com.example.data.local.FormProjectEntity
import com.example.data.local.SettingsDataStore
import com.example.data.remote.AppsScriptClient
import com.example.data.remote.BackendResult
import com.example.data.remote.FormStatsData
import com.example.data.remote.GoogleFormsParser
import com.example.domain.model.FormSchema
import com.example.domain.model.FormStatus
import com.example.domain.model.ImportResult
import com.example.domain.model.LayoutDirectionMode
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class FormStudioRepository(
    private val projectDao: FormProjectDao,
    private val auditLogDao: AuditLogDao,
    private val settingsStore: SettingsDataStore,
    private val parser: GoogleFormsParser,
    private val appsScriptClient: AppsScriptClient
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val schemaAdapter = moshi.adapter(FormSchema::class.java).indent("  ")

    val allProjects: Flow<List<FormProjectEntity>> = projectDao.observeAllProjects()
    val auditLogs: Flow<List<AuditLogEntity>> = auditLogDao.observeLogs()
    val settings: Flow<AppSettings> = settingsStore.settingsFlow

    fun serializeSchema(schema: FormSchema): String = schemaAdapter.toJson(schema)

    fun deserializeSchema(json: String): FormSchema? =
        runCatching { schemaAdapter.fromJson(json) }.getOrNull()

    suspend fun getProject(formId: String): FormProjectEntity? = projectDao.getProjectById(formId)

    suspend fun saveSchema(schema: FormSchema): FormProjectEntity {
        val existing = projectDao.getProjectById(schema.formId)
        val updatedSchema = schema.copy(updatedAt = System.currentTimeMillis())
        val entity = FormProjectEntity(
            formId = updatedSchema.formId,
            title = updatedSchema.title,
            description = updatedSchema.description,
            schemaJson = serializeSchema(updatedSchema),
            templateName = updatedSchema.theme.template.name,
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
            updatedAt = updatedSchema.updatedAt,
            createdAt = existing?.createdAt ?: updatedSchema.createdAt
        )
        projectDao.upsertProject(entity)
        return entity
    }

    suspend fun deleteProject(formId: String) {
        projectDao.deleteById(formId)
        logEvent(formId, "DELETE", "SUCCESS", "تم حذف المشروع محليًا.")
    }

    suspend fun importGoogleForm(url: String): ImportResult {
        val result = parser.importFromUrl(url)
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
            return BackendResult.Err("يرجى إعداد رابط Apps Script ورمز ADMIN_TOKEN في شاشة الإعدادات قبل النشر.")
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
                logEvent(schema.formId, "PUBLISH", "ERROR", publishRes.messageAr)
                publishRes
            }
            is BackendResult.Ok -> {
                val existing = projectDao.getProjectById(schema.formId)
                // Shorten via is.gd ONLY once if not already cached (PDF Section 8.2)
                val cachedShort = existing?.publishedShortUrl
                val shortUrl = if (!cachedShort.isNullOrBlank()) {
                    cachedShort
                } else if (cfg.shortUrlEnabled) {
                    appsScriptClient.shortenWithIsGd(publishRes.data.longUrl).also { shortened ->
                        if (shortened == null) {
                            logEvent(schema.formId, "SHORTEN", "WARNING", "تعذر إنشاء رابط is.gd مختصر؛ تم الاحتفاظ بالرابط المباشر.")
                        }
                    }
                } else {
                    null
                }

                val updated = FormProjectEntity(
                    formId = schema.formId,
                    title = schema.title,
                    description = schema.description,
                    schemaJson = json,
                    templateName = schema.theme.template.name,
                    status = FormStatus.PUBLISHED.name,
                    sourceUrl = schema.sourceUrl ?: existing?.sourceUrl,
                    publishedLongUrl = publishRes.data.longUrl,
                    publishedShortUrl = shortUrl,
                    responseSheetUrl = publishRes.data.responseSheetUrl.ifBlank { existing?.responseSheetUrl },
                    driveFolderUrl = publishRes.data.driveFolderUrl.ifBlank { existing?.driveFolderUrl },
                    responseCount = existing?.responseCount ?: 0,
                    lastSubmissionAt = existing?.lastSubmissionAt,
                    questionCount = schema.questions.size,
                    schemaVersion = publishRes.data.schemaVersion,
                    updatedAt = System.currentTimeMillis(),
                    createdAt = existing?.createdAt ?: schema.createdAt
                )
                projectDao.upsertProject(updated)
                logEvent(schema.formId, "PUBLISH", "SUCCESS", "نشر/تحديث النموذج بنجاح (الإصدار v${updated.schemaVersion}).")
                BackendResult.Ok(updated)
            }
        }
    }

    suspend fun togglePauseStatus(project: FormProjectEntity): BackendResult<FormProjectEntity> {
        val cfg = settings.first()
        val targetStatus = if (project.status == FormStatus.PUBLISHED.name) FormStatus.PAUSED.name else FormStatus.PUBLISHED.name
        if (cfg.isBackendConfigured) {
            val res = appsScriptClient.setFormStatus(cfg.gasWebAppUrl, cfg.adminToken, project.formId, targetStatus)
            if (res is BackendResult.Err) {
                logEvent(project.formId, "UNPUBLISH", "ERROR", res.messageAr)
                return res
            }
        }
        val updated = project.copy(status = targetStatus, updatedAt = System.currentTimeMillis())
        projectDao.upsertProject(updated)
        logEvent(
            project.formId,
            if (targetStatus == FormStatus.PAUSED.name) "UNPUBLISH" else "PUBLISH",
            "SUCCESS",
            if (targetStatus == FormStatus.PAUSED.name) "تم إيقاف استقبال الردود مؤقتًا." else "تم إعادة تفعيل النموذج."
        )
        return BackendResult.Ok(updated)
    }

    suspend fun refreshStats(project: FormProjectEntity): BackendResult<FormStatsData> {
        val cfg = settings.first()
        if (!cfg.isBackendConfigured) {
            return BackendResult.Err("اضبط إعدادات Google Apps Script لعرض الردود المباشرة.")
        }
        val res = appsScriptClient.fetchFormStats(cfg.gasWebAppUrl, cfg.adminToken, project.formId)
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

    suspend fun testBackendConnection(gasUrl: String, adminToken: String): BackendResult<String> {
        val res = appsScriptClient.ping(gasUrl, adminToken)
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
        uiDirection: LayoutDirectionMode
    ) {
        settingsStore.updatePreferences(shortUrlEnabled, maxFiles, maxFileMb, allowedExts, uiDirection)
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
