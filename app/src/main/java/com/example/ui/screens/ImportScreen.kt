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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.FormStudioTopBar
import com.example.ui.components.NoticeBanner
import com.example.ui.viewmodel.ImportUiState

@Composable
fun ImportScreen(
    state: ImportUiState,
    onUrlChange: (String) -> Unit,
    onStartImport: () -> Unit,
    onCreateBlank: () -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current

    Column(modifier = Modifier.fillMaxSize()) {
        FormStudioTopBar(title = "استيراد نموذج Google Forms", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NoticeBanner(
                text = "يقرأ التطبيق الصفحة العامة للمستجيب فقط (viewform أو forms.gle) ولا يتجاوز تسجيل الدخول أو الصلاحيات الخاصة. النموذج الناتج مستقل تمامًا عن النموذج الأصلي."
            )

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "رابط Google Forms العام",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = state.urlInput,
                        onValueChange = onUrlChange,
                        modifier = Modifier.fillMaxWidth().testTag("import_url_input"),
                        placeholder = { Text("https://docs.google.com/forms/d/e/.../viewform") },
                        leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    clipboard.getText()?.text?.let { onUrlChange(it.trim()) }
                                },
                                modifier = Modifier.testTag("import_paste_button")
                            ) {
                                Icon(Icons.Filled.ContentPaste, contentDescription = "لصق من الحافظة")
                            }
                        },
                        singleLine = false,
                        maxLines = 3,
                        shape = MaterialTheme.shapes.medium
                    )

                    Button(
                        onClick = onStartImport,
                        enabled = !state.isLoading && state.urlInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("import_analyze_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("جاري التحليل الآمن واستخراج الأسئلة...")
                        } else {
                            Icon(Icons.Filled.FileDownload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("تحليل واستيراد النموذج")
                        }
                    }

                    if (state.errorTitle != null) {
                        NoticeBanner(
                            text = "${state.errorTitle}\n${state.errorDetail.orEmpty()}",
                            isError = true
                        )
                    }
                }
            }

            // Supported URL formats card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("الصيغ المسموح بها (حماية SSRF مفعّلة)", style = MaterialTheme.typography.titleSmall)
                    }
                    Text("• https://docs.google.com/forms/d/e/FORM_ID/viewform", style = MaterialTheme.typography.bodySmall)
                    Text("• https://docs.google.com/forms/d/FORM_ID/viewform", style = MaterialTheme.typography.bodySmall)
                    Text("• https://forms.gle/SHORT_CODE", style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                        Text("يتم التحقق من HTTPS ونطاق كل تحويل (بحد أقصى 5 تحويلات).", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            OutlinedButton(
                onClick = onCreateBlank,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("import_create_blank_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("أو أنشئ نموذجًا جديدًا يدويًا من الصفر")
            }
        }
    }
}
