package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.FormFontChoice
import com.example.domain.model.FormSchema
import com.example.domain.model.FormTemplateType
import com.example.domain.model.FormThemeConfig
import com.example.domain.model.LayoutDirectionMode
import com.example.domain.model.PageWidthMode
import com.example.ui.components.FormStudioTopBar

private val PRIMARY_SWATCHES = listOf("#0B4F6C", "#0D9488", "#1E3A5F", "#2563EB", "#7C3AED", "#BE123C", "#B45309", "#15803D")
private val BG_SWATCHES = listOf("#F6F9FB", "#FFFFFF", "#FAF8F5", "#F0FDFA", "#EFF6FF", "#F5F3FF")

@Composable
fun DesignStudioScreen(
    schema: FormSchema,
    onUpdateTheme: ((FormThemeConfig) -> FormThemeConfig) -> Unit,
    onUpdateDirection: (LayoutDirectionMode) -> Unit,
    onOpenPreview: () -> Unit,
    onBack: () -> Unit
) {
    val theme = schema.theme

    Column(modifier = Modifier.fillMaxSize()) {
        FormStudioTopBar(title = "استوديو التصميم والقوالب", onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live inline mini-preview card
            item {
                val primaryColor = parseColorSafe(theme.primaryColorHex, MaterialTheme.colorScheme.primary)
                val secondaryColor = parseColorSafe(theme.secondaryColorHex, MaterialTheme.colorScheme.secondary)
                val bgColor = parseColorSafe(theme.backgroundColorHex, MaterialTheme.colorScheme.background)
                val radius = theme.cornerRadiusDp.dp

                val containerModifier = if (theme.template == FormTemplateType.GRADIENT) {
                    Modifier.background(Brush.linearGradient(listOf(primaryColor, secondaryColor)))
                } else {
                    Modifier.background(bgColor)
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().then(containerModifier).padding(16.dp)) {
                        Surface(
                            shape = RoundedCornerShape(radius),
                            color = if (theme.template == FormTemplateType.GLASS) Color.White.copy(alpha = 0.85f) else Color.White,
                            shadowElevation = if (theme.template == FormTemplateType.EDITORIAL) 0.dp else 4.dp,
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.18f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.32f)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(primaryColor)
                                )
                                Text(schema.title, style = MaterialTheme.typography.titleLarge, color = Color(0xFF0F172A))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                        .clip(RoundedCornerShape((theme.cornerRadiusDp - 4).coerceAtLeast(4).dp))
                                        .border(1.dp, Color(0xFFCBD8E0), RoundedCornerShape((theme.cornerRadiusDp - 4).coerceAtLeast(4).dp))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.45f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(radius))
                                        .background(primaryColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(schema.submitButtonText.ifBlank { "إرسال" }, color = Color.White, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // 5 Templates selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("القوالب الجاهزة الخمسة", style = MaterialTheme.typography.titleLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(FormTemplateType.entries) { tpl ->
                            val selected = theme.template == tpl
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .width(168.dp)
                                    .clickable { onUpdateTheme { it.copy(template = tpl) } }
                                    .testTag("template_card_${tpl.name.lowercase()}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(parseColorSafe(tpl.previewPrimaryHex, MaterialTheme.colorScheme.primary))
                                        )
                                        if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                    Text(tpl.labelAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(tpl.bestForAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Color palettes
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("لوحة الألوان", style = MaterialTheme.typography.titleMedium)
                        Text("اللون الأساسي", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(PRIMARY_SWATCHES) { hex ->
                                val selected = theme.primaryColorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(parseColorSafe(hex, MaterialTheme.colorScheme.primary))
                                        .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                                        .clickable { onUpdateTheme { it.copy(primaryColorHex = hex) } },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        Text("خلفية الصفحة", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(BG_SWATCHES) { hex ->
                                val selected = theme.backgroundColorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(parseColorSafe(hex, Color.White))
                                        .border(if (selected) 2.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                        .clickable { onUpdateTheme { it.copy(backgroundColorHex = hex) } },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Layout, Direction, Typography, Radius & Spacing
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("التخطيط والاتجاه والخطوط", style = MaterialTheme.typography.titleMedium)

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
                            Text("تفعيل الحركات الانتقالية البسيطة", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = theme.enableAnimations,
                                onCheckedChange = { enabled -> onUpdateTheme { it.copy(enableAnimations = enabled) } }
                            )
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
                Text("معاينة تفاعلية كاملة على الهاتف")
            }
        }
    }
}

private fun parseColorSafe(hex: String, fallback: Color): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}
