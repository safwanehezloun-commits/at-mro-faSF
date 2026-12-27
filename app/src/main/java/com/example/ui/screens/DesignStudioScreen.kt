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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.FormFlowMode
import com.example.domain.model.FormFontChoice
import com.example.domain.model.FormLayoutPreset
import com.example.domain.model.FormSchema
import com.example.domain.model.FormThemeConfig
import com.example.domain.model.LayoutDirectionMode
import com.example.domain.model.PageWidthMode
import com.example.domain.model.ThemeCatalog
import com.example.domain.model.ThemeCategory
import com.example.domain.model.ThemeEffectType
import com.example.domain.model.ThemePreset
import com.example.ui.components.FormStudioTopBar
import com.example.ui.components.NoticeBanner

private val PRIMARY_SWATCHES = listOf("#0B4F6C", "#0D9488", "#1E3A5F", "#2563EB", "#7C3AED", "#BE123C", "#FF5C35", "#D4AF37", "#22C55E")
private val BG_SWATCHES = listOf("#F8FAFC", "#FFFFFF", "#FAF8F5", "#F0FDFA", "#EFF6FF", "#090D0B", "#0B0F1F", "#1E3229")

@Composable
fun DesignStudioScreen(
    schema: FormSchema,
    favoriteThemeIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onUpdateTheme: ((FormThemeConfig) -> FormThemeConfig) -> Unit,
    onUpdateDirection: (LayoutDirectionMode) -> Unit,
    onOpenPreview: () -> Unit,
    onBack: () -> Unit,
    workflowHeader: (@Composable () -> Unit)? = null
) {
    val theme = schema.theme
    val activePresetId = theme.resolvedPresetId
    val activePreset = remember(activePresetId) { ThemeCatalog.get(activePresetId) }
    val activeTokens = remember(theme) { theme.effectiveTokens() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") } // ALL, FAV, or ThemeCategory.name
    var showAdvanced by remember { mutableStateOf(false) }

    val filteredThemes = remember(searchQuery, selectedCategory, favoriteThemeIds) {
        ThemeCatalog.search(searchQuery).filter { preset ->
            when (selectedCategory) {
                "ALL" -> true
                "FAV" -> preset.id.name in favoriteThemeIds
                else -> preset.category.name == selectedCategory
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FormStudioTopBar(
            title = "معرض الثيمات (${ThemeCatalog.allThemes.size})",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = { onUpdateTheme { it.withPreset(activePresetId) } },
                    modifier = Modifier.testTag("design_reset_theme_btn")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "إعادة ضبط الثيم")
                }
            }
        )

        workflowHeader?.invoke()

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live active theme preview card
            item {
                val pColor = parseDesignColor(activeTokens.primaryHex, MaterialTheme.colorScheme.primary)
                val sColor = parseDesignColor(activeTokens.secondaryHex, MaterialTheme.colorScheme.secondary)
                val bgColor = parseDesignColor(activeTokens.backgroundHex, MaterialTheme.colorScheme.background)
                val sfColor = parseDesignColor(activeTokens.surfaceHex, Color.White)
                val txColor = parseDesignColor(activeTokens.textHex, Color(0xFF0F172A))
                val bdColor = parseDesignColor(activeTokens.borderHex, Color(0xFFCBD5E1))
                val r = activeTokens.cornerRadiusDp.coerceIn(0, 28).dp

                Surface(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (activeTokens.effect == ThemeEffectType.GRADIENT) {
                                    Brush.linearGradient(listOf(pColor, sColor))
                                } else {
                                    Brush.linearGradient(listOf(bgColor, bgColor))
                                }
                            )
                            .padding(16.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(r),
                            color = sfColor,
                            border = BorderStroke(activeTokens.borderWidthDp.dp, bdColor),
                            shadowElevation = if (activeTokens.effect == ThemeEffectType.HARD_SHADOW) 0.dp else 4.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${activePreset.number}. ${activePreset.nameAr} (${activePreset.nameEn})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = pColor
                                    )
                                    Text(
                                        text = theme.resolvedFlowMode.labelAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = txColor.copy(alpha = 0.72f)
                                    )
                                }
                                Text(schema.title, style = MaterialTheme.typography.titleLarge, color = txColor)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                        .clip(RoundedCornerShape((activeTokens.cornerRadiusDp - 4).coerceAtLeast(2).dp))
                                        .background(parseDesignColor(activeTokens.inputBgHex, sfColor))
                                        .border(1.dp, bdColor, RoundedCornerShape((activeTokens.cornerRadiusDp - 4).coerceAtLeast(2).dp))
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(r))
                                            .background(pColor)
                                            .padding(horizontal = 18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            schema.submitButtonText.ifBlank { "إرسال" },
                                            color = if (activeTokens.isDark) Color(0xFF090D0B) else Color.White,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    if (theme.useCustomColors) {
                                        Text(
                                            "ألوان مخصصة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = txColor.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                activeTokens.fallbackNoteAr?.let { note ->
                    Spacer(Modifier.height(6.dp))
                    NoticeBanner(text = note)
                }
            }

            // Flow mode & Layout Preset (strictly separated from theme preset)
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("نمط تدفق الأسئلة (مستقل عن الثيم)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FormFlowMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = theme.resolvedFlowMode == mode,
                                    onClick = { onUpdateTheme { it.copy(flowMode = mode) } },
                                    label = { Text(mode.labelAr) },
                                    modifier = Modifier.testTag("flow_mode_${mode.name.lowercase()}")
                                )
                            }
                        }
                        Text("تخطيط البطاقات", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(FormLayoutPreset.entries) { layout ->
                                FilterChip(
                                    selected = theme.resolvedLayoutPreset == layout,
                                    onClick = { onUpdateTheme { it.copy(layoutPreset = layout) } },
                                    label = { Text(layout.labelAr) }
                                )
                            }
                        }
                    }
                }
            }

            // Search & Category filter bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("ابحث باسم الثيم (عربي أو إنجليزي)...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().testTag("theme_search_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == "ALL",
                                onClick = { selectedCategory = "ALL" },
                                label = { Text("الكل (${ThemeCatalog.allThemes.size})") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedCategory == "FAV",
                                onClick = { selectedCategory = "FAV" },
                                label = { Text("المفضلة (${favoriteThemeIds.size})") },
                                leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        items(ThemeCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat.name,
                                onClick = { selectedCategory = cat.name },
                                label = { Text(cat.labelAr) }
                            )
                        }
                    }
                }
            }

            // 2-column visual gallery grid
            val rows = filteredThemes.chunked(2)
            if (rows.isEmpty()) {
                item {
                    NoticeBanner(text = "لا توجد ثيمات مطابقة. جرّب إزالة البحث أو تغيير التصنيف.")
                }
            } else {
                items(rows, key = { pair -> pair.joinToString("_") { it.id.name } }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { preset ->
                            ThemeGalleryMiniCard(
                                preset = preset,
                                selected = activePresetId == preset.id,
                                isFavorite = preset.id.name in favoriteThemeIds,
                                onSelect = { onUpdateTheme { it.withPreset(preset.id) } },
                                onToggleFav = { onToggleFavorite(preset.id.name) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Collapsible Advanced Customization
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAdvanced = !showAdvanced }
                                .padding(16.dp)
                                .testTag("design_advanced_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("تخصيص متقدم (الألوان والخطوط والمسافات)", style = MaterialTheme.typography.titleMedium)
                                Text("اختياري — افتراضيًا يُطبّق تصميم الثيم المختار", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(
                                if (showAdvanced) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (showAdvanced) "إخفاء" else "إظهار"
                            )
                        }

                        AnimatedVisibility(visible = showAdvanced) {
                            Column(
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("اللون الأساسي", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(PRIMARY_SWATCHES) { hex ->
                                        val isSel = activeTokens.primaryHex.equals(hex, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(parseDesignColor(hex, MaterialTheme.colorScheme.primary))
                                                .border(if (isSel) 3.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                                                .clickable { onUpdateTheme { it.copy(primaryColorHex = hex, useCustomColors = true) } },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSel) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                Text("خلفية الصفحة", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(BG_SWATCHES) { hex ->
                                        val isSel = activeTokens.backgroundHex.equals(hex, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(parseDesignColor(hex, Color.White))
                                                .border(if (isSel) 2.5.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                                .clickable { onUpdateTheme { it.copy(backgroundColorHex = hex, useCustomColors = true) } },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSel) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                Text("اتجاه الصفحة (RTL / LTR)", style = MaterialTheme.typography.labelMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LayoutDirectionMode.entries.forEach { dir ->
                                        FilterChip(
                                            selected = schema.direction == dir,
                                            onClick = { onUpdateDirection(dir) },
                                            label = { Text(dir.labelAr) }
                                        )
                                    }
                                }

                                Text("عرض الصفحة", style = MaterialTheme.typography.labelMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PageWidthMode.entries.forEach { w ->
                                        FilterChip(
                                            selected = theme.pageWidth == w,
                                            onClick = { onUpdateTheme { it.copy(pageWidth = w) } },
                                            label = { Text(w.labelAr) }
                                        )
                                    }
                                }

                                Text("نوع الخط", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(FormFontChoice.entries) { font ->
                                        FilterChip(
                                            selected = theme.fontChoice == font,
                                            onClick = { onUpdateTheme { it.copy(fontChoice = font) } },
                                            label = { Text(font.labelAr) }
                                        )
                                    }
                                }

                                Text("نصف قطر الزوايا: ${theme.cornerRadiusDp}px", style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = theme.cornerRadiusDp.toFloat(),
                                    onValueChange = { v -> onUpdateTheme { it.copy(cornerRadiusDp = v.toInt()) } },
                                    valueRange = 0f..28f
                                )

                                Text("المسافة بين الحقول: ${theme.fieldSpacingDp}px", style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = theme.fieldSpacingDp.toFloat(),
                                    onValueChange = { v -> onUpdateTheme { it.copy(fieldSpacingDp = v.toInt()) } },
                                    valueRange = 8f..32f
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("تقليل الحركة (Reduced Motion)", style = MaterialTheme.typography.bodyMedium)
                                        Text("يعطل الحركات والبارالاكس وتأثيرات التوهج", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = theme.reducedMotion || !theme.enableAnimations,
                                        onCheckedChange = { reduce -> onUpdateTheme { it.copy(reducedMotion = reduce, enableAnimations = !reduce) } }
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { onUpdateTheme { it.resetColorsOnly() } },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("إعادة الألوان")
                                    }
                                    OutlinedButton(
                                        onClick = { onUpdateTheme { it.withPreset(activePresetId) } },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("إعادة ضبط الثيم")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
            Button(
                onClick = onOpenPreview,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(50.dp)
                    .testTag("design_open_preview_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Filled.Visibility, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("معاينة فورية للنموذج")
            }
        }
    }
}

@Composable
private fun ThemeGalleryMiniCard(
    preset: ThemePreset,
    selected: Boolean,
    isFavorite: Boolean,
    onSelect: () -> Unit,
    onToggleFav: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = preset.tokens
    val primary = parseDesignColor(t.primaryHex, MaterialTheme.colorScheme.primary)
    val secondary = parseDesignColor(t.secondaryHex, MaterialTheme.colorScheme.secondary)
    val bg = parseDesignColor(t.backgroundHex, Color(0xFFF8FAFC))
    val sf = parseDesignColor(t.surfaceHex, Color.White)
    val tx = parseDesignColor(t.textHex, Color(0xFF0F172A))
    val bd = parseDesignColor(t.borderHex, Color(0xFFCBD5E1))
    val miniRadius = (t.cornerRadiusDp / 2).coerceIn(0, 12).dp

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .clickable(onClick = onSelect)
            .testTag("theme_card_${preset.id.name.lowercase()}")
    ) {
        Column {
            // Authentic miniature visual preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .background(
                        if (t.effect == ThemeEffectType.GRADIENT) Brush.linearGradient(listOf(primary, secondary))
                        else Brush.linearGradient(listOf(bg, bg))
                    )
                    .padding(10.dp)
            ) {
                if (t.effect == ThemeEffectType.HARD_SHADOW) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset(x = 3.dp, y = 3.dp)
                            .background(bd, RoundedCornerShape(miniRadius))
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(miniRadius))
                        .background(sf)
                        .border(t.borderWidthDp.coerceAtMost(2f).dp, bd, RoundedCornerShape(miniRadius))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(tx.copy(alpha = 0.85f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape((t.cornerRadiusDp / 4).coerceIn(0, 6).dp))
                            .border(0.8.dp, bd, RoundedCornerShape((t.cornerRadiusDp / 4).coerceIn(0, 6).dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(miniRadius))
                            .background(primary)
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${preset.number}. ${preset.nameAr}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = preset.nameEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleFav) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                        tint = if (isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun parseDesignColor(hex: String, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
