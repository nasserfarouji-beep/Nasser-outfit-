package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.StyleTag
import com.example.data.web.BulkImportMatcher
import com.example.data.web.BulkImportUiState
import com.example.data.web.BulkSelectionState
import com.example.data.web.DownloadedWebImage
import com.example.data.web.WebCatalogItem
import com.example.data.web.WebImageImporter
import com.example.data.web.WebSearchConfig
import com.example.data.web.WebSearchProvider
import com.example.ui.state.AtelierViewModel

sealed interface UrlPreviewUiState {
    data object Idle : UrlPreviewUiState
    data object Loading : UrlPreviewUiState
    data class Ready(val downloaded: DownloadedWebImage) : UrlPreviewUiState
    data class Error(val message: String) : UrlPreviewUiState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportFromInternetSheet(
    urlPreviewState: UrlPreviewUiState,
    searchResults: List<WebCatalogItem>,
    isSearching: Boolean,
    isSearchFallback: Boolean,
    searchProviderLabel: String,
    searchNotice: String?,
    searchConfig: WebSearchConfig,
    downloadingItemId: String?,
    isOnline: Boolean,
    bulkImportState: BulkImportUiState = BulkImportUiState.Idle,
    onLoadUrlPreview: (String) -> Unit,
    onClearUrlPreview: () -> Unit,
    onConfirmUrlImport: (DownloadedWebImage) -> Unit,
    onSearchQuery: (String) -> Unit,
    onSelectSearchItem: (WebCatalogItem) -> Unit,
    onImportAllResults: (List<WebCatalogItem>, String) -> Unit = { _, _ -> },
    onCancelBulkImport: () -> Unit = {},
    onDismissBulkSummary: () -> Unit = {},
    onSaveSearchApiConfig: (WebSearchProvider, String, String) -> Unit,
    onClearSearchApiKey: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember { mutableIntStateOf(0) }
    var urlInput by remember { mutableStateOf("") }
    var searchInput by remember { mutableStateOf("") }
    var showApiSettings by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (searchResults.isEmpty()) {
            onSearchQuery("")
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxHeight(0.92f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Import from Internet",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Saved locally (max 1024px) for offline try-on",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("import_web_close_button")
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Close import sheet",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedVisibility(visible = !isOnline) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Text(
                        text = "Offline mode — curated samples can still be added. Reconnect to download live URLs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // 2-Tab Selector: Paste URL | Search Online Items
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                        color = MaterialTheme.colorScheme.primary,
                        height = 2.5.dp
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Paste URL", style = MaterialTheme.typography.labelLarge)
                        }
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("import_web_tab_url")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Search Items", style = MaterialTheme.typography.labelLarge)
                        }
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("import_web_tab_search")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (activeTab == 0) {
                PasteImageUrlTab(
                    urlInput = urlInput,
                    onUrlChange = {
                        urlInput = it
                        if (urlPreviewState is UrlPreviewUiState.Error) {
                            onClearUrlPreview()
                        }
                    },
                    previewState = urlPreviewState,
                    onLoadPreview = { onLoadUrlPreview(urlInput) },
                    onConfirmImport = onConfirmUrlImport
                )
            } else {
                SearchOnlineItemsTab(
                    searchInput = searchInput,
                    onSearchInputChange = { searchInput = it },
                    onSubmitSearch = { onSearchQuery(it) },
                    results = searchResults,
                    isSearching = isSearching,
                    isFallback = isSearchFallback,
                    providerLabel = searchProviderLabel,
                    notice = searchNotice,
                    searchConfig = searchConfig,
                    showApiSettings = showApiSettings,
                    onToggleApiSettings = { showApiSettings = !showApiSettings },
                    onSaveApiConfig = { provider, key, url ->
                        onSaveSearchApiConfig(provider, key, url)
                        showApiSettings = false
                    },
                    onClearApiKey = onClearSearchApiKey,
                    downloadingItemId = downloadingItemId,
                    bulkImportState = bulkImportState,
                    onImportBatch = { chosenItems ->
                        val label = searchInput.trim().ifBlank { searchProviderLabel }
                        onImportAllResults(chosenItems, label)
                    },
                    onCancelBulkImport = onCancelBulkImport,
                    onDismissBulkSummary = onDismissBulkSummary,
                    onSelectItem = onSelectSearchItem
                )
            }
        }
    }
}

