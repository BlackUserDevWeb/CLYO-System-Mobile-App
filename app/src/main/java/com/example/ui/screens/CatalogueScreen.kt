package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.ProductWithOptions
import com.example.data.local.entity.UserEntity
import com.example.data.repository.ProductOptionDraft
import com.example.domain.finance.MoneyCalculator
import com.example.domain.security.RolePermissions
import com.example.ui.common.ConfirmActionDialog
import com.example.ui.common.EmptyStateView
import com.example.ui.common.MonoText
import com.example.ui.common.StatusPill
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.viewmodel.ManagementUiState

@Composable
fun CatalogueScreen(
  currentUser: UserEntity,
  uiState: ManagementUiState,
  onSaveCategory: (categoryId: Long?, name: String, description: String, sortOrder: Int) -> Unit,
  onDeleteCategory: (Long) -> Unit,
  onSaveProduct: (
    productId: Long?,
    categoryId: Long,
    name: String,
    description: String,
    priceMinor: Long,
    imageUri: String?,
    isAvailable: Boolean,
    trackStock: Boolean,
    initialStock: Int,
    lowStockThreshold: Int,
    options: List<ProductOptionDraft>,
  ) -> Unit,
  onToggleAvailability: (ProductEntity) -> Unit,
  onDeleteProduct: (Long) -> Unit,
) {
  val isAdmin = RolePermissions.canManageCatalogue(currentUser.role)
  var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
  var searchQuery by remember { mutableStateOf("") }
  var showCategoriesDialog by remember { mutableStateOf(false) }
  var editingProduct by remember { mutableStateOf<ProductWithOptions?>(null) }
  var creatingProduct by remember { mutableStateOf(false) }
  var deletingProduct by remember { mutableStateOf<ProductEntity?>(null) }

  val categoryMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
  val settings = uiState.settings

  val filteredProducts = remember(uiState.products, selectedCategoryId, searchQuery) {
    uiState.products.filter { pwo ->
      (selectedCategoryId == null || pwo.product.categoryId == selectedCategoryId) &&
        (searchQuery.isBlank() || pwo.product.name.contains(searchQuery, ignoreCase = true) ||
          pwo.product.description.contains(searchQuery, ignoreCase = true))
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text("Catalogue produits", style = MaterialTheme.typography.titleLarge)
        Text(
          "${uiState.products.size} produit(s) • ${uiState.categories.size} catégorie(s)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (isAdmin) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = { showCategoriesDialog = true },
            modifier = Modifier.testTag("manage_categories_btn"),
          ) {
            Icon(Icons.Outlined.Category, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Catégories")
          }
          Button(
            onClick = { creatingProduct = true },
            enabled = uiState.categories.isNotEmpty(),
            modifier = Modifier.testTag("add_product_btn"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Produit")
          }
        }
      }
    }

    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      placeholder = { Text("Rechercher un produit...") },
      leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp),
    )

    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item {
        FilterChip(
          selected = selectedCategoryId == null,
          onClick = { selectedCategoryId = null },
          label = { Text("Toutes") },
        )
      }
      items(uiState.categories, key = { it.id }) { cat ->
        FilterChip(
          selected = selectedCategoryId == cat.id,
          onClick = { selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id },
          label = { Text(cat.name) },
        )
      }
    }

    if (filteredProducts.isEmpty()) {
      EmptyStateView(
        icon = Icons.Outlined.RestaurantMenu,
        title = "Catalogue vide",
        message = if (isAdmin) {
          "Créez d'abord une catégorie puis ajoutez vos produits et options."
        } else {
          "Aucun produit disponible dans le catalogue."
        },
      )
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .testTag("catalogue_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(filteredProducts, key = { it.product.id }) { pwo ->
          val p = pwo.product
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              if (!p.imageUri.isNullOrBlank()) {
                AsyncImage(
                  model = p.imageUri,
                  contentDescription = p.name,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .size(56.dp)
                    .clip(MaterialTheme.shapes.small),
                )
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(p.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                  categoryMap[p.categoryId]?.name ?: "Catégorie",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (p.description.isNotBlank()) {
                  Text(
                    p.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                  StatusPill(
                    text = if (p.isAvailable) "Disponible" else "Indisponible",
                    foreground = if (p.isAvailable) StatusGreen else StatusRed,
                    background = if (p.isAvailable) StatusGreenBg else StatusRedBg,
                  )
                  if (pwo.options.isNotEmpty()) {
                    Text(
                      "${pwo.options.size} option(s)",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
              Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MonoText(
                  text = MoneyCalculator.format(p.priceMinor, settings.currencyCode, settings.currencySymbol),
                  color = MaterialTheme.colorScheme.primary,
                )
                if (isAdmin) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                      checked = p.isAvailable,
                      onCheckedChange = { onToggleAvailability(p) },
                    )
                    IconButton(onClick = { editingProduct = pwo }) {
                      Icon(Icons.Outlined.Edit, contentDescription = "Modifier ${p.name}")
                    }
                    IconButton(onClick = { deletingProduct = p }) {
                      Icon(Icons.Outlined.DeleteOutline, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCategoriesDialog) {
    CategoriesManagementDialog(
      categories = uiState.categories,
      onSave = onSaveCategory,
      onDelete = onDeleteCategory,
      onDismiss = { showCategoriesDialog = false },
    )
  }

  if (creatingProduct || editingProduct != null) {
    ProductEditorDialog(
      existing = editingProduct,
      categories = uiState.categories,
      currencyCode = settings.currencyCode,
      currencySymbol = settings.currencySymbol,
      onSave = { id, catId, name, desc, priceMinor, imgUri, avail, track, initStock, threshold, opts ->
        onSaveProduct(id, catId, name, desc, priceMinor, imgUri, avail, track, initStock, threshold, opts)
        creatingProduct = false
        editingProduct = null
      },
      onDismiss = {
        creatingProduct = false
        editingProduct = null
      },
    )
  }

  deletingProduct?.let { prod ->
    ConfirmActionDialog(
      title = "Supprimer le produit",
      message = "Voulez-vous supprimer \"${prod.name}\" du catalogue ?",
      confirmLabel = "Supprimer",
      onConfirm = {
        onDeleteProduct(prod.id)
        deletingProduct = null
      },
      onDismiss = { deletingProduct = null },
    )
  }
}

@Composable
private fun CategoriesManagementDialog(
  categories: List<CategoryEntity>,
  onSave: (Long?, String, String, Int) -> Unit,
  onDelete: (Long) -> Unit,
  onDismiss: () -> Unit,
) {
  var editingId by remember { mutableStateOf<Long?>(null) }
  var name by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Catégories de produits") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(if (editingId == null) "Nouvelle catégorie" else "Modifier catégorie") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description facultative") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = {
              onSave(editingId, name, description, categories.size + 1)
              editingId = null
              name = ""
              description = ""
            },
            enabled = name.isNotBlank(),
          ) {
            Text(if (editingId == null) "Ajouter" else "Enregistrer")
          }
          if (editingId != null) {
            TextButton(onClick = {
              editingId = null
              name = ""
              description = ""
            }) { Text("Annuler édition") }
          }
        }
        HorizontalDivider()
        categories.forEach { cat ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(cat.name, fontWeight = FontWeight.SemiBold)
              if (cat.description.isNotBlank()) {
                Text(cat.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
            Row {
              IconButton(onClick = {
                editingId = cat.id
                name = cat.name
                description = cat.description
              }) {
                Icon(Icons.Outlined.Edit, contentDescription = "Modifier")
              }
              IconButton(onClick = { onDelete(cat.id) }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Fermer") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorDialog(
  existing: ProductWithOptions?,
  categories: List<CategoryEntity>,
  currencyCode: String,
  currencySymbol: String,
  onSave: (Long?, Long, String, String, Long, String?, Boolean, Boolean, Int, Int, List<ProductOptionDraft>) -> Unit,
  onDismiss: () -> Unit,
) {
  val prod = existing?.product
  var selectedCatId by remember { mutableStateOf(prod?.categoryId ?: categories.firstOrNull()?.id ?: 0L) }
  var catDropdownExpanded by remember { mutableStateOf(false) }
  var name by remember { mutableStateOf(prod?.name ?: "") }
  var description by remember { mutableStateOf(prod?.description ?: "") }
  var priceInput by remember {
    mutableStateOf(
      if (prod != null) MoneyCalculator.minorToEditableString(prod.priceMinor, currencyCode) else ""
    )
  }
  var imageUri by remember { mutableStateOf(prod?.imageUri) }
  var isAvailable by remember { mutableStateOf(prod?.isAvailable ?: true) }
  var trackStock by remember { mutableStateOf(prod?.trackStock ?: true) }
  var initialStockText by remember { mutableStateOf((prod?.initialStock ?: 20).toString()) }
  var lowThresholdText by remember { mutableStateOf((prod?.lowStockThreshold ?: 5).toString()) }

  val optionsList = remember {
    mutableStateListOf<ProductOptionDraft>().apply {
      existing?.options?.forEach { add(ProductOptionDraft(it.name, it.extraPriceMinor)) }
    }
  }
  var newOptionName by remember { mutableStateOf("") }
  var newOptionExtra by remember { mutableStateOf("0") }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      imageUri = uri.toString()
    }
  }

  val parsedPriceMinor = MoneyCalculator.parseMajorToMinor(priceInput, currencyCode)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (prod == null) "Nouveau produit" else "Modifier ${prod.name}") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ExposedDropdownMenuBox(
          expanded = catDropdownExpanded,
          onExpandedChange = { catDropdownExpanded = !catDropdownExpanded },
        ) {
          val catName = categories.firstOrNull { it.id == selectedCatId }?.name ?: "Choisir catégorie"
          OutlinedTextField(
            value = catName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Catégorie") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catDropdownExpanded) },
            modifier = Modifier
              .menuAnchor(MenuAnchorType.PrimaryNotEditable)
              .fillMaxWidth(),
          )
          ExposedDropdownMenu(
            expanded = catDropdownExpanded,
            onDismissRequest = { catDropdownExpanded = false },
          ) {
            categories.forEach { c ->
              DropdownMenuItem(
                text = { Text(c.name) },
                onClick = {
                  selectedCatId = c.id
                  catDropdownExpanded = false
                },
              )
            }
          }
        }

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Nom du produit") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description facultative") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = priceInput,
          onValueChange = { priceInput = it },
          label = { Text("Prix ($currencySymbol)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
          ) {
            Icon(Icons.Outlined.Image, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(if (imageUri == null) "Image facultative" else "Changer l'image")
          }
          if (imageUri != null) {
            TextButton(onClick = { imageUri = null }) { Text("Retirer") }
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = isAvailable, onCheckedChange = { isAvailable = it })
          Text("Produit disponible à la vente")
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = trackStock, onCheckedChange = { trackStock = it })
          Text("Suivre le stock")
        }

        if (trackStock) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = initialStockText,
              onValueChange = { initialStockText = it },
              label = { Text(if (prod == null) "Stock initial" else "Stock réf.") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = lowThresholdText,
              onValueChange = { lowThresholdText = it },
              label = { Text("Seuil alerte") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
        }

        HorizontalDivider()
        Text("Options / Suppléments", style = MaterialTheme.typography.titleSmall)
        optionsList.forEachIndexed { idx, opt ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              "${opt.name} (+${MoneyCalculator.format(opt.extraPriceMinor, currencyCode, currencySymbol)})",
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { optionsList.removeAt(idx) }) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = "Retirer option", tint = MaterialTheme.colorScheme.error)
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = newOptionName,
            onValueChange = { newOptionName = it },
            label = { Text("Option") },
            singleLine = true,
            modifier = Modifier.weight(1.3f),
          )
          OutlinedTextField(
            value = newOptionExtra,
            onValueChange = { newOptionExtra = it },
            label = { Text("+$currencySymbol") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(0.9f),
          )
          IconButton(
            onClick = {
              val extra = MoneyCalculator.parseMajorToMinor(newOptionExtra, currencyCode) ?: 0L
              if (newOptionName.isNotBlank()) {
                optionsList.add(ProductOptionDraft(newOptionName.trim(), extra))
                newOptionName = ""
                newOptionExtra = "0"
              }
            },
          ) {
            Icon(Icons.Outlined.Add, contentDescription = "Ajouter option")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (parsedPriceMinor != null) {
            onSave(
              prod?.id,
              selectedCatId,
              name,
              description,
              parsedPriceMinor,
              imageUri,
              isAvailable,
              trackStock,
              initialStockText.toIntOrNull() ?: 0,
              lowThresholdText.toIntOrNull() ?: 5,
              optionsList.toList(),
            )
          }
        },
        enabled = name.isNotBlank() && parsedPriceMinor != null && selectedCatId > 0L,
      ) {
        Text("Enregistrer")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Annuler") }
    },
  )
}
