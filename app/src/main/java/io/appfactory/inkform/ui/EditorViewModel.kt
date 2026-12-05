package io.appfactory.inkform.ui

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.inkform.R
import io.appfactory.inkform.data.FormPacketService
import io.appfactory.inkform.data.InkFormRepository
import io.appfactory.inkform.data.prefs.InkFormPreferences
import io.appfactory.inkform.domain.model.DetectedFormField
import io.appfactory.inkform.domain.model.FormAnnotation
import io.appfactory.inkform.domain.model.FormDocument
import io.appfactory.inkform.platform.localizedString
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class EditorViewModel(
    private val repository: InkFormRepository,
    private val packetService: FormPacketService,
    private val preferences: InkFormPreferences,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val appContext: Context? = null,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            EditorUiState(
                currentPageIndex = (savedStateHandle.get<Int>(KEY_PAGE_INDEX) ?: 0).coerceAtLeast(0),
                zoomScale = savedStateHandle.get<Float>(KEY_ZOOM_SCALE) ?: 1f,
                selectedTool =
                savedStateHandle
                    .get<String>(KEY_SELECTED_TOOL)
                    ?.let { raw -> runCatching { EditorTool.valueOf(raw) }.getOrNull() }
                    ?: EditorTool.TEXT,
            ),
        )
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private var activeDocJob: Job? = null
    private var activeAnnotationsJob: Job? = null
    private var renderPageJob: Job? = null

    init {
        val restoredDocId = savedStateHandle.get<String>(KEY_DOC_ID)
        if (!restoredDocId.isNullOrBlank()) {
            openDocument(restoredDocId, preserveRestoredPage = true)
        }
    }

    fun openDocument(
        docId: String,
        preserveRestoredPage: Boolean = false,
    ) {
        activeDocJob?.cancel()
        activeAnnotationsJob?.cancel()
        renderPageJob?.cancel()
        val preservedPage = if (preserveRestoredPage) _uiState.value.currentPageIndex else 0
        val preservedZoom = if (preserveRestoredPage) _uiState.value.zoomScale else 1f
        val preservedTool = _uiState.value.selectedTool
        savedStateHandle[KEY_DOC_ID] = docId
        savedStateHandle[KEY_PAGE_INDEX] = preservedPage
        _uiState.value =
            EditorUiState(
                isRenderingPage = true,
                currentPageIndex = preservedPage,
                zoomScale = preservedZoom,
                selectedTool = preservedTool,
            )
        activeDocJob =
            viewModelScope.launch {
                runCatching { preferences.setLastOpenedDocumentId(docId) }
                runCatching {
                    repository.observeDocument(docId).collectLatest { doc ->
                        val prevId = _uiState.value.activeDocument?.id
                        val safePage =
                            if (doc != null) {
                                _uiState.value.currentPageIndex.coerceIn(0, doc.pageCount.coerceAtLeast(1) - 1)
                            } else {
                                0
                            }
                        savedStateHandle[KEY_PAGE_INDEX] = safePage
                        _uiState.update { it.copy(activeDocument = doc, currentPageIndex = safePage) }
                        if (doc != null && (prevId != doc.id || _uiState.value.currentPageBitmap == null)) {
                            renderPage(doc, safePage)
                        }
                    }
                }.onSuspendFailure { err ->
                    val fallback =
                        appContext.localizedString(R.string.status_editor_load_form_error, "Failed to load form")
                    _uiState.update {
                        it.copy(isRenderingPage = false, statusMessage = err.message ?: fallback)
                    }
                }
            }
        activeAnnotationsJob =
            viewModelScope.launch {
                runCatching {
                    repository.observeAnnotations(docId).collect { list ->
                        _uiState.update { it.copy(activeAnnotations = list) }
                    }
                }.onSuspendFailure { err ->
                    val fallback =
                        appContext.localizedString(R.string.status_editor_load_ann_error, "Failed to load annotations")
                    _uiState.update { it.copy(statusMessage = err.message ?: fallback) }
                }
            }
    }

    fun closeDocument() {
        activeDocJob?.cancel()
        activeAnnotationsJob?.cancel()
        renderPageJob?.cancel()
        savedStateHandle[KEY_DOC_ID] = null
        savedStateHandle[KEY_PAGE_INDEX] = 0
        _uiState.value = EditorUiState()
    }

    fun onAction(action: EditorAction) {
        if (!handleNavigationAndTap(action) && !handleAnnotationAction(action)) {
            handleVisionAndExportAction(action)
        }
    }

    private fun handleNavigationAndTap(action: EditorAction): Boolean = when (action) {
        is EditorAction.ChangePage -> {
            val doc = _uiState.value.activeDocument
            val maxPageIdx = (doc?.pageCount ?: 1).coerceAtLeast(1) - 1
            val next = (_uiState.value.currentPageIndex + action.delta).coerceIn(0, maxPageIdx)
            if (doc != null && next != _uiState.value.currentPageIndex) {
                savedStateHandle[KEY_PAGE_INDEX] = next
                _uiState.update { it.copy(currentPageIndex = next) }
                renderPage(doc, next)
            }
            true
        }
        is EditorAction.CycleZoom -> {
            val next =
                when (_uiState.value.zoomScale) {
                    1f -> 1.45f
                    1.45f -> 1.9f
                    else -> 1f
                }
            savedStateHandle[KEY_ZOOM_SCALE] = next
            _uiState.update { it.copy(zoomScale = next) }
            true
        }
        is EditorAction.SelectTool -> {
            savedStateHandle[KEY_SELECTED_TOOL] = action.tool.name
            _uiState.update { it.copy(selectedTool = action.tool) }
            true
        }
        is EditorAction.CanvasTapped -> {
            handleCanvasTap(action)
            true
        }
        else -> false
    }

    private fun handleCanvasTap(action: EditorAction.CanvasTapped) {
        val doc = _uiState.value.activeDocument ?: return
        val page = _uiState.value.currentPageIndex
        val clampedX = action.xNorm.finiteOr(0.5f).coerceIn(0.03f, 0.88f)
        val clampedY = action.yNorm.finiteOr(0.5f).coerceIn(0.03f, 0.92f)
        if (_uiState.value.selectedTool == EditorTool.TEXT) {
            _uiState.update { it.copy(pendingTextPlacement = PendingTextPlacement(page, clampedX, clampedY)) }
            return
        }
        val ann =
            EditorAnnotationBuilder.buildFromTap(
                TapAnnotationRequest(
                    docId = doc.id,
                    page = page,
                    tool = _uiState.value.selectedTool,
                    xNorm = clampedX,
                    yNorm = clampedY,
                    vaultState = action.vaultState,
                    settingsState = action.settingsState,
                ),
            )
        if (ann != null) {
            val fallback = appContext.localizedString(R.string.status_editor_save_mark_error, "Unable to save mark")
            viewModelScope.launchEditorMutation(_uiState, fallback) {
                repository.upsertAnnotation(ann)
            }
        }
    }

    private fun handleAnnotationAction(action: EditorAction): Boolean = when (action) {
        is EditorAction.EditTextAnnotation -> {
            _uiState.update { it.copy(pendingTextPlacement = action.annotation.toPendingPlacement()) }
            true
        }
        is EditorAction.DismissTextDialog -> {
            _uiState.update { it.copy(pendingTextPlacement = null) }
            true
        }
        is EditorAction.CommitTextAnnotation -> {
            val built =
                buildCommittedText(
                    pending = _uiState.value.pendingTextPlacement,
                    doc = _uiState.value.activeDocument,
                    action = action,
                )
            _uiState.update { it.copy(pendingTextPlacement = null) }
            if (built != null) {
                val fallback =
                    appContext.localizedString(R.string.status_editor_save_text_error, "Unable to save text field")
                viewModelScope.launchEditorMutation(_uiState, fallback) {
                    repository.upsertAnnotation(built)
                }
            }
            true
        }
        is EditorAction.MoveAnnotation -> {
            val moved = action.annotation.movedBy(action.dxNorm, action.dyNorm)
            val fallback =
                appContext.localizedString(R.string.status_editor_move_ann_error, "Unable to move annotation")
            viewModelScope.launchEditorMutation(_uiState, fallback) {
                repository.upsertAnnotation(moved)
            }
            true
        }
        is EditorAction.DeleteAnnotation -> {
            val docId = _uiState.value.activeDocument?.id
            val removed = _uiState.value.activeAnnotations.firstOrNull { it.id == action.annotationId }
            if (docId != null) {
                val fallback =
                    appContext.localizedString(R.string.status_editor_delete_ann_error, "Unable to delete annotation")
                viewModelScope.launchEditorMutation(_uiState, fallback) {
                    repository.deleteAnnotation(docId, action.annotationId)
                    if (removed != null) {
                        _uiState.update { it.copy(lastDeletedAnnotation = removed) }
                    }
                }
            }
            true
        }
        EditorAction.RestoreDeletedAnnotation -> {
            val toRestore = _uiState.value.lastDeletedAnnotation
            _uiState.update { it.copy(lastDeletedAnnotation = null) }
            if (toRestore != null) {
                val fallback =
                    appContext.localizedString(R.string.status_editor_restore_ann_error, "Unable to restore annotation")
                viewModelScope.launchEditorMutation(_uiState, fallback) {
                    repository.upsertAnnotation(toRestore)
                }
            }
            true
        }
        EditorAction.DismissDeletedUndo -> {
            _uiState.update { it.copy(lastDeletedAnnotation = null) }
            true
        }
        else -> false
    }

    private fun handleVisionAndExportAction(action: EditorAction) {
        when (action) {
            is EditorAction.RunAutoFieldDetect -> runVisionDetect(action)
            is EditorAction.ToggleDetectedField ->
                _uiState.update { s ->
                    s.copy(
                        detectedFields =
                        s.detectedFields.updateField(action.fieldId) {
                            it.copy(selectedForApply = !it.selectedForApply)
                        },
                    )
                }
            is EditorAction.UpdateDetectedFieldValue ->
                _uiState.update { s ->
                    s.copy(
                        detectedFields =
                        s.detectedFields.updateField(action.fieldId) {
                            it.copy(suggestedValue = action.value)
                        },
                    )
                }
            is EditorAction.ApplyDetectedFields ->
                _uiState.value.activeDocument?.let { doc ->
                    viewModelScope.launchApplyDetectedFields(_uiState, repository, doc, action, appContext)
                }
            is EditorAction.DismissDetectedSheet -> _uiState.update { it.copy(showDetectedFieldsSheet = false) }
            is EditorAction.ExportFlattenedPdf -> exportPdf(action.includeAuditFooter)
            is EditorAction.DismissExportDialog -> _uiState.update { it.copy(lastExportInfo = null) }
            is EditorAction.ReportStatus -> _uiState.update { it.copy(statusMessage = action.message) }
            is EditorAction.ClearStatus -> _uiState.update { it.copy(statusMessage = null) }
            else -> Unit
        }
    }

    private fun runVisionDetect(action: EditorAction.RunAutoFieldDetect) {
        val doc = _uiState.value.activeDocument ?: return
        val page = _uiState.value.currentPageIndex
        viewModelScope.launch {
            _uiState.update { it.copy(isDetectingFields = true) }
            runCatching {
                repository.detectFieldsOnPage(
                    doc,
                    page,
                    action.profile,
                    action.todayFormatted,
                    action.confidenceThreshold,
                )
            }.onSuccess { (engineName, fields) ->
                val statusMsg =
                    if (fields.isEmpty()) {
                        appContext.localizedString(
                            R.string.status_editor_no_fields,
                            "No blank fields inferred on this page",
                        )
                    } else {
                        appContext.localizedString(
                            R.string.status_editor_detected_fields_format,
                            "Detected ${fields.size} fields ($engineName)",
                            fields.size,
                            engineName,
                        )
                    }
                _uiState.update {
                    it.copy(
                        isDetectingFields = false,
                        lastOcrEngineName = engineName,
                        detectedFields = fields,
                        showDetectedFieldsSheet = true,
                        statusMessage = statusMsg,
                    )
                }
            }.onSuspendFailure { err ->
                val fallback =
                    appContext.localizedString(R.string.status_editor_field_scan_error, "Field scan failed")
                _uiState.update {
                    it.copy(isDetectingFields = false, statusMessage = err.message ?: fallback)
                }
            }
        }
    }

    private fun exportPdf(includeAuditFooter: Boolean) {
        val doc = _uiState.value.activeDocument ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            runCatching {
                packetService.exportFlattenedPdf(doc, includeAuditFooter)
            }.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        lastExportInfo =
                        ExportedPdfInfo(
                            documentTitle = doc.title,
                            filePath = result.file.absolutePath,
                            fileName = result.file.name,
                            sha256Hex = result.sha256Hex,
                            pageCount = result.pageCount,
                            includesAuditFooter = includeAuditFooter,
                        ),
                    )
                }
            }.onSuspendFailure { err ->
                val fallback = appContext.localizedString(R.string.status_editor_export_error, "Export failed")
                _uiState.update { it.copy(isExporting = false, statusMessage = err.message ?: fallback) }
            }
        }
    }

    private fun renderPage(
        doc: FormDocument,
        pageIndex: Int,
    ) {
        renderPageJob?.cancel()
        renderPageJob =
            viewModelScope.launch {
                _uiState.update { it.copy(isRenderingPage = true) }
                val bmp = runCatching { repository.renderPageBitmap(doc, pageIndex) }.onSuspendFailure {}.getOrNull()
                if (bmp == null) {
                    val errMsg =
                        appContext.localizedString(R.string.status_editor_render_error, "Failed to render PDF page")
                    _uiState.update { it.copy(isRenderingPage = false, statusMessage = errMsg) }
                    return@launch
                }
                if (!isActive || _uiState.value.activeDocument?.id != doc.id) {
                    bmp.recycle()
                    return@launch
                }
                _uiState.update { it.copy(currentPageBitmap = bmp, isRenderingPage = false) }
            }
    }

    companion object {
        private const val KEY_DOC_ID = "editor_active_doc_id"
        private const val KEY_PAGE_INDEX = "editor_page_index"
        private const val KEY_ZOOM_SCALE = "editor_zoom_scale"
        private const val KEY_SELECTED_TOOL = "editor_selected_tool"
    }
}

