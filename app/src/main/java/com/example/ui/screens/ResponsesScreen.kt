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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.util.ShareUtils
import com.example.data.local.AuditLogEntity
import com.example.data.local.FormProjectEntity
import com.example.data.remote.FormStatsData
import com.example.ui.components.FormStudioTopBar
import com.example.ui.components.MetricCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.StatusBadge

@Composable
fun ResponsesScreen(
    projects: List<FormProjectEntity>,
    activeProject: FormProjectEntity?,
    stats: FormStatsData?,
    isLoadingStats: Boolean,
    statsError: String?,
    exportedCsv: String?,
    auditLogs: List<AuditLogEntity>,
    onSelectProject: (FormProjectEntity) -> Unit,
    onRefreshStats: () -> Unit,
    onLoadMoreUploads: (Int) -> Unit,
    onExportCsv: () -> Unit,
    onCsvHandled: () -> Unit,
    onClearLogs: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) }
    val currentProj = activeProject ?: projects.firstOrNull { it.status == "PUBLISHED" } ?: projects.firstOrNull()

    LaunchedEffect(exportedCsv) {
        if (!exportedCsv.isNullOrBlank()) {
            ShareUtils.shareText(context, "${currentProj?.title ?: "responses"}.csv", exportedCsv)
            onCsvHandled()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FormStudioTopBar(
            title = "الردود وسجل العمليات",
            onBack = onBack,
            actions = {
                if (tabIndex == 0 && currentProj != null) {
                    IconButton(onClick = onExportCsv, modifier = Modifier.testTag("responses_csv_btn")) {
                        Icon(Icons.Filled.Download, contentDescription = "تصدير CSV")
                    }
                    IconButton(onClick = onRefreshStats, modifier = Modifier.testTag("responses_refresh_btn")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "تحديث الردود")
                    }
                } else if (tabIndex == 1 && auditLogs.isNotEmpty()) {
                    IconButton(onClick = onClearLogs) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "مسح السجل")
                    }
                }
            }
        )

        PrimaryTabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("الردود والملفات") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("سجل العمليات (${auditLogs.size})") })
        }

        if (tabIndex == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentProj == null) {
                    item {
                        NoticeBanner(text = "لا توجد مشاريع بعد. أنشئ نموذجًا أو استورد رابطًا لمتابعة الردود هنا.")
                    }
                } else {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(currentProj.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                                    StatusBadge(status = currentProj.status)
                                }
                                if (isLoadingStats) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text("جاري جلب الإحصائيات من Google Sheets...", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                statsError?.let { NoticeBanner(text = it, isWarning = true) }
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricCard(
                                value = (stats?.responseCount ?: currentProj.responseCount).toString(),
                                label = "عدد الردود",
                                icon = Icons.Filled.BarChart,
                                modifier = Modifier.weight(1f)
                            )
                            MetricCard(
                                value = (stats?.totalUploads ?: 0).toString(),
                                label = "إجمالي الملفات",
                                icon = Icons.Filled.AttachFile,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (!stats?.lastSubmissionAt.isNullOrBlank()) {
                        item {
                            Text(
                                text = "آخر إرسال: ${stats?.lastSubmissionAt}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            currentProj.responseSheetUrl?.takeIf { it.isNotBlank() }?.let { sheetUrl ->
                                OutlinedButton(
                                    onClick = { ShareUtils.openExternalUrl(context, sheetUrl) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Google Sheets")
                                }
                            }
                            currentProj.driveFolderUrl?.takeIf { it.isNotBlank() }?.let { driveUrl ->
                                OutlinedButton(
                                    onClick = { ShareUtils.openExternalUrl(context, driveUrl) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("مجلد Drive")
                                }
                            }
                        }
                    }

                    if (stats != null && stats.uploads.isNotEmpty()) {
                        item {
                            Text(
                                text = "الملفات المرفوعة (عرض ${stats.uploads.size} من ${stats.totalUploads})",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        items(stats.uploads, key = { it.fileId }) { u ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(u.filename, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${u.sizeBytes / 1024} KB • ${u.uploadStatus} • ${u.uploadedAt}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (u.driveUrl.isNotBlank()) {
                                        IconButton(onClick = { ShareUtils.openExternalUrl(context, u.driveUrl) }) {
                                            Icon(Icons.Filled.OpenInNew, contentDescription = "فتح الملف")
                                        }
                                    }
                                }
                            }
                        }
                        if (stats.hasMoreUploads) {
                            item {
                                OutlinedButton(
                                    onClick = { onLoadMoreUploads(stats.page + 1) },
                                    enabled = !isLoadingStats,
                                    modifier = Modifier.fillMaxWidth().testTag("responses_load_more_btn")
                                ) {
                                    Text("تحميل المزيد من الملفات")
                                }
                            }
                        }
                    }

                    if (projects.size > 1) {
                        item {
                            Text("اختر نموذجًا آخر", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
                        }
                        items(projects, key = { it.formId }) { p ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (p.formId == currentProj.formId) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                onClick = { onSelectProject(p) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(p.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Text("${p.responseCount} رد", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (auditLogs.isEmpty()) {
                    item {
                        NoticeBanner(text = "سجل العمليات فارغ. لا يتم حفظ أي مفاتيح أو رموز سرية في هذا السجل.")
                    }
                } else {
                    items(auditLogs, key = { it.id }) { log ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(log.action, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    StatusBadge(status = log.status)
                                }
                                Text(log.message, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    ShareUtils.formatTimestamp(log.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
