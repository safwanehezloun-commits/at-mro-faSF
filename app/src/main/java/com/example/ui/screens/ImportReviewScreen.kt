package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ExtractionQuality
import com.example.domain.model.FormSchema
import com.example.domain.model.ImportReport
import com.example.ui.components.FormStudioTopBar
import com.example.ui.components.MetricCard
import com.example.ui.components.NoticeBanner
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.SuccessContainerLight
import com.example.ui.theme.SuccessEmerald

@Composable
fun ImportReviewScreen(
    schema: FormSchema,
    report: ImportReport?,
    onAcceptAndEdit: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        FormStudioTopBar(title = "مراجعة تقرير الاستيراد", onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(schema.title, style = MaterialTheme.typography.headlineMedium)
                        if (schema.description.isNotBlank()) {
                            Text(schema.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (report != null) {
                            Text(
                                text = "طريقة الاستخراج: ${report.extractionMethod} • الاتجاه: ${schema.direction.labelAr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (report != null) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricCard(
                            value = report.fullyExtractedCount.toString(),
                            label = "مستخرج بالكامل",
                            icon = Icons.Filled.CheckCircle,
                            accentColor = SuccessEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            value = report.partiallyExtractedCount.toString(),
                            label = "جزئي",
                            icon = Icons.Filled.Warning,
                            accentColor = Color(0xFFD97706),
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            value = report.manualReviewCount.toString(),
                            label = "مراجعة يدوية",
                            icon = Icons.Filled.Edit,
                            accentColor = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (report.warnings.isNotEmpty()) {
                    item {
                        NoticeBanner(
                            text = "تم رصد ${report.warnings.size} عنصر يتطلب مراجعة يدوية أو لا يدعم النقل التلقائي الكامل. راجع التنبيهات أسفله قبل النشر.",
                            isWarning = true
                        )
                    }
                }
            }

            item {
                Text("العناصر المستخرجة (${schema.questions.size})", style = MaterialTheme.typography.titleLarge)
            }

            items(schema.questions, key = { it.id }) { q ->
                val isWarn = q.importStatus != ExtractionQuality.EXTRACTED
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isWarn) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = q.type.labelAr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                color = if (isWarn) AmberContainer else SuccessContainerLight,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = q.importStatus.labelAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isWarn) OnAmberContainer else SuccessEmerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = q.title + if (q.required) " *" else "",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (q.options.isNotEmpty()) {
                            Text(
                                text = "الخيارات: ${q.options.joinToString(" • ") { it.label }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!q.importWarning.isNullOrBlank()) {
                            Text(
                                text = "⚠ ${q.importWarning}",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnAmberContainer
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shadowElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Button(
                onClick = onAcceptAndEdit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(52.dp)
                    .testTag("review_accept_edit_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("حفظ المشروع والفتح في المحرر")
            }
        }
    }
}
