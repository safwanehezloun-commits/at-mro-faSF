package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.ChoiceOption
import com.example.domain.model.DateTimeMode
import com.example.domain.model.ExtractionQuality
import com.example.domain.model.FileUploadPolicy
import com.example.domain.model.FormQuestion
import com.example.domain.model.QuestionType
import com.example.domain.model.TextFormatType

@Composable
fun QuestionEditDialog(
    initial: FormQuestion,
    onSave: (FormQuestion) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var description by remember { mutableStateOf(initial.description) }
    var placeholder by remember { mutableStateOf(initial.placeholder) }
    var required by remember { mutableStateOf(initial.required) }
    var type by remember { mutableStateOf(initial.type) }
    var options by remember { mutableStateOf(initial.options) }
    var newOptionText by remember { mutableStateOf("") }
    var allowOther by remember { mutableStateOf(initial.allowOtherOption) }
    var textFormat by remember { mutableStateOf(initial.validation.textFormat) }
    var minLenText by remember { mutableStateOf(initial.validation.minLength?.toString().orEmpty()) }
    var maxLenText by remember { mutableStateOf(initial.validation.maxLength?.toString().orEmpty()) }
    var minNumText by remember { mutableStateOf(initial.validation.minNumber?.toString().orEmpty()) }
    var maxNumText by remember { mutableStateOf(initial.validation.maxNumber?.toString().orEmpty()) }
    var scaleMinText by remember { mutableStateOf(initial.scaleMin.toString()) }
    var scaleMaxText by remember { mutableStateOf(initial.scaleMax.toString()) }
    var scaleMinLabel by remember { mutableStateOf(initial.scaleMinLabel) }
    var scaleMaxLabel by remember { mutableStateOf(initial.scaleMaxLabel) }
    var dateMode by remember { mutableStateOf(initial.dateTimeMode) }
    var maxFilesText by remember { mutableStateOf(initial.filePolicy.maxFiles.toString()) }
    var maxFileMbText by remember { mutableStateOf(initial.filePolicy.maxFileSizeMb.toString()) }

    val parsedScaleMin = scaleMinText.toIntOrNull()
    val parsedScaleMax = scaleMaxText.toIntOrNull()
    val isScaleInvalid = type == QuestionType.LINEAR_SCALE && (
        parsedScaleMin == null ||
            parsedScaleMax == null ||
            parsedScaleMin !in 0..5 ||
            parsedScaleMax !in 2..10 ||
            parsedScaleMin >= parsedScaleMax
        )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تحرير العنصر", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("نوع الحقل", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(QuestionType.entries) { qType ->
                        FilterChip(
                            selected = type == qType,
                            onClick = { type = qType },
                            label = { Text(qType.labelAr) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("نص السؤال / العنوان") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("وصف مساعد (اختياري)") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (type != QuestionType.SECTION) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("سؤال مطلوب (Required)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = required, onCheckedChange = { required = it })
                    }
                }

                when (type) {
                    QuestionType.SHORT_ANSWER, QuestionType.PARAGRAPH -> {
                        OutlinedTextField(
                            value = placeholder,
                            onValueChange = { placeholder = it },
                            label = { Text("نص توضيحي داخل الحقل") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (type == QuestionType.SHORT_ANSWER) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(TextFormatType.entries) { fmt ->
                                    FilterChip(
                                        selected = textFormat == fmt,
                                        onClick = { textFormat = fmt },
                                        label = { Text(fmt.labelAr) }
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = minLenText,
                                onValueChange = { minLenText = it.filter(Char::isDigit) },
                                label = { Text("أقل طول") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = maxLenText,
                                onValueChange = { maxLenText = it.filter(Char::isDigit) },
                                label = { Text("أقصى طول") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    QuestionType.MULTIPLE_CHOICE, QuestionType.CHECKBOXES, QuestionType.DROPDOWN -> {
                        Text("الخيارات", style = MaterialTheme.typography.labelMedium)
                        options.forEach { opt ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(opt.label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                IconButton(onClick = { options = options.filterNot { it.id == opt.id } }) {
                                    Icon(Icons.Filled.Close, contentDescription = "حذف خيار", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = newOptionText,
                                onValueChange = { newOptionText = it },
                                placeholder = { Text("إضافة خيار جديد...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (newOptionText.isNotBlank()) {
                                        options = options + ChoiceOption(label = newOptionText.trim())
                                        newOptionText = ""
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "إضافة خيار")
                            }
                        }
                        if (type != QuestionType.DROPDOWN) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("السماح بخيار (أخرى)", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = allowOther, onCheckedChange = { allowOther = it })
                            }
                        }
                    }
                    QuestionType.NUMBER -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = minNumText,
                                onValueChange = { minNumText = it },
                                label = { Text("الحد الأدنى") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = maxNumText,
                                onValueChange = { maxNumText = it },
                                label = { Text("الحد الأقصى") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    QuestionType.DATE_TIME -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(DateTimeMode.entries) { m ->
                                FilterChip(selected = dateMode == m, onClick = { dateMode = m }, label = { Text(m.labelAr) })
                            }
                        }
                    }
                    QuestionType.LINEAR_SCALE -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = scaleMinText,
                                onValueChange = { scaleMinText = it.filter(Char::isDigit) },
                                label = { Text("من") },
                                isError = isScaleInvalid,
                                modifier = Modifier.weight(1f).testTag("scale_min_input")
                            )
                            OutlinedTextField(
                                value = scaleMaxText,
                                onValueChange = { scaleMaxText = it.filter(Char::isDigit) },
                                label = { Text("إلى") },
                                isError = isScaleInvalid,
                                modifier = Modifier.weight(1f).testTag("scale_max_input")
                            )
                        }
                        if (isScaleInvalid) {
                            Text(
                                text = "يجب أن تكون قيمة البداية (0..5) أصغر من قيمة النهاية (2..10).",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.testTag("scale_range_error")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = scaleMinLabel,
                                onValueChange = { scaleMinLabel = it },
                                label = { Text("تسمية البداية") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = scaleMaxLabel,
                                onValueChange = { scaleMaxLabel = it },
                                label = { Text("تسمية النهاية") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    QuestionType.FILE_UPLOAD -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = maxFilesText,
                                onValueChange = { maxFilesText = it.filter(Char::isDigit) },
                                label = { Text("عدد الملفات") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = maxFileMbText,
                                onValueChange = { maxFileMbText = it.filter(Char::isDigit) },
                                label = { Text("الحد (MB)") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = "الامتدادات المسموحة: ${FileUploadPolicy.DEFAULT_ALLOWED_EXTENSIONS.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    QuestionType.SECTION -> Unit
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isScaleInvalid,
                modifier = Modifier.testTag("question_edit_save_button"),
                onClick = {
                    val updated = initial.copy(
                        type = type,
                        title = title.trim().ifBlank { initial.title },
                        description = description.trim(),
                        placeholder = placeholder.trim(),
                        required = required,
                        options = options,
                        allowOtherOption = allowOther,
                        dateTimeMode = dateMode,
                        scaleMin = (parsedScaleMin ?: 1).coerceIn(0, 5),
                        scaleMax = (parsedScaleMax ?: 5).coerceIn(2, 10),
                        scaleMinLabel = scaleMinLabel.trim(),
                        scaleMaxLabel = scaleMaxLabel.trim(),
                        validation = initial.validation.copy(
                            textFormat = textFormat,
                            minLength = minLenText.toIntOrNull(),
                            maxLength = maxLenText.toIntOrNull(),
                            minNumber = minNumText.toDoubleOrNull(),
                            maxNumber = maxNumText.toDoubleOrNull()
                        ),
                        filePolicy = initial.filePolicy.copy(
                            maxFiles = (maxFilesText.toIntOrNull() ?: 3).coerceIn(1, 10),
                            maxFileSizeMb = (maxFileMbText.toIntOrNull() ?: 10).coerceIn(1, 25)
                        ),
                        importStatus = ExtractionQuality.EXTRACTED,
                        importWarning = null
                    )
                    onSave(updated)
                }
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
