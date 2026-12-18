package com.example.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlphaFillColor
import com.example.data.AppThemeMode
import com.example.data.CompressionSummary
import com.example.data.ImageOutputFormat
import com.example.data.LibraryFileItem
import com.example.data.LibraryFilter
import com.example.data.LibrarySort
import com.example.data.PdfCompressionPreset
import com.example.data.PdfMargin
import com.example.data.PdfPageSize
import com.example.data.PdfSecurityMode
import com.example.data.PreferencesRepository
import com.example.data.SelectedImageItem
import com.example.data.SelectedPdfItem
import com.example.data.SplitPdfPart
import com.example.data.StudioTool
import com.example.data.UserPreferences
import com.example.engine.OfflineMediaEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

@Immutable
data class ProcessingProgress(
    val isProcessing: Boolean = false,
    val label: String = "",
    val current: Int = 0,
    val total: Int = 0
)

@Immutable
data class ToolResult(
    val title: String,
    val summary: String,
    val createdItems: List<LibraryFileItem>,
    val compressionSummary: CompressionSummary? = null
)

@Immutable
data class LeafPdfUiState(
    val selectedTab: Int = 0,
    val activeTool: StudioTool? = null,
    val preferences: UserPreferences = UserPreferences(),
    val libraryFiles: List<LibraryFileItem> = emptyList(),
    val filteredLibraryFiles: List<LibraryFileItem> = emptyList(),
    val libraryFilter: LibraryFilter = LibraryFilter.ALL,
    val librarySort: LibrarySort = LibrarySort.NEWEST,
    val librarySearchQuery: String = "",
    val previewItem: LibraryFileItem? = null,
    val previewPdfPages: List<Bitmap> = emptyList(),
    val isLoadingPreviewPages: Boolean = false,
    val selectedImages: List<SelectedImageItem> = emptyList(),
    val selectedPdfs: List<SelectedPdfItem> = emptyList(),
    val pdfOutputName: String = "",
    val pdfPageSize: PdfPageSize = PdfPageSize.A4,
    val pdfMargin: PdfMargin = PdfMargin.COMPACT,
    val pdfQuality: Int = 85,
    val convertFormat: ImageOutputFormat = ImageOutputFormat.PNG,
    val convertQuality: Int = 90,
    val alphaFillColor: AlphaFillColor = AlphaFillColor.WHITE,
    val convertBaseName: String = "",
    val extractFormat: ImageOutputFormat = ImageOutputFormat.PNG,
    val extractHighDpi: Boolean = true,
    val compressScalePercent: Int = 75,
    val compressQuality: Int = 75,
    val compressFormat: ImageOutputFormat = ImageOutputFormat.JPG,
    val mergeOutputName: String = "",
    val splitPdfCountInput: String = "2",
    val splitPdfParts: List<SplitPdfPart> = emptyList(),
    val compressPdfPreset: PdfCompressionPreset = PdfCompressionPreset.BALANCED,
    val compressPdfOutputName: String = "",
    val pdfSecurityMode: PdfSecurityMode = PdfSecurityMode.LOCK,
    val pdfPassword: String = "",
    val pdfConfirmPassword: String = "",
    val pdfAllowPrinting: Boolean = true,
    val pdfProtectOutputName: String = "",
    val pendingSharedPdf: SelectedPdfItem? = null,
    val progress: ProcessingProgress = ProcessingProgress(),
    val toolResult: ToolResult? = null,
    val snackbarMessage: String? = null,
    val totalPdfsCount: Int = 0,
    val totalImagesCount: Int = 0,
    val totalStorageBytes: Long = 0L
)

private data class LibraryQueryInputs(
    val items: List<LibraryFileItem>,
    val filter: LibraryFilter,
    val sort: LibrarySort,
    val query: String
)

private data class ComputedLibrarySnapshot(
    val filtered: List<LibraryFileItem>,
    val totalPdfsCount: Int,
    val totalImagesCount: Int,
    val totalStorageBytes: Long
)

class LeafPdfViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = OfflineMediaEngine(application.applicationContext)
    private val prefsRepo = PreferencesRepository(application.applicationContext)

    private val _state = MutableStateFlow(LeafPdfUiState())

    private val librarySnapshotFlow = _state
        .map { state ->
            LibraryQueryInputs(
                items = state.libraryFiles,
                filter = state.libraryFilter,
                sort = state.librarySort,
                query = state.librarySearchQuery
            )
        }
        .distinctUntilChanged()
        .map { inputs ->
            val filtered = filterAndSort(
                items = inputs.items,
                filter = inputs.filter,
                sort = inputs.sort,
                query = inputs.query
            )
            var pdfs = 0
            var images = 0
            var bytes = 0L
            for (item in inputs.items) {
                if (item.isPdf) pdfs++ else images++
                bytes += item.sizeBytes
            }
            ComputedLibrarySnapshot(
                filtered = filtered,
                totalPdfsCount = pdfs,
                totalImagesCount = images,
                totalStorageBytes = bytes
            )
        }
        .flowOn(Dispatchers.Default)

    val uiState: StateFlow<LeafPdfUiState> = combine(
        _state,
        prefsRepo.preferencesFlow,
        librarySnapshotFlow
    ) { state, prefs, snapshot ->
        state.copy(
            preferences = prefs,
            filteredLibraryFiles = snapshot.filtered,
            totalPdfsCount = snapshot.totalPdfsCount,
            totalImagesCount = snapshot.totalImagesCount,
            totalStorageBytes = snapshot.totalStorageBytes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LeafPdfUiState()
    )

    init {
        refreshLibrary()
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                if (_state.value.activeTool == null) {
                    _state.update {
                        it.copy(
                            pdfPageSize = prefs.defaultPageSize,
                            pdfMargin = prefs.defaultMargin,
                            pdfQuality = prefs.defaultQuality
                        )
                    }
                }
            }
        }
    }

    fun selectTab(index: Int) {
        _state.update { it.copy(selectedTab = index) }
    }

    fun openTool(tool: StudioTool) {
        val prefs = uiState.value.preferences
        _state.update {
            it.copy(
                activeTool = tool,
                selectedImages = emptyList(),
                selectedPdfs = emptyList(),
                toolResult = null,
                pdfOutputName = "",
                convertBaseName = "",
                mergeOutputName = "",
                splitPdfCountInput = "2",
                splitPdfParts = emptyList(),
                compressPdfPreset = PdfCompressionPreset.BALANCED,
                compressPdfOutputName = "",
                pdfPassword = "",
                pdfConfirmPassword = "",
                pdfProtectOutputName = "",
                pdfSecurityMode = PdfSecurityMode.LOCK,
                pdfAllowPrinting = true,
                pdfPageSize = prefs.defaultPageSize,
                pdfMargin = prefs.defaultMargin,
                pdfQuality = prefs.defaultQuality,
                progress = ProcessingProgress()
            )
        }
    }

    fun switchImageToolPreservingSelection(targetTool: StudioTool) {
        val keptImages = uiState.value.selectedImages
        openTool(targetTool)
        if (keptImages.isNotEmpty()) {
            _state.update { it.copy(selectedImages = keptImages) }
        }
    }

    fun closeTool() {
        _state.update {
            it.copy(
                activeTool = null,
                selectedImages = emptyList(),
                selectedPdfs = emptyList(),
                splitPdfCountInput = "2",
                splitPdfParts = emptyList(),
                toolResult = null,
                pdfPassword = "",
                pdfConfirmPassword = "",
                progress = ProcessingProgress()
            )
        }
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            val files = engine.loadLibraryFiles()
            _state.update { it.copy(libraryFiles = files) }
        }
    }

    fun setLibraryFilter(filter: LibraryFilter) {
        _state.update { it.copy(libraryFilter = filter) }
    }

    fun setLibrarySort(sort: LibrarySort) {
        _state.update { it.copy(librarySort = sort) }
    }

    fun setLibrarySearchQuery(query: String) {
        _state.update { it.copy(librarySearchQuery = query) }
    }

    fun consumeSnackbar() {
        _state.update { it.copy(snackbarMessage = null) }
    }

    fun addImagesFromUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val inspected = uris.mapNotNull { engine.inspectImageUri(it) }
            if (inspected.isEmpty()) {
                _state.update { it.copy(snackbarMessage = "Could not read selected image(s).") }
                return@launch
            }
            _state.update { state ->
                state.copy(
                    selectedImages = state.selectedImages + inspected,
                    toolResult = null
                )
            }
        }
    }

    fun moveSelectedImage(index: Int, delta: Int) {
        _state.update { state ->
            val list = state.selectedImages.toMutableList()
            val target = index + delta
            if (index !in list.indices || target !in list.indices) return@update state
            val item = list.removeAt(index)
            list.add(target, item)
            state.copy(selectedImages = list)
        }
    }

    fun rotateSelectedImage(id: String) {
        _state.update { state ->
            state.copy(
                selectedImages = state.selectedImages.map {
                    if (it.id == id) it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360) else it
                }
            )
        }
    }

    fun removeSelectedImage(id: String) {
        _state.update { state ->
            state.copy(selectedImages = state.selectedImages.filterNot { it.id == id })
        }
    }

    fun clearSelectedImages() {
        _state.update { it.copy(selectedImages = emptyList(), toolResult = null) }
    }

    fun addPdfsFromUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val inspected = uris.mapNotNull { engine.inspectPdfUri(it) }
            if (inspected.isEmpty()) {
                _state.update { it.copy(snackbarMessage = "Could not open selected PDF.") }
                return@launch
            }
            val currentTool = _state.value.activeTool
            if (currentTool != StudioTool.PROTECT_PDF && inspected.any { it.isEncrypted }) {
                _state.update {
                    it.copy(snackbarMessage = "Password-protected PDFs must be unlocked in Lock / Unlock PDF first.")
                }
                return@launch
            }
            _state.update { state ->
                val isSinglePdfTool = state.activeTool == StudioTool.PDF_TO_IMAGES ||
                    state.activeTool == StudioTool.PROTECT_PDF ||
                    state.activeTool == StudioTool.COMPRESS_PDF ||
                    state.activeTool == StudioTool.SPLIT_PDF
                val updated = if (isSinglePdfTool) {
                    listOf(inspected.first())
                } else {
                    state.selectedPdfs + inspected
                }
                val nextMode = if (state.activeTool == StudioTool.PROTECT_PDF && inspected.first().isEncrypted) {
                    PdfSecurityMode.UNLOCK
                } else {
                    state.pdfSecurityMode
                }
                val firstPdf = updated.firstOrNull()
                val nextSplitParts = if (state.activeTool == StudioTool.SPLIT_PDF && firstPdf != null) {
                    buildEvenSplitParts(firstPdf.pageCount, count = 2)
                } else {
                    state.splitPdfParts
                }
                state.copy(
                    selectedPdfs = updated,
                    pdfSecurityMode = nextMode,
                    splitPdfCountInput = if (state.activeTool == StudioTool.SPLIT_PDF) "2" else state.splitPdfCountInput,
                    splitPdfParts = nextSplitParts,
                    toolResult = null
                )
            }
        }
    }

    fun addLibraryPdfToTool(item: LibraryFileItem) {
        if (!item.isPdf) return
        val uri = engine.getUriForFile(item.filePath)
        addPdfsFromUris(listOf(uri))
    }

    fun moveSelectedPdf(index: Int, delta: Int) {
        _state.update { state ->
            val list = state.selectedPdfs.toMutableList()
            val target = index + delta
            if (index !in list.indices || target !in list.indices) return@update state
            val item = list.removeAt(index)
            list.add(target, item)
            state.copy(selectedPdfs = list)
        }
    }

    fun removeSelectedPdf(id: String) {
        _state.update { state ->
            state.copy(selectedPdfs = state.selectedPdfs.filterNot { it.id == id })
        }
    }

    fun updatePdfOutputName(value: String) = _state.update { it.copy(pdfOutputName = value) }
    fun updatePdfPageSize(size: PdfPageSize) = _state.update { it.copy(pdfPageSize = size) }
    fun updatePdfMargin(margin: PdfMargin) = _state.update { it.copy(pdfMargin = margin) }
    fun updatePdfQuality(quality: Int) = _state.update { it.copy(pdfQuality = quality) }

    fun updateConvertFormat(format: ImageOutputFormat) = _state.update { it.copy(convertFormat = format) }
    fun updateConvertQuality(quality: Int) = _state.update { it.copy(convertQuality = quality) }
    fun updateAlphaFillColor(color: AlphaFillColor) = _state.update { it.copy(alphaFillColor = color) }
    fun updateConvertBaseName(name: String) = _state.update { it.copy(convertBaseName = name) }

    fun updateExtractFormat(format: ImageOutputFormat) = _state.update { it.copy(extractFormat = format) }
    fun updateExtractHighDpi(highDpi: Boolean) = _state.update { it.copy(extractHighDpi = highDpi) }

    fun updateCompressScale(percent: Int) = _state.update { it.copy(compressScalePercent = percent) }
    fun updateCompressQuality(quality: Int) = _state.update { it.copy(compressQuality = quality) }
    fun updateCompressFormat(format: ImageOutputFormat) = _state.update { it.copy(compressFormat = format) }

    fun updateMergeOutputName(name: String) = _state.update { it.copy(mergeOutputName = name) }

    fun updateSplitPdfCountInput(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }.take(2)
        val totalPages = uiState.value.selectedPdfs.firstOrNull()?.pageCount ?: 0
        val maxParts = totalPages.coerceAtMost(30)
        val parsed = digitsOnly.toIntOrNull()
        _state.update { state ->
            val updatedParts = if (totalPages >= 2 && parsed != null && parsed >= 2) {
                val clampedCount = parsed.coerceIn(2, maxParts.coerceAtLeast(2))
                buildEvenSplitParts(totalPages, clampedCount)
            } else {
                state.splitPdfParts
            }
            val effectiveInput = if (totalPages >= 2 && parsed != null && parsed > maxParts) {
                maxParts.toString()
            } else {
                digitsOnly
            }
            state.copy(
                splitPdfCountInput = effectiveInput,
                splitPdfParts = updatedParts,
                toolResult = null
            )
        }
    }

    fun stepSplitPdfCount(delta: Int) {
        val totalPages = uiState.value.selectedPdfs.firstOrNull()?.pageCount ?: return
        if (totalPages < 2) return
        val maxParts = totalPages.coerceAtMost(30)
        val currentCount = uiState.value.splitPdfParts.size.coerceAtLeast(2)
        val nextCount = (currentCount + delta).coerceIn(2, maxParts)
        _state.update {
            it.copy(
                splitPdfCountInput = nextCount.toString(),
                splitPdfParts = buildEvenSplitParts(totalPages, nextCount),
                toolResult = null
            )
        }
    }

    fun splitAllPagesIndividually() {
        val totalPages = uiState.value.selectedPdfs.firstOrNull()?.pageCount ?: return
        if (totalPages < 2) return
        val count = totalPages.coerceAtMost(30)
        val parts = (1..count).map { pageNum ->
            SplitPdfPart(
                id = UUID.randomUUID().toString(),
                singlePageOnly = true,
                fromPageInput = pageNum.toString(),
                toPageInput = pageNum.toString()
            )
        }
        _state.update {
            it.copy(
                splitPdfCountInput = count.toString(),
                splitPdfParts = parts,
                toolResult = null
            )
        }
    }

    fun autoDistributeSplitParts() {
        val totalPages = uiState.value.selectedPdfs.firstOrNull()?.pageCount ?: return
        if (totalPages < 2) return
        val maxParts = totalPages.coerceAtMost(30)
        val count = (uiState.value.splitPdfCountInput.toIntOrNull() ?: uiState.value.splitPdfParts.size)
            .coerceIn(2, maxParts)
        _state.update {
            it.copy(
                splitPdfCountInput = count.toString(),
                splitPdfParts = buildEvenSplitParts(totalPages, count),
                toolResult = null
            )
        }
    }

    fun toggleSplitPartSinglePage(partId: String, singlePageOnly: Boolean) {
        _state.update { state ->
            state.copy(
                splitPdfParts = state.splitPdfParts.map { part ->
                    if (part.id != partId) part
                    else {
                        val syncedTo = if (!singlePageOnly && part.toPageInput.isBlank()) {
                            part.fromPageInput
                        } else if (!singlePageOnly &&
                            (part.toPageInput.toIntOrNull() ?: 0) < (part.fromPageInput.toIntOrNull() ?: 1)
                        ) {
                            part.fromPageInput
                        } else {
                            part.toPageInput
                        }
                        part.copy(singlePageOnly = singlePageOnly, toPageInput = syncedTo)
                    }
                },
                toolResult = null
            )
        }
    }

    fun updateSplitPartFromPage(partId: String, value: String) {
        val digits = value.filter { it.isDigit() }.take(5)
        _state.update { state ->
            state.copy(
                splitPdfParts = state.splitPdfParts.map { part ->
                    if (part.id != partId) part
                    else part.copy(
                        fromPageInput = digits,
                        toPageInput = if (part.singlePageOnly) digits else part.toPageInput
                    )
                },
                toolResult = null
            )
        }
    }

    fun updateSplitPartToPage(partId: String, value: String) {
        val digits = value.filter { it.isDigit() }.take(5)
        _state.update { state ->
            state.copy(
                splitPdfParts = state.splitPdfParts.map { part ->
                    if (part.id != partId) part else part.copy(toPageInput = digits)
                },
                toolResult = null
            )
        }
    }

    fun updateSplitPartCustomName(partId: String, value: String) {
        _state.update { state ->
            state.copy(
                splitPdfParts = state.splitPdfParts.map { part ->
                    if (part.id != partId) part else part.copy(customName = value)
                },
                toolResult = null
            )
        }
    }

    fun updateCompressPdfPreset(preset: PdfCompressionPreset) = _state.update { it.copy(compressPdfPreset = preset) }
    fun updateCompressPdfOutputName(name: String) = _state.update { it.copy(compressPdfOutputName = name) }

    fun updatePdfSecurityMode(mode: PdfSecurityMode) = _state.update {
        it.copy(pdfSecurityMode = mode, pdfPassword = "", pdfConfirmPassword = "", toolResult = null)
    }
    fun updatePdfPassword(value: String) = _state.update { it.copy(pdfPassword = value) }
    fun updatePdfConfirmPassword(value: String) = _state.update { it.copy(pdfConfirmPassword = value) }
    fun updatePdfAllowPrinting(allow: Boolean) = _state.update { it.copy(pdfAllowPrinting = allow) }
    fun updatePdfProtectOutputName(name: String) = _state.update { it.copy(pdfProtectOutputName = name) }

    fun runImagesToPdf() {
        val current = uiState.value
        if (current.selectedImages.isEmpty() || current.progress.isProcessing) return

        viewModelScope.launch {
            _state.update {
                it.copy(
                    progress = ProcessingProgress(true, "Building PDF pages...", 0, current.selectedImages.size),
                    toolResult = null
                )
            }
            runCatching {
                engine.createPdfFromImages(
                    images = current.selectedImages,
                    outputName = current.pdfOutputName,
                    pageSize = current.pdfPageSize,
                    margin = current.pdfMargin,
                    quality = current.pdfQuality,
                    autoExport = current.preferences.autoExportToDeviceFolders
                ) { done, total ->
                    _state.update {
                        it.copy(progress = ProcessingProgress(true, "Rendering page $done of $total", done, total))
                    }
                }
            }.onSuccess { created ->
                refreshLibrary()
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        toolResult = ToolResult(
                            title = "PDF Created",
                            summary = "${created.pageCount} page(s) • ${formatFileSize(created.sizeBytes)}",
                            createdItems = listOf(created)
                        )
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        snackbarMessage = err.message ?: "Failed to create PDF."
                    )
                }
            }
        }
    }

    fun runConvertImages() {
        val current = uiState.value
        if (current.selectedImages.isEmpty() || current.progress.isProcessing) return

        viewModelScope.launch {
            _state.update {
                it.copy(
                    progress = ProcessingProgress(true, "Converting images...", 0, current.selectedImages.size),
                    toolResult = null
                )
            }
            runCatching {
                engine.convertImageFormat(
                    images = current.selectedImages,
                    targetFormat = current.convertFormat,
                    quality = current.convertQuality,
                    alphaFill = current.alphaFillColor,
                    baseNamePrefix = current.convertBaseName,
                    autoExport = current.preferences.autoExportToDeviceFolders
                ) { done, total ->
                    _state.update {
                        it.copy(progress = ProcessingProgress(true, "Converting $done of $total", done, total))
                    }
                }
            }.onSuccess { created ->
                refreshLibrary()
                val totalBytes = created.sumOf { it.sizeBytes }
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        toolResult = ToolResult(
                            title = "Converted to ${current.convertFormat.label}",
                            summary = "${created.size} file(s) • ${formatFileSize(totalBytes)} total",
                            createdItems = created
                        )
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        snackbarMessage = err.message ?: "Conversion failed."
                    )
                }
            }
        }
    }

    fun runExtractPdfToImages() {
        val current = uiState.value
        val pdf = current.selectedPdfs.firstOrNull() ?: return
        if (current.progress.isProcessing) return

        viewModelScope.launch {
            _state.update {
                it.copy(
                    progress = ProcessingProgress(true, "Extracting pages...", 0, pdf.pageCount),
                    toolResult = null
                )
            }
            runCatching {
                val stem = pdf.displayName.substringBeforeLast('.').ifBlank { "PDF" }
                engine.extractPdfToImages(
                    pdfUri = pdf.uri,
                    outputNamePrefix = stem,
                    targetFormat = current.extractFormat,
                    dpiScale = if (current.extractHighDpi) 2.8f else 1.8f,
                    quality = 92,
                    autoExport = current.preferences.autoExportToDeviceFolders
                ) { done, total ->
                    _state.update {
                        it.copy(progress = ProcessingProgress(true, "Rendering page $done of $total", done, total))
                    }
                }
            }.onSuccess { created ->
                refreshLibrary()
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        toolResult = ToolResult(
                            title = "Extracted ${created.size} Page(s)",
                            summary = "Saved as ${current.extractFormat.label} images",
                            createdItems = created
                        )
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        snackbarMessage = err.message ?: "Could not extract PDF pages."
                    )
                }
            }
        }
    }

    fun runCompressImages() {
        val current = uiState.value
        if (current.selectedImages.isEmpty() || current.progress.isProcessing) return

        val originalTotal = current.selectedImages.sumOf { it.sizeBytes }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    progress = ProcessingProgress(true, "Optimizing images...", 0, current.selectedImages.size),
                    toolResult = null
                )
            }
            runCatching {
                engine.compressAndResizeImages(
                    images = current.selectedImages,
                    scalePercent = current.compressScalePercent,
                    quality = current.compressQuality,
                    targetFormat = current.compressFormat,
                    autoExport = current.preferences.autoExportToDeviceFolders
                ) { done, total ->
                    _state.update {
                        it.copy(progress = ProcessingProgress(true, "Optimizing $done of $total", done, total))
                    }
                }
            }.onSuccess { created ->
                refreshLibrary()
                val outTotal = created.sumOf { it.sizeBytes }
                val summary = CompressionSummary(
                    originalBytes = originalTotal,
                    outputBytes = outTotal,
                    fileCount = created.size
                )
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        toolResult = ToolResult(
                            title = "Images Optimized",
                            summary = "${created.size} image(s) • ${formatFileSize(outTotal)}",
                            createdItems = created,
                            compressionSummary = summary
                        )
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        snackbarMessage = err.message ?: "Compression failed."
                    )
                }
            }
        }
    }

    fun runMergePdfs() {
        val current = uiState.value
        if (current.selectedPdfs.size < 2 || current.progress.isProcessing) return
        val totalPages = current.selectedPdfs.sumOf { it.pageCount }

        viewModelScope.launch {
            _state.update {
                it.copy(
                    progress = ProcessingProgress(true, "Merging PDFs...", 0, totalPages),
                    toolResult = null
                )
            }
            runCatching {
                engine.mergePdfs(
                    pdfs = current.selectedPdfs,
                    outputName = current.mergeOutputName,
                    autoExport = current.preferences.autoExportToDeviceFolders
                ) { done, total ->
                    _state.update {
                        it.copy(progress = ProcessingProgress(true, "Merging page $done of $total", done, total))
                    }
                }
            }.onSuccess { created ->
                refreshLibrary()
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        toolResult = ToolResult(
                            title = "PDFs Merged",
                            summary = "${created.pageCount} total pages • ${formatFileSize(created.sizeBytes)}",
                            createdItems = listOf(created)
                        )
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        snackbarMessage = err.message ?: "Could not merge selected PDFs."
                    )
                }
            }
        }
    }

    fun runSplitPdf() {
        val current = uiState.value
        val pdf = current.selectedPdfs.firstOrNull() ?: return
        if (current.progress.isProcessing || pdf.pageCount < 2) return

        val resolvedParts = mutableListOf<Pair<IntRange, String>>()
        for ((idx, part) in current.splitPdfParts.withIndex()) {
            val err = part.validationError(pdf.pageCount)
            if (err != null) {
                _state.update { it.copy(snackbarMessage = "PDF ${idx + 1}: $err") }
                return
            }
            val range = part.resolveRange(pdf.pageCount) ?: return
            resolvedParts += range to part.customName
        }
        if (resolvedParts.isEmpty()) return

        viewModelScope.launch {
            _state.update {
                it.copy(
                    progress = ProcessingProgress(true, "Splitting PDF...", 0, resolvedParts.size),
                    toolResult = null
                )
            }
            runCatching {
                engine.splitPdf(
                    pdfUri = pdf.uri,
                    parts = resolvedParts,
                    autoExport = current.preferences.autoExportToDeviceFolders
                ) { done, total ->
                    _state.update {
                        it.copy(progress = ProcessingProgress(true, "Creating PDF $done of $total...", done, total))
                    }
                }
            }.onSuccess { created ->
                refreshLibrary()
                val totalBytes = created.sumOf { it.sizeBytes }
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        toolResult = ToolResult(
                            title = "Split into ${created.size} PDFs",
                            summary = "${created.sumOf { f -> f.pageCount }} pages total • ${formatFileSize(totalBytes)}",
                            createdItems = created
                        )
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        snackbarMessage = err.message ?: "Could not split selected PDF."
                    )
                }
            }
        }
    }

    fun runCompressPdf() {
        val current = uiState.value
        val pdf = current.selectedPdfs.firstOrNull() ?: return
        if (current.progress.isProcessing) return

        viewModelScope.launch {
            _state.update {
                it.copy(
                    progress = ProcessingProgress(true, "Compressing PDF...", 0, pdf.pageCount.coerceAtLeast(1)),
                    toolResult = null
                )
            }
            runCatching {
                engine.compressPdf(
                    pdfUri = pdf.uri,
                    outputName = current.compressPdfOutputName,
                    preset = current.compressPdfPreset,
                    autoExport = current.preferences.autoExportToDeviceFolders
                ) { done, total ->
                    _state.update {
                        it.copy(progress = ProcessingProgress(true, "Optimizing page $done of $total", done, total))
                    }
                }
            }.onSuccess { (created, summary) ->
                refreshLibrary()
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        toolResult = ToolResult(
                            title = "PDF Compressed",
                            summary = "${created.pageCount} page(s) • ${formatFileSize(created.sizeBytes)}",
                            createdItems = listOf(created),
                            compressionSummary = summary
                        )
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        snackbarMessage = err.message ?: "Could not compress selected PDF."
                    )
                }
            }
        }
    }

    fun runProtectPdf() {
        val current = uiState.value
        val pdf = current.selectedPdfs.firstOrNull() ?: return
        if (current.progress.isProcessing) return

        val pass = current.pdfPassword
        if (pass.isBlank()) {
            _state.update { it.copy(snackbarMessage = "Please enter a password.") }
            return
        }
        if (current.pdfSecurityMode == PdfSecurityMode.LOCK && pass != current.pdfConfirmPassword) {
            _state.update { it.copy(snackbarMessage = "Passwords do not match.") }
            return
        }

        viewModelScope.launch {
            val isLock = current.pdfSecurityMode == PdfSecurityMode.LOCK
            _state.update {
                it.copy(
                    progress = ProcessingProgress(
                        isProcessing = true,
                        label = if (isLock) "Encrypting PDF..." else "Unlocking PDF...",
                        current = 1,
                        total = 2
                    ),
                    toolResult = null
                )
            }
            val stem = pdf.displayName.substringBeforeLast('.').ifBlank { "Document" }
            val defaultName = if (isLock) "${stem}_locked" else "${stem}_unlocked"
            val outName = current.pdfProtectOutputName.ifBlank { defaultName }

            runCatching {
                if (isLock) {
                    engine.lockPdf(
                        pdfUri = pdf.uri,
                        outputName = outName,
                        password = pass,
                        allowPrinting = current.pdfAllowPrinting,
                        autoExport = current.preferences.autoExportToDeviceFolders
                    )
                } else {
                    engine.unlockPdf(
                        pdfUri = pdf.uri,
                        outputName = outName,
                        password = pass,
                        autoExport = current.preferences.autoExportToDeviceFolders
                    )
                }
            }.onSuccess { created ->
                refreshLibrary()
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        pdfPassword = "",
                        pdfConfirmPassword = "",
                        toolResult = ToolResult(
                            title = if (isLock) "PDF Locked" else "PDF Unlocked",
                            summary = "${created.name} • ${formatFileSize(created.sizeBytes)}",
                            createdItems = listOf(created)
                        )
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        progress = ProcessingProgress(),
                        snackbarMessage = err.message ?: "Operation failed."
                    )
                }
            }
        }
    }

    fun handleIncomingShare(imageUris: List<Uri>, pdfUris: List<Uri>) {
        if (imageUris.isEmpty() && pdfUris.isEmpty()) return
        viewModelScope.launch {
            if (imageUris.isNotEmpty()) {
                val cached = imageUris.mapNotNull { engine.persistIncomingUriToCache(it, isPdfHint = false) }
                val inspected = cached.mapNotNull { engine.inspectImageUri(it) }
                if (inspected.isNotEmpty()) {
                    openTool(StudioTool.IMAGES_TO_PDF)
                    _state.update {
                        it.copy(
                            selectedImages = inspected,
                            snackbarMessage = "${inspected.size} photo(s) loaded from Share Sheet"
                        )
                    }
                }
            } else if (pdfUris.size >= 2) {
                val cached = pdfUris.mapNotNull { engine.persistIncomingUriToCache(it, isPdfHint = true) }
                val inspected = cached.mapNotNull { engine.inspectPdfUri(it) }.filter { !it.isEncrypted }
                if (inspected.size >= 2) {
                    openTool(StudioTool.MERGE_PDFS)
                    _state.update {
                        it.copy(
                            selectedPdfs = inspected,
                            snackbarMessage = "${inspected.size} PDFs ready to merge"
                        )
                    }
                } else {
                    _state.update { it.copy(snackbarMessage = "Unlock encrypted PDFs individually before merging.") }
                }
            } else if (pdfUris.size == 1) {
                val cached = engine.persistIncomingUriToCache(pdfUris.first(), isPdfHint = true)
                val inspected = cached?.let { engine.inspectPdfUri(it) }
                if (inspected != null) {
                    if (inspected.isEncrypted) {
                        openTool(StudioTool.PROTECT_PDF)
                        _state.update {
                            it.copy(
                                selectedPdfs = listOf(inspected),
                                pdfSecurityMode = PdfSecurityMode.UNLOCK
                            )
                        }
                    } else {
                        _state.update { it.copy(pendingSharedPdf = inspected) }
                    }
                }
            }
        }
    }

    fun dismissPendingSharedPdf() {
        _state.update { it.copy(pendingSharedPdf = null) }
    }

    fun routePendingSharedPdfTo(tool: StudioTool) {
        val pdf = _state.value.pendingSharedPdf ?: return
        _state.update { it.copy(pendingSharedPdf = null) }
        openTool(tool)
        _state.update {
            it.copy(
                selectedPdfs = listOf(pdf),
                pdfSecurityMode = if (pdf.isEncrypted) PdfSecurityMode.UNLOCK else PdfSecurityMode.LOCK,
                splitPdfCountInput = "2",
                splitPdfParts = if (tool == StudioTool.SPLIT_PDF) {
                    buildEvenSplitParts(pdf.pageCount, count = 2)
                } else {
                    emptyList()
                }
            )
        }
    }

    fun openPreview(item: LibraryFileItem) {
        _state.update {
            it.copy(
                previewItem = item,
                previewPdfPages = emptyList(),
                isLoadingPreviewPages = item.isPdf && !item.isEncrypted
            )
        }
        if (item.isPdf && !item.isEncrypted) {
            viewModelScope.launch {
                val pagesToRender = item.pageCount.coerceAtMost(12)
                val bitmaps = mutableListOf<Bitmap>()
                for (i in 0 until pagesToRender) {
                    engine.renderPdfPagePreview(item.filePath, i)?.let { bitmaps.add(it) }
                }
                _state.update {
                    it.copy(
                        previewPdfPages = bitmaps,
                        isLoadingPreviewPages = false
                    )
                }
            }
        }
    }

    fun closePreview() {
        _state.update {
            it.copy(previewItem = null, previewPdfPages = emptyList(), isLoadingPreviewPages = false)
        }
    }

    fun sendToPdfToImages(item: LibraryFileItem) {
        if (!item.isPdf) return
        closePreview()
        openTool(StudioTool.PDF_TO_IMAGES)
        addLibraryPdfToTool(item)
    }

    fun sendToProtectPdf(item: LibraryFileItem) {
        if (!item.isPdf) return
        closePreview()
        openTool(StudioTool.PROTECT_PDF)
        addLibraryPdfToTool(item)
    }

    fun sendToCompressPdf(item: LibraryFileItem) {
        if (!item.isPdf || item.isEncrypted) return
        closePreview()
        openTool(StudioTool.COMPRESS_PDF)
        addLibraryPdfToTool(item)
    }

    fun sendToSplitPdf(item: LibraryFileItem) {
        if (!item.isPdf || item.isEncrypted || item.pageCount < 2) return
        closePreview()
        openTool(StudioTool.SPLIT_PDF)
        addLibraryPdfToTool(item)
    }

    fun sendToFormatConverter(item: LibraryFileItem) {
        if (item.isPdf) return
        closePreview()
        openTool(StudioTool.FORMAT_CONVERTER)
        addImagesFromUris(listOf(engine.getUriForFile(item.filePath)))
    }

    fun renameFile(item: LibraryFileItem, newNameWithoutExt: String) {
        viewModelScope.launch {
            val updated = engine.renameLibraryFile(item.filePath, newNameWithoutExt)
            if (updated != null) {
                refreshLibrary()
                _state.update { state ->
                    state.copy(
                        previewItem = if (state.previewItem?.id == item.id) updated else state.previewItem,
                        snackbarMessage = "Renamed to ${updated.name}"
                    )
                }
            } else {
                _state.update { it.copy(snackbarMessage = "Could not rename file.") }
            }
        }
    }

    fun deleteFile(item: LibraryFileItem) {
        viewModelScope.launch {
            val deleted = engine.deleteLibraryFile(item.filePath)
            if (deleted) {
                if (_state.value.previewItem?.id == item.id) {
                    closePreview()
                }
                refreshLibrary()
                _state.update { it.copy(snackbarMessage = "Deleted ${item.name}") }
            }
        }
    }

    fun exportToCustomUri(item: LibraryFileItem, destUri: Uri) {
        viewModelScope.launch {
            val ok = engine.copyFileToDestinationUri(item.filePath, destUri)
            _state.update {
                it.copy(
                    snackbarMessage = if (ok) "Saved ${item.name}" else "Failed to save file."
                )
            }
        }
    }

    fun createCameraCaptureUri(): Uri = engine.createCameraCaptureUri()

    fun buildShareIntent(item: LibraryFileItem): Intent {
        val shareUri = engine.getShareUri(item.filePath)
        val mime = when {
            item.isPdf -> "application/pdf"
            item.extension.equals("PNG", true) -> "image/png"
            item.extension.equals("WEBP", true) -> "image/webp"
            else -> "image/jpeg"
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setDefaultPageSize(size: PdfPageSize) {
        viewModelScope.launch { prefsRepo.setDefaultPageSize(size) }
    }

    fun setDefaultMargin(margin: PdfMargin) {
        viewModelScope.launch { prefsRepo.setDefaultMargin(margin) }
    }

    fun setDefaultQuality(quality: Int) {
        viewModelScope.launch { prefsRepo.setDefaultQuality(quality) }
    }

    fun setAutoExport(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoExport(enabled) }
    }

    private fun filterAndSort(
        items: List<LibraryFileItem>,
        filter: LibraryFilter,
        sort: LibrarySort,
        query: String
    ): List<LibraryFileItem> {
        val trimmed = query.trim()
        val filtered = items.filter { item ->
            val matchesFilter = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.PDF -> item.isPdf
                LibraryFilter.IMAGE -> !item.isPdf
            }
            val matchesQuery = trimmed.isEmpty() || item.name.contains(trimmed, ignoreCase = true)
            matchesFilter && matchesQuery
        }
        return when (sort) {
            LibrarySort.NEWEST -> filtered.sortedByDescending { it.createdAtMillis }
            LibrarySort.LARGEST -> filtered.sortedByDescending { it.sizeBytes }
            LibrarySort.NAME_AZ -> filtered.sortedBy { it.name.lowercase() }
        }
    }

    private fun buildEvenSplitParts(totalPages: Int, count: Int): List<SplitPdfPart> {
        if (totalPages < 2) return emptyList()
        val n = count.coerceIn(2, totalPages.coerceAtMost(30))
        val baseSize = totalPages / n
        val remainder = totalPages % n
        val parts = mutableListOf<SplitPdfPart>()
        var cursor = 1
        for (i in 0 until n) {
            val size = baseSize + if (i < remainder) 1 else 0
            val start = cursor
            val end = (start + size - 1).coerceAtMost(totalPages)
            parts += SplitPdfPart(
                id = UUID.randomUUID().toString(),
                singlePageOnly = start == end,
                fromPageInput = start.toString(),
                toPageInput = end.toString()
            )
            cursor = end + 1
        }
        return parts
    }
}
