package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Folder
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.LibraryFileItem
import com.example.ui.LeafPdfViewModel
import com.example.ui.components.FloatingPillBottomBar
import com.example.ui.components.SageBackdrop
import com.example.ui.screens.DetailViewerSheet
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.ToolWorkspaceScreen
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.LeafPdfTheme
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            LeafPdfTheme {
                LeafPdfAppRoot(
                    onLaunchShare = { intent ->
                        startActivity(Intent.createChooser(intent, "Share file"))
                    }
                )
            }
        }
    }
}

@Composable
private fun LeafPdfAppRoot(
    onLaunchShare: (Intent) -> Unit,
    viewModel: LeafPdfViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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

    val handleSaveAs: (LibraryFileItem) -> Unit = { item ->
        pendingSaveItem = item
        saveAsLauncher.launch(item.name)
    }

    val handleShare: (LibraryFileItem) -> Unit = { item ->
        onLaunchShare(viewModel.buildShareIntent(item))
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
                            onOpenLibraryTab = { viewModel.selectTab(1) },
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
                            onCreateFirstPdf = {
                                viewModel.selectTab(0)
                                viewModel.openTool(com.example.data.StudioTool.IMAGES_TO_PDF)
                            }
                        )

                        else -> SettingsScreen(
                            state = state,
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
                        onConvertImage = viewModel::sendToFormatConverter,
                        onDelete = viewModel::deleteFile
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
private fun StartupSplashOverlay() {
    SageBackdrop {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ForestEmerald,
                shadowElevation = 6.dp,
                modifier = Modifier.size(76.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "LeafPDF",
                style = MaterialTheme.typography.headlineMedium,
                color = CharcoalInk
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Offline PDF & Image Studio",
                style = MaterialTheme.typography.bodySmall,
                color = MutedGray
            )
        }
    }
}
