package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.ApiConfigSnapshot
import com.example.data.ai.FirebaseInitStatus
import com.example.data.local.AppV2Preferences
import com.example.data.local.WardrobeItemEntity
import com.example.data.local.WishlistItemEntity
import com.example.data.model.WardrobeCategory
import com.example.data.network.SuitcaseGenerator
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AppThemeMode
import java.util.Locale

enum class MoreDestination {
    HUB, STATS, SUITCASE, WISHLIST
}

@Composable
fun MoreHubScreen(
    v2Prefs: AppV2Preferences,
    wardrobeItems: List<WardrobeItemEntity>,
    wishlist: List<WishlistItemEntity>,
    packingList: List<SuitcaseGenerator.PackingEntry>,
    apiConfig: ApiConfigSnapshot,
    firebaseStatus: FirebaseInitStatus,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onToggleAmoled: (Boolean) -> Unit,
    onToggleUnits: (Boolean) -> Unit,
    onBuildSuitcase: (String, Int) -> Unit,
    onTogglePacking: (Int) -> Unit,
    onAddPackingItem: (String) -> Unit,
    onAddWishlist: (String, WardrobeCategory, String) -> Unit,
    onToggleWishlist: (WishlistItemEntity) -> Unit,
    onDeleteWishlist: (WishlistItemEntity) -> Unit,
    onReplayOnboarding: () -> Unit,
    onOpenAiPhotoStudio: () -> Unit,
    onOpenSettings: () -> Unit,
    onClearCache: () -> Unit,
    onExportBackup: () -> Unit
) {
    val s = LocalStrings.current
    var dest by remember { mutableStateOf(MoreDestination.HUB) }

    when (dest) {
        MoreDestination.HUB -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(s.moreTitle, style = MaterialTheme.typography.headlineLarge)
                }

                // Quick navigation tiles
                item {
                    MoreRowCard(Icons.Filled.AutoAwesome, s.aiStudioPhotoTitle, s.aiStudioPhotoSub, "more_ai_photo") {
                        onOpenAiPhotoStudio()
                    }
                }
                item {
                    MoreRowCard(Icons.Filled.BarChart, s.statsTitle, s.statsSubtitle, "more_stats") {
                        dest = MoreDestination.STATS
                    }
                }
                item {
                    MoreRowCard(Icons.Filled.Luggage, s.suitcaseTitle, s.suitcaseSubtitle, "more_suitcase") {
                        dest = MoreDestination.SUITCASE
                    }
                }
                item {
                    MoreRowCard(Icons.Filled.BookmarkBorder, s.wishlistTitle, s.wishlistSubtitle, "more_wishlist") {
                        dest = MoreDestination.WISHLIST
                    }
                }
                item {
                    MoreRowCard(Icons.Filled.PlayCircleOutline, s.replayOnboarding, s.replayOnboardingSub, "more_replay_onboarding") {
                        onReplayOnboarding()
                    }
                }
                item {
                    MoreRowCard(Icons.Filled.Settings, s.settingsTitle, s.settingsSubtitle, "more_settings") {
                        onOpenSettings()
                    }
                }

                // Language selector (FR / AR RTL / EN)
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(s.languageSection, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                AppLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = v2Prefs.language == lang,
                                        onClick = { onSelectLanguage(lang) },
                                        label = { Text(lang.nativeLabel) },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("lang_chip_${lang.code}")
                                    )
                                }
                            }
                        }
                    }
                }

                // 7 Themes + System + AMOLED
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(s.themeSection, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(AppThemeMode.entries) { mode ->
                                    val label = when (mode) {
                                        AppThemeMode.OBSIDIENNE -> s.themeObsidienne
                                        AppThemeMode.PORCELAINE -> s.themePorcelaine
                                        AppThemeMode.MAJORELLE -> s.themeMajorelle
                                        AppThemeMode.ZELLIGE -> s.themeZellige
                                        AppThemeMode.ROSE_DAMAS -> s.themeRoseDamas
                                        AppThemeMode.STREET -> s.themeStreet
                                        AppThemeMode.DYNAMIC -> s.themeDynamic
                                        AppThemeMode.SYSTEM -> s.themeSystem
                                    }
                                    val sel = mode == v2Prefs.themeMode
                                    Surface(
                                        onClick = { onSelectTheme(mode) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = mode.previewSurface,
                                        border = BorderStroke(if (sel) 2.5.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.width(108.dp).height(64.dp).testTag("theme_chip_${mode.id}")
                                    ) {
                                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Box(Modifier.size(12.dp).clip(CircleShape).background(mode.previewPrimary))
                                                Box(Modifier.size(12.dp).clip(CircleShape).background(mode.previewSecondary))
                                            }
                                            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = mode.previewText)
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(s.amoledToggle, style = MaterialTheme.typography.bodySmall)
                                Switch(checked = v2Prefs.amoledBlack, onCheckedChange = onToggleAmoled)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = v2Prefs.useMetricUnits,
                                    onClick = { onToggleUnits(true) },
                                    label = { Text(s.metricUnit) },
                                    modifier = Modifier.height(48.dp)
                                )
                                FilterChip(
                                    selected = !v2Prefs.useMetricUnits,
                                    onClick = { onToggleUnits(false) },
                                    label = { Text(s.imperialUnit) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }
                }

                // AI Diagnostics Card (§2 & §8.8)
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.VerifiedUser, null, tint = MaterialTheme.colorScheme.primary)
                                Text(s.aiDiagSection, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                text = if (apiConfig.isUsingDemoFallback) s.aiStatusDemo else "${s.aiStatusReady}: ${apiConfig.provider.displayName}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Firebase: ${if (firebaseStatus.isInitialized) "OK" else "Offline / Absent (fallback)"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(s.aiBlazeNotice, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(s.aiKeystoreWarning, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Storage & Local Backup
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onClearCache, modifier = Modifier.weight(1f).height(48.dp)) {
                            Icon(Icons.Filled.CleaningServices, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.clearCache, maxLines = 1)
                        }
                        Button(onClick = onExportBackup, modifier = Modifier.weight(1f).height(48.dp)) {
                            Icon(Icons.Filled.Download, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.exportBackup, maxLines = 1)
                        }
                    }
                }
            }
        }

        MoreDestination.STATS -> {
            BackHandler { dest = MoreDestination.HUB }
            StatsSubScreen(wardrobeItems) { dest = MoreDestination.HUB }
        }
        MoreDestination.SUITCASE -> {
            BackHandler { dest = MoreDestination.HUB }
            SuitcaseSubScreen(
                packingList = packingList,
                onBuild = onBuildSuitcase,
                onToggle = onTogglePacking,
                onAddCustom = onAddPackingItem,
                onBack = { dest = MoreDestination.HUB }
            )
        }
        MoreDestination.WISHLIST -> {
            BackHandler { dest = MoreDestination.HUB }
            WishlistSubScreen(
                items = wishlist,
                wardrobeItems = wardrobeItems,
                onAdd = onAddWishlist,
                onToggle = onToggleWishlist,
                onDelete = onDeleteWishlist,
                onBack = { dest = MoreDestination.HUB }
            )
        }
    }
}

