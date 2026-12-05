package io.appfactory.inkform.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.inkform.R
import io.appfactory.inkform.data.BatchPacketRequest
import io.appfactory.inkform.data.FormPacketService
import io.appfactory.inkform.data.InkFormRepository
import io.appfactory.inkform.data.pdf.TempScanCache
import io.appfactory.inkform.data.vision.PaperBitmapDecoder
import io.appfactory.inkform.data.vision.PaperFormImageProcessor
import io.appfactory.inkform.domain.demo.DemoFormCatalog
import io.appfactory.inkform.domain.model.FormDocument
import io.appfactory.inkform.domain.model.PaperCleanupMode
import io.appfactory.inkform.platform.localizedString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DeskAndScannerViewModel(
    private val repository: InkFormRepository,
    private val packetService: FormPacketService,
    private val tempScanCache: TempScanCache? = null,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val appContext: Context? = null,
) : ViewModel() {
    private val initialTab =
        savedStateHandle
            .get<String>(KEY_TAB)
            ?.let { raw -> runCatching { AppTab.valueOf(raw) }.getOrNull() }
            ?: AppTab.DESK

    private val initialCleanupMode =
        savedStateHandle
            .get<String>(KEY_CLEANUP_MODE)
            ?.let { raw -> runCatching { PaperCleanupMode.valueOf(raw) }.getOrNull() }
            ?: PaperCleanupMode.VELLUM_CLEAN

    private val _uiState =
        MutableStateFlow(
            DeskUiState(
                currentTab = initialTab,
                selectedCleanupMode = initialCleanupMode,
            ),
        )
    val uiState: StateFlow<DeskUiState> = _uiState.asStateFlow()

    private var rawScanBitmap: Bitmap? = null

    init {
        viewModelScope.launch {
            repository.documentsFlow.collect { docs ->
                _uiState.update { it.copy(documents = docs) }
            }
        }
        val pendingPath = savedStateHandle.get<String>(KEY_PENDING_SCAN_PATH)
        if (pendingPath != null && tempScanCache != null) {
            viewModelScope.launch {
                val restored = runCatching { tempScanCache.loadPreview(pendingPath) }.getOrNull()
                if (restored != null) {
                    rawScanBitmap = restored
                    _uiState.update { it.copy(scannedPreviewBitmap = restored) }
                } else {
                    savedStateHandle[KEY_PENDING_SCAN_PATH] = null
                }
            }
        }
    }

    fun onAction(action: DeskAction) {
        if (!handleScannerAction(action)) {
            handleDeskAction(action)
        }
    }

    private fun handleScannerAction(action: DeskAction): Boolean = when (action) {
        is DeskAction.ProcessImageUri -> {
            val ctx = action.context.applicationContext
            val msg = appContext.localizedString(R.string.status_scan_decode_error, "Could not decode selected image")
            launchGuarded(msg) {
                val bitmap =
                    withContext(Dispatchers.IO) { PaperBitmapDecoder.decodeFromUri(ctx, action.uri) }
                        ?: error(msg)
                processBitmap(bitmap, switchToScanner = true)
            }
            true
        }
        is DeskAction.SetCapturedBitmap -> {
            processBitmap(action.bitmap)
            true
        }
        is DeskAction.SetCleanupMode -> {
            setCleanupMode(action.mode)
            true
        }
        is DeskAction.ConfirmScan -> {
            confirmScan(action.title, action.onOpened)
            true
        }
        is DeskAction.DiscardScan -> {
            tempScanCache?.clearPreview(savedStateHandle.get<String>(KEY_PENDING_SCAN_PATH))
            savedStateHandle[KEY_PENDING_SCAN_PATH] = null
            rawScanBitmap = null
            _uiState.update { it.copy(scannedPreviewBitmap = null) }
            true
        }
        else -> false
    }

    private fun setCleanupMode(mode: PaperCleanupMode) {
        savedStateHandle[KEY_CLEANUP_MODE] = mode.name
        _uiState.update { it.copy(selectedCleanupMode = mode) }
        val raw = rawScanBitmap ?: return
        if (raw.isRecycled) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingScan = true) }
            runCatching {
                val cleaned = PaperFormImageProcessor.cleanPaperScan(raw, mode)
                val tempPath = tempScanCache?.let { runCatching { it.savePreview(cleaned) }.getOrNull() }
                cleaned to tempPath
            }.onSuccess { (cleaned, tempPath) ->
                savedStateHandle[KEY_PENDING_SCAN_PATH] = tempPath
                _uiState.update { it.copy(scannedPreviewBitmap = cleaned, isProcessingScan = false) }
            }.onSuspendFailure { err ->
                val fallback = appContext.localizedString(R.string.status_scan_cleanup_error, "Scan cleanup failed")
                _uiState.update {
                    it.copy(isProcessingScan = false, statusMessage = err.message ?: fallback)
                }
            }
        }
    }

    private fun handleDeskAction(action: DeskAction) {
        when (action) {
            is DeskAction.SelectTab -> {
                savedStateHandle[KEY_TAB] = action.tab.name
                _uiState.update { it.copy(currentTab = action.tab) }
            }
            is DeskAction.OpenDemoForm ->
                launchGuarded(
                    appContext.localizedString(R.string.status_desk_open_form_error, "Unable to open form template"),
                ) {
                    val doc = repository.openOrCreateDemoForm(action.template)
                    action.onOpened(doc.id)
                }
            is DeskAction.ImportPdf -> importPdf(action.context.applicationContext, action.uri, action.onOpened)
            is DeskAction.ExportDocument -> exportDoc(action.document, action.includeAuditFooter)
            is DeskAction.DismissExportInfo -> _uiState.update { it.copy(lastExportInfo = null) }
            is DeskAction.RunBatchPacket -> runBatchPacket(action)
            is DeskAction.DismissBatchResult -> _uiState.update { it.copy(lastBatchResult = null) }
            is DeskAction.DeleteDocument ->
                launchGuarded(
                    appContext.localizedString(R.string.status_desk_delete_doc_error, "Unable to delete document"),
                ) { packetService.deleteDocument(action.docId) }
            is DeskAction.OpenMostRecentOrDefault ->
                launchGuarded(
                    appContext.localizedString(R.string.status_desk_open_recent_error, "Unable to open form"),
                ) {
                    val recent = packetService.getMostRecentDocumentId()
                    val targetId = recent ?: repository.openOrCreateDemoForm(DemoFormCatalog.allTemplates.first()).id
                    action.onOpened(targetId)
                }
            is DeskAction.ReportStatus -> _uiState.update { it.copy(statusMessage = action.message) }
            is DeskAction.ClearStatus -> _uiState.update { it.copy(statusMessage = null) }
            else -> Unit
        }
    }

    private fun importPdf(
        ctx: Context,
        uri: Uri,
        onOpened: (String) -> Unit,
    ) {
        launchGuarded(appContext.localizedString(R.string.status_desk_import_pdf_error, "Failed to import PDF")) {
            val name = withContext(Dispatchers.IO) { resolvePdfDisplayName(ctx, uri) } ?: "Imported PDF"
            val doc = repository.importPdfDocument(uri, name)
            onOpened(doc.id)
        }
    }

    private fun processBitmap(
        rawBitmap: Bitmap,
        switchToScanner: Boolean = false,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingScan = true) }
            runCatching {
                rawScanBitmap = rawBitmap
                val cleaned = PaperFormImageProcessor.cleanPaperScan(rawBitmap, _uiState.value.selectedCleanupMode)
                val tempPath = tempScanCache?.let { runCatching { it.savePreview(cleaned) }.getOrNull() }
                cleaned to tempPath
            }.onSuccess { (cleaned, tempPath) ->
                if (switchToScanner) {
                    savedStateHandle[KEY_TAB] = AppTab.SCANNER.name
                }
                savedStateHandle[KEY_PENDING_SCAN_PATH] = tempPath
                _uiState.update {
                    it.copy(
                        currentTab = if (switchToScanner) AppTab.SCANNER else it.currentTab,
                        scannedPreviewBitmap = cleaned,
                        isProcessingScan = false,
                    )
                }
            }.onSuspendFailure { err ->
                val fallback = appContext.localizedString(R.string.status_scan_cleanup_error, "Scan cleanup failed")
                _uiState.update {
                    it.copy(isProcessingScan = false, statusMessage = err.message ?: fallback)
                }
            }
        }
    }

    private fun confirmScan(
        title: String,
        onOpened: (String) -> Unit,
    ) {
        val bitmap = _uiState.value.scannedPreviewBitmap ?: return
        if (_uiState.value.isProcessingScan) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingScan = true) }
            runCatching {
                repository.saveScannedPaperForm(
                    rawBitmap = bitmap,
                    title = title,
                    cleanupMode = _uiState.value.selectedCleanupMode,
                    alreadyCleaned = true,
                )
            }.onSuccess { doc ->
                tempScanCache?.clearPreview(savedStateHandle.get<String>(KEY_PENDING_SCAN_PATH))
                savedStateHandle[KEY_PENDING_SCAN_PATH] = null
                rawScanBitmap = null
                savedStateHandle[KEY_TAB] = AppTab.DESK.name
                _uiState.update {
                    it.copy(
                        scannedPreviewBitmap = null,
                        currentTab = AppTab.DESK,
                        isProcessingScan = false,
                    )
                }
                onOpened(doc.id)
            }.onSuspendFailure { err ->
                val fallback = appContext.localizedString(R.string.status_scan_save_error, "Unable to save scan")
                _uiState.update {
                    it.copy(isProcessingScan = false, statusMessage = err.message ?: fallback)
                }
            }
        }
    }

    private fun exportDoc(
        document: FormDocument,
        includeAuditFooter: Boolean,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            runCatching {
                packetService.exportFlattenedPdf(document, includeAuditFooter)
            }.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        lastExportInfo =
                        ExportedPdfInfo(
                            documentTitle = document.title,
                            filePath = result.file.absolutePath,
                            fileName = result.file.name,
                            sha256Hex = result.sha256Hex,
                            pageCount = result.pageCount,
                            includesAuditFooter = includeAuditFooter,
                        ),
                    )
                }
            }.onSuspendFailure { err ->
                val fallback = appContext.localizedString(R.string.status_desk_export_error, "PDF export failed")
                _uiState.update { it.copy(isExporting = false, statusMessage = err.message ?: fallback) }
            }
        }
    }

    private fun runBatchPacket(action: DeskAction.RunBatchPacket) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningBatch = true) }
            val packetTitle =
                appContext.localizedString(R.string.status_desk_batch_packet_title, "Onboarding & Lease Packet")
            runCatching {
                packetService.runBatchPacketAutoFill(
                    BatchPacketRequest(
                        packetTitle = packetTitle,
                        templates = DemoFormCatalog.allTemplates,
                        profile = action.profile,
                        todayFormatted = action.todayFormatted,
                        defaultInkHex = action.defaultInkHex,
                        activeSignatureId = action.activeSignatureId,
                    ),
                )
            }.onSuccess { result ->
                val msg =
                    appContext.localizedString(
                        R.string.status_desk_batch_filled_format,
                        "Batch filled ${result.totalFieldsApplied} fields across " +
                            "${result.documentsUpdated} forms",
                        result.totalFieldsApplied,
                        result.documentsUpdated,
                    )
                _uiState.update {
                    it.copy(
                        isRunningBatch = false,
                        lastBatchResult = result,
                        statusMessage = msg,
                    )
                }
            }.onSuspendFailure { err ->
                val fallback = appContext.localizedString(R.string.status_desk_batch_error, "Batch fill failed")
                _uiState.update { it.copy(isRunningBatch = false, statusMessage = err.message ?: fallback) }
            }
        }
    }

    private inline fun launchGuarded(
        fallbackError: String,
        crossinline block: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            runCatching { block() }
                .onSuspendFailure { err ->
                    _uiState.update { it.copy(statusMessage = err.message ?: fallbackError) }
                }
        }
    }

    companion object {
        private const val KEY_TAB = "desk_current_tab"
        private const val KEY_PENDING_SCAN_PATH = "desk_pending_scan_path"
        private const val KEY_CLEANUP_MODE = "desk_cleanup_mode"
    }
}

private fun resolvePdfDisplayName(
    context: Context,
    uri: Uri,
): String? = runCatching {
    context.contentResolver
        .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
}.getOrNull() ?: uri.lastPathSegment