@Composable
private fun PasteImageUrlTab(
    urlInput: String,
    onUrlChange: (String) -> Unit,
    previewState: UrlPreviewUiState,
    onLoadPreview: () -> Unit,
    onConfirmImport: (DownloadedWebImage) -> Unit
) {
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Paste a direct HTTPS image URL (JPG, PNG, or WebP).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = urlInput,
            onValueChange = onUrlChange,
            label = { Text("Image URL") },
            placeholder = { Text("https://example.com/jacket.jpg") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Go
            ),
            keyboardActions = KeyboardActions(onGo = { onLoadPreview() }),
            leadingIcon = {
                Icon(
                    Icons.Filled.Link,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (urlInput.isNotEmpty()) {
                        IconButton(
                            onClick = { onUrlChange("") },
                            modifier = Modifier.testTag("import_url_clear_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear URL")
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val pasted = clipboard.getText()?.text.orEmpty().trim()
                                if (pasted.isNotEmpty()) onUrlChange(pasted)
                            },
                            modifier = Modifier.testTag("import_url_paste_button")
                        ) {
                            Icon(
                                Icons.Filled.ContentPaste,
                                contentDescription = "Paste URL from clipboard",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.background,
                unfocusedContainerColor = MaterialTheme.colorScheme.background,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("import_url_input")
        )

        Button(
            onClick = onLoadPreview,
            enabled = urlInput.isNotBlank() && previewState !is UrlPreviewUiState.Loading,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("import_url_load_preview_button")
        ) {
            if (previewState is UrlPreviewUiState.Loading) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Downloading Preview…")
            } else {
                Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Load Preview", style = MaterialTheme.typography.labelLarge)
            }
        }

        // Preview / Status Area
        when (previewState) {
            is UrlPreviewUiState.Idle -> {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Icon(
                            Icons.Filled.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Live preview appears here",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tip: Long-press any image in your browser and choose \"Copy image address\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is UrlPreviewUiState.Loading -> {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Validating & optimizing image…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is UrlPreviewUiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_url_error_box")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Could Not Load Image",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = previewState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            is UrlPreviewUiState.Ready -> {
                val img = previewState.downloaded
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            if (!img.bitmap.isRecycled) {
                                Image(
                                    bitmap = img.bitmap.asImageBitmap(),
                                    contentDescription = "Downloaded web image preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Surface(
                                color = Color(0xCC0E0E11),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${img.bitmap.width}×${img.bitmap.height} · ${AtelierViewModel.formatKb(img.originalBytes.toLong())}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Image ready to tag & save offline",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { onConfirmImport(img) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("import_url_continue_button")
                            ) {
                                Text(
                                    "Tag & Save to Wardrobe",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchOnlineItemsTab(
    searchInput: String,
    onSearchInputChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    results: List<WebCatalogItem>,
    isSearching: Boolean,
    isFallback: Boolean,
    providerLabel: String,
    notice: String?,
    searchConfig: WebSearchConfig,
    showApiSettings: Boolean,
    onToggleApiSettings: () -> Unit,
    onSaveApiConfig: (WebSearchProvider, String, String) -> Unit,
    onClearApiKey: () -> Unit,
    downloadingItemId: String?,
    bulkImportState: BulkImportUiState,
    onImportBatch: (List<WebCatalogItem>) -> Unit,
    onCancelBulkImport: () -> Unit,
    onDismissBulkSummary: () -> Unit,
    onSelectItem: (WebCatalogItem) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectionState by remember { mutableStateOf(BulkSelectionState()) }
    val availableKeys = remember(results) {
        results.map { BulkImportMatcher.sourceKeyFor(it) }
    }

    LaunchedEffect(availableKeys) {
        selectionState = selectionState.pruneTo(availableKeys)
    }
    LaunchedEffect(bulkImportState) {
        if (bulkImportState is BulkImportUiState.Finished) {
            selectionState = selectionState.exit()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchInput,
                onValueChange = onSearchInputChange,
                placeholder = { Text("Search hoodies, sneakers, watches…") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmitSearch(searchInput) }),
                leadingIcon = {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchInput.isNotEmpty()) {
                        IconButton(onClick = {
                            onSearchInputChange("")
                            onSubmitSearch("")
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("import_search_input")
            )
            Surface(
                onClick = { onSubmitSearch(searchInput) },
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("import_search_go_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = "Search online items",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Quick category/style chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(WebImageImporter.QUICK_SEARCH_CHIPS) { chip ->
                val selected = searchInput.equals(chip, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = {
                        onSearchInputChange(chip)
                        onSubmitSearch(chip)
                    },
                    label = { Text(chip, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.background,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("import_chip_${chip.lowercase().replace(" ", "_")}")
                )
            }
        }

        // Source indicator + API config toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isFallback) {
                    "Curated Samples · Add API key for live web"
                } else {
                    "Live results via $providerLabel"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isFallback) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = onToggleApiSettings,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("import_search_api_toggle")
            ) {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (showApiSettings) "Hide API" else "Search API",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        AnimatedVisibility(visible = !notice.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                Text(
                    text = notice.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        AnimatedVisibility(visible = showApiSettings) {
            SearchApiConfigPanel(
                config = searchConfig,
                onSave = onSaveApiConfig,
                onClearKey = onClearApiKey
            )
        }

        // Bulk "Import Selected (N)" / "Import All (M)" action bar with multi-select controls
        if (!isSearching && (results.isNotEmpty() || bulkImportState !is BulkImportUiState.Idle)) {
            val selectedItems = remember(results, selectionState.selectedKeys) {
                selectionState.filterSelected(results)
            }
            BulkImportActionBar(
                buttonLabel = "Import All (${results.size})",
                supportingText = if (selectionState.isSelectionMode) {
                    "Tap cards to check/uncheck · Max 1024px · Skips duplicates"
                } else {
                    "Long-press any card or tap Select to choose specific items"
                },
                itemCount = results.size,
                bulkState = bulkImportState,
                isSelectionMode = selectionState.isSelectionMode,
                selectedCount = selectedItems.size,
                isAllSelected = selectionState.isAllSelected(availableKeys),
                onToggleSelectionMode = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectionState = selectionState.toggleSelectionMode()
                },
                onToggleSelectAll = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectionState = selectionState.toggleSelectAll(availableKeys)
                },
                onImportAllDirectly = {
                    if (results.isNotEmpty() && bulkImportState !is BulkImportUiState.Running) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectionState = selectionState.selectAll(availableKeys)
                        onImportBatch(results)
                    }
                },
                onStartBulkImport = {
                    if (results.isNotEmpty() && bulkImportState !is BulkImportUiState.Running) {
                        val batch = if (selectedItems.isNotEmpty()) selectedItems else results
                        onImportBatch(batch)
                    }
                },
                onCancelBulkImport = onCancelBulkImport,
                onDismissSummary = onDismissBulkSummary,
                testTagPrefix = "web_search_bulk_import",
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // 2-Column Results Grid
        if (isSearching) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Searching items…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(results, key = { it.id }) { item ->
                    val itemKey = BulkImportMatcher.sourceKeyFor(item)
                    val isChecked = itemKey in selectionState.selectedKeys
                    WebCatalogCard(
                        item = item,
                        isDownloading = downloadingItemId == item.id,
                        isSelectionMode = selectionState.isSelectionMode,
                        isSelected = isChecked,
                        onClick = {
                            if (selectionState.isSelectionMode) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectionState = selectionState.toggleItem(itemKey)
                            } else {
                                onSelectItem(item)
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectionState = selectionState.enterWith(itemKey)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchApiConfigPanel(
    config: WebSearchConfig,
    onSave: (WebSearchProvider, String, String) -> Unit,
    onClearKey: () -> Unit
) {
    var provider by remember(config.provider) { mutableStateOf(config.provider) }
    var apiKey by remember(config.apiKey) { mutableStateOf(config.apiKey) }
    var baseUrl by remember(config.baseUrl) { mutableStateOf(config.baseUrl) }

    Surface(
        color = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Optional Live Image Search API",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WebSearchProvider.entries.forEach { p ->
                    FilterChip(
                        selected = p == provider,
                        onClick = {
                            provider = p
                            if (baseUrl.isBlank() || WebSearchProvider.entries.any { it.defaultBaseUrl == baseUrl }) {
                                baseUrl = p.defaultBaseUrl
                            }
                        },
                        label = { Text(p.displayName, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("API Key (stored encrypted)") },
                placeholder = { Text(provider.hint) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (provider == WebSearchProvider.CUSTOM_JSON) {
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Endpoint URL (https://)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    apiKey = ""
                    onClearKey()
                }) {
                    Text("Clear Key", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = { onSave(provider, apiKey, baseUrl.ifBlank { provider.defaultBaseUrl }) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Save & Search")
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WebCatalogCard(
    item: WebCatalogItem,
    isDownloading: Boolean,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.background
        },
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                enabled = !isDownloading,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("web_catalog_card_${item.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.84f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AsyncImage(
                    model = item.localDrawableRes ?: item.imageUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )
                Surface(
                    color = Color(0xBA0E0E11),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = item.suggestedCategory.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (isSelectionMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary else Color(0xB80E0E11)
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.7f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Import",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (isDownloading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xAA0E0E11)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val meta = listOf(
                    StyleTag.fromId(item.suggestedStyleTag.id).label,
                    item.sourceLabel
                ).joinToString(" · ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
