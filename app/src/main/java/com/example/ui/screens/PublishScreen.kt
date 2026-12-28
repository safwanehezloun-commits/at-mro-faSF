package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.util.ShareUtils
import com.example.data.local.FormProjectEntity
import com.example.data.renderer.FormHtmlRenderer
import com.example.domain.model.ExtractionQuality
import com.example.domain.model.FormSchema
import com.example.domain.model.ThemeCatalog
import com.example.domain.model.hasUnpublishedDraftChanges
import com.example.domain.model.hasUnresolvedGridQuestions
import com.example.ui.components.FormStudioTopBar
import com.example.ui.components.NoticeBanner
import com.example.ui.components.QrCodeCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.BackendActionState

@Composable
fun PublishScreen(
    schema: FormSchema,
    project: FormProjectEntity?,
    isBackendConfigured: Boolean,
    publishState: BackendActionState,
    onPublish: () -> Unit,
    onTogglePause: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenResponses: () -> Unit,
    onBack: () -> Unit,
    onExportBackup: () -> Unit = {},
    onRollbackRevision: ((Int) -> Unit)? = null,
    workflowHeader: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    var showRollbackDialog by remember { mutableStateOf(false) }
    val longUrl = project?.publishedLongUrl
    val shortUrl = project?.publishedShortUrl
    val isPaused = project?.status == "PAUSED"
    val activePreset = ThemeCatalog.get(schema.theme.resolvedPresetId)
    val warningsCount = schema.questions.count { it.importStatus != ExtractionQuality.EXTRACTED }
    val hasQuestions = schema.questions.isNotEmpty()
    val hasUnresolvedGrids = schema.hasUnresolvedGridQuestions()
    val hasUnpublishedDraftHint = schema.hasUnpublishedDraftChanges(project)

    Column(modifier = Modifier.fillMaxSize()) {
        FormStudioTopBar(title = "النشر والروابط", onBack = onBack)

        workflowHeader?.invoke()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!isBackendConfigured) {
                NoticeBanner(
                    text = "لم يتم ربط خلفية Google Apps Script بعد. اضبط رابط /exec ورمز ADMIN_TOKEN في الإعدادات لنشر النموذج واستقبال الردود الفعلية.",
                    isWarning = true
                )
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth().testTag("publish_open_settings_button")
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("الذهاب إلى إعدادات الخلفية")
                }
            }

            // Pre-publish checklist card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("فحص الجاهزية قبل النشر", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    CheckRow(ok = hasQuestions, text = if (hasQuestions) "المخطط جاهز ويحتوي على ${schema.questions.size} عنصر" else "أضف سؤالًا واحدًا على الأقل قبل النشر")
                    CheckRow(ok = !hasUnresolvedGrids, text = if (!hasUnresolvedGrids) "لا توجد أسئلة شبكة (Grid) غير محوّلة" else "يوجد سؤال شبكة غير محوّل — حوّله لأسئلة مستقلة من المحرر قبل النشر")
                    CheckRow(ok = warningsCount == 0, text = if (warningsCount == 0) "لا توجد عناصر غير مؤكدة أو تحذيرات استيراد" else "يوجد $warningsCount عنصر يحتاج مراجعة (تحذير استيراد)")
                    CheckRow(ok = isBackendConfigured, text = if (isBackendConfigured) "ربط Google Apps Script مفعّل" else "إعدادات Apps Script / ADMIN_TOKEN غير مكتملة")
                    CheckRow(
                        ok = true,
                        text = "المحرك الموحّد v${FormHtmlRenderer.ENGINE_VERSION} • Manifest v${FormHtmlRenderer.MANIFEST_VERSION} • ${activePreset.nameAr}"
                    )
                }
            }

            // Form summary & publish action card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(schema.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        StatusBadge(status = project?.status ?: "DRAFT")
                    }
                    Text(
                        text = "معرّف النموذج الثابت: ${schema.formId}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "الثيم: ${activePreset.nameAr} • التدفق: ${schema.theme.resolvedFlowMode.labelAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = onPublish,
                        enabled = !publishState.isBusy && isBackendConfigured && hasQuestions && !hasUnresolvedGrids,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("publish_action_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        if (publishState.isBusy) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("جاري النشر إلى Apps Script...")
                        } else {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (longUrl == null) "نشر النموذج وإنشاء Sheet ومجلد Drive" else "تحديث النسخة المنشورة (v${(project?.schemaVersion ?: 1) + 1})")
                        }
                    }

                    if (longUrl != null) {
                        NoticeBanner(
                            text = if (hasUnpublishedDraftHint) {
                                "المسودة المحلية أحدث من آخر نسخة منشورة (v${project.schemaVersion}) — اضغط تحديث النسخة المنشورة لتطبيق التغييرات للزوار."
                            } else {
                                "النسخة المنشورة الحالية: v${project?.schemaVersion ?: 1}. أي تعديل جديد يُحفظ كمسودة محلية حتى تعيد النشر."
                            },
                            isWarning = hasUnpublishedDraftHint
                        )
                        OutlinedButton(
                            onClick = onTogglePause,
                            enabled = !publishState.isBusy,
                            modifier = Modifier.fillMaxWidth().testTag("publish_toggle_pause_button")
                        ) {
                            Icon(if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.PauseCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isPaused) "إعادة تفعيل استقبال الردود" else "إيقاف استقبال الردود مؤقتًا")
                        }
                        if (project != null && project.schemaVersion > 1 && onRollbackRevision != null && isBackendConfigured) {
                            val prevVer = project.schemaVersion - 1
                            OutlinedButton(
                                onClick = { showRollbackDialog = true },
                                enabled = !publishState.isBusy,
                                modifier = Modifier.fillMaxWidth().testTag("publish_rollback_button")
                            ) {
                                Icon(Icons.Filled.History, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("التراجع للإصدار السابق (v$prevVer)")
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onExportBackup,
                        modifier = Modifier.fillMaxWidth().testTag("publish_export_backup_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تصدير نسخة احتياطية (.formstudio.json)")
                    }

                    publishState.message?.let { msg ->
                        NoticeBanner(text = msg, isError = publishState.isError)
                    }
                }
            }

            if (!longUrl.isNullOrBlank()) {
                UrlShareCard(
                    title = "الرابط الأساسي الدائم (Google Apps Script /exec)",
                    url = longUrl,
                    onCopy = { ShareUtils.copyToClipboard(context, "Form Direct URL", longUrl) },
                    onShare = { ShareUtils.shareText(context, schema.title, longUrl) },
                    onOpen = { ShareUtils.openExternalUrl(context, longUrl) }
                )

                if (!shortUrl.isNullOrBlank()) {
                    UrlShareCard(
                        title = "رابط مختصر اختياري (طرف ثالث: is.gd)",
                        url = shortUrl,
                        onCopy = { ShareUtils.copyToClipboard(context, "Form Short URL", shortUrl) },
                        onShare = { ShareUtils.shareText(context, schema.title, shortUrl) },
                        onOpen = { ShareUtils.openExternalUrl(context, shortUrl) }
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("التخزين المنفصل الخاص بهذا النموذج", style = MaterialTheme.typography.titleMedium)
                        project?.responseSheetUrl?.takeIf { it.isNotBlank() }?.let { sheetUrl ->
                            OutlinedButton(
                                onClick = { ShareUtils.openExternalUrl(context, sheetUrl) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.TableChart, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("فتح ملف Google Sheets المنفصل")
                            }
                        }
                        project?.driveFolderUrl?.takeIf { it.isNotBlank() }?.let { driveUrl ->
                            OutlinedButton(
                                onClick = { ShareUtils.openExternalUrl(context, driveUrl) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("فتح مجلد Google Drive للملفات")
                            }
                        }
                        OutlinedButton(onClick = onOpenResponses, modifier = Modifier.fillMaxWidth()) {
                            Text("عرض ملخص الردود والملفات المرفوعة")
                        }
                    }
                }

                QrCodeCard(
                    url = shortUrl ?: longUrl,
                    caption = "امسح الرمز لفتح النموذج المنشور مباشرة على أي هاتف"
                )
            }
        }
    }

    if (showRollbackDialog && project != null && project.schemaVersion > 1 && onRollbackRevision != null) {
        val targetVersion = project.schemaVersion - 1
        AlertDialog(
            onDismissRequest = { showRollbackDialog = false },
            title = { Text("تأكيد التراجع للإصدار v$targetVersion") },
            text = {
                Text(
                    "سيتم استعادة لقطة المخطط المحفوظة في Drive للإصدار v$targetVersion وتحديث الصفحة المنشورة دون حذف الردود أو الملفات السابقة.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRollbackDialog = false
                        onRollbackRevision(targetVersion)
                    }
                ) {
                    Text("تأكيد التراجع")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRollbackDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun CheckRow(ok: Boolean, text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.Warning,
            contentDescription = null,
            tint = if (ok) Color(0xFF059669) else Color(0xFFD97706),
            modifier = Modifier.size(18.dp)
        )
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun UrlShareCard(
    title: String,
    url: String,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onOpen: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                Text(
                    text = url,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("نسخ")
                }
                OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("مشاركة")
                }
                IconButton(onClick = onOpen) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = "فتح الرابط")
                }
            }
        }
    }
}
