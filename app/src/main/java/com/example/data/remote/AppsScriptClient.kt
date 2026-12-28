package com.example.data.remote

import com.example.core.security.UrlSecurity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class PublishResponseData(
    val formId: String,
    val longUrl: String,
    val responseSheetUrl: String,
    val driveFolderUrl: String,
    val schemaVersion: Int,
    val status: String? = null
)

data class RemoteUploadItem(
    val fileId: String,
    val submissionId: String,
    val filename: String,
    val mimeType: String,
    val sizeBytes: Long,
    val driveUrl: String,
    val uploadedAt: String,
    val uploadStatus: String = "LINKED"
)

data class RemoteResponseItem(
    val submissionId: String,
    val submittedAt: String,
    val answersJson: String,
    val uploadCount: Int,
    val status: String = "accepted",
    val answersOtherJson: String = ""
)

data class FormStatsData(
    val formId: String,
    val responseCount: Int,
    val totalUploads: Int,
    val page: Int,
    val pageSize: Int,
    val hasMoreUploads: Boolean,
    val hasMoreResponses: Boolean = false,
    val lastSubmissionAt: String?,
    val lastCleanupAt: String? = null,
    val responses: List<RemoteResponseItem> = emptyList(),
    val uploads: List<RemoteUploadItem>,
    val csvPreview: String?
)

sealed interface BackendResult<out T> {
    data class Ok<T>(val data: T) : BackendResult<T>
    data class Err(val messageAr: String, val code: String = "UNKNOWN") : BackendResult<Nothing>
}

open class AppsScriptClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    suspend fun ping(gasWebAppUrl: String, adminToken: String): BackendResult<String> = withContext(Dispatchers.IO) {
        val check = UrlSecurity.validateAppsScriptUrl(gasWebAppUrl)
        if (check is UrlSecurity.UrlValidation.Invalid) return@withContext BackendResult.Err(check.reasonAr, "INVALID_URL")
        if (adminToken.isBlank()) return@withContext BackendResult.Err("يرجى إدخال رمز الإدارة ADMIN_TOKEN.", "AUTH_MISSING")

        val payload = JSONObject()
            .put("action", "ping")
            .put("adminToken", adminToken)

