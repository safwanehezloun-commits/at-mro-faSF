package com.example.data.remote

import com.example.core.security.UrlSecurity
import com.example.domain.model.ChoiceOption
import com.example.domain.model.DateTimeMode
import com.example.domain.model.ExtractionQuality
import com.example.domain.model.FormQuestion
import com.example.domain.model.FormSchema
import com.example.domain.model.ImportReport
import com.example.domain.model.ImportResult
import com.example.domain.model.ImportWarningItem
import com.example.domain.model.LayoutDirectionMode
import com.example.domain.model.QuestionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.jsoup.Jsoup
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Fetches and parses public Google Forms respondent pages safely:
 * - Bounded HTTPS-only redirects (max 5 hops) with host re-validation on every hop
 * - 2 MB body cap
 * - Extracts FB_PUBLIC_LOAD_DATA_ JSON structure with Jsoup DOM fallback
 * - Transparently flags unsupported types (Grids, Native File Uploads, complex branching)
 */
class GoogleFormsParser {
    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun importFromUrl(rawUrl: String): ImportResult = withContext(Dispatchers.IO) {
        val initialCheck = UrlSecurity.validateGoogleFormUrl(rawUrl)
        if (initialCheck is UrlSecurity.UrlValidation.Invalid) {
            return@withContext ImportResult.Failure(
                reason = "رابط غير مسموح به",
                detail = initialCheck.reasonAr
            )
        }

        val startUrl = (initialCheck as UrlSecurity.UrlValidation.Valid).normalizedUrl
        val fetchOutcome = try {
            fetchWithSafeRedirects(startUrl)
        } catch (e: IOException) {
            return@withContext ImportResult.Failure(
                reason = "تعذر الاتصال بصفحة النموذج",
                detail = e.localizedMessage ?: "تحقق من اتصال الإنترنت وحاول مرة أخرى."
            )
        }

        when (fetchOutcome) {
            is FetchOutcome.Error -> return@withContext ImportResult.Failure(
                reason = fetchOutcome.title,
                detail = fetchOutcome.detail,
                isAuthRequired = fetchOutcome.isAuth
            )
            is FetchOutcome.Success -> parseHtml(startUrl, fetchOutcome.finalUrl, fetchOutcome.html)
        }
    }

    private sealed interface FetchOutcome {
        data class Success(val finalUrl: String, val html: String) : FetchOutcome
        data class Error(val title: String, val detail: String, val isAuth: Boolean = false) : FetchOutcome
    }

