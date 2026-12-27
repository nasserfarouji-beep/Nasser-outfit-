package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.WardrobeItemEntity
import com.example.data.model.BodyBuild
import com.example.data.model.CameraViewPreset
import com.example.data.model.EquippedGarment
import com.example.data.model.GarmentCatalogItem
import com.example.data.model.GarmentHistoryState
import com.example.data.model.GarmentLibrary
import com.example.data.model.GarmentMaterial
import com.example.data.model.GarmentPattern
import com.example.data.model.GarmentZone
import com.example.data.model.HairColor
import com.example.data.model.HairStyle
import com.example.data.model.MannequinConfig
import com.example.data.model.MannequinPose
import com.example.data.model.MannequinProfile
import com.example.data.model.SkinTone
import com.example.data.model.StudioBackground
import com.example.ui.components.DraggableQuickBubble
import com.example.ui.components.Mannequin3DController
import com.example.ui.components.Mannequin3DWebView
import com.example.ui.i18n.LocalStrings
import java.io.File

private fun parseColorSafe(hex: String, fallback: Color = Color(0xFFD4AF37)): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

@Composable
fun Dressing3DScreen(
    config: MannequinConfig,
    garmentHistory: GarmentHistoryState,
    selectedZone: GarmentZone,
    activeEditGarmentId: String?,
    wardrobeItems: List<WardrobeItemEntity>,
    quickBubbleX: Float,
    quickBubbleY: Float,
    aiConsentGranted: Boolean,
    onBubblePositionChange: (Float, Float) -> Unit,
    onUpdateMannequin: ((MannequinConfig) -> MannequinConfig) -> Unit,
    onSelectZone: (GarmentZone) -> Unit,
    onEquipCatalog: (GarmentCatalogItem) -> Unit,
    onEquipFromWardrobe: (WardrobeItemEntity) -> Unit,
    onRemoveEquipped: (String) -> Unit,
    onSelectEditGarment: (String) -> Unit,
    onUpdateGarmentStyle: (String?, GarmentPattern?, GarmentMaterial?) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onRandomize: () -> Unit,
    onSetBackgroundPhoto: (Uri) -> Unit,
    onSnapshot: (Bitmap) -> Unit,
    onOpenAiPhotoTryOn: () -> Unit,
    onGrantAiConsent: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val controller = remember { Mannequin3DController() }
    var autoRotate by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var activePanel by remember { mutableIntStateOf(1) } // 0=Profile, 1=Catalog, 2=Style, 3=Scene
    var showConsentDialog by remember { mutableStateOf(false) }
    var showChildBlockedDialog by remember { mutableStateOf(false) }
    var customHexInput by remember(config.customBgHex) { mutableStateOf(config.customBgHex) }
    var garmentCustomHex by remember { mutableStateOf("#D4AF37") }

    val bgPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onSetBackgroundPhoto(uri) }

    val glbPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val label = uri.lastPathSegment?.substringAfterLast('/')?.take(24) ?: "custom.glb"
            onUpdateMannequin { it.copy(customGlbLabel = label) }
        }
    }

    if (isFullscreen) {
        BackHandler { isFullscreen = false }
    }

    fun requestAiPhoto() {
        when {
            config.profile.isChild -> showChildBlockedDialog = true
            !aiConsentGranted -> showConsentDialog = true
            else -> onOpenAiPhotoTryOn()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 3D Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isFullscreen) Modifier.fillMaxSize() else Modifier.weight(0.56f))
        ) {
            Mannequin3DWebView(
                config = config,
                garments = garmentHistory.present,
                controller = controller,
                autoRotate = autoRotate,
                onSnapshot = onSnapshot,
                modifier = Modifier.fillMaxSize()
            )

            // Top bar overlay (minimal in fullscreen)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isFullscreen) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "${config.profile.label(s)} · ${config.effectiveHeightCm} cm",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!isFullscreen) {
                        MiniOverlayIcon(
                            icon = Icons.AutoMirrored.Filled.Undo,
                            desc = s.actionUndo,
                            enabled = garmentHistory.canUndo,
                            onClick = onUndo
                        )
                        MiniOverlayIcon(
                            icon = Icons.AutoMirrored.Filled.Redo,
                            desc = s.actionRedo,
                            enabled = garmentHistory.canRedo,
                            onClick = onRedo
                        )
                    }
                    MiniOverlayIcon(
                        icon = Icons.Filled.Autorenew,
                        desc = s.actionAutoRotate,
                        active = autoRotate,
                        onClick = { autoRotate = !autoRotate }
                    )
                    MiniOverlayIcon(
                        icon = Icons.Filled.CameraAlt,
                        desc = s.actionCapture,
                        onClick = { controller.captureSnapshot() }
                    )
                    MiniOverlayIcon(
                        icon = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                        desc = if (isFullscreen) s.actionExitFullscreen else s.actionFullscreen,
                        onClick = { isFullscreen = !isFullscreen }
                    )
                }
            }

            // Directional orbit buttons + quick view presets along bottom of viewport
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniOverlayIcon(Icons.AutoMirrored.Filled.ArrowBack, s.viewLeft) { controller.nudge(-30f, 0f) }
                    MiniOverlayIcon(Icons.Filled.ArrowUpward, s.viewTop) { controller.nudge(0f, 18f) }
                    MiniOverlayIcon(Icons.Filled.ArrowDownward, s.viewReset) { controller.nudge(0f, -18f) }
                    MiniOverlayIcon(Icons.AutoMirrored.Filled.ArrowForward, s.viewRight) { controller.nudge(30f, 0f) }
                    MiniOverlayIcon(Icons.Filled.Refresh, s.viewReset) { controller.setView(CameraViewPreset.RESET) }
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    val views = listOf(
                        CameraViewPreset.FRONT to s.viewFront,
                        CameraViewPreset.BACK to s.viewBack,
                        CameraViewPreset.LEFT to s.viewLeft,
                        CameraViewPreset.RIGHT to s.viewRight,
                        CameraViewPreset.TOP to s.viewTop
                    )
                    items(views) { (preset, label) ->
                        Surface(
                            onClick = { controller.setView(preset) },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }

            // Draggable persistent Quick Action Bubble (§4)
            DraggableQuickBubble(
                xFraction = quickBubbleX,
                yFraction = quickBubbleY,
                onPositionChanged = onBubblePositionChange,
                onRandomize = onRandomize,
                onToggleAutoRotate = { autoRotate = !autoRotate },
                onCapture = { controller.captureSnapshot() },
                onFullscreen = { isFullscreen = !isFullscreen },
                onOpenAiPhoto = { requestAiPhoto() }
            )
        }

        // Control Panel (hidden in fullscreen)
        AnimatedVisibility(
            visible = !isFullscreen,
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.44f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(bottom = 82.dp) // Leave space for floating pill bar
            ) {
                // Panel Tabs
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = listOf(
                        Triple(0, s.tabProfile, Icons.Filled.Person),
                        Triple(1, s.tabCatalog, Icons.Filled.Check),
                        Triple(2, s.tabVariants, Icons.Filled.Palette),
                        Triple(3, s.tabBackground, Icons.Filled.Image),
                        Triple(4, s.tabTryOn, Icons.Filled.AutoAwesome)
                    )
                    items(tabs) { (idx, label, icon) ->
                        FilterChip(
                            selected = activePanel == idx,
                            onClick = {
                                if (idx == 4) requestAiPhoto() else activePanel = idx
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            leadingIcon = { Icon(icon, null, Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("dressing_tab_$idx")
                        )
                    }
                }

                when (activePanel) {
                    0 -> ProfilePanel(
                        config = config,
                        onUpdate = onUpdateMannequin,
                        onPickGlb = { glbPicker.launch(arrayOf("*/*")) }
                    )
                    1 -> CatalogPanel(
                        profile = config.profile,
                        selectedZone = selectedZone,
                        equipped = garmentHistory.present,
                        wardrobeItems = wardrobeItems,
                        onSelectZone = onSelectZone,
                        onEquipCatalog = onEquipCatalog,
                        onEquipWardrobe = onEquipFromWardrobe,
                        onRemoveEquipped = onRemoveEquipped,
                        onRandomize = onRandomize
                    )
                    2 -> VariantsPanel(
                        equipped = garmentHistory.present,
                        activeEditId = activeEditGarmentId,
                        customHex = garmentCustomHex,
                        onCustomHexChange = { garmentCustomHex = it },
                        onSelectGarment = onSelectEditGarment,
                        onRemove = onRemoveEquipped,
                        onStyle = onUpdateGarmentStyle
                    )
                    3 -> BackgroundPanel(
                        config = config,
                        customHex = customHexInput,
                        onCustomHexChange = { customHexInput = it },
                        onSelectBg = { bg -> onUpdateMannequin { it.copy(background = bg) } },
                        onApplyCustomHex = {
                            onUpdateMannequin {
                                it.copy(background = StudioBackground.CUSTOM_COLOR, customBgHex = customHexInput.trim())
                            }
                        },
                        onPickPhoto = {
                            bgPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                }
            }
        }
    }

    if (showChildBlockedDialog) {
        AlertDialog(
            onDismissRequest = { showChildBlockedDialog = false },
            icon = { Icon(Icons.Filled.VerifiedUser, null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(s.aiChildBlockedTitle) },
            text = { Text(s.aiChildBlockedBody) },
            confirmButton = {
                TextButton(onClick = { showChildBlockedDialog = false }) { Text(s.actionDone) }
            }
        )
    }

    if (showConsentDialog) {
        AlertDialog(
            onDismissRequest = { showConsentDialog = false },
            icon = { Icon(Icons.Filled.VerifiedUser, null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(s.aiConsentTitle) },
            text = { Text(s.aiConsentBody) },
            confirmButton = {
                Button(onClick = {
                    showConsentDialog = false
                    onGrantAiConsent()
                    onOpenAiPhotoTryOn()
                }) { Text(s.aiConsentAccept) }
            },
            dismissButton = {
                TextButton(onClick = { showConsentDialog = false }) { Text(s.actionCancel) }
            }
        )
    }
}

@Composable
private fun MiniOverlayIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = desc,
                tint = when {
                    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    active -> MaterialTheme.colorScheme.onPrimary
                    else -> MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ProfilePanel(
    config: MannequinConfig,
    onUpdate: ((MannequinConfig) -> MannequinConfig) -> Unit,
    onPickGlb: () -> Unit
) {
    val s = LocalStrings.current
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(s.profileTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MannequinProfile.entries) { p ->
                    FilterChip(
                        selected = config.profile == p,
                        onClick = {
                            val nextHair = HairStyle.forProfile(p).first().id
                            onUpdate { it.copy(profile = p, hairStyleId = nextHair) }
                        },
                        label = { Text(p.label(s)) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }
        item {
            Text(s.skinTone, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SkinTone.entries) { tone ->
                    val sel = config.skinTone == tone
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(parseColorSafe(tone.hex))
                            .border(if (sel) 3.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable { onUpdate { it.copy(skinTone = tone) } }
                    )
                }
            }
        }
        item {
            Text(s.hairstyle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HairStyle.forProfile(config.profile)) { hs ->
                    FilterChip(
                        selected = config.resolvedHairStyle == hs,
                        onClick = { onUpdate { it.copy(hairStyleId = hs.id) } },
                        label = { Text(hs.label(s.language)) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }
        item {
            Text(s.hairColor, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HairColor.entries) { hc ->
                    val sel = config.hairColor == hc
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(parseColorSafe(hc.hex))
                            .border(if (sel) 3.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable { onUpdate { it.copy(hairColor = hc) } }
                    )
                }
            }
        }
        item {
            Text(s.bodyBuild, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BodyBuild.entries) { build ->
                    FilterChip(
                        selected = config.bodyBuild == build,
                        onClick = { onUpdate { it.copy(bodyBuild = build) } },
                        label = { Text(build.label(s.language)) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${s.heightAdjust}: ${config.effectiveHeightCm} cm", style = MaterialTheme.typography.labelLarge)
                Text("${((config.heightScale - 1f) * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Slider(
                value = config.heightScale,
                onValueChange = { v -> onUpdate { it.copy(heightScale = v) } },
                valueRange = 0.90f..1.10f
            )
        }
        item {
            Text(s.poseTitle, style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MannequinPose.entries) { pose ->
                    FilterChip(
                        selected = config.pose == pose,
                        onClick = { onUpdate { it.copy(pose = pose) } },
                        label = { Text(pose.label(s)) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.breathingLabel, style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = config.breathingEnabled,
                    onCheckedChange = { on -> onUpdate { it.copy(breathingEnabled = on) } }
                )
            }
        }
        item {
            OutlinedButton(
                onClick = onPickGlb,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Filled.UploadFile, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (config.customGlbLabel.isNotBlank()) "${s.importGlbLabel}: ${config.customGlbLabel}" else s.importGlbLabel)
            }
            Text(s.importGlbHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CatalogPanel(
    profile: MannequinProfile,
    selectedZone: GarmentZone,
    equipped: List<EquippedGarment>,
    wardrobeItems: List<WardrobeItemEntity>,
    onSelectZone: (GarmentZone) -> Unit,
    onEquipCatalog: (GarmentCatalogItem) -> Unit,
    onEquipWardrobe: (WardrobeItemEntity) -> Unit,
    onRemoveEquipped: (String) -> Unit,
    onRandomize: () -> Unit
) {
    val s = LocalStrings.current
    val zones = remember(profile) { GarmentLibrary.availableZones(profile) }
    val zoneItems = remember(selectedZone, profile) { GarmentLibrary.forZone(selectedZone, profile) }
    val equippedIds = remember(equipped) { equipped.map { it.catalogId }.toSet() }

    Column(modifier = Modifier.fillMaxSize()) {
        // Real Wardrobe quick strip
        if (wardrobeItems.isNotEmpty()) {
            Text(
                text = s.wearFromWardrobe,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 14.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(wardrobeItems.take(12), key = { it.id }) { item ->
                    Surface(
                        onClick = { onEquipWardrobe(item) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 10.dp)
                        ) {
                            AsyncImage(
                                model = File(item.filePath),
                                contentDescription = item.name,
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                item.name,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 18 Garment zones
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(zones) { z ->
                FilterChip(
                    selected = selectedZone == z,
                    onClick = { onSelectZone(z) },
                    label = { Text(z.label(s.language), style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.height(48.dp)
                )
            }
            item {
                OutlinedButton(onClick = onRandomize, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Filled.Shuffle, null, Modifier.size(16.dp))
                }
            }
        }

        // Items grid for selected zone
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 132.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(zoneItems, key = { it.id }) { item ->
                val isWorn = item.id in equippedIds
                Surface(
                    onClick = { if (isWorn) onRemoveEquipped(item.id) else onEquipCatalog(item) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isWorn) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        if (isWorn) 1.6.dp else 1.dp,
                        if (isWorn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.height(56.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(parseColorSafe(item.defaultColorHex))
                                .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                        )
                        Text(
                            text = item.label(s.language),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isWorn) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isWorn) {
                            Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VariantsPanel(
    equipped: List<EquippedGarment>,
    activeEditId: String?,
    customHex: String,
    onCustomHexChange: (String) -> Unit,
    onSelectGarment: (String) -> Unit,
    onRemove: (String) -> Unit,
    onStyle: (String?, GarmentPattern?, GarmentMaterial?) -> Unit
) {
    val s = LocalStrings.current
    val active = equipped.firstOrNull { it.catalogId == activeEditId } ?: equipped.lastOrNull()

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(s.activeLayers, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(equipped, key = { it.catalogId }) { g ->
                    val sel = g.catalogId == active?.catalogId
                    Surface(
                        onClick = { onSelectGarment(g.catalogId) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                        ) {
                            Text(
                                g.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(onClick = { onRemove(g.catalogId) }) {
                                Icon(Icons.Filled.Close, s.actionDelete, Modifier.size(16.dp), tint = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        item {
            Text(s.colorLabel, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GarmentLibrary.COLORS_24) { sw ->
                    val sel = active?.colorHex.equals(sw.hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(parseColorSafe(sw.hex))
                            .border(if (sel) 3.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable { onStyle(sw.hex, null, null) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customHex,
                    onValueChange = onCustomHexChange,
                    label = { Text("#RRGGBB") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onStyle(customHex.trim(), null, null) },
                    modifier = Modifier.height(48.dp)
                ) { Text(s.actionApply) }
            }
        }
        item {
            Text(s.patternLabel, style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GarmentPattern.entries) { pat ->
                    FilterChip(
                        selected = active?.pattern == pat,
                        onClick = { onStyle(null, pat, null) },
                        label = { Text(pat.label(s.language)) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }
        item {
            Text(s.materialLabel, style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GarmentMaterial.entries) { mat ->
                    FilterChip(
                        selected = active?.material == mat,
                        onClick = { onStyle(null, null, mat) },
                        label = { Text(mat.label(s.language)) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BackgroundPanel(
    config: MannequinConfig,
    customHex: String,
    onCustomHexChange: (String) -> Unit,
    onSelectBg: (StudioBackground) -> Unit,
    onApplyCustomHex: () -> Unit,
    onPickPhoto: () -> Unit
) {
    val s = LocalStrings.current
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(s.backgroundTitle, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudioBackground.entries) { bg ->
                    val sel = config.background == bg
                    Surface(
                        onClick = { if (bg == StudioBackground.PHOTO) onPickPhoto() else onSelectBg(bg) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.width(104.dp).height(64.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(8.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(parseColorSafe(bg.hexPreview))
                                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                            )
                            Text(
                                bg.label(s),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customHex,
                    onValueChange = onCustomHexChange,
                    label = { Text(s.backgroundCustomColor) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = onApplyCustomHex, modifier = Modifier.height(48.dp)) {
                    Text(s.actionApply)
                }
            }
        }
        item {
            OutlinedButton(onClick = onPickPhoto, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.Filled.Image, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(s.backgroundPickPhoto)
            }
        }
    }
}
