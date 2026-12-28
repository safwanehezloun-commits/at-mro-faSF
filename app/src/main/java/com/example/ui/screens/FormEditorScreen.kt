package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ExtractionQuality
import com.example.domain.model.FormQuestion
import com.example.domain.model.FormSchema
import com.example.domain.model.QuestionType
import com.example.ui.components.FormStudioTopBar
import com.example.ui.components.JsonSchemaDialog
import com.example.ui.theme.OnAmberContainer

@Composable
fun FormEditorScreen(
    schema: FormSchema,
    schemaJsonProvider: () -> String,
    onUpdateSchema: ((FormSchema) -> FormSchema) -> Unit,
    onAddQuestion: (QuestionType) -> Unit,
    onUpsertQuestion: (FormQuestion) -> Unit,
    onDuplicateQuestion: (String) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onMoveQuestion: (String, Int) -> Unit,
    onOpenDesignStudio: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenPublish: () -> Unit,
    onBack: () -> Unit,
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    autosaveLabel: String = "محفوظ تلقائيًا",
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onConvertGridQuestion: ((String) -> Unit)? = null,
    onUpdateMeta: (group: String, (FormSchema) -> FormSchema) -> Unit = { _, tr -> onUpdateSchema(tr) },
    workflowHeader: (@Composable () -> Unit)? = null
) {
    var editingQuestion by remember { mutableStateOf<FormQuestion?>(null) }
    var showJsonDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        FormStudioTopBar(
            title = "محرر النموذج",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier.testTag("editor_undo_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "تراجع")
                }
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier.testTag("editor_redo_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "إعادة")
                }
                IconButton(
                    onClick = { showJsonDialog = true },
                    modifier = Modifier.testTag("editor_json_button")
                ) {
                    Icon(Icons.Filled.Code, contentDescription = "عرض JSON")
                }
                IconButton(
                    onClick = onOpenDesignStudio,
                    modifier = Modifier.testTag("editor_design_button")
                ) {
                    Icon(Icons.Filled.Palette, contentDescription = "استوديو التصميم")
                }
                IconButton(
                    onClick = onOpenPreview,
                    modifier = Modifier.testTag("editor_preview_button")
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = "معاينة")
                }
            }
        )

        workflowHeader?.invoke()

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Form metadata card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "بيانات النموذج الأساسية",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF059669),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = autosaveLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF059669),
                                    modifier = Modifier.testTag("editor_autosave_label")
                                )
                            }
                        }
                        OutlinedTextField(
                            value = schema.title,
                            onValueChange = { txt -> onUpdateMeta("form_title") { it.copy(title = txt) } },
                            label = { Text("عنوان النموذج") },
                            modifier = Modifier.fillMaxWidth().testTag("editor_title_input")
                        )
                        OutlinedTextField(
                            value = schema.description,
                            onValueChange = { txt -> onUpdateMeta("form_desc") { it.copy(description = txt) } },
                            label = { Text("وصف النموذج") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenDesignStudio,
                                modifier = Modifier.weight(1f).testTag("editor_quick_theme_button")
                            ) {
                                Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(com.example.domain.model.ThemeCatalog.get(schema.theme.resolvedPresetId).nameAr, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenPreview,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("معاينة")
                            }
                        }
                    }
                }
            }

            // Quick Add Block Palette (OpnForm / Form.io inspired)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("إضافة سؤال أو قسم جديد", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(QuestionType.entries) { qType ->
                            AssistChip(
                                onClick = { onAddQuestion(qType) },
                                label = { Text(qType.labelAr) },
                                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("add_q_${qType.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            item {
                Text("الأسئلة والأقسام (${schema.questions.size})", style = MaterialTheme.typography.titleLarge)
            }

            itemsIndexed(schema.questions, key = { _, q -> q.id }) { index, q ->
                val isSection = q.type == QuestionType.SECTION
                val isWarn = q.importStatus != ExtractionQuality.EXTRACTED
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = if (isSection) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isWarn) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth().clickable { editingQuestion = q }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}. ${q.type.labelAr}" + if (q.required) " • مطلوب *" else "",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row {
                                IconButton(
                                    onClick = { onMoveQuestion(q.id, -1) },
                                    enabled = index > 0
                                ) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "تحريك لأعلى", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onMoveQuestion(q.id, 1) },
                                    enabled = index < schema.questions.lastIndex
                                ) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "تحريك لأسفل", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Text(q.title, style = MaterialTheme.typography.titleMedium)
                        if (q.options.isNotEmpty()) {
                            Text(
                                text = q.options.joinToString(" • ") { it.label },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!q.importWarning.isNullOrBlank()) {
                            Text("⚠ ${q.importWarning}", style = MaterialTheme.typography.bodySmall, color = OnAmberContainer)
                        }
                        if (q.gridRows.isNotEmpty() && onConvertGridQuestion != null) {
                            OutlinedButton(
                                onClick = { onConvertGridQuestion(q.id) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("editor_convert_grid_${q.id}")
                            ) {
                                Text("تحويل الصفوف (${q.gridRows.size}) لأسئلة مستقلة")
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(onClick = { editingQuestion = q }) {
                                Icon(Icons.Filled.Edit, contentDescription = "تعديل", modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = { onDuplicateQuestion(q.id) }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = { onDeleteQuestion(q.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }

        // Bottom publish bar
        Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
            Button(
                onClick = onOpenPublish,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(50.dp)
                    .testTag("editor_publish_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Filled.CloudUpload, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("الانتقال إلى النشر والروابط")
            }
        }
    }

    editingQuestion?.let { q ->
        QuestionEditDialog(
            initial = q,
            onSave = {
                onUpsertQuestion(it)
                editingQuestion = null
            },
            onDismiss = { editingQuestion = null }
        )
    }

    if (showJsonDialog) {
        JsonSchemaDialog(
            json = schemaJsonProvider(),
            onDismiss = { showJsonDialog = false }
        )
    }
}
