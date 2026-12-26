package com.example.data.web

import com.example.data.local.WardrobeItemEntity
import com.example.data.model.StyleTag
import com.example.data.model.WardrobeCategory

sealed interface BulkImportUiState {
    data object Idle : BulkImportUiState

    data class Running(
        val sectionLabel: String,
        val total: Int,
        val completed: Int,
        val imported: Int,
        val skipped: Int,
        val failed: Int,
        val currentItemTitle: String
    ) : BulkImportUiState {
        val progress: Float
            get() = if (total <= 0) 0f else (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }

    data class Finished(
        val sectionLabel: String,
        val total: Int,
        val imported: Int,
        val skipped: Int,
        val failed: Int,
        val cancelled: Boolean
    ) : BulkImportUiState {
        fun summaryMessage(): String {
            val parts = mutableListOf<String>()
            if (cancelled) {
                parts.add("Cancelled — imported $imported of $total items")
            } else {
                parts.add("Imported $imported of $total items")
            }
            if (skipped > 0) parts.add("$skipped skipped (already saved)")
            if (failed > 0) parts.add("$failed failed")
            return parts.joinToString("; ")
        }
    }
}

/**
 * Pure helper for matching duplicate wardrobe items (by source URL, catalog ID, or name+category)
 * and filtering available online/catalog items for category tabs and style filter chips.
 */
object BulkImportMatcher {
    private const val SOURCE_PREFIX = "source:"

    fun sourceKeyFor(item: WebCatalogItem): String = when {
        item.imageUrl.isNotBlank() -> item.imageUrl.trim().lowercase()
        else -> "catalog:${item.id.lowercase()}"
    }

    fun sourceTagForNotes(item: WebCatalogItem, existingNotes: String = ""): String {
        val marker = "$SOURCE_PREFIX${sourceKeyFor(item)}"
        if (existingNotes.contains(marker, ignoreCase = true)) return existingNotes.trim()
        return if (existingNotes.isBlank()) marker else "${existingNotes.trim()} | $marker"
    }

    fun nameCategoryKey(name: String, categoryId: String): String =
        "${name.trim().lowercase()}|${WardrobeCategory.fromId(categoryId).id}"

    fun buildExistingSourceKeys(existingItems: List<WardrobeItemEntity>): Set<String> {
        val keys = mutableSetOf<String>()
        existingItems.forEach { entity ->
            keys.add(nameCategoryKey(entity.name, entity.category))
            extractSourceKeyFromNotes(entity.notes)?.let { keys.add(it) }
        }
        return keys
    }

    fun extractSourceKeyFromNotes(notes: String): String? {
        val idx = notes.indexOf(SOURCE_PREFIX, ignoreCase = true)
        if (idx < 0) return null
        val tail = notes.substring(idx + SOURCE_PREFIX.length)
        val value = tail.substringBefore(" |").trim().lowercase()
        return value.takeIf { it.isNotBlank() }
    }

    fun isDuplicate(item: WebCatalogItem, existingKeys: Set<String>): Boolean {
        val srcKey = sourceKeyFor(item)
        if (srcKey in existingKeys) return true
        val resolvedCat = if (item.suggestedCategory == WardrobeCategory.ALL) {
            WardrobeCategory.TOPS
        } else {
            item.suggestedCategory
        }
        return nameCategoryKey(item.title, resolvedCat.id) in existingKeys
    }

    fun filterForWardrobeSection(
        pool: List<WebCatalogItem>,
        category: WardrobeCategory,
        styleTag: StyleTag
    ): List<WebCatalogItem> {
        if (category == WardrobeCategory.ALL && styleTag == StyleTag.ALL) {
            return emptyList()
        }
        return pool.filter { item ->
            val catMatch = category == WardrobeCategory.ALL ||
                item.suggestedCategory == category
            val styleMatch = styleTag == StyleTag.ALL ||
                item.suggestedStyleTag == styleTag
            catMatch && styleMatch
        }
    }

    fun resolveCategory(
        item: WebCatalogItem,
        fallbackCategory: WardrobeCategory
    ): WardrobeCategory = when {
        item.suggestedCategory != WardrobeCategory.ALL -> item.suggestedCategory
        fallbackCategory != WardrobeCategory.ALL -> fallbackCategory
        else -> WardrobeCategory.TOPS
    }

    fun resolveStyleTag(
        item: WebCatalogItem,
        fallbackStyleTag: StyleTag
    ): StyleTag = when {
        item.suggestedStyleTag != StyleTag.ALL -> item.suggestedStyleTag
        fallbackStyleTag != StyleTag.ALL -> fallbackStyleTag
        else -> StyleTag.CASUAL
    }
}

/**
 * Immutable selection helper shared by Web Search results and Wardrobe category/style bulk bars.
 * Safe against empty lists, stale IDs after filtering, and rapid repeated taps.
 */
data class BulkSelectionState(
    val isSelectionMode: Boolean = false,
    val selectedKeys: Set<String> = emptySet()
) {
    val selectedCount: Int get() = selectedKeys.size

    fun enterWith(key: String): BulkSelectionState =
        copy(isSelectionMode = true, selectedKeys = selectedKeys + key)

    fun toggleSelectionMode(): BulkSelectionState =
        if (isSelectionMode) BulkSelectionState() else BulkSelectionState(isSelectionMode = true)

    fun toggleItem(key: String): BulkSelectionState {
        val next = if (key in selectedKeys) selectedKeys - key else selectedKeys + key
        return copy(isSelectionMode = true, selectedKeys = next)
    }

    fun selectAll(availableKeys: Collection<String>): BulkSelectionState {
        if (availableKeys.isEmpty()) return BulkSelectionState()
        return BulkSelectionState(isSelectionMode = true, selectedKeys = availableKeys.toSet())
    }

    fun deselectAll(): BulkSelectionState =
        copy(isSelectionMode = true, selectedKeys = emptySet())

    fun toggleSelectAll(availableKeys: Collection<String>): BulkSelectionState {
        if (availableKeys.isEmpty()) return BulkSelectionState()
        val keySet = availableKeys.toSet()
        return if (selectedKeys.containsAll(keySet)) deselectAll() else selectAll(keySet)
    }

    fun pruneTo(availableKeys: Collection<String>): BulkSelectionState {
        if (availableKeys.isEmpty()) return BulkSelectionState()
        val allowed = availableKeys.toSet()
        val pruned = selectedKeys.intersect(allowed)
        return if (pruned.size == selectedKeys.size) this else copy(selectedKeys = pruned)
    }

    fun isAllSelected(availableKeys: Collection<String>): Boolean {
        if (availableKeys.isEmpty()) return false
        return availableKeys.all { it in selectedKeys }
    }

    fun exit(): BulkSelectionState = BulkSelectionState()

    fun filterSelected(items: List<WebCatalogItem>): List<WebCatalogItem> =
        items.filter { BulkImportMatcher.sourceKeyFor(it) in selectedKeys }
}

