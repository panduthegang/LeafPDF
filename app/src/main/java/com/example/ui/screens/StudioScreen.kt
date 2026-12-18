package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.LibraryFileItem
import com.example.data.StudioTool
import com.example.ui.LeafPdfUiState
import com.example.ui.components.EditorialCardShell
import com.example.ui.components.HeaderCircleButton
import com.example.ui.components.LeafPrimaryButton
import com.example.ui.formatFileSize
import com.example.ui.theme.LeafTheme
import java.io.File
import kotlin.math.max

@Composable
fun StudioScreen(
    state: LeafPdfUiState,
    onOpenTool: (StudioTool) -> Unit,
    onOpenLibraryTab: () -> Unit,
    onPreviewItem: (LibraryFileItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LeafTheme.colors
    val listState = rememberLazyListState()
    val recentFiles = remember(state.libraryFiles) { state.libraryFiles.take(8) }
    val openPdfMaker = remember(onOpenTool) { { onOpenTool(StudioTool.IMAGES_TO_PDF) } }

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
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "studio_header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ext.mintBadgeBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.OfflinePin,
                                        contentDescription = null,
                                        tint = ext.mintBadgeInk,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "100% OFFLINE STUDIO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.mintBadgeInk,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "LeafPDF",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Create PDFs & convert images on-device",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HeaderCircleButton(
                        icon = Icons.Filled.FolderOpen,
                        contentDescription = "Open Library",
                        onClick = onOpenLibraryTab,
                        modifier = Modifier.testTag("studio_library_shortcut")
                    )
                }
            }

            item(key = "hero_card", contentType = "hero") {
                EditorialCardShell(
                    onClick = openPdfMaker,
                    elevated = true,
                    modifier = Modifier.testTag("hero_images_to_pdf_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_studio_hero_1797492843214),
                            contentDescription = "Create PDF from photos",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (ext.isDark) MaterialTheme.colorScheme.primary else Color.Transparent,
                            border = BorderStroke(1.25.dp, ext.primaryButtonBorder),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                                .clip(RoundedCornerShape(50))
                                .then(
                                    if (!ext.isDark) {
                                        Modifier.drawBehind {
                                            drawRect(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(ext.activeHaloEnd, ext.activeHaloStart),
                                                    center = Offset(size.width * 0.5f, size.height * 0.45f),
                                                    radius = max(size.width, size.height) * 0.7f
                                                )
                                            )
                                        }
                                    } else Modifier
                                )
                        ) {
                            Text(
                                text = "Most Used",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (ext.isDark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Turn Photos into Multi-Page PDF",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Pick gallery photos or snap with your camera, reorder or rotate pages, pick A4 or US Letter sizing, and save offline.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.bodyInk
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    HeroBottomActionRow(
                        pdfsCount = state.totalPdfsCount,
                        imagesCount = state.totalImagesCount,
                        onMakePdf = openPdfMaker
                    )
                }
            }

            item(key = "developer_pill", contentType = "developer_pill") {
                DeveloperAttributionPill()
            }

            item(key = "tools_section_label", contentType = "section_title") {
                Text(
                    text = "Offline Tools",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(
                items = StudioTool.entries,
                key = { it.name },
                contentType = { "tool_card" }
            ) { tool ->
                ToolActionCard(
                    tool = tool,
                    onOpenTool = onOpenTool
                )
            }

            if (state.libraryFiles.isNotEmpty()) {
                item(key = "recent_header", contentType = "section_title") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Creations",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            onClick = onOpenLibraryTab,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = "See all",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                item(key = "recent_strip", contentType = "recent_row") {
                    val recentRowState = rememberLazyListState()
                    LazyRow(
                        state = recentRowState,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = recentFiles,
                            key = { it.id },
                            contentType = { if (it.isPdf) "recent_pdf" else "recent_image" }
                        ) { file ->
                            RecentFileCard(
                                item = file,
                                onPreviewItem = onPreviewItem
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroBottomActionRow(
    pdfsCount: Int,
    imagesCount: Int,
    onMakePdf: () -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.align(Alignment.CenterVertically)
        ) {
            StatPill("$pdfsCount PDFs")
            StatPill("$imagesCount Images")
        }
        LeafPrimaryButton(
            text = "Make PDF",
            icon = Icons.Filled.AddPhotoAlternate,
            onClick = onMakePdf,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .testTag("hero_create_pdf_button")
        )
    }
}

@Composable
private fun StatPill(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToolActionCard(
    tool: StudioTool,
    onOpenTool: (StudioTool) -> Unit
) {
    val (icon, badgeBg, badgeInk) = toolVisuals(tool)
    val onClick = remember(tool, onOpenTool) { { onOpenTool(tool) } }
    EditorialCardShell(
        onClick = onClick,
        modifier = Modifier.testTag("tool_card_${tool.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeInk,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = tool.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeBg,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Text(
                            text = tool.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeInk,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tool.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open ${tool.title}",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun RecentFileCard(
    item: LibraryFileItem,
    onPreviewItem: (LibraryFileItem) -> Unit
) {
    val ext = LeafTheme.colors
    val context = LocalContext.current
    val onClick = remember(item, onPreviewItem) { { onPreviewItem(item) } }
    val subtitle = remember(item.isPdf, item.pageCount, item.extension, item.sizeBytes) {
        if (item.isPdf) {
            "${item.pageCount} pg • ${formatFileSize(item.sizeBytes)}"
        } else {
            "${item.extension} • ${formatFileSize(item.sizeBytes)}"
        }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
        modifier = Modifier.width(156.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            if (item.isPdf) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ext.coralBadgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        tint = ext.coralBadgeInk,
                        modifier = Modifier.size(34.dp)
                    )
                }
            } else {
                val request = remember(item.filePath) {
                    ImageRequest.Builder(context)
                        .data(File(item.filePath))
                        .size(420, 240)
                        .precision(Precision.INEXACT)
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DeveloperAttributionPill(modifier: Modifier = Modifier) {
    val ext = LeafTheme.colors
    val uriHandler = LocalUriHandler.current
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart
    ) {
        Surface(
            onClick = { uriHandler.openUri("https://harshrathod-portfolio.vercel.app/") },
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("developer_portfolio_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(ext.mintBadgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Code,
                        contentDescription = null,
                        tint = ext.mintBadgeInk,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = "Developed by ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "Harsh Rathod",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open Harsh Rathod portfolio",
                    tint = ext.mintBadgeInk,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun toolVisuals(tool: StudioTool): Triple<ImageVector, Color, Color> {
    val ext = LeafTheme.colors
    return when (tool) {
        StudioTool.IMAGES_TO_PDF -> Triple(Icons.Filled.PictureAsPdf, ext.mintBadgeBg, ext.mintBadgeInk)
        StudioTool.FORMAT_CONVERTER -> Triple(Icons.Filled.SwapHoriz, ext.skyBadgeBg, ext.skyBadgeInk)
        StudioTool.PDF_TO_IMAGES -> Triple(Icons.Filled.Image, ext.amberBadgeBg, ext.amberBadgeInk)
        StudioTool.COMPRESS_IMAGE -> Triple(Icons.Filled.Compress, ext.mintBadgeBg, ext.mintBadgeInk)
        StudioTool.MERGE_PDFS -> Triple(Icons.Filled.MergeType, ext.coralBadgeBg, ext.coralBadgeInk)
        StudioTool.SPLIT_PDF -> Triple(Icons.Filled.CallSplit, ext.mintBadgeBg, ext.mintBadgeInk)
        StudioTool.COMPRESS_PDF -> Triple(Icons.Filled.Compress, ext.skyBadgeBg, ext.skyBadgeInk)
        StudioTool.PROTECT_PDF -> Triple(Icons.Filled.Lock, ext.amberBadgeBg, ext.amberBadgeInk)
    }
}
