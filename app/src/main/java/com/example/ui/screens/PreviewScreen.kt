package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            val html = com.example.core.util.ExportSanitizer.clean(FormHtmlRenderer.renderPreviewHtml(schema, isPreviewMode = true))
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

        // Responsive viewport bar + FlowMode toggle + 50-theme quick switcher
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Column {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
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
                            selected = schema.theme.resolvedPresetId == preset.id,
                            onClick = { onSwitchPreset(preset.id) },
                            label = { Text("${preset.number}. ${preset.nameEn}") },
                            modifier = Modifier.testTag("preview_chip_${preset.id.name.lowercase()}")
                        )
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

        // Safe native Compose interactive preview (zero Chromium WebView renderer crash risk)
        if (selectedViewportWidth == 0) {
            NativeInteractiveFormPreview(
                schema = schema,
                modifier = Modifier.fillMaxSize().weight(1f)
            )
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
                        NativeInteractiveFormPreview(
                            schema = schema,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    if (showHtmlDialog) {
        val generatedHtml = remember(schema) { FormHtmlRenderer.renderPreviewHtml(schema, isPreviewMode = true) }
        AlertDialog(
            onDismissRequest = { showHtmlDialog = false },
            title = { Text("كود HTML الموحّد (Engine v${FormHtmlRenderer.ENGINE_VERSION})", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "المعاينة داخل التطبيق تعمل بالمحرك الأصلي الآمن لتجنب انهيار Chromium WebView على بعض الأجهزة والمحاكيات. احفظ ملف HTML أو شاركه لفتحه في Chrome بكامل مؤثرات Engine v${FormHtmlRenderer.ENGINE_VERSION} المطابقة للصفحة المنشورة.",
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
                            text = generatedHtml.take(3500) + if (generatedHtml.length > 3500) "\n\n... (اضغط حفظ أو نسخ للحصول على الكود كاملًا)" else "",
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
                    TextButton(onClick = { ShareUtils.shareFile(context, "${safeFileBase}_preview.html", generatedHtml, "text/html") }) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مشاركة")
                    }
                    TextButton(onClick = { ShareUtils.copyToClipboard(context, "FormStudio HTML", generatedHtml, "تم نسخ HTML بالكامل") }) {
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
