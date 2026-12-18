package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.AlphaFillColor
import com.example.data.CompressionSummary
import com.example.data.ImageOutputFormat
import com.example.data.LibraryFileItem
import com.example.data.PdfCompressionPreset
import com.example.data.PdfMargin
import com.example.data.PdfPageSize
import com.example.data.SelectedImageItem
import com.example.data.SelectedPdfItem
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class OfflineMediaEngine(private val context: Context) {

    private val pdfBoxReady: Boolean by lazy {
        PDFBoxResourceLoader.init(context.applicationContext)
        true
    }

    private val libraryDir: File
        get() = File(context.filesDir, "leafpdf_library").apply {
            if (!exists()) mkdirs()
        }

    fun getLibraryDirectoryPath(): String = libraryDir.absolutePath

    suspend fun inspectImageUri(uri: Uri): SelectedImageItem? = withContext(Dispatchers.IO) {
        val (name, size) = queryDisplayNameAndSize(uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val exifRotation = readExifRotation(uri)
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return@withContext null

        val swap = exifRotation == 90 || exifRotation == 270
        SelectedImageItem(
            id = UUID.randomUUID().toString(),
            uri = uri,
            displayName = name ?: "Image_${System.currentTimeMillis() % 10000}",
            width = if (swap) rawH else rawW,
            height = if (swap) rawW else rawH,
            sizeBytes = size,
            rotationDegrees = 0
        )
    }

    suspend fun inspectPdfUri(uri: Uri): SelectedPdfItem? = withContext(Dispatchers.IO) {
        val (name, size) = queryDisplayNameAndSize(uri)
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return@withContext null
        var isEncrypted = false
        val pageCount = pfd.use { descriptor ->
            try {
                PdfRenderer(descriptor).use { renderer -> renderer.pageCount }
            } catch (_: SecurityException) {
                isEncrypted = true
                0
            }
        }
        if (!isEncrypted && pageCount <= 0) return@withContext null
        SelectedPdfItem(
            id = UUID.randomUUID().toString(),
            uri = uri,
            displayName = name ?: "Document_${System.currentTimeMillis() % 10000}.pdf",
            pageCount = pageCount,
            sizeBytes = size,
            isEncrypted = isEncrypted
        )
    }

    suspend fun createPdfFromImages(
        images: List<SelectedImageItem>,
        outputName: String,
        pageSize: PdfPageSize,
        margin: PdfMargin,
        quality: Int,
        autoExport: Boolean,
        onProgress: (Int, Int) -> Unit
    ): LibraryFileItem = withContext(Dispatchers.IO) {
        require(images.isNotEmpty()) { "Select at least one image." }

        val cleanBase = sanitizeBaseName(outputName, "LeafPDF_${timestampStamp()}")
        val outFile = uniqueTargetFile("$cleanBase.pdf")
        val maxRenderEdge = when {
            quality >= 90 -> 2400
            quality >= 70 -> 1800
            else -> 1300
        }

        val pdfDocument = PdfDocument()
        try {
            images.forEachIndexed { index, item ->
                onProgress(index + 1, images.size)
                val decoded = decodeRotatedBitmap(
                    uri = item.uri,
                    maxDimension = maxRenderEdge,
                    extraRotationDegrees = item.rotationDegrees
                ) ?: throw IllegalStateException("Unable to decode ${item.displayName}")

                val workingBitmap = if (quality < 98) {
                    recompressJpegForPdf(decoded, quality).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                try {
                    val (pageWidth, pageHeight) = if (pageSize == PdfPageSize.FIT) {
                        val w = workingBitmap.width.coerceAtLeast(200)
                        val h = workingBitmap.height.coerceAtLeast(200)
                        val scale = min(1400f / max(w, h), 1f)
                        (w * scale).roundToInt().coerceAtLeast(200) to
                            (h * scale).roundToInt().coerceAtLeast(200)
                    } else {
                        pageSize.widthPt to pageSize.heightPt
                    }

                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create()
                    val page = pdfDocument.startPage(pageInfo)
                    val canvas = page.canvas
                    canvas.drawColor(android.graphics.Color.WHITE)

                    val m = if (pageSize == PdfPageSize.FIT) 0f else margin.marginPt.toFloat()
                    val availW = (pageWidth - 2f * m).coerceAtLeast(10f)
                    val availH = (pageHeight - 2f * m).coerceAtLeast(10f)

                    val bmpW = workingBitmap.width.toFloat()
                    val bmpH = workingBitmap.height.toFloat()
                    val fitScale = min(availW / bmpW, availH / bmpH)
                    val drawW = bmpW * fitScale
                    val drawH = bmpH * fitScale
                    val left = m + (availW - drawW) / 2f
                    val top = m + (availH - drawH) / 2f
                    val destRect = RectF(left, top, left + drawW, top + drawH)

                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(workingBitmap, null, destRect, paint)
                    pdfDocument.finishPage(page)
                } finally {
                    workingBitmap.recycle()
                }
            }

            FileOutputStream(outFile).use { fos ->
                pdfDocument.writeTo(fos)
            }
        } finally {
            pdfDocument.close()
        }

        if (autoExport) {
            exportPdfToDeviceDocuments(outFile)
        }

        buildLibraryItem(outFile, pageCountOverride = images.size)
    }

    suspend fun convertImageFormat(
        images: List<SelectedImageItem>,
        targetFormat: ImageOutputFormat,
        quality: Int,
        alphaFill: AlphaFillColor,
        baseNamePrefix: String,
        autoExport: Boolean,
        onProgress: (Int, Int) -> Unit
    ): List<LibraryFileItem> = withContext(Dispatchers.IO) {
        require(images.isNotEmpty()) { "Select at least one image to convert." }
        val results = mutableListOf<LibraryFileItem>()
        val prefix = sanitizeBaseName(baseNamePrefix, "Converted")

        images.forEachIndexed { index, item ->
            onProgress(index + 1, images.size)
            val bitmap = decodeRotatedBitmap(
                uri = item.uri,
                maxDimension = 4096,
                extraRotationDegrees = item.rotationDegrees
            ) ?: throw IllegalStateException("Unable to decode ${item.displayName}")

            val prepared = if (targetFormat == ImageOutputFormat.JPG && bitmap.hasAlpha()) {
                flattenAlpha(bitmap, alphaFill.argb).also { bitmap.recycle() }
            } else {
                bitmap
            }

            try {
                val stem = if (images.size == 1 && baseNamePrefix.isNotBlank()) {
                    prefix
                } else {
                    val originalStem = item.displayName.substringBeforeLast('.').ifBlank { prefix }
                    "${sanitizeBaseName(originalStem, prefix)}_${targetFormat.ext}"
                }
                val outFile = uniqueTargetFile("$stem.${targetFormat.ext}")
                FileOutputStream(outFile).use { fos ->
                    prepared.compress(
                        targetFormat.toBitmapCompressFormat(),
                        if (targetFormat == ImageOutputFormat.PNG) 100 else quality.coerceIn(30, 100),
                        fos
                    )
                }
                if (autoExport) {
                    exportImageToDevicePictures(outFile, targetFormat.mimeType)
                }
                results += buildLibraryItem(outFile, widthOverride = prepared.width, heightOverride = prepared.height)
            } finally {
                prepared.recycle()
            }
        }
        results
    }

    suspend fun extractPdfToImages(
        pdfUri: Uri,
        outputNamePrefix: String,
        targetFormat: ImageOutputFormat,
        dpiScale: Float,
        quality: Int,
        autoExport: Boolean,
        onProgress: (Int, Int) -> Unit
    ): List<LibraryFileItem> = withContext(Dispatchers.IO) {
        val pfd = context.contentResolver.openFileDescriptor(pdfUri, "r")
            ?: throw IllegalStateException("Unable to open selected PDF.")

        val prefix = sanitizeBaseName(outputNamePrefix, "Page_${timestampStamp()}")
        val results = mutableListOf<LibraryFileItem>()

        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val count = renderer.pageCount
                require(count > 0) { "Selected PDF has no pages." }

                for (i in 0 until count) {
                    onProgress(i + 1, count)
                    renderer.openPage(i).use { page ->
                        val targetW = (page.width * dpiScale).roundToInt().coerceIn(300, 3600)
                        val targetH = (page.height * dpiScale).roundToInt().coerceIn(300, 4800)
                        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                        try {
                            bitmap.eraseColor(android.graphics.Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val outFile = uniqueTargetFile("${prefix}_p${i + 1}.${targetFormat.ext}")
                            FileOutputStream(outFile).use { fos ->
                                bitmap.compress(
                                    targetFormat.toBitmapCompressFormat(),
                                    if (targetFormat == ImageOutputFormat.PNG) 100 else quality.coerceIn(40, 100),
                                    fos
                                )
                            }
                            if (autoExport) {
                                exportImageToDevicePictures(outFile, targetFormat.mimeType)
                            }
                            results += buildLibraryItem(outFile, widthOverride = targetW, heightOverride = targetH)
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
            }
        }
        results
    }

    suspend fun compressAndResizeImages(
        images: List<SelectedImageItem>,
        scalePercent: Int,
        quality: Int,
        targetFormat: ImageOutputFormat,
        autoExport: Boolean,
        onProgress: (Int, Int) -> Unit
    ): List<LibraryFileItem> = withContext(Dispatchers.IO) {
        require(images.isNotEmpty()) { "Select at least one image to optimize." }
        val results = mutableListOf<LibraryFileItem>()
        val scaleFactor = (scalePercent.coerceIn(25, 100)) / 100f

        images.forEachIndexed { index, item ->
            onProgress(index + 1, images.size)
            val decoded = decodeRotatedBitmap(
                uri = item.uri,
                maxDimension = 4096,
                extraRotationDegrees = item.rotationDegrees
            ) ?: throw IllegalStateException("Unable to decode ${item.displayName}")

            val scaled = if (scaleFactor < 0.99f) {
                val targetW = (decoded.width * scaleFactor).roundToInt().coerceAtLeast(64)
                val targetH = (decoded.height * scaleFactor).roundToInt().coerceAtLeast(64)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val finalBitmap = if (targetFormat == ImageOutputFormat.JPG && scaled.hasAlpha()) {
                flattenAlpha(scaled, android.graphics.Color.WHITE).also { scaled.recycle() }
            } else {
                scaled
            }

            try {
                val stem = sanitizeBaseName(item.displayName.substringBeforeLast('.'), "Optimized")
                val outFile = uniqueTargetFile("${stem}_min.${targetFormat.ext}")
                FileOutputStream(outFile).use { fos ->
                    finalBitmap.compress(
                        targetFormat.toBitmapCompressFormat(),
                        if (targetFormat == ImageOutputFormat.PNG) 100 else quality.coerceIn(20, 100),
                        fos
                    )
                }
                if (autoExport) {
                    exportImageToDevicePictures(outFile, targetFormat.mimeType)
                }
                results += buildLibraryItem(
                    outFile,
                    widthOverride = finalBitmap.width,
                    heightOverride = finalBitmap.height
                )
            } finally {
                finalBitmap.recycle()
            }
        }
        results
    }

    suspend fun mergePdfs(
        pdfs: List<SelectedPdfItem>,
        outputName: String,
        autoExport: Boolean,
        onProgress: (Int, Int) -> Unit
    ): LibraryFileItem = withContext(Dispatchers.IO) {
        require(pdfs.size >= 2) { "Select at least two PDFs to merge." }

        val cleanBase = sanitizeBaseName(outputName, "Merged_${timestampStamp()}")
        val outFile = uniqueTargetFile("$cleanBase.pdf")
        val totalPages = pdfs.sumOf { it.pageCount }.coerceAtLeast(1)
        var currentPage = 0

        val mergedDoc = PdfDocument()
        try {
            pdfs.forEach { pdfItem ->
                val pfd = context.contentResolver.openFileDescriptor(pdfItem.uri, "r")
                    ?: throw IllegalStateException("Cannot open ${pdfItem.displayName}")

                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        for (pageIdx in 0 until renderer.pageCount) {
                            currentPage++
                            onProgress(currentPage, totalPages)
                            renderer.openPage(pageIdx).use { page ->
                                val pageW = page.width
                                val pageH = page.height
                                val renderScale = 2.0f
                                val bmpW = (pageW * renderScale).roundToInt().coerceIn(300, 2600)
                                val bmpH = (pageH * renderScale).roundToInt().coerceIn(300, 3400)
                                val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                try {
                                    bitmap.eraseColor(android.graphics.Color.WHITE)
                                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                                    val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, currentPage).create()
                                    val destPage = mergedDoc.startPage(pageInfo)
                                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                                    destPage.canvas.drawBitmap(
                                        bitmap,
                                        null,
                                        RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()),
                                        paint
                                    )
                                    mergedDoc.finishPage(destPage)
                                } finally {
                                    bitmap.recycle()
                                }
                            }
                        }
                    }
                }
            }

            FileOutputStream(outFile).use { fos ->
                mergedDoc.writeTo(fos)
            }
        } finally {
            mergedDoc.close()
        }

        if (autoExport) {
            exportPdfToDeviceDocuments(outFile)
        }

        buildLibraryItem(outFile, pageCountOverride = currentPage)
    }

    suspend fun splitPdf(
        pdfUri: Uri,
        parts: List<Pair<IntRange, String>>,
        autoExport: Boolean,
        onProgress: (Int, Int) -> Unit
    ): List<LibraryFileItem> = withContext(Dispatchers.IO) {
        require(parts.isNotEmpty()) { "Configure at least one output PDF." }
        pdfBoxReady

        val (displayName, _) = queryDisplayNameAndSize(pdfUri)
        val sourceStem = sanitizeBaseName(displayName?.substringBeforeLast('.') ?: "", "Document")
        val results = mutableListOf<LibraryFileItem>()

        context.contentResolver.openInputStream(pdfUri)?.use { input ->
            val sourceDoc = try {
                PDDocument.load(input)
            } catch (_: InvalidPasswordException) {
                throw IllegalStateException("This PDF is password-protected. Unlock it in Lock / Unlock PDF first.")
            }
            try {
                val totalPages = sourceDoc.numberOfPages
                require(totalPages >= 2) { "PDF must have at least 2 pages to split." }

                parts.forEachIndexed { index, (range, customName) ->
                    onProgress(index + 1, parts.size)
                    require(range.first in 1..totalPages && range.last in 1..totalPages && range.first <= range.last) {
                        "Invalid page range ${range.first}–${range.last} for PDF $totalPages pages."
                    }

                    val defaultBase = if (range.first == range.last) {
                        "${sourceStem}_p${range.first}"
                    } else {
                        "${sourceStem}_part${index + 1}_p${range.first}-${range.last}"
                    }
                    val cleanBase = sanitizeBaseName(customName, defaultBase)
                    val outFile = uniqueTargetFile("$cleanBase.pdf")

                    val outDoc = PDDocument()
                    try {
                        for (pageNum in range) {
                            val srcPage = sourceDoc.getPage(pageNum - 1)
                            outDoc.importPage(srcPage)
                        }
                        outDoc.save(outFile)
                    } finally {
                        outDoc.close()
                    }

                    if (autoExport) {
                        exportPdfToDeviceDocuments(outFile)
                    }
                    results += buildLibraryItem(
                        outFile,
                        pageCountOverride = range.last - range.first + 1,
                        isEncryptedOverride = false
                    )
                }
            } finally {
                sourceDoc.close()
            }
        } ?: throw IllegalStateException("Unable to open selected PDF.")

        results
    }

    suspend fun compressPdf(
        pdfUri: Uri,
        outputName: String,
        preset: PdfCompressionPreset,
        autoExport: Boolean,
        onProgress: (Int, Int) -> Unit
    ): Pair<LibraryFileItem, CompressionSummary> = withContext(Dispatchers.IO) {
        pdfBoxReady
        val (displayName, queriedSize) = queryDisplayNameAndSize(pdfUri)
        val originalBytes = if (queriedSize > 0L) {
            queriedSize
        } else {
            runCatching {
                context.contentResolver.openFileDescriptor(pdfUri, "r")?.use { it.statSize } ?: 0L
            }.getOrDefault(0L)
        }

        val defaultStem = sanitizeBaseName(displayName?.substringBeforeLast('.') ?: "", "Compressed_${timestampStamp()}")
        val cleanBase = sanitizeBaseName(outputName, "${defaultStem}_compressed")
        val outFile = uniqueTargetFile("$cleanBase.pdf")

        val maxEdge = when (preset) {
            PdfCompressionPreset.BALANCED -> 1400
            PdfCompressionPreset.UNDER_2MB -> 1100
            PdfCompressionPreset.UNDER_1MB -> 850
        }
        val jpegQuality = when (preset) {
            PdfCompressionPreset.BALANCED -> 0.68f
            PdfCompressionPreset.UNDER_2MB -> 0.52f
            PdfCompressionPreset.UNDER_1MB -> 0.38f
        }

        var pageCount = 1
        val visitedObjects = mutableSetOf<COSBase>()

        context.contentResolver.openInputStream(pdfUri)?.use { input ->
            val doc = try {
                PDDocument.load(input)
            } catch (_: InvalidPasswordException) {
                throw IllegalStateException("This PDF is password-protected. Unlock it in Lock / Unlock PDF first.")
            }
            try {
                pageCount = doc.numberOfPages.coerceAtLeast(1)
                for (i in 0 until doc.numberOfPages) {
                    onProgress(i + 1, pageCount)
                    val page = doc.getPage(i)
                    page.resources?.let { res ->
                        recompressPdfResources(
                            doc = doc,
                            resources = res,
                            maxEdge = maxEdge,
                            jpegQuality = jpegQuality,
                            visited = visitedObjects
                        )
                    }
                }
                doc.save(outFile)
            } finally {
                doc.close()
            }
        } ?: throw IllegalStateException("Unable to open selected PDF.")

        val targetBytes = preset.targetBytes
        if (targetBytes != null && outFile.length() > targetBytes) {
            val tempTargetFile = File(context.cacheDir, "compress_${UUID.randomUUID()}.pdf")
            try {
                compressPdfToByteBudget(
                    pdfUri = pdfUri,
                    destFile = tempTargetFile,
                    targetBytes = targetBytes,
                    pageCountHint = pageCount,
                    onProgress = onProgress
                )
                if (tempTargetFile.exists() && tempTargetFile.length() in 1L until outFile.length()) {
                    tempTargetFile.copyTo(outFile, overwrite = true)
                }
            } finally {
                tempTargetFile.delete()
            }
        } else if (targetBytes == null && originalBytes > 0L && outFile.length() > originalBytes) {
            context.contentResolver.openInputStream(pdfUri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
        }

        if (autoExport) {
            exportPdfToDeviceDocuments(outFile)
        }

        val item = buildLibraryItem(outFile, pageCountOverride = pageCount, isEncryptedOverride = false)
        val summary = CompressionSummary(
            originalBytes = if (originalBytes > 0L) originalBytes else item.sizeBytes,
            outputBytes = item.sizeBytes,
            fileCount = 1
        )
        item to summary
    }

    private fun recompressPdfResources(
        doc: PDDocument,
        resources: PDResources,
        maxEdge: Int,
        jpegQuality: Float,
        visited: MutableSet<COSBase>
    ) {
        val names = resources.xObjectNames?.toList().orEmpty()
        for (name in names) {
            val xObject = runCatching { resources.getXObject(name) }.getOrNull() ?: continue
            val cos = xObject.cosObject
            if (!visited.add(cos)) continue

            when (xObject) {
                is PDFormXObject -> {
                    xObject.resources?.let { nested ->
                        recompressPdfResources(doc, nested, maxEdge, jpegQuality, visited)
                    }
                }
                is PDImageXObject -> {
                    if (xObject.isStencil) continue
                    val rawBmp = runCatching { xObject.image }.getOrNull() ?: continue
                    var workingBmp = rawBmp
                    try {
                        if (rawBmp.width < 64 || rawBmp.height < 64) continue
                        val streamLen = runCatching { xObject.cosObject.length }.getOrDefault(0L)
                        val isAlreadySmallJpeg =
                            xObject.suffix.equals("jpg", ignoreCase = true) &&
                                max(rawBmp.width, rawBmp.height) <= maxEdge &&
                                streamLen in 1L..55_000L
                        if (isAlreadySmallJpeg) continue

                        if (rawBmp.hasAlpha()) {
                            workingBmp = flattenAlpha(rawBmp, android.graphics.Color.WHITE)
                        }

                        val maxSide = max(workingBmp.width, workingBmp.height)
                        if (maxSide > maxEdge) {
                            val ratio = maxEdge.toFloat() / maxSide.toFloat()
                            val targetW = (workingBmp.width * ratio).roundToInt().coerceAtLeast(32)
                            val targetH = (workingBmp.height * ratio).roundToInt().coerceAtLeast(32)
                            val scaled = Bitmap.createScaledBitmap(workingBmp, targetW, targetH, true)
                            if (scaled !== workingBmp && workingBmp !== rawBmp) {
                                workingBmp.recycle()
                            }
                            workingBmp = scaled
                        }

                        val replacement = JPEGFactory.createFromImage(doc, workingBmp, jpegQuality)
                        resources.put(name, replacement)
                        visited.add(replacement.cosObject)
                    } catch (_: Throwable) {
                    } finally {
                        if (workingBmp !== rawBmp && !workingBmp.isRecycled) {
                            workingBmp.recycle()
                        }
                        if (!rawBmp.isRecycled) {
                            rawBmp.recycle()
                        }
                    }
                }
            }
        }
    }

    private fun compressPdfToByteBudget(
        pdfUri: Uri,
        destFile: File,
        targetBytes: Long,
        pageCountHint: Int,
        onProgress: (Int, Int) -> Unit
    ) {
        val pfd = context.contentResolver.openFileDescriptor(pdfUri, "r")
            ?: throw IllegalStateException("Unable to open selected PDF.")

        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val count = renderer.pageCount.coerceAtLeast(1)
                val overheadEstimate = 24_000L + (count * 700L)
                val payloadBudget = (targetBytes - overheadEstimate).coerceAtLeast(160_000L)
                val perPageBudget = (payloadBudget / count).coerceAtLeast(10_000L)

                val initialMaxEdge = when {
                    perPageBudget >= 140_000L -> 1240
                    perPageBudget >= 70_000L -> 1020
                    perPageBudget >= 35_000L -> 840
                    else -> 680
                }
                val initialQuality = when {
                    perPageBudget >= 140_000L -> 66
                    perPageBudget >= 70_000L -> 56
                    perPageBudget >= 35_000L -> 46
                    else -> 36
                }

                val outDoc = PDDocument()
                try {
                    for (i in 0 until count) {
                        onProgress(i + 1, count.coerceAtLeast(pageCountHint))
                        renderer.openPage(i).use { page ->
                            val ptW = page.width.coerceAtLeast(100)
                            val ptH = page.height.coerceAtLeast(100)
                            val pageScale = initialMaxEdge.toFloat() / max(ptW, ptH).toFloat()
                            val renderW = (ptW * pageScale).roundToInt().coerceIn(280, initialMaxEdge)
                            val renderH = (ptH * pageScale).roundToInt().coerceIn(280, initialMaxEdge)

                            var bitmap = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                            try {
                                bitmap.eraseColor(android.graphics.Color.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                                val jpegBytes = encodeBitmapWithinBudget(
                                    source = bitmap,
                                    perPageBudget = perPageBudget,
                                    startQuality = initialQuality
                                )

                                val pdPage = PDPage(PDRectangle(ptW.toFloat(), ptH.toFloat()))
                                outDoc.addPage(pdPage)
                                val pdImage = JPEGFactory.createFromByteArray(outDoc, jpegBytes)
                                PDPageContentStream(outDoc, pdPage).use { stream ->
                                    stream.drawImage(pdImage, 0f, 0f, ptW.toFloat(), ptH.toFloat())
                                }
                            } finally {
                                if (!bitmap.isRecycled) bitmap.recycle()
                            }
                        }
                    }
                    outDoc.save(destFile)
                } finally {
                    outDoc.close()
                }
            }
        }
    }

    private fun encodeBitmapWithinBudget(
        source: Bitmap,
        perPageBudget: Long,
        startQuality: Int
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        var working = source
        var ownsWorking = false
        try {
            var q = startQuality
            while (q >= 22) {
                baos.reset()
                working.compress(Bitmap.CompressFormat.JPEG, q, baos)
                if (baos.size() <= perPageBudget) {
                    return baos.toByteArray()
                }
                q -= 10
            }

            var pass = 0
            while (baos.size() > perPageBudget && pass < 3 && max(working.width, working.height) > 420) {
                val nextW = (working.width * 0.76f).roundToInt().coerceAtLeast(240)
                val nextH = (working.height * 0.76f).roundToInt().coerceAtLeast(240)
                val scaled = Bitmap.createScaledBitmap(working, nextW, nextH, true)
                if (ownsWorking && scaled !== working && !working.isRecycled) {
                    working.recycle()
                }
                working = scaled
                ownsWorking = scaled !== source

                for (tryQ in intArrayOf(34, 24, 18)) {
                    baos.reset()
                    working.compress(Bitmap.CompressFormat.JPEG, tryQ, baos)
                    if (baos.size() <= perPageBudget) {
                        return baos.toByteArray()
                    }
                }
                pass++
            }
            return baos.toByteArray()
        } finally {
            if (ownsWorking && !working.isRecycled) {
                working.recycle()
            }
        }
    }

    suspend fun lockPdf(
        pdfUri: Uri,
        outputName: String,
        password: String,
        allowPrinting: Boolean,
        autoExport: Boolean
    ): LibraryFileItem = withContext(Dispatchers.IO) {
        require(password.isNotEmpty()) { "Enter a password to lock this PDF." }
        pdfBoxReady

        val cleanBase = sanitizeBaseName(outputName, "Locked_${timestampStamp()}")
        val outFile = uniqueTargetFile("$cleanBase.pdf")
        var pageCount = 1

        context.contentResolver.openInputStream(pdfUri)?.use { input ->
            val doc = try {
                PDDocument.load(input)
            } catch (_: InvalidPasswordException) {
                throw IllegalStateException("This PDF is already password-protected. Switch to Unlock PDF first.")
            }
            try {
                pageCount = doc.numberOfPages.coerceAtLeast(1)
                val accessPermission = AccessPermission().apply {
                    setCanPrint(allowPrinting)
                    setCanPrintDegraded(allowPrinting)
                    setCanModify(false)
                    setCanExtractContent(allowPrinting)
                    setCanModifyAnnotations(false)
                    setCanAssembleDocument(false)
                }
                val policy = StandardProtectionPolicy(password, password, accessPermission).apply {
                    encryptionKeyLength = 128
                    permissions = accessPermission
                }
                doc.protect(policy)
                doc.save(outFile)
            } finally {
                doc.close()
            }
        } ?: throw IllegalStateException("Unable to open selected PDF.")

        if (autoExport) {
            exportPdfToDeviceDocuments(outFile)
        }
        buildLibraryItem(outFile, pageCountOverride = pageCount, isEncryptedOverride = true)
    }

    suspend fun unlockPdf(
        pdfUri: Uri,
        outputName: String,
        password: String,
        autoExport: Boolean
    ): LibraryFileItem = withContext(Dispatchers.IO) {
        require(password.isNotEmpty()) { "Enter the PDF password to unlock it." }
        pdfBoxReady

        val cleanBase = sanitizeBaseName(outputName, "Unlocked_${timestampStamp()}")
        val outFile = uniqueTargetFile("$cleanBase.pdf")
        var pageCount = 1

        context.contentResolver.openInputStream(pdfUri)?.use { input ->
            val doc = try {
                PDDocument.load(input, password)
            } catch (_: InvalidPasswordException) {
                throw IllegalArgumentException("Incorrect password. Please try again.")
            }
            try {
                pageCount = doc.numberOfPages.coerceAtLeast(1)
                doc.isAllSecurityToBeRemoved = true
                doc.save(outFile)
            } finally {
                doc.close()
            }
        } ?: throw IllegalStateException("Unable to open selected PDF.")

        if (autoExport) {
            exportPdfToDeviceDocuments(outFile)
        }
        buildLibraryItem(outFile, pageCountOverride = pageCount, isEncryptedOverride = false)
    }

    suspend fun loadLibraryFiles(): List<LibraryFileItem> = withContext(Dispatchers.IO) {
        val files = libraryDir.listFiles() ?: return@withContext emptyList()
        files
            .filter { it.isFile && it.length() > 0L }
            .map { file -> buildLibraryItem(file) }
            .sortedByDescending { it.createdAtMillis }
    }

    suspend fun renderPdfPagePreview(filePath: String, pageIndex: Int, maxWidth: Int = 920): Bitmap? =
        withContext(Dispatchers.IO) {
            val file = File(filePath)
            if (!file.exists()) return@withContext null
            try {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withContext null
                        renderer.openPage(pageIndex).use { page ->
                            val scale = (maxWidth.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.5f, 3.0f)
                            val w = (page.width * scale).roundToInt().coerceAtLeast(120)
                            val h = (page.height * scale).roundToInt().coerceAtLeast(120)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp
                        }
                    }
                }
            } catch (_: SecurityException) {
                null
            }
        }

    suspend fun renameLibraryFile(filePath: String, newNameWithoutExt: String): LibraryFileItem? =
        withContext(Dispatchers.IO) {
            val src = File(filePath)
            if (!src.exists()) return@withContext null
            val ext = src.extension
            val cleanStem = sanitizeBaseName(newNameWithoutExt, src.nameWithoutExtension)
            val target = uniqueTargetFile("$cleanStem.$ext", excludeFile = src)
            if (src.renameTo(target)) {
                buildLibraryItem(target)
            } else null
        }

    suspend fun deleteLibraryFile(filePath: String): Boolean = withContext(Dispatchers.IO) {
        val file = File(filePath)
        file.exists() && file.delete()
    }

    suspend fun copyFileToDestinationUri(sourcePath: String, destUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            val src = File(sourcePath)
            if (!src.exists()) return@withContext false
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                src.inputStream().use { input ->
                    input.copyTo(out)
                }
            } != null
        }

    fun createCameraCaptureUri(): Uri {
        val camDir = File(context.cacheDir, "camera").apply {
            if (!exists()) mkdirs()
        }
        val photoFile = File(camDir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
    }

    suspend fun persistIncomingUriToCache(uri: Uri, isPdfHint: Boolean): Uri? = withContext(Dispatchers.IO) {
        if (uri.scheme == "file") return@withContext uri
        runCatching {
            val (name, _) = queryDisplayNameAndSize(uri)
            val ext = name?.substringAfterLast('.', "")
                ?.takeIf { it.isNotBlank() && it.length <= 5 }
                ?: if (isPdfHint) "pdf" else "jpg"
            val stem = sanitizeBaseName(name?.substringBeforeLast('.') ?: "", if (isPdfHint) "SharedPDF" else "SharedImg")
            val importDir = File(context.cacheDir, "shared_import").apply {
                if (!exists()) mkdirs()
            }
            val dest = File(importDir, "${stem}_${UUID.randomUUID().toString().take(6)}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            Uri.fromFile(dest)
        }.getOrNull()
    }

    fun getShareUri(filePath: String): Uri {
        val file = File(filePath)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun getUriForFile(filePath: String): Uri = Uri.fromFile(File(filePath))

    private fun buildLibraryItem(
        file: File,
        pageCountOverride: Int? = null,
        widthOverride: Int? = null,
        heightOverride: Int? = null,
        isEncryptedOverride: Boolean? = null
    ): LibraryFileItem {
        val ext = file.extension.lowercase(Locale.ROOT)
        val isPdf = ext == "pdf"
        var pageCount = pageCountOverride ?: 1
        var width = widthOverride ?: 0
        var height = heightOverride ?: 0
        var isEncrypted = isEncryptedOverride ?: false

        if (isPdf && pageCountOverride == null) {
            try {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer -> pageCount = renderer.pageCount }
                }
            } catch (_: SecurityException) {
                isEncrypted = true
                pageCount = 0
            } catch (_: Exception) {
            }
        } else if (!isPdf && (width == 0 || height == 0)) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            width = opts.outWidth.coerceAtLeast(0)
            height = opts.outHeight.coerceAtLeast(0)
        }

        return LibraryFileItem(
            id = file.absolutePath,
            filePath = file.absolutePath,
            name = file.name,
            isPdf = isPdf,
            extension = ext.uppercase(Locale.ROOT),
            sizeBytes = file.length(),
            createdAtMillis = file.lastModified(),
            pageCount = pageCount,
            width = width,
            height = height,
            isEncrypted = isEncrypted
        )
    }

    private fun decodeRotatedBitmap(
        uri: Uri,
        maxDimension: Int,
        extraRotationDegrees: Int
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sampleSize = 1
        while (max(rawW / sampleSize, rawH / sampleSize) > maxDimension) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val exifRotation = readExifRotation(uri)
        val totalRotation = (exifRotation + extraRotationDegrees) % 360

        val rotated = if (totalRotation != 0) {
            val matrix = Matrix().apply { postRotate(totalRotation.toFloat()) }
            Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
                if (it !== rawBitmap) rawBitmap.recycle()
            }
        } else {
            rawBitmap
        }

        val maxSide = max(rotated.width, rotated.height)
        return if (maxSide > maxDimension) {
            val ratio = maxDimension.toFloat() / maxSide
            val targetW = (rotated.width * ratio).roundToInt().coerceAtLeast(1)
            val targetH = (rotated.height * ratio).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(rotated, targetW, targetH, true).also {
                if (it !== rotated) rotated.recycle()
            }
        } else {
            rotated
        }
    }

    private fun recompressJpegForPdf(source: Bitmap, quality: Int): Bitmap {
        val baos = ByteArrayOutputStream()
        val ok = source.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(35, 98), baos)
        if (!ok) return source
        val bytes = baos.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: source
    }

    private fun flattenAlpha(source: Bitmap, bgArgb: Int): Bitmap {
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(bgArgb)
        canvas.drawBitmap(source, 0f, 0f, null)
        return result
    }

    private fun readExifRotation(uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        }.getOrDefault(0)
    }

    private fun queryDisplayNameAndSize(uri: Uri): Pair<String?, Long> {
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            val file = File(uri.path!!)
            if (file.exists()) return file.name to file.length()
        }
        var name: String? = null
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }

    private fun exportPdfToDeviceDocuments(file: File) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOCUMENTS}/LeafPDF")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Files.getContentUri("external"), values) ?: return
            resolver.openOutputStream(itemUri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(itemUri, values, null, null)
        }
    }

    private fun exportImageToDevicePictures(file: File, mimeType: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LeafPDF")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
            resolver.openOutputStream(itemUri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(itemUri, values, null, null)
        }
    }

    private fun uniqueTargetFile(desiredName: String, excludeFile: File? = null): File {
        var candidate = File(libraryDir, desiredName)
        if (!candidate.exists() || (excludeFile != null && candidate.absolutePath == excludeFile.absolutePath)) {
            return candidate
        }
        val stem = candidate.nameWithoutExtension
        val ext = candidate.extension
        var counter = 2
        while (candidate.exists()) {
            candidate = File(libraryDir, "${stem}_$counter.$ext")
            counter++
        }
        return candidate
    }

    private fun sanitizeBaseName(raw: String, fallback: String): String {
        val trimmed = raw.trim()
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trimEnd('.')
        return trimmed.ifBlank { fallback }
    }

    private fun timestampStamp(): String =
        SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
}
