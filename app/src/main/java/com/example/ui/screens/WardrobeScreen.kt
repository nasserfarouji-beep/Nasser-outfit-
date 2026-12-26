package com.example.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.WardrobeItemEntity
import com.example.data.model.ActiveOutfitSelection
import com.example.data.model.StyleTag
import com.example.data.model.WardrobeCategory
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.WardrobeItemDetailSheet
import com.example.ui.state.AtelierViewModel
import java.io.File

@Composable
fun WardrobeScreen(
    items: List<WardrobeItemEntity>,
    selectedCategory: WardrobeCategory,
    selectedStyleTag: StyleTag,
    searchQuery: String,
    selectedOutfit: ActiveOutfitSelection,
    onSelectCategory: (WardrobeCategory) -> Unit,
    onSelectStyleTag: (StyleTag) -> Unit,
    onSearchChange: (String) -> Unit,
    onAddItemClick: (WardrobeCategory) -> Unit,
    onToggleItemForTryOn: (WardrobeItemEntity) -> Unit,
    onDeleteItem: (WardrobeItemEntity) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var detailItem by remember { mutableStateOf<WardrobeItemEntity?>(null) }

    val selectedIds = remember(selectedOutfit) {
        selectedOutfit.selectedItems.map { it.id }.toSet()
    }

    val filteredItems by remember(items, selectedCategory, selectedStyleTag, searchQuery) {
        derivedStateOf {
            items.filter { item ->
                val matchesCat = selectedCategory == WardrobeCategory.ALL ||
                    WardrobeCategory.fromId(item.category) == selectedCategory
                val itemStyle = StyleTag.fromId(item.styleTag)
                val matchesStyle = selectedStyleTag == StyleTag.ALL || itemStyle == selectedStyleTag
                val q = searchQuery.trim()
                val matchesQuery = q.isEmpty() ||
                    item.name.contains(q, ignoreCase = true) ||
                    item.subType.contains(q, ignoreCase = true) ||
                    itemStyle.label.contains(q, ignoreCase = true) ||
                    item.colorTag.contains(q, ignoreCase = true) ||
                    item.brandTag.contains(q, ignoreCase = true) ||
                    item.notes.contains(q, ignoreCase = true)
                matchesCat && matchesStyle && matchesQuery
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Header + Search + Pill Filter Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "Wardrobe",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${items.size} piece(s) stored on device",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search hoodies, sneakers, streetwear, colors…") },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("wardrobe_search_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Sticky pill-shaped category filter chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(WardrobeCategory.entries) { category ->
                        val count = if (category == WardrobeCategory.ALL) {
                            items.size
                        } else {
                            items.count { WardrobeCategory.fromId(it.category) == category }
                        }
                        val selected = category == selectedCategory
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectCategory(category)
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                }
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("wardrobe_chip_${category.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Curated Style Tag filter chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(StyleTag.entries) { tag ->
                        val selected = tag == selectedStyleTag
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectStyleTag(tag)
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                }
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("wardrobe_style_${tag.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = tag.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 0.5.dp)
            }

            if (filteredItems.isEmpty()) {
                val emptyTarget = if (selectedCategory == WardrobeCategory.ALL) {
                    WardrobeCategory.TOPS
                } else {
                    selectedCategory
                }
                EditorialEmptyState(
                    icon = Icons.Filled.Checkroom,
                    title = if (searchQuery.isNotBlank() || selectedStyleTag != StyleTag.ALL) {
                        "No Matching Pieces"
                    } else {
                        "No ${selectedCategory.label} Yet"
                    },
                    subtitle = if (searchQuery.isNotBlank() || selectedStyleTag != StyleTag.ALL) {
                        "Try clearing filters or switching to All Styles."
                    } else {
                        "Tap + to photograph or import your first piece into ${selectedCategory.label}."
                    },
                    actionLabel = if (searchQuery.isBlank()) "Add Piece" else null,
                    onAction = if (searchQuery.isBlank()) {
                        { onAddItemClick(emptyTarget) }
                    } else {
                        null
                    },
                    modifier = Modifier.padding(top = 24.dp)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = 96.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        val isSelected = item.id in selectedIds
                        WardrobeGridCard(
                            item = item,
                            isSelected = isSelected,
                            onClick = { detailItem = item },
                            onQuickToggle = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleItemForTryOn(item)
                            }
                        )
                    }
                }
            }
        }

        // Clean Floating "+" Camera / Gallery FAB
        FloatingActionButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val defaultCat = if (selectedCategory == WardrobeCategory.ALL) {
                    WardrobeCategory.TOPS
                } else {
                    selectedCategory
                }
                onAddItemClick(defaultCat)
            },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .size(58.dp)
                .testTag("wardrobe_add_item_fab")
        ) {
            Icon(
                Icons.Filled.Add,
                contentDescription = "Add wardrobe item via camera or gallery",
                modifier = Modifier.size(26.dp)
            )
        }
    }

    detailItem?.let { item ->
        WardrobeItemDetailSheet(
            item = item,
            isSelectedForTryOn = item.id in selectedIds,
            onToggleTryOn = { onToggleItemForTryOn(item) },
            onDelete = { onDeleteItem(item) },
            onDismiss = { detailItem = null }
        )
    }
}

@Composable
private fun WardrobeGridCard(
    item: WardrobeItemEntity,
    isSelected: Boolean,
    onClick: () -> Unit,
    onQuickToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("wardrobe_item_card_${item.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.84f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AsyncImage(
                    model = File(item.filePath),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                            )
                        )
                )

                Surface(
                    color = Color(0xA60E0E11),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = WardrobeCategory.fromId(item.category).shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .clickable(onClick = onQuickToggle),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color(0xA60E0E11)
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White.copy(alpha = 0.55f)
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Filled.Check else Icons.Filled.Add,
                            contentDescription = if (isSelected) "Remove from outfit" else "Add to outfit",
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                Color.White
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = AtelierViewModel.formatKb(item.fileSizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }

            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val styleLabel = StyleTag.fromId(item.styleTag).label
                val sub = listOfNotNull(
                    item.subType.takeIf { it.isNotBlank() },
                    styleLabel,
                    item.colorTag.takeIf { it.isNotBlank() }
                ).joinToString(" · ").ifBlank { if (item.isSample) "Starter piece" else "Personal piece" }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