    private fun fetchWithSafeRedirects(startUrl: String): FetchOutcome {
        var currentUrl = startUrl
        val maxRedirects = 5

        for (hop in 0..maxRedirects) {
            val request = Request.Builder()
                .url(currentUrl)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36")
                .header("Accept-Language", "ar,en;q=0.8")
                .build()

            client.newCall(request).execute().use { response ->
                val code = response.code
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = response.header("Location")
                        ?: return FetchOutcome.Error("تحويل غير مكتمل", "أعاد الخادم توجيهًا بدون عنوان وجهة.")

                    val resolved = response.request.url.resolve(location)?.toString()
                        ?: return FetchOutcome.Error("رابط تحويل غير صالح", "تعذر قراءة وجهة الرابط المختصر.")

                    if (resolved.contains("accounts.google.com")) {
                        return FetchOutcome.Error(
                            title = "النموذج يتطلب تسجيل الدخول",
                            detail = "هذا النموذج غير عام أو مقيّد بحساب Google. لا يحاول FormStudio تجاوز الصلاحيات.",
                            isAuth = true
                        )
                    }

                    val hopCheck = UrlSecurity.validateGoogleFormUrl(resolved)
                    if (hopCheck is UrlSecurity.UrlValidation.Invalid) {
                        return FetchOutcome.Error(
                            title = "وجهة التحويل غير آمنة",
                            detail = "انتقل الرابط المختصر إلى نطاق غير مصرح به: ${hopCheck.reasonAr}"
                        )
                    }
                    currentUrl = (hopCheck as UrlSecurity.UrlValidation.Valid).normalizedUrl
                    return@use
                }

                if (code == 401 || code == 403) {
                    return FetchOutcome.Error(
                        title = "النموذج غير متاح للعامة",
                        detail = "يتطلب هذا النموذج صلاحية وصول خاصة أو تسجيل الدخول بحساب Google.",
                        isAuth = true
                    )
                }

                if (!response.isSuccessful) {
                    return FetchOutcome.Error(
                        title = "خطأ في استجابة الخادم ($code)",
                        detail = "تعذر قراءة صفحة النموذج. تأكد من أن الرابط صحيح ومنشور للعامة."
                    )
                }

                val body = response.body ?: return FetchOutcome.Error("استجابة فارغة", "لم يُعد الخادم أي محتوى HTML.")
                val contentLength = body.contentLength()
                if (contentLength > 2_500_000L) {
                    return FetchOutcome.Error("حجم الصفحة كبير جدًا", "تجاوزت صفحة النموذج الحد الآمن المسموح به (2.5 MB).")
                }

                val bytes = body.source().let { src ->
                    src.request(2_500_001L)
                    val available = src.buffer.size.coerceAtMost(2_500_000L)
                    src.buffer.readByteArray(available)
                }
                val html = String(bytes, Charsets.UTF_8)
                return FetchOutcome.Success(currentUrl, html)
            }
        }
        return FetchOutcome.Error("تجاوز عدد التحويلات", "تجاوز الرابط الحد الأقصى للتحويلات المسموح به (5 تحويلات).")
    }

    private fun parseHtml(sourceUrl: String, resolvedUrl: String, html: String): ImportResult {
        if (html.contains("ServiceLogin", ignoreCase = true) && !html.contains("FB_PUBLIC_LOAD_DATA_")) {
            return ImportResult.Failure(
                reason = "النموذج يتطلب تسجيل الدخول",
                detail = "الصفحة التي تم الوصول إليها هي صفحة تسجيل دخول Google ولا يمكن استيرادها دون صلاحية عامة.",
                isAuthRequired = true
            )
        }

        val doc = Jsoup.parse(html, resolvedUrl)
        val rawJson = extractFbPublicLoadData(html)
        if (rawJson != null) {
            val jsonResult = parsePublicLoadDataJson(sourceUrl, resolvedUrl, rawJson, doc.title())
            if (jsonResult != null) return jsonResult
        }

        // Fallback: DOM-only best-effort extraction
        return parseDomFallback(sourceUrl, resolvedUrl, doc)
    }

    private fun extractFbPublicLoadData(html: String): String? {
        val marker = "FB_PUBLIC_LOAD_DATA_"
        val idx = html.indexOf(marker)
        if (idx == -1) return null
        val startBracket = html.indexOf('[', idx)
        if (startBracket == -1) return null

        var depth = 0
        var inString = false
        var escape = false
        for (i in startBracket until html.length) {
            val c = html[i]
            if (inString) {
                if (escape) {
                    escape = false
                } else if (c == '\\') {
                    escape = true
                } else if (c == '"') {
                    inString = false
                }
            } else {
                when (c) {
                    '"' -> inString = true
                    '[' -> depth++
                    ']' -> {
                        depth--
                        if (depth == 0) {
                            return html.substring(startBracket, i + 1)
                        }
                    }
                }
            }
        }
        return null
    }

    private fun parsePublicLoadDataJson(
        sourceUrl: String,
        resolvedUrl: String,
        rawJson: String,
        fallbackTitle: String
    ): ImportResult.Success? {
        return runCatching {
            val root = JSONArray(rawJson)
            val formInfo = root.optJSONArray(1) ?: return null
            val description = formInfo.optString(0, "").takeUnless { it == "null" }.orEmpty().trim()
            val itemsArray = formInfo.optJSONArray(1) ?: JSONArray()
            val docTitle = formInfo.optString(8, "").takeUnless { it == "null" || it.isBlank() }
                ?: root.optString(3, "").takeUnless { it == "null" || it.isBlank() }
                ?: fallbackTitle.replace(" - Google Forms", "").trim()
                    .ifBlank { "نموذج مستورد" }

            val questions = mutableListOf<FormQuestion>()
            val warnings = mutableListOf<ImportWarningItem>()
            var fullCount = 0
            var partialCount = 0
            var manualCount = 0

            for (i in 0 until itemsArray.length()) {
                val item = itemsArray.optJSONArray(i) ?: continue
                val qTitle = item.optString(1, "").takeUnless { it == "null" }.orEmpty().trim()
                val qDesc = item.optString(2, "").takeUnless { it == "null" }.orEmpty().trim()
                val typeCode = item.optInt(3, -1)
                val entryArray = item.optJSONArray(4)?.optJSONArray(0)
                val isRequired = entryArray?.optInt(2, 0) == 1

                if (qTitle.isBlank() && typeCode != 8) continue

                val optionsList = mutableListOf<ChoiceOption>()
                var allowOther = false
                val rawOptions = entryArray?.optJSONArray(1)
                if (rawOptions != null) {
                    for (j in 0 until rawOptions.length()) {
                        val optArr = rawOptions.optJSONArray(j) ?: continue
                        val optLabel = optArr.optString(0, "").takeUnless { it == "null" }.orEmpty().trim()
                        val isOtherFlag = optArr.optInt(4, 0) == 1
                        if (isOtherFlag) {
                            allowOther = true
                        } else if (optLabel.isNotBlank()) {
                            optionsList.add(ChoiceOption(label = optLabel))
                        }
                    }
                }

                when (typeCode) {
                    0 -> { // Short answer
                        questions.add(FormQuestion(type = QuestionType.SHORT_ANSWER, title = qTitle, description = qDesc, required = isRequired))
                        fullCount++
                    }
                    1 -> { // Paragraph
                        questions.add(FormQuestion(type = QuestionType.PARAGRAPH, title = qTitle, description = qDesc, required = isRequired))
                        fullCount++
                    }
                    2 -> { // Multiple choice
                        questions.add(
                            FormQuestion(
                                type = QuestionType.MULTIPLE_CHOICE,
                                title = qTitle,
                                description = qDesc,
                                required = isRequired,
                                options = optionsList,
                                allowOtherOption = allowOther
                            )
                        )
                        fullCount++
                    }
                    3 -> { // Dropdown
                        questions.add(
                            FormQuestion(
                                type = QuestionType.DROPDOWN,
                                title = qTitle,
                                description = qDesc,
                                required = isRequired,
                                options = optionsList
                            )
                        )
                        fullCount++
                    }
                    4 -> { // Checkboxes
                        questions.add(
                            FormQuestion(
                                type = QuestionType.CHECKBOXES,
                                title = qTitle,
                                description = qDesc,
                                required = isRequired,
                                options = optionsList,
                                allowOtherOption = allowOther
                            )
                        )
                        fullCount++
                    }
                    5 -> { // Linear scale
                        val minVal = rawOptions?.optJSONArray(0)?.optString(0)?.toIntOrNull() ?: 1
                        val maxVal = rawOptions?.let {
                            if (it.length() > 0) it.optJSONArray(it.length() - 1)?.optString(0)?.toIntOrNull() else null
                        } ?: 5
                        val labelsArr = entryArray?.optJSONArray(3)
                        val minLabel = labelsArr?.optString(0, "").takeUnless { it == "null" }.orEmpty()
                        val maxLabel = labelsArr?.optString(1, "").takeUnless { it == "null" }.orEmpty()
                        questions.add(
                            FormQuestion(
                                type = QuestionType.LINEAR_SCALE,
                                title = qTitle,
                                description = qDesc,
                                required = isRequired,
                                scaleMin = minVal,
                                scaleMax = maxVal.coerceAtLeast(minVal + 1),
                                scaleMinLabel = minLabel,
                                scaleMaxLabel = maxLabel
                            )
                        )
                        fullCount++
                    }
                    7 -> { // Grid / Checkbox Grid — explicitly warn per Section 6.3
                        val msg = "أسئلة الشبكة (Grid) غير مدعومة بالكامل في النسخة الأولى؛ يرجى مراجعتها وتحويلها يدويًا."
                        warnings.add(ImportWarningItem(qTitle, "Grid / Matrix", msg, ExtractionQuality.UNSUPPORTED_WARNING))
                        questions.add(
                            FormQuestion(
                                type = QuestionType.PARAGRAPH,
                                title = qTitle,
                                description = if (qDesc.isBlank()) "⚠ سؤال شبكة أصلي — يُنصح بتعديله" else qDesc,
                                required = isRequired,
                                importStatus = ExtractionQuality.UNSUPPORTED_WARNING,
                                importWarning = msg
                            )
                        )
                        manualCount++
                    }
                    8 -> { // Section break
                        questions.add(
                            FormQuestion(
                                type = QuestionType.SECTION,
                                title = qTitle.ifBlank { "قسم إضافي" },
                                description = qDesc
                            )
                        )
                        fullCount++
                    }
                    9 -> { // Date
                        questions.add(
                            FormQuestion(
                                type = QuestionType.DATE_TIME,
                                title = qTitle,
                                description = qDesc,
                                required = isRequired,
                                dateTimeMode = DateTimeMode.DATE
                            )
                        )
                        fullCount++
                    }
                    10 -> { // Time
                        questions.add(
                            FormQuestion(
                                type = QuestionType.DATE_TIME,
                                title = qTitle,
                                description = qDesc,
                                required = isRequired,
                                dateTimeMode = DateTimeMode.TIME
                            )
                        )
                        fullCount++
                    }
                    13 -> { // File upload — independent FormStudio Drive field + honest disclosure
                        val msg = "تم تحويل سؤال رفع الملفات إلى حقل رفع مستقل يرفع إلى مجلد Google Drive الخاص بـ FormStudio (وليس إلى Google Form الأصلي)."
                        warnings.add(ImportWarningItem(qTitle, "File upload", msg, ExtractionQuality.PARTIAL))
                        questions.add(
                            FormQuestion(
                                type = QuestionType.FILE_UPLOAD,
                                title = qTitle,
                                description = qDesc,
                                required = isRequired,
                                importStatus = ExtractionQuality.PARTIAL,
                                importWarning = msg
                            )
                        )
                        partialCount++
                    }
                    6 -> { // Title / Text description block -> convert to section header
                        questions.add(FormQuestion(type = QuestionType.SECTION, title = qTitle, description = qDesc))
                        partialCount++
                    }
                    else -> {
                        val msg = "نوع سؤال غير معروف (كود: $typeCode). يرجى التحقق من إعداده يدويًا."
                        warnings.add(ImportWarningItem(qTitle, "Type $typeCode", msg, ExtractionQuality.MANUAL_REQUIRED))
                        questions.add(
                            FormQuestion(
                                type = QuestionType.SHORT_ANSWER,
                                title = qTitle,
                                description = qDesc,
                                required = isRequired,
                                importStatus = ExtractionQuality.MANUAL_REQUIRED,
                                importWarning = msg
                            )
                        )
                        manualCount++
                    }
                }
            }

            val direction = if (containsArabic(docTitle) || questions.any { containsArabic(it.title) }) {
                LayoutDirectionMode.RTL
            } else {
                LayoutDirectionMode.LTR
            }

            val report = ImportReport(
                sourceUrl = sourceUrl,
                resolvedUrl = resolvedUrl,
                totalDetected = questions.size,
                fullyExtractedCount = fullCount,
                partiallyExtractedCount = partialCount,
                manualReviewCount = manualCount,
                warnings = warnings,
                extractionMethod = "FB_PUBLIC_LOAD_DATA_ JSON"
            )

            val schema = FormSchema(
                title = docTitle,
                description = description,
                locale = if (direction == LayoutDirectionMode.RTL) "ar" else "en",
                direction = direction,
                submitButtonText = if (direction == LayoutDirectionMode.RTL) "إرسال الإجابة" else "Submit",
                successMessage = if (direction == LayoutDirectionMode.RTL) "شكرًا لك! تم تسجيل إجابتك بنجاح." else "Thank you! Your response has been recorded.",
                questions = questions,
                sourceUrl = resolvedUrl,
                sourceImportReport = report
            )
            ImportResult.Success(schema, report)
        }.getOrNull()
    }

    private fun parseDomFallback(
        sourceUrl: String,
        resolvedUrl: String,
        doc: org.jsoup.nodes.Document
    ): ImportResult {
        val title = doc.select("meta[property=og:title]").attr("content")
            .ifBlank { doc.title().replace(" - Google Forms", "") }
            .trim()
            .ifBlank { "نموذج مستورد" }

        val description = doc.select("meta[property=og:description]").attr("content").trim()
        val headings = doc.select("div[role=heading], div.M7eMe, span.M7eMe")
            .map { it.text().replace("*", "").trim() }
            .filter { it.isNotBlank() && it != title }
            .distinct()

        if (headings.isEmpty() && title == "نموذج مستورد") {
            return ImportResult.Failure(
                reason = "لم يتم العثور على أسئلة مرئية",
                detail = "تأكد من أن الرابط يشير إلى صفحة المستجيب العامة (viewform) وليس رابط تحرير النموذج."
            )
        }

        val warnings = mutableListOf(
            ImportWarningItem(
                questionTitle = title,
                sourceType = "DOM Fallback",
                message = "تم الاستخراج الجزئي من عناصر HTML الظاهرة فقط. يرجى مراجعة أنواع الأسئلة والخيارات يدويًا.",
                severity = ExtractionQuality.PARTIAL
            )
        )

        val questions = headings.map { h ->
            FormQuestion(
                type = QuestionType.SHORT_ANSWER,
                title = h,
                importStatus = ExtractionQuality.MANUAL_REQUIRED,
                importWarning = "يرجى التحقق من نوع السؤال والخيارات يدويًا."
            )
        }

        val direction = if (containsArabic(title) || headings.any { containsArabic(it) }) {
            LayoutDirectionMode.RTL
        } else {
            LayoutDirectionMode.LTR
        }

        val report = ImportReport(
            sourceUrl = sourceUrl,
            resolvedUrl = resolvedUrl,
            totalDetected = questions.size,
            fullyExtractedCount = 0,
            partiallyExtractedCount = 0,
            manualReviewCount = questions.size,
            warnings = warnings,
            extractionMethod = "Jsoup DOM Fallback"
        )

        return ImportResult.Success(
            schema = FormSchema(
                title = title,
                description = description,
                locale = if (direction == LayoutDirectionMode.RTL) "ar" else "en",
                direction = direction,
                questions = questions,
                sourceUrl = resolvedUrl,
                sourceImportReport = report
            ),
            report = report
        )
    }

    private fun containsArabic(text: String): Boolean =
        text.any { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' }
}
