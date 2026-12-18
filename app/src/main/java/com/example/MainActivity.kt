package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlin.math.max
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppThemeMode
import com.example.data.LibraryFileItem
import com.example.data.SelectedPdfItem
import com.example.data.StudioTool
import com.example.ui.LeafPdfUiState
import com.example.ui.LeafPdfViewModel
import com.example.ui.components.FloatingPillBottomBar
import com.example.ui.components.SageBackdrop
import com.example.ui.formatFileSize
import com.example.ui.screens.DetailViewerSheet
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.ToolWorkspaceScreen
import com.example.ui.theme.LeafPdfTheme
import com.example.ui.theme.LeafTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val viewModel: LeafPdfViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            handleShareIntent(intent)
        }
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val themeMode = state.preferences.themeMode
            val isDark = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
                onDispose {}
            }

            LeafPdfTheme(themeMode = themeMode) {
                LeafPdfAppRoot(
                    state = state,
                    viewModel = viewModel,
                    onLaunchShare = { shareIntent ->
                        startActivity(Intent.createChooser(shareIntent, "Share file"))
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) return

        val collectedUris = buildList {
            if (action == Intent.ACTION_SEND) {
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?.let { add(it) }
            } else {
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?.let { addAll(it) }
            }
            val clip = intent.clipData
            if (isEmpty() && clip != null) {
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i).uri?.let { add(it) }
                }
            }
        }.distinct()

        if (collectedUris.isEmpty()) return

        val imageUris = mutableListOf<Uri>()
        val pdfUris = mutableListOf<Uri>()
        val fallbackMime = intent.type.orEmpty().lowercase()

        for (uri in collectedUris) {
            val mime = (contentResolver.getType(uri) ?: fallbackMime).lowercase()
            val pathLower = uri.lastPathSegment.orEmpty().lowercase()
            when {
                mime == "application/pdf" || pathLower.endsWith(".pdf") -> pdfUris.add(uri)
                mime.startsWith("image/") -> imageUris.add(uri)
            }
        }

        viewModel.handleIncomingShare(imageUris = imageUris, pdfUris = pdfUris)
    }
}

@Composable
private fun LeafPdfAppRoot(
    state: LeafPdfUiState,
    viewModel: LeafPdfViewModel,
    onLaunchShare: (Intent) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showSplash by remember { mutableStateOf(true) }
    var pendingSaveItem by remember { mutableStateOf<LibraryFileItem?>(null) }

    val saveAsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        val item = pendingSaveItem
        pendingSaveItem = null
        if (destUri != null && item != null) {
            viewModel.exportToCustomUri(item, destUri)
        }
    }

    LaunchedEffect(Unit) {
        delay(850)
        showSplash = false
    }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.consumeSnackbar()
        }
    }

    val handleSaveAs: (LibraryFileItem) -> Unit = remember(viewModel) {
        { item ->
            pendingSaveItem = item
            saveAsLauncher.launch(item.name)
        }
    }

    val handleShare: (LibraryFileItem) -> Unit = remember(viewModel, onLaunchShare) {
        { item ->
            onLaunchShare(viewModel.buildShareIntent(item))
        }
    }

    val openLibraryTab = remember(viewModel) { { viewModel.selectTab(1) } }
    val createFirstPdf = remember(viewModel) {
        {
            viewModel.selectTab(0)
            viewModel.openTool(StudioTool.IMAGES_TO_PDF)
        }
    }

    SageBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (state.activeTool == null) 84.dp else 16.dp)
                )
            }
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                Crossfade(
                    targetState = state.selectedTab,
                    label = "main_tabs"
                ) { tab ->
                    when (tab) {
                        0 -> StudioScreen(
                            state = state,
                            onOpenTool = viewModel::openTool,
                            onOpenLibraryTab = openLibraryTab,
                            onPreviewItem = viewModel::openPreview
                        )

                        1 -> LibraryScreen(
                            state = state,
                            onFilterChange = viewModel::setLibraryFilter,
                            onSortChange = viewModel::setLibrarySort,
                            onSearchChange = viewModel::setLibrarySearchQuery,
                            onPreviewItem = viewModel::openPreview,
                            onShareItem = handleShare,
                            onSaveAsItem = handleSaveAs,
                            onRenameItem = viewModel::renameFile,
                            onDeleteItem = viewModel::deleteFile,
                            onCreateFirstPdf = createFirstPdf
                        )

                        else -> SettingsScreen(
                            state = state,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetDefaultPageSize = viewModel::setDefaultPageSize,
                            onSetDefaultMargin = viewModel::setDefaultMargin,
                            onSetDefaultQuality = viewModel::setDefaultQuality,
                            onSetAutoExport = viewModel::setAutoExport
                        )
                    }
                }

                if (state.activeTool == null) {
                    FloatingPillBottomBar(
                        selectedIndex = state.selectedTab,
                        items = listOf(
                            Icons.Filled.AutoFixHigh to Icons.Outlined.AutoFixHigh,
                            Icons.Filled.Folder to Icons.Outlined.Folder,
                            Icons.Filled.Tune to Icons.Outlined.Tune
                        ),
                        labels = listOf("Studio", "Library", "Preferences"),
                        onSelect = viewModel::selectTab,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }

                AnimatedVisibility(
                    visible = state.activeTool != null,
                    enter = fadeIn() + slideInVertically { it / 12 },
                    exit = fadeOut() + slideOutVertically { it / 12 }
                ) {
                    state.activeTool?.let { activeTool ->
                        SageBackdrop {
                            ToolWorkspaceScreen(
                                tool = activeTool,
                                state = state,
                                viewModel = viewModel,
                                onShareItem = handleShare,
                                onSaveAsItem = handleSaveAs
                            )
                        }
                    }
                }

                state.previewItem?.let { preview ->
                    DetailViewerSheet(
                        item = preview,
                        pdfPages = state.previewPdfPages,
                        isLoadingPdfPages = state.isLoadingPreviewPages,
                        onDismiss = viewModel::closePreview,
                        onShare = handleShare,
                        onSaveAs = handleSaveAs,
                        onExtractPdfImages = viewModel::sendToPdfToImages,
                        onSplitPdf = viewModel::sendToSplitPdf,
                        onCompressPdf = viewModel::sendToCompressPdf,
                        onProtectPdf = viewModel::sendToProtectPdf,
                        onConvertImage = viewModel::sendToFormatConverter,
                        onDelete = viewModel::deleteFile
                    )
                }

                state.pendingSharedPdf?.let { sharedPdf ->
                    SharedPdfRouteDialog(
                        pdf = sharedPdf,
                        onRouteTo = viewModel::routePendingSharedPdfTo,
                        onDismiss = viewModel::dismissPendingSharedPdf
                    )
                }

                AnimatedVisibility(
                    visible = showSplash,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    StartupSplashOverlay()
                }
            }
        }
    }
}

