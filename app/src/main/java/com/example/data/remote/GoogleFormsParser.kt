package com.example.data.remote

import com.example.core.security.UrlSecurity
import com.example.domain.model.ChoiceOption
import com.example.domain.model.DateTimeMode
import com.example.domain.model.ExtractionQuality
import com.example.domain.model.FileUploadPolicy
import com.example.domain.model.FormQuestion
import com.example.domain.model.FormSchema
import com.example.domain.model.ImportReport
import com.example.domain.model.ImportResult
import com.example.domain.model.ImportWarningItem
import com.example.domain.model.LayoutDirectionMode
import com.example.domain.model.QuestionType
import com.example.domain.model.TextFormatType
import com.example.domain.model.ValidationRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.jsoup.Jsoup
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Fetches and parses public Google Forms respondent pages safely (Stable 1.0):
 * - Bounded HTTPS-only redirects (max 5 hops) with strict host/port/userInfo re-validation
 * - Strict 2.5 MB body cap with explicit truncation rejection (no silent cutoffs)
 * - Surfaces FB_PUBLIC_LOAD_DATA_ parse errors honestly when falling back to DOM
 * - Preserves Grid rows/columns, extracts basic branching/validation hints, and injects user FileUploadPolicy
 * - Uses deterministic formId derived from resolved source URL to detect duplicate re-imports
 */
