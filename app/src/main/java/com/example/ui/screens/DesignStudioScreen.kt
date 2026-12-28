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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.domain.model.ThemeContrastGuard
import com.example.domain.model.ThemePreset
import com.example.domain.model.ThemePresetId
import com.example.domain.model.ThemeQualityTier
import com.example.ui.components.FormStudioTopBar
import com.example.ui.components.NoticeBanner
import com.example.ui.components.ThemeSceneArtwork
import java.util.Locale

private val PRIMARY_SWATCHES = listOf("#0B4F6C", "#0D9488", "#1E3A5F", "#2563EB", "#7C3AED", "#BE123C", "#FF5C35", "#D4AF37", "#22C55E")
private val BG_SWATCHES = listOf("#F8FAFC", "#FFFFFF", "#FAF8F5", "#F0FDFA", "#EFF6FF", "#090D0B", "#0B0F1F", "#1E3229")

@Composable
fun DesignStudioScreen(
    schema: FormSchema,
    favoriteThemeIds: Set<String>,
    recentThemeIds: List<String> = emptyList(),
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onToggleFavorite: (String) -> Unit,
    onSelectPreset: (ThemePresetId) -> Unit,
    onUpdateTheme: ((FormThemeConfig) -> FormThemeConfig) -> Unit,
    onUpdateDirection: (LayoutDirectionMode) -> Unit,
    onOpenPreview: () -> Unit,
    onBack: () -> Unit,
    workflowHeader: (@Composable () -> Unit)? = null
) {
    val theme = schema.theme
    val activePresetId = theme.resolvedPresetId
    var stagedPresetId by remember(schema.formId, activePresetId) { mutableStateOf<ThemePresetId?>(null) }
    val displayedPresetId = stagedPresetId ?: activePresetId
    val hasStagedPreset = stagedPresetId != null && stagedPresetId != activePresetId
    val displayedPreset = remember(displayedPresetId) { ThemeCatalog.get(displayedPresetId) }
    val displayedThemeConfig = remember(theme, stagedPresetId) {
        if (hasStagedPreset) theme.withPreset(displayedPresetId) else theme
    }
    val activeTokens = remember(displayedThemeConfig) { displayedThemeConfig.effectiveTokens() }
    val contrastReport = remember(activeTokens) {
        ThemeContrastGuard.evaluate(
            textHex = activeTokens.textHex,
            surfaceHex = activeTokens.surfaceHex,
            primaryHex = activeTokens.primaryHex,
            isDark = activeTokens.isDark
        )
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") } // ALL, FAV, RECENT, or ThemeCategory.name
    var showAdvanced by remember { mutableStateOf(false) }
    var showCompareDialog by remember { mutableStateOf(false) }
    var compareTargetId by remember {
        mutableStateOf(
            ThemeCatalog.allThemes.firstOrNull { it.id != activePresetId }?.id ?: activePresetId
        )
    }

    val filteredThemes = remember(searchQuery, selectedCategory, favoriteThemeIds, recentThemeIds) {
        val base = ThemeCatalog.search(searchQuery)
        when (selectedCategory) {
            "ALL" -> base
            "FAV" -> base.filter { it.id.name in favoriteThemeIds }
            "RECENT" -> {
                val idxMap = recentThemeIds.withIndex().associate { (i, id) -> id to i }
                base.filter { it.id.name in idxMap }.sortedBy { idxMap[it.id.name] ?: Int.MAX_VALUE }
            }
            else -> base.filter { it.category.name == selectedCategory }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FormStudioTopBar(
            title = "معرض الثيمات (${ThemeCatalog.allThemes.size})",
            onBack = onBack,
            actions = {
                IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("design_undo_btn")) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "تراجع")
                }
                IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("design_redo_btn")) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "إعادة")
                }
                IconButton(
                    onClick = { showCompareDialog = true },
                    modifier = Modifier.testTag("design_compare_btn")
                ) {
                    Icon(Icons.Filled.CompareArrows, contentDescription = "مقارنة ثيمين")
                }
                IconButton(
                    onClick = { onSelectPreset(activePresetId) },
                    modifier = Modifier.testTag("design_reset_theme_btn")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "إعادة ضبط الثيم")
                }
            }
        )

        workflowHeader?.invoke()

        if (hasStagedPreset) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "معاينة: ${displayedPreset.nameAr} (غير مطبّق بعد)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(
                        onClick = { stagedPresetId = null },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = {
                            onSelectPreset(displayedPresetId)
                            stagedPresetId = null
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("design_apply_theme_button")
                    ) {
                        Text("تطبيق الثيم")
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).testTag("design_theme_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live active theme hero card with real ThemeSceneArtwork
            item {
                val pColor = parseDesignColor(activeTokens.primaryHex, MaterialTheme.colorScheme.primary)
                val bgColor = parseDesignColor(activeTokens.backgroundHex, MaterialTheme.colorScheme.background)
                val sfColor = parseDesignColor(activeTokens.surfaceHex, Color.White)
                val txColor = parseDesignColor(activeTokens.textHex, Color(0xFF0F172A))
                val bdColor = parseDesignColor(activeTokens.borderHex, Color(0xFFCBD5E1))
                val onPColor = parseDesignColor(ThemeContrastGuard.bestForegroundFor(activeTokens.primaryHex), Color.White)
                val r = activeTokens.cornerRadiusDp.coerceIn(0, 28).dp

                Surface(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = bgColor
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.fillMaxWidth().height(104.dp)) {
                            ThemeSceneArtwork(preset = displayedPreset, modifier = Modifier.fillMaxSize())
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                            ) {
                                Text(
                                    text = "${displayedPreset.manifest.recipeId.engineTech.badgeAr} • v3",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(bottomStart = r, bottomEnd = r),
                            color = sfColor,
                            border = BorderStroke(activeTokens.borderWidthDp.dp, bdColor)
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
                                        text = "${displayedPreset.number}. ${displayedPreset.nameAr} (${displayedPreset.nameEn})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = pColor
                                    )
                                    Text(
                                        text = displayedThemeConfig.resolvedFlowMode.labelAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = txColor.copy(alpha = 0.72f)
                                    )
                                }
                                Text(
                                    text = displayedPreset.identityAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = txColor.copy(alpha = 0.78f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(schema.title, style = MaterialTheme.typography.titleLarge, color = txColor)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                        .clip(RoundedCornerShape((activeTokens.cornerRadiusDp - 4).coerceAtLeast(2).dp))
                                        .background(parseDesignColor(activeTokens.inputBgHex, sfColor))
                                        .border(1.dp, bdColor, RoundedCornerShape((activeTokens.cornerRadiusDp - 4).coerceAtLeast(2).dp))
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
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
                                                color = onPColor,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                        if (theme.useCustomColors) {
                                            Text("ألوان مخصصة", style = MaterialTheme.typography.labelSmall, color = txColor.copy(alpha = 0.7f))
                                        }
                                    }
                                    TextButton(onClick = { showCompareDialog = true }) {
                                        Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("مقارنة", style = MaterialTheme.typography.labelMedium)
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

            // Flow mode & Layout Preset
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

            // Search & Category filter bar (including Recent & Favorites)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("ابحث بالاسم أو الوصف (مثل: شفاف، فضاء، فيزياء، pixel)...") },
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
                        if (recentThemeIds.isNotEmpty()) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == "RECENT",
                                    onClick = { selectedCategory = "RECENT" },
                                    label = { Text("الأخيرة (${recentThemeIds.size})") },
                                    leadingIcon = { Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                            }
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

            // 2-column visual gallery grid with 50 distinct ThemeSceneArtwork canvases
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
                                selected = displayedPresetId == preset.id,
                                isFavorite = preset.id.name in favoriteThemeIds,
                                onSelect = { stagedPresetId = preset.id },
                                onToggleFav = { onToggleFavorite(preset.id.name) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Collapsible Advanced Customization + WCAG 2.2 Contrast Guard + Quality Tier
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
                                Text("تخصيص متقدم (الألوان والتباين والجودة)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "نسبة التباين الحالية: ${String.format(Locale.US, "%.1f", contrastReport.textOnSurfaceRatio)}:1 ${if (contrastReport.meetsAaNormalText) "✓ AA" else "⚠ منخفض"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (contrastReport.meetsAaNormalText) Color(0xFF059669) else Color(0xFFB45309)
                                )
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
                                // Live WCAG 2.2 Contrast Guard alert + 1-tap Auto-fix
                                if (contrastReport.hasWarning) {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = Color(0xFFFEF3C7),
                                        border = BorderStroke(1.dp, Color(0xFFF59E0B))
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Filled.Warning, contentDescription = null, tint = Color(0xFFB45309))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("تحذير تباين WCAG 2.2 AA", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFF78350F))
                                                Text(
                                                    "النص: ${String.format(Locale.US, "%.1f", contrastReport.textOnSurfaceRatio)}:1 (المطلوب ≥ 4.5:1)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF92400E)
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onUpdateTheme {
                                                        it.copy(
                                                            useCustomColors = true,
                                                            textColorHex = contrastReport.suggestedTextHex
                                                        )
                                                    }
                                                },
                                                modifier = Modifier.testTag("design_contrast_autofix_btn")
                                            ) {
                                                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("إصلاح")
                                            }
                                        }
                                    }
                                }

                                Text("مستوى جودة الرسوم والمؤثرات", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(ThemeQualityTier.entries) { tier ->
                                        FilterChip(
                                            selected = theme.qualityTier == tier,
                                            onClick = { onUpdateTheme { it.copy(qualityTier = tier) } },
                                            label = { Text(tier.labelAr) }
                                        )
                                    }
                                }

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
                                        onClick = { onSelectPreset(activePresetId) },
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

    if (showCompareDialog) {
        val otherPreset = ThemeCatalog.get(compareTargetId)
        ThemeCompareDialog(
            formTitle = schema.title,
            firstQuestionTitle = schema.questions.firstOrNull()?.title ?: "سؤال تجريبي",
            leftPreset = displayedPreset,
            rightPreset = otherPreset,
            onPickRightPreset = { compareTargetId = it },
            onApplyPreset = {
                onSelectPreset(it)
                stagedPresetId = null
                showCompareDialog = false
            },
            onDismiss = { showCompareDialog = false }
        )
    }
}

