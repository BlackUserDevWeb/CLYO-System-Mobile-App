package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.entity.ProductWithOptions
import com.example.data.local.entity.UserEntity
import com.example.domain.finance.MoneyCalculator
import com.example.domain.model.SelectedProductOption
import com.example.ui.common.EmptyStateView
import com.example.ui.common.MonoText
import com.example.ui.common.StatusPill
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.viewmodel.OperationsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderTakingScreen(
  currentUser: UserEntity,
  uiState: OperationsUiState,
  onSelectTable: (Long, Int) -> Unit,
  onUpdateCovers: (Int) -> Unit,
  onUpdateNotes: (String) -> Unit,
  onAddProduct: (ProductWithOptions, Int, List<SelectedProductOption>, String) -> Unit,
  onUpdateLineQty: (String, Int) -> Unit,
  onRemoveLine: (String) -> Unit,
  onSubmitOrder: () -> Unit,
  onBack: () -> Unit,
) {
  var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
  var searchQuery by remember { mutableStateOf("") }
  var customizingProduct by remember { mutableStateOf<ProductWithOptions?>(null) }
  var showCartSheet by remember { mutableStateOf(false) }

  val cart = uiState.cart
  val settings = uiState.settings
  val selectedTable = uiState.tables.firstOrNull { it.id == cart.selectedTableId }
  val isAppending = cart.targetOrderId != null

  val filteredProducts = remember(uiState.products, selectedCategoryId, searchQuery) {
    uiState.products.filter { p ->
      (selectedCategoryId == null || p.product.categoryId == selectedCategoryId) &&
        (searchQuery.isBlank() || p.product.name.contains(searchQuery, ignoreCase = true) ||
          p.product.description.contains(searchQuery, ignoreCase = true))
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = if (isAppending) "Ajouter à la commande" else "Prise de commande",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = selectedTable?.let { "${it.name} • ${cart.covers} couverts" } ?: "Sélectionnez une table",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("order_taking_back_btn")) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour")
          }
        },
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      val isWide = maxWidth >= 780.dp

      Row(modifier = Modifier.fillMaxSize()) {
        // Left / Main Catalogue Column
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        ) {
          // Table & Covers selector bar
          if (!isAppending) {
            TableAndCoversBar(
              tables = uiState.tables,
              selectedTableId = cart.selectedTableId,
              covers = cart.covers,
              onSelectTable = onSelectTable,
              onUpdateCovers = onUpdateCovers,
            )
          }

          // Search + Categories
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Rechercher un produit...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 6.dp)
              .testTag("order_product_search"),
          )

          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            item {
              FilterChip(
                selected = selectedCategoryId == null,
                onClick = { selectedCategoryId = null },
                label = { Text("Tout") },
              )
            }
            items(uiState.categories, key = { it.id }) { category ->
              FilterChip(
                selected = selectedCategoryId == category.id,
                onClick = { selectedCategoryId = if (selectedCategoryId == category.id) null else category.id },
                label = { Text(category.name) },
              )
            }
          }

          if (filteredProducts.isEmpty()) {
            EmptyStateView(
              icon = Icons.Outlined.RestaurantMenu,
              title = "Aucun produit trouvé",
              message = "Modifiez votre recherche ou vérifiez le catalogue.",
              modifier = Modifier.weight(1f),
            )
          } else {
            LazyColumn(
              modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("order_products_list"),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(filteredProducts, key = { it.product.id }) { pwo ->
                val p = pwo.product
                val lowStock = p.trackStock && p.stockQuantity <= p.lowStockThreshold
                val outOfStock = p.trackStock && p.stockQuantity <= 0
                val enabled = p.isAvailable

                Card(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled) { customizingProduct = pwo }
                    .testTag("order_product_card_${p.id}"),
                  colors = CardDefaults.cardColors(
                    containerColor = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                  ),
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
                    Column(
                      modifier = Modifier.weight(1f),
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Text(
                        text = p.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      if (p.description.isNotBlank()) {
                        Text(
                          text = p.description,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!p.isAvailable) {
                          StatusPill("Indisponible", StatusRed, StatusRedBg)
                        } else if (outOfStock) {
                          StatusPill("Stock épuisé (0)", StatusRed, StatusRedBg)
                        } else if (lowStock) {
                          StatusPill("Stock faible (${p.stockQuantity})", StatusAmber, StatusAmberBg)
                        }
                        if (pwo.options.isNotEmpty()) {
                          Text(
                            text = "${pwo.options.size} option(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                      MonoText(
                        text = MoneyCalculator.format(p.priceMinor, settings.currencyCode, settings.currencySymbol),
                        color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      if (enabled) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                          color = MaterialTheme.colorScheme.secondaryContainer,
                          shape = MaterialTheme.shapes.small,
                        ) {
                          Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Ajouter ${p.name}",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(6.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          // Compact Mobile Bottom Cart Summary Bar
          if (!isWide) {
            Surface(
              color = MaterialTheme.colorScheme.surface,
              tonalElevation = 4.dp,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${cart.totalItemsCount} article(s)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  MonoText(
                    text = MoneyCalculator.format(cart.totalMinor, settings.currencyCode, settings.currencySymbol),
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                Button(
                  onClick = { showCartSheet = true },
                  enabled = cart.items.isNotEmpty(),
                  colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                  modifier = Modifier
                    .height(48.dp)
                    .testTag("open_cart_sheet_btn"),
                ) {
                  Icon(Icons.Outlined.ShoppingBag, contentDescription = null)
                  Spacer(Modifier.width(8.dp))
                  Text("Récapitulatif")
                }
              }
            }
          }
        }

        // Tablet / Wide Side-by-Side Cart Panel
        if (isWide) {
          Surface(
            modifier = Modifier
              .width(360.dp)
              .fillMaxHeight(),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            CartSummaryPanel(
              uiState = uiState,
              onUpdateLineQty = onUpdateLineQty,
              onRemoveLine = onRemoveLine,
              onUpdateNotes = onUpdateNotes,
              onSubmit = onSubmitOrder,
            )
          }
        }
      }
    }
  }

  // Mobile Bottom Sheet for Cart
  if (showCartSheet) {
    ModalBottomSheet(onDismissRequest = { showCartSheet = false }) {
      CartSummaryPanel(
        uiState = uiState,
        onUpdateLineQty = onUpdateLineQty,
        onRemoveLine = onRemoveLine,
        onUpdateNotes = onUpdateNotes,
        onSubmit = {
          showCartSheet = false
          onSubmitOrder()
        },
      )
    }
  }

  // Product Option & Quantity Dialog
  customizingProduct?.let { pwo ->
    ProductCustomizationDialog(
      productWithOptions = pwo,
      currencyCode = settings.currencyCode,
      currencySymbol = settings.currencySymbol,
      onConfirm = { qty, options, comment ->
        onAddProduct(pwo, qty, options, comment)
        customizingProduct = null
      },
      onDismiss = { customizingProduct = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TableAndCoversBar(
  tables: List<com.example.data.local.entity.RestaurantTableEntity>,
  selectedTableId: Long?,
  covers: Int,
  onSelectTable: (Long, Int) -> Unit,
  onUpdateCovers: (Int) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  val selectedTable = tables.firstOrNull { it.id == selectedTableId }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ExposedDropdownMenuBox(
      expanded = expanded,
      onExpandedChange = { expanded = !expanded },
      modifier = Modifier.weight(1f),
    ) {
      OutlinedTextField(
        value = selectedTable?.let { "${it.name} (${it.status.label})" } ?: "Choisir une table",
        onValueChange = {},
        readOnly = true,
        label = { Text("Table") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
        modifier = Modifier
          .menuAnchor(MenuAnchorType.PrimaryNotEditable)
          .fillMaxWidth()
          .testTag("order_table_selector"),
      )
      ExposedDropdownMenu(
        expanded = expanded,
        onDismissRequest = { expanded = false },
      ) {
        tables.forEach { t ->
          DropdownMenuItem(
            text = { Text("${t.name} • ${t.capacity} pl. (${t.status.label})") },
            onClick = {
              onSelectTable(t.id, t.capacity.coerceAtMost(4))
              expanded = false
            },
          )
        }
      }
    }

    Surface(
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      shape = MaterialTheme.shapes.small,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
      ) {
        IconButton(
          onClick = { onUpdateCovers((covers - 1).coerceAtLeast(1)) },
          modifier = Modifier.testTag("covers_minus_btn"),
        ) {
          Icon(Icons.Outlined.Remove, contentDescription = "Diminuer couverts")
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text("$covers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text("couverts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(
          onClick = { onUpdateCovers(covers + 1) },
          modifier = Modifier.testTag("covers_plus_btn"),
        ) {
          Icon(Icons.Outlined.Add, contentDescription = "Augmenter couverts")
        }
      }
    }
  }
}

@Composable
private fun ProductCustomizationDialog(
  productWithOptions: ProductWithOptions,
  currencyCode: String,
  currencySymbol: String,
  onConfirm: (Int, List<SelectedProductOption>, String) -> Unit,
  onDismiss: () -> Unit,
) {
  val product = productWithOptions.product
  var quantity by remember { mutableIntStateOf(1) }
  var comment by remember { mutableStateOf("") }
  val chosenOptionIds = remember { mutableStateListOf<Long>() }

  val selectedOptions = productWithOptions.options
    .filter { it.id in chosenOptionIds }
    .map { SelectedProductOption(it.id, it.name, it.extraPriceMinor) }
  val unitTotal = product.priceMinor + selectedOptions.sumOf { it.extraPriceMinor }
  val lineTotal = unitTotal * quantity
  val stockExceeded = product.trackStock && quantity > product.stockQuantity

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(product.name) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        MonoText(
          text = "Prix unitaire : ${MoneyCalculator.format(product.priceMinor, currencyCode, currencySymbol)}",
          color = MaterialTheme.colorScheme.primary,
        )

        if (product.trackStock && (product.stockQuantity <= product.lowStockThreshold || stockExceeded)) {
          Surface(
            color = StatusAmberBg,
            shape = MaterialTheme.shapes.small,
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = StatusAmber)
              Text(
                text = if (stockExceeded) {
                  "Avertissement : quantité ($quantity) supérieure au stock disponible (${product.stockQuantity})."
                } else {
                  "Stock faible : ${product.stockQuantity} unité(s) restante(s)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = StatusAmber,
              )
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Quantité", style = MaterialTheme.typography.titleSmall)
          Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
              onClick = { if (quantity > 1) quantity-- },
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.size(44.dp),
            ) {
              Icon(Icons.Outlined.Remove, contentDescription = "Moins")
            }
            Text(
              text = "$quantity",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
            OutlinedButton(
              onClick = { quantity++ },
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.size(44.dp),
            ) {
              Icon(Icons.Outlined.Add, contentDescription = "Plus")
            }
          }
        }

        if (productWithOptions.options.isNotEmpty()) {
          HorizontalDivider()
          Text("Options & suppléments", style = MaterialTheme.typography.titleSmall)
          productWithOptions.options.forEach { opt ->
            val checked = opt.id in chosenOptionIds
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  if (checked) chosenOptionIds.remove(opt.id) else chosenOptionIds.add(opt.id)
                },
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Checkbox(
                checked = checked,
                onCheckedChange = {
                  if (it) chosenOptionIds.add(opt.id) else chosenOptionIds.remove(opt.id)
                },
              )
              Text(
                text = opt.name,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
              )
              if (opt.extraPriceMinor > 0L) {
                MonoText(
                  text = "+${MoneyCalculator.format(opt.extraPriceMinor, currencyCode, currencySymbol)}",
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = comment,
          onValueChange = { comment = it },
          label = { Text("Commentaire cuisine (ex: bien cuit, sans sel)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        MonoText(
          text = "Sous-total : ${MoneyCalculator.format(lineTotal, currencyCode, currencySymbol)}",
          color = MaterialTheme.colorScheme.primary,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(quantity, selectedOptions, comment) },
        modifier = Modifier.testTag("add_to_cart_confirm_btn"),
      ) {
        Text("Ajouter")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Annuler")
      }
    },
  )
}

@Composable
private fun CartSummaryPanel(
  uiState: OperationsUiState,
  onUpdateLineQty: (String, Int) -> Unit,
  onRemoveLine: (String) -> Unit,
  onUpdateNotes: (String) -> Unit,
  onSubmit: () -> Unit,
) {
  val cart = uiState.cart
  val settings = uiState.settings

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text("Récapitulatif panier", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

    if (cart.items.isEmpty()) {
      EmptyStateView(
        icon = Icons.Outlined.ShoppingBag,
        title = "Panier vide",
        message = "Sélectionnez des produits dans le catalogue.",
      )
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .height(260.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(cart.items, key = { it.lineId }) { line ->
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = MaterialTheme.shapes.small,
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = line.productName,
                  style = MaterialTheme.typography.titleSmall,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = { onRemoveLine(line.lineId) },
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Supprimer",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              if (line.selectedOptions.isNotEmpty()) {
                Text(
                  text = line.selectedOptions.joinToString(", ") { it.name },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (line.comment.isNotBlank()) {
                Text(
                  text = "Note : ${line.comment}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(
                    onClick = { onUpdateLineQty(line.lineId, line.quantity - 1) },
                    modifier = Modifier.size(34.dp),
                  ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Moins", modifier = Modifier.size(16.dp))
                  }
                  Text("${line.quantity}", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
                  IconButton(
                    onClick = { onUpdateLineQty(line.lineId, line.quantity + 1) },
                    modifier = Modifier.size(34.dp),
                  ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Plus", modifier = Modifier.size(16.dp))
                  }
                }
                MonoText(
                  text = MoneyCalculator.format(line.lineTotalMinor, settings.currencyCode, settings.currencySymbol),
                )
              }
            }
          }
        }
      }

      if (cart.targetOrderId == null) {
        OutlinedTextField(
          value = cart.notes,
          onValueChange = onUpdateNotes,
          label = { Text("Commentaire général commande") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      HorizontalDivider()

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Total général", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        MonoText(
          text = MoneyCalculator.format(cart.totalMinor, settings.currencyCode, settings.currencySymbol),
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Button(
        onClick = onSubmit,
        enabled = !uiState.isSubmitting && cart.selectedTableId != null && cart.items.isNotEmpty(),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("submit_order_btn"),
      ) {
        Icon(Icons.Outlined.Check, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (cart.targetOrderId != null) "Ajouter à la commande" else "Valider la commande",
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}
