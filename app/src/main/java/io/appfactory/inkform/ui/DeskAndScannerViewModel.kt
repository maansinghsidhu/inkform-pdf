package io.appfactory.inkform.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.inkform.data.BatchPacketRequest
import io.appfactory.inkform.data.FormPacketService
import io.appfactory.inkform.data.InkFormRepository
import io.appfactory.inkform.data.pdf.TempScanCache
import io.appfactory.inkform.data.vision.PaperBitmapDecoder
import io.appfactory.inkform.data.vision.PaperFormImageProcessor
import io.appfactory.inkform.domain.demo.DemoFormCatalog
import io.appfactory.inkform.domain.model.FormDocument
import io.appfactory.inkform.domain.model.PaperCleanupMode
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
            processImageUri(action.context.applicationContext, action.uri)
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
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isProcessingScan = false, statusMessage = err.message ?: "Scan cleanup failed")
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
                launchGuarded("Unable to open form template") {
                    val doc = repository.openOrCreateDemoForm(action.template)
                    action.onOpened(doc.id)
                }
            is DeskAction.ImportPdf -> importPdf(action.context.applicationContext, action.uri, action.onOpened)
            is DeskAction.ExportDocument -> exportDoc(action.document, action.includeAuditFooter)
            is DeskAction.DismissExportInfo -> _uiState.update { it.copy(lastExportInfo = null) }
            is DeskAction.RunBatchPacket -> runBatchPacket(action)
            is DeskAction.DismissBatchResult -> _uiState.update { it.copy(lastBatchResult = null) }
            is DeskAction.DeleteDocument ->
                launchGuarded("Unable to delete document") { packetService.deleteDocument(action.docId) }
            is DeskAction.OpenMostRecentOrDefault ->
                launchGuarded("Unable to open form") {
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
        appContext: Context,
        uri: Uri,
        onOpened: (String) -> Unit,
    ) {
        launchGuarded("Failed to import PDF") {
            val name = withContext(Dispatchers.IO) { resolvePdfDisplayName(appContext, uri) } ?: "Imported PDF"
            val doc = repository.importPdfDocument(uri, name)
            onOpened(doc.id)
        }
    }

    private fun processImageUri(
        appContext: Context,
        uri: Uri,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingScan = true) }
            runCatching {
                val bitmap = PaperBitmapDecoder.decodeFromUri(appContext, uri)
                    ?: error("Could not decode selected image.")
                rawScanBitmap = bitmap
                val cleaned = PaperFormImageProcessor.cleanPaperScan(bitmap, _uiState.value.selectedCleanupMode)
                val tempPath = tempScanCache?.let { runCatching { it.savePreview(cleaned) }.getOrNull() }
                cleaned to tempPath
            }.onSuccess { (cleaned, tempPath) ->
                savedStateHandle[KEY_TAB] = AppTab.SCANNER.name
                savedStateHandle[KEY_PENDING_SCAN_PATH] = tempPath
                _uiState.update {
                    it.copy(
                        currentTab = AppTab.SCANNER,
                        scannedPreviewBitmap = cleaned,
                        isProcessingScan = false,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isProcessingScan = false, statusMessage = err.message ?: "Could not decode image")
                }
            }
        }
    }

    private fun processBitmap(rawBitmap: Bitmap) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingScan = true) }
            runCatching {
                rawScanBitmap = rawBitmap
                val cleaned = PaperFormImageProcessor.cleanPaperScan(rawBitmap, _uiState.value.selectedCleanupMode)
                val tempPath = tempScanCache?.let { runCatching { it.savePreview(cleaned) }.getOrNull() }
                cleaned to tempPath
            }.onSuccess { (cleaned, tempPath) ->
                savedStateHandle[KEY_PENDING_SCAN_PATH] = tempPath
                _uiState.update { it.copy(scannedPreviewBitmap = cleaned, isProcessingScan = false) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isProcessingScan = false, statusMessage = err.message ?: "Scan cleanup failed")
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
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isProcessingScan = false, statusMessage = err.message ?: "Unable to save scan")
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
            }.onFailure { err ->
                _uiState.update { it.copy(isExporting = false, statusMessage = err.message ?: "PDF export failed") }
            }
        }
    }

    private fun runBatchPacket(action: DeskAction.RunBatchPacket) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningBatch = true) }
            runCatching {
                packetService.runBatchPacketAutoFill(
                    BatchPacketRequest(
                        packetTitle = "Onboarding & Lease Packet",
                        templates = DemoFormCatalog.allTemplates,
                        profile = action.profile,
                        todayFormatted = action.todayFormatted,
                        defaultInkHex = action.defaultInkHex,
                        activeSignatureId = action.activeSignatureId,
                    ),
                )
            }.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        isRunningBatch = false,
                        lastBatchResult = result,
                        statusMessage =
                        "Batch filled ${result.totalFieldsApplied} fields across " +
                            "${result.documentsUpdated} forms",
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isRunningBatch = false, statusMessage = err.message ?: "Batch fill failed") }
            }
        }
    }

    private inline fun launchGuarded(
        fallbackError: String,
        crossinline block: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            runCatching { block() }
                .onFailure { err ->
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