class GoogleFormsParser {
    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun importFromUrl(
        rawUrl: String,
        defaultFilePolicy: FileUploadPolicy = FileUploadPolicy()
    ): ImportResult = withContext(Dispatchers.IO) {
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
            is FetchOutcome.Error -> ImportResult.Failure(
                reason = fetchOutcome.title,
                detail = fetchOutcome.detail,
                isAuthRequired = fetchOutcome.isAuth
            )
            is FetchOutcome.Success -> parseHtml(startUrl, fetchOutcome.finalUrl, fetchOutcome.html, defaultFilePolicy)
        }
    }

    /**
     * Exposed as internal helper for fast deterministic JVM unit tests.
     */
    internal fun parseHtml(
        sourceUrl: String,
        resolvedUrl: String,
        html: String,
        defaultFilePolicy: FileUploadPolicy = FileUploadPolicy()
    ): ImportResult {
        if (html.contains("ServiceLogin", ignoreCase = true) && !html.contains("FB_PUBLIC_LOAD_DATA_")) {
            return ImportResult.Failure(
                reason = "النموذج يتطلب تسجيل الدخول",
                detail = "الصفحة التي تم الوصول إليها هي صفحة تسجيل دخول Google ولا يمكن استيرادها دون صلاحية عامة.",
                isAuthRequired = true
            )
        }

        val doc = Jsoup.parse(html, resolvedUrl)
        val rawJson = extractFbPublicLoadData(html)
        var jsonParseFailureReason: String? = null
        if (rawJson != null) {
            val outcome = parsePublicLoadDataJson(sourceUrl, resolvedUrl, rawJson, doc.title(), defaultFilePolicy)
            if (outcome.isSuccess) {
                outcome.getOrNull()?.let { return it }
            } else {
                jsonParseFailureReason = outcome.exceptionOrNull()?.message ?: "بنية JSON غير متوافقة مع الصيغة المتوقعة."
            }
        }

        return parseDomFallback(sourceUrl, resolvedUrl, doc, jsonParseFailureReason)
    }

    private sealed interface FetchOutcome {
        data class Success(val finalUrl: String, val html: String) : FetchOutcome
        data class Error(val title: String, val detail: String, val isAuth: Boolean = false) : FetchOutcome
    }

    private fun fetchWithSafeRedirects(startUrl: String): FetchOutcome {
        var currentUrl = startUrl
        val maxRedirects = 5
        val maxBodyBytes = 2_500_000L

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
                if (contentLength > maxBodyBytes) {
                    return FetchOutcome.Error("حجم الصفحة كبير جدًا", "تجاوزت صفحة النموذج الحد الآمن المسموح به (2.5 MB).")
                }

                // Read strictly maxBodyBytes + 1 to reliably detect truncation even when Content-Length is absent
                val stream = body.byteStream()
                val buffer = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                var total = 0L
                while (true) {
                    val read = stream.read(chunk)
                    if (read == -1) break
                    total += read
                    if (total > maxBodyBytes) {
                        return FetchOutcome.Error(
                            title = "تم إيقاف التحليل لمنع الاقتطاع",
                            detail = "تجاوزت صفحة النموذج الحد الآمن (2.5 MB) وتم رفضها بدل استيراد بيانات ناقصة."
                        )
                    }
                    buffer.write(chunk, 0, read)
                }
                return FetchOutcome.Success(currentUrl, buffer.toString(Charsets.UTF_8.name()))
            }
        }
        return FetchOutcome.Error("تجاوز عدد التحويلات", "تجاوز الرابط الحد الأقصى للتحويلات المسموح به (5 تحويلات).")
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
                if (escape) escape = false
                else if (c == '\\') escape = true
                else if (c == '"') inString = false
            } else {
                when (c) {
                    '"' -> inString = true
                    '[' -> depth++
                    ']' -> {
                        depth--
                        if (depth == 0) return html.substring(startBracket, i + 1)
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
        fallbackTitle: String,
        defaultFilePolicy: FileUploadPolicy
    ): Result<ImportResult.Success> = runCatching {
        val root = JSONArray(rawJson)
        val formInfo = root.optJSONArray(1) ?: error("Missing formInfo block in FB_PUBLIC_LOAD_DATA_")
        val description = formInfo.optString(0, "").takeUnless { it == "null" }.orEmpty().trim()
        val itemsArray = formInfo.optJSONArray(1) ?: JSONArray()
        val docTitle = formInfo.optString(8, "").takeUnless { it == "null" || it.isBlank() }
            ?: root.optString(3, "").takeUnless { it == "null" || it.isBlank() }
            ?: fallbackTitle.replace(" - Google Forms", "").trim().ifBlank { "نموذج مستورد" }

        // Pre-map Google Forms source section IDs to stable generated question IDs for branching
        val sectionIdMap = mutableMapOf<String, String>()
        for (i in 0 until itemsArray.length()) {
            val item = itemsArray.optJSONArray(i) ?: continue
            val sourceItemId = item.optString(0, "").takeUnless { it == "null" || it.isBlank() }
            if (item.optInt(3, -1) == 8 && sourceItemId != null) {
                sectionIdMap[sourceItemId] = "sec_$sourceItemId"
            }
        }

        val questions = mutableListOf<FormQuestion>()
        val warnings = mutableListOf<ImportWarningItem>()
        var fullCount = 0
        var partialCount = 0
        var manualCount = 0

        for (i in 0 until itemsArray.length()) {
            val item = itemsArray.optJSONArray(i) ?: continue
            val sourceItemId = item.optString(0, "").takeUnless { it == "null" || it.isBlank() }
            val stableQid = if (sourceItemId != null) "q_gf_$sourceItemId" else "q_idx_$i"
            val qTitle = item.optString(1, "").takeUnless { it == "null" }.orEmpty().trim()
            val qDesc = item.optString(2, "").takeUnless { it == "null" }.orEmpty().trim()
            val typeCode = item.optInt(3, -1)
            val entriesOuter = item.optJSONArray(4)
            val entryArray = entriesOuter?.optJSONArray(0)
            val isRequired = entryArray?.optInt(2, 0) == 1

            if (qTitle.isBlank() && typeCode != 8) continue

            val optionsList = mutableListOf<ChoiceOption>()
            var allowOther = false
            val rawOptions = entryArray?.optJSONArray(1)
            if (rawOptions != null) {
                for (j in 0 until rawOptions.length()) {
                    val optArr = rawOptions.optJSONArray(j) ?: continue
                    val optLabel = optArr.optString(0, "").takeUnless { it == "null" }.orEmpty().trim()
                    val jumpTargetRaw = optArr.optString(2, "").takeUnless { it == "null" || it.isBlank() || it == "-2" || it == "-3" }
                    val mappedJump = jumpTargetRaw?.let { sectionIdMap[it] }
                    val isOtherFlag = optArr.optInt(4, 0) == 1
                    if (isOtherFlag) {
                        allowOther = true
                    } else if (optLabel.isNotBlank()) {
                        optionsList.add(ChoiceOption(id = "opt_${stableQid}_$j", label = optLabel, goToSectionId = mappedJump))
                    }
                }
            }

            val extractedValidation = extractValidationRule(entryArray)

            when (typeCode) {
                0 -> {
                    questions.add(
                        FormQuestion(
                            id = stableQid,
                            type = if (extractedValidation.isNumericRule) QuestionType.NUMBER else QuestionType.SHORT_ANSWER,
                            title = qTitle,
                            description = qDesc,
                            required = isRequired,
                            validation = extractedValidation.rule
                        )
                    )
                    fullCount++
                }
                1 -> {
                    questions.add(
                        FormQuestion(
                            id = stableQid,
                            type = QuestionType.PARAGRAPH,
                            title = qTitle,
                            description = qDesc,
                            required = isRequired,
                            validation = extractedValidation.rule
                        )
                    )
                    fullCount++
                }
                2 -> {
                    questions.add(
                        FormQuestion(
                            id = stableQid,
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
                3 -> {
                    questions.add(
                        FormQuestion(
                            id = stableQid,
                            type = QuestionType.DROPDOWN,
                            title = qTitle,
                            description = qDesc,
                            required = isRequired,
                            options = optionsList
                        )
                    )
                    fullCount++
                }
                4 -> {
                    questions.add(
                        FormQuestion(
                            id = stableQid,
                            type = QuestionType.CHECKBOXES,
                            title = qTitle,
                            description = qDesc,
                            required = isRequired,
                            options = optionsList,
                            allowOtherOption = allowOther,
                            validation = extractedValidation.rule
                        )
                    )
                    fullCount++
                }
                5 -> {
                    val minVal = rawOptions?.optJSONArray(0)?.optString(0)?.toIntOrNull() ?: 1
                    val maxVal = rawOptions?.let {
                        if (it.length() > 0) it.optJSONArray(it.length() - 1)?.optString(0)?.toIntOrNull() else null
                    } ?: 5
                    val labelsArr = entryArray?.optJSONArray(3)
                    val minLabel = labelsArr?.optString(0, "").takeUnless { it == "null" }.orEmpty()
                    val maxLabel = labelsArr?.optString(1, "").takeUnless { it == "null" }.orEmpty()
                    questions.add(
                        FormQuestion(
                            id = stableQid,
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
                7 -> { // Grid / Checkbox Grid — preserve exact rows & columns honestly (Audit #15, #16)
                    val rows = mutableListOf<String>()
                    val cols = mutableListOf<String>()
                    var multiSelectGrid = false
                    if (entriesOuter != null) {
                        for (rIdx in 0 until entriesOuter.length()) {
                            val rowEntry = entriesOuter.optJSONArray(rIdx) ?: continue
                            val rowLabel = rowEntry.optJSONArray(3)?.optString(0, "")
                                ?.takeUnless { it == "null" || it.isBlank() }.orEmpty()
                            if (rowLabel.isNotBlank()) rows.add(rowLabel)
                            if (rIdx == 0) {
                                multiSelectGrid = rowEntry.optInt(11, 0) == 1
                                val colArr = rowEntry.optJSONArray(1)
                                if (colArr != null) {
                                    for (cIdx in 0 until colArr.length()) {
                                        val cLabel = colArr.optJSONArray(cIdx)?.optString(0, "")
                                            ?.takeUnless { it == "null" || it.isBlank() }.orEmpty()
                                        if (cLabel.isNotBlank()) cols.add(cLabel)
                                    }
                                }
                            }
                        }
                    }
                    val msg = "سؤال شبكة (Grid): تم حفظ ${rows.size} صفوف و${cols.size} أعمدة للرجوع إليها، لكن أسئلة الشبكة تتطلب مراجعة/تحويلًا قبل النشر."
                    warnings.add(ImportWarningItem(qTitle, "Grid / Matrix", msg, ExtractionQuality.UNSUPPORTED_WARNING))
                    questions.add(
                        FormQuestion(
                            id = stableQid,
                            type = QuestionType.MULTIPLE_CHOICE,
                            title = qTitle,
                            description = qDesc,
                            required = isRequired,
                            options = cols.mapIndexed { idx, c -> ChoiceOption(id = "col_${stableQid}_$idx", label = c) },
                            gridRows = rows,
                            gridColumns = cols,
                            isMultiSelectGrid = multiSelectGrid,
                            importStatus = ExtractionQuality.UNSUPPORTED_WARNING,
                            importWarning = msg
                        )
                    )
                    manualCount++
                }
                8 -> {
                    val secId = if (sourceItemId != null) sectionIdMap[sourceItemId] ?: stableQid else stableQid
                    questions.add(FormQuestion(id = secId, type = QuestionType.SECTION, title = qTitle.ifBlank { "قسم إضافي" }, description = qDesc))
                    fullCount++
                }
                9 -> {
                    questions.add(FormQuestion(id = stableQid, type = QuestionType.DATE_TIME, title = qTitle, description = qDesc, required = isRequired, dateTimeMode = DateTimeMode.DATE))
                    fullCount++
                }
                10 -> {
                    questions.add(FormQuestion(id = stableQid, type = QuestionType.DATE_TIME, title = qTitle, description = qDesc, required = isRequired, dateTimeMode = DateTimeMode.TIME))
                    fullCount++
                }
                13 -> {
                    val msg = "تم تحويل سؤال رفع الملفات إلى حقل رفع مستقل يرفع إلى مجلد Google Drive الخاص بـ FormStudio وفق سياسة الإعدادات (${defaultFilePolicy.maxFiles} ملفات، ${defaultFilePolicy.maxFileSizeMb} MB)."
                    warnings.add(ImportWarningItem(qTitle, "File upload", msg, ExtractionQuality.PARTIAL))
                    questions.add(
                        FormQuestion(
                            id = stableQid,
                            type = QuestionType.FILE_UPLOAD,
                            title = qTitle,
                            description = qDesc,
                            required = isRequired,
                            filePolicy = defaultFilePolicy,
                            importStatus = ExtractionQuality.PARTIAL,
                            importWarning = msg
                        )
                    )
                    partialCount++
                }
                6 -> {
                    questions.add(FormQuestion(id = stableQid, type = QuestionType.SECTION, title = qTitle, description = qDesc))
                    partialCount++
                }
                else -> {
                    val msg = "نوع سؤال غير معروف (كود: $typeCode). يرجى التحقق من إعداده يدويًا."
                    warnings.add(ImportWarningItem(qTitle, "Type $typeCode", msg, ExtractionQuality.MANUAL_REQUIRED))
                    questions.add(
                        FormQuestion(
                            id = stableQid,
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

        ImportResult.Success(
            schema = FormSchema(
                formId = deterministicFormId(resolvedUrl),
                title = docTitle,
                description = description,
                locale = if (direction == LayoutDirectionMode.RTL) "ar" else "en",
                direction = direction,
                submitButtonText = if (direction == LayoutDirectionMode.RTL) "إرسال الإجابة" else "Submit",
                successMessage = if (direction == LayoutDirectionMode.RTL) "شكرًا لك! تم تسجيل إجابتك بنجاح." else "Thank you! Your response has been recorded.",
                questions = questions,
                sourceUrl = resolvedUrl,
                sourceImportReport = report
            ),
            report = report
        )
    }

    private data class ParsedValidation(
        val rule: ValidationRule,
        val isNumericRule: Boolean = false
    )

    private fun extractValidationRule(entryArray: JSONArray?): ParsedValidation {
        val rulesArr = entryArray?.optJSONArray(4)?.optJSONArray(0) ?: return ParsedValidation(ValidationRule())
        val category = rulesArr.optInt(0, -1)
        val subType = rulesArr.optInt(1, -1)
        val args = rulesArr.optJSONArray(2)
        val firstArg = args?.optString(0)?.toDoubleOrNull()
        val secondArg = args?.optString(1)?.toDoubleOrNull()

        return when (category) {
            2 -> when (subType) { // Text validation
                102 -> ParsedValidation(ValidationRule(textFormat = TextFormatType.EMAIL))
                103 -> ParsedValidation(ValidationRule(textFormat = TextFormatType.URL))
                else -> ParsedValidation(ValidationRule())
            }
            6 -> when (subType) { // Length validation
                202 -> ParsedValidation(ValidationRule(maxLength = firstArg?.toInt()))
                203 -> ParsedValidation(ValidationRule(minLength = firstArg?.toInt()))
                else -> ParsedValidation(ValidationRule())
            }
            1 -> { // Number validation
                val rule = when (subType) {
                    1, 2 -> ValidationRule(minNumber = firstArg)
                    3, 4 -> ValidationRule(maxNumber = firstArg)
                    5 -> ValidationRule(minNumber = firstArg, maxNumber = firstArg)
                    7 -> ValidationRule(minNumber = firstArg, maxNumber = secondArg)
                    9 -> ValidationRule()
                    10 -> ValidationRule(allowDecimal = false)
                    else -> ValidationRule()
                }
                ParsedValidation(
                    rule = rule,
                    isNumericRule = subType in setOf(1, 2, 3, 4, 5, 7, 9, 10)
                )
            }
            7 -> when (subType) { // Checkbox count
                200 -> ParsedValidation(ValidationRule(minChoices = firstArg?.toInt()))
                201 -> ParsedValidation(ValidationRule(maxChoices = firstArg?.toInt()))
                204 -> ParsedValidation(ValidationRule(minChoices = firstArg?.toInt(), maxChoices = firstArg?.toInt()))
                else -> ParsedValidation(ValidationRule())
            }
            else -> ParsedValidation(ValidationRule())
        }
    }

    private fun parseDomFallback(
        sourceUrl: String,
        resolvedUrl: String,
        doc: org.jsoup.nodes.Document,
        jsonFailureReason: String?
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
                detail = jsonFailureReason ?: "تأكد من أن الرابط يشير إلى صفحة المستجيب العامة (viewform) وليس رابط تحرير النموذج."
            )
        }

        val warnings = mutableListOf(
            ImportWarningItem(
                questionTitle = title,
                sourceType = "DOM Fallback",
                message = buildString {
                    append("تم الاستخراج الجزئي من عناصر HTML الظاهرة فقط. يرجى مراجعة أنواع الأسئلة والخيارات يدويًا قبل النشر.")
                    if (!jsonFailureReason.isNullOrBlank()) append(" (سبب تعذر JSON: $jsonFailureReason)")
                },
                severity = ExtractionQuality.PARTIAL
            )
        )

        val questions = headings.mapIndexed { idx, h ->
            FormQuestion(
                id = "q_dom_$idx",
                type = QuestionType.SHORT_ANSWER,
                title = h,
                importStatus = ExtractionQuality.MANUAL_REQUIRED,
                importWarning = "عنصر مستخرج من HTML فقط — يجب تأكيد نوع السؤال وخياراته يدويًا."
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
                formId = deterministicFormId(resolvedUrl),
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

    private fun deterministicFormId(resolvedUrl: String): String {
        val normalized = resolvedUrl.substringBefore('?').substringBefore('#').trimEnd('/')
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        val hex = digest.take(5).joinToString("") { "%02x".format(it) }
        return "fs_imp_$hex"
    }

    private fun containsArabic(text: String): Boolean =
        text.any { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' }
}
