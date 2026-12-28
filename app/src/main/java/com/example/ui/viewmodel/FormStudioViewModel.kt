package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppSettings
import com.example.data.local.AuditLogEntity
import com.example.data.local.FormProjectEntity
import com.example.data.local.ThemeModePreference
import com.example.data.remote.BackendResult
import com.example.data.remote.FormStatsData
import com.example.data.repository.FormStudioRepository
import com.example.data.repository.SchemaLoadResult
import com.example.domain.model.ChoiceOption
import com.example.domain.model.FormFlowMode
import com.example.domain.model.FormQuestion
import com.example.domain.model.FormSchema
import com.example.domain.model.FormThemeConfig
import com.example.domain.model.ImportReport
import com.example.domain.model.ImportResult
import com.example.domain.model.LayoutDirectionMode
import com.example.domain.model.QuestionType
import com.example.domain.model.ThemePresetId
import com.example.domain.model.convertGridQuestionToRows
import com.example.domain.model.hasUnresolvedGridQuestions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppRoute {
    HOME,
    IMPORT,
    IMPORT_REVIEW,
    EDITOR,
    DESIGN_STUDIO,
    PREVIEW,
    PUBLISH,
    RESPONSES,
    SETTINGS,
    APPS_SCRIPT_KIT
}

data class ImportUiState(
    val urlInput: String = "",
    val isLoading: Boolean = false,
    val errorTitle: String? = null,
    val errorDetail: String? = null,
    val isAuthError: Boolean = false
)

data class BackendActionState(
    val isBusy: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false
)

data class CorruptedSchemaState(
    val title: String,
    val errorMessage: String,
    val rawJson: String
)

enum class AutosaveState(val labelAr: String) {
    SAVED("محفوظ تلقائيًا"),
    SAVING("جاري الحفظ...")
}

data class MainUiState(
    val currentRoute: AppRoute = AppRoute.HOME,
    val backStack: List<AppRoute> = emptyList(),
    val activeSchema: FormSchema? = null,
    val activeProject: FormProjectEntity? = null,
    val pendingImportReport: ImportReport? = null,
    val importCollisionProject: FormProjectEntity? = null,
    val corruptedSchema: CorruptedSchemaState? = null,
    val importState: ImportUiState = ImportUiState(),
    val publishState: BackendActionState = BackendActionState(),
    val connectionTestState: BackendActionState = BackendActionState(),
    val selectedStats: FormStatsData? = null,
    val isLoadingStats: Boolean = false,
    val statsError: String? = null,
    val exportedCsv: String? = null,
    val searchQuery: String = "",
    val statusFilter: String = "ALL",
    val snackbarMessage: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val autosaveState: AutosaveState = AutosaveState.SAVED
)

class FormStudioViewModel(private val repository: FormStudioRepository) : ViewModel() {

    val projects: StateFlow<List<FormProjectEntity>> = repository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<FormSchema>()
    private val redoStack = ArrayDeque<FormSchema>()
    private val maxHistorySteps = 30
    private var lastUndoGroup: String? = null
    private var lastUndoAtMs: Long = 0L

    private fun clearHistory() {
        undoStack.clear()
        redoStack.clear()
        lastUndoGroup = null
        lastUndoAtMs = 0L
        _uiState.update { it.copy(canUndo = false, canRedo = false) }
    }

