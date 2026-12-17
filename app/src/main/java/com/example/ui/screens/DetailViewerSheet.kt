package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.LibraryFileItem
import com.example.ui.components.EditorialDetailBottomSheet
import com.example.ui.formatFileSize
import com.example.ui.formatShortDate
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.CoralBadgeBg
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.MintBadgeBg
import com.example.ui.theme.MintBadgeInk
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftPillSurface
import com.example.ui.theme.SubtleBorder
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailViewerSheet(
    item: LibraryFileItem,
    pdfPages: List<Bitmap>,
    isLoadingPdfPages: Boolean,
    onDismiss: () -> Unit,
    onShare: (LibraryFileItem) -> Unit,
    onSaveAs: (LibraryFileItem) -> Unit,
    onExtractPdfImages: (LibraryFileItem) -> Unit,
    onProtectPdf: (LibraryFileItem) -> Unit,
    onConvertImage: (LibraryFileItem) -> Unit,
    onDelete: (LibraryFileItem) -> Unit
) {
    val context = LocalContext.current
    val heroRequest = remember(item.filePath) {
        ImageRequest.Builder(context)
            .data(File(item.filePath))
            .size(1080, 900)
            .precision(Precision.INEXACT)
            .crossfade(true)
            .build()
    }

    EditorialDetailBottomSheet(
        title = item.name,
        hasHeroImage = !item.isPdf,
        onDismiss = onDismiss,
        heroImageContent = {
            if (!item.isPdf) {
                AsyncImage(
                    model = heroRequest,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SoftPillSurface)
                )
            }
        }
    ) {
        item(key = "sheet_metadata_actions", contentType = "metadata") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                if (!item.isPdf) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = CharcoalInk
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                val sizeText = remember(item.sizeBytes) { formatFileSize(item.sizeBytes) }
                val dateText = remember(item.createdAtMillis) { formatShortDate(item.createdAtMillis) }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetaBadge(item.extension)
                    MetaBadge(sizeText)
                    if (item.isPdf) {
                        MetaBadge(if (item.isEncrypted) "Locked" else "${item.pageCount} page(s)")
                    } else if (item.width > 0 && item.height > 0) {
                        MetaBadge("${item.width} × ${item.height}")
                    }
                    MetaBadge(dateText)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onShare(item) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CharcoalInk,
                            contentColor = PureWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Share", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { onSaveAs(item) },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SubtleBorder),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = CharcoalInk, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Copy", style = MaterialTheme.typography.labelLarge, color = CharcoalInk)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            when {
                                item.isPdf && item.isEncrypted -> onProtectPdf(item)
                                item.isPdf -> onExtractPdfImages(item)
                                else -> onConvertImage(item)
                            }
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SubtleBorder),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = when {
                                item.isPdf && item.isEncrypted -> Icons.Filled.LockOpen
                                item.isPdf -> Icons.Filled.Image
                                else -> Icons.Filled.SwapHoriz
                            },
                            contentDescription = null,
                            tint = CharcoalInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                item.isPdf && item.isEncrypted -> "Unlock PDF"
                                item.isPdf -> "Extract Pages"
                                else -> "Convert Format"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = CharcoalInk,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    if (item.isPdf && !item.isEncrypted) {
                        OutlinedButton(
                            onClick = { onProtectPdf(item) },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, SubtleBorder),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Lock PDF",
                                tint = CharcoalInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { onDelete(item) },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, CoralBadgeBg),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete file",
                            tint = ErrorCoral,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (item.isPdf) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "Document Preview",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalInk
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        if (item.isPdf) {
            if (item.isEncrypted) {
                item(key = "sheet_locked_notice", contentType = "locked_notice") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MintBadgeBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MintBadgeInk,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "This PDF is password-protected. Tap Unlock PDF above and enter your password to preview or extract pages.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MintBadgeInk
                            )
                        }
                    }
                }
            } else if (isLoadingPdfPages) {
                item(key = "sheet_loading_pages", contentType = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CharcoalInk)
                    }
                }
            } else {
                itemsIndexed(
                    items = pdfPages,
                    key = { idx, _ -> "${item.id}_page_$idx" },
                    contentType = { _, _ -> "pdf_page" }
                ) { idx, bmp ->
                    val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                    val ratio = remember(bmp) {
                        (bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.4f, 2.2f)
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SoftPillSurface,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = "Page ${idx + 1}",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(ratio)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(PureWhite)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Page ${idx + 1} of ${item.pageCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedGray
                            )
                        }
                    }
                }

                if (item.pageCount > pdfPages.size) {
                    item(key = "sheet_more_pages_notice", contentType = "notice") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MintBadgeBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            Text(
                                text = "Showing first ${pdfPages.size} of ${item.pageCount} pages in quick preview.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MintBadgeInk,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = SoftPillSurface
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = CharcoalInk,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