private inline fun CoroutineScope.launchEditorMutation(
    uiState: MutableStateFlow<EditorUiState>,
    fallbackMessage: String,
    crossinline block: suspend () -> Unit,
) {
    launch {
        runCatching { block() }
            .onSuspendFailure { err ->
                uiState.update { it.copy(statusMessage = err.message ?: fallbackMessage) }
            }
    }
}

private fun Float.finiteOr(fallback: Float): Float = if (isFinite()) this else fallback

private fun FormAnnotation.toPendingPlacement(): PendingTextPlacement = PendingTextPlacement(
    pageIndex = pageIndex,
    xNorm = xNorm,
    yNorm = yNorm,
    existingAnnotation = this,
)

private fun FormAnnotation.movedBy(
    dxNorm: Float,
    dyNorm: Float,
): FormAnnotation {
    val maxX = (1f - widthNorm.finiteOr(0.1f)).coerceIn(0.02f, 0.96f)
    val maxY = (1f - heightNorm.finiteOr(0.05f)).coerceIn(0.02f, 0.96f)
    return copy(
        xNorm = (xNorm.finiteOr(0.1f) + dxNorm.finiteOr(0f)).coerceIn(0.02f, maxX),
        yNorm = (yNorm.finiteOr(0.1f) + dyNorm.finiteOr(0f)).coerceIn(0.02f, maxY),
    )
}

