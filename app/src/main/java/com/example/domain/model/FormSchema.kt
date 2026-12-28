package com.example.domain.model

import com.example.data.local.FormProjectEntity
import java.security.MessageDigest
import java.util.UUID

enum class QuestionType(val labelAr: String, val labelEn: String) {
    SHORT_ANSWER("إجابة قصيرة", "Short answer"),
    PARAGRAPH("فقرة نصية", "Paragraph"),
    MULTIPLE_CHOICE("اختيار واحد", "Multiple choice"),
    CHECKBOXES("اختيارات متعددة", "Checkboxes"),
    DROPDOWN("قائمة منسدلة", "Dropdown"),
    NUMBER("رقم", "Number"),
    DATE_TIME("تاريخ / وقت", "Date / Time"),
    LINEAR_SCALE("مقياس خطي / تقييم", "Linear scale"),
    FILE_UPLOAD("رفع ملفات", "File upload"),
    SECTION("قسم / صفحة", "Section break")
}

enum class TextFormatType(val labelAr: String) {
    NONE("بدون قيد"),
    EMAIL("بريد إلكتروني"),
    URL("رابط إلكتروني")
}

enum class DateTimeMode(val labelAr: String) {
    DATE("تاريخ"),
    TIME("وقت"),
    DATE_TIME("تاريخ ووقت")
}

data class ValidationRule(
    val minLength: Int? = null,
    val maxLength: Int? = null,
    val textFormat: TextFormatType = TextFormatType.NONE,
    val minNumber: Double? = null,
    val maxNumber: Double? = null,
    val allowDecimal: Boolean = true,
    val minChoices: Int? = null,
    val maxChoices: Int? = null
)

data class FileUploadPolicy(
    val maxFiles: Int = 3,
    val maxFileSizeMb: Int = 10,
    val allowedExtensions: List<String> = DEFAULT_ALLOWED_EXTENSIONS
) {
    companion object {
        val DEFAULT_ALLOWED_EXTENSIONS = listOf("PDF", "DOCX", "XLSX", "PPTX", "JPG", "JPEG", "PNG", "TXT", "CSV")
        val BLOCKED_EXTENSIONS = setOf("EXE", "APK", "SH", "JS", "BAT", "CMD", "MSI", "PS1", "DLL", "JAR")
    }
}

data class ChoiceOption(
    val id: String = "opt_${UUID.randomUUID().toString().take(8)}",
    val label: String,
    val goToSectionId: String? = null
)

data class FormQuestion(
    val id: String = "q_${UUID.randomUUID().toString().take(8)}",
    val type: QuestionType,
    val title: String,
    val description: String = "",
    val placeholder: String = "",
    val required: Boolean = false,
    val options: List<ChoiceOption> = emptyList(),
    val allowOtherOption: Boolean = false,
    val validation: ValidationRule = ValidationRule(),
    val scaleMin: Int = 1,
    val scaleMax: Int = 5,
    val scaleMinLabel: String = "منخفض",
    val scaleMaxLabel: String = "مرتفع",
    val dateTimeMode: DateTimeMode = DateTimeMode.DATE,
    val filePolicy: FileUploadPolicy = FileUploadPolicy(),
    val gridRows: List<String> = emptyList(),
    val gridColumns: List<String> = emptyList(),
    val isMultiSelectGrid: Boolean = false,
    val goToSectionId: String? = null,
    val importStatus: ExtractionQuality = ExtractionQuality.EXTRACTED,
    val importWarning: String? = null
)

enum class FormStatus(val labelAr: String) {
    DRAFT("مسودة"),
    PUBLISHED("منشور"),
    PAUSED("موقف")
}

