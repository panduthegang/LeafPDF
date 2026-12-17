package com.example.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlphaFillColor
import com.example.data.CompressionSummary
import com.example.data.ImageOutputFormat
import com.example.data.LibraryFileItem
import com.example.data.LibraryFilter
import com.example.data.LibrarySort
import com.example.data.PdfMargin
import com.example.data.PdfPageSize
import com.example.data.PreferencesRepository
import com.example.data.SelectedImageItem
import com.example.data.SelectedPdfItem
import com.example.data.StudioTool
import com.example.data.UserPreferences
import com.example.engine.OfflineMediaEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    val progress: ProcessingProgress = ProcessingProgress(),
    val toolResult: ToolResult? = null,
    val snackbarMessage: String? = null
) {
    val totalPdfsCount: Int get() = libraryFiles.count { it.isPdf }
    val totalImagesCount: Int get() = libraryFiles.count { !it.isPdf }
    val totalStorageBytes: Long get() = libraryFiles.sumOf { it.sizeBytes }
}

class LeafPdfViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = OfflineMediaEngine(application.applicationContext)
    private val prefsRepo = PreferencesRepository(application.applicationContext)

    private val _state = MutableStateFlow(LeafPdfUiState())

    val uiState: StateFlow<LeafPdfUiState> = combine(
        _state,
        prefsRepo.preferencesFlow
    ) { state, prefs ->
        val filtered = filterAndSort(
            items = state.libraryFiles,
            filter = state.libraryFilter,
            sort = state.librarySort,
            query = state.librarySearchQuery
        )
        state.copy(
            preferences = prefs,
            filteredLibraryFiles = filtered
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
                pdfPageSize = prefs.defaultPageSize,
                pdfMargin = prefs.defaultMargin,
                pdfQuality = prefs.defaultQuality,
                progress = ProcessingProgress()
            )
        }
    }

    fun closeTool() {
        _state.update {
            it.copy(
                activeTool = null,
                selectedImages = emptyList(),
                selectedPdfs = emptyList(),
                toolResult = null,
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
            _state.update { state ->
                val updated = if (state.activeTool == StudioTool.PDF_TO_IMAGES) {
                    listOf(inspected.first())
                } else {
                    state.selectedPdfs + inspected
                }
                state.copy(selectedPdfs = updated, toolResult = null)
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

    fun openPreview(item: LibraryFileItem) {
        _state.update {
            it.copy(
                previewItem = item,
                previewPdfPages = emptyList(),
                isLoadingPreviewPages = item.isPdf
            )
        }
        if (item.isPdf) {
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
}
