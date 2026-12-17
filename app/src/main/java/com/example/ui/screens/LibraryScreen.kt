package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.LibraryFilter
import com.example.data.LibrarySort
import com.example.ui.LeafPdfUiState
import com.example.ui.components.EditorialCardShell
import com.example.ui.components.HeaderCircleButton
import com.example.ui.components.LeafMenuItem
import com.example.ui.components.LeafPopupMenu
import com.example.ui.components.PillChip
import com.example.ui.formatFileSize
import com.example.ui.formatShortDate
import com.example.ui.theme.LeafTheme
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun LibraryScreen(
    state: LeafPdfUiState,
    onFilterChange: (LibraryFilter) -> Unit,
    onSortChange: (LibrarySort) -> Unit,
    onSearchChange: (String) -> Unit,
    onPreviewItem: (LibraryFileItem) -> Unit,
    onShareItem: (LibraryFileItem) -> Unit,
    onSaveAsItem: (LibraryFileItem) -> Unit,
    onRenameItem: (LibraryFileItem, String) -> Unit,
    onDeleteItem: (LibraryFileItem) -> Unit,
    onCreateFirstPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<LibraryFileItem?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showScrollTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 2 ||
                (listState.firstVisibleItemIndex == 2 && listState.firstVisibleItemScrollOffset > 120)
        }
    }
    val onRequestRename = remember { { item: LibraryFileItem -> renameTarget = item } }
    val headerSummary = remember(state.libraryFiles.size, state.totalStorageBytes) {
        "${state.libraryFiles.size} saved • ${formatFileSize(state.totalStorageBytes)}"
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
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "library_header", contentType = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Library",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = headerSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box {
                        HeaderCircleButton(
                            icon = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sort files",
                            onClick = { sortMenuExpanded = true },
                            modifier = Modifier.testTag("library_sort_button")
                        )
                        if (sortMenuExpanded) {
                            LeafPopupMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                LibrarySort.entries.forEach { sortOption ->
                                    LeafMenuItem(
                                        title = sortOption.label,
                                        subtitle = sortOption.subtitle,
                                        icon = Icons.Filled.SwapVert,
                                        isActive = state.librarySort == sortOption,
                                        onClick = {
                                            onSortChange(sortOption)
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "search_bar", contentType = "search") {
                val onSurface = MaterialTheme.colorScheme.onSurface
                val muted = MaterialTheme.colorScheme.onSurfaceVariant
                val surface = MaterialTheme.colorScheme.surface
                OutlinedTextField(
                    value = state.librarySearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search PDFs and images...", color = muted) },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = muted)
                    },
                    trailingIcon = {
                        if (state.librarySearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = muted)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = onSurface,
                        unfocusedTextColor = onSurface,
                        focusedContainerColor = surface,
                        unfocusedContainerColor = surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        cursorColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )
            }

            item(key = "filter_chips", contentType = "filters") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LibraryFilter.entries, key = { it.name }) { filter ->
                        PillChip(
                            label = filter.label,
                            selected = state.libraryFilter == filter,
                            onClick = { onFilterChange(filter) },
                            modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (state.filteredLibraryFiles.isEmpty()) {
                item(key = "library_empty", contentType = "empty") {
                    EditorialCardShell(onClick = null, elevated = true) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FolderOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (state.libraryFiles.isEmpty()) {
                                    "No saved files yet"
                                } else {
                                    "No matching files"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (state.libraryFiles.isEmpty()) {
                                    "Create a PDF from photos or convert an image and it will appear right here offline."
                                } else {
                                    "Try clearing your search or switching the filter chip above."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (state.libraryFiles.isEmpty()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onCreateFirstPdf,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Make Your First PDF", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            } else {
                items(
                    items = state.filteredLibraryFiles,
                    key = { it.id },
                    contentType = { if (it.isPdf) "pdf_item" else "image_item" }
                ) { item ->
                    LibraryFileCard(
                        item = item,
                        onPreviewItem = onPreviewItem,
                        onShareItem = onShareItem,
                        onSaveAsItem = onSaveAsItem,
                        onRequestRenameItem = onRequestRename,
                        onDeleteItem = onDeleteItem
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showScrollTop,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 104.dp)
        ) {
            HeaderCircleButton(
                icon = Icons.Filled.ArrowUpward,
                contentDescription = "Scroll to top",
                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                modifier = Modifier.testTag("library_scroll_top_button")
            )
        }
    }

    renameTarget?.let { item ->
        RenameFileDialog(
            currentName = item.name.substringBeforeLast('.'),
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                onRenameItem(item, newName)
                renameTarget = null
            }
        )
    }
}

@Composable
private fun LibraryFileCard(
    item: LibraryFileItem,
    onPreviewItem: (LibraryFileItem) -> Unit,
    onShareItem: (LibraryFileItem) -> Unit,
    onSaveAsItem: (LibraryFileItem) -> Unit,
    onRequestRenameItem: (LibraryFileItem) -> Unit,
    onDeleteItem: (LibraryFileItem) -> Unit
) {
    val ext = LeafTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }
    val onCardClick = remember(item, onPreviewItem) { { onPreviewItem(item) } }

    EditorialCardShell(
        onClick = onCardClick,
        cornerRadius = 24.dp,
        horizontalPadding = 14.dp,
        verticalPadding = 14.dp,
        modifier = Modifier.testTag("library_card_${item.name}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.isPdf) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ext.coralBadgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = "PDF document",
                        tint = ext.coralBadgeInk,
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else {
                val context = LocalContext.current
                val request = remember(item.filePath) {
                    ImageRequest.Builder(context)
                        .data(File(item.filePath))
                        .size(240, 240)
                        .precision(Precision.INEXACT)
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (item.isPdf) ext.coralBadgeBg else ext.skyBadgeBg
                    ) {
                        Text(
                            text = item.extension,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (item.isPdf) ext.coralBadgeInk else ext.skyBadgeInk,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    val detail = remember(item.isPdf, item.isEncrypted, item.pageCount, item.width, item.height, item.sizeBytes) {
                        if (item.isPdf) {
                            val prefix = if (item.isEncrypted) "Locked" else "${item.pageCount} pg"
                            "$prefix • ${formatFileSize(item.sizeBytes)}"
                        } else if (item.width > 0 && item.height > 0) {
                            "${item.width}×${item.height} • ${formatFileSize(item.sizeBytes)}"
                        } else {
                            formatFileSize(item.sizeBytes)
                        }
                    }
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                val dateLabel = remember(item.createdAtMillis) { formatShortDate(item.createdAtMillis) }
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "File options",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (menuExpanded) {
                    LeafPopupMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        LeafMenuItem(
                            title = "Preview",
                            icon = Icons.Filled.Visibility,
                            onClick = {
                                menuExpanded = false
                                onPreviewItem(item)
                            }
                        )
                        LeafMenuItem(
                            title = "Share",
                            icon = Icons.Filled.Share,
                            onClick = {
                                menuExpanded = false
                                onShareItem(item)
                            }
                        )
                        LeafMenuItem(
                            title = "Save Copy As...",
                            icon = Icons.Filled.Download,
                            onClick = {
                                menuExpanded = false
                                onSaveAsItem(item)
                            }
                        )
                        LeafMenuItem(
                            title = "Rename",
                            icon = Icons.Filled.Edit,
                            onClick = {
                                menuExpanded = false
                                onRequestRenameItem(item)
                            }
                        )
                        LeafMenuItem(
                            title = "Delete",
                            icon = Icons.Filled.Delete,
                            tint = ext.coralBadgeInk,
                            onClick = {
                                menuExpanded = false
                                onDeleteItem(item)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RenameFileDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(currentName) { mutableStateOf(currentName) }
    val onSurface = MaterialTheme.colorScheme.onSurface
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(text = "Rename File", style = MaterialTheme.typography.titleLarge, color = onSurface)
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = onSurface,
                    unfocusedTextColor = onSurface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    cursorColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                enabled = text.isNotBlank(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
