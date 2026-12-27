package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.util.ShareUtils
import com.example.data.remote.AppsScriptTemplates
import com.example.data.renderer.FormHtmlRenderer
import com.example.ui.components.FormStudioTopBar
import com.example.ui.components.NoticeBanner
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun AppsScriptKitScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    val files = remember(context) { AppsScriptTemplates.loadBackendFiles(context) }
    val currentFile = files[tab.coerceIn(0, files.lastIndex)]
    val zipFileName = remember { "FormStudio-AppsScript-v${FormHtmlRenderer.ENGINE_VERSION}.zip" }

    val saveZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val zipBytes = ShareUtils.buildBackendZipBytes(files)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(zipBytes)
                    out.flush()
                } ?: error("Output stream unavailable")
            }.onSuccess {
                Toast.makeText(context, "تم حفظ الحزمة $zipFileName (UTF-8 دون BOM)", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, "تعذر حفظ ملف ZIP: ${it.localizedMessage ?: ""}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FormStudioTopBar(title = "حزمة Google Apps Script", onBack = onBack)

        PrimaryScrollableTabRow(selectedTabIndex = tab) {
            files.forEachIndexed { idx, file ->
                Tab(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    text = { Text(file.fileName) }
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NoticeBanner(
                text = "خطوات الإعداد الدقيقة (Engine v${FormHtmlRenderer.ENGINE_VERSION}):\n" +
                    "1. أنشئ مشروعًا جديدًا في script.google.com.\n" +
                    "2. الأسماء الدقيقة: Code.gs، و Index بحرف I كبير (Index.html)، و appsscript.json.\n" +
                    "3. احذف كامل محتوى كل ملف قبل اللصق (تحديد الكل ثم حذف)، ويُفضّل التصدير عبر ZIP لتجنب تعديل النص.\n" +
                    "4. أضف ADMIN_TOKEN في Script Properties.\n" +
                    "5. شغّل الدالة setupProject (وليس doGet) ووافق على الصلاحيات.\n" +
                    "6. انشر كـ Web App (Anyone) ثم الصق رابط /exec في الإعدادات واضغط اختبار الاتصال."
            )

            // R3 Primary action: save all files as a single UTF-8 (no BOM) ZIP via SAF
            Button(
                onClick = { saveZipLauncher.launch(zipFileName) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_backend_zip_button")
            ) {
                Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("حفظ كل الملفات (ZIP)")
            }

            // R3 File-based sharing via FileProvider
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        ShareUtils.shareFile(
                            context = context,
                            fileName = currentFile.fileName,
                            content = currentFile.content,
                            mimeType = currentFile.mimeType
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_backend_file_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("مشاركة كملف")
                }
                OutlinedButton(
                    onClick = {
                        val zipBytes = ShareUtils.buildBackendZipBytes(files)
                        ShareUtils.shareBytesFile(context, zipFileName, zipBytes, "application/zip")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_backend_zip_button")
                ) {
                    Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("مشاركة ZIP")
                }
            }

            // Secondary copy action (sanitized via ExportSanitizer inside ShareUtils)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        ShareUtils.copyToClipboard(
                            context = context,
                            label = currentFile.fileName,
                            text = currentFile.content,
                            toastMessage = "تم نسخ ${currentFile.fileName} (مُنقّى من الرموز المخفية)"
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("copy_backend_file_button")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("نسخ ${currentFile.fileName}")
                }
                OutlinedButton(
                    onClick = { ShareUtils.openExternalUrl(context, "https://script.google.com/") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_apps_script_browser_button")
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("فتح Apps Script")
                }
            }

            // Integrity metadata (SHA-256)
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "UTF-8 دون BOM • LF • ${currentFile.utf8NoBomBytes.size} بايت",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "SHA-256: ${currentFile.sha256Hex}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = currentFile.content,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
