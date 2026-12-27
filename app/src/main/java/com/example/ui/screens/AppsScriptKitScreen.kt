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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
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
import androidx.compose.ui.unit.dp
import com.example.core.util.ShareUtils
import com.example.data.remote.AppsScriptTemplates
import com.example.ui.components.FormStudioTopBar
import com.example.ui.components.NoticeBanner
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun AppsScriptKitScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    val files = remember {
        listOf(
            "Code.gs" to AppsScriptTemplates.codeGs,
            "Index.html" to AppsScriptTemplates.indexHtml,
            "appsscript.json" to AppsScriptTemplates.manifestJson
        )
    }
    val (currentName, currentCode) = files[tab]

    Column(modifier = Modifier.fillMaxSize()) {
        FormStudioTopBar(title = "حزمة Google Apps Script", onBack = onBack)

        PrimaryTabRow(selectedTabIndex = tab) {
            files.forEachIndexed { idx, (name, _) ->
                Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(name) })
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
                text = "خطوات سريعة من الهاتف:\n1. أنشئ مشروعًا جديدًا في script.google.com.\n2. انسخ Code.gs و Index.html و appsscript.json.\n3. أضف ADMIN_TOKEN في Script Properties.\n4. شغّل setupProject مرة واحدة ثم انشره كـ Web App (Anyone) وانسخ رابط /exec إلى الإعدادات."
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { ShareUtils.copyToClipboard(context, currentName, currentCode, "تم نسخ $currentName") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("نسخ $currentName")
                }
                OutlinedButton(
                    onClick = { ShareUtils.shareText(context, currentName, currentCode) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("مشاركة")
                }
            }

            OutlinedButton(
                onClick = { ShareUtils.openExternalUrl(context, "https://script.google.com/") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("فتح Google Apps Script في المتصفح")
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = currentCode,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
