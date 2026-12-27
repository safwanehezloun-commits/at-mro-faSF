package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.util.ShareUtils
import com.example.data.local.FormProjectEntity
import com.example.domain.model.FormTemplateType
import com.example.domain.model.ThemeCatalog
import com.example.domain.model.ThemeMigration
import com.example.domain.model.ThemePresetId
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.PetrolLight
import com.example.ui.theme.PetrolPrimary
import com.example.ui.theme.TealSecondary

@Composable
fun HomeScreen(
    projects: List<FormProjectEntity>,
    searchQuery: String,
    statusFilter: String,
    isBackendReady: Boolean,
    onSearchChange: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onCreateBlank: () -> Unit,
    onGoImport: () -> Unit,
    onOpenEditor: (FormProjectEntity) -> Unit,
    onOpenPreview: (FormProjectEntity) -> Unit,
    onOpenPublish: (FormProjectEntity) -> Unit,
    onOpenResponses: (FormProjectEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onDuplicateProject: (FormProjectEntity, Boolean) -> Unit,
    onDeleteProject: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<FormProjectEntity?>(null) }
    var pendingClone by remember { mutableStateOf<FormProjectEntity?>(null) }
    var sortByTitle by remember { mutableStateOf(false) }

    val filtered = remember(projects, searchQuery, statusFilter, sortByTitle) {
        val list = projects.filter { p ->
            val matchQuery = searchQuery.isBlank() ||
                p.title.contains(searchQuery, ignoreCase = true) ||
                p.description.contains(searchQuery, ignoreCase = true)
            val matchStatus = statusFilter == "ALL" || p.status.equals(statusFilter, ignoreCase = true)
            matchQuery && matchStatus
        }
        if (sortByTitle) list.sortedBy { it.title.lowercase() } else list.sortedByDescending { it.updatedAt }
    }

    val publishedCount = remember(projects) { projects.count { it.status == "PUBLISHED" } }
    val totalResponses = remember(projects) { projects.sumOf { it.responseCount } }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Brand Hero Card
        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = PetrolPrimary,
                shadowElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(PetrolPrimary, PetrolLight)))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "FORMSTUDIO",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFB5E6F5)
                                )
                                Text(
                                    text = "استوديو النماذج المستقلة",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = Color.White
                                )
                            }
                            Surface(
                                color = if (isBackendReady) Color(0xFF10B981).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clickable { onOpenSettings() }
                            ) {
                                Text(
                                    text = if (isBackendReady) "متصل بالخلفية" else "إعداد الخلفية",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Text(
                            text = "حوّل نماذج Google Forms العامة إلى صفحات ويب أنيقة ومستقلة، مع تخزين منفصل في Google Sheets ومجلد Drive لكل نموذج.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onGoImport,
                                modifier = Modifier.weight(1f).testTag("home_import_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = PetrolPrimary
                                ),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("استيراد نموذج")
                            }
                            OutlinedButton(
                                onClick = onCreateBlank,
                                modifier = Modifier.weight(1f).testTag("home_create_blank_button"),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("نموذج جديد")
                            }
                        }
                    }
                }
            }
        }

        // Metrics Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    value = projects.size.toString(),
                    label = "المشاريع",
                    icon = Icons.Filled.Description,
                    accentColor = PetrolPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    value = publishedCount.toString(),
                    label = "المنشورة",
                    icon = Icons.Filled.Public,
                    accentColor = TealSecondary,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    value = totalResponses.toString(),
                    label = "إجمالي الردود",
                    icon = Icons.Filled.BarChart,
                    accentColor = Color(0xFFD97706),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Search & Filter Controls
        item {
            AnimatedVisibility(visible = projects.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier.fillMaxWidth().testTag("home_search_input"),
                        placeholder = { Text("ابحث في مشاريعك...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val chips = listOf("ALL" to "الكل", "PUBLISHED" to "منشور", "DRAFT" to "مسودة", "PAUSED" to "موقف")
                        items(chips) { (key, label) ->
                            FilterChip(
                                selected = statusFilter == key,
                                onClick = { onFilterChange(key) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("filter_chip_$key")
                            )
                        }
                        item {
                            FilterChip(
                                selected = sortByTitle,
                                onClick = { sortByTitle = !sortByTitle },
                                label = { Text(if (sortByTitle) "ترتيب: الاسم" else "ترتيب: الأحدث") }
                            )
                        }
                    }
                }
            }
        }

        // Empty State or Projects List
        if (filtered.isEmpty()) {
            item {
                EmptyProjectsCard(
                    hasAnyProjects = projects.isNotEmpty(),
                    onImport = onGoImport,
                    onCreate = onCreateBlank
                )
            }
        } else {
            item {
                Text(
                    text = "مشاريعك (${filtered.size})",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(filtered, key = { it.formId }) { project ->
                ProjectItemCard(
                    project = project,
                    onEdit = { onOpenEditor(project) },
                    onPreview = { onOpenPreview(project) },
                    onPublish = { onOpenPublish(project) },
                    onResponses = { onOpenResponses(project) },
                    onClone = { pendingClone = project },
                    onDelete = { pendingDelete = project }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف المشروع المحلي؟") },
            text = { Text("سيتم حذف \"${target.title}\" من قاعدة بيانات الهاتف فقط. لن تتأثر ملفات Google Sheets أو Drive المنشورة.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProject(target.formId)
                        pendingDelete = null
                    }
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("إلغاء") }
            }
        )
    }

    pendingClone?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingClone = null },
            title = { Text("استنساخ المشروع") },
            text = { Text("اختر ما تريد نسخه من \"${target.title}\":") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDuplicateProject(target, true)
                        pendingClone = null
                    }
                ) { Text("نسخ كامل مع الأسئلة") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDuplicateProject(target, false)
                        pendingClone = null
                    }
                ) { Text("التصميم والإعدادات فقط") }
            }
        )
    }
}

