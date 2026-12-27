package com.example.domain.model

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
        val DEFAULT_ALLOWED_EXTENSIONS = listOf("PDF", "DOCX", "XLSX", "PPTX", "JPG", "PNG", "TXT", "CSV")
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
    val sourceUrl: String? = null,
    val sourceImportReport: ImportReport? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
