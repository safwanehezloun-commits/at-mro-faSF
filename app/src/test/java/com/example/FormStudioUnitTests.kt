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
import com.example.domain.model.ThemeContrastGuard
import com.example.domain.model.ThemeManifestV3
import com.example.domain.model.ThemeManifestValidator
import com.example.domain.model.ThemeMigration
import com.example.domain.model.ThemePresetId
import com.example.domain.model.contentFingerprint
import com.example.domain.model.convertGridQuestionToRows
import com.example.domain.model.hasUnpublishedDraftChanges
import com.example.domain.model.hasUnresolvedGridQuestions
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FormProjectEntity
import com.example.data.local.FormStudioDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.remote.AppsScriptClient
import com.example.data.remote.PublishResponseData
import com.example.data.repository.FormStudioRepository
import com.example.ui.screens.DesignStudioScreen
import com.example.ui.screens.PreviewScreen
import com.example.ui.screens.QuestionEditDialog
import com.example.ui.viewmodel.FormStudioViewModel
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FormStudioUnitTests {

    @get:Rule
    val composeRule = createComposeRule()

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
    fun themeCatalog_hasAll50UniqueManifestV3ThemesAndPassValidation() {
        val themes = ThemeCatalog.allThemes
        val manifests = ThemeCatalog.allManifests

        assertEquals(50, themes.size)
        assertEquals(50, manifests.size)
        assertEquals((1..50).toSet(), themes.map { it.number }.toSet())
        assertEquals(ThemePresetId.entries.toSet(), themes.map { it.id }.toSet())
        assertEquals(50, manifests.map { it.slug }.toSet().size)
        assertEquals(50, manifests.map { it.recipeId }.toSet().size)

        manifests.forEach { manifest ->
            val validation = ThemeManifestValidator.validate(manifest)
            assertTrue(
                "Manifest validation failed for ${manifest.slug}: ${validation.errors}",
                validation.isValid
            )
        }
    }

    @Test
    fun themeManifestValidator_rejectsInvalidHexBoundsAndMissingConfusables() {
        val base = ThemeCatalog.manifest(ThemePresetId.MINIMALISM)
        val badHex = base.copy(palette = base.palette.copy(primary = "not-a-color"))
        assertFalse(ThemeManifestValidator.validate(badHex).isValid)

        val badRadius = base.copy(geometry = base.geometry.copy(cornerRadiusPx = 99))
        assertFalse(ThemeManifestValidator.validate(badRadius).isValid)

        val badSpacing = base.copy(geometry = base.geometry.copy(fieldSpacingPx = 2))
        assertFalse(ThemeManifestValidator.validate(badSpacing).isValid)

        val badRoughness = base.copy(material = base.material.copy(roughness = 1.5f))
        assertFalse(ThemeManifestValidator.validate(badRoughness).isValid)

        val emptyConfusables = base.copy(avoidConfusables = emptyList())
        assertFalse(ThemeManifestValidator.validate(emptyConfusables).isValid)
    }

    @Test
    fun themeContrastGuard_computesWcagLuminanceRatioAndAutoSuggestions() {
        val blackWhiteRatio = ThemeContrastGuard.contrastRatio("#000000", "#FFFFFF")
        assertTrue(blackWhiteRatio >= 20.9)

        assertEquals("#0F172A", ThemeContrastGuard.bestForegroundFor("#FFFFFF"))
        assertEquals("#FFFFFF", ThemeContrastGuard.bestForegroundFor("#0F172A"))

        val warningReport = ThemeContrastGuard.evaluate(
            textHex = "#CCCCCC",
            surfaceHex = "#FFFFFF",
            primaryHex = "#0B4F6C",
            isDark = false
        )
        assertTrue(warningReport.hasWarning)
        assertFalse(warningReport.meetsAaNormalText)
        assertEquals("#0F172A", warningReport.suggestedTextHex)

        val okReport = ThemeContrastGuard.evaluate(
            textHex = "#0F172A",
            surfaceHex = "#FFFFFF",
            primaryHex = "#0B4F6C",
            isDark = false
        )
        assertFalse(okReport.hasWarning)
        assertTrue(okReport.meetsAaNormalText)
        assertTrue(okReport.meetsAaButtonText)
    }

    @Test
    fun themeMigration_preservesLegacyTemplatesFlowModeAndColorReset() {
        assertEquals(ThemePresetId.MINIMALISM, ThemeMigration.presetForLegacy(FormTemplateType.MINIMAL))
        assertEquals(ThemePresetId.GLASSMORPHISM, ThemeMigration.presetForLegacy(FormTemplateType.GLASS))
        assertEquals(ThemePresetId.AURORA, ThemeMigration.presetForLegacy(FormTemplateType.GRADIENT))
        assertEquals(ThemePresetId.MINIMALISM, ThemeMigration.presetForLegacy(FormTemplateType.STEP_BY_STEP))
        assertEquals(ThemePresetId.EDITORIAL_MAGAZINE, ThemeMigration.presetForLegacy(FormTemplateType.EDITORIAL))

        val legacyStep = FormThemeConfig(template = FormTemplateType.STEP_BY_STEP).migrated()
        assertEquals(ThemePresetId.MINIMALISM, legacyStep.presetId)
        assertEquals(FormFlowMode.STEP_BY_STEP, legacyStep.flowMode)
        assertEquals(ThemeManifestV3.MANIFEST_VERSION, legacyStep.manifestVersion)

        val switched = legacyStep.withPreset(ThemePresetId.CYBERPUNK)
        assertEquals(ThemePresetId.CYBERPUNK, switched.presetId)
        assertEquals(FormFlowMode.STEP_BY_STEP, switched.flowMode)

        val customized = switched.copy(useCustomColors = true, primaryColorHex = "#123456")
        val reset = customized.resetColorsOnly()
        assertFalse(reset.useCustomColors)
        assertEquals(ThemeCatalog.get(ThemePresetId.CYBERPUNK).tokens.primaryHex, reset.primaryColorHex)
        assertEquals(FormFlowMode.STEP_BY_STEP, reset.flowMode)
    }

    @Test
    fun themeCatalog_bilingualNaturalSearchMatchesSynonyms() {
        assertTrue(ThemeCatalog.search("شفاف").any { it.id == ThemePresetId.GLASSMORPHISM })
        assertTrue(ThemeCatalog.search("فضاء").any { it.id == ThemePresetId.SPACE_GALAXY })
        assertTrue(ThemeCatalog.search("فيزياء").any { it.id == ThemePresetId.PHYSICS_PLAYGROUND })
        assertTrue(ThemeCatalog.search("بروتالي").any { it.id == ThemePresetId.NEO_BRUTALISM })
        assertTrue(ThemeCatalog.search("pixel").any { it.id == ThemePresetId.RETRO_PIXEL_ART })
    }

    @Test
    fun renderer_unifiesEngineV3WithAll50ThemesAndAccessibleMarkup() {
        assertEquals("3.0.0", FormHtmlRenderer.ENGINE_VERSION)
        assertEquals(3, FormHtmlRenderer.MANIFEST_VERSION)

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

        // Script breakout escaping & Engine v3.0.0 markers
        assertFalse(previewHtml.contains("</script><img src=x"))
        assertTrue(previewHtml.contains("<\\/script>"))
        assertTrue(previewHtml.contains("data-fs-engine=\"3.0.0\""))
        assertTrue(previewHtml.contains("data-fs-manifest=\"3\""))
        assertTrue(previewHtml.contains("const FS_ENGINE_VERSION = '3.0.0';"))
        assertTrue(previewHtml.contains("fieldset"))
        assertTrue(previewHtml.contains("aria-describedby="))
        assertTrue(previewHtml.contains("prefers-reduced-motion"))
        assertTrue(previewHtml.contains("answersOther"))
        assertTrue(previewHtml.contains("uploadTokens"))
        assertTrue(previewHtml.contains("renderFormStudio"))

        // Published Index.html must come from the exact same Engine v3.0.0 renderer
        val indexHtml = AppsScriptTemplates.indexHtml
        assertTrue(indexHtml.contains("data-fs-engine=\"3.0.0\""))
        assertTrue(indexHtml.contains("data-fs-manifest=\"3\""))
        assertTrue(indexHtml.contains("const FS_ENGINE_VERSION = '3.0.0';"))
        assertTrue(indexHtml.contains("renderFormStudio"))
        assertTrue(indexHtml.contains("uploadAllowedFile"))
        assertTrue(indexHtml.contains("withFailureHandler"))
        assertTrue(indexHtml.contains("STEP_BY_STEP"))
        assertTrue(indexHtml.contains("answersOther"))
        assertTrue(indexHtml.contains("uploadTokens"))
        assertTrue(indexHtml.contains("safeHex"))
    }

    @Test
    fun appsScriptKit_meetsEngineV3HardeningContracts() {
        val code = AppsScriptTemplates.codeGs
        // Durable Idempotency sheet tab + minimal lock lifecycle
        assertTrue(code.contains("ensureIdempotencySheet_"))
        assertTrue(code.contains("Idempotency"))
        // P0 upload_status index [7] + atomic reservation lifecycle
        assertTrue(code.contains("existingRows[i][7]"))
        assertFalse(code.contains("existingRows[i][8] !== 'DELETED'"))
        assertTrue(code.contains("RESERVED"))
        assertTrue(code.contains("PENDING"))
        assertTrue(code.contains("LINKED"))
        assertTrue(code.contains("EXPIRED"))
        assertTrue(code.contains("DELETED"))
        // Opaque upload_token verification & blocked double extension & real date check
        assertTrue(code.contains("upload_token"))
        assertTrue(code.contains("hasDoubleBlockedExtension_"))
        assertTrue(code.contains("isValidCalendarDate_"))
        assertTrue(code.contains("verifyMagicMime_"))
        // Decoupled Other answers + revisions + rollback + daily cleanup trigger + formula-safe UTF-8 BOM CSV
        assertTrue(code.contains("answers_other_json"))
        assertTrue(code.contains("listRevisions_"))
        assertTrue(code.contains("rollbackRevision_"))
        assertTrue(code.contains("cleanupPendingUploads"))
        assertTrue(code.contains("ensureCleanupTrigger_"))
        assertTrue(code.contains("sanitizeCell_"))
        assertTrue(code.contains("exportFormCsv_"))
        assertTrue(code.contains("\\uFEFF"))
        assertTrue(AppsScriptTemplates.manifestJson.contains("script.scriptapp"))
    }

    @Test
    fun phase1_e01_filenameRegexPreservesArabicAndAccentedLetters() {
        val code = AppsScriptTemplates.codeGs
        val regexLine = code.lineSequence().firstOrNull { it.contains("const rawName = String(payload.filename") } ?: ""
        assertTrue("Expected rawName sanitization line in Code.gs", regexLine.isNotBlank())
        assertFalse(
            "E01: hyphen between _ and \\u0600 wipes Arabic characters!",
            regexLine.contains("._-\\u0600")
        )
        val match = Regex("""\.replace\(/[^/]+/g""").find(regexLine)
        assertTrue("Expected character-class replace regex", match != null)
        // Extract JS pattern inside /.../ and verify Arabic & French survive
        val pattern = match!!.value.removePrefix(".replace(/").removeSuffix("/g")
        val jsEquiv = Regex(pattern)
        assertEquals("واجب الفيزياء.pdf", "واجب الفيزياء.pdf".replace(jsEquiv, "_"))
        assertEquals("résumé_été.pdf", "résumé_été.pdf".replace(jsEquiv, "_"))
        assertEquals("a_b.pdf", "a/b.pdf".replace(jsEquiv, "_"))
    }

    @Test
    fun phase1_e02_rawJsonPreservesPhoneNumbersAndNegativesWithoutLeadingApostrophe() {
        val code = AppsScriptTemplates.codeGs
        val submitBlock = code.substringAfter("function submitResponse(payload)").substringBefore("function cleanupPendingUploads")
        assertFalse(
            "E02: submitResponse must not call sanitizeCell_ before JSON.stringify!",
            submitBlock.contains("sanitizeCell_(String(val))") || submitBlock.contains("sanitizeCell_(String(v))")
        )
        assertTrue(
            "E02: submitResponse must store raw answers in _raw sheet",
            submitBlock.contains("ensureRawSheet_") || submitBlock.contains("'_raw'") || submitBlock.contains("\"_raw\"")
        )
    }

    @Test
    fun phase1_e03_readableQuestionColumnsWithColumnsAndRawSheets() {
        val code = AppsScriptTemplates.codeGs
        assertTrue("E03: Code.gs must maintain _columns mapping sheet", code.contains("ensureColumnsSheet_"))
        assertTrue("E03: Code.gs must maintain _raw sheet", code.contains("ensureRawSheet_"))
        assertTrue("E03: Code.gs must expand question columns non-destructively", code.contains("syncQuestionColumns_"))
    }

    @Test
    fun phase1_e04_e18_publicSchemaAllowlistAndNoImportWarningToRespondents() {
        val code = AppsScriptTemplates.codeGs
        assertTrue("E04: Code.gs must define buildPublicSchema_", code.contains("function buildPublicSchema_("))
        val getFormBlock = code.substringAfter("function getPublishedForm(formId)").substringBefore("function uploadAllowedFile")
        assertTrue("E04: getPublishedForm must return buildPublicSchema_(schema)", getFormBlock.contains("buildPublicSchema_(schema)"))
        assertFalse("E04: buildPublicSchema_ must not copy sourceUrl", code.substringAfter("function buildPublicSchema_(").substringBefore("function ").contains("sourceUrl"))

        val schema = FormSchema(
            title = "اختبار التحذير",
            questions = listOf(
                FormQuestion(
                    id = "q1",
                    type = QuestionType.FILE_UPLOAD,
                    title = "ارفع ملف",
                    importWarning = "تحذير استيراد داخلي سري"
                )
            )
        )
        val publishedHtml = FormHtmlRenderer.renderPreviewHtml(schema, isPreviewMode = false)
        assertTrue("E18: Renderer must gate importWarning behind isPreview", publishedHtml.contains("isPreview && q.importWarning"))
    }

    @Test
    fun phase1_e05_maintenanceFunctionsGuardedAgainstPublicRun() {
        val code = AppsScriptTemplates.codeGs
        val setupBlock = code.substringAfter("function setupProject()").substringBefore("function ensureCleanupTrigger_")
        assertTrue("E05: setupProject must guard owner context", setupBlock.contains("assertOwnerContext_"))
        val cleanupBlock = code.substringAfter("function cleanupPendingUploads(").substringBefore("function publishForm_")
        assertTrue("E05: cleanupPendingUploads must verify triggerUid", cleanupBlock.contains("triggerUid"))
        assertTrue("E05: cleanupPendingUploads must verify trigger against getProjectTriggers", cleanupBlock.contains("getProjectTriggers"))
    }

    @Test
    fun phase1_e06_submitResponseEnforcesRateLimitAndPayloadSizeCap() {
        val code = AppsScriptTemplates.codeGs
        assertTrue("E06: Code.gs must define MAX_SUBMIT_PAYLOAD_BYTES", code.contains("MAX_SUBMIT_PAYLOAD_BYTES"))
        val submitBlock = code.substringAfter("function submitResponse(payload)").substringBefore("function cleanupPendingUploads")
        assertTrue("E06: submitResponse must check payload size", submitBlock.contains("MAX_SUBMIT_PAYLOAD_BYTES"))
        assertTrue("E06: submitResponse must call checkRateLimit_", submitBlock.contains("checkRateLimit_("))
    }

    @Test
    fun phase1_e16_uploadCacheAndReleaseUploadPreventQuotaBurn() {
        val code = AppsScriptTemplates.codeGs
        assertTrue("E16: Code.gs must expose releaseUpload", code.contains("function releaseUpload(payload)"))
        assertTrue("E16: releaseUpload must verify upload token", code.substringAfter("function releaseUpload(payload)").substringBefore("function submitResponse").contains("INVALID_TOKEN"))

        val html = AppsScriptTemplates.indexHtml
        assertTrue("E16: Client must cache uploaded files by fingerprint", html.contains("UPLOADED_CACHE"))
        assertTrue("E16: Client must call releaseUpload on removal", html.contains("releaseUpload"))
    }

    @Test
    fun phase1_e17_branchingValidatesOnlyVisitedOrReachablePath() {
        val html = AppsScriptTemplates.indexHtml
        assertTrue("E17: Client must track VISITED_STEPS", html.contains("VISITED_STEPS"))
        val code = AppsScriptTemplates.codeGs
        assertTrue("E17: Server must define computeReachableQuestionIds_", code.contains("function computeReachableQuestionIds_"))
        val valBlock = code.substringAfter("function validateAnswersAgainstSchema_").substringBefore("function isValidCalendarDate_")
        assertTrue("E17: Server validation must check reachableIds", valBlock.contains("reachableIds"))
    }

    @Test
    fun phase1_e38_remoteResponseItemIncludesAnswersOtherJsonAndMergesForDisplay() {
        val item = com.example.data.remote.RemoteResponseItem(
            submissionId = "sub_1",
            submittedAt = "2026-12-27T00:00:00Z",
            answersJson = """{"q1":"__OTHER__","q2":["أ","__OTHER__"]}""",
            uploadCount = 0,
            answersOtherJson = """{"q1":"إجابة خاصة","q2":"خيار مخصص"}"""
        )
        val merged = com.example.ui.screens.mergeAnswerPairsWithOther(item.answersJson, item.answersOtherJson).toMap()
        assertEquals("أخرى: إجابة خاصة", merged["q1"])
        assertEquals("أ، أخرى: خيار مخصص", merged["q2"])
    }

    @Test
    fun backendExport_r1_codeGsAndManifestArePureAsciiWithEnglishOwnerError() {
        val code = AppsScriptTemplates.codeGs
        val manifest = AppsScriptTemplates.manifestJson
        assertFalse("R1: Code.gs must contain ASCII characters only", Regex("[^\\x00-\\x7F]").containsMatchIn(code))
        assertFalse("R1: appsscript.json must contain ASCII characters only", Regex("[^\\x00-\\x7F]").containsMatchIn(manifest))
        assertTrue(
            "R1: assertOwnerContext_ must throw English FORBIDDEN error",
            code.contains("throw { code: 'FORBIDDEN', message: 'Owner context required' };")
        )
    }

    @Test
    fun backendExport_r2_exportSanitizerStripsHiddenBidiAndBomButPreservesZwnjZwj() {
        val dirty = "\uFEFF\u202Bline1\u202C\r\n\u061C\u200B\u200E\u200F\u202A\u202D\u202E\u2066\u2067\u2068\u2069ok\r\nsemi\u200Cjoin\u200Dzero"
        val cleaned = com.example.core.util.ExportSanitizer.clean(dirty)
        assertEquals("line1\nok\nsemi\u200Cjoin\u200Dzero", cleaned)
        assertTrue("R2: ZWNJ (U+200C) must be preserved", cleaned.contains('\u200C'))
        assertTrue("R2: ZWJ (U+200D) must be preserved", cleaned.contains('\u200D'))
        assertFalse("R2: CRLF must be normalized to LF", cleaned.contains('\r'))
    }

    @Test
    fun backendExport_r3_zipContainsExactUtf8NoBomFilesMatchingSha256() {
        val files = listOf(
            com.example.data.remote.BackendExportFile("Code.gs", AppsScriptTemplates.codeGs, "text/plain"),
            com.example.data.remote.BackendExportFile("Index.html", AppsScriptTemplates.indexHtml, "text/html"),
            com.example.data.remote.BackendExportFile("appsscript.json", AppsScriptTemplates.manifestJson, "application/json"),
            com.example.data.remote.BackendExportFile("README.txt", AppsScriptTemplates.readmeTxt, "text/plain")
        )
        val zipBytes = com.example.core.util.ShareUtils.buildBackendZipBytes(files)
        val extracted = mutableMapOf<String, ByteArray>()
        java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(zipBytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                extracted[entry.name] = zis.readBytes()
                zis.closeEntry()
            }
        }
        assertEquals(setOf("Code.gs", "Index.html", "appsscript.json", "README.txt"), extracted.keys)
        files.forEach { expected ->
            val actualBytes = extracted[expected.fileName]!!
            assertFalse("${expected.fileName} must not start with UTF-8 BOM", actualBytes.size >= 3 && actualBytes[0] == 0xEF.toByte() && actualBytes[1] == 0xBB.toByte() && actualBytes[2] == 0xBF.toByte())
            assertEquals(
                "SHA-256 mismatch for ${expected.fileName}",
                expected.sha256Hex,
                com.example.core.util.ExportSanitizer.sha256Hex(actualBytes)
            )
        }
    }

    @Test
    fun backendExport_r4_standaloneBackendAndAssetsMatchGeneratedOutputs() {
        val rootBackend = listOf(java.io.File("../backend"), java.io.File("backend")).first { it.isDirectory }
        val assetsBackend = listOf(java.io.File("src/main/assets/backend"), java.io.File("app/src/main/assets/backend")).first { it.isDirectory }

        // If Index.html needs syncing, this test verifies zero drift against FormHtmlRenderer.buildAppsScriptIndexHtml()
        val expectedIndex = AppsScriptTemplates.indexHtml
        val actualIndexFile = java.io.File(rootBackend, "Index.html")
        assertTrue("backend/Index.html must exist", actualIndexFile.isFile)
        assertEquals(
            "backend/Index.html must match FormHtmlRenderer.buildAppsScriptIndexHtml()",
            expectedIndex,
            actualIndexFile.readText(Charsets.UTF_8)
        )

        listOf("Code.gs", "Index.html", "appsscript.json", "README.txt").forEach { name ->
            val bFile = java.io.File(rootBackend, name)
            val aFile = java.io.File(assetsBackend, name)
            assertTrue("Missing backend/$name", bFile.isFile)
            assertTrue("Missing app/src/main/assets/backend/$name", aFile.isFile)
            assertEquals(
                "Asset mismatch for $name",
                com.example.core.util.ExportSanitizer.sha256Hex(bFile.readBytes()),
                com.example.core.util.ExportSanitizer.sha256Hex(aFile.readBytes())
            )
        }
    }

    @Test
    fun batch1_clientRenderer_handlesAllAtOnceBranchingScaleZeroEmptyOtherAndRetry() {
        val html = FormHtmlRenderer.buildAppsScriptIndexHtml()
        // F02: automatic retry with backoff on RATE_LIMITED
        assertTrue("F02: Client must retry RATE_LIMITED automatically with backoff", html.contains("RATE_LIMITED") && html.contains("callGasSubmitWithRetry"))
        // F03: branching works in BOTH STEP_BY_STEP and ALL_AT_ONCE + DROPDOWN + SUBMIT
        assertTrue("F03: Client must define computeReachableMap for ALL_AT_ONCE & STEP_BY_STEP", html.contains("computeReachableMap"))
        assertTrue("F03: Client must refresh branch visibility dynamically", html.contains("refreshBranchVisibility"))
        // F06: scaleMin = 0 must not fall back to 1 via ||
        assertFalse("F06: scaleMin must not use || 1 coercion", html.contains("Number(q.scaleMin||1)") || html.contains("Number(q.scaleMin || 1)"))
        assertTrue("F06: scaleMin must handle 0 properly", html.contains("q.scaleMin ?? 1") || html.contains("scaleMin !== undefined"))
        // F08: empty __OTHER__ rejected in client validateCard
        assertTrue("F08: Client validateCard must reject blank __OTHER__ text", html.contains("checked.value === '__OTHER__'") || html.contains("value==='__OTHER__'"))
    }

    @Test
    fun batch3_f09_defaultAllowedExtensionsIncludesJpegAndClientHandlesEmptyFileAndJpeg() {
        assertTrue(
            "F09: DEFAULT_ALLOWED_EXTENSIONS must include JPEG",
            FileUploadPolicy.DEFAULT_ALLOWED_EXTENSIONS.contains("JPEG")
        )
        val html = FormHtmlRenderer.buildAppsScriptIndexHtml()
        assertTrue("F09: Client fsLocalizeErr must map EMPTY_FILE", html.contains("EMPTY_FILE"))
        assertTrue("F09: Client extension check must treat JPG and JPEG equivalently", html.contains("JPG") && html.contains("JPEG"))
    }

    @Test
    fun batch3_f16_parserConvertsNumericValidatedShortAnswerToNumberQuestion() {
        // Google Forms category=1 numeric validation on typeCode=0 (SHORT_ANSWER):
        // subType 7 = between [10, 99], subType 10 = whole number (allowDecimal=false)
        val html = """
            <html><head><title>نموذج رقمي</title></head>
            <body><script>var FB_PUBLIC_LOAD_DATA_ = [null,["وصف",[
                [201,"العمر بالسنوات","",0,[[211,null,1,null,[[1,7,["18","65"],"أدخل عمراً بين 18 و 65"]]]]],
                [202,"عدد التذاكر","",0,[[212,null,1,null,[[1,10,[],"عدد صحيح فقط"]]]]],
                [203,"الاسم","",0,[[213,null,1]]]
            ],null,null,null,null,null,null,"نموذج رقمي"]];</script></body></html>
        """.trimIndent()
        val parser = GoogleFormsParser()
        val res = parser.parseHtml("https://forms.gle/num", "https://docs.google.com/forms/d/e/NUM1/viewform", html)
        assertTrue(res is ImportResult.Success)
        val questions = (res as ImportResult.Success).schema.questions
        assertEquals("F16: Numeric 'between' short answer must map to QuestionType.NUMBER", QuestionType.NUMBER, questions[0].type)
        assertEquals(18.0, questions[0].validation.minNumber!!, 0.001)
        assertEquals(65.0, questions[0].validation.maxNumber!!, 0.001)

        assertEquals("F16: Whole-number validated short answer must map to QuestionType.NUMBER", QuestionType.NUMBER, questions[1].type)
        assertFalse("F16: Whole-number rule must set allowDecimal=false", questions[1].validation.allowDecimal)

        assertEquals("F16: Unconstrained text remains SHORT_ANSWER", QuestionType.SHORT_ANSWER, questions[2].type)
    }

    @Test
    fun batch3_f17_gridQuestionsExpandLosslesslyIntoIndependentQuestions() {
        val gridQ = FormQuestion(
            id = "q_grid",
            type = QuestionType.MULTIPLE_CHOICE,
            title = "تقييم الخدمة",
            required = true,
            gridRows = listOf("السرعة", "الجودة"),
            gridColumns = listOf("ممتاز", "جيد"),
            isMultiSelectGrid = true,
            importStatus = ExtractionQuality.UNSUPPORTED_WARNING,
            importWarning = "سؤال شبكة"
        )
        val schema = FormSchema(formId = "fs_g1", title = "تقييم", questions = listOf(gridQ))
        assertTrue(schema.hasUnresolvedGridQuestions())
        val converted = schema.convertGridQuestionToRows("q_grid")
        assertFalse(converted.hasUnresolvedGridQuestions())
        assertEquals(2, converted.questions.size)
        assertEquals(QuestionType.CHECKBOXES, converted.questions[0].type)
        assertTrue(converted.questions[0].title.contains("السرعة"))
        assertEquals(listOf("ممتاز", "جيد"), converted.questions[0].options.map { it.label })
        assertTrue(converted.questions[1].title.contains("الجودة"))
        assertEquals(ExtractionQuality.EXTRACTED, converted.questions[0].importStatus)
    }

    @Test
    fun batch3_f19_contentFingerprintDetectsDraftChangesAfterPublishEvenWithEqualUpdatedAt() {
        val schema = FormSchema(
            formId = "fs_f19",
            title = "استبيان",
            questions = listOf(FormQuestion(id = "q1", type = QuestionType.SHORT_ANSWER, title = "الاسم")),
            updatedAt = 1000L
        )
        val hash = schema.contentFingerprint()
        val project = FormProjectEntity(
            formId = "fs_f19",
            title = "استبيان",
            description = "",
            schemaJson = "{}",
            templateName = "MINIMALISM",
            status = "PUBLISHED",
            sourceUrl = null,
            publishedLongUrl = "https://script.google.com/macros/s/abc/exec?f=fs_f19",
            publishedShortUrl = null,
            responseSheetUrl = null,
            driveFolderUrl = null,
            publishedSchemaHash = hash,
            updatedAt = 2000L // newer DB timestamp than schema.updatedAt!
        )
        assertFalse("F19: Unchanged published schema must NOT report unpublished draft", schema.hasUnpublishedDraftChanges(project))

        val edited = schema.copy(
            questions = listOf(FormQuestion(id = "q1", type = QuestionType.SHORT_ANSWER, title = "الاسم الكامل")),
            updatedAt = 1500L // still < project.updatedAt = 2000L!
        )
        assertTrue("F19: Edited schema must report unpublished draft regardless of timestamps", edited.hasUnpublishedDraftChanges(project))
    }

    @Test
    fun batch3_f19_roomMigration1To2PreservesExistingProjects() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "test_mig_1_2_${System.nanoTime()}.db"
        // Create v1 database file directly via framework SQLiteOpenHelper
        val v1Helper = object : android.database.sqlite.SQLiteOpenHelper(ctx, dbName, null, 1) {
            override fun onCreate(db: android.database.sqlite.SQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `form_projects` (
                        `formId` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL,
                        `schemaJson` TEXT NOT NULL, `templateName` TEXT NOT NULL, `status` TEXT NOT NULL,
                        `sourceUrl` TEXT, `publishedLongUrl` TEXT, `publishedShortUrl` TEXT,
                        `responseSheetUrl` TEXT, `driveFolderUrl` TEXT, `responseCount` INTEGER NOT NULL,
                        `lastSubmissionAt` INTEGER, `questionCount` INTEGER NOT NULL, `schemaVersion` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`formId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `audit_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `formId` TEXT, `action` TEXT NOT NULL, `status` TEXT NOT NULL,
                        `message` TEXT NOT NULL, `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "INSERT INTO form_projects VALUES ('legacy_1','قديم','وصف','{}','MINIMALISM','PUBLISHED',NULL,'https://script.google.com/macros/s/x/exec?f=legacy_1',NULL,NULL,NULL,4,NULL,2,1,100,90)"
                )
            }
            override fun onUpgrade(db: android.database.sqlite.SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }
        v1Helper.writableDatabase.close()

        val roomDb = androidx.room.Room.databaseBuilder(
            ctx,
            com.example.data.local.FormStudioDatabase::class.java,
            dbName
        )
            .addMigrations(com.example.data.local.FormStudioDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        try {
            val loaded = kotlinx.coroutines.runBlocking { roomDb.formProjectDao().getProjectById("legacy_1") }
            assertEquals("قديم", loaded?.title)
            assertEquals(4, loaded?.responseCount)
            assertEquals(null, loaded?.publishedSchemaHash)
        } finally {
            roomDb.close()
            ctx.deleteDatabase(dbName)
        }
    }

    @Test
    fun batch3_f10_publishResponseDataCarriesPreservedStatus() {
        val dto = PublishResponseData(
            formId = "fs_paused",
            longUrl = "https://script.google.com/macros/s/a/exec?f=fs_paused",
            responseSheetUrl = "https://docs.google.com/spreadsheets/d/1",
            driveFolderUrl = "https://drive.google.com/drive/folders/1",
            schemaVersion = 3,
            status = "PAUSED"
        )
        assertEquals("PAUSED", dto.status)
    }

    @Test
    fun batch3_f18_mainUiStateTracksCollisionAndViewModelCanSaveAsNewCopyOrOverwrite() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, FormStudioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val existingSchema = FormSchema(formId = "fs_gf_dup1", title = "مشروع قديم محفوظ")
            val repo = FormStudioRepository(
                projectDao = db.formProjectDao(),
                auditLogDao = db.auditLogDao(),
                settingsStore = SettingsDataStore(ctx),
                parser = GoogleFormsParser(),
                appsScriptClient = AppsScriptClient()
            )
            kotlinx.coroutines.runBlocking { repo.saveSchema(existingSchema) }
            val vm = FormStudioViewModel(repo)
            assertNull(vm.uiState.value.importCollisionProject)

            val collision = kotlinx.coroutines.runBlocking { repo.getProject("fs_gf_dup1") }
            assertNotNull(collision)
            vm.stageImportedSchemaForTest(
                schema = FormSchema(formId = "fs_gf_dup1", title = "نسخة مستوردة جديدة"),
                collisionProject = collision
            )
            assertEquals("fs_gf_dup1", vm.uiState.value.importCollisionProject?.formId)

            vm.acceptImportAsNewCopy()
            repeat(30) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (vm.uiState.value.activeSchema?.formId != "fs_gf_dup1") return@repeat
                Thread.sleep(30)
            }
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            val oldStillIntact = kotlinx.coroutines.runBlocking { repo.getProject("fs_gf_dup1") }
            assertEquals("مشروع قديم محفوظ", oldStillIntact?.title)
            val activeId = vm.uiState.value.activeSchema?.formId
            assertNotNull(activeId)
            assertNotEquals("fs_gf_dup1", activeId)
        } finally {
            db.close()
        }
    }

    @Test
    fun batch3_f20a_designStudioStagesThemeUntilApplyClicked() {
        val schema = FormSchema(
            formId = "fs_stage_studio",
            title = "اختبار معاينة الثيم",
            questions = listOf(FormQuestion(id = "q1", type = QuestionType.SHORT_ANSWER, title = "الاسم"))
        )
        var appliedInStudio: ThemePresetId? = null
        composeRule.setContent {
            DesignStudioScreen(
                schema = schema,
                favoriteThemeIds = emptySet(),
                onToggleFavorite = {},
                onSelectPreset = { appliedInStudio = it },
                onUpdateTheme = {},
                onUpdateDirection = {},
                onOpenPreview = {},
                onBack = {}
            )
        }
        composeRule.onNodeWithTag("design_theme_list")
            .performScrollToNode(hasTestTag("theme_card_cyberpunk"))
        composeRule.onNodeWithTag("theme_card_cyberpunk").performClick()
        composeRule.waitForIdle()
        assertNull("F20: Selecting a theme card must only stage preview, not immediately mutate saved theme", appliedInStudio)
        composeRule.onNodeWithTag("design_apply_theme_button").performClick()
        composeRule.waitForIdle()
        assertEquals("F20: Clicking Apply must save the staged theme", ThemePresetId.CYBERPUNK, appliedInStudio)
    }

    @Test
    fun batch3_f20b_previewScreenStagesThemeUntilApplyClicked() {
        val schema = FormSchema(
            formId = "fs_stage_preview",
            title = "اختبار معاينة الثيم",
            questions = listOf(FormQuestion(id = "q1", type = QuestionType.SHORT_ANSWER, title = "الاسم"))
        )
        var appliedInPreview: ThemePresetId? = null
        composeRule.setContent {
            PreviewScreen(
                schema = schema,
                onSwitchPreset = { appliedInPreview = it },
                onSwitchFlowMode = {},
                onOpenPublish = {},
                onBack = {}
            )
        }
        composeRule.onNodeWithTag("preview_theme_row")
            .performScrollToNode(hasTestTag("preview_chip_cyberpunk"))
        composeRule.onNodeWithTag("preview_chip_cyberpunk").performClick()
        composeRule.waitForIdle()
        assertNull("F20: Selecting a preview theme chip must stage without overwriting saved schema", appliedInPreview)
        composeRule.onNodeWithTag("preview_apply_theme_button").performClick()
        composeRule.waitForIdle()
        assertEquals("F20: Clicking Apply in Preview must save the staged theme", ThemePresetId.CYBERPUNK, appliedInPreview)
    }

    @Test
    fun batch4_f15_previewScreenDefaultsToHardenedWebViewAndAllowsNativeFallbackToggle() {
        val schema = FormSchema(
            formId = "fs_f15",
            title = "اختبار المعاينة الحقيقية",
            questions = listOf(FormQuestion(id = "q1", type = QuestionType.SHORT_ANSWER, title = "الاسم"))
        )
        composeRule.setContent {
            PreviewScreen(
                schema = schema,
                onSwitchPreset = {},
                onSwitchFlowMode = {},
                onOpenPublish = {},
                onBack = {}
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("preview_webview").assertExists()
        composeRule.onNodeWithTag("preview_mode_native").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("preview_mode_webview").assertExists()
    }

    @Test
    fun batch4_f21_renderedHtmlIncludesLocalDraftAutoSaveRestoreAndClear() {
        val schema = FormSchema(
            formId = "fs_f21",
            title = "اختبار حفظ المسودة",
            questions = listOf(FormQuestion(id = "q1", type = QuestionType.SHORT_ANSWER, title = "الاسم"))
        )
        val html = FormHtmlRenderer.renderPreviewHtml(schema, isPreviewMode = false)
        assertTrue("F21: Must define DRAFT_KEY using fs_draft_", html.contains("fs_draft_"))
        assertTrue("F21: Must persist draft with localStorage.setItem", html.contains("localStorage.setItem"))
        assertTrue("F21: Must restore draft with localStorage.getItem", html.contains("localStorage.getItem"))
        assertTrue("F21: Must clear draft with localStorage.removeItem", html.contains("localStorage.removeItem"))
    }

    @Test
    fun batch4_f23_questionEditDialogBlocksInvertedLinearScaleRange() {
        val scaleQ = FormQuestion(
            id = "q_scale",
            type = QuestionType.LINEAR_SCALE,
            title = "تقييم التجربة",
            scaleMin = 1,
            scaleMax = 5
        )
        composeRule.setContent {
            QuestionEditDialog(
                initial = scaleQ,
                onSave = {},
                onDismiss = {}
            )
        }
        composeRule.onNodeWithText("من").performTextClearance()
        composeRule.onNodeWithText("من").performTextInput("5")
        composeRule.onNodeWithText("إلى").performTextClearance()
        composeRule.onNodeWithText("إلى").performTextInput("2")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scale_range_error").assertExists()
        composeRule.onNodeWithText("حفظ").assertIsNotEnabled()
    }

    @Test
    fun batch4_f26_releaseBuildEnablesR8AndKeepsMoshiAndDomainModels() {
        val buildGradle = listOf(java.io.File("build.gradle.kts"), java.io.File("app/build.gradle.kts")).first { it.isFile }.readText()
        val proguard = listOf(java.io.File("proguard-rules.pro"), java.io.File("app/proguard-rules.pro")).first { it.isFile }.readText()
        assertTrue("F26: release buildType must enable isMinifyEnabled = true", buildGradle.contains("isMinifyEnabled = true"))
        assertTrue("F26: release buildType must enable isShrinkResources = true", buildGradle.contains("isShrinkResources = true"))
        assertTrue("F26: proguard-rules.pro must keep Moshi domain models", proguard.contains("com.example.domain.model.**"))
        assertTrue("F26: proguard-rules.pro must keep KotlinJsonAdapterFactory / moshi", proguard.contains("com.squareup.moshi"))
    }

    @Test
    fun batch4_f27_publishedHtmlHidesEngineDiagnosticsFooterWhilePreviewShowsIt() {
        val schema = FormSchema(
            formId = "fs_f27",
            title = "استبيان عام",
            questions = listOf(FormQuestion(id = "q1", type = QuestionType.SHORT_ANSWER, title = "الاسم"))
        )
        val previewHtml = FormHtmlRenderer.renderPreviewHtml(schema, isPreviewMode = true)
        val publishedHtml = FormHtmlRenderer.renderPreviewHtml(schema, isPreviewMode = false)
        val gasIndexHtml = FormHtmlRenderer.buildAppsScriptIndexHtml()
        assertTrue("F27: Preview HTML may render .engine-foot inside isPreview branch", previewHtml.contains("if (isPreview)"))
        assertTrue("F27: Engine footer must be guarded by isPreview", previewHtml.contains("if (isPreview) html += '<div class=\"engine-foot\">"))
        assertTrue("F27: Published/GAS Index HTML must also guard .engine-foot by isPreview", gasIndexHtml.contains("if (isPreview) html += '<div class=\"engine-foot\">"))
        assertNotNull(publishedHtml)
    }

    @Test
    fun batch4_f28_themeRecipesRenderDistinctStructuralCssRulesAndBodyClass() {
        val schema = FormSchema(
            formId = "fs_f28",
            title = "اختبار البصمة البنيوية",
            questions = listOf(FormQuestion(id = "q1", type = QuestionType.SHORT_ANSWER, title = "الاسم"))
        )
        val html = FormHtmlRenderer.renderPreviewHtml(schema, isPreviewMode = true)
        assertTrue("F28: Must attach rc-<slug> class on document.body", html.contains("' rc-' + th.rc"))
        assertTrue("F28: Must define terminal console structural CSS", html.contains("body.rc-terminal-console"))
        assertTrue("F28: Must define neo-brutalism structural CSS", html.contains("body.rc-poster-brutal"))
        assertTrue("F28: Must define cyber HUD structural CSS", html.contains("body.rc-cyber-hud"))
        assertTrue("F28: Must define magazine spread editorial input CSS", html.contains("body.rc-magazine-spread"))
        assertTrue("F28: Must define soft neumorphic inset shadow CSS", html.contains("body.rc-soft-neumorphic"))
        assertTrue("F28: Must define blueprint technical grid CSS", html.contains("body.rc-architect-blueprint"))
    }

    @Test
    fun batch4_f15_configureHardenedPreviewWebViewEnforcesSandboxAndCrashFallback() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val wv = android.webkit.WebView(ctx)
        var crashed = false
        com.example.ui.screens.configureHardenedPreviewWebView(
            webView = wv,
            onRenderCrash = { crashed = true }
        )
        assertTrue("F15: JS must be enabled for unified HTML preview", wv.settings.javaScriptEnabled)
        assertTrue("F15: DOM storage must be enabled for draft preview", wv.settings.domStorageEnabled)
        assertFalse("F15: allowFileAccess must be disabled", wv.settings.allowFileAccess)
        assertFalse("F15: allowContentAccess must be disabled", wv.settings.allowContentAccess)
        @Suppress("DEPRECATION")
        assertFalse("F15: allowFileAccessFromFileURLs must be disabled", wv.settings.allowFileAccessFromFileURLs)
        @Suppress("DEPRECATION")
        assertFalse("F15: allowUniversalAccessFromFileURLs must be disabled", wv.settings.allowUniversalAccessFromFileURLs)
        assertEquals(
            "F15: mixedContentMode must block mixed content",
            android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW,
            wv.settings.mixedContentMode
        )

        val handled = wv.webViewClient.onRenderProcessGone(wv, null)
        assertTrue("F15: onRenderProcessGone must return true to prevent app kill", handled)
        assertTrue("F15: onRenderProcessGone must invoke crash fallback callback", crashed)

        val externalReq = object : android.webkit.WebResourceRequest {
            override fun getUrl(): android.net.Uri = android.net.Uri.parse("https://evil.example/phish")
            override fun isForMainFrame(): Boolean = true
            override fun isRedirect(): Boolean = false
            override fun hasGesture(): Boolean = true
            override fun getMethod(): String = "GET"
            override fun getRequestHeaders(): MutableMap<String, String> = mutableMapOf()
        }
        val sandboxReq = object : android.webkit.WebResourceRequest {
            override fun getUrl(): android.net.Uri = android.net.Uri.parse(com.example.ui.screens.PREVIEW_SANDBOX_BASE_URL)
            override fun isForMainFrame(): Boolean = true
            override fun isRedirect(): Boolean = false
            override fun hasGesture(): Boolean = false
            override fun getMethod(): String = "GET"
            override fun getRequestHeaders(): MutableMap<String, String> = mutableMapOf()
        }
        assertTrue("F15: External navigation must be blocked in sandbox", wv.webViewClient.shouldOverrideUrlLoading(wv, externalReq))
        assertFalse("F15: Sandbox base URL navigation must be allowed", wv.webViewClient.shouldOverrideUrlLoading(wv, sandboxReq))
        wv.destroy()
    }

    @Test
    fun batch4_f22_viewModelCoalescesRapidTypingIntoSingleUndoStep() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, FormStudioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = FormStudioRepository(
                projectDao = db.formProjectDao(),
                auditLogDao = db.auditLogDao(),
                settingsStore = SettingsDataStore(ctx),
                parser = GoogleFormsParser(),
                appsScriptClient = AppsScriptClient()
            )
            val vm = FormStudioViewModel(repo)
            val initial = FormSchema(formId = "fs_f22", title = "الأول", updatedAt = 1000L)
            vm.stageImportedSchemaForTest(initial, collisionProject = null)

            // Rapid typing burst within 800ms window
            vm.updateActiveSchema(persistImmediately = false, undoGroup = "form_title", nowMs = 1100L) { it.copy(title = "أ") }
            vm.updateActiveSchema(persistImmediately = false, undoGroup = "form_title", nowMs = 1300L) { it.copy(title = "أه") }
            vm.updateActiveSchema(persistImmediately = false, undoGroup = "form_title", nowMs = 1500L) { it.copy(title = "أهلا") }
            // Single undo should revert the entire burst back to "الأول"
            vm.undo()
            assertEquals("F22: Rapid typing burst must coalesce into one undo step", "الأول", vm.uiState.value.activeSchema?.title)

            // Two edits spaced > 800ms apart should create separate undo steps
            vm.updateActiveSchema(persistImmediately = false, undoGroup = "form_title", nowMs = 3000L) { it.copy(title = "تعديل 1") }
            vm.updateActiveSchema(persistImmediately = false, undoGroup = "form_title", nowMs = 4500L) { it.copy(title = "تعديل 2") }
            vm.undo()
            assertEquals("F22: Edits > 800ms apart must remain distinct undo steps", "تعديل 1", vm.uiState.value.activeSchema?.title)
        } finally {
            db.close()
        }
    }

    @Test
    fun batch4_f25_repositoryReShortensUrlWhenPublishedLongUrlChanges() {
        val existing = FormProjectEntity(
            formId = "fs_f25",
            title = "نموذج",
            description = "",
            schemaJson = "{}",
            templateName = "MINIMALISM",
            status = "PUBLISHED",
            sourceUrl = null,
            publishedLongUrl = "https://script.google.com/macros/s/OLD/exec?f=fs_f25",
            publishedShortUrl = "https://is.gd/old123",
            responseSheetUrl = "https://docs.google.com/spreadsheets/d/1",
            driveFolderUrl = "https://drive.google.com/drive/folders/1"
        )
        assertTrue(
            "F25: Same longUrl must reuse cached short URL",
            FormStudioRepository.canReuseCachedShortUrl(existing, "https://script.google.com/macros/s/OLD/exec?f=fs_f25")
        )
        assertFalse(
            "F25: Changed longUrl must NOT reuse stale short URL",
            FormStudioRepository.canReuseCachedShortUrl(existing, "https://script.google.com/macros/s/NEW/exec?f=fs_f25")
        )
        assertFalse(
            "F25: Missing cached longUrl must NOT reuse short URL",
            FormStudioRepository.canReuseCachedShortUrl(existing.copy(publishedLongUrl = null), "https://script.google.com/macros/s/NEW/exec?f=fs_f25")
        )
    }
}