@Composable
private fun EmptyProjectsCard(
    hasAnyProjects: Boolean,
    onImport: () -> Unit,
    onCreate: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_formstudio_hero) else null
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_formstudio_hero,
                contentDescription = "رسوم توضيحية لنماذج FormStudio",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(MaterialTheme.shapes.medium)
            )
            Text(
                text = if (hasAnyProjects) "لا توجد نتائج مطابقة لبحثك" else "ابدأ أول مشروع لك في FormStudio",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = if (hasAnyProjects) {
                    "جرّب تغيير كلمات البحث أو إزالة الفلتر لعرض كل المشاريع."
                } else {
                    "الصق رابط Google Forms عامًا لاستخراجه وتحويله إلى قالب أنيق، أو أنشئ نموذجًا جديدًا من الصفر."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!hasAnyProjects) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onImport, modifier = Modifier.weight(1f)) {
                        Text("استيراد رابط")
                    }
                    OutlinedButton(onClick = onCreate, modifier = Modifier.weight(1f)) {
                        Text("بدء نموذج فارغ")
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectItemCard(
    project: FormProjectEntity,
    onEdit: () -> Unit,
    onPreview: () -> Unit,
    onPublish: () -> Unit,
    onResponses: () -> Unit,
    onClone: () -> Unit,
    onDelete: () -> Unit
) {
    val presetName = remember(project.templateName) {
        val pid = runCatching { ThemePresetId.valueOf(project.templateName) }.getOrNull()
            ?: runCatching { ThemeMigration.presetForLegacy(FormTemplateType.valueOf(project.templateName)) }.getOrNull()
            ?: ThemePresetId.MINIMALISM
        ThemeCatalog.get(pid).nameEn
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
            .testTag("project_card_${project.formId}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${project.questionCount} سؤال • $presetName • v${project.schemaVersion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusBadge(status = project.status)
            }

            if (project.description.isNotBlank()) {
                Text(
                    text = project.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "آخر تعديل: ${ShareUtils.formatTimestamp(project.updatedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${project.responseCount} رد",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("project_edit_btn")) {
                        Icon(Icons.Filled.Edit, contentDescription = "تحرير", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onPreview, modifier = Modifier.testTag("project_preview_btn")) {
                        Icon(Icons.Filled.Visibility, contentDescription = "معاينة", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onPublish, modifier = Modifier.testTag("project_publish_btn")) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = "نشر", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onResponses, modifier = Modifier.testTag("project_responses_btn")) {
                        Icon(Icons.Filled.BarChart, contentDescription = "الردود", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onClone, modifier = Modifier.testTag("project_clone_btn")) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "استنساخ", modifier = Modifier.size(20.dp))
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("project_delete_btn")) {
                    Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