@Composable
private fun SharedPdfRouteDialog(
    pdf: SelectedPdfItem,
    onRouteTo: (StudioTool) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LeafTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = if (ext.isDark) 0.dp else 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ext.mintBadgeBg
                ) {
                    Text(
                        text = "Shared PDF Received",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mintBadgeInk,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = pdf.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${pdf.pageCount} page(s) • ${formatFileSize(pdf.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                ShareRouteOptionButton(
                    title = "Compress PDF (1–2 MB)",
                    subtitle = "Shrink size offline for uploads",
                    icon = Icons.Filled.Compress,
                    isPrimary = true,
                    testTag = "share_route_compress_pdf",
                    onClick = { onRouteTo(StudioTool.COMPRESS_PDF) }
                )
                if (pdf.pageCount >= 2) {
                    Spacer(modifier = Modifier.height(10.dp))
                    ShareRouteOptionButton(
                        title = "Split PDF Pages",
                        subtitle = "Divide into multiple PDFs by page range",
                        icon = Icons.Filled.CallSplit,
                        isPrimary = false,
                        testTag = "share_route_split_pdf",
                        onClick = { onRouteTo(StudioTool.SPLIT_PDF) }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                ShareRouteOptionButton(
                    title = "Lock with Password",
                    subtitle = "Encrypt and restrict printing",
                    icon = Icons.Filled.Lock,
                    isPrimary = false,
                    testTag = "share_route_protect_pdf",
                    onClick = { onRouteTo(StudioTool.PROTECT_PDF) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                ShareRouteOptionButton(
                    title = "Extract Pages to Images",
                    subtitle = "Save pages as PNG or JPG",
                    icon = Icons.Filled.Image,
                    isPrimary = false,
                    testTag = "share_route_pdf_to_images",
                    onClick = { onRouteTo(StudioTool.PDF_TO_IMAGES) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                ShareRouteOptionButton(
                    title = "Merge with Other PDFs",
                    subtitle = "Combine into a single file",
                    icon = Icons.Filled.MergeType,
                    isPrimary = false,
                    testTag = "share_route_merge_pdfs",
                    onClick = { onRouteTo(StudioTool.MERGE_PDFS) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 48.dp)
                        .testTag("share_route_dismiss")
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareRouteOptionButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isPrimary: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val ext = LeafTheme.colors
    if (isPrimary) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.96f else 1.0f,
            animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
            label = "share_opt_scale"
        )
        val shape = RoundedCornerShape(18.dp)
        val ink = if (ext.isDark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
        val bgModifier = if (ext.isDark) {
            Modifier
                .background(MaterialTheme.colorScheme.primary, shape)
                .border(1.25.dp, MaterialTheme.colorScheme.primary, shape)
        } else {
            Modifier
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(ext.activeHaloEnd, ext.activeHaloStart),
                            center = Offset(size.width * 0.5f, size.height * 0.44f),
                            radius = max(size.width, size.height) * 0.68f
                        )
                    )
                }
                .border(1.25.dp, ext.sageGlowAccent, shape)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .scale(scale)
                .clip(shape)
                .then(bgModifier)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = ink.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .testTag(testTag)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StartupSplashOverlay() {
    val ext = LeafTheme.colors
    SageBackdrop {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .then(
                        if (ext.isDark) {
                            Modifier
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp))
                                .border(1.25.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp))
                        } else {
                            Modifier
                                .background(
                                    brush = Brush.radialGradient(
                                        colors = listOf(ext.activeHaloEnd, ext.activeHaloStart)
                                    ),
                                    shape = RoundedCornerShape(24.dp)
                                )
                                .border(1.5.dp, ext.sageGlowAccent, RoundedCornerShape(24.dp))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PictureAsPdf,
                    contentDescription = null,
                    tint = if (ext.isDark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "LeafPDF",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Offline PDF & Image Studio",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
