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
}
