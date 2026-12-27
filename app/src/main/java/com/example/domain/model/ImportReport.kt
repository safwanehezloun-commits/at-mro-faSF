package com.example.domain.model

enum class ExtractionQuality(val labelAr: String) {
    EXTRACTED("مستخرج بالكامل"),
    PARTIAL("مستخرج جزئيًا"),
    MANUAL_REQUIRED("يتطلب مراجعة يدوية"),
    UNSUPPORTED_WARNING("عنصر غير مدعوم بالكامل")
}

data class ImportWarningItem(
    val questionTitle: String,
    val sourceType: String,
    val message: String,
    val severity: ExtractionQuality
)

data class ImportReport(
    val sourceUrl: String,
    val resolvedUrl: String,
    val extractedAt: Long = System.currentTimeMillis(),
    val totalDetected: Int = 0,
    val fullyExtractedCount: Int = 0,
    val partiallyExtractedCount: Int = 0,
    val manualReviewCount: Int = 0,
    val warnings: List<ImportWarningItem> = emptyList(),
    val extractionMethod: String = "FB_PUBLIC_LOAD_DATA_ + DOM"
)

sealed interface ImportResult {
    data class Success(val schema: FormSchema, val report: ImportReport) : ImportResult
    data class Failure(val reason: String, val detail: String, val isAuthRequired: Boolean = false) : ImportResult
}
