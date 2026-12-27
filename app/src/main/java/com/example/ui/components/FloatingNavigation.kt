package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.LocalStrings
import kotlin.math.roundToInt

enum class V2NavTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DRESSING("dressing", Icons.Filled.Person, Icons.Outlined.Person),
    WARDROBE("wardrobe", Icons.Filled.Checkroom, Icons.Outlined.Checkroom),
    LOOKS("saved", Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary),
    PLANNING("planning", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    MORE("more", Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz)
}

/**
 * Floating pill navigation bar (§4) with Dressing, Garde-robe, Looks, Planning, Plus
 * and center/corner fan "+" trigger. Respects WindowInsets.navigationBars cleanly.
 */
@Composable
fun FloatingPillNavBar(
    currentRoute: String,
    visible: Boolean,
    isFanOpen: Boolean,
    onSelectTab: (V2NavTab) -> Unit,
    onToggleFan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val haptic = LocalHapticFeedback.current
    val fabRotation by animateFloatAsState(
        targetValue = if (isFanOpen) 45f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "fab_rotation"
    )

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(62.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        V2NavTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val label = when (tab) {
                                V2NavTab.DRESSING -> s.navDressing
                                V2NavTab.WARDROBE -> s.navWardrobe
                                V2NavTab.LOOKS -> s.navLooks
                                V2NavTab.PLANNING -> s.navPlanning
                                V2NavTab.MORE -> s.navMore
                            }
                            val iconScale by animateFloatAsState(
                                targetValue = if (selected) 1.12f else 1.0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "nav_scale_${tab.route}"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .background(
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        } else {
                                            Color.Transparent
                                        },
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTab(tab)
                                    }
                                    .testTag("nav_${tab.route}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                        tint = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier
                                            .size(21.dp)
                                            .scale(iconScale)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Fan "+" trigger button (56.dp accessible target)
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleFan()
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("floating_fan_plus_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = s.fabAddPiece,
                            modifier = Modifier
                                .size(26.dp)
                                .rotate(fabRotation)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Fan-out quick actions overlay triggered by the floating "+" button (§4).
 */
@Composable
fun QuickActionFanOverlay(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onAddPiece: () -> Unit,
    onBasePhoto: () -> Unit,
    onImportWeb: () -> Unit,
    onBulkImport: () -> Unit,
    onRandomOutfit: () -> Unit,
    onCapture3D: () -> Unit
) {
    val s = LocalStrings.current
    val actions = listOf(
        Triple(s.fabAddPiece, Icons.Filled.Checkroom, onAddPiece),
        Triple(s.fabBasePhoto, Icons.Filled.AddAPhoto, onBasePhoto),
        Triple(s.fabImportWeb, Icons.Filled.CloudDownload, onImportWeb),
        Triple(s.fabBulkImport, Icons.Filled.DownloadForOffline, onBulkImport),
        Triple(s.fabRandomOutfit, Icons.Filled.Shuffle, onRandomOutfit),
        Triple(s.fabCapture3D, Icons.Filled.CameraAlt, onCapture3D)
    )

    AnimatedVisibility(
        visible = isOpen,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(onClick = onDismiss)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 86.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                actions.forEachIndexed { idx, (label, icon, handler) ->
                    AnimatedVisibility(
                        visible = isOpen,
                        enter = scaleIn(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) + fadeIn(),
                        exit = scaleOut() + fadeOut()
                    ) {
                        Surface(
                            onClick = {
                                onDismiss()
                                handler()
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("fan_action_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Draggable floating quick-action bubble on the 3D Dressing screen (§4).
 * Saves its fractional position across sessions.
 */
@Composable
fun DraggableQuickBubble(
    xFraction: Float,
    yFraction: Float,
    onPositionChanged: (Float, Float) -> Unit,
    onRandomize: () -> Unit,
    onToggleAutoRotate: () -> Unit,
    onCapture: () -> Unit,
    onFullscreen: () -> Unit,
    onOpenAiPhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val haptic = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }
    var dragX by remember(xFraction) { mutableStateOf(xFraction) }
    var dragY by remember(yFraction) { mutableStateOf(yFraction) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxWpx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val maxHpx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val bubblePx = with(density) { 52.dp.toPx() }

        val posX = ((dragX * maxWpx) - bubblePx / 2f).coerceIn(8f, (maxWpx - bubblePx - 8f).coerceAtLeast(8f))
        val posY = ((dragY * maxHpx) - bubblePx / 2f).coerceIn(8f, (maxHpx - bubblePx - 8f).coerceAtLeast(8f))

        Column(
            modifier = Modifier
                .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) },
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AnimatedVisibility(visible = expanded) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        QuickBubbleItem(Icons.Filled.Shuffle, s.fabRandomOutfit) {
                            expanded = false; onRandomize()
                        }
                        QuickBubbleItem(Icons.Filled.Autorenew, s.actionAutoRotate) {
                            expanded = false; onToggleAutoRotate()
                        }
                        QuickBubbleItem(Icons.Filled.CameraAlt, s.actionCapture) {
                            expanded = false; onCapture()
                        }
                        QuickBubbleItem(Icons.Filled.Fullscreen, s.actionFullscreen) {
                            expanded = false; onFullscreen()
                        }
                        QuickBubbleItem(Icons.Filled.AutoAwesome, s.tabTryOn) {
                            expanded = false; onOpenAiPhoto()
                        }
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .size(52.dp)
                    .shadow(6.dp, CircleShape)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = { onPositionChanged(dragX, dragY) }
                        ) { change, dragAmount ->
                            change.consume()
                            dragX = (dragX + dragAmount.x / maxWpx).coerceIn(0.08f, 0.92f)
                            dragY = (dragY + dragAmount.y / maxHpx).coerceIn(0.12f, 0.86f)
                        }
                    }
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        expanded = !expanded
                    }
                    .testTag("draggable_quick_bubble")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.Close else Icons.Filled.AutoAwesome,
                        contentDescription = s.quickBubbleTitle,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickBubbleItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
