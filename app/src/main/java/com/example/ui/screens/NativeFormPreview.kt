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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.renderer.FormHtmlRenderer
import com.example.domain.model.FormFlowMode
import com.example.domain.model.FormFontChoice
import com.example.domain.model.FormQuestion
import com.example.domain.model.FormSchema
import com.example.domain.model.LayoutDirectionMode
import com.example.domain.model.QuestionType
import com.example.domain.model.TextFormatType
import com.example.domain.model.ThemeCatalog
import com.example.domain.model.ThemeContrastGuard
import com.example.domain.model.ThemeEffectType
import com.example.ui.components.ThemeSceneArtwork
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.IbmPlexArabicFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.UUID

/**
 * Interactive 100% native Jetpack Compose form preview renderer supporting all 50 themes
 * from [ThemeCatalog], separated [FormFlowMode], ThemeSceneArtwork headers, WCAG contrast,
 * client-side validation, and dry-run receipts — zero WebView renderer crash risk.
 */
@Composable
fun NativeInteractiveFormPreview(
    schema: FormSchema,
    modifier: Modifier = Modifier
) {
    val theme = schema.theme
    val tokens = remember(theme) { theme.effectiveTokens() }
    val preset = remember(theme.resolvedPresetId) { ThemeCatalog.get(theme.resolvedPresetId) }

    val primary = remember(tokens.primaryHex) { parsePreviewColor(tokens.primaryHex, Color(0xFF0B4F6C)) }
    val secondary = remember(tokens.secondaryHex) { parsePreviewColor(tokens.secondaryHex, Color(0xFF0D9488)) }
    val bgColor = remember(tokens.backgroundHex) { parsePreviewColor(tokens.backgroundHex, Color(0xFFF8FAFC)) }
    val surfaceColor = remember(tokens.surfaceHex) { parsePreviewColor(tokens.surfaceHex, Color.White) }
    val inputBg = remember(tokens.inputBgHex) { parsePreviewColor(tokens.inputBgHex, surfaceColor) }
    val textColor = remember(tokens.textHex) { parsePreviewColor(tokens.textHex, Color(0xFF0F172A)) }
    val mutedColor = remember(tokens.mutedTextHex) { parsePreviewColor(tokens.mutedTextHex, Color(0xFF475569)) }
    val borderColor = remember(tokens.borderHex) { parsePreviewColor(tokens.borderHex, Color(0xFFCBD5E1)) }
    val errorColor = remember(tokens.errorHex) { parsePreviewColor(tokens.errorHex, Color(0xFFDC2626)) }
    val successColor = remember(tokens.successHex) { parsePreviewColor(tokens.successHex, Color(0xFF059669)) }
    val onPrimary = remember(tokens.primaryHex) {
        parsePreviewColor(ThemeContrastGuard.bestForegroundFor(tokens.primaryHex), Color.White)
    }

    val radius = tokens.cornerRadiusDp.coerceIn(0, 28).dp
    val spacing = tokens.fieldSpacingDp.coerceIn(8, 28).dp
    val isRtl = schema.direction == LayoutDirectionMode.RTL
    val isStepMode = theme.resolvedFlowMode == FormFlowMode.STEP_BY_STEP
    val fontFamily = when (tokens.fontChoice) {
        FormFontChoice.CAIRO -> CairoFontFamily
        FormFontChoice.MONO -> JetBrainsMonoFontFamily
        else -> IbmPlexArabicFontFamily
    }

    val textAnswers = remember(schema.formId) { mutableStateMapOf<String, String>() }
    val multiAnswers = remember(schema.formId) { mutableStateMapOf<String, Set<String>>() }
    val errors = remember(schema.formId) { mutableStateMapOf<String, String>() }
    var currentStep by remember(schema.formId, isStepMode) { mutableIntStateOf(0) }
    var receiptId by remember(schema.formId) { mutableStateOf<String?>(null) }

    val pageBgModifier = Modifier
        .background(
            when (tokens.effect) {
                ThemeEffectType.GRADIENT, ThemeEffectType.PARALLAX, ThemeEffectType.WEBGL ->
                    Brush.linearGradient(listOf(bgColor, primary.copy(alpha = 0.25f), secondary.copy(alpha = 0.25f)))
                ThemeEffectType.CSS_BLUR ->
                    Brush.linearGradient(listOf(primary.copy(alpha = 0.16f), bgColor, secondary.copy(alpha = 0.16f)))
                else -> Brush.linearGradient(listOf(bgColor, bgColor))
            }
        )
        .drawBehind {
            if (tokens.effect == ThemeEffectType.GRID_PATTERN) {
                val step = 28.dp.toPx()
                val lineCol = primary.copy(alpha = if (tokens.isDark) 0.10f else 0.08f)
                var x = 0f
                while (x < size.width) {
                    drawLine(lineCol, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(lineCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            } else if (tokens.effect == ThemeEffectType.SCANLINE) {
                val step = 6.dp.toPx()
                val lineCol = primary.copy(alpha = 0.04f)
                var y = 0f
                while (y < size.height) {
                    drawLine(lineCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }
        }

    val cardBg = if (tokens.effect == ThemeEffectType.CSS_BLUR) surfaceColor.copy(alpha = 0.90f) else surfaceColor
    val cardBorder = BorderStroke(tokens.borderWidthDp.dp, borderColor)
    val cardElevation = when (tokens.effect) {
        ThemeEffectType.HARD_SHADOW, ThemeEffectType.NONE -> 0.dp
        ThemeEffectType.SOFT_BEVEL -> 6.dp
        else -> 3.dp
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
                    if (!q.validation.allowDecimal && n % 1.0 != 0.0) return if (isRtl) "أدخل عددًا صحيحًا فقط." else "Integers only."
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
            modifier = modifier.fillMaxSize().then(pageBgModifier),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            item {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFEF3C7),
                    border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isRtl) {
                            "معاينة سريعة (${preset.nameAr} • v${FormHtmlRenderer.ENGINE_VERSION} • Manifest v${FormHtmlRenderer.MANIFEST_VERSION}) — لا يُرسل أي رد فعلي"
                        } else {
                            "Quick Preview (${preset.nameEn} • v${FormHtmlRenderer.ENGINE_VERSION} • Manifest v${FormHtmlRenderer.MANIFEST_VERSION}) — Dry run"
                        },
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
                        border = BorderStroke(1.5.dp, successColor.copy(alpha = 0.45f)),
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
                                    .background(successColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = successColor, modifier = Modifier.size(36.dp))
                            }
                            Text(
                                text = schema.successMessage.ifBlank { if (isRtl) "تم تسجيل الإجابة!" else "Response recorded!" },
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = fontFamily,
                                color = textColor,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = (if (isRtl) "رقم الإيصال التجريبي: " else "Preview Receipt: ") + receiptId,
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedColor
                            )
                            OutlinedButton(
                                onClick = { resetPreview() },
                                shape = RoundedCornerShape(radius),
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier.testTag("preview_reset_button")
                            ) {
                                Text(if (isRtl) "إرسال رد تجريبي آخر" else "Submit another preview", color = textColor)
                            }
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(radius),
                        color = cardBg,
                        border = cardBorder,
                        shadowElevation = cardElevation,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            ThemeSceneArtwork(
                                preset = preset,
                                modifier = Modifier.fillMaxWidth().height(92.dp)
                            )
                            Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(primary))
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = schema.title,
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontFamily = fontFamily,
                                    color = textColor
                                )
                                if (schema.description.isNotBlank()) {
                                    Text(
                                        text = schema.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = fontFamily,
                                        color = mutedColor
                                    )
                                }
                                if (isStepMode && schema.questions.isNotEmpty()) {
                                    val progress = ((currentStep + 1).toFloat() / schema.questions.size.toFloat()).coerceIn(0f, 1f)
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = primary,
                                        trackColor = borderColor.copy(alpha = 0.45f),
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
                        fontFamily = fontFamily,
                        primary = primary,
                        onPrimary = onPrimary,
                        textColor = textColor,
                        mutedColor = mutedColor,
                        cardBg = cardBg,
                        inputBg = inputBg,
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

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isStepMode && currentStep > 0) {
                            OutlinedButton(
                                onClick = { currentStep-- },
                                shape = RoundedCornerShape(radius),
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier.height(50.dp)
                            ) {
                                Text(if (isRtl) "السابق" else "Back", color = textColor)
                            }
                        }

                        if (isStepMode && currentStep < schema.questions.lastIndex) {
                            Button(
                                onClick = {
                                    val q = schema.questions[currentStep]
                                    val err = validateQuestion(q)
                                    if (err != null) errors[q.id] = err else {
                                        errors.remove(q.id)
                                        currentStep++
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = onPrimary),
                                shape = RoundedCornerShape(radius),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("preview_next_button")
                            ) {
                                Text(if (isRtl) "التالي" else "Next", fontFamily = fontFamily)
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
                                colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = onPrimary),
                                shape = RoundedCornerShape(radius),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("preview_submit_button")
                            ) {
                                Text(schema.submitButtonText.ifBlank { if (isRtl) "إرسال الإجابة" else "Submit" }, fontFamily = fontFamily)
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
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    primary: Color,
    onPrimary: Color,
    textColor: Color,
    mutedColor: Color,
    cardBg: Color,
    inputBg: Color,
    borderColor: Color,
    errorColor: Color,
    cardBorder: BorderStroke,
    cardElevation: Dp,
    radius: Dp,
    value: String,
    selectedSet: Set<String>,
    errorMessage: String?,
    onValueChange: (String) -> Unit,
    onToggleMulti: (String) -> Unit
) {
    if (question.type == QuestionType.SECTION) {
        Surface(
            shape = RoundedCornerShape(radius),
            color = primary.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.width(4.dp).height(34.dp).background(primary, CircleShape))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(question.title, style = MaterialTheme.typography.titleMedium, fontFamily = fontFamily, color = textColor)
                    if (question.description.isNotBlank()) {
                        Text(question.description, style = MaterialTheme.typography.bodySmall, color = mutedColor)
                    }
                }
            }
        }
        return
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = textColor,
        unfocusedTextColor = textColor,
        focusedContainerColor = inputBg,
        unfocusedContainerColor = inputBg,
        focusedBorderColor = primary,
        unfocusedBorderColor = borderColor,
        focusedPlaceholderColor = mutedColor.copy(alpha = 0.7f),
        unfocusedPlaceholderColor = mutedColor.copy(alpha = 0.7f)
    )

    Surface(
        shape = RoundedCornerShape(radius),
        color = cardBg,
        border = if (errorMessage != null) BorderStroke(1.8.dp, errorColor) else cardBorder,
        shadowElevation = cardElevation,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = (if (showIndex) "$displayIndex. " else "") + question.title + if (question.required) " *" else "",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                fontFamily = fontFamily,
                color = textColor
            )
            if (question.description.isNotBlank()) {
                Text(question.description, style = MaterialTheme.typography.bodySmall, color = mutedColor)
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
                        colors = fieldColors,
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
                        shape = RoundedCornerShape((radius - 4.dp).coerceAtLeast(2.dp)),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                QuestionType.PARAGRAPH -> {
                    OutlinedTextField(
                        value = value,
                        onValueChange = onValueChange,
                        colors = fieldColors,
                        placeholder = { Text(question.placeholder.ifBlank { if (isRtl) "اكتب إجابتك التفصيلية..." else "Long answer..." }) },
                        minLines = 3,
                        shape = RoundedCornerShape((radius - 4.dp).coerceAtLeast(2.dp)),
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
                                .clip(RoundedCornerShape((radius - 4.dp).coerceAtLeast(2.dp)))
                                .background(inputBg)
                                .border(1.dp, if (value == opt) primary else borderColor, RoundedCornerShape((radius - 4.dp).coerceAtLeast(2.dp)))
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
                                .clip(RoundedCornerShape((radius - 4.dp).coerceAtLeast(2.dp)))
                                .background(inputBg)
                                .border(1.dp, if (checked) primary else borderColor, RoundedCornerShape((radius - 4.dp).coerceAtLeast(2.dp)))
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
                            shape = RoundedCornerShape((radius - 4.dp).coerceAtLeast(2.dp)),
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text(
                                text = value.ifBlank { if (isRtl) "اختر إجابة..." else "Choose..." },
                                color = textColor,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = textColor)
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (v in question.scaleMin..question.scaleMax) {
                            val selected = value == v.toString()
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) primary else inputBg,
                                border = BorderStroke(1.dp, if (selected) primary else borderColor),
                                onClick = { onValueChange(v.toString()) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("$v", color = if (selected) onPrimary else textColor, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (question.scaleMinLabel.isNotBlank() || question.scaleMaxLabel.isNotBlank()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(question.scaleMinLabel, style = MaterialTheme.typography.labelSmall, color = mutedColor)
                            Text(question.scaleMaxLabel, style = MaterialTheme.typography.labelSmall, color = mutedColor)
                        }
                    }
                }
                QuestionType.FILE_UPLOAD -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = inputBg,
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
                                color = mutedColor,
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
