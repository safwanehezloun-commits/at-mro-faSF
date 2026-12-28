package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.util.ShareUtils
import com.example.data.renderer.FormHtmlRenderer
import com.example.domain.model.FormFlowMode
import com.example.domain.model.FormSchema
import com.example.domain.model.ThemeCatalog
import com.example.domain.model.ThemePresetId
import com.example.ui.components.FormStudioTopBar
import com.example.ui.theme.JetBrainsMonoFontFamily

// 0 means fill available width; positive values test fixed responsive breakpoints
private val VIEWPORT_WIDTHS_DP = listOf(0, 320, 360, 430, 768, 1024)
internal const val PREVIEW_SANDBOX_BASE_URL = "https://preview.formstudio.local/"
private const val PREVIEW_SANDBOX_HOST = "preview.formstudio.local"

/**
 * Configures a WebView instance for sandboxed FormStudio HTML preview.
 * Blocks file/content access, mixed content, and external navigations while enabling
 * JS/DOM storage for interactive branching and draft preview behavior.
 */
@SuppressLint("SetJavaScriptEnabled")
@Suppress("DEPRECATION")
internal fun configureHardenedPreviewWebView(
    webView: WebView,
    onRenderCrash: () -> Unit,
    onPageError: () -> Unit = {}
) {
    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        allowFileAccess = false
        allowContentAccess = false
        allowFileAccessFromFileURLs = false
        allowUniversalAccessFromFileURLs = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        databaseEnabled = false
        setSupportMultipleWindows(false)
        javaScriptCanOpenWindowsAutomatically = false
    }
    webView.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            val url = request?.url ?: return true
            return !isAllowedPreviewUri(url)
        }

        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
            onRenderCrash()
            return true
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            if (request?.isForMainFrame == true) {
                onPageError()
            }
        }
    }
}

private fun isAllowedPreviewUri(uri: Uri): Boolean {
    val scheme = uri.scheme?.lowercase() ?: return false
    val host = uri.host?.lowercase() ?: return false
    return scheme == "https" && host == PREVIEW_SANDBOX_HOST
}