private fun buildCommittedText(
    pending: PendingTextPlacement?,
    doc: FormDocument?,
    action: EditorAction.CommitTextAnnotation,
): FormAnnotation? {
    val clean = action.text.trim()
    return if (pending != null && doc != null && clean.isNotBlank()) {
        EditorAnnotationBuilder.buildTextAnnotation(
            doc.id,
            pending,
            clean,
            action.inkColorHex,
            action.fontSizeSp,
        )
    } else {
        null
    }
}

private inline fun List<DetectedFormField>.updateField(
    fieldId: String,
    transform: (DetectedFormField) -> DetectedFormField,
): List<DetectedFormField> = map { if (it.id == fieldId) transform(it) else it }

private fun CoroutineScope.launchApplyDetectedFields(
    uiState: MutableStateFlow<EditorUiState>,
    repository: InkFormRepository,
    doc: FormDocument,
    action: EditorAction.ApplyDetectedFields,
    appContext: Context?,
) {
    val fields = uiState.value.detectedFields
    launch {
        runCatching {
            repository.applyDetectedFields(doc, fields, action.defaultInkHex, action.activeSignatureId)
        }.onSuccess { count ->
            val msg =
                appContext.localizedString(
                    R.string.status_editor_autofilled_format,
                    "Auto-filled $count field(s) on page",
                    count,
                )
            uiState.update {
                it.copy(
                    showDetectedFieldsSheet = false,
                    statusMessage = msg,
                )
            }
        }.onSuspendFailure { err ->
            val fallback = appContext.localizedString(R.string.status_editor_autofill_error, "Auto-fill failed")
            uiState.update {
                it.copy(showDetectedFieldsSheet = false, statusMessage = err.message ?: fallback)
            }
        }
    }
}
