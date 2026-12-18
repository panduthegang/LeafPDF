package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.LibraryFileItem
import com.example.data.SelectedImageItem
import com.example.data.SelectedPdfItem
import com.example.ui.ProcessingProgress
import com.example.ui.ToolResult
import com.example.ui.components.EditorialCardShell
import com.example.ui.components.LeafPrimaryButton
import com.example.ui.components.PillChip
import com.example.ui.formatFileSize
import com.example.ui.theme.LeafTheme

@Composable
fun SelectedImageRowCard(
    index: Int,
    total: Int,
    item: SelectedImageItem,
    showReorderAndRotate: Boolean,
    onMoveByDelta: (Int, Int) -> Unit,
    onRotateId: (String) -> Unit,
    onRemoveId: (String) -> Unit
) {
    val context = LocalContext.current
    val thumbRequest = remember(item.uri) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(240, 240)
            .precision(Precision.INEXACT)
            .crossfade(true)
            .build()
    }
    val detailLabel = remember(item.sizeBytes, item.rotationDegrees) {
        val sizePart = if (item.sizeBytes > 0) formatFileSize(item.sizeBytes) else "Ready"
        val rotPart = if (item.rotationDegrees != 0) " • Rotated ${item.rotationDegrees}°" else ""
        "$sizePart$rotPart"
    }
    val onMoveUpClick = remember(index, onMoveByDelta) { { onMoveByDelta(index, -1) } }
    val onMoveDownClick = remember(index, onMoveByDelta) { { onMoveByDelta(index, 1) } }
    val onRotateClick = remember(item.id, onRotateId) { { onRotateId(item.id) } }
    val onRemoveClick = remember(item.id, onRemoveId) { { onRemoveId(item.id) } }

    EditorialCardShell(
        onClick = null,
        cornerRadius = 22.dp,
        horizontalPadding = 14.dp,
        verticalPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                AsyncImage(
                    model = thumbRequest,
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .graphicsLayer {
                            if (item.rotationDegrees != 0) {
                                rotationZ = item.rotationDegrees.toFloat()
                            }
                        }
                )
                val badgeExt = LeafTheme.colors
                Surface(
                    shape = CircleShape,
                    color = if (badgeExt.isDark) MaterialTheme.colorScheme.primary else badgeExt.activeHaloStart,
                    border = BorderStroke(1.dp, badgeExt.primaryButtonBorder),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (badgeExt.isDark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (showReorderAndRotate) "Page ${index + 1}" else item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = detailLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onRemoveClick) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove image",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        if (showReorderAndRotate) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (total > 1) {
                    CompactCardActionPill(
                        icon = Icons.Filled.ArrowUpward,
                        label = "Up",
                        enabled = index > 0,
                        onClick = onMoveUpClick
                    )
                    CompactCardActionPill(
                        icon = Icons.Filled.ArrowDownward,
                        label = "Down",
                        enabled = index < total - 1,
                        onClick = onMoveDownClick
                    )
                }
                CompactCardActionPill(
                    icon = Icons.AutoMirrored.Filled.RotateRight,
                    label = "Rotate",
                    enabled = true,
                    onClick = onRotateClick
                )
            }
        }
    }
}

