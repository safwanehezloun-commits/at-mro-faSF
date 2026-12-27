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
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.data.local.ThemeModePreference
import com.example.domain.model.LayoutDirectionMode
import com.example.ui.components.FormStudioTopBar
import com.example.ui.components.NoticeBanner
import com.example.ui.viewmodel.BackendActionState

@Composable
fun SettingsScreen(
    settings: AppSettings,
    connectionState: BackendActionState,
    onSave: (String, String, Boolean, Int, Int, String, LayoutDirectionMode, ThemeModePreference) -> Unit,
    onTestConnection: (String, String) -> Unit,
    onOpenAppsScriptKit: () -> Unit,
    onImportBackupClick: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null
) {
    var gasUrl by remember { mutableStateOf(settings.gasWebAppUrl) }
    var adminToken by remember { mutableStateOf(settings.adminToken) }
    var showToken by remember { mutableStateOf(false) }
    var shortEnabled by remember { mutableStateOf(settings.shortUrlEnabled) }
    var maxFiles by remember { mutableStateOf(settings.defaultMaxFiles.toString()) }
    var maxMb by remember { mutableStateOf(settings.defaultMaxFileMb.toString()) }
    var allowedExts by remember { mutableStateOf(settings.defaultAllowedExtensions) }
    var direction by remember { mutableStateOf(settings.uiDirection) }
    var themeMode by remember { mutableStateOf(settings.themeMode) }

    LaunchedEffect(settings.gasWebAppUrl, settings.adminToken, settings.uiDirection, settings.themeMode) {
        if (gasUrl.isBlank()) gasUrl = settings.gasWebAppUrl
        if (adminToken.isBlank()) adminToken = settings.adminToken
        direction = settings.uiDirection
        themeMode = settings.themeMode
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FormStudioTopBar(title = "الإعدادات والربط الخلفي", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (settings.adminTokenNeedsReset) {
                NoticeBanner(
                    text = "تعذر فك تشفير ADMIN_TOKEN المحفوظ (قد يكون بسبب استعادة نسخة على جهاز جديد). يرجى إعادة إدخال الرمز وحفظ الإعدادات.",
                    isWarning = true
                )
            }

            NoticeBanner(
                text = "لا يتطلب FormStudio (Engine v3.0.0 • Manifest v3) أي Google API Key. يُشفَّر ADMIN_TOKEN محليًا عبر Android Keystore ويُستثنى من النسخ الاحتياطي السحابي تلقائيًا."
            )

            // Backend Kit shortcut card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("حزمة كود Google Apps Script (Engine v3.0.0 • Manifest v3)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "انسخ ملفات Code.gs و Index.html و appsscript.json المحدّثة إلى script.google.com لتفعيل سجل Idempotency الدائم، رموز upload_token، والتراجع عن الإصدارات.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = onOpenAppsScriptKit,
                        modifier = Modifier.fillMaxWidth().testTag("open_apps_script_kit_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Filled.Code, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("فتح حزمة الأكواد ودليل التثبيت")
                    }
                }
            }

            // Connection config
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ربط Google Apps Script Web App", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = gasUrl,
                        onValueChange = { gasUrl = it },
                        label = { Text("رابط Web App (/exec فقط)") },
                        placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_gas_url_input")
                    )
                    OutlinedTextField(
                        value = adminToken,
                        onValueChange = { adminToken = it },
                        label = { Text("رمز الإدارة ADMIN_TOKEN") },
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(if (showToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "إظهار/إخفاء الرمز")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_admin_token_input")
                    )
                    OutlinedButton(
                        onClick = { onTestConnection(gasUrl, adminToken) },
                        enabled = !connectionState.isBusy,
                        modifier = Modifier.fillMaxWidth().testTag("settings_test_connection_button")
                    ) {
                        if (connectionState.isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Filled.WifiTethering, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("اختبار الاتصال بالخلفية")
                    }
                    connectionState.message?.let { msg ->
                        NoticeBanner(text = msg, isError = connectionState.isError)
                    }
                    if (settings.lastPingAtMs > 0L) {
                        Text(
                            text = "آخر فحص اتصال ناجح: ${com.example.core.util.ShareUtils.formatTimestamp(settings.lastPingAtMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Shortener, upload policy, UI direction & theme mode
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("الروابط وسياسة رفع الملفات والمظهر", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تفعيل الرابط المختصر (is.gd)", style = MaterialTheme.typography.bodyMedium)
                            Text("يُطلب مرة واحدة عند أول نشر ويُحفظ محليًا", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = shortEnabled, onCheckedChange = { shortEnabled = it })
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = maxFiles,
                            onValueChange = { maxFiles = it.filter(Char::isDigit) },
                            label = { Text("الحد الأقصى للملفات") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxMb,
                            onValueChange = { maxMb = it.filter(Char::isDigit) },
                            label = { Text("الحد الأقصى (MB)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = allowedExts,
                        onValueChange = { allowedExts = it },
                        label = { Text("الامتدادات المسموحة") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("مظهر التطبيق", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeModePreference.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { themeMode = mode },
                                label = { Text(mode.labelAr) },
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Text("اتجاه واجهة التطبيق", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LayoutDirectionMode.entries.forEach { dir ->
                            FilterChip(
                                selected = direction == dir,
                                onClick = { direction = dir },
                                label = { Text(dir.labelAr) }
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        gasUrl,
                        adminToken,
                        shortEnabled,
                        maxFiles.toIntOrNull() ?: 3,
                        maxMb.toIntOrNull() ?: 10,
                        allowedExts,
                        direction,
                        themeMode
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("settings_save_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Filled.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("حفظ الإعدادات بأمان")
            }

            if (onImportBackupClick != null) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("النسخ الاحتياطي واستعادة المشاريع", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "استورد ملف نسخة احتياطية بصيغة .formstudio.json أو .json عبر منتقي المستندات الآمن (دون الحاجة لصلاحيات التخزين).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onImportBackupClick,
                            modifier = Modifier.fillMaxWidth().testTag("settings_import_backup_button")
                        ) {
                            Icon(Icons.Filled.FileUpload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("استيراد نسخة احتياطية (.json)")
                        }
                    }
                }
            }

            // Privacy & Data Retention disclosure card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("الخصوصية والاحتفاظ بالبيانات", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "• تُحفظ مشاريعك ومسوداتك محليًا على جهازك فقط (Engine v3.0.0 • Manifest v3).\n• يُستثنى رمز ADMIN_TOKEN المشفّر تلقائيًا من Android Auto Backup ويجب إعادة إدخاله عند الانتقال لهاتف جديد.\n• عند النشر، تُرسل إجابات المستجيبين وملفاتهم إلى حساب Google الخاص بك (ملف Sheets منفصل ومجلد Drive منفصل لكل نموذج) ولا تُرسل إلى نموذج Google Forms الأصلي.\n• حذف مشروع من التطبيق لا يحذف ملفات Google Sheets أو Drive تلقائيًا.\n• لا يستخدم FormStudio أي خدمات Firebase أو Gemini أو تحليلات خارجية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
