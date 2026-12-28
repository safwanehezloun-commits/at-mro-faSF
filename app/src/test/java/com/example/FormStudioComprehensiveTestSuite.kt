package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.security.UrlSecurity
import com.example.core.util.ExportSanitizer
import com.example.core.util.ShareUtils
import com.example.data.local.AppSettings
import com.example.data.local.AuditLogEntity
import com.example.data.local.FormProjectEntity
import com.example.data.local.FormStudioDatabase
import com.example.data.local.ThemeModePreference
import com.example.data.remote.AppsScriptTemplates
import com.example.data.remote.BackendExportFile
import com.example.data.remote.GoogleFormsParser
import com.example.data.renderer.FormHtmlRenderer
import com.example.domain.model.ChoiceOption
import com.example.domain.model.DateTimeMode
import com.example.domain.model.ExtractionQuality
import com.example.domain.model.FileUploadPolicy
import com.example.domain.model.FormFlowMode
import com.example.domain.model.FormQuestion
import com.example.domain.model.FormSchema
import com.example.domain.model.FormStatus
import com.example.domain.model.FormTemplateType
import com.example.domain.model.FormThemeConfig
import com.example.domain.model.ImportResult
import com.example.domain.model.LayoutDirectionMode
import com.example.domain.model.QuestionType
import com.example.domain.model.TextFormatType
import com.example.domain.model.ThemeCatalog
import com.example.domain.model.ThemeContrastGuard
import com.example.domain.model.ThemeManifestV3
import com.example.domain.model.ThemeManifestValidator
import com.example.domain.model.ThemeMigration
import com.example.domain.model.ThemePresetId
import com.example.domain.model.ValidationRule
import com.example.ui.screens.mergeAnswerPairsWithOther
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream

/**
 * 60 automated JVM/Robolectric QA tests verifying FormStudio contracts, edge cases,
 * renderer output, parser behavior, Room persistence, 50-theme catalog invariants,
 * backend parity, and reproducing confirmed P0/P1 defects honestly.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FormStudioComprehensiveTestSuite {

    private lateinit var db: FormStudioDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, FormStudioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun resolveRepoFile(relativePath: String): File {
        val candidates = listOf(File(relativePath), File("../$relativePath"))
        return candidates.firstOrNull { it.isFile }
            ?: error("Missing repository file: $relativePath")
    }

    private fun readTtfCodepoints(ttf: File): Set<Int> {
        val bytes = ttf.readBytes()
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        val numTables = buf.getShort(4).toInt() and 0xFFFF
        var cmapOffset = -1
        for (i in 0 until numTables) {
            val entry = 12 + i * 16
            val tag = String(bytes, entry, 4, Charsets.US_ASCII)
            if (tag == "cmap") {
                cmapOffset = buf.getInt(entry + 8)
                break
            }
        }
        if (cmapOffset < 0) return emptySet()
        val numRecords = buf.getShort(cmapOffset + 2).toInt() and 0xFFFF
        var chosenSubtable = -1
        for (i in 0 until numRecords) {
            val rec = cmapOffset + 4 + i * 8
            val platformId = buf.getShort(rec).toInt() and 0xFFFF
            val encodingId = buf.getShort(rec + 2).toInt() and 0xFFFF
            val subOffset = cmapOffset + buf.getInt(rec + 4)
            if ((platformId == 3 && encodingId == 10) || (platformId == 0 && encodingId == 4)) {
                chosenSubtable = subOffset
                break
            }
            if ((platformId == 3 && encodingId == 1) || platformId == 0) {
                chosenSubtable = subOffset
            }
        }
        if (chosenSubtable < 0) return emptySet()
        val format = buf.getShort(chosenSubtable).toInt() and 0xFFFF
        val codepoints = mutableSetOf<Int>()
        if (format == 4) {
            val segCount = (buf.getShort(chosenSubtable + 6).toInt() and 0xFFFF) / 2
            val endCodePos = chosenSubtable + 14
            val startCodePos = endCodePos + segCount * 2 + 2
            for (s in 0 until segCount) {
                val end = buf.getShort(endCodePos + s * 2).toInt() and 0xFFFF
                val start = buf.getShort(startCodePos + s * 2).toInt() and 0xFFFF
                if (start == 0xFFFF && end == 0xFFFF) break
                for (cp in start..end) codepoints.add(cp)
            }
        } else if (format == 12) {
            val numGroups = buf.getInt(chosenSubtable + 12)
            for (g in 0 until numGroups) {
                val pos = chosenSubtable + 16 + g * 12
                val start = buf.getInt(pos)
                val end = buf.getInt(pos + 4)
                for (cp in start..minOf(end, start + 4096)) codepoints.add(cp)
            }
        }
        return codepoints
    }

    private fun sampleSchema(
        questions: List<FormQuestion> = listOf(
            FormQuestion(id = "q1", type = QuestionType.SHORT_ANSWER, title = "الاسم", required = true),
            FormQuestion(
                id = "q2",
                type = QuestionType.MULTIPLE_CHOICE,
                title = "الخيار",
                options = listOf(ChoiceOption("o1", "أ"), ChoiceOption("o2", "ب"))
            )
        ),
        theme: FormThemeConfig = FormThemeConfig(),
        direction: LayoutDirectionMode = LayoutDirectionMode.RTL,
        locale: String = "ar",
        title: String = "نموذج اختبار"
    ) = FormSchema(
        formId = "fs_test00000001",
        title = title,
        description = "وصف اختباري",
        locale = locale,
        direction = direction,
        questions = questions,
        theme = theme,
        status = FormStatus.DRAFT
    )

    // --- 01-08: ExportSanitizer, ShareUtils, BackendExportFile, AppsScriptTemplates ---

    @Test
    fun t01_exportSanitizer_removesAllHiddenBidiAndBomMarkers() {
        val dirty = "\uFEFFa\u061Cb\u200Bc\u200Ed\u200Fe\u202Af\u202Eg\u2066h\u2069i\r\nj"
        assertEquals("abcdefghi\nj", ExportSanitizer.clean(dirty))
    }

    @Test
    fun t02_exportSanitizer_preservesZwnjAndZwjCharacters() {
        val input = "a\u200Cb\u200Dc"
        assertEquals(input, ExportSanitizer.clean(input))
    }

    @Test
    fun t03_exportSanitizer_utf8NoBomHasNoBomHeaderAndLfOnly() {
        val bytes = ExportSanitizer.toUtf8NoBomBytes("\uFEFFline1\r\nline2")
        assertFalse(bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte())
        assertEquals("line1\nline2", String(bytes, Charsets.UTF_8))
    }

    @Test
    fun t04_exportSanitizer_sha256HexMatchesKnownVector() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            ExportSanitizer.sha256Hex(ByteArray(0))
        )
    }

    @Test
    fun t05_shareUtils_buildBackendZipIsDeterministicAndPreservesEntries() {
        val files = listOf(
            BackendExportFile("Code.gs", "function doGet() {}\r\n", "text/plain"),
            BackendExportFile("appsscript.json", "\uFEFF{\"runtimeVersion\":\"V8\"}", "application/json")
        )
        val zip1 = ShareUtils.buildBackendZipBytes(files)
        val zip2 = ShareUtils.buildBackendZipBytes(files)
        assertTrue(zip1.contentEquals(zip2))
        val extracted = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(zip1)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                extracted[entry.name] = String(zis.readBytes(), Charsets.UTF_8)
                zis.closeEntry()
            }
        }
        assertEquals(setOf("Code.gs", "appsscript.json"), extracted.keys)
        assertEquals("function doGet() {}\n", extracted["Code.gs"])
        assertEquals("{\"runtimeVersion\":\"V8\"}", extracted["appsscript.json"])
    }

    @Test
    fun t06_shareUtils_formatTimestampHandlesNullZeroAndValid() {
        assertEquals("—", ShareUtils.formatTimestamp(null))
        assertEquals("—", ShareUtils.formatTimestamp(0L))
        assertEquals("—", ShareUtils.formatTimestamp(-100L))
        val formatted = ShareUtils.formatTimestamp(1735689600000L)
        assertTrue(formatted.matches(Regex("""\d{4}/\d{2}/\d{2} \d{2}:\d{2}""")))
    }

    @Test
    fun t07_backendExportFile_sha256IgnoresBomAndCrlfDifferences() {
        val a = BackendExportFile("a.txt", "hello\nworld", "text/plain")
        val b = BackendExportFile("a.txt", "\uFEFFhello\r\nworld", "text/plain")
        assertEquals(a.sha256Hex, b.sha256Hex)
    }

    @Test
    fun t08_appsScriptTemplates_loadBackendFilesReturnsFourCleanFiles() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val files = AppsScriptTemplates.loadBackendFiles(ctx)
        assertEquals(listOf("Code.gs", "Index.html", "appsscript.json", "README.txt"), files.map { it.fileName })
        files.forEach { f ->
            assertTrue("${f.fileName} should be non-empty", f.content.isNotBlank())
            assertFalse("${f.fileName} should not contain CR", f.content.contains('\r'))
            assertEquals(64, f.sha256Hex.length)
        }
    }

    // --- 09-16: UrlSecurity ---

    @Test
    fun t09_urlSecurity_rejectsBlankAndMalformedUrls() {
        assertTrue(UrlSecurity.validateGoogleFormUrl("") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateGoogleFormUrl("   ") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateGoogleFormUrl("not a url") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateAppsScriptUrl("") is UrlSecurity.UrlValidation.Invalid)
    }

    @Test
    fun t10_urlSecurity_rejectsNonHttpsLocalhostIpAndDotLocal() {
        assertTrue(UrlSecurity.validateGoogleFormUrl("ftp://docs.google.com/forms/d/e/1/viewform") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateGoogleFormUrl("https://localhost/forms/d/e/1/viewform") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateGoogleFormUrl("https://192.168.1.1/forms/d/e/1/viewform") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateGoogleFormUrl("https://printer.local/forms/d/e/1/viewform") is UrlSecurity.UrlValidation.Invalid)
    }

    @Test
    fun t11_urlSecurity_enforcesFormsPathAndShortIdLength() {
        assertTrue(UrlSecurity.validateGoogleFormUrl("https://docs.google.com/spreadsheets/d/123") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateGoogleFormUrl("https://forms.gle/") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateGoogleFormUrl("https://forms.gle/abc123") is UrlSecurity.UrlValidation.Valid)
    }

    @Test
    fun t12_urlSecurity_rejectsSubdomainSpoofingAndUserInfo() {
        assertTrue(UrlSecurity.validateGoogleFormUrl("https://docs.google.com.evil.com/forms/d/1/viewform") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateGoogleFormUrl("https://evil@docs.google.com/forms/d/1/viewform") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateAppsScriptUrl("https://evil@script.google.com/macros/s/id/exec") is UrlSecurity.UrlValidation.Invalid)
    }

    @Test
    fun t13_urlSecurity_appsScriptUrlValidationBehavior() {
        assertTrue(UrlSecurity.validateAppsScriptUrl("https://script.google.com/macros/s/AKfy/exec") is UrlSecurity.UrlValidation.Valid)
        assertTrue(UrlSecurity.validateAppsScriptUrl("https://script.googleusercontent.com/macros/echo/exec") is UrlSecurity.UrlValidation.Valid)
        assertTrue(UrlSecurity.validateAppsScriptUrl("https://script.google.com/macros/s/AKfy/dev") is UrlSecurity.UrlValidation.Invalid)
        assertTrue(UrlSecurity.validateAppsScriptUrl("https://script.google.com:8443/macros/s/AKfy/exec") is UrlSecurity.UrlValidation.Invalid)
        // Documents confirmed finding: query string after /exec is currently accepted.
        assertTrue(UrlSecurity.validateAppsScriptUrl("https://script.google.com/macros/s/AKfy/exec?foo=bar") is UrlSecurity.UrlValidation.Valid)
    }

    @Test
    fun t14_urlSecurity_escapeHtmlNeutralizesAllFiveSpecialChars() {
        assertEquals("&amp;&lt;&gt;&quot;&#39;", UrlSecurity.escapeHtml("&<>\"'"))
        assertEquals("مرحبا 123", UrlSecurity.escapeHtml("مرحبا 123"))
    }

    @Test
    fun t15_urlSecurity_sanitizeHexColorRejectsShortAlphaAndCssInjection() {
        assertEquals("#0B4F6C", UrlSecurity.sanitizeHexColor("#fff"))
        assertEquals("#0B4F6C", UrlSecurity.sanitizeHexColor("#11223344"))
        assertEquals("#0B4F6C", UrlSecurity.sanitizeHexColor("#112233;color:red"))
        assertEquals("#aAbBcC", UrlSecurity.sanitizeHexColor(" #aAbBcC "))
    }

    @Test
    fun t16_urlSecurity_sanitizeFormulaCellPrefixesTriggerChars() {
        assertEquals("'=1+1", UrlSecurity.sanitizeFormulaCell("=1+1"))
        assertEquals("'+1", UrlSecurity.sanitizeFormulaCell("+1"))
        assertEquals("'-1", UrlSecurity.sanitizeFormulaCell("-1"))
        assertEquals("'@cmd", UrlSecurity.sanitizeFormulaCell("@cmd"))
        assertEquals("'\tfoo", UrlSecurity.sanitizeFormulaCell("\tfoo"))
        assertEquals("'\rfoo", UrlSecurity.sanitizeFormulaCell("\rfoo"))
        assertEquals("", UrlSecurity.sanitizeFormulaCell(""))
    }

    // --- 17-26: GoogleFormsParser.parseHtml ---

    @Test
    fun t17_parser_extractsParagraphRadioCheckboxAndDropdown() {
        val html = """
            <html><head><title>اختبار - Google Forms</title></head><body><script>
            var FB_PUBLIC_LOAD_DATA_ = [null,["وصف",[
              [1,"فقرة","",1,[[11,null,0]]],
              [2,"اختيار","",2,[[21,[["أ"],["ب"]],1]]],
              [3,"متعدد","",4,[[31,[["س"],["ص"]],0]]],
              [4,"قائمة","",3,[[41,[["1"],["2"]],1]]]
            ],null,null,null,null,null,null,"عنوان النموذج"],null,"عنوان النموذج"];
            </script></body></html>
        """.trimIndent()
        val res = GoogleFormsParser().parseHtml("https://forms.gle/x", "https://docs.google.com/forms/d/e/1/viewform", html)
        assertTrue(res is ImportResult.Success)
        val qs = (res as ImportResult.Success).schema.questions
        assertEquals(
            listOf(QuestionType.PARAGRAPH, QuestionType.MULTIPLE_CHOICE, QuestionType.CHECKBOXES, QuestionType.DROPDOWN),
            qs.map { it.type }
        )
        assertTrue(qs[1].required)
        assertEquals(listOf("أ", "ب"), qs[1].options.map { it.label })
    }

    @Test
    fun t18_parser_extractsLinearScaleDateTimeAndSection() {
        val html = """
            <html><head><title>Scale Test</title></head><body><script>
            var FB_PUBLIC_LOAD_DATA_ = [null,["Desc",[
              [10,"Rate us","",5,[[101,[["0"],["1"],["2"],["3"],["4"]],0,["Low","High"]]]],
              [11,"Visit date","",9,[[111,null,1]]],
              [12,"Start time","",10,[[121,null,0]]],
              [13,"Part 2","",8,null]
            ],null,null,null,null,null,null,"Scale Test"],null,"Scale Test"];
            </script></body></html>
        """.trimIndent()
        val res = GoogleFormsParser().parseHtml("https://forms.gle/s", "https://docs.google.com/forms/d/e/2/viewform", html)
        assertTrue(res is ImportResult.Success)
        val qs = (res as ImportResult.Success).schema.questions
        assertEquals(QuestionType.LINEAR_SCALE, qs[0].type)
        assertEquals(0, qs[0].scaleMin)
        assertEquals(4, qs[0].scaleMax)
        assertEquals(QuestionType.DATE_TIME, qs[1].type)
        assertEquals(DateTimeMode.DATE, qs[1].dateTimeMode)
        assertEquals(QuestionType.DATE_TIME, qs[2].type)
        assertEquals(DateTimeMode.TIME, qs[2].dateTimeMode)
        assertEquals(QuestionType.SECTION, qs[3].type)
    }

    @Test
    fun t19_parser_extractsGridRowsAndColumnsWithUnsupportedWarning() {
        val html = """
            <html><head><title>Grid</title></head><body><script>
            var FB_PUBLIC_LOAD_DATA_ = [null,["",[
              [20,"المصفوفة","",7,[
                [201,[["ج1"],["ج2"],["ج3"],["ج4"]],0,["ص1"]],
                [202,[["ج1"],["ج2"],["ج3"],["ج4"]],0,["ص2"]],
                [203,[["ج1"],["ج2"],["ج3"],["ج4"]],0,["ص3"]]
              ]]
            ],null,null,null,null,null,null,"Grid"],null,"Grid"];
            </script></body></html>
        """.trimIndent()
        val res = GoogleFormsParser().parseHtml("https://forms.gle/g", "https://docs.google.com/forms/d/e/3/viewform", html)
        val q = (res as ImportResult.Success).schema.questions.single()
        assertEquals(ExtractionQuality.UNSUPPORTED_WARNING, q.importStatus)
        assertEquals(listOf("ص1", "ص2", "ص3"), q.gridRows)
        assertEquals(listOf("ج1", "ج2", "ج3", "ج4"), q.gridColumns)
    }

    @Test
    fun t20_parser_rejectsServiceLoginWithoutPublicLoadData() {
        val html = "<html><body><a href='https://accounts.google.com/ServiceLogin'>Sign in</a></body></html>"
        val res = GoogleFormsParser().parseHtml("https://forms.gle/p", "https://accounts.google.com/ServiceLogin", html)
        assertTrue(res is ImportResult.Failure)
        assertTrue((res as ImportResult.Failure).isAuthRequired)
    }

    @Test
    fun t21_parser_fallsBackToDomWhenPublicLoadDataCorrupted() {
        val html = """
            <html><head><title>DOM Form</title></head><body>
            <script>var FB_PUBLIC_LOAD_DATA_ = [BROKEN_JSON;</script>
            <div role="heading">السؤال الأول</div>
            <div role="heading">السؤال الثاني</div>
            </body></html>
        """.trimIndent()
        val res = GoogleFormsParser().parseHtml("https://forms.gle/d", "https://docs.google.com/forms/d/e/4/viewform", html)
        assertTrue(res is ImportResult.Success)
        val schema = (res as ImportResult.Success).schema
        assertTrue(schema.sourceImportReport!!.warnings.isNotEmpty())
        assertTrue(schema.questions.isNotEmpty())
    }

    @Test
    fun t22_parser_detectsEnglishLtrDirection() {
        val html = """
            <html><head><title>Customer Survey</title></head><body><script>
            var FB_PUBLIC_LOAD_DATA_ = [null,["Feedback form",[
              [1,"Your full name","",0,[[11,null,1]]]
            ],null,null,null,null,null,null,"Customer Survey"],null,"Customer Survey"];
            </script></body></html>
        """.trimIndent()
        val res = GoogleFormsParser().parseHtml("https://forms.gle/en", "https://docs.google.com/forms/d/e/5/viewform", html)
        val schema = (res as ImportResult.Success).schema
        assertEquals(LayoutDirectionMode.LTR, schema.direction)
        assertEquals("en", schema.locale)
    }

    @Test
    fun t23_parser_detectsArabicRtlDirection() {
        val html = """
            <html><head><title>استبيان</title></head><body><script>
            var FB_PUBLIC_LOAD_DATA_ = [null,["وصف",[
              [1,"ما رأيك في الخدمة؟","",0,[[11,null,1]]]
            ],null,null,null,null,null,null,"استبيان الرضا"],null,"استبيان الرضا"];
            </script></body></html>
        """.trimIndent()
        val res = GoogleFormsParser().parseHtml("https://forms.gle/ar", "https://docs.google.com/forms/d/e/6/viewform", html)
        val schema = (res as ImportResult.Success).schema
        assertEquals(LayoutDirectionMode.RTL, schema.direction)
        assertEquals("ar", schema.locale)
    }

    @Test
    fun t24_parser_deterministicFormIdIgnoresQueryParams() {
        val html = """
            <html><head><title>Same</title></head><body><script>
            var FB_PUBLIC_LOAD_DATA_ = [null,["",[
              [1,"Q1","",0,[[11,null,0]]]
            ],null,null,null,null,null,null,"Same"],null,"Same"];
            </script></body></html>
        """.trimIndent()
        val p = GoogleFormsParser()
        val a = (p.parseHtml("https://forms.gle/a", "https://docs.google.com/forms/d/e/SAME/viewform?usp=pp_url", html) as ImportResult.Success).schema.formId
        val b = (p.parseHtml("https://forms.gle/b", "https://docs.google.com/forms/d/e/SAME/viewform?entry.1=x", html) as ImportResult.Success).schema.formId
        assertEquals(a, b)
    }

    @Test
    fun t25_parser_skipsBlankTitleItemsDocumentingReg025() {
        val html = """
            <html><head><title>Blank</title></head><body><script>
            var FB_PUBLIC_LOAD_DATA_ = [null,["",[
              [1,"","",6,null],
              [2,"Real Question","",0,[[21,null,0]]]
            ],null,null,null,null,null,null,"Blank"],null,"Blank"];
            </script></body></html>
        """.trimIndent()
        val qs = (GoogleFormsParser().parseHtml("https://forms.gle/b", "https://docs.google.com/forms/d/e/7/viewform", html) as ImportResult.Success).schema.questions
        assertEquals(1, qs.size)
        assertEquals("Real Question", qs[0].title)
    }

    @Test
    fun t26_parser_appliesCustomFileUploadPolicyToFileQuestions() {
        val html = """
            <html><head><title>Upload</title></head><body><script>
            var FB_PUBLIC_LOAD_DATA_ = [null,["",[
              [1,"ارفع السيرة الذاتية","",13,[[11,null,1]]]
            ],null,null,null,null,null,null,"Upload"],null,"Upload"];
            </script></body></html>
        """.trimIndent()
        val policy = FileUploadPolicy(maxFiles = 2, maxFileSizeMb = 4, allowedExtensions = listOf("PDF"))
        val q = (GoogleFormsParser().parseHtml("https://forms.gle/u", "https://docs.google.com/forms/d/e/8/viewform", html, policy) as ImportResult.Success).schema.questions.single()
        assertEquals(QuestionType.FILE_UPLOAD, q.type)
        assertEquals(2, q.filePolicy.maxFiles)
        assertEquals(4, q.filePolicy.maxFileSizeMb)
        assertEquals(listOf("PDF"), q.filePolicy.allowedExtensions)
    }

    // --- 27-36: FormHtmlRenderer & SceneRecipesJs ---

    @Test
    fun t27_renderer_escapesClosingScriptAndHtmlComments() {
        val schema = sampleSchema(title = "T</script><script>alert(1)</script><!--x-->")
        val html = FormHtmlRenderer.renderPreviewHtml(schema, isPreviewMode = true)
        assertFalse(html.contains("</script><script>alert(1)</script>"))
        assertTrue(html.contains("<\\/script"))
    }

    @Test
    fun t28_renderer_embedsAllFiftyThemeEntries() {
        val json = FormHtmlRenderer.buildThemeRegistryJson()
        ThemeCatalog.allManifests.forEach { m ->
            assertTrue("Missing theme ${m.id.name}", json.contains("\"${m.id.name}\":{"))
        }
    }

    @Test
    fun t29_renderer_previewHtmlShowsPreviewBannerAndNoAppsScriptPlaceholder() {
        val html = FormHtmlRenderer.renderPreviewHtml(sampleSchema(), isPreviewMode = true)
        assertTrue(html.contains("PREVIEW-"))
        assertFalse(html.contains("<?= formId ?>"))
        assertTrue(html.contains("renderFormStudio(document.getElementById('app'), EMBEDDED_SCHEMA, true"))
    }

    @Test
    fun t30_renderer_appsScriptHtmlContainsFormIdTemplatePlaceholder() {
        val html = FormHtmlRenderer.buildAppsScriptIndexHtml()
        assertTrue(html.contains("const FORM_ID = '<?= formId ?>';"))
        assertTrue(html.contains(".getPublishedForm(FORM_ID)"))
        assertTrue(html.contains("renderFormStudio(app, res.schema, false, FORM_ID)"))
    }

    @Test
    fun t31_renderer_includesLocalizedErrorHelper() {
        val html = FormHtmlRenderer.buildAppsScriptIndexHtml()
        assertTrue(html.contains("fsLocalizeErr"))
        assertTrue(html.contains("FORM_PAUSED"))
        assertTrue(html.contains("DISALLOWED_EXTENSION"))
    }

    @Test
    fun t32_renderer_respectsReducedMotionAndVisibilityPause() {
        val html = FormHtmlRenderer.buildAppsScriptIndexHtml()
        assertTrue(html.contains("prefers-reduced-motion"))
        assertTrue(html.contains("visibilitychange"))
    }

    @Test
    fun t33_renderer_stepByStepFlowModePreservedAcrossPresets() {
        val schema = sampleSchema(
            theme = FormThemeConfig(presetId = ThemePresetId.MINIMALISM, flowMode = FormFlowMode.STEP_BY_STEP)
                .withPreset(ThemePresetId.CYBERPUNK)
        )
        val html = FormHtmlRenderer.renderPreviewHtml(schema, isPreviewMode = true)
        assertTrue(html.contains("\"flowMode\":\"STEP_BY_STEP\""))
        assertTrue(html.contains("\"presetId\":\"CYBERPUNK\""))
    }

    @Test
    fun t34_renderer_setsDirAndLangForEnglishForm() {
        val html = FormHtmlRenderer.renderPreviewHtml(
            sampleSchema(direction = LayoutDirectionMode.LTR, locale = "en", title = "English Form")
        )
        assertTrue(html.contains("dir=\"ltr\""))
        assertTrue(html.contains("lang=\"en\""))
    }

    @Test
    fun t35_renderer_sceneRecipesPresentInPublishedHtml() {
        val html = FormHtmlRenderer.buildAppsScriptIndexHtml()
        assertTrue(html.contains("fs-scene-ctrls"))
        assertTrue(html.contains("fs-canvas"))
        assertTrue(html.contains("data-act=\"toggle\""))
    }

    @Test
    fun t36_renderer_allowsVerticalScrollOnInteractiveCanvasesF14() {
        val html = FormHtmlRenderer.buildAppsScriptIndexHtml()
        assertTrue(html.contains(".fs-canvas { touch-action: pan-y; }") || html.contains("touch-action: pan-y"))
        assertFalse(html.contains("touch-action: none"))
        assertFalse(html.contains("touch-action:none"))
    }

    // --- 37-46: ThemeCatalog, Validator, Migration, ContrastGuard ---

    @Test
    fun t37_themeCatalog_hasExactlyFiftyUniqueManifests() {
        val all = ThemeCatalog.allManifests
        assertEquals(50, all.size)
        assertEquals(50, all.map { it.id }.toSet().size)
        assertEquals(50, all.map { it.slug }.toSet().size)
        assertEquals((1..50).toSet(), all.map { it.number }.toSet())
        assertEquals(50, all.map { it.recipeId }.toSet().size)
    }

    @Test
    fun t38_themeCatalog_allManifestsPassStructuralValidator() {
        ThemeCatalog.allManifests.forEach { m ->
            val res = ThemeManifestValidator.validate(m)
            assertTrue("Theme ${m.slug} failed validation: ${res.errors}", res.isValid)
        }
    }

    @Test
    fun t39_themeCatalog_getReturnsMatchingManifestAndPreset() {
        ThemePresetId.entries.forEach { id ->
            val preset = ThemeCatalog.get(id)
            assertEquals(id, preset.id)
            assertEquals(ThemeManifestV3.MANIFEST_VERSION, preset.manifest.manifestVersion)
        }
    }

    @Test
    fun t40_themeManifestValidator_rejectsOutOfRangeGeometryAndBadHex() {
        val base = ThemeCatalog.allManifests.first()
        val broken = base.copy(
            slug = "Invalid Slug!",
            geometry = base.geometry.copy(cornerRadiusPx = 99),
            palette = base.palette.copy(primary = "not-a-hex")
        )
        val res = ThemeManifestValidator.validate(broken)
        assertFalse(res.isValid)
        assertTrue(res.errors.size >= 3)
    }

    @Test
    fun t41_themeMigration_mapsAllLegacyTemplatesLosslessly() {
        assertEquals(ThemePresetId.MINIMALISM, ThemeMigration.presetForLegacy(FormTemplateType.MINIMAL))
        assertEquals(ThemePresetId.GLASSMORPHISM, ThemeMigration.presetForLegacy(FormTemplateType.GLASS))
        assertEquals(ThemePresetId.AURORA, ThemeMigration.presetForLegacy(FormTemplateType.GRADIENT))
        assertEquals(ThemePresetId.MINIMALISM, ThemeMigration.presetForLegacy(FormTemplateType.STEP_BY_STEP))
        assertEquals(ThemePresetId.EDITORIAL_MAGAZINE, ThemeMigration.presetForLegacy(FormTemplateType.EDITORIAL))
        assertEquals(FormFlowMode.STEP_BY_STEP, ThemeMigration.flowForLegacy(FormTemplateType.STEP_BY_STEP))
        assertEquals(FormFlowMode.ALL_AT_ONCE, ThemeMigration.flowForLegacy(FormTemplateType.MINIMAL))
    }

    @Test
    fun t42_themeContrastGuard_luminanceAndRatiosMatchWcagBounds() {
        assertEquals(21.0, ThemeContrastGuard.contrastRatio("#000000", "#FFFFFF"), 0.05)
        assertEquals(1.0, ThemeContrastGuard.contrastRatio("#10213C", "#10213C"), 0.001)
        assertEquals("#0F172A", ThemeContrastGuard.bestForegroundFor("#FFFFFF"))
        assertEquals("#FFFFFF", ThemeContrastGuard.bestForegroundFor("#000000"))
    }

    @Test
    fun t43_themeCatalog_allFiftyThemesPassTextAndMutedOnSurfaceAa() {
        ThemeCatalog.allManifests.forEach { m ->
            val textRatio = ThemeContrastGuard.contrastRatio(m.palette.text, m.palette.surface)
            val mutedRatio = ThemeContrastGuard.contrastRatio(m.palette.mutedText, m.palette.surface)
            assertTrue("Text on surface failed for ${m.slug}: $textRatio", textRatio >= 4.5)
            assertTrue("Muted on surface failed for ${m.slug}: $mutedRatio", mutedRatio >= 4.5)
        }
    }

    @Test
    fun t44_themeCatalog_allFiftyThemesPassCanvasTextButtonAndStatusContrastF05() {
        ThemeCatalog.allManifests.forEach { m ->
            val p = m.palette
            val canvasTextRatio = ThemeContrastGuard.contrastRatio(p.canvasText, p.canvas)
            val canvasAltTextRatio = ThemeContrastGuard.contrastRatio(p.canvasText, p.canvasAlt)
            val btnFg = ThemeContrastGuard.bestForegroundFor(p.primary)
            val btnRatio = ThemeContrastGuard.contrastRatio(btnFg, p.primary)
            val errRatio = ThemeContrastGuard.contrastRatio(p.error, p.surface)
            val okRatio = ThemeContrastGuard.contrastRatio(p.success, p.surface)
            assertTrue("Canvas text on canvas failed for ${m.slug}: $canvasTextRatio", canvasTextRatio >= 4.5)
            assertTrue("Canvas text on canvasAlt failed for ${m.slug}: $canvasAltTextRatio", canvasAltTextRatio >= 4.5)
            assertTrue("Primary button contrast failed for ${m.slug}: $btnRatio", btnRatio >= 4.5)
            assertTrue("Error on surface failed for ${m.slug}: $errRatio", errRatio >= 4.5)
            assertTrue("Success on surface failed for ${m.slug}: $okRatio", okRatio >= 4.5)
        }
        val html = FormHtmlRenderer.buildAppsScriptIndexHtml()
        assertTrue(html.contains("--canvas-text"))
        assertTrue(html.contains("--btn-fg"))
    }

    @Test
    fun t45_themeCatalog_allFiftyThemesPassBorderContrastThreeToOneF05() {
        ThemeCatalog.allManifests.forEach { m ->
            val inputBorderRatio = ThemeContrastGuard.contrastRatio(m.palette.border, m.palette.inputBg)
            val surfaceBorderRatio = ThemeContrastGuard.contrastRatio(m.palette.border, m.palette.surface)
            assertTrue("Border vs inputBg < 3.0 for ${m.slug}: $inputBorderRatio", inputBorderRatio >= 3.0)
            assertTrue("Border vs surface < 3.0 for ${m.slug}: $surfaceBorderRatio", surfaceBorderRatio >= 3.0)
        }
    }

    @Test
    fun t46_formThemeConfig_withPresetAndResetColorsKeepFlowMode() {
        val initial = FormThemeConfig(
            presetId = ThemePresetId.MINIMALISM,
            flowMode = FormFlowMode.STEP_BY_STEP,
            useCustomColors = true,
            primaryColorHex = "#123456"
        )
        val switched = initial.withPreset(ThemePresetId.SWISS_STYLE)
        assertEquals(FormFlowMode.STEP_BY_STEP, switched.flowMode)
        assertFalse(switched.useCustomColors)
        val reset = initial.resetColorsOnly()
        assertFalse(reset.useCustomColors)
        assertEquals(ThemeCatalog.get(ThemePresetId.MINIMALISM).tokens.primaryHex, reset.primaryColorHex)
    }

    // --- 47-55: Room DB, AppSettings, mergeAnswerPairsWithOther, Moshi ---

    @Test
    fun t47_room_upsertAndFetchProjectById() = runBlocking {
        val dao = db.formProjectDao()
        val entity = FormProjectEntity(
            formId = "fs_r1",
            title = "مشروع 1",
            description = "وصف",
            schemaJson = "{}",
            templateName = "MINIMALISM",
            status = "DRAFT",
            sourceUrl = null,
            publishedLongUrl = null,
            publishedShortUrl = null,
            responseSheetUrl = null,
            driveFolderUrl = null
        )
        dao.upsertProject(entity)
        assertEquals("مشروع 1", dao.getProjectById("fs_r1")?.title)
    }

    @Test
    fun t48_room_observeAllProjectsOrderedByUpdatedAtDesc() = runBlocking {
        val dao = db.formProjectDao()
        dao.upsertProject(FormProjectEntity("a", "قديم", "", "{}", "MINIMALISM", "DRAFT", null, null, null, null, null, updatedAt = 100L))
        dao.upsertProject(FormProjectEntity("b", "جديد", "", "{}", "MINIMALISM", "DRAFT", null, null, null, null, null, updatedAt = 500L))
        val list = dao.observeAllProjects().first()
        assertEquals(listOf("b", "a"), list.map { it.formId })
    }

    @Test
    fun t49_room_deleteByIdRemovesProject() = runBlocking {
        val dao = db.formProjectDao()
        dao.upsertProject(FormProjectEntity("del1", "للحذف", "", "{}", "MINIMALISM", "DRAFT", null, null, null, null, null))
        dao.deleteById("del1")
        assertNull(dao.getProjectById("del1"))
    }

    @Test
    fun t50_room_auditLogInsertOrderAndClearAll() = runBlocking {
        val dao = db.auditLogDao()
        dao.insertLog(AuditLogEntity(formId = "fs_1", action = "IMPORT", status = "SUCCESS", message = "أول", createdAt = 10L))
        dao.insertLog(AuditLogEntity(formId = "fs_1", action = "PUBLISH", status = "SUCCESS", message = "ثاني", createdAt = 20L))
        val logs = dao.observeLogs().first()
        assertEquals(listOf("ثاني", "أول"), logs.map { it.message })
        dao.clearAll()
        assertTrue(dao.observeLogs().first().isEmpty())
    }

    @Test
    fun t51_appSettings_buildDefaultFilePolicyClampsAndFiltersBlocked() {
        val settings = AppSettings(
            defaultMaxFiles = 99,
            defaultMaxFileMb = 0,
            defaultAllowedExtensions = "pdf, exe, apk, png, PDF, js",
            themeMode = ThemeModePreference.DARK
        )
        val policy = settings.buildDefaultFilePolicy()
        assertEquals(10, policy.maxFiles)
        assertEquals(1, policy.maxFileSizeMb)
        assertEquals(listOf("PDF", "PNG"), policy.allowedExtensions)
    }

    @Test
    fun t52_appSettings_isBackendConfiguredRequiresUrlAndToken() {
        assertFalse(AppSettings().isBackendConfigured)
        assertFalse(AppSettings(gasWebAppUrl = "https://script.google.com/macros/s/1/exec").isBackendConfigured)
        assertFalse(AppSettings(adminToken = "secret").isBackendConfigured)
        assertTrue(AppSettings(gasWebAppUrl = "https://script.google.com/macros/s/1/exec", adminToken = "secret").isBackendConfigured)
    }

    @Test
    fun t53_mergeAnswerPairsWithOther_mergesRadioAndCheckboxTokens() {
        val pairs = mergeAnswerPairsWithOther(
            rawAnswersJson = """{"q1":"__OTHER__","q2":["أ","__OTHER__"]}""",
            rawOtherJson = """{"q1":"نص حر","q2":"خيار خاص"}"""
        )
        val map = pairs.toMap()
        assertEquals("أخرى: نص حر", map["q1"])
        assertEquals("أ، أخرى: خيار خاص", map["q2"])
    }

    @Test
    fun t54_mergeAnswerPairsWithOther_handlesInvalidJsonAndBlankOther() {
        assertTrue(mergeAnswerPairsWithOther("not-json", "{}").isEmpty())
        val pairs = mergeAnswerPairsWithOther("""{"q1":"__OTHER__"}""", "")
        assertEquals("أخرى", pairs.toMap()["q1"])
    }

    @Test
    fun t55_moshi_roundTripsComplexFormSchema() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(FormSchema::class.java)
        val original = sampleSchema(
            questions = listOf(
                FormQuestion(
                    id = "q_num",
                    type = QuestionType.NUMBER,
                    title = "العمر",
                    validation = ValidationRule(minNumber = 18.0, maxNumber = 99.0, allowDecimal = false)
                ),
                FormQuestion(
                    id = "q_email",
                    type = QuestionType.SHORT_ANSWER,
                    title = "البريد",
                    validation = ValidationRule(textFormat = TextFormatType.EMAIL, minLength = 5, maxLength = 100)
                )
            )
        )
        val restored = adapter.fromJson(adapter.toJson(original))
        assertNotNull(restored)
        assertEquals(original.formId, restored!!.formId)
        assertEquals(original.questions.size, restored.questions.size)
        assertEquals(18.0, restored.questions[0].validation.minNumber!!, 0.001)
        assertEquals(TextFormatType.EMAIL, restored.questions[1].validation.textFormat)
    }

    // --- 56-60: Backend parity, ASCII hygiene, hidden chars, bundled TTF font audit ---

    @Test
    fun t56_backend_codeGsAndManifestArePureAscii() {
        listOf("backend/Code.gs", "backend/appsscript.json").forEach { rel ->
            val content = resolveRepoFile(rel).readText(Charsets.UTF_8)
            val nonAscii = content.indexOfFirst { it.code > 0x7F }
            assertEquals("$rel should be pure ASCII, found char at $nonAscii", -1, nonAscii)
        }
    }

    @Test
    fun t57_backend_allFilesHaveNoHiddenBidiBomOrCrChars() {
        val bad = Regex("[\\u061C\\u200B\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF]")
        val files = listOf("Code.gs", "Index.html", "appsscript.json", "README.txt")
        listOf("backend", "app/src/main/assets/backend").forEach { dir ->
            files.forEach { name ->
                val text = resolveRepoFile("$dir/$name").readText(Charsets.UTF_8)
                assertFalse("$dir/$name contains CR", text.contains('\r'))
                assertFalse("$dir/$name contains hidden control char", bad.containsMatchIn(text))
            }
        }
    }

    @Test
    fun t58_backend_rootAndAssetsMirrorAreByteIdentical() {
        listOf("Code.gs", "Index.html", "appsscript.json", "README.txt").forEach { name ->
            val root = resolveRepoFile("backend/$name").readBytes()
            val asset = resolveRepoFile("app/src/main/assets/backend/$name").readBytes()
            assertTrue("Mirror mismatch for $name", root.contentEquals(asset))
        }
    }

    @Test
    fun t59_backend_indexHtmlEngineVersionMatchesRenderer() {
        val indexHtml = resolveRepoFile("backend/Index.html").readText(Charsets.UTF_8)
        assertTrue(indexHtml.contains(FormHtmlRenderer.ENGINE_VERSION))
        assertEquals(FormHtmlRenderer.buildAppsScriptIndexHtml().let(ExportSanitizer::clean), ExportSanitizer.clean(indexHtml))
    }

    @Test
    fun t60_fonts_bundledArabicFontsHaveArabicGlyphsAndWebLoadsThemeFontsF04() {
        val cairo = resolveRepoFile("app/src/main/res/font/cairo.ttf")
        val plex = resolveRepoFile("app/src/main/res/font/ibm_plex_sans_arabic.ttf")
        val mono = resolveRepoFile("app/src/main/res/font/jetbrains_mono.ttf")
        assertTrue(cairo.length() > 10_000 && plex.length() > 10_000 && mono.length() > 10_000)

        val arabicSamples = listOf(0x0627, 0x0628, 0x062A, 0x062C, 0x0633, 0x0645, 0x0646, 0x064A)
        val cairoCps = readTtfCodepoints(cairo)
        val plexCps = readTtfCodepoints(plex)
        arabicSamples.forEach { cp ->
            assertTrue("cairo.ttf missing Arabic glyph U+${cp.toString(16)}", cairoCps.contains(cp))
            assertTrue("ibm_plex_sans_arabic.ttf missing Arabic glyph U+${cp.toString(16)}", plexCps.contains(cp))
        }
        assertTrue("cairo.ttf missing Latin 'A'", cairoCps.contains('A'.code))
        assertTrue("ibm_plex_sans_arabic.ttf missing Latin 'A'", plexCps.contains('A'.code))

        val html = FormHtmlRenderer.buildAppsScriptIndexHtml()
        assertTrue(html.contains("fonts.googleapis.com") && html.contains("Cairo") && html.contains("IBM+Plex+Sans+Arabic"))
    }
}