@Composable
private fun CompactCardActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val activeInk = MaterialTheme.colorScheme.onSurface
    val disabledInk = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) activeInk else disabledInk,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) activeInk else disabledInk,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun SelectedPdfRowCard(
    index: Int,
    total: Int,
    item: SelectedPdfItem,
    allowReorder: Boolean,
    onMoveByDelta: (Int, Int) -> Unit,
    onRemoveId: (String) -> Unit
) {
    val ext = LeafTheme.colors
    val detailLabel = remember(item.sizeBytes, item.isEncrypted, item.pageCount) {
        val sizePart = if (item.sizeBytes > 0) " • ${formatFileSize(item.sizeBytes)}" else ""
        val pageOrLock = if (item.isEncrypted) "Locked PDF" else "${item.pageCount} page(s)"
        "$pageOrLock$sizePart"
    }
    val onMoveUpClick = remember(index, onMoveByDelta) { { onMoveByDelta(index, -1) } }
    val onMoveDownClick = remember(index, onMoveByDelta) { { onMoveByDelta(index, 1) } }
    val onRemoveClick = remember(item.id, onRemoveId) { { onRemoveId(item.id) } }

    EditorialCardShell(
        onClick = null,
        cornerRadius = 22.dp,
        horizontalPadding = 14.dp,
        verticalPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ext.coralBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PictureAsPdf,
                    contentDescription = null,
                    tint = ext.coralBadgeInk,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = detailLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (allowReorder && total > 1) {
                IconButton(onClick = onMoveUpClick, enabled = index > 0) {
                    Icon(
                        imageVector = Icons.Filled.ArrowUpward,
                        contentDescription = "Move PDF up",
                        tint = if (index > 0) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        },
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onMoveDownClick, enabled = index < total - 1) {
                    Icon(
                        imageVector = Icons.Filled.ArrowDownward,
                        contentDescription = "Move PDF down",
                        tint = if (index < total - 1) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        },
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            IconButton(onClick = onRemoveClick) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove PDF",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
fun LeafTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val container = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        placeholder = { Text(placeholder, color = muted) },
        singleLine = true,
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
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun ProcessingBanner(progress: ProcessingProgress) {
    if (!progress.isProcessing) return
    EditorialCardShell(onClick = null, cornerRadius = 22.dp) {
        Text(
            text = progress.label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(10.dp))
        val fraction = if (progress.total > 0) {
            (progress.current.toFloat() / progress.total).coerceIn(0f, 1f)
        } else 0f
        LinearProgressIndicator(
            progress = { fraction },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolResultCard(
    result: ToolResult,
    onPreview: (LibraryFileItem) -> Unit,
    onShare: (LibraryFileItem) -> Unit,
    onSaveAs: (LibraryFileItem) -> Unit
) {
    val ext = LeafTheme.colors
    EditorialCardShell(
        onClick = null,
        elevated = true,
        cornerRadius = 26.dp,
        modifier = Modifier.testTag("tool_result_card")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ext.mintBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = ext.mintBadgeInk,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = result.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        result.compressionSummary?.let { comp ->
            if (comp.originalBytes > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.mintBadgeBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${formatFileSize(comp.originalBytes)} → ${formatFileSize(comp.outputBytes)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ext.mintBadgeInk,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        Text(
                            text = if (comp.savedPercent > 0) "${comp.savedPercent}% smaller" else "Optimized",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.mintBadgeInk,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
            }
        }

        if (result.createdItems.size == 1) {
            val primary = result.createdItems.first()
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LeafPrimaryButton(
                    text = "Preview",
                    icon = Icons.Filled.Visibility,
                    onClick = { onPreview(primary) },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_preview_button")
                )
                OutlinedButton(
                    onClick = { onShare(primary) },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Share",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                OutlinedButton(
                    onClick = { onSaveAs(primary) },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        Icons.Filled.Download,
                        contentDescription = "Save As",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else if (result.createdItems.size > 1) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                result.createdItems.take(8).forEachIndexed { idx, created ->
                    Surface(
                        onClick = { onPreview(created) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.testTag("result_item_$idx")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = created.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (created.isPdf) {
                                        "${created.pageCount} page(s) • ${formatFileSize(created.sizeBytes)}"
                                    } else {
                                        "${created.extension} • ${formatFileSize(created.sizeBytes)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onPreview(created) }) {
                                Icon(
                                    imageVector = Icons.Filled.Visibility,
                                    contentDescription = "Preview ${created.name}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(onClick = { onShare(created) }) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share ${created.name}",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onSaveAs(created) }) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = "Save ${created.name}",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "All ${result.createdItems.size} created files are saved in your Library tab.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChipGroupSection(
    title: String,
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                PillChip(
                    label = labelOf(item),
                    selected = item == selected,
                    onClick = { onSelect(item) }
                )
            }
        }
    }
}

@Composable
fun LibraryPdfQuickPicker(
    pdfs: List<LibraryFileItem>,
    onPickLibraryPdf: (LibraryFileItem) -> Unit
) {
    if (pdfs.isEmpty()) return
    val ext = LeafTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Or pick from your LeafPDF Library",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        pdfs.take(5).forEach { pdf ->
            Surface(
                onClick = { onPickLibraryPdf(pdf) },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.85.dp, ext.sageGlowAccent)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        tint = ext.coralBadgeInk,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = pdf.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (pdf.isEncrypted) "Locked" else "${pdf.pageCount} pg",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
