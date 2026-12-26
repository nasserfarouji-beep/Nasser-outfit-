package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.GarmentTypeCatalog
import com.example.data.model.StyleTag
import com.example.data.model.WardrobeCategory
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddWardrobeItemSheet(
    previewUri: Uri? = null,
    previewFile: File? = null,
    previewBitmap: Bitmap? = null,
    previewDrawableRes: Int? = null,
    initialCategory: WardrobeCategory,
    initialName: String = "",
    initialSubType: String = "",
    initialStyleTag: StyleTag = StyleTag.CASUAL,
    initialColor: String = "",
    initialBrand: String = "",
    sourceHint: String? = null,
    onConfirm: (
        name: String,
        category: WardrobeCategory,
        subType: String,
        styleTag: StyleTag,
        color: String,
        brand: String,
        notes: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var category by remember(initialCategory) {
        mutableStateOf(
            if (initialCategory == WardrobeCategory.ALL) WardrobeCategory.TOPS else initialCategory
        )
    }
    var subType by remember(category, initialSubType) {
        val options = GarmentTypeCatalog.forCategory(category)
        val match = initialSubType.takeIf { it.isNotBlank() && options.contains(it) }
        mutableStateOf(match ?: initialSubType.ifBlank { options.firstOrNull().orEmpty() })
    }
    var styleTag by remember(initialStyleTag) {
        mutableStateOf(if (initialStyleTag == StyleTag.ALL) StyleTag.CASUAL else initialStyleTag)
    }
    var colorTag by remember(initialColor) { mutableStateOf(initialColor) }
    var brandTag by remember(initialBrand) { mutableStateOf(initialBrand) }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Add Wardrobe Piece",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = sourceHint ?: "Image will be resized & compressed automatically for fast try-on.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                when {
                    previewBitmap != null && !previewBitmap.isRecycled -> {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "New wardrobe item preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(170.dp)
                        )
                    }
                    previewDrawableRes != null -> {
                        AsyncImage(
                            model = previewDrawableRes,
                            contentDescription = "New wardrobe item preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(170.dp)
                        )
                    }
                    else -> {
                        AsyncImage(
                            model = previewFile ?: previewUri,
                            contentDescription = "New wardrobe item preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(170.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Item name") },
                placeholder = { Text("e.g., Black Silk Shirt") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_item_name_input")
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Category",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WardrobeCategory.assignableCategories.forEach { cat ->
                    val selected = cat == category
                    FilterChip(
                        selected = selected,
                        onClick = { category = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_item_cat_${cat.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Item Type",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                GarmentTypeCatalog.forCategory(category).forEach { typeOption ->
                    val selected = typeOption == subType
                    FilterChip(
                        selected = selected,
                        onClick = { subType = typeOption },
                        label = { Text(typeOption, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_item_type_${typeOption.lowercase().replace(Regex("[^a-z0-9]+"), "_")}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Style Tag",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                StyleTag.assignableStyles.forEach { tag ->
                    val selected = tag == styleTag
                    FilterChip(
                        selected = selected,
                        onClick = { styleTag = tag },
                        label = { Text(tag.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_item_style_${tag.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = colorTag,
                    onValueChange = { colorTag = it },
                    label = { Text("Color") },
                    placeholder = { Text("Ivory") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = brandTag,
                    onValueChange = { brandTag = it },
                    label = { Text("Brand") },
                    placeholder = { Text("Optional") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes / material") },
                placeholder = { Text("Optional fit or fabric details") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onConfirm(
                            name.ifBlank { subType.ifBlank { category.shortLabel } },
                            category,
                            subType,
                            styleTag,
                            colorTag,
                            brandTag,
                            notes
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("confirm_add_item_button")
                ) {
                    Text("Save to Closet")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBasePhotoSheet(
    previewUri: Uri? = null,
    previewFile: File? = null,
    onConfirm: (label: String) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Save Base Photo",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Saved locally and set as your active Studio photo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AsyncImage(
                    model = previewFile ?: previewUri,
                    contentDescription = "Base photo preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(220.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Photo label") },
                placeholder = { Text("e.g., Full Body Mirror") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_base_photo_label_input")
            )

            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(2.dp))
                Button(
                    onClick = { onConfirm(label.ifBlank { "My Photo" }) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("confirm_save_base_photo_button")
                ) {
                    Text("Use This Photo")
                }
            }
        }
    }
}