        when (val res = executePost((check as UrlSecurity.UrlValidation.Valid).normalizedUrl, payload)) {
            is BackendResult.Err -> res
            is BackendResult.Ok -> {
                val expectedVersion = com.example.data.renderer.FormHtmlRenderer.ENGINE_VERSION
                val remoteVersion = res.data.optString("engineVersion", "").trim()
                val msg = when {
                    remoteVersion.isBlank() ->
                        "تم الاتصال، لكن الكود المنشور قديم ولا يُرجع ENGINE_VERSION. حدّث Code.gs وIndex.html إلى v$expectedVersion وانشر إصدارًا جديدًا (New version)."
                    remoteVersion != expectedVersion ->
                        "تم الاتصال، لكن الكود المنشور إصداره v$remoteVersion بينما التطبيق يتوقع v$expectedVersion. يُنصح بتحديث Code.gs وIndex.html ونشر إصدار جديد."
                    else ->
                        "تم الاتصال بنجاح! إصدار الخلفية متطابق (Engine v$remoteVersion)."
                }
                BackendResult.Ok(msg)
            }
        }
    }

    open suspend fun publishForm(
        gasWebAppUrl: String,
        adminToken: String,
        formId: String,
        title: String,
        schemaJson: String
    ): BackendResult<PublishResponseData> = withContext(Dispatchers.IO) {
        val check = UrlSecurity.validateAppsScriptUrl(gasWebAppUrl)
        if (check is UrlSecurity.UrlValidation.Invalid) return@withContext BackendResult.Err(check.reasonAr, "INVALID_URL")
        if (adminToken.isBlank()) return@withContext BackendResult.Err("رمز الإدارة ADMIN_TOKEN غير مهيّأ في الإعدادات.", "AUTH_MISSING")

        val payload = JSONObject()
            .put("action", "publish")
            .put("adminToken", adminToken)
            .put("formId", formId)
            .put("title", title)
            .put("schema", JSONObject(schemaJson))

        when (val res = executePost((check as UrlSecurity.UrlValidation.Valid).normalizedUrl, payload)) {
            is BackendResult.Err -> res
            is BackendResult.Ok -> {
                val d = res.data
                val returnedId = d.optString("formId", "").ifBlank { formId }
                val longUrl = d.optString("longUrl", "").ifBlank { "${gasWebAppUrl.trim()}?f=$returnedId" }
                val sheetUrl = d.optString("responseSheetUrl", "")
                val folderUrl = d.optString("driveFolderUrl", "")
                if (sheetUrl.isBlank() || folderUrl.isBlank()) {
                    return@withContext BackendResult.Err(
                        "رد الخادم غير مكتمل (ينقص رابط Sheet أو مجلد Drive). تأكد من تحديث Code.gs للإصدار المستقر.",
                        "INVALID_CONTRACT"
                    )
                }
                BackendResult.Ok(
                    PublishResponseData(
                        formId = returnedId,
                        longUrl = longUrl,
                        responseSheetUrl = sheetUrl,
                        driveFolderUrl = folderUrl,
                        schemaVersion = d.optInt("schemaVersion", 1),
                        status = d.optString("status", "").ifBlank { null }
                    )
                )
            }
        }
    }

    suspend fun setFormStatus(
        gasWebAppUrl: String,
        adminToken: String,
        formId: String,
        status: String
    ): BackendResult<String> = withContext(Dispatchers.IO) {
        if (status !in setOf("DRAFT", "PUBLISHED", "PAUSED")) {
            return@withContext BackendResult.Err("حالة النموذج غير صالحة.", "INVALID_STATUS")
        }
        val check = UrlSecurity.validateAppsScriptUrl(gasWebAppUrl)
        if (check is UrlSecurity.UrlValidation.Invalid) return@withContext BackendResult.Err(check.reasonAr, "INVALID_URL")

        val payload = JSONObject()
            .put("action", "setStatus")
            .put("adminToken", adminToken)
            .put("formId", formId)
            .put("status", status)

        when (val res = executePost((check as UrlSecurity.UrlValidation.Valid).normalizedUrl, payload)) {
            is BackendResult.Err -> res
            is BackendResult.Ok -> BackendResult.Ok(res.data.optString("status", status))
        }
    }

    suspend fun rollbackRevision(
        gasWebAppUrl: String,
        adminToken: String,
        formId: String,
        targetVersion: Int
    ): BackendResult<Int> = withContext(Dispatchers.IO) {
        val check = UrlSecurity.validateAppsScriptUrl(gasWebAppUrl)
        if (check is UrlSecurity.UrlValidation.Invalid) return@withContext BackendResult.Err(check.reasonAr, "INVALID_URL")
        if (targetVersion < 1) return@withContext BackendResult.Err("رقم الإصدار غير صالح.", "INVALID_VERSION")

        val payload = JSONObject()
            .put("action", "rollback")
            .put("adminToken", adminToken)
            .put("formId", formId)
            .put("targetVersion", targetVersion)

        when (val res = executePost((check as UrlSecurity.UrlValidation.Valid).normalizedUrl, payload)) {
            is BackendResult.Err -> res
            is BackendResult.Ok -> BackendResult.Ok(res.data.optInt("schemaVersion", targetVersion))
        }
    }

    suspend fun fetchFormStats(
        gasWebAppUrl: String,
        adminToken: String,
        formId: String,
        page: Int = 1,
        pageSize: Int = 25
    ): BackendResult<FormStatsData> = withContext(Dispatchers.IO) {
        val check = UrlSecurity.validateAppsScriptUrl(gasWebAppUrl)
        if (check is UrlSecurity.UrlValidation.Invalid) return@withContext BackendResult.Err(check.reasonAr, "INVALID_URL")

        val payload = JSONObject()
            .put("action", "stats")
            .put("adminToken", adminToken)
            .put("formId", formId)
            .put("page", page.coerceAtLeast(1))
            .put("pageSize", pageSize.coerceIn(1, 100))

        when (val res = executePost((check as UrlSecurity.UrlValidation.Valid).normalizedUrl, payload)) {
            is BackendResult.Err -> res
            is BackendResult.Ok -> {
                val d = res.data
                val uploadsArr = d.optJSONArray("uploads") ?: JSONArray()
                val uploads = buildList {
                    for (i in 0 until uploadsArr.length()) {
                        val u = uploadsArr.optJSONObject(i) ?: continue
                        add(
                            RemoteUploadItem(
                                fileId = u.optString("file_id"),
                                submissionId = u.optString("submission_id"),
                                filename = u.optString("filename"),
                                mimeType = u.optString("mime_type"),
                                sizeBytes = u.optLong("size_bytes", 0L),
                                driveUrl = u.optString("drive_url"),
                                uploadedAt = u.optString("uploaded_at"),
                                uploadStatus = u.optString("upload_status", "LINKED")
                            )
                        )
                    }
                }
                val responsesArr = d.optJSONArray("responses") ?: JSONArray()
                val responses = buildList {
                    for (i in 0 until responsesArr.length()) {
                        val r = responsesArr.optJSONObject(i) ?: continue
                        add(
                            RemoteResponseItem(
                                submissionId = r.optString("submission_id"),
                                submittedAt = r.optString("submitted_at"),
                                answersJson = r.optString("answers_json", "{}"),
                                uploadCount = r.optInt("upload_count", 0),
                                status = r.optString("status", "accepted"),
                                answersOtherJson = r.optString("answers_other_json", "")
                            )
                        )
                    }
                }
                val responseCount = d.optInt("responseCount", responses.size)
                val totalUploads = d.optInt("totalUploads", uploads.size)
                val safePage = d.optInt("page", page)
                val safeSize = d.optInt("pageSize", pageSize)
                BackendResult.Ok(
                    FormStatsData(
                        formId = formId,
                        responseCount = responseCount,
                        totalUploads = totalUploads,
                        page = safePage,
                        pageSize = safeSize,
                        hasMoreUploads = safePage * safeSize < totalUploads,
                        hasMoreResponses = safePage * safeSize < responseCount,
                        lastSubmissionAt = d.optString("lastSubmissionAt").takeIf { it.isNotBlank() && it != "null" },
                        lastCleanupAt = d.optString("lastCleanupAt").takeIf { it.isNotBlank() && it != "null" },
                        responses = responses,
                        uploads = uploads,
                        csvPreview = d.optString("csv").takeIf { it.isNotBlank() && it != "null" }
                    )
                )
            }
        }
    }

    suspend fun exportCsv(
        gasWebAppUrl: String,
        adminToken: String,
        formId: String
    ): BackendResult<String> = withContext(Dispatchers.IO) {
        val check = UrlSecurity.validateAppsScriptUrl(gasWebAppUrl)
        if (check is UrlSecurity.UrlValidation.Invalid) return@withContext BackendResult.Err(check.reasonAr, "INVALID_URL")

        val payload = JSONObject()
            .put("action", "exportCsv")
            .put("adminToken", adminToken)
            .put("formId", formId)

        when (val res = executePost((check as UrlSecurity.UrlValidation.Valid).normalizedUrl, payload)) {
            is BackendResult.Err -> res
            is BackendResult.Ok -> {
                val csv = res.data.optString("csv", "")
                if (csv.isBlank()) BackendResult.Err("لا توجد ردود لتصديرها.", "EMPTY_EXPORT")
                else BackendResult.Ok(csv)
            }
        }
    }

    /**
     * Calls is.gd public HTTPS API once on initial publish (optional enhancement; never blocks publish).
     */
    open suspend fun shortenWithIsGd(longUrl: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(longUrl, "UTF-8")
            val apiUrl = "https://is.gd/create.php?format=simple&url=$encoded"
            val req = Request.Builder().url(apiUrl).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string()?.trim().orEmpty()
                if (body.startsWith("https://is.gd/")) body else null
            }
        }.getOrNull()
    }

    private fun executePost(url: String, payload: JSONObject): BackendResult<JSONObject> {
        return try {
            val req = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .header("Accept", "application/json")
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return BackendResult.Err(
                        "أعاد خادم Apps Script الخطأ (${resp.code}). تأكد من نشر Web App مع صلاحية الوصول للعامة.",
                        "HTTP_${resp.code}"
                    )
                }
                if (raw.trimStart().startsWith("<")) {
                    return BackendResult.Err(
                        "أعاد الخادم صفحة HTML بدل JSON. تأكد من اختيار 'Anyone' في إعدادات النشر ورابط /exec الصحيح.",
                        "HTML_INSTEAD_OF_JSON"
                    )
                }
                val json = JSONObject(raw)
                if (!json.optBoolean("ok", false)) {
                    val rawErr = json.optString("error", "")
                    val code = json.optString("code", "SERVER_ERROR")
                    return BackendResult.Err(localizeServerError(code, rawErr), code)
                }
                BackendResult.Ok(json)
            }
        } catch (e: Exception) {
            BackendResult.Err("فشل الاتصال بالخلفية: ${e.localizedMessage ?: "خطأ غير متوقع"}", "NETWORK_ERROR")
        }
    }

    private fun localizeServerError(code: String, rawMessage: String): String {
        val localized = when (code) {
            "FORBIDDEN" -> "غير مصرح بتنفيذ هذا الإجراء إلا من مالك المشروع."
            "AUTH_FAILED" -> "رمز الإدارة ADMIN_TOKEN غير صحيح أو غير مهيّأ في Script Properties."
            "AUTH_MISSING" -> "يرجى إدخال رمز الإدارة ADMIN_TOKEN."
            "INVALID_FORM_ID" -> "معرف النموذج غير صالح."
            "FORM_NOT_FOUND" -> "النموذج غير موجود على الخلفية."
            "FORM_PAUSED" -> "النموذج متوقف مؤقتًا ولا يستقبل ردودًا."
            "SCHEMA_MISSING" -> "ملف تعريف النموذج (schema.json) مفقود."
            "INVALID_STATUS" -> "حالة النموذج غير صالحة."
            "INVALID_VERSION" -> "رقم الإصدار المستهدف غير صالح."
            "REVISION_NOT_FOUND" -> "لا توجد نسخة سابقة بهذا الرقم للاسترجاع."
            "PUBLISH_ROLLED_BACK" -> "فشل النشر وتم التراجع عن الموارد الجزئية."
            "RATE_LIMITED" -> "تم تجاوز حد الطلبات مؤقتًا، يرجى المحاولة بعد دقيقة."
            "QUOTA_EXCEEDED" -> "تم الوصول مؤقتًا لحصة Google Apps Script اليومية."
            "UNSUPPORTED_ACTION" -> "الإجراء غير مدعوم في نسخة Code.gs المنشورة."
            else -> ""
        }
        return when {
            localized.isNotBlank() && rawMessage.isNotBlank() && code == "PUBLISH_ROLLED_BACK" ->
                "$localized ($rawMessage)"
            localized.isNotBlank() -> localized
            rawMessage.isNotBlank() -> rawMessage
            else -> "تعذر إتمام العملية على الخلفية."
        }
    }
}
