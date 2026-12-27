package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.model.FormQuestion
import com.example.domain.model.FormSchema
import com.example.domain.model.FormTemplateType
import com.example.domain.model.LayoutDirectionMode
import com.example.domain.model.QuestionType
import com.example.domain.model.TextFormatType
import java.util.UUID

/**
 * Fully interactive, 100% native Jetpack Compose form preview renderer.
 * Mirrors all 5 FormStudio templates (Minimal, Glass, Gradient, Step-by-Step, Editorial),
 * RTL/LTR layout direction, client-side validation, and dry-run submission — with zero
 * Chromium WebView renderer process overhead or crash risk.
 */
@Composable
fun NativeInteractiveFormPreview(
    schema: FormSchema,
    modifier: Modifier = Modifier
) {
    val theme = schema.theme
    val primary = remember(theme.primaryColorHex) { parsePreviewColor(theme.primaryColorHex, Color(0xFF0B4F6C)) }
    val secondary = remember(theme.secondaryColorHex) { parsePreviewColor(theme.secondaryColorHex, Color(0xFF0D9488)) }
    val bgColor = remember(theme.backgroundColorHex) { parsePreviewColor(theme.backgroundColorHex, Color(0xFFF6F9FB)) }
    val surfaceColor = remember(theme.surfaceColorHex) { parsePreviewColor(theme.surfaceColorHex, Color.White) }
    val textColor = remember(theme.textColorHex) { parsePreviewColor(theme.textColorHex, Color(0xFF0F172A)) }
    val borderColor = remember(theme.borderColorHex) { parsePreviewColor(theme.borderColorHex, Color(0xFFCBD8E0)) }
    val errorColor = remember(theme.errorColorHex) { parsePreviewColor(theme.errorColorHex, Color(0xFFDC2626)) }
    val successColor = remember(theme.successColorHex) { parsePreviewColor(theme.successColorHex, Color(0xFF059669)) }
    val radius = theme.cornerRadiusDp.coerceIn(0, 28).dp
    val spacing = theme.fieldSpacingDp.coerceIn(8, 28).dp
    val isRtl = schema.direction == LayoutDirectionMode.RTL
    val isStepMode = theme.template == FormTemplateType.STEP_BY_STEP

    val textAnswers = remember(schema.formId) { mutableStateMapOf<String, String>() }
    val multiAnswers = remember(schema.formId) { mutableStateMapOf<String, Set<String>>() }
    val errors = remember(schema.formId) { mutableStateMapOf<String, String>() }
    var currentStep by remember(schema.formId, isStepMode) { mutableIntStateOf(0) }
    var receiptId by remember(schema.formId) { mutableStateOf<String?>(null) }

    val pageBackground: @Composable () -> Modifier = {
        when (theme.template) {
            FormTemplateType.GRADIENT -> Modifier.background(Brush.linearGradient(listOf(primary, secondary)))
            FormTemplateType.GLASS -> Modifier.background(
                Brush.linearGradient(listOf(primary.copy(alpha = 0.14f), bgColor, secondary.copy(alpha = 0.14f)))
            )
            FormTemplateType.STEP_BY_STEP -> Modifier.background(
                Brush.verticalGradient(listOf(primary.copy(alpha = 0.08f), bgColor))
            )
            else -> Modifier.background(bgColor)
        }
    }

    val cardBg = when (theme.template) {
        FormTemplateType.GLASS -> surfaceColor.copy(alpha = 0.92f)
        else -> surfaceColor
    }
    val cardBorder = when (theme.template) {
        FormTemplateType.GRADIENT -> null
        FormTemplateType.GLASS -> BorderStroke(1.2.dp, Color.White.copy(alpha = 0.9f))
        FormTemplateType.EDITORIAL -> BorderStroke(1.dp, borderColor.copy(alpha = 0.6f))
        else -> BorderStroke(1.dp, borderColor)
    }
    val cardElevation = when (theme.template) {
        FormTemplateType.GRADIENT -> 8.dp
        FormTemplateType.GLASS -> 4.dp
        FormTemplateType.STEP_BY_STEP -> 3.dp
        FormTemplateType.EDITORIAL -> 0.dp
        FormTemplateType.MINIMAL -> 1.dp
    }

    fun validateQuestion(q: FormQuestion): String? {
        if (q.type == QuestionType.SECTION || q.type == QuestionType.FILE_UPLOAD) return null
        val txt = textAnswers[q.id].orEmpty().trim()
        val chosen = multiAnswers[q.id].orEmpty()

        return when (q.type) {
            QuestionType.SHORT_ANSWER -> {
                if (q.required && txt.isEmpty()) return if (isRtl) "هذا الحقل مطلوب." else "This field is required."
                if (txt.isNotEmpty() && q.validation.textFormat == TextFormatType.EMAIL &&
                    !Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(txt)
                ) return if (isRtl) "أدخل بريدًا إلكترونيًا صحيحًا." else "Enter a valid email."
                if (txt.isNotEmpty() && q.validation.textFormat == TextFormatType.URL &&
                    !txt.startsWith("https://") && !txt.startsWith("http://")
                ) return if (isRtl) "أدخل رابطًا يبدأ بـ https://" else "Enter a valid URL."
                val minL = q.validation.minLength
                if (txt.isNotEmpty() && minL != null && txt.length < minL) {
                    return if (isRtl) "الحد الأدنى للطول هو $minL أحرف." else "Minimum length is $minL."
                }
                null
            }
            QuestionType.PARAGRAPH, QuestionType.DROPDOWN, QuestionType.DATE_TIME, QuestionType.LINEAR_SCALE, QuestionType.MULTIPLE_CHOICE -> {
                if (q.required && txt.isEmpty()) if (isRtl) "هذا الحقل مطلوب." else "This field is required." else null
            }
            QuestionType.NUMBER -> {
                if (q.required && txt.isEmpty()) return if (isRtl) "هذا الحقل مطلوب." else "This field is required."
                if (txt.isNotEmpty()) {
                    val n = txt.toDoubleOrNull() ?: return if (isRtl) "أدخل رقمًا صحيحًا." else "Enter a valid number."
                    val minN = q.validation.minNumber
                    val maxN = q.validation.maxNumber
                    if (minN != null && n < minN) return if (isRtl) "الحد الأدنى هو $minN" else "Minimum is $minN"
                    if (maxN != null && n > maxN) return if (isRtl) "الحد الأقصى هو $maxN" else "Maximum is $maxN"
                }
                null
            }
            QuestionType.CHECKBOXES -> {
                if (q.required && chosen.isEmpty()) return if (isRtl) "يرجى اختيار خيار واحد على الأقل." else "Select at least one option."
                val minC = q.validation.minChoices
                val maxC = q.validation.maxChoices
                if (minC != null && chosen.size < minC) return if (isRtl) "اختر على الأقل $minC" else "Select at least $minC"
                if (maxC != null && chosen.size > maxC) return if (isRtl) "الحد الأقصى للاختيارات هو $maxC" else "Select at most $maxC"
                null
            }
            else -> null
        }
    }

    fun resetPreview() {
        textAnswers.clear()
        multiAnswers.clear()
        errors.clear()
        currentStep = 0
        receiptId = null
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        LazyColumn(
            modifier = modifier.fillMaxSize().then(pageBackground()),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            // Dry-run notice pill
            item {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFEF3C7),
                    border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isRtl) "معاينة تفاعلية محلية — لا يتم إرسال بيانات حقيقية" else "Local interactive preview — no real data submitted",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF92400E),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            if (receiptId != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(radius),
                        color = cardBg,
                        border = BorderStroke(1.dp, successColor.copy(alpha = 0.3f)),
                        shadowElevation = cardElevation,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(successColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = successColor, modifier = Modifier.size(36.dp))
                            }
                            Text(
                                text = schema.successMessage.ifBlank { if (isRtl) "تم تسجيل الإجابة!" else "Response recorded!" },
                                style = MaterialTheme.typography.headlineMedium,
                                color = textColor,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = (if (isRtl) "رقم الإيصال التجريبي: " else "Preview Receipt: ") + receiptId,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF64748B)
                            )
                            OutlinedButton(
                                onClick = { resetPreview() },
                                shape = RoundedCornerShape(radius),
                                modifier = Modifier.testTag("preview_reset_button")
                            ) {
                                Text(if (isRtl) "إرسال رد تجريبي آخر" else "Submit another preview")
                            }
                        }
                    }
                }
            } else {
                // Hero header card
                item {
                    Surface(
                        shape = RoundedCornerShape(radius),
                        color = cardBg,
                        border = cardBorder,
                        shadowElevation = cardElevation,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Box(modifier = Modifier.fillMaxWidth().height(5.dp).background(primary))
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = schema.title,
                                    style = if (theme.template == FormTemplateType.EDITORIAL) {
                                        MaterialTheme.typography.displaySmall
                                    } else {
                                        MaterialTheme.typography.headlineLarge
                                    },
                                    color = textColor
                                )
                                if (schema.description.isNotBlank()) {
                                    Text(
                                        text = schema.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFF475569)
                                    )
                                }
                                if (isStepMode && schema.questions.isNotEmpty()) {
                                    val progress = ((currentStep + 1).toFloat() / schema.questions.size.toFloat()).coerceIn(0f, 1f)
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = primary,
                                        trackColor = borderColor.copy(alpha = 0.5f),
                                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape)
                                    )
                                    Text(
                                        text = if (isRtl) "الخطوة ${currentStep + 1} من ${schema.questions.size}" else "Step ${currentStep + 1} of ${schema.questions.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Visible questions (single step or full list)
                val visibleItems = if (isStepMode && schema.questions.isNotEmpty()) {
                    listOf(schema.questions[currentStep.coerceIn(0, schema.questions.lastIndex)])
                } else {
                    schema.questions
                }

                itemsIndexed(visibleItems, key = { _, q -> q.id }) { idx, q ->
                    PreviewQuestionCard(
                        question = q,
                        displayIndex = if (isStepMode) currentStep + 1 else idx + 1,
                        showIndex = isStepMode,
                        isRtl = isRtl,
                        primary = primary,
                        textColor = textColor,
                        cardBg = cardBg,
                        borderColor = borderColor,
                        errorColor = errorColor,
                        cardBorder = cardBorder,
                        cardElevation = cardElevation,
                        radius = radius,
                        value = textAnswers[q.id].orEmpty(),
                        selectedSet = multiAnswers[q.id].orEmpty(),
                        errorMessage = errors[q.id],
                        onValueChange = { v ->
                            textAnswers[q.id] = v
                            errors.remove(q.id)
                        },
                        onToggleMulti = { opt ->
                            val curr = multiAnswers[q.id].orEmpty().toMutableSet()
                            if (opt in curr) curr.remove(opt) else curr.add(opt)
                            multiAnswers[q.id] = curr
                            errors.remove(q.id)
                        }
                    )
                }

                // Navigation / Submit bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isStepMode && currentStep > 0) {
                            OutlinedButton(
                                onClick = { currentStep-- },
                                shape = RoundedCornerShape(radius),
                                modifier = Modifier.height(50.dp)
                            ) {
                                Text(if (isRtl) "السابق" else "Back")
                            }
                        }

                        if (isStepMode && currentStep < schema.questions.lastIndex) {
                            Button(
                                onClick = {
                                    val q = schema.questions[currentStep]
                                    val err = validateQuestion(q)
                                    if (err != null) {
                                        errors[q.id] = err
                                    } else {
                                        errors.remove(q.id)
                                        currentStep++
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = primary),
                                shape = RoundedCornerShape(radius),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("preview_next_button")
                            ) {
                                Text(if (isRtl) "التالي" else "Next", color = Color.White)
                            }
                        } else {
                            Button(
                                onClick = {
                                    errors.clear()
                                    var firstErrIdx = -1
                                    schema.questions.forEachIndexed { i, q ->
                                        val err = validateQuestion(q)
                                        if (err != null) {
                                            errors[q.id] = err
                                            if (firstErrIdx == -1) firstErrIdx = i
                                        }
                                    }
                                    if (firstErrIdx >= 0) {
                                        if (isStepMode) currentStep = firstErrIdx
                                    } else {
                                        receiptId = "PREVIEW-${UUID.randomUUID().toString().take(6).uppercase()}"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = primary),
                                shape = RoundedCornerShape(radius),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("preview_submit_button")
                            ) {
                                Text(schema.submitButtonText.ifBlank { if (isRtl) "إرسال الإجابة" else "Submit" }, color = Color.White)
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun PreviewQuestionCard(
    question: FormQuestion,
    displayIndex: Int,
    showIndex: Boolean,
    isRtl: Boolean,
    primary: Color,
    textColor: Color,
    cardBg: Color,
    borderColor: Color,
    errorColor: Color,
    cardBorder: BorderStroke?,
    cardElevation: androidx.compose.ui.unit.Dp,
    radius: androidx.compose.ui.unit.Dp,
    value: String,
    selectedSet: Set<String>,
    errorMessage: String?,
    onValueChange: (String) -> Unit,
    onToggleMulti: (String) -> Unit
) {
    if (question.type == QuestionType.SECTION) {
        Surface(
            shape = RoundedCornerShape(radius),
            color = primary.copy(alpha = 0.10f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.width(4.dp).height(34.dp).background(primary, CircleShape))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(question.title, style = MaterialTheme.typography.titleMedium, color = textColor)
                    if (question.description.isNotBlank()) {
                        Text(question.description, style = MaterialTheme.typography.bodySmall, color = Color(0xFF475569))
                    }
                }
            }
        }
        return
    }

    Surface(
        shape = RoundedCornerShape(radius),
        color = cardBg,
        border = if (errorMessage != null) BorderStroke(1.5.dp, errorColor) else cardBorder,
        shadowElevation = cardElevation,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = (if (showIndex) "$displayIndex. " else "") + question.title + if (question.required) " *" else "",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = textColor
            )
            if (question.description.isNotBlank()) {
                Text(question.description, style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
            }
            if (!question.importWarning.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFEF3C7)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = Color(0xFF92400E), modifier = Modifier.size(15.dp))
                        Text(question.importWarning, style = MaterialTheme.typography.labelSmall, color = Color(0xFF92400E))
                    }
                }
            }

            when (question.type) {
                QuestionType.SHORT_ANSWER, QuestionType.NUMBER, QuestionType.DATE_TIME -> {
                    OutlinedTextField(
                        value = value,
                        onValueChange = onValueChange,
                        placeholder = {
                            Text(
                                question.placeholder.ifBlank {
                                    when (question.type) {
                                        QuestionType.DATE_TIME -> question.dateTimeMode.labelAr
                                        QuestionType.NUMBER -> "0"
                                        else -> if (isRtl) "اكتب إجابتك هنا..." else "Your answer..."
                                    }
                                }
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape((radius - 4.dp).coerceAtLeast(4.dp)),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                QuestionType.PARAGRAPH -> {
                    OutlinedTextField(
                        value = value,
                        onValueChange = onValueChange,
                        placeholder = { Text(question.placeholder.ifBlank { if (isRtl) "اكتب إجابتك التفصيلية..." else "Long answer..." }) },
                        minLines = 3,
                        shape = RoundedCornerShape((radius - 4.dp).coerceAtLeast(4.dp)),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                QuestionType.MULTIPLE_CHOICE -> {
                    val allOpts = question.options.map { it.label } +
                        if (question.allowOtherOption) listOf(if (isRtl) "أخرى..." else "Other...") else emptyList()
                    allOpts.forEach { opt ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, if (value == opt) primary else borderColor, RoundedCornerShape(10.dp))
                                .clickable { onValueChange(opt) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            RadioButton(selected = value == opt, onClick = { onValueChange(opt) })
                            Text(opt, style = MaterialTheme.typography.bodyMedium, color = textColor)
                        }
                    }
                }
                QuestionType.CHECKBOXES -> {
                    val allOpts = question.options.map { it.label } +
                        if (question.allowOtherOption) listOf(if (isRtl) "أخرى..." else "Other...") else emptyList()
                    allOpts.forEach { opt ->
                        val checked = opt in selectedSet
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, if (checked) primary else borderColor, RoundedCornerShape(10.dp))
                                .clickable { onToggleMulti(opt) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Checkbox(checked = checked, onCheckedChange = { onToggleMulti(opt) })
                            Text(opt, style = MaterialTheme.typography.bodyMedium, color = textColor)
                        }
                    }
                }
                QuestionType.DROPDOWN -> {
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(
                            onClick = { expanded = true },
                            shape = RoundedCornerShape((radius - 4.dp).coerceAtLeast(4.dp)),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text(
                                text = value.ifBlank { if (isRtl) "اختر إجابة..." else "Choose..." },
                                color = textColor,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            question.options.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt.label) },
                                    onClick = {
                                        onValueChange(opt.label)
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                QuestionType.LINEAR_SCALE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (v in question.scaleMin..question.scaleMax) {
                            val selected = value == v.toString()
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) primary else Color.White,
                                border = BorderStroke(1.dp, if (selected) primary else borderColor),
                                onClick = { onValueChange(v.toString()) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$v",
                                        color = if (selected) Color.White else textColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    if (question.scaleMinLabel.isNotBlank() || question.scaleMaxLabel.isNotBlank()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(question.scaleMinLabel, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                            Text(question.scaleMaxLabel, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                        }
                    }
                }
                QuestionType.FILE_UPLOAD -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null, tint = primary)
                            Text(
                                text = if (isRtl) "حقل رفع ملفات إلى Google Drive الخاص بالمشروع" else "Uploads to dedicated FormStudio Drive folder",
                                style = MaterialTheme.typography.bodySmall,
                                color = textColor,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Max ${question.filePolicy.maxFiles} • ${question.filePolicy.maxFileSizeMb} MB • ${question.filePolicy.allowedExtensions.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                QuestionType.SECTION -> Unit
            }

            AnimatedVisibility(visible = errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = errorColor
                )
            }
        }
    }
}

private fun parsePreviewColor(hex: String, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