    private fun pushUndoSnapshot(snapshot: FormSchema, undoGroup: String? = null, nowMs: Long = System.currentTimeMillis()) {
        if (undoGroup != null && undoGroup == lastUndoGroup && (nowMs - lastUndoAtMs) in 0L..800L && undoStack.isNotEmpty()) {
            lastUndoAtMs = nowMs
            redoStack.clear()
            _uiState.update { it.copy(canUndo = true, canRedo = false) }
            return
        }
        if (undoStack.size >= maxHistorySteps) undoStack.removeFirst()
        undoStack.addLast(snapshot)
        redoStack.clear()
        lastUndoGroup = undoGroup
        lastUndoAtMs = nowMs
        _uiState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = false) }
    }

    fun navigateTo(route: AppRoute, clearStack: Boolean = false) {
        _uiState.update { state ->
            val newStack = if (clearStack) emptyList() else state.backStack + state.currentRoute
            state.copy(
                currentRoute = route,
                backStack = newStack,
                publishState = BackendActionState(),
                connectionTestState = BackendActionState()
            )
        }
    }

    fun navigateBack(): Boolean {
        val current = _uiState.value
        if (current.backStack.isEmpty()) {
            if (current.currentRoute != AppRoute.HOME) {
                _uiState.update { it.copy(currentRoute = AppRoute.HOME) }
                return true
            }
            return false
        }
        val previous = current.backStack.last()
        _uiState.update {
            it.copy(
                currentRoute = previous,
                backStack = it.backStack.dropLast(1)
            )
        }
        return true
    }

    fun updateSearch(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateStatusFilter(filter: String) {
        _uiState.update { it.copy(statusFilter = filter) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun dismissCorruptedDialog() {
        _uiState.update { it.copy(corruptedSchema = null) }
    }

    fun clearExportedCsv() {
        _uiState.update { it.copy(exportedCsv = null) }
    }

    fun createBlankForm(title: String = "نموذج جديد", direction: LayoutDirectionMode = LayoutDirectionMode.RTL) {
        val isRtl = direction == LayoutDirectionMode.RTL
        val schema = FormSchema(
            formId = "fs_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            title = title.ifBlank { if (isRtl) "نموذج جديد" else "Untitled Form" },
            description = "",
            locale = if (isRtl) "ar" else "en",
            direction = direction,
            submitButtonText = if (isRtl) "إرسال الإجابة" else "Submit",
            successMessage = if (isRtl) "شكرًا لك! تم تسجيل إجابتك بنجاح." else "Thank you! Your response has been saved.",
            questions = listOf(
                FormQuestion(
                    type = QuestionType.SHORT_ANSWER,
                    title = if (isRtl) "الاسم الكامل" else "Full name",
                    required = true
                ),
                FormQuestion(
                    type = QuestionType.MULTIPLE_CHOICE,
                    title = if (isRtl) "كيف عرفت عنّا؟" else "How did you hear about us?",
                    options = if (isRtl) {
                        listOf(ChoiceOption(label = "وسائل التواصل"), ChoiceOption(label = "صديق"), ChoiceOption(label = "بحث ويب"))
                    } else {
                        listOf(ChoiceOption(label = "Social media"), ChoiceOption(label = "Friend"), ChoiceOption(label = "Web search"))
                    }
                )
            )
        )
        viewModelScope.launch {
            val saved = repository.saveSchema(schema)
            _uiState.update {
                it.copy(
                    activeSchema = schema,
                    activeProject = saved,
                    pendingImportReport = null,
                    currentRoute = AppRoute.EDITOR,
                    backStack = listOf(AppRoute.HOME)
                )
            }
        }
    }

    fun openProject(entity: FormProjectEntity, targetRoute: AppRoute = AppRoute.EDITOR) {
        when (val loaded = repository.loadSchemaSafely(entity.schemaJson)) {
            is SchemaLoadResult.Corrupted -> {
                // Never overwrite a damaged record with a blank form (Audit #10)
                _uiState.update {
                    it.copy(
                        corruptedSchema = CorruptedSchemaState(
                            title = entity.title,
                            errorMessage = loaded.errorMessage,
                            rawJson = loaded.rawJson
                        )
                    )
                }
            }
            is SchemaLoadResult.Success -> {
                clearHistory()
                _uiState.update {
                    it.copy(
                        activeSchema = loaded.schema,
                        activeProject = entity,
                        pendingImportReport = loaded.schema.sourceImportReport,
                        selectedStats = null,
                        statsError = null
                    )
                }
                navigateTo(targetRoute)
                if (targetRoute == AppRoute.RESPONSES) {
                    refreshActiveStats(page = 1)
                }
            }
        }
    }

    fun deleteProject(formId: String) {
        viewModelScope.launch {
            repository.deleteProject(formId)
            _uiState.update { state ->
                val clear = state.activeProject?.formId == formId
                state.copy(
                    activeSchema = if (clear) null else state.activeSchema,
                    activeProject = if (clear) null else state.activeProject,
                    snackbarMessage = "تم حذف المشروع من الجهاز فقط."
                )
            }
        }
    }

    fun duplicateProject(entity: FormProjectEntity, includeQuestions: Boolean) {
        viewModelScope.launch {
            when (val res = repository.duplicateProject(entity, includeQuestions)) {
                is SchemaLoadResult.Corrupted -> _uiState.update {
                    it.copy(corruptedSchema = CorruptedSchemaState(entity.title, res.errorMessage, res.rawJson))
                }
                is SchemaLoadResult.Success -> _uiState.update {
                    it.copy(snackbarMessage = if (includeQuestions) "تم استنساخ المشروع بالكامل." else "تم نسخ التصميم والإعدادات فقط.")
                }
            }
        }
    }

    fun toggleFavoriteTheme(presetId: String) {
        viewModelScope.launch {
            repository.toggleFavoriteTheme(presetId)
        }
    }

    fun updateImportUrl(url: String) {
        _uiState.update {
            it.copy(importState = it.importState.copy(urlInput = url, errorTitle = null, errorDetail = null))
        }
    }

    fun startImport() {
        val rawUrl = _uiState.value.importState.urlInput
        viewModelScope.launch {
            _uiState.update {
                it.copy(importState = it.importState.copy(isLoading = true, errorTitle = null, errorDetail = null, isAuthError = false))
            }
            when (val result = repository.importGoogleForm(rawUrl)) {
                is ImportResult.Success -> {
                    val collision = projects.value.firstOrNull {
                        it.formId == result.schema.formId ||
                            (!it.sourceUrl.isNullOrBlank() && it.sourceUrl == result.report.resolvedUrl)
                    } ?: repository.getProject(result.schema.formId)
                    _uiState.update {
                        it.copy(
                            importState = it.importState.copy(isLoading = false),
                            activeSchema = result.schema,
                            activeProject = null,
                            pendingImportReport = result.report,
                            importCollisionProject = collision,
                            snackbarMessage = if (collision != null) "تنبيه: هذا الرابط مستورد مسبقًا — اختر حفظ نسخة جديدة أو الاستبدال." else null,
                            currentRoute = AppRoute.IMPORT_REVIEW,
                            backStack = it.backStack + AppRoute.IMPORT
                        )
                    }
                }
                is ImportResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            importState = it.importState.copy(
                                isLoading = false,
                                errorTitle = result.reason,
                                errorDetail = result.detail,
                                isAuthError = result.isAuthRequired
                            )
                        )
                    }
                }
            }
        }
    }

    internal fun stageImportedSchemaForTest(schema: FormSchema, collisionProject: FormProjectEntity?) {
        _uiState.update {
            it.copy(
                activeSchema = schema,
                pendingImportReport = schema.sourceImportReport,
                importCollisionProject = collisionProject
            )
        }
    }

    fun acceptImportAndEdit() {
        val state = _uiState.value
        if (state.importCollisionProject != null) {
            acceptImportAsNewCopy()
        } else {
            acceptImportOverwriteExisting()
        }
    }

    fun acceptImportAsNewCopy() {
        val schema = _uiState.value.activeSchema ?: return
        val baseTitle = schema.title.ifBlank { "نموذج مستورد" }
        val newTitle = if (_uiState.value.importCollisionProject != null && !baseTitle.endsWith("(نسخة جديدة)")) {
            "$baseTitle (نسخة جديدة)"
        } else {
            baseTitle
        }
        val copied = schema.copy(
            formId = "fs_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            title = newTitle,
            status = com.example.domain.model.FormStatus.DRAFT,
            schemaVersion = 1,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val saved = repository.saveSchema(copied)
            _uiState.update {
                it.copy(
                    activeSchema = copied,
                    activeProject = saved,
                    importCollisionProject = null,
                    snackbarMessage = "تم حفظ نسخة مستقلة جديدة في مشاريعك.",
                    currentRoute = AppRoute.EDITOR,
                    backStack = listOf(AppRoute.HOME)
                )
            }
        }
    }

    fun acceptImportOverwriteExisting() {
        val schema = _uiState.value.activeSchema ?: return
        val collisionId = _uiState.value.importCollisionProject?.formId
        val targetSchema = if (!collisionId.isNullOrBlank() && schema.formId != collisionId) {
            schema.copy(formId = collisionId)
        } else {
            schema
        }
        viewModelScope.launch {
            val saved = repository.saveSchema(targetSchema)
            _uiState.update {
                it.copy(
                    activeSchema = targetSchema,
                    activeProject = saved,
                    importCollisionProject = null,
                    snackbarMessage = "تم حفظ النموذج المستورد في مشاريعك.",
                    currentRoute = AppRoute.EDITOR,
                    backStack = listOf(AppRoute.HOME)
                )
            }
        }
    }

    fun updateActiveSchema(
        persistImmediately: Boolean = true,
        recordUndo: Boolean = true,
        undoGroup: String? = null,
        nowMs: Long = System.currentTimeMillis(),
        transform: (FormSchema) -> FormSchema
    ) {
        val current = _uiState.value.activeSchema ?: return
        val updated = transform(current).copy(updatedAt = nowMs)
        if (updated == current) return
        if (recordUndo) pushUndoSnapshot(current, undoGroup = undoGroup, nowMs = nowMs)
        _uiState.update { it.copy(activeSchema = updated, autosaveState = if (persistImmediately) AutosaveState.SAVING else it.autosaveState) }
        if (persistImmediately) {
            viewModelScope.launch {
                val saved = repository.saveSchema(updated)
                _uiState.update { it.copy(activeProject = saved, autosaveState = AutosaveState.SAVED) }
            }
        }
    }

    fun undo() {
        val current = _uiState.value.activeSchema ?: return
        val prev = undoStack.removeLastOrNull() ?: return
        lastUndoGroup = null
        lastUndoAtMs = 0L
        if (redoStack.size >= maxHistorySteps) redoStack.removeFirst()
        redoStack.addLast(current)
        _uiState.update {
            it.copy(
                activeSchema = prev,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                autosaveState = AutosaveState.SAVING
            )
        }
        viewModelScope.launch {
            val saved = repository.saveSchema(prev)
            _uiState.update { it.copy(activeProject = saved, autosaveState = AutosaveState.SAVED) }
        }
    }

    fun redo() {
        val current = _uiState.value.activeSchema ?: return
        val next = redoStack.removeLastOrNull() ?: return
        lastUndoGroup = null
        lastUndoAtMs = 0L
        if (undoStack.size >= maxHistorySteps) undoStack.removeFirst()
        undoStack.addLast(current)
        _uiState.update {
            it.copy(
                activeSchema = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                autosaveState = AutosaveState.SAVING
            )
        }
        viewModelScope.launch {
            val saved = repository.saveSchema(next)
            _uiState.update { it.copy(activeProject = saved, autosaveState = AutosaveState.SAVED) }
        }
    }

    fun updateTheme(transform: (FormThemeConfig) -> FormThemeConfig) {
        updateActiveSchema { schema -> schema.copy(theme = transform(schema.theme)) }
    }

    fun switchPreset(presetId: ThemePresetId) {
        updateTheme { it.withPreset(presetId) }
        viewModelScope.launch { repository.recordRecentTheme(presetId.name) }
    }

    fun switchFlowMode(flowMode: FormFlowMode) {
        updateTheme { it.copy(flowMode = flowMode) }
    }

    fun exportActiveProjectBackupJson(): String? {
        val schema = _uiState.value.activeSchema ?: return null
        return repository.exportProjectBackupJson(schema)
    }

    fun importProjectBackup(rawJson: String) {
        viewModelScope.launch {
            when (val res = repository.importProjectBackupJson(rawJson)) {
                is SchemaLoadResult.Corrupted -> _uiState.update {
                    it.copy(snackbarMessage = "تعذر استيراد النسخة الاحتياطية: ${res.errorMessage}")
                }
                is SchemaLoadResult.Success -> {
                    clearHistory()
                    val saved = repository.getProject(res.schema.formId)
                    _uiState.update {
                        it.copy(
                            activeSchema = res.schema,
                            activeProject = saved,
                            snackbarMessage = "تمت استعادة المشروع '${res.schema.title}' كمسودة جديدة."
                        )
                    }
                    navigateTo(AppRoute.EDITOR)
                }
            }
        }
    }

    fun rollbackActiveRevision(targetVersion: Int) {
        val proj = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(publishState = BackendActionState(isBusy = true)) }
            when (val res = repository.rollbackRevision(proj, targetVersion)) {
                is BackendResult.Ok -> _uiState.update {
                    it.copy(
                        activeProject = proj.copy(schemaVersion = res.data),
                        publishState = BackendActionState(isBusy = false, message = "تم التراجع بنجاح إلى الإصدار v${res.data}.")
                    )
                }
                is BackendResult.Err -> _uiState.update {
                    it.copy(publishState = BackendActionState(isBusy = false, message = res.messageAr, isError = true))
                }
            }
        }
    }

    fun addQuestion(type: QuestionType) {
        val isRtl = (_uiState.value.activeSchema?.direction ?: LayoutDirectionMode.RTL) == LayoutDirectionMode.RTL
        val defaultTitle = when (type) {
            QuestionType.SECTION -> if (isRtl) "قسم جديد" else "New Section"
            QuestionType.FILE_UPLOAD -> if (isRtl) "إرفاق ملف" else "Upload file"
            else -> if (isRtl) "سؤال جديد (${type.labelAr})" else "New ${type.labelEn}"
        }
        val defaultOptions = when (type) {
            QuestionType.MULTIPLE_CHOICE, QuestionType.CHECKBOXES, QuestionType.DROPDOWN -> listOf(
                ChoiceOption(label = if (isRtl) "خيار 1" else "Option 1"),
                ChoiceOption(label = if (isRtl) "خيار 2" else "Option 2")
            )
            else -> emptyList()
        }
        // Apply user's configured default FileUploadPolicy from Settings (Audit #09)
        val policy = settings.value.buildDefaultFilePolicy()
        val q = FormQuestion(type = type, title = defaultTitle, options = defaultOptions, filePolicy = policy)
        updateActiveSchema { it.copy(questions = it.questions + q) }
    }

    fun upsertQuestion(question: FormQuestion) {
        updateActiveSchema { schema ->
            val exists = schema.questions.any { it.id == question.id }
            val list = if (exists) {
                schema.questions.map { if (it.id == question.id) question else it }
            } else {
                schema.questions + question
            }
            schema.copy(questions = list)
        }
    }

    fun duplicateQuestion(questionId: String) {
        updateActiveSchema { schema ->
            val idx = schema.questions.indexOfFirst { it.id == questionId }
            if (idx == -1) return@updateActiveSchema schema
            val orig = schema.questions[idx]
            val copy = orig.copy(
                id = "q_${UUID.randomUUID().toString().take(8)}",
                title = "${orig.title} (نسخة)",
                options = orig.options.map { it.copy(id = "opt_${UUID.randomUUID().toString().take(8)}") }
            )
            val mutable = schema.questions.toMutableList()
            mutable.add(idx + 1, copy)
            schema.copy(questions = mutable)
        }
    }

    fun deleteQuestion(questionId: String) {
        updateActiveSchema { schema ->
            schema.copy(questions = schema.questions.filterNot { it.id == questionId })
        }
    }

    fun moveQuestion(questionId: String, directionDelta: Int) {
        updateActiveSchema { schema ->
            val list = schema.questions.toMutableList()
            val idx = list.indexOfFirst { it.id == questionId }
            val target = idx + directionDelta
            if (idx == -1 || target !in list.indices) return@updateActiveSchema schema
            val item = list.removeAt(idx)
            list.add(target, item)
            schema.copy(questions = list)
        }
    }

    fun convertGridQuestionToRows(questionId: String) {
        updateActiveSchema { it.convertGridQuestionToRows(questionId) }
    }

    fun getActiveSchemaJson(): String {
        val schema = _uiState.value.activeSchema ?: return "{}"
        return repository.serializeSchema(schema)
    }

    fun publishActiveForm() {
        val schema = _uiState.value.activeSchema ?: return
        if (schema.hasUnresolvedGridQuestions()) {
            _uiState.update {
                it.copy(
                    publishState = BackendActionState(
                        isBusy = false,
                        message = "لا يمكن النشر قبل تحويل أسئلة الشبكة (Grid) إلى أسئلة مستقلة أو حذفها حتى لا تضيع الصفوف.",
                        isError = true
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(publishState = BackendActionState(isBusy = true)) }
            repository.saveSchema(schema)
            when (val res = repository.publishProject(schema)) {
                is BackendResult.Ok -> {
                    _uiState.update {
                        it.copy(
                            activeProject = res.data,
                            publishState = BackendActionState(
                                isBusy = false,
                                message = "تم نشر/تحديث النموذج بنجاح (v${res.data.schemaVersion})!"
                            )
                        )
                    }
                }
                is BackendResult.Err -> {
                    _uiState.update {
                        it.copy(
                            publishState = BackendActionState(
                                isBusy = false,
                                message = res.messageAr,
                                isError = true
                            )
                        )
                    }
                }
            }
        }
    }

    fun togglePauseActiveForm() {
        val proj = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(publishState = BackendActionState(isBusy = true)) }
            when (val res = repository.togglePauseStatus(proj)) {
                is BackendResult.Ok -> {
                    _uiState.update {
                        it.copy(
                            activeProject = res.data,
                            publishState = BackendActionState(
                                isBusy = false,
                                message = if (res.data.status == "PAUSED") "تم إيقاف استقبال الردود على الخادم." else "تم إعادة تفعيل النموذج على الخادم."
                            )
                        )
                    }
                }
                is BackendResult.Err -> {
                    _uiState.update {
                        it.copy(
                            publishState = BackendActionState(isBusy = false, message = res.messageAr, isError = true)
                        )
                    }
                }
            }
        }
    }

    private fun resolveTargetProject(targetProject: FormProjectEntity? = null): FormProjectEntity? {
        return targetProject
            ?: _uiState.value.activeProject
            ?: projects.value.firstOrNull { it.status == "PUBLISHED" }
            ?: projects.value.firstOrNull()
    }

    private fun ensureProjectLoaded(proj: FormProjectEntity) {
        val current = _uiState.value
        if (current.activeProject?.formId == proj.formId && current.activeSchema != null) return
        when (val loaded = repository.loadSchemaSafely(proj.schemaJson)) {
            is SchemaLoadResult.Success -> {
                _uiState.update { it.copy(activeProject = proj, activeSchema = loaded.schema) }
            }
            is SchemaLoadResult.Corrupted -> {
                _uiState.update { it.copy(activeProject = proj) }
            }
        }
    }

    fun refreshActiveStats(page: Int = 1, append: Boolean = false, targetProject: FormProjectEntity? = null) {
        val proj = resolveTargetProject(targetProject) ?: return
        ensureProjectLoaded(proj)
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingStats = true, statsError = null) }
            when (val res = repository.refreshStats(proj, page = page)) {
                is BackendResult.Ok -> {
                    val prev = _uiState.value.selectedStats
                    val merged = if (append && prev != null && prev.formId == res.data.formId) {
                        res.data.copy(
                            responses = (prev.responses + res.data.responses).distinctBy { it.submissionId },
                            uploads = (prev.uploads + res.data.uploads).distinctBy { it.fileId }
                        )
                    } else {
                        res.data
                    }
                    _uiState.update { it.copy(isLoadingStats = false, selectedStats = merged) }
                }
                is BackendResult.Err -> {
                    _uiState.update { it.copy(isLoadingStats = false, statsError = res.messageAr) }
                }
            }
        }
    }

    fun exportActiveCsv(targetProject: FormProjectEntity? = null) {
        val proj = resolveTargetProject(targetProject) ?: return
        ensureProjectLoaded(proj)
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingStats = true) }
            when (val res = repository.exportCsv(proj)) {
                is BackendResult.Ok -> {
                    _uiState.update { it.copy(isLoadingStats = false, exportedCsv = res.data) }
                }
                is BackendResult.Err -> {
                    _uiState.update { it.copy(isLoadingStats = false, snackbarMessage = res.messageAr) }
                }
            }
        }
    }

    fun saveSettings(
        gasUrl: String,
        adminToken: String,
        shortUrlEnabled: Boolean,
        maxFiles: Int,
        maxFileMb: Int,
        allowedExts: String,
        uiDirection: LayoutDirectionMode,
        themeMode: ThemeModePreference
    ) {
        viewModelScope.launch {
            repository.saveBackendConfig(gasUrl, adminToken)
            repository.savePreferences(shortUrlEnabled, maxFiles, maxFileMb, allowedExts, uiDirection, themeMode)
            _uiState.update { it.copy(snackbarMessage = "تم حفظ الإعدادات وتشفير الرمز بنجاح.") }
        }
    }

    fun testConnection(gasUrl: String, adminToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(connectionTestState = BackendActionState(isBusy = true)) }
            when (val res = repository.testBackendConnection(gasUrl, adminToken)) {
                is BackendResult.Ok -> {
                    _uiState.update {
                        it.copy(connectionTestState = BackendActionState(isBusy = false, message = res.data))
                    }
                }
                is BackendResult.Err -> {
                    _uiState.update {
                        it.copy(connectionTestState = BackendActionState(isBusy = false, message = res.messageAr, isError = true))
                    }
                }
            }
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearAuditLogs()
            _uiState.update { it.copy(snackbarMessage = "تم مسح سجل العمليات.") }
        }
    }

    class Factory(private val repository: FormStudioRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FormStudioViewModel(repository) as T
        }
    }
}
