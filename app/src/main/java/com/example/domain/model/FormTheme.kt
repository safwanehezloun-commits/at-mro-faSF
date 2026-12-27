package com.example.domain.model

enum class FormTemplateType(
    val labelAr: String,
    val labelEn: String,
    val bestForAr: String,
    val previewPrimaryHex: String,
    val previewBgHex: String
) {
    MINIMAL(
        labelAr = "بسيط Minimal",
        labelEn = "Minimal",
        bestForAr = "الاستبيانات الأكاديمية والرسمية",
        previewPrimaryHex = "#0B4F6C",
        previewBgHex = "#F8FAFC"
    ),
    GLASS(
        labelAr = "زجاجي Glass",
        labelEn = "Glass",
        bestForAr = "النماذج الحديثة القصيرة",
        previewPrimaryHex = "#0E7490",
        previewBgHex = "#E0F2FE"
    ),
    GRADIENT(
        labelAr = "متدرج Gradient",
        labelEn = "Gradient",
        bestForAr = "التسجيل والفعاليات",
        previewPrimaryHex = "#0F766E",
        previewBgHex = "#0B4F6C"
    ),
    STEP_BY_STEP(
        labelAr = "خطوة بخطوة Step",
        labelEn = "Step-by-Step",
        bestForAr = "النماذج الطويلة والتفاعلية",
        previewPrimaryHex = "#0D9488",
        previewBgHex = "#F0FDFA"
    ),
    EDITORIAL(
        labelAr = "تحريري Editorial",
        labelEn = "Editorial",
        bestForAr = "النماذج التعريفية ذات المحتوى",
        previewPrimaryHex = "#1E3A5F",
        previewBgHex = "#FAF8F5"
    )
}

enum class LayoutDirectionMode(val labelAr: String, val htmlDir: String) {
    RTL("من اليمين لليسار (RTL)", "rtl"),
    LTR("من اليسار لليمين (LTR)", "ltr")
}

enum class PageWidthMode(val labelAr: String, val cssMaxWidth: String) {
    NARROW("ضيق", "560px"),
    MEDIUM("متوسط", "720px"),
    WIDE("واسع", "920px")
}

enum class FormFontChoice(val labelAr: String, val cssFamily: String) {
    CAIRO("Cairo (عصري)", "'Cairo', system-ui, sans-serif"),
    IBM_PLEX("IBM Plex Sans Arabic", "'IBM Plex Sans Arabic', system-ui, sans-serif"),
    SYSTEM("خط النظام", "system-ui, -apple-system, sans-serif")
}

data class FormThemeConfig(
    val template: FormTemplateType = FormTemplateType.MINIMAL,
    val primaryColorHex: String = "#0B4F6C",
    val secondaryColorHex: String = "#0D9488",
    val backgroundColorHex: String = "#F6F9FB",
    val surfaceColorHex: String = "#FFFFFF",
    val textColorHex: String = "#0F172A",
    val borderColorHex: String = "#CBD8E0",
    val errorColorHex: String = "#DC2626",
    val successColorHex: String = "#059669",
    val fontChoice: FormFontChoice = FormFontChoice.IBM_PLEX,
    val titleSizeSp: Int = 26,
    val bodySizeSp: Int = 15,
    val cornerRadiusDp: Int = 14,
    val fieldSpacingDp: Int = 18,
    val pageWidth: PageWidthMode = PageWidthMode.MEDIUM,
    val enableAnimations: Boolean = true
)
