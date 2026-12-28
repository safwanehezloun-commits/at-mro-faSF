package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.util.ShareUtils
import com.example.data.local.ThemeModePreference
import com.example.domain.model.LayoutDirectionMode
import com.example.ui.screens.AppsScriptKitScreen
import com.example.ui.screens.DesignStudioScreen
import com.example.ui.screens.FormEditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImportReviewScreen
import com.example.ui.screens.ImportScreen
import com.example.ui.screens.PreviewScreen
import com.example.ui.screens.PublishScreen
import com.example.ui.screens.ResponsesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.FormStudioTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.FormStudioViewModel

private data class NavTab(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val MAIN_TABS = listOf(
    NavTab(AppRoute.HOME, "المشاريع", Icons.Filled.FolderCopy, Icons.Outlined.FolderCopy),
    NavTab(AppRoute.IMPORT, "استيراد", Icons.Filled.FileDownload, Icons.Outlined.FileDownload),
    NavTab(AppRoute.RESPONSES, "الردود", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    NavTab(AppRoute.SETTINGS, "الإعدادات", Icons.Filled.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as FormStudioApp
        setContent {
            val viewModel: FormStudioViewModel = viewModel(
                factory = FormStudioViewModel.Factory(app.repository)
            )
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                ThemeModePreference.LIGHT -> false
                ThemeModePreference.DARK -> true
                ThemeModePreference.SYSTEM -> isSystemInDarkTheme()
            }
            FormStudioTheme(darkTheme = darkTheme) {
                FormStudioRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun FormStudioRoot(viewModel: FormStudioViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()?.takeIf { it.isNotBlank() }?.let { rawJson ->
                viewModel.importProjectBackup(rawJson)
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val backupJson = viewModel.exportActiveProjectBackupJson()
            if (backupJson != null) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(backupJson) }
                }.onSuccess {
                    android.widget.Toast.makeText(context, "تم حفظ النسخة الاحتياطية بنجاح", android.widget.Toast.LENGTH_SHORT).show()
                }.onFailure {
                    android.widget.Toast.makeText(context, "تعذر حفظ الملف", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val isTopLevel = uiState.currentRoute in setOf(AppRoute.HOME, AppRoute.IMPORT, AppRoute.RESPONSES, AppRoute.SETTINGS)

    BackHandler(enabled = uiState.currentRoute != AppRoute.HOME) {
        viewModel.navigateBack()
    }

    val layoutDir = if (settings.uiDirection == LayoutDirectionMode.RTL) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (isTopLevel && !useRail) {
                        NavigationBar {
                            MAIN_TABS.forEach { tab ->
                                val selected = uiState.currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(tab.route, clearStack = true) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_${tab.route.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isTopLevel && useRail) {
                        NavigationRail {
                            MAIN_TABS.forEach { tab ->
                                val selected = uiState.currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(tab.route, clearStack = true) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }

                    when (uiState.currentRoute) {
                        AppRoute.HOME -> HomeScreen(
                            projects = projects,
                            searchQuery = uiState.searchQuery,
                            statusFilter = uiState.statusFilter,
                            isBackendReady = settings.isBackendConfigured,
                            onSearchChange = viewModel::updateSearch,
                            onFilterChange = viewModel::updateStatusFilter,
                            onCreateBlank = { viewModel.createBlankForm(direction = settings.uiDirection) },
                            onGoImport = { viewModel.navigateTo(AppRoute.IMPORT) },
                            onOpenEditor = { viewModel.openProject(it, AppRoute.EDITOR) },
                            onOpenPreview = { viewModel.openProject(it, AppRoute.PREVIEW) },
                            onOpenPublish = { viewModel.openProject(it, AppRoute.PUBLISH) },
                            onOpenResponses = { viewModel.openProject(it, AppRoute.RESPONSES) },
                            onOpenSettings = { viewModel.navigateTo(AppRoute.SETTINGS) },
                            onDuplicateProject = viewModel::duplicateProject,
                            onDeleteProject = viewModel::deleteProject
                        )

                        AppRoute.IMPORT -> ImportScreen(
                            state = uiState.importState,
                            onUrlChange = viewModel::updateImportUrl,
                            onStartImport = viewModel::startImport,
                            onCreateBlank = { viewModel.createBlankForm(direction = settings.uiDirection) },
                            onBack = { viewModel.navigateBack() }
                        )

                        AppRoute.IMPORT_REVIEW -> {
                            val schema = uiState.activeSchema
                            if (schema != null) {
                                ImportReviewScreen(
                                    schema = schema,
                                    report = uiState.pendingImportReport,
                                    onAcceptAndEdit = viewModel::acceptImportAsNewCopy,
                                    onBack = { viewModel.navigateBack() },
                                    existingCollisionProject = uiState.importCollisionProject,
                                    onAcceptOverwriteExisting = viewModel::acceptImportOverwriteExisting,
                                    onConvertGridQuestion = viewModel::convertGridQuestionToRows
                                )
                            } else {
                                viewModel.navigateTo(AppRoute.HOME, clearStack = true)
                            }
                        }

                        AppRoute.EDITOR -> {
                            val schema = uiState.activeSchema
                            if (schema != null) {
                                FormEditorScreen(
                                    schema = schema,
                                    schemaJsonProvider = viewModel::getActiveSchemaJson,
                                    onUpdateSchema = { viewModel.updateActiveSchema(transform = it) },
                                    onAddQuestion = viewModel::addQuestion,
                                    onUpsertQuestion = viewModel::upsertQuestion,
                                    onDuplicateQuestion = viewModel::duplicateQuestion,
                                    onDeleteQuestion = viewModel::deleteQuestion,
                                    onMoveQuestion = viewModel::moveQuestion,
                                    onOpenDesignStudio = { viewModel.navigateTo(AppRoute.DESIGN_STUDIO) },
                                    onOpenPreview = { viewModel.navigateTo(AppRoute.PREVIEW) },
                                    onOpenPublish = { viewModel.navigateTo(AppRoute.PUBLISH) },
                                    onBack = { viewModel.navigateBack() },
                                    canUndo = uiState.canUndo,
                                    canRedo = uiState.canRedo,
                                    autosaveLabel = uiState.autosaveState.labelAr,
                                    onUndo = viewModel::undo,
                                    onRedo = viewModel::redo,
                                    onConvertGridQuestion = viewModel::convertGridQuestionToRows,
                                    onUpdateMeta = { grp, tr -> viewModel.updateActiveSchema(undoGroup = grp, transform = tr) },
                                    workflowHeader = {
                                        com.example.ui.components.WorkflowStepperBar(
                                            currentStepIndex = 0,
                                            onSelectStep = { idx -> navigateWorkflowStep(idx, viewModel) }
                                        )
                                    }
                                )
                            } else {
                                viewModel.navigateTo(AppRoute.HOME, clearStack = true)
                            }
                        }

                        AppRoute.DESIGN_STUDIO -> {
                            val schema = uiState.activeSchema
                            if (schema != null) {
                                DesignStudioScreen(
                                    schema = schema,
                                    favoriteThemeIds = settings.favoriteThemeIds,
                                    recentThemeIds = settings.recentThemeIds,
                                    canUndo = uiState.canUndo,
                                    canRedo = uiState.canRedo,
                                    onUndo = viewModel::undo,
                                    onRedo = viewModel::redo,
                                    onToggleFavorite = viewModel::toggleFavoriteTheme,
                                    onSelectPreset = viewModel::switchPreset,
                                    onUpdateTheme = viewModel::updateTheme,
                                    onUpdateDirection = { dir ->
                                        viewModel.updateActiveSchema {
                                            it.copy(direction = dir, locale = if (dir == LayoutDirectionMode.RTL) "ar" else "en")
                                        }
                                    },
                                    onOpenPreview = { viewModel.navigateTo(AppRoute.PREVIEW) },
                                    onBack = { viewModel.navigateBack() },
                                    workflowHeader = {
                                        com.example.ui.components.WorkflowStepperBar(
                                            currentStepIndex = 1,
                                            onSelectStep = { idx -> navigateWorkflowStep(idx, viewModel) }
                                        )
                                    }
                                )
                            } else {
                                viewModel.navigateTo(AppRoute.HOME, clearStack = true)
                            }
                        }

                        AppRoute.PREVIEW -> {
                            val schema = uiState.activeSchema
                            if (schema != null) {
                                PreviewScreen(
                                    schema = schema,
                                    onSwitchPreset = viewModel::switchPreset,
                                    onSwitchFlowMode = viewModel::switchFlowMode,
                                    onOpenPublish = { viewModel.navigateTo(AppRoute.PUBLISH) },
                                    onBack = { viewModel.navigateBack() },
                                    workflowHeader = {
                                        com.example.ui.components.WorkflowStepperBar(
                                            currentStepIndex = 2,
                                            onSelectStep = { idx -> navigateWorkflowStep(idx, viewModel) }
                                        )
                                    }
                                )
                            } else {
                                viewModel.navigateTo(AppRoute.HOME, clearStack = true)
                            }
                        }

                        AppRoute.PUBLISH -> {
                            val schema = uiState.activeSchema
                            if (schema != null) {
                                PublishScreen(
                                    schema = schema,
                                    project = uiState.activeProject,
                                    isBackendConfigured = settings.isBackendConfigured,
                                    publishState = uiState.publishState,
                                    onPublish = viewModel::publishActiveForm,
                                    onTogglePause = viewModel::togglePauseActiveForm,
                                    onOpenSettings = { viewModel.navigateTo(AppRoute.SETTINGS) },
                                    onOpenResponses = { viewModel.navigateTo(AppRoute.RESPONSES) },
                                    onBack = { viewModel.navigateBack() },
                                    onExportBackup = {
                                        val safeName = schema.formId.ifBlank { "form" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                        exportBackupLauncher.launch("${safeName}.formstudio.json")
                                    },
                                    onRollbackRevision = viewModel::rollbackActiveRevision,
                                    workflowHeader = {
                                        com.example.ui.components.WorkflowStepperBar(
                                            currentStepIndex = 3,
                                            onSelectStep = { idx -> navigateWorkflowStep(idx, viewModel) }
                                        )
                                    }
                                )
                            } else {
                                viewModel.navigateTo(AppRoute.HOME, clearStack = true)
                            }
                        }

                        AppRoute.RESPONSES -> ResponsesScreen(
                            projects = projects,
                            activeProject = uiState.activeProject,
                            activeSchema = uiState.activeSchema,
                            stats = uiState.selectedStats,
                            isLoadingStats = uiState.isLoadingStats,
                            statsError = uiState.statsError,
                            exportedCsv = uiState.exportedCsv,
                            auditLogs = auditLogs,
                            onSelectProject = { viewModel.openProject(it, AppRoute.RESPONSES) },
                            onRefreshStats = { viewModel.refreshActiveStats(page = 1, append = false) },
                            onLoadMore = { nextPage -> viewModel.refreshActiveStats(page = nextPage, append = true) },
                            onExportCsv = viewModel::exportActiveCsv,
                            onCsvHandled = viewModel::clearExportedCsv,
                            onClearLogs = viewModel::clearLogs,
                            onBack = if (isTopLevel) null else ({ viewModel.navigateBack() })
                        )

                        AppRoute.SETTINGS -> SettingsScreen(
                            settings = settings,
                            connectionState = uiState.connectionTestState,
                            onSave = viewModel::saveSettings,
                            onTestConnection = viewModel::testConnection,
                            onOpenAppsScriptKit = { viewModel.navigateTo(AppRoute.APPS_SCRIPT_KIT) },
                            onImportBackupClick = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                            },
                            onBack = if (isTopLevel) null else ({ viewModel.navigateBack() })
                        )

                        AppRoute.APPS_SCRIPT_KIT -> AppsScriptKitScreen(
                            onBack = { viewModel.navigateBack() }
                        )
                    }
                }
            }

            // Schema Recovery Dialog (Audit #10 — never silently overwrite corrupt JSON)
            uiState.corruptedSchema?.let { corrupt ->
                AlertDialog(
                    onDismissRequest = viewModel::dismissCorruptedDialog,
                    title = { Text("تعذر قراءة بيانات النموذج") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "لم يتم استبدال المشروع \"${corrupt.title}\" حفاظًا على بياناتك الأصلية.\nالسبب: ${corrupt.errorMessage}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)
                            ) {
                                Text(
                                    text = corrupt.rawJson,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(10.dp)
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { ShareUtils.copyToClipboard(context, corrupt.title, corrupt.rawJson, "تم نسخ JSON الأصلي") }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("نسخ JSON الأصلي")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = viewModel::dismissCorruptedDialog) { Text("إغلاق") }
                    }
                )
            }
        }
    }
}

private fun navigateWorkflowStep(stepIdx: Int, viewModel: FormStudioViewModel) {
    val target = when (stepIdx) {
        0 -> AppRoute.EDITOR
        1 -> AppRoute.DESIGN_STUDIO
        2 -> AppRoute.PREVIEW
        3 -> AppRoute.PUBLISH
        else -> AppRoute.RESPONSES
    }
    viewModel.navigateTo(target)
    if (target == AppRoute.RESPONSES) {
        viewModel.refreshActiveStats(page = 1, append = false)
    }
}
