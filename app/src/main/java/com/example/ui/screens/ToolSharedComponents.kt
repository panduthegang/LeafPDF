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
import com.example.ui.components.PillChip
import com.example.ui.formatFileSize
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.CoralBadgeBg
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.MintBadgeBg
import com.example.ui.theme.MintBadgeInk
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SageGlowAccent
import com.example.ui.theme.SoftPillSurface
import com.example.ui.theme.SubtleBorder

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
                        .background(SoftPillSurface)
                        .graphicsLayer {
                            if (item.rotationDegrees != 0) {
                                rotationZ = item.rotationDegrees.toFloat()
                            }
                        }
                )
                Surface(
                    shape = CircleShape,
                    color = CharcoalInk,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (showReorderAndRotate) "Page ${index + 1}" else item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = CharcoalInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = detailLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onRemoveClick) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove image",
                    tint = MutedGray,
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
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = SoftPillSurface,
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
                tint = if (enabled) CharcoalInk else MutedGray.copy(alpha = 0.4f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) CharcoalInk else MutedGray.copy(alpha = 0.4f),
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
                    .background(CoralBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PictureAsPdf,
                    contentDescription = null,
                    tint = ErrorCoral,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = CharcoalInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = detailLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray
                )
            }
            if (allowReorder && total > 1) {
                IconButton(onClick = onMoveUpClick, enabled = index > 0) {
                    Icon(
                        imageVector = Icons.Filled.ArrowUpward,
                        contentDescription = "Move PDF up",
                        tint = if (index > 0) CharcoalInk else MutedGray.copy(alpha = 0.35f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onMoveDownClick, enabled = index < total - 1) {
                    Icon(
                        imageVector = Icons.Filled.ArrowDownward,
                        contentDescription = "Move PDF down",
                        tint = if (index < total - 1) CharcoalInk else MutedGray.copy(alpha = 0.35f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            IconButton(onClick = onRemoveClick) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove PDF",
                    tint = MutedGray,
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
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        placeholder = { Text(placeholder, color = MutedGray) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CharcoalInk,
            unfocusedBorderColor = SubtleBorder,
            focusedContainerColor = SoftPillSurface.copy(alpha = 0.45f),
            unfocusedContainerColor = SoftPillSurface.copy(alpha = 0.45f),
            cursorColor = CharcoalInk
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
            color = CharcoalInk
        )
        Spacer(modifier = Modifier.height(10.dp))
        val fraction = if (progress.total > 0) {
            (progress.current.toFloat() / progress.total).coerceIn(0f, 1f)
        } else 0f
        LinearProgressIndicator(
            progress = { fraction },
            color = CharcoalInk,
            trackColor = SoftPillSurface,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}

@Composable
fun ToolResultCard(
    result: ToolResult,
    onPreview: (LibraryFileItem) -> Unit,
    onShare: (LibraryFileItem) -> Unit,
    onSaveAs: (LibraryFileItem) -> Unit
) {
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
                    .background(MintBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MintBadgeInk,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = CharcoalInk
                )
                Text(
                    text = result.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray
                )
            }
        }

        result.compressionSummary?.let { comp ->
            if (comp.originalBytes > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MintBadgeBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${formatFileSize(comp.originalBytes)} → ${formatFileSize(comp.outputBytes)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MintBadgeInk
                        )
                        Text(
                            text = if (comp.savedPercent > 0) "${comp.savedPercent}% smaller" else "Optimized",
                            style = MaterialTheme.typography.labelLarge,
                            color = MintBadgeInk
                        )
                    }
                }
            }
        }

        val primary = result.createdItems.firstOrNull()
        if (primary != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onPreview(primary) },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CharcoalInk,
                        contentColor = PureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("result_preview_button")
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Preview", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = { onShare(primary) },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, SubtleBorder),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = CharcoalInk, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share", style = MaterialTheme.typography.labelLarge, color = CharcoalInk, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = { onSaveAs(primary) },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, SubtleBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = "Save As", tint = CharcoalInk, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (result.createdItems.size > 1) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "All ${result.createdItems.size} created files are saved in your Library tab.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedGray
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
            color = CharcoalInk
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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Or pick from your LeafPDF Library",
            style = MaterialTheme.typography.labelLarge,
            color = MutedGray
        )
        pdfs.take(5).forEach { pdf ->
            Surface(
                onClick = { onPickLibraryPdf(pdf) },
                shape = RoundedCornerShape(16.dp),
                color = PureWhite,
                border = BorderStroke(0.85.dp, SageGlowAccent)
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
                        tint = ErrorCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = pdf.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = CharcoalInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (pdf.isEncrypted) "Locked" else "${pdf.pageCount} pg",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGray
                    )
                }
            }
        }
    }
}
