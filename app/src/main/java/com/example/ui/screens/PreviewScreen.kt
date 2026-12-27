package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

    Column(modifier = Modifier.fillMaxSize()) {
        FormStudioTopBar(
            title = "معاينة تفاعلية",
            onBack = onBack,
            actions = {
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

        // Quick 30-theme switcher + FlowMode toggle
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
            }
        }

        NativeInteractiveFormPreview(
            schema = schema,
            modifier = Modifier.fillMaxSize().weight(1f)
        )
    }

    if (showHtmlDialog) {
        val generatedHtml = remember(schema) { FormHtmlRenderer.renderPreviewHtml(schema, isPreviewMode = true) }
        AlertDialog(
            onDismissRequest = { showHtmlDialog = false },
            title = { Text("كود HTML الموحّد (Engine v${FormHtmlRenderer.ENGINE_VERSION})", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "نفس المحرك المستخدم حرفيًا داخل Apps Script Index.html لضمان تطابق المعاينة مع الصفحة المنشورة.",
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
                            text = generatedHtml.take(3500) + if (generatedHtml.length > 3500) "\n\n... (اضغط نسخ للحصول على الكود كاملًا)" else "",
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
                    TextButton(onClick = { ShareUtils.shareText(context, "${schema.title}.html", generatedHtml) }) {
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
