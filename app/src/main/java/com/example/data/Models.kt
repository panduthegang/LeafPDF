package com.example.data

import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Immutable

@Immutable
enum class PdfPageSize(val label: String, val subtitle: String, val widthPt: Int, val heightPt: Int) {
    A4("A4", "210 × 297 mm", 595, 842),
    LETTER("US Letter", "8.5 × 11 in", 612, 792),
    FIT("Fit Image", "Original ratio", 0, 0)
}

@Immutable
enum class PdfMargin(val label: String, val marginPt: Int) {
    NONE("None", 0),
    COMPACT("Compact", 18),
    STANDARD("Standard", 36)
}

@Immutable
enum class ImageOutputFormat(
    val label: String,
    val ext: String,
    val mimeType: String
) {
    JPG("JPG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png"),
    WEBP("WEBP", "webp", "image/webp");

    @Suppress("DEPRECATION")
    fun toBitmapCompressFormat(): Bitmap.CompressFormat = when (this) {
        JPG -> Bitmap.CompressFormat.JPEG
        PNG -> Bitmap.CompressFormat.PNG
        WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }
    }
}

@Immutable
enum class AlphaFillColor(val label: String, val argb: Int) {
    WHITE("Pure White", android.graphics.Color.WHITE),
    SAGE("Soft Sage", 0xFFEFF4EE.toInt()),
    CHARCOAL("Charcoal", 0xFF111315.toInt())
}

@Immutable
enum class StudioTool(
    val title: String,
    val subtitle: String,
    val badge: String
) {
    IMAGES_TO_PDF(
        title = "Images to PDF",
        subtitle = "Combine single or multiple photos into a clean multi-page PDF",
        badge = "PDF Maker"
    ),
    FORMAT_CONVERTER(
        title = "JPG / PNG / WEBP",
        subtitle = "Batch convert photo formats cleanly with background fill control",
        badge = "Converter"
    ),
    PDF_TO_IMAGES(
        title = "PDF to Images",
        subtitle = "Extract every page of any PDF into crisp PNG or JPG pictures",
        badge = "Extractor"
    ),
    COMPRESS_IMAGE(
        title = "Compress & Resize",
        subtitle = "Shrink image file sizes offline with live before-and-after savings",
        badge = "Optimizer"
    ),
    MERGE_PDFS(
        title = "Merge PDFs",
        subtitle = "Reorder and join multiple PDF documents into one unified file",
        badge = "Combiner"
    ),
    SPLIT_PDF(
        title = "Split PDF",
        subtitle = "Divide a multi-page PDF into separate files by page range or single pages",
        badge = "Splitter"
    ),
    COMPRESS_PDF(
        title = "Compress PDF",
        subtitle = "Shrink 50+ MB PDFs down to 1–2 MB offline while preserving readability",
        badge = "PDF Shrink"
    ),
    PROTECT_PDF(
        title = "Lock / Unlock PDF",
        subtitle = "Password-protect sensitive PDFs or remove an existing lock offline",
        badge = "Security"
    )
}

@Immutable
enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Immutable
enum class PdfCompressionPreset(
    val label: String,
    val subtitle: String,
    val targetBytes: Long?
) {
    BALANCED("Balanced", "Keep selectable text", null),
    UNDER_2MB("Under 2 MB", "Portal target ≤ 2 MB", 1_950_000L),
    UNDER_1MB("Under 1 MB", "Max shrink ≤ 1 MB", 950_000L)
}

@Immutable
enum class PdfSecurityMode(val label: String) {
    LOCK("Lock PDF"),
    UNLOCK("Unlock PDF")
}

@Immutable
enum class LibraryFilter(val label: String) {
    ALL("All Files"),
    PDF("PDFs"),
    IMAGE("Images")
}

@Immutable
enum class LibrarySort(val label: String, val subtitle: String) {
    NEWEST("Newest First", "Most recently created"),
    LARGEST("Largest First", "Sorted by file size"),
    NAME_AZ("Name A–Z", "Alphabetical order")
}

@Immutable
data class SelectedImageItem(
    val id: String,
    val uri: Uri,
    val displayName: String,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val rotationDegrees: Int = 0
)

@Immutable
data class SelectedPdfItem(
    val id: String,
    val uri: Uri,
    val displayName: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val isEncrypted: Boolean = false
)

@Immutable
data class SplitPdfPart(
    val id: String,
    val singlePageOnly: Boolean = false,
    val fromPageInput: String = "1",
    val toPageInput: String = "1",
    val customName: String = ""
) {
    fun resolveRange(totalPages: Int): IntRange? {
        if (totalPages < 1) return null
        val from = fromPageInput.trim().toIntOrNull() ?: return null
        if (from !in 1..totalPages) return null
        if (singlePageOnly) return from..from
        val to = toPageInput.trim().toIntOrNull() ?: return null
        if (to !in 1..totalPages || from > to) return null
        return from..to
    }

    fun validationError(totalPages: Int): String? {
        if (totalPages < 2) return "PDF needs at least 2 pages to split."
        val from = fromPageInput.trim().toIntOrNull()
            ?: return if (singlePageOnly) "Enter a page number (1–$totalPages)" else "Enter a start page (1–$totalPages)"
        if (from !in 1..totalPages) {
            return "Page must be between 1 and $totalPages"
        }
        if (singlePageOnly) return null
        val to = toPageInput.trim().toIntOrNull()
            ?: return "Enter an end page (1–$totalPages)"
        if (to !in 1..totalPages) {
            return "End page must be between 1 and $totalPages"
        }
        if (from > to) {
            return "Start page ($from) cannot be after end page ($to)"
        }
        return null
    }
}

@Immutable
data class LibraryFileItem(
    val id: String,
    val filePath: String,
    val name: String,
    val isPdf: Boolean,
    val extension: String,
    val sizeBytes: Long,
    val createdAtMillis: Long,
    val pageCount: Int = 1,
    val width: Int = 0,
    val height: Int = 0,
    val isEncrypted: Boolean = false
)

@Immutable
data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val defaultPageSize: PdfPageSize = PdfPageSize.A4,
    val defaultMargin: PdfMargin = PdfMargin.COMPACT,
    val defaultQuality: Int = 85,
    val autoExportToDeviceFolders: Boolean = true
)

@Immutable
data class CompressionSummary(
    val originalBytes: Long,
    val outputBytes: Long,
    val fileCount: Int
) {
    val savedPercent: Int
        get() = if (originalBytes > 0 && outputBytes < originalBytes) {
            (((originalBytes - outputBytes) * 100.0) / originalBytes).toInt().coerceIn(0, 99)
        } else 0
}
