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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.ShareUtils
import com.example.data.local.AuditLogEntity
import com.example.data.local.FormProjectEntity
import com.example.data.remote.FormStatsData
import com.example.data.remote.RemoteResponseItem
import com.example.domain.model.FormSchema
import com.example.ui.components.FormStudioTopBar
import com.example.ui.components.MetricCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun ResponsesScreen(
    projects: List<FormProjectEntity>,
    activeProject: FormProjectEntity?,
    activeSchema: FormSchema?,
    stats: FormStatsData?,
    isLoadingStats: Boolean,
    statsError: String?,
    exportedCsv: String?,
    auditLogs: List<AuditLogEntity>,
    onSelectProject: (FormProjectEntity) -> Unit,
    onRefreshStats: () -> Unit,
    onLoadMore: (Int) -> Unit,
    onExportCsv: () -> Unit,
    onCsvHandled: () -> Unit,
    onClearLogs: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL | WITH_FILES
    var selectedResponse by remember { mutableStateOf<RemoteResponseItem?>(null) }
    val currentProj = activeProject ?: projects.firstOrNull { it.status == "PUBLISHED" } ?: projects.firstOrNull()

    LaunchedEffect(activeProject?.formId, currentProj?.formId) {
        if (activeProject == null && currentProj != null) {
            onSelectProject(currentProj)
        }
    }

    val questionTitleMap = remember(activeSchema) {
        activeSchema?.questions?.associate { it.id to it.title }.orEmpty()
    }

    val filteredResponses = remember(stats?.responses, searchQuery, filterMode) {
        stats?.responses.orEmpty().filter { resp ->
            val matchFilter = filterMode == "ALL" || (filterMode == "WITH_FILES" && resp.uploadCount > 0)
            val matchSearch = searchQuery.isBlank() ||
                resp.submissionId.contains(searchQuery, ignoreCase = true) ||
                resp.answersJson.contains(searchQuery, ignoreCase = true) ||
                resp.answersOtherJson.contains(searchQuery, ignoreCase = true)
            matchFilter && matchSearch
        }
    }

    LaunchedEffect(exportedCsv) {
        if (!exportedCsv.isNullOrBlank()) {
            ShareUtils.shareFile(
                context = context,
                fileName = "${currentProj?.title ?: "responses"}.csv",
                content = exportedCsv,
                mimeType = "text/csv",
                sanitize = false
            )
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
                                        Text("جاري جلب الردود والملفات من Google Sheets...", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                statsError?.let { NoticeBanner(text = it, isWarning = true) }
                                if (!stats?.lastCleanupAt.isNullOrBlank()) {
                                    Text(
                                        text = "آخر تنظيف تلقائي للملفات المؤقتة: ${stats?.lastCleanupAt}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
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

                    // Individual Responses list with search, filter, and detail viewer
                    if (stats != null && stats.responses.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "تفاصيل الردود (عرض ${stats.responses.size} من ${stats.responseCount})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("ابحث في الردود أو رقم الإيصال...") },
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth().testTag("responses_search_input")
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(selected = filterMode == "ALL", onClick = { filterMode = "ALL" }, label = { Text("الكل") })
                                    }
                                    item {
                                        FilterChip(selected = filterMode == "WITH_FILES", onClick = { filterMode = "WITH_FILES" }, label = { Text("مع ملفات مرفقة") })
                                    }
                                }
                            }
                        }

                        items(filteredResponses, key = { it.submissionId }) { resp ->
                            val previewSummary = remember(resp.answersJson, resp.answersOtherJson) {
                                formatAnswersPreview(resp.answersJson, resp.answersOtherJson)
                            }
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedResponse = resp }
                                    .testTag("response_row_${resp.submissionId}")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = resp.submissionId,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = if (resp.uploadCount > 0) "📎 ${resp.uploadCount} ملف" else resp.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = previewSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = resp.submittedAt,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                    }

                    if (stats != null && (stats.hasMoreUploads || stats.hasMoreResponses)) {
                        item {
                            OutlinedButton(
                                onClick = { onLoadMore(stats.page + 1) },
                                enabled = !isLoadingStats,
                                modifier = Modifier.fillMaxWidth().testTag("responses_load_more_btn")
                            ) {
                                Text("تحميل الصفحة التالية من الردود والملفات")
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

    selectedResponse?.let { resp ->
        val entries = remember(resp.answersJson, resp.answersOtherJson) {
            mergeAnswerPairsWithOther(resp.answersJson, resp.answersOtherJson)
        }
        val linkedFiles = remember(stats?.uploads, resp.submissionId) {
            stats?.uploads.orEmpty().filter { it.submissionId == resp.submissionId }
        }
        AlertDialog(
            onDismissRequest = { selectedResponse = null },
            title = { Text("تفاصيل الرد", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${resp.submissionId} • ${resp.submittedAt}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider()
                    if (entries.isEmpty()) {
                        Text("لا توجد إجابات نصية مسجّلة.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        entries.forEach { (qId, ans) ->
                            val label = questionTitleMap[qId] ?: qId
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                Text(ans.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    if (linkedFiles.isNotEmpty()) {
                        HorizontalDivider()
                        Text("الملفات المرفقة (${linkedFiles.size})", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        linkedFiles.forEach { f ->
                            OutlinedButton(
                                onClick = { ShareUtils.openExternalUrl(context, f.driveUrl) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(f.filename, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedResponse = null }) { Text("إغلاق") }
            }
        )
    }
}

internal fun mergeAnswerPairsWithOther(rawAnswersJson: String, rawOtherJson: String = ""): List<Pair<String, String>> = runCatching {
    val obj = JSONObject(rawAnswersJson)
    val otherObj = if (rawOtherJson.isNotBlank()) runCatching { JSONObject(rawOtherJson) }.getOrNull() else null
    val keys = obj.keys()
    buildList {
        while (keys.hasNext()) {
            val k = keys.next()
            val otherText = otherObj?.optString(k, "").orEmpty().trim()
            val formatToken: (String) -> String = { token ->
                if (token == "__OTHER__") {
                    if (otherText.isNotBlank()) "أخرى: $otherText" else "أخرى"
                } else {
                    token
                }
            }
            val v = obj.opt(k)
            val txt = if (v is JSONArray) {
                (0 until v.length()).joinToString("، ") { formatToken(v.optString(it)) }
            } else {
                formatToken(v?.toString().orEmpty())
            }
            add(k to txt)
        }
    }
}.getOrDefault(emptyList())

private fun formatAnswersPreview(rawJson: String, rawOtherJson: String = ""): String {
    val pairs = mergeAnswerPairsWithOther(rawJson, rawOtherJson)
    return if (pairs.isEmpty()) "بدون نص" else pairs.take(3).joinToString(" • ") { it.second }
}