@Composable
fun PreviewScreen(
    schema: FormSchema,
    onSwitchPreset: (ThemePresetId) -> Unit,
    onSwitchFlowMode: (FormFlowMode) -> Unit,
    onOpenPublish: () -> Unit,
    onBack: () -> Unit,
    workflowHeader: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    var showHtmlDialog by remember { mutableStateOf(false) }
    var selectedViewportWidth by remember { mutableIntStateOf(0) }
    var useWebViewMode by remember { mutableStateOf(true) }
    var webViewCrashed by remember { mutableStateOf(false) }
    var webViewError by remember { mutableStateOf(false) }
    var webViewRetryToken by remember { mutableIntStateOf(0) }

    val savedPresetId = schema.theme.resolvedPresetId
    var stagedPresetId by remember(schema.formId, savedPresetId) { mutableStateOf<ThemePresetId?>(null) }
    val activeDisplayPresetId = stagedPresetId ?: savedPresetId
    val hasStagedPreset = stagedPresetId != null && stagedPresetId != savedPresetId
    val previewSchema = remember(schema, stagedPresetId) {
        if (hasStagedPreset) schema.copy(theme = schema.theme.withPreset(activeDisplayPresetId)) else schema
    }
    val previewHtml = remember(previewSchema) {
        FormHtmlRenderer.renderPreviewHtml(previewSchema, isPreviewMode = true)
    }

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            val html = com.example.core.util.ExportSanitizer.clean(previewHtml)
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(html.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(context, "تم حفظ ملف HTML بنجاح — افتحه في Chrome للمعاينة الكاملة", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, "تعذر حفظ ملف HTML", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val safeFileBase = remember(schema.formId) {
        schema.formId.ifBlank { "form" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FormStudioTopBar(
            title = "معاينة تفاعلية",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = { exportHtmlLauncher.launch("${safeFileBase}_preview.html") },
                    modifier = Modifier.testTag("preview_export_html_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = "حفظ ملف HTML للمتصفح")
                }
                IconButton(
                    onClick = { showHtmlDialog = true },
                    modifier = Modifier.testTag("preview_html_button")
                ) {
                    Icon(Icons.Filled.Code, contentDescription = "معاينة كود HTML الموحّد")
                }
                IconButton(
                    onClick = onOpenPublish,
                    modifier = Modifier.testTag("preview_publish_button")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = "نشر النموذج")
                }
            }
        )

        workflowHeader?.invoke()

        // Responsive viewport bar + Engine mode toggle + FlowMode + 50-theme quick switcher
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Column {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = useWebViewMode && !webViewCrashed,
                            onClick = {
                                useWebViewMode = true
                                if (webViewCrashed || webViewError) {
                                    webViewCrashed = false
                                    webViewError = false
                                    webViewRetryToken++
                                }
                            },
                            leadingIcon = {
                                Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("معاينة WebView (HTML الموحّد)") },
                            modifier = Modifier.testTag("preview_mode_webview")
                        )
                    }
                    item {
                        FilterChip(
                            selected = !useWebViewMode || webViewCrashed,
                            onClick = { useWebViewMode = false },
                            leadingIcon = {
                                Icon(Icons.Filled.Smartphone, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("معاينة أصلية سريعة") },
                            modifier = Modifier.testTag("preview_mode_native")
                        )
                    }
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth().testTag("preview_theme_row"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(FormFlowMode.entries) { fm ->
                        FilterChip(
                            selected = schema.theme.resolvedFlowMode == fm,
                            onClick = { onSwitchFlowMode(fm) },
                            label = { Text(fm.labelEn) }
                        )
                    }
                    items(ThemeCatalog.allThemes, key = { it.id.name }) { preset ->
                        FilterChip(
                            selected = activeDisplayPresetId == preset.id,
                            onClick = { stagedPresetId = preset.id },
                            label = { Text("${preset.number}. ${preset.nameEn}") },
                            modifier = Modifier.testTag("preview_chip_${preset.id.name.lowercase()}")
                        )
                    }
                }

                if (hasStagedPreset) {
                    val stagedPreset = ThemeCatalog.get(activeDisplayPresetId)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "تجربة: ${stagedPreset.nameAr}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { stagedPresetId = null },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("إلغاء")
                        }
                        Button(
                            onClick = {
                                onSwitchPreset(activeDisplayPresetId)
                                stagedPresetId = null
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("preview_apply_theme_button")
                        ) {
                            Text("تطبيق الثيم")
                        }
                    }
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(VIEWPORT_WIDTHS_DP) { widthDp ->
                        val label = if (widthDp == 0) "ملاءمة الشاشة" else "${widthDp}px"
                        FilterChip(
                            selected = selectedViewportWidth == widthDp,
                            onClick = { selectedViewportWidth = widthDp },
                            leadingIcon = if (widthDp == 0) {
                                { Icon(Icons.Filled.Smartphone, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text(label) },
                            modifier = Modifier.testTag("preview_viewport_$widthDp")
                        )
                    }
                }
            }
        }

        if (webViewCrashed || webViewError) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("preview_renderer_fallback"),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (webViewCrashed) {
                            "تعطل محرك WebView مؤقتًا — تم التبديل تلقائيًا للمعاينة الأصلية الآمنة."
                        } else {
                            "تعذر تحميل صفحة المعاينة في WebView — تم تفعيل المعاينة الأصلية."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            webViewCrashed = false
                            webViewError = false
                            useWebViewMode = true
                            webViewRetryToken++
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("preview_retry_webview_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إعادة")
                    }
                }
            }
        }

        val showWebView = useWebViewMode && !webViewCrashed && !webViewError
        val previewContent: @Composable (Modifier) -> Unit = { mod ->
            if (showWebView) {
                WebViewFormPreview(
                    html = previewHtml,
                    retryToken = webViewRetryToken,
                    onRenderCrash = { webViewCrashed = true },
                    onPageError = { webViewError = true },
                    modifier = mod.testTag("preview_webview")
                )
            } else {
                NativeInteractiveFormPreview(
                    schema = previewSchema,
                    modifier = mod.testTag("preview_native")
                )
            }
        }

        if (selectedViewportWidth == 0) {
            previewContent(Modifier.fillMaxSize().weight(1f))
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .width(selectedViewportWidth.dp)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        previewContent(Modifier.fillMaxSize())
                    }
                }
            }
        }
    }

    if (showHtmlDialog) {
        AlertDialog(
            onDismissRequest = { showHtmlDialog = false },
            title = { Text("كود HTML الموحّد (Engine v${FormHtmlRenderer.ENGINE_VERSION})", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "تعرض معاينة WebView ناتج FormHtmlRenderer الموحّد (Engine v${FormHtmlRenderer.ENGINE_VERSION}) داخل بيئة معزولة، مع تحويل تلقائي للمعاينة الأصلية إذا تعثر محرك Chromium على الجهاز.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                    ) {
                        Text(
                            text = previewHtml.take(3500) + if (previewHtml.length > 3500) "\n\n... (اضغط حفظ أو نسخ للحصول على الكود كاملًا)" else "",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { exportHtmlLauncher.launch("${safeFileBase}_preview.html") }) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("حفظ")
                    }
                    TextButton(onClick = { ShareUtils.shareFile(context, "${safeFileBase}_preview.html", previewHtml, "text/html") }) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مشاركة")
                    }
                    TextButton(onClick = { ShareUtils.copyToClipboard(context, "FormStudio HTML", previewHtml, "تم نسخ HTML بالكامل") }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("نسخ")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showHtmlDialog = false }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
private fun WebViewFormPreview(
    html: String,
    retryToken: Int,
    onRenderCrash: () -> Unit,
    onPageError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lastLoadedHtml = remember(retryToken) { arrayOf("") }
    val webViewHolder = remember(retryToken) { arrayOf<WebView?>(null) }

    DisposableEffect(retryToken) {
        onDispose {
            webViewHolder[0]?.let { wv ->
                runCatching {
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.stopLoading()
                    wv.destroy()
                }
            }
            webViewHolder[0] = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).also { wv ->
                wv.layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                configureHardenedPreviewWebView(
                    webView = wv,
                    onRenderCrash = onRenderCrash,
                    onPageError = onPageError
                )
                webViewHolder[0] = wv
                lastLoadedHtml[0] = html
                wv.loadDataWithBaseURL(PREVIEW_SANDBOX_BASE_URL, html, "text/html", "utf-8", null)
            }
        },
        update = { wv ->
            if (lastLoadedHtml[0] != html) {
                lastLoadedHtml[0] = html
                wv.loadDataWithBaseURL(PREVIEW_SANDBOX_BASE_URL, html, "text/html", "utf-8", null)
            }
        }
    )
}

