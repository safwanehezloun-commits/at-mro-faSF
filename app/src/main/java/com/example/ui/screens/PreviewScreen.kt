package com.example.ui.screens

import android.annotation.SuppressLint
import android.os.Build
import android.view.View
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.renderer.FormHtmlRenderer
import com.example.domain.model.FormSchema
import com.example.domain.model.FormTemplateType
import com.example.domain.model.QuestionType
import com.example.ui.components.FormStudioTopBar
import com.example.ui.components.NoticeBanner

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PreviewScreen(
    schema: FormSchema,
    onSwitchTemplate: (FormTemplateType) -> Unit,
    onOpenPublish: () -> Unit,
    onBack: () -> Unit
) {
    val html = remember(schema) { FormHtmlRenderer.renderPreviewHtml(schema, isPreviewMode = true) }
    var rendererCrashed by remember { mutableStateOf(false) }
    var webViewSessionKey by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        FormStudioTopBar(
            title = "معاينة تفاعلية",
            onBack = onBack,
            actions = {
                if (rendererCrashed) {
                    IconButton(
                        onClick = {
                            rendererCrashed = false
                            webViewSessionKey++
                        },
                        modifier = Modifier.testTag("preview_retry_webview_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "إعادة تحميل WebView")
                    }
                }
                IconButton(
                    onClick = onOpenPublish,
                    modifier = Modifier.testTag("preview_publish_button")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = "نشر النموذج")
                }
            }
        )

        // Instant template switcher bar
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(FormTemplateType.entries) { tpl ->
                    FilterChip(
                        selected = schema.theme.template == tpl,
                        onClick = { onSwitchTemplate(tpl) },
                        label = { Text(tpl.labelEn) },
                        modifier = Modifier.testTag("preview_chip_${tpl.name.lowercase()}")
                    )
                }
            }
        }

        if (rendererCrashed) {
            NativePreviewFallback(
                schema = schema,
                onRetryWebView = {
                    rendererCrashed = false
                    webViewSessionKey++
                },
                modifier = Modifier.fillMaxSize().weight(1f)
            )
        } else {
            // Sandboxed WebView with render-process crash protection & proper lifecycle cleanup
            key(webViewSessionKey) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    // Keep sandboxed preview locked to its local document
                                    return true
                                }

                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        view?.destroy()
                                    }
                                    rendererCrashed = true
                                    return true
                                }
                            }
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = false
                                allowFileAccess = false
                                allowContentAccess = false
                                @Suppress("DEPRECATION")
                                allowFileAccessFromFileURLs = false
                                @Suppress("DEPRECATION")
                                allowUniversalAccessFromFileURLs = false
                                cacheMode = WebSettings.LOAD_NO_CACHE
                                loadWithOverviewMode = true
                                useWideViewPort = true
                            }
                        }
                    },
                    update = { webView ->
                        if (webView.tag != html) {
                            webView.tag = html
                            webView.loadDataWithBaseURL(
                                "https://formstudio.local/",
                                html,
                                "text/html",
                                "UTF-8",
                                null
                            )
                        }
                    },
                    onRelease = { webView ->
                        runCatching {
                            webView.stopLoading()
                            webView.loadUrl("about:blank")
                            webView.clearHistory()
                            webView.removeAllViews()
                            webView.destroy()
                        }
                    },
                    modifier = Modifier.fillMaxSize().weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NativePreviewFallback(
    schema: FormSchema,
    onRetryWebView: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NoticeBanner(
                text = "تم التحويل تلقائيًا إلى المعاينة المحلية المدمجة بسبب إعادة تشغيل محرّك WebView على هذا الجهاز.",
                isWarning = true
            )
        }
        item {
            OutlinedButton(
                onClick = onRetryWebView,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("إعادة محاولة معاينة WebView")
            }
        }
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(schema.title, style = MaterialTheme.typography.headlineMedium)
                    if (schema.description.isNotBlank()) {
                        Text(schema.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        items(schema.questions, key = { it.id }) { q ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (q.type == QuestionType.SECTION) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = q.title + if (q.required) " *" else "",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (q.description.isNotBlank()) {
                        Text(q.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    when (q.type) {
                        QuestionType.SHORT_ANSWER, QuestionType.PARAGRAPH, QuestionType.NUMBER, QuestionType.DATE_TIME -> {
                            OutlinedTextField(
                                value = "",
                                onValueChange = {},
                                enabled = false,
                                placeholder = { Text(q.placeholder.ifBlank { q.type.labelAr }) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        QuestionType.MULTIPLE_CHOICE, QuestionType.CHECKBOXES, QuestionType.DROPDOWN -> {
                            q.options.forEach { opt ->
                                Text("• ${opt.label}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        QuestionType.LINEAR_SCALE -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                (q.scaleMin..q.scaleMax).forEach { v ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Text("$v", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                    }
                                }
                            }
                        }
                        QuestionType.FILE_UPLOAD -> {
                            Text(
                                "الحد الأقصى: ${q.filePolicy.maxFiles} ملفات (${q.filePolicy.maxFileSizeMb} MB)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        QuestionType.SECTION -> Unit
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(4.dp))
            Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                Text(schema.submitButtonText.ifBlank { "إرسال الإجابة" })
            }
        }
    }
}
