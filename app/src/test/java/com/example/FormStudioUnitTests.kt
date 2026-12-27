package com.example

import com.example.core.security.UrlSecurity
import com.example.data.remote.AppsScriptTemplates
import com.example.data.remote.GoogleFormsParser
import com.example.data.renderer.FormHtmlRenderer
import com.example.domain.model.ChoiceOption
import com.example.domain.model.ExtractionQuality
import com.example.domain.model.FileUploadPolicy
import com.example.domain.model.FormQuestion
import com.example.domain.model.FormSchema
import com.example.domain.model.FormTemplateType
import com.example.domain.model.ImportResult
import com.example.domain.model.QuestionType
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
    fun renderer_escapesXssSupportsAllTemplatesAndAccessibleLabels() {
        val schema = FormSchema(
            title = "<img src=x onerror=alert(1)>",
            questions = listOf(
                FormQuestion(id = "q1", type = QuestionType.MULTIPLE_CHOICE, title = "خيارك؟", options = listOf(ChoiceOption(label = "أ")), allowOtherOption = true),
                FormQuestion(id = "q2", type = QuestionType.FILE_UPLOAD, title = "ملف", required = true)
            )
        )
        FormTemplateType.entries.forEach { tpl ->
            val html = FormHtmlRenderer.renderPreviewHtml(schema.copy(theme = schema.theme.copy(template = tpl)))
            assertFalse(html.contains("<img src=x"))
            assertTrue(html.contains("for=\"input_q1\""))
            assertTrue(html.contains("id=\"other_q1\""))
            assertTrue(html.contains("name=\"q2\""))
        }
    }

    @Test
    fun appsScriptKit_meetsStableV1Contracts() {
        assertTrue(AppsScriptTemplates.codeGs.contains("verifyMagicMime_"))
        assertTrue(AppsScriptTemplates.codeGs.contains("cleanupPendingUploads"))
        assertTrue(AppsScriptTemplates.codeGs.contains("sanitizeCell_"))
        assertTrue(AppsScriptTemplates.codeGs.contains("exportFormCsv_"))
        assertTrue(AppsScriptTemplates.indexHtml.contains("uploadAllowedFile"))
        assertTrue(AppsScriptTemplates.indexHtml.contains("withFailureHandler"))
        assertTrue(AppsScriptTemplates.indexHtml.contains("STEP_BY_STEP"))
        assertTrue(AppsScriptTemplates.indexHtml.contains("safeHex"))
    }
}
