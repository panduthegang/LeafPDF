package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LeafTheme
import kotlinx.coroutines.launch
import kotlin.math.max

@Composable
fun SageBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val ext = LeafTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    0.0f to ext.canvasTop,
                    0.58f to ext.canvasMid,
                    1.0f to ext.canvasBottom
                )
            ),
        content = content
    )
}

@Composable
fun HeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    visualSize: Dp = 44.dp
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val outlineColor = MaterialTheme.colorScheme.outline
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = containerColor,
            shadowElevation = 0.dp,
            border = if (containerColor == surfaceColor) {
                BorderStroke(1.dp, outlineColor.copy(alpha = 0.85f))
            } else null,
            modifier = Modifier.size(visualSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun FloatingPillBottomBar(
    selectedIndex: Int,
    items: List<Pair<ImageVector, ImageVector>>,
    labels: List<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val borderColor = if (LeafTheme.colors.isDark) {
        MaterialTheme.colorScheme.outline
    } else {
        surfaceColor
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = surfaceColor.copy(alpha = 0.94f),
            shadowElevation = if (LeafTheme.colors.isDark) 0.dp else 10.dp,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, (selectedIcon, unselectedIcon) ->
                    FloatingPillNavButton(
                        selected = selectedIndex == index,
                        selectedIcon = selectedIcon,
                        unselectedIcon = unselectedIcon,
                        contentDescription = labels[index],
                        onClick = { onSelect(index) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingPillNavButton(
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val ext = LeafTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.91f
            selected -> 1.0f
            else -> 0.96f
        },
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "nav_scale"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .scale(scale)
            .clip(CircleShape)
            .then(
                if (selected) {
                    Modifier
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(ext.activeHaloEnd, ext.activeHaloStart),
                                center = Offset(24f, 24f),
                                radius = 75f
                            )
                        )
                        .border(1.25.dp, ext.sageGlowAccent, CircleShape)
                } else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, radius = 24.dp),
                role = Role.Tab,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = contentDescription,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Primary CTA pill button matching the floating bottom bar's luminous radial mint halo & spring press effect
 * in Light mode, and crisp pure White-on-Black monochrome in Dark mode.
 */
@Composable
fun LeafPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
) {
    val ext = LeafTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1.0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "leaf_btn_scale"
    )
    val shape = RoundedCornerShape(50)

    val contentInk = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        ext.isDark -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.primary
    }

    val backgroundModifier = when {
        !enabled -> Modifier.background(MaterialTheme.colorScheme.surfaceVariant, shape)
        ext.isDark -> Modifier
            .background(MaterialTheme.colorScheme.primary, shape)
            .border(1.25.dp, MaterialTheme.colorScheme.primary, shape)
        else -> Modifier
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

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .scale(scale)
            .clip(shape)
            .then(backgroundModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentInk,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = contentInk,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EditorialCardShell(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    cornerRadius: Dp = 26.dp,
    horizontalPadding: Dp = 18.dp,
    verticalPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val border = BorderStroke(
        width = if (elevated) 1.dp else 0.85.dp,
        color = if (elevated) {
            LeafTheme.colors.sageGlowAccent.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
        }
    )
    val shadow = 0.dp

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = shadow,
            border = border,
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
                content = content
            )
        }
    } else {
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = shadow,
            border = border,
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
                content = content
            )
        }
    }
}

@Composable
fun PillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val ext = LeafTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1.0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "chip_scale"
    )
    val shape = RoundedCornerShape(50)

    val ink = when {
        !selected -> MaterialTheme.colorScheme.onSurface
        ext.isDark -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.primary
    }

    val chipBgModifier = when {
        !selected -> Modifier
            .background(MaterialTheme.colorScheme.surface, shape)
            .border(0.85.dp, MaterialTheme.colorScheme.outline, shape)
        ext.isDark -> Modifier
            .background(MaterialTheme.colorScheme.primary, shape)
            .border(1.25.dp, MaterialTheme.colorScheme.primary, shape)
        else -> Modifier
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(ext.activeHaloEnd, ext.activeHaloStart),
                        center = Offset(size.width * 0.5f, size.height * 0.44f),
                        radius = max(size.width, size.height) * 0.7f
                    )
                )
            }
            .border(1.25.dp, ext.sageGlowAccent, shape)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .scale(scale)
            .clip(shape)
            .then(chipBgModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = ink,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = ink,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LeafPopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = if (LeafTheme.colors.isDark) 0.dp else 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.widthIn(min = 216.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content
        )
    }
}

@Composable
fun LeafMenuItem(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    isActive: Boolean = false,
    subtitle: String? = null,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val ext = LeafTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) ext.activeHaloEnd.copy(alpha = 0.75f) else Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .then(
                        if (isActive && !ext.isDark) {
                            Modifier
                                .background(
                                    brush = Brush.radialGradient(
                                        colors = listOf(ext.activeHaloEnd, ext.activeHaloStart)
                                    )
                                )
                                .border(1.dp, ext.sageGlowAccent, CircleShape)
                        } else {
                            Modifier.background(
                                if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = when {
                        isActive && !ext.isDark -> MaterialTheme.colorScheme.primary
                        isActive -> MaterialTheme.colorScheme.onPrimary
                        else -> tint
                    },
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = tint
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (isActive) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorialDetailBottomSheet(
    title: String,
    hasHeroImage: Boolean,
    onDismiss: () -> Unit,
    heroImageContent: @Composable BoxScope.() -> Unit,
    bodyItems: LazyListScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val sheetSurface = MaterialTheme.colorScheme.surface
    val handleColor = MaterialTheme.colorScheme.outlineVariant

    val smoothClose: () -> Unit = remember(sheetState, onDismiss) {
        {
            scope.launch { sheetState.hide() }.invokeOnCompletion {
                if (!sheetState.isVisible) onDismiss()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = sheetSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        contentWindowInsets = { WindowInsets(0) }
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .background(sheetSurface),
            contentPadding = PaddingValues(bottom = 22.dp)
        ) {
            if (hasHeroImage) {
                item(key = "sheet_hero_header", contentType = "hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(288.dp)
                    ) {
                        heroImageContent()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent)
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            HeaderCircleButton(
                                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Close",
                                onClick = smoothClose,
                                containerColor = Color.Black.copy(alpha = 0.34f),
                                contentColor = Color.White
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )
                            Spacer(modifier = Modifier.size(48.dp))
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(28.dp)
                                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                                .background(sheetSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(handleColor)
                            )
                        }
                    }
                }
            } else {
                item(key = "sheet_standard_header", contentType = "header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(handleColor)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            HeaderCircleButton(
                                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Close",
                                onClick = smoothClose
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp)
                            )
                            Spacer(modifier = Modifier.size(48.dp))
                        }
                    }
                }
            }

            bodyItems()

            item(key = "sheet_nav_inset", contentType = "spacer") {
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }
}
