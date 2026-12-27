package com.example

import com.example.core.security.UrlSecurity
import com.example.data.remote.AppsScriptTemplates
import com.example.data.remote.GoogleFormsParser
import com.example.data.renderer.FormHtmlRenderer
import com.example.domain.model.ChoiceOption
import com.example.domain.model.ExtractionQuality
import com.example.domain.model.FileUploadPolicy
import com.example.domain.model.FormFlowMode
import com.example.domain.model.FormQuestion
import com.example.domain.model.FormSchema
import com.example.domain.model.FormTemplateType
import com.example.domain.model.FormThemeConfig
import com.example.domain.model.ImportResult
import com.example.domain.model.QuestionType
import com.example.domain.model.ThemeCatalog
import com.example.domain.model.ThemeMigration
import com.example.domain.model.ThemePresetId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FormStudioUnitTests {

    @Test
    fun urlSecurity_enforcesHttpsAndStrictGoogleFormsAllowlist() {
        assertTrue(UrlSecurity.validateGoogleFormUrl("https://docs.google.com/forms/d/e/1FAIpQL/viewform") is UrlSecurity.UrlValidation.Valid)
        assertTrue(UrlSecurity.validateGoogleFormUrl("https://forms.gle/AbCdEf123") is UrlSecurity.UrlValidation.Valid)
        assertTrue(UrlSecurity.validateGoogleFormUrl("http://docs.google.com/forms/d/e/1FAIpQL/viewform") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateGoogleFormUrl("https://evil.com/forms/d/e/1/viewform") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateGoogleFormUrl("https://127.0.0.1/forms/test") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateGoogleFormUrl("https://user:pass@docs.google.com/forms/d/e/1/viewform") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateGoogleFormUrl("https://docs.google.com:8443/forms/d/e/1/viewform") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateAppsScriptUrl("https://script.google.com/macros/s/abc/dev") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateAppsScriptUrl("https://script.google.com/macros/s/abc/exec") is UrlSecurity.UrlValidation.Valid)
    }

    @Test
    fun urlSecurity_escapesXssSanitizesHexAndFormulaCells() {
        assertEquals("&lt;script&gt;&quot;&#39;&amp;", UrlSecurity.escapeHtml("<script>\"'&"))
        assertEquals("#0B4F6C", UrlSecurity.sanitizeHexColor("red;background:url(evil)", "#0B4F6C"))
        assertEquals("#12AB34", UrlSecurity.sanitizeHexColor("#12AB34", "#0B4F6C"))
        assertEquals("'=SUM(A1)", UrlSecurity.sanitizeFormulaCell("=SUM(A1)"))
        assertEquals("'+cmd", UrlSecurity.sanitizeFormulaCell("+cmd"))
        assertEquals("normal text", UrlSecurity.sanitizeFormulaCell("normal text"))
    }

    @Test
    fun parser_extractsJsonPreservesGridAndUsesDeterministicId() {
        val sampleHtml = """
            <html><head><title>استبيان تجريبي - Google Forms</title></head>
            <body><script>var FB_PUBLIC_LOAD_DATA_ = [null,["وصف النموذج",[
                [101,"الاسم الكامل","",0,[[111,null,1]]],
                [102,"تقييم الشبكة","",7,[
                    [201,[["ممتاز"],["جيد"]],0,["السرعة"],null,null,null,null,null,null,null,0],
                    [202,[["ممتاز"],["جيد"]],0,["الجودة"]]
                ]],
                [103,"ارفع ملفك","",13,[[301,null,1]]]
            ],null,null,null,null,null,null,"استبيان تجريبي"],null,"استبيان تجريبي"];</script></body></html>
        """.trimIndent()
        val parser = GoogleFormsParser()
        val customPolicy = FileUploadPolicy(maxFiles = 5, maxFileSizeMb = 15, allowedExtensions = listOf("PDF", "PNG"))
        val res1 = parser.parseHtml("https://forms.gle/test", "https://docs.google.com/forms/d/e/XYZ/viewform", sampleHtml, customPolicy)
        val res2 = parser.parseHtml("https://forms.gle/test", "https://docs.google.com/forms/d/e/XYZ/viewform?usp=sf_link", sampleHtml, customPolicy)

        assertTrue(res1 is ImportResult.Success)
        assertTrue(res2 is ImportResult.Success)
        val s1 = (res1 as ImportResult.Success).schema
        val s2 = (res2 as ImportResult.Success).schema

        // Deterministic formId ignores query string differences
        assertEquals(s1.formId, s2.formId)
        assertEquals(3, s1.questions.size)

        val grid = s1.questions[1]
        assertEquals(ExtractionQuality.UNSUPPORTED_WARNING, grid.importStatus)
        assertEquals(listOf("السرعة", "الجودة"), grid.gridRows)
        assertEquals(listOf("ممتاز", "جيد"), grid.gridColumns)

        val upload = s1.questions[2]
        assertEquals(QuestionType.FILE_UPLOAD, upload.type)
        assertEquals(5, upload.filePolicy.maxFiles)
        assertEquals(15, upload.filePolicy.maxFileSizeMb)
    }

    @Test
    fun themeCatalog_hasAll30UniqueThemesAndLosslessMigration() {
        val themes = ThemeCatalog.allThemes
        assertEquals(30, themes.size)
        assertEquals(30, themes.map { it.id }.toSet().size)
        assertEquals((1..30).toSet(), themes.map { it.number }.toSet())
        assertEquals(ThemePresetId.entries.toSet(), themes.map { it.id }.toSet())

        // Verify lossless migration for all 5 legacy Beta templates
        assertEquals(ThemePresetId.MINIMALISM, ThemeMigration.presetForLegacy(FormTemplateType.MINIMAL))
        assertEquals(ThemePresetId.GLASSMORPHISM, ThemeMigration.presetForLegacy(FormTemplateType.GLASS))
        assertEquals(ThemePresetId.AURORA, ThemeMigration.presetForLegacy(FormTemplateType.GRADIENT))
        assertEquals(ThemePresetId.MINIMALISM, ThemeMigration.presetForLegacy(FormTemplateType.STEP_BY_STEP))
        assertEquals(ThemePresetId.EDITORIAL_MAGAZINE, ThemeMigration.presetForLegacy(FormTemplateType.EDITORIAL))

        // STEP_BY_STEP separates flow mode from visual preset
        val legacyStep = FormThemeConfig(template = FormTemplateType.STEP_BY_STEP).migrated()
        assertEquals(ThemePresetId.MINIMALISM, legacyStep.presetId)
        assertEquals(FormFlowMode.STEP_BY_STEP, legacyStep.flowMode)

        // Switching preset preserves flowMode without mutating navigation behavior
        val switched = legacyStep.withPreset(ThemePresetId.CYBERPUNK)
        assertEquals(ThemePresetId.CYBERPUNK, switched.presetId)
        assertEquals(FormFlowMode.STEP_BY_STEP, switched.flowMode)

        // Reset colors restores active preset palette while keeping custom layout/flow
        val customized = switched.copy(useCustomColors = true, primaryColorHex = "#123456")
        val reset = customized.resetColorsOnly()
        assertFalse(reset.useCustomColors)
        assertEquals(ThemeCatalog.get(ThemePresetId.CYBERPUNK).tokens.primaryHex, reset.primaryColorHex)
        assertEquals(FormFlowMode.STEP_BY_STEP, reset.flowMode)
    }

    @Test
    fun renderer_unifiesEngineV2WithAll30ThemesAndAccessibleMarkup() {
        assertEquals("2.0.0", FormHtmlRenderer.ENGINE_VERSION)

        val schema = FormSchema(
            title = "اختبار </script><img src=x onerror=alert(1)>",
            questions = listOf(
                FormQuestion(id = "q1", type = QuestionType.MULTIPLE_CHOICE, title = "خيارك؟", options = listOf(ChoiceOption(label = "أ")), allowOtherOption = true),
                FormQuestion(id = "q2", type = QuestionType.FILE_UPLOAD, title = "ملف", required = true)
            )
        )
        val previewHtml = FormHtmlRenderer.renderPreviewHtml(
            schema.copy(theme = schema.theme.withPreset(ThemePresetId.NEO_BRUTALISM).copy(flowMode = FormFlowMode.STEP_BY_STEP))
        )
        val registryJson = FormHtmlRenderer.buildThemeRegistryJson()
        ThemePresetId.entries.forEach { presetId ->
            assertTrue("Missing preset in registry JSON: $presetId", registryJson.contains("\"${presetId.name}\":{"))
        }

        // Script breakout escaping & title HTML escaping
        assertFalse(previewHtml.contains("</script><img src=x"))
        assertTrue(previewHtml.contains("<\\/script>"))
        assertTrue(previewHtml.contains("const FS_ENGINE_VERSION = '2.0.0';"))
        assertTrue(previewHtml.contains("for=\"input_"))
        assertTrue(previewHtml.contains("id=\"other_"))
        assertTrue(previewHtml.contains("name=\""))
        assertTrue(previewHtml.contains("prefers-reduced-motion"))
        assertTrue(previewHtml.contains("renderFormStudio"))

        // Published Index.html must come from the exact same renderer engine
        val indexHtml = AppsScriptTemplates.indexHtml
        assertTrue(indexHtml.contains("const FS_ENGINE_VERSION = '2.0.0';"))
        assertTrue(indexHtml.contains("renderFormStudio"))
        assertTrue(indexHtml.contains("uploadAllowedFile"))
        assertTrue(indexHtml.contains("withFailureHandler"))
        assertTrue(indexHtml.contains("STEP_BY_STEP"))
        assertTrue(indexHtml.contains("safeHex"))
    }

    @Test
    fun appsScriptKit_meetsStableV1ContractsAndP0Fixes() {
        val code = AppsScriptTemplates.codeGs
        // P0 upload_status index [7] (not [8]) and EXPIRED exclusion
        assertTrue(code.contains("existingRows[i][7]"))
        assertFalse(code.contains("existingRows[i][8] !== 'DELETED'"))
        assertTrue(code.contains("EXPIRED"))
        // Upload caps, magic MIME verification, daily cleanup trigger
        assertTrue(code.contains("MAX_TOTAL_UPLOAD_BYTES_PER_SUBMISSION"))
        assertTrue(code.contains("verifyMagicMime_"))
        assertTrue(code.contains("cleanupPendingUploads"))
        assertTrue(code.contains("ensureCleanupTrigger_"))
        // Validation & pagination & formula sanitization & UTF-8 BOM CSV
        assertTrue(code.contains("allowOtherOption"))
        assertTrue(code.contains("allowDecimal"))
        assertTrue(code.contains("DATE_TIME"))
        assertTrue(code.contains("responses: responses"))
        assertTrue(code.contains("sanitizeCell_"))
        assertTrue(code.contains("exportFormCsv_"))
        assertTrue(code.contains("\\uFEFF"))
        assertTrue(AppsScriptTemplates.manifestJson.contains("script.scriptapp"))
    }
}