@Composable
private fun MoreRowCard(icon: ImageVector, title: String, subtitle: String, tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SubHeader(title: String, onBack: () -> Unit) {
    val s = LocalStrings.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, s.actionBack) }
        Text(title, style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun StatsSubScreen(items: List<WardrobeItemEntity>, onBack: () -> Unit) {
    val s = LocalStrings.current
    val totalValue = items.sumOf { it.priceAmount }
    val totalWears = items.sumOf { it.wearCount }
    val avgCostPerWear = if (totalWears > 0) totalValue / totalWears else 0.0
    val mostWorn = items.sortedByDescending { it.wearCount }.take(3)
    val leastWorn = items.sortedBy { it.wearCount }.take(3)
    val byCat = items.groupBy { WardrobeCategory.fromId(it.category).label }
    val byColor = items.filter { it.colorTag.isNotBlank() }.groupBy { it.colorTag }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubHeader(s.statsTitle, onBack) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatChip(s.totalPieces, "${items.size}", Modifier.weight(1f))
                StatChip(s.totalWears, "$totalWears", Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatChip(s.totalValue, String.format(Locale.US, "%.0f", totalValue), Modifier.weight(1f))
                StatChip(s.avgCostPerWear, String.format(Locale.US, "%.1f", avgCostPerWear), Modifier.weight(1f))
            }
        }
        item {
            Text(s.byCategory, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            val maxC = (byCat.values.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)
            byCat.forEach { (cat, list) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(cat, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(100.dp))
                    LinearProgressIndicator(
                        progress = { list.size.toFloat() / maxC.toFloat() },
                        modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(999.dp))
                    )
                    Text("${list.size}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (byColor.isNotEmpty()) {
            item {
                Text(s.byColor, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(byColor.entries.toList()) { (col, list) ->
                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text("$col (${list.size})", Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        item {
            Text(s.mostWorn, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            mostWorn.forEach { Text("• ${it.name} (${it.wearCount} ${s.wearsLabel})", style = MaterialTheme.typography.bodySmall) }
        }
        item {
            Text(s.leastWorn, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            leastWorn.forEach { Text("• ${it.name} (${it.wearCount} ${s.wearsLabel})", style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SuitcaseSubScreen(
    packingList: List<SuitcaseGenerator.PackingEntry>,
    onBuild: (String, Int) -> Unit,
    onToggle: (Int) -> Unit,
    onAddCustom: (String) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    var dest by remember { mutableStateOf("Marrakech") }
    var days by remember { mutableIntStateOf(4) }
    var customItem by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { SubHeader(s.suitcaseTitle, onBack) }
        item {
            OutlinedTextField(value = dest, onValueChange = { dest = it }, label = { Text(s.destinationLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${s.tripDaysLabel}: $days", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = { if (days > 1) days-- }, modifier = Modifier.height(48.dp)) { Text("-") }
                OutlinedButton(onClick = { if (days < 30) days++ }, modifier = Modifier.height(48.dp)) { Text("+") }
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = { onBuild(dest, days) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text(s.generatePacking)
            }
        }
        if (packingList.isNotEmpty()) {
            item { Text(s.packingChecklist, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary) }
            itemsIndexed(packingList) { idx, entry ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().clickable { onToggle(idx) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Checkbox(checked = entry.checked, onCheckedChange = { onToggle(idx) })
                        Column {
                            Text(entry.title, style = MaterialTheme.typography.bodyMedium)
                            Text(entry.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = customItem, onValueChange = { customItem = it }, label = { Text(s.addPackingItem) }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { onAddCustom(customItem); customItem = "" }, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Filled.Add, s.actionAdd)
                    }
                }
            }
        }
    }
}

@Composable
private fun WishlistSubScreen(
    items: List<WishlistItemEntity>,
    wardrobeItems: List<WardrobeItemEntity>,
    onAdd: (String, WardrobeCategory, String) -> Unit,
    onToggle: (WishlistItemEntity) -> Unit,
    onDelete: (WishlistItemEntity) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    var showAdd by remember { mutableStateOf(false) }

    val missingSuggestions = remember(wardrobeItems, s.language) {
        val cats = wardrobeItems.map { WardrobeCategory.fromId(it.category) }.toSet()
        buildList {
            when (s.language) {
                AppLanguage.AR -> {
                    if (WardrobeCategory.TOPS !in cats) add("تيشيرت أبيض أساسي")
                    if (WardrobeCategory.BOTTOMS !in cats) add("جينز مستقيم كلاسيكي")
                    if (WardrobeCategory.SHOES !in cats) add("حذاء رياضي أبيض بسيط")
                    if (wardrobeItems.none { it.subType.lowercase().let { st -> "blazer" in st || "jacket" in st || "coat" in st || "trench" in st } }) add("بليزر / جاكيت محايد")
                    if (WardrobeCategory.ACCESSORIES !in cats) add("ساعة كلاسيكية / نظارات")
                }
                AppLanguage.EN -> {
                    if (WardrobeCategory.TOPS !in cats) add("Essential white t-shirt")
                    if (WardrobeCategory.BOTTOMS !in cats) add("Classic straight jeans")
                    if (WardrobeCategory.SHOES !in cats) add("Minimal white sneakers")
                    if (wardrobeItems.none { it.subType.lowercase().let { st -> "blazer" in st || "jacket" in st || "coat" in st || "trench" in st } }) add("Neutral blazer / trench")
                    if (WardrobeCategory.ACCESSORIES !in cats) add("Classic watch / sunglasses")
                }
                AppLanguage.FR -> {
                    if (WardrobeCategory.TOPS !in cats) add("T-shirt blanc essentiel")
                    if (WardrobeCategory.BOTTOMS !in cats) add("Jean droit brut")
                    if (WardrobeCategory.SHOES !in cats) add("Baskets blanches minimalistes")
                    if (wardrobeItems.none { it.subType.lowercase().let { st -> "blazer" in st || "jacket" in st || "coat" in st || "trench" in st } }) add("Trench / blazer neutre")
                    if (WardrobeCategory.ACCESSORIES !in cats) add("Montre classique / lunettes")
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SubHeader(s.wishlistTitle, onBack)
            }
            Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.addWishlistItem)
            }
        }
        if (missingSuggestions.isNotEmpty()) {
            item {
                Text(s.suggestedMissing, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(missingSuggestions) { sug ->
                        FilterChip(
                            selected = false,
                            onClick = { onAdd(sug, WardrobeCategory.TOPS, "") },
                            label = { Text("+ $sug") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
        }
        if (items.isEmpty()) {
            item { Text(s.emptyWishlist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(items, key = { it.id }) { wi ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Checkbox(checked = wi.purchased, onCheckedChange = { onToggle(wi) })
                        Column(Modifier.weight(1f)) {
                            Text(wi.name, style = MaterialTheme.typography.bodyMedium)
                            if (wi.notes.isNotBlank()) Text(wi.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDelete(wi) }) { Icon(Icons.Filled.DeleteOutline, s.actionDelete) }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(s.addWishlistItem) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(s.addWishlistItem) }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Note") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) { onAdd(name, WardrobeCategory.TOPS, notes); showAdd = false }
                }) { Text(s.actionSave) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(s.actionCancel) } }
        )
    }
}