@Composable
private fun ThemeCompareDialog(
    formTitle: String,
    firstQuestionTitle: String,
    leftPreset: ThemePreset,
    rightPreset: ThemePreset,
    onPickRightPreset: (ThemePresetId) -> Unit,
    onApplyPreset: (ThemePresetId) -> Unit,
    onDismiss: () -> Unit
) {
    var pickerOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("مقارنة ثيمين على نموذجك") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box {
                    OutlinedButton(onClick = { pickerOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("الثيم المقارن: ${rightPreset.number}. ${rightPreset.nameAr}")
                    }
                    DropdownMenu(expanded = pickerOpen, onDismissRequest = { pickerOpen = false }) {
                        ThemeCatalog.allThemes.forEach { p ->
                            DropdownMenuItem(
                                text = { Text("${p.number}. ${p.nameAr} (${p.nameEn})") },
                                onClick = {
                                    onPickRightPreset(p.id)
                                    pickerOpen = false
                                }
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CompareColumn(
                        preset = leftPreset,
                        formTitle = formTitle,
                        questionTitle = firstQuestionTitle,
                        badge = "الحالي",
                        onApply = { onApplyPreset(leftPreset.id) },
                        modifier = Modifier.weight(1f)
                    )
                    CompareColumn(
                        preset = rightPreset,
                        formTitle = formTitle,
                        questionTitle = firstQuestionTitle,
                        badge = "مقترح",
                        onApply = { onApplyPreset(rightPreset.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

@Composable
private fun CompareColumn(
    preset: ThemePreset,
    formTitle: String,
    questionTitle: String,
    badge: String,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = preset.tokens
    val sf = parseDesignColor(t.surfaceHex, Color.White)
    val tx = parseDesignColor(t.textHex, Color.Black)
    val p = parseDesignColor(t.primaryHex, Color.Blue)
    val bd = parseDesignColor(t.borderHex, Color.Gray)
    val ratio = ThemeContrastGuard.contrastRatio(t.textHex, t.surfaceHex)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = sf,
        border = BorderStroke(1.dp, bd),
        modifier = modifier
    ) {
        Column {
            ThemeSceneArtwork(preset = preset, modifier = Modifier.fillMaxWidth().height(64.dp))
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(badge, style = MaterialTheme.typography.labelSmall, color = p)
                Text(preset.nameAr, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formTitle, style = MaterialTheme.typography.labelSmall, color = tx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(questionTitle, style = MaterialTheme.typography.labelSmall, color = tx.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("تباين: ${String.format(Locale.US, "%.1f", ratio)}:1", style = MaterialTheme.typography.labelSmall, color = if (ratio >= 4.5) Color(0xFF059669) else Color(0xFFB45309))
                Button(onClick = onApply, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
                    Text("تطبيق", style = MaterialTheme.typography.labelSmall)
                }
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
            Box(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                ThemeSceneArtwork(preset = preset, modifier = Modifier.fillMaxSize())
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                ) {
                    Text(
                        text = preset.manifest.recipeId.engineTech.badgeAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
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