data class FormSchema(
    val formId: String = "fs_${UUID.randomUUID().toString().replace("-", "").take(12)}",
    val title: String = "نموذج جديد بدون عنوان",
    val description: String = "",
    val submitButtonText: String = "إرسال الإجابة",
    val successMessage: String = "شكرًا لك! تم تسجيل إجابتك بنجاح.",
    val locale: String = "ar",
    val direction: LayoutDirectionMode = LayoutDirectionMode.RTL,
    val questions: List<FormQuestion> = emptyList(),
    val theme: FormThemeConfig = FormThemeConfig(),
    val status: FormStatus = FormStatus.DRAFT,
    val schemaVersion: Int = 1,
    val maxSubmitsPerMinute: Int = 120,
    val sourceUrl: String? = null,
    val sourceImportReport: ImportReport? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

fun FormQuestion.hasUnresolvedGrid(): Boolean =
    gridRows.isNotEmpty() || (importStatus == ExtractionQuality.UNSUPPORTED_WARNING && (gridRows.isNotEmpty() || gridColumns.isNotEmpty()))

fun FormSchema.hasUnresolvedGridQuestions(): Boolean = questions.any { it.hasUnresolvedGrid() }

fun FormSchema.convertGridQuestionToRows(questionId: String): FormSchema {
    val target = questions.firstOrNull { it.id == questionId } ?: return this
    if (target.gridRows.isEmpty()) return this
    val expanded = target.gridRows.mapIndexed { idx, rowLabel ->
        FormQuestion(
            id = "${target.id}_r$idx",
            type = if (target.isMultiSelectGrid) QuestionType.CHECKBOXES else QuestionType.MULTIPLE_CHOICE,
            title = "${target.title} — $rowLabel",
            description = target.description,
            required = target.required,
            options = target.gridColumns.mapIndexed { cIdx, c ->
                ChoiceOption(id = "col_${target.id}_${idx}_$cIdx", label = c)
            },
            importStatus = ExtractionQuality.EXTRACTED,
            importWarning = null
        )
    }
    val updatedList = buildList {
        questions.forEach { q ->
            if (q.id == questionId) addAll(expanded) else add(q)
        }
    }
    return copy(questions = updatedList)
}

fun FormSchema.contentFingerprint(): String {
    val sb = StringBuilder()
    sb.append(formId).append('|')
        .append(title).append('|')
        .append(description).append('|')
        .append(submitButtonText).append('|')
        .append(successMessage).append('|')
        .append(locale).append('|')
        .append(direction.name).append('|')
        .append(maxSubmitsPerMinute).append('|')
        .append(theme.resolvedPresetId.name).append('|')
        .append(theme.resolvedFlowMode.name).append('|')
        .append(theme.resolvedLayoutPreset.name).append('|')
        .append(theme.pageWidth.name).append('|')
        .append(theme.fontChoice.name).append('|')
        .append(theme.qualityTier.name).append('|')
        .append(theme.useCustomColors).append('|')
        .append(theme.primaryColorHex).append('|')
        .append(theme.secondaryColorHex).append('|')
        .append(theme.backgroundColorHex).append('|')
        .append(theme.surfaceColorHex).append('|')
        .append(theme.textColorHex).append('|')
        .append(theme.borderColorHex).append('|')
        .append(theme.cornerRadiusDp).append('|')
        .append(theme.fieldSpacingDp).append('|')
        .append(theme.titleSizeSp).append('|')
        .append(theme.bodySizeSp).append('|')
        .append(theme.reducedMotion).append('|')
        .append(theme.enableAnimations).append('|')

    questions.forEach { q ->
        sb.append(q.id).append(':')
            .append(q.type.name).append(':')
            .append(q.title).append(':')
            .append(q.description).append(':')
            .append(q.placeholder).append(':')
            .append(q.required).append(':')
            .append(q.allowOtherOption).append(':')
            .append(q.validation.minLength).append(':')
            .append(q.validation.maxLength).append(':')
            .append(q.validation.textFormat.name).append(':')
            .append(q.validation.minNumber).append(':')
            .append(q.validation.maxNumber).append(':')
            .append(q.validation.allowDecimal).append(':')
            .append(q.validation.minChoices).append(':')
            .append(q.validation.maxChoices).append(':')
            .append(q.scaleMin).append(':')
            .append(q.scaleMax).append(':')
            .append(q.scaleMinLabel).append(':')
            .append(q.scaleMaxLabel).append(':')
            .append(q.dateTimeMode.name).append(':')
            .append(q.filePolicy.maxFiles).append(':')
            .append(q.filePolicy.maxFileSizeMb).append(':')
            .append(q.filePolicy.allowedExtensions.joinToString(",")).append(':')
            .append(q.gridRows.joinToString(",")).append(':')
            .append(q.gridColumns.joinToString(",")).append(':')
            .append(q.isMultiSelectGrid).append(':')
            .append(q.goToSectionId).append(':')
        q.options.forEach { o ->
            sb.append(o.id).append('=').append(o.label).append('=').append(o.goToSectionId).append(';')
        }
        sb.append('\n')
    }
    val digest = MessageDigest.getInstance("SHA-256").digest(sb.toString().toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

fun FormSchema.hasUnpublishedDraftChanges(project: FormProjectEntity?): Boolean {
    if (project == null || project.publishedLongUrl.isNullOrBlank()) return false
    val publishedHash = project.publishedSchemaHash
    return if (!publishedHash.isNullOrBlank()) {
        publishedHash != contentFingerprint()
    } else {
        updatedAt > project.updatedAt
    }
}
