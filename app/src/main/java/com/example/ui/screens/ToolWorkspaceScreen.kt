package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AlphaFillColor
import com.example.data.ImageOutputFormat
import com.example.data.LibraryFileItem
import com.example.data.PdfCompressionPreset
import com.example.data.PdfMargin
import com.example.data.PdfPageSize
import com.example.data.PdfSecurityMode
import com.example.data.StudioTool
import com.example.ui.LeafPdfUiState
import com.example.ui.LeafPdfViewModel
import com.example.ui.components.EditorialCardShell
import com.example.ui.components.HeaderCircleButton
import com.example.ui.components.PillChip
import com.example.ui.theme.LeafTheme
import kotlin.math.roundToInt

@Composable
fun ToolWorkspaceScreen(
    tool: StudioTool,
    state: LeafPdfUiState,
    viewModel: LeafPdfViewModel,
    onShareItem: (LibraryFileItem) -> Unit,
    onSaveAsItem: (LibraryFileItem) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = !state.progress.isProcessing) {
        viewModel.closeTool()
    }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val multiImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addImagesFromUris(uris)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val captured = pendingCameraUri
        pendingCameraUri = null
        if (success && captured != null) {
            viewModel.addImagesFromUris(listOf(captured))
        }
    }

    val singlePdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.addPdfsFromUris(listOf(uri))
    }

    val multiPdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addPdfsFromUris(uris)
    }

    val isImageTool = tool == StudioTool.IMAGES_TO_PDF ||
        tool == StudioTool.FORMAT_CONVERTER ||
        tool == StudioTool.COMPRESS_IMAGE

    val listState = rememberLazyListState()
    val libraryPdfs = remember(state.libraryFiles, tool) {
        state.libraryFiles.filter {
            it.isPdf && (tool == StudioTool.PROTECT_PDF || !it.isEncrypted)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = 48.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "tool_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeaderCircleButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back to Studio",
                        onClick = { if (!state.progress.isProcessing) viewModel.closeTool() },
                        modifier = Modifier.testTag("tool_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tool.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = tool.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if ((isImageTool && state.selectedImages.isNotEmpty()) ||
                        (!isImageTool && state.selectedPdfs.isNotEmpty())
                    ) {
                        HeaderCircleButton(
                            icon = Icons.Filled.DeleteSweep,
                            contentDescription = "Clear selection",
                            onClick = {
                                if (!state.progress.isProcessing) {
                                    viewModel.openTool(tool)
                                }
                            }
                        )
                    }
                }
            }

            item(key = "picker_card") {
                EditorialCardShell(onClick = null) {
                    if (isImageTool) {
                        val hasItems = state.selectedImages.isNotEmpty()
                        Text(
                            text = if (hasItems) "${state.selectedImages.size} Photo(s) Ready" else "Select Photos",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (tool == StudioTool.IMAGES_TO_PDF) {
                                "Pick photos from gallery or snap new pages with your camera."
                            } else {
                                "Pick photos from gallery or capture a fresh photo with camera."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    multiImagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pick_images_button")
                            ) {
                                Icon(
                                    imageVector = if (hasItems) Icons.Filled.Add else Icons.Filled.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (hasItems) "Gallery" else "Choose Photos",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val uri = viewModel.createCameraCaptureUri()
                                    pendingCameraUri = uri
                                    cameraLauncher.launch(uri)
                                },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("camera_capture_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Camera",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        if (hasItems) {
                            Spacer(modifier = Modifier.height(12.dp))
                            ImageToolQuickSwitcher(
                                currentTool = tool,
                                onSwitch = viewModel::switchImageToolPreservingSelection
                            )
                        }
                    } else {
                        val isMulti = tool == StudioTool.MERGE_PDFS
                        Text(
                            text = when (tool) {
                                StudioTool.MERGE_PDFS -> "Select 2+ PDFs to Merge"
                                StudioTool.COMPRESS_PDF -> "Select a PDF to Compress"
                                StudioTool.PROTECT_PDF -> "Select a PDF to Lock or Unlock"
                                else -> "Select a PDF Document"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when (tool) {
                                StudioTool.MERGE_PDFS -> "Choose PDFs from device storage or your LeafPDF Library."
                                StudioTool.COMPRESS_PDF -> "Shrink large PDFs offline down to 1–2 MB for forms and sharing."
                                StudioTool.PROTECT_PDF -> "Encrypt any PDF with a password, or unlock a password-protected PDF."
                                else -> "Every page will be extracted into crisp offline images."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                if (isMulti) {
                                    multiPdfPicker.launch(arrayOf("application/pdf"))
                                } else {
                                    singlePdfPicker.launch(arrayOf("application/pdf"))
                                }
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pick_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FileOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isMulti) "Browse Device PDFs" else "Choose PDF from Files",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (libraryPdfs.isNotEmpty() && (isMulti || state.selectedPdfs.isEmpty())) {
                            Spacer(modifier = Modifier.height(12.dp))
                            LibraryPdfQuickPicker(
                                pdfs = libraryPdfs,
                                onPickLibraryPdf = viewModel::addLibraryPdfToTool
                            )
                        }
                    }
                }
            }

            if (isImageTool && state.selectedImages.isNotEmpty()) {
                itemsIndexed(
                    items = state.selectedImages,
                    key = { _, item -> item.id },
                    contentType = { _, _ -> "selected_image" }
                ) { index, item ->
                    SelectedImageRowCard(
                        index = index,
                        total = state.selectedImages.size,
                        item = item,
                        showReorderAndRotate = tool == StudioTool.IMAGES_TO_PDF,
                        onMoveByDelta = viewModel::moveSelectedImage,
                        onRotateId = viewModel::rotateSelectedImage,
                        onRemoveId = viewModel::removeSelectedImage
                    )
                }
            }

            if (!isImageTool && state.selectedPdfs.isNotEmpty()) {
                itemsIndexed(
                    items = state.selectedPdfs,
                    key = { _, item -> item.id },
                    contentType = { _, _ -> "selected_pdf" }
                ) { index, item ->
                    SelectedPdfRowCard(
                        index = index,
                        total = state.selectedPdfs.size,
                        item = item,
                        allowReorder = tool == StudioTool.MERGE_PDFS,
                        onMoveByDelta = viewModel::moveSelectedPdf,
                        onRemoveId = viewModel::removeSelectedPdf
                    )
                }
            }

            item(key = "tool_options") {
                ToolOptionsCard(tool = tool, state = state, viewModel = viewModel)
            }

            item(key = "processing_banner") {
                ProcessingBanner(state.progress)
            }

            state.toolResult?.let { result ->
                item(key = "tool_result") {
                    ToolResultCard(
                        result = result,
                        onPreview = viewModel::openPreview,
                        onShare = onShareItem,
                        onSaveAs = onSaveAsItem
                    )
                }
            }

            item(key = "primary_execute_button") {
                val canRun = when (tool) {
                    StudioTool.IMAGES_TO_PDF,
                    StudioTool.FORMAT_CONVERTER,
                    StudioTool.COMPRESS_IMAGE -> state.selectedImages.isNotEmpty()
                    StudioTool.PDF_TO_IMAGES,
                    StudioTool.COMPRESS_PDF -> state.selectedPdfs.isNotEmpty()
                    StudioTool.MERGE_PDFS -> state.selectedPdfs.size >= 2
                    StudioTool.PROTECT_PDF -> state.selectedPdfs.isNotEmpty() &&
                        state.pdfPassword.isNotBlank() &&
                        (state.pdfSecurityMode == PdfSecurityMode.UNLOCK ||
                            state.pdfPassword == state.pdfConfirmPassword)
                } && !state.progress.isProcessing

                val ctaLabel = when (tool) {
                    StudioTool.IMAGES_TO_PDF -> "Create PDF (${state.selectedImages.size} Page${if (state.selectedImages.size == 1) "" else "s"})"
                    StudioTool.FORMAT_CONVERTER -> "Convert to ${state.convertFormat.label}"
                    StudioTool.PDF_TO_IMAGES -> "Extract All Pages"
                    StudioTool.COMPRESS_IMAGE -> "Optimize Images"
                    StudioTool.MERGE_PDFS -> "Merge ${state.selectedPdfs.size} PDFs"
                    StudioTool.COMPRESS_PDF -> "Compress PDF (${state.compressPdfPreset.label})"
                    StudioTool.PROTECT_PDF -> if (state.pdfSecurityMode == PdfSecurityMode.LOCK) {
                        "Lock PDF with Password"
                    } else {
                        "Unlock PDF"
                    }
                }

                Button(
                    onClick = {
                        when (tool) {
                            StudioTool.IMAGES_TO_PDF -> viewModel.runImagesToPdf()
                            StudioTool.FORMAT_CONVERTER -> viewModel.runConvertImages()
                            StudioTool.PDF_TO_IMAGES -> viewModel.runExtractPdfToImages()
                            StudioTool.COMPRESS_IMAGE -> viewModel.runCompressImages()
                            StudioTool.MERGE_PDFS -> viewModel.runMergePdfs()
                            StudioTool.COMPRESS_PDF -> viewModel.runCompressPdf()
                            StudioTool.PROTECT_PDF -> viewModel.runProtectPdf()
                        }
                    },
                    enabled = canRun,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(54.dp)
                        .testTag("execute_tool_button")
                ) {
                    Text(text = ctaLabel, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
private fun ToolOptionsCard(
    tool: StudioTool,
    state: LeafPdfUiState,
    viewModel: LeafPdfViewModel
) {
    val ext = LeafTheme.colors
    EditorialCardShell(onClick = null) {
        when (tool) {
            StudioTool.IMAGES_TO_PDF -> {
                LeafTextField(
                    value = state.pdfOutputName,
                    onValueChange = viewModel::updatePdfOutputName,
                    label = "PDF Filename (optional)",
                    placeholder = "e.g. Receipt_Scan_2026"
                )
                Spacer(modifier = Modifier.height(14.dp))
                ChipGroupSection(
                    title = "Page Size",
                    items = PdfPageSize.entries,
                    selected = state.pdfPageSize,
                    labelOf = { it.label },
                    onSelect = viewModel::updatePdfPageSize
                )
                if (state.pdfPageSize != PdfPageSize.FIT) {
                    Spacer(modifier = Modifier.height(14.dp))
                    ChipGroupSection(
                        title = "Margins",
                        items = PdfMargin.entries,
                        selected = state.pdfMargin,
                        labelOf = { it.label },
                        onSelect = viewModel::updatePdfMargin
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                QualitySliderSection(
                    label = "PDF Image Quality",
                    value = state.pdfQuality,
                    onValueChange = viewModel::updatePdfQuality
                )
            }

            StudioTool.FORMAT_CONVERTER -> {
                ChipGroupSection(
                    title = "Target Format",
                    items = ImageOutputFormat.entries,
                    selected = state.convertFormat,
                    labelOf = { it.label },
                    onSelect = viewModel::updateConvertFormat
                )
                Spacer(modifier = Modifier.height(14.dp))
                LeafTextField(
                    value = state.convertBaseName,
                    onValueChange = viewModel::updateConvertBaseName,
                    label = "Custom Prefix (optional)",
                    placeholder = "Keep original file names"
                )
                if (state.convertFormat != ImageOutputFormat.PNG) {
                    Spacer(modifier = Modifier.height(14.dp))
                    QualitySliderSection(
                        label = "Output Quality",
                        value = state.convertQuality,
                        onValueChange = viewModel::updateConvertQuality
                    )
                }
                if (state.convertFormat == ImageOutputFormat.JPG) {
                    Spacer(modifier = Modifier.height(14.dp))
                    ChipGroupSection(
                        title = "Transparent Background Fill",
                        items = AlphaFillColor.entries,
                        selected = state.alphaFillColor,
                        labelOf = { it.label },
                        onSelect = viewModel::updateAlphaFillColor
                    )
                }
            }

            StudioTool.PDF_TO_IMAGES -> {
                ChipGroupSection(
                    title = "Output Image Format",
                    items = listOf(ImageOutputFormat.PNG, ImageOutputFormat.JPG),
                    selected = state.extractFormat,
                    labelOf = { it.label },
                    onSelect = viewModel::updateExtractFormat
                )
                Spacer(modifier = Modifier.height(14.dp))
                ChipGroupSection(
                    title = "Render Resolution",
                    items = listOf(true, false),
                    selected = state.extractHighDpi,
                    labelOf = { if (it) "Crisp High DPI" else "Standard DPI" },
                    onSelect = viewModel::updateExtractHighDpi
                )
            }

            StudioTool.COMPRESS_IMAGE -> {
                ChipGroupSection(
                    title = "Resize Dimensions",
                    items = listOf(100, 75, 50),
                    selected = state.compressScalePercent,
                    labelOf = { if (it == 100) "Original 100%" else "$it% Scale" },
                    onSelect = viewModel::updateCompressScale
                )
                Spacer(modifier = Modifier.height(14.dp))
                ChipGroupSection(
                    title = "Output Format",
                    items = listOf(ImageOutputFormat.JPG, ImageOutputFormat.WEBP),
                    selected = state.compressFormat,
                    labelOf = { it.label },
                    onSelect = viewModel::updateCompressFormat
                )
                Spacer(modifier = Modifier.height(14.dp))
                QualitySliderSection(
                    label = "Compression Quality",
                    value = state.compressQuality,
                    min = 25,
                    max = 95,
                    onValueChange = viewModel::updateCompressQuality
                )
            }

            StudioTool.MERGE_PDFS -> {
                LeafTextField(
                    value = state.mergeOutputName,
                    onValueChange = viewModel::updateMergeOutputName,
                    label = "Merged PDF Name (optional)",
                    placeholder = "e.g. Combined_Portfolio"
                )
                Spacer(modifier = Modifier.height(8.dp))
                val totalPages = remember(state.selectedPdfs) { state.selectedPdfs.sumOf { it.pageCount } }
                Text(
                    text = if (state.selectedPdfs.size < 2) {
                        "Pick at least 2 PDFs above to combine them."
                    } else {
                        "Ready to combine ${state.selectedPdfs.size} PDFs ($totalPages total pages)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            StudioTool.COMPRESS_PDF -> {
                ChipGroupSection(
                    title = "Compression Target",
                    items = PdfCompressionPreset.entries,
                    selected = state.compressPdfPreset,
                    labelOf = { it.label },
                    onSelect = viewModel::updateCompressPdfPreset
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ext.mintBadgeBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val hint = when (state.compressPdfPreset) {
                        PdfCompressionPreset.BALANCED ->
                            "Recompresses embedded images & keeps selectable PDF text intact."
                        PdfCompressionPreset.UNDER_2MB ->
                            "Targets ≤ 2.0 MB for forms & portals. Auto-optimizes heavy pages to hit target."
                        PdfCompressionPreset.UNDER_1MB ->
                            "Maximum shrink ≤ 1.0 MB for strict upload limits while preserving readability."
                    }
                    Text(
                        text = "${state.compressPdfPreset.subtitle}: $hint",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mintBadgeInk,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                LeafTextField(
                    value = state.compressPdfOutputName,
                    onValueChange = viewModel::updateCompressPdfOutputName,
                    label = "Output Filename (optional)",
                    placeholder = "Auto: <name>_compressed.pdf"
                )
            }

            StudioTool.PROTECT_PDF -> {
                ChipGroupSection(
                    title = "Action",
                    items = PdfSecurityMode.entries,
                    selected = state.pdfSecurityMode,
                    labelOf = { it.label },
                    onSelect = viewModel::updatePdfSecurityMode
                )
                Spacer(modifier = Modifier.height(14.dp))
                LeafPasswordField(
                    value = state.pdfPassword,
                    onValueChange = viewModel::updatePdfPassword,
                    label = if (state.pdfSecurityMode == PdfSecurityMode.LOCK) {
                        "Set Password"
                    } else {
                        "Enter Current Password"
                    },
                    placeholder = "Enter password"
                )
                if (state.pdfSecurityMode == PdfSecurityMode.LOCK) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LeafPasswordField(
                        value = state.pdfConfirmPassword,
                        onValueChange = viewModel::updatePdfConfirmPassword,
                        label = "Confirm Password",
                        placeholder = "Re-enter password"
                    )
                    if (state.pdfConfirmPassword.isNotEmpty() && state.pdfPassword != state.pdfConfirmPassword) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Passwords do not match",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Allow Printing & Text Copy",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Recipients with password can print",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = state.pdfAllowPrinting,
                            onCheckedChange = viewModel::updatePdfAllowPrinting,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.onSurface,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                                uncheckedBorderColor = ext.sageGlowAccent
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                LeafTextField(
                    value = state.pdfProtectOutputName,
                    onValueChange = viewModel::updatePdfProtectOutputName,
                    label = "Output Filename (optional)",
                    placeholder = if (state.pdfSecurityMode == PdfSecurityMode.LOCK) {
                        "Auto: <name>_locked.pdf"
                    } else {
                        "Auto: <name>_unlocked.pdf"
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImageToolQuickSwitcher(
    currentTool: StudioTool,
    onSwitch: (StudioTool) -> Unit
) {
    val imageTools = remember {
        listOf(
            StudioTool.IMAGES_TO_PDF to "PDF Maker",
            StudioTool.FORMAT_CONVERTER to "Convert",
            StudioTool.COMPRESS_IMAGE to "Compress"
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Use these photos with",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            imageTools.forEach { (toolOption, shortLabel) ->
                PillChip(
                    label = shortLabel,
                    selected = currentTool == toolOption,
                    onClick = { if (currentTool != toolOption) onSwitch(toolOption) }
                )
            }
        }
    }
}

@Composable
private fun LeafPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String
) {
    var visible by remember { mutableStateOf(false) }
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val container = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        placeholder = { Text(placeholder, color = muted) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (visible) "Hide password" else "Show password",
                    tint = muted
                )
            }
        },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = onSurface,
            unfocusedTextColor = onSurface,
            focusedLabelColor = onSurface,
            unfocusedLabelColor = muted,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedContainerColor = container,
            unfocusedContainerColor = container,
            cursorColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun QualitySliderSection(
    label: String,
    value: Int,
    min: Int = 40,
    max: Int = 100,
    onValueChange: (Int) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(text = "$value%", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = min.toFloat()..max.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}
