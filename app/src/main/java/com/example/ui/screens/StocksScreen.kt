package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ProductEntity
import com.example.domain.model.StockMovementType
import com.example.ui.common.DateTimeFormatters
import com.example.ui.common.EmptyStateView
import com.example.ui.common.MonoText
import com.example.ui.common.StatusPill
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.viewmodel.ManagementUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StocksScreen(
  uiState: ManagementUiState,
  onAdjustStock: (productId: Long, type: StockMovementType, value: Int, isAbsolute: Boolean, reason: String) -> Unit,
  onBack: () -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) } // 0 = État des stocks, 1 = Mouvements
  var adjustingProduct by remember { mutableStateOf<ProductEntity?>(null) }

  val trackedProducts = remember(uiState.products) {
    uiState.products.map { it.product }.filter { it.trackStock }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Gestion des stocks") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour")
          }
        },
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      TabRow(selectedTabIndex = selectedTab) {
        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Niveaux (${trackedProducts.size})") })
        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Mouvements (${uiState.stockMovements.size})") })
      }

      if (selectedTab == 0) {
        if (trackedProducts.isEmpty()) {
          EmptyStateView(
            icon = Icons.Outlined.Inventory2,
            title = "Aucun stock suivi",
            message = "Activez le suivi de stock sur vos produits dans le catalogue.",
          )
        } else {
          LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(trackedProducts, key = { it.id }) { prod ->
              val isOut = prod.stockQuantity <= 0
              val isLow = prod.stockQuantity <= prod.lowStockThreshold
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                      "Initial : ${prod.initialStock} • Seuil alerte : ${prod.lowStockThreshold}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    StatusPill(
                      text = when {
                        isOut -> "Rupture (${prod.stockQuantity})"
                        isLow -> "Stock faible (${prod.stockQuantity})"
                        else -> "Disponible (${prod.stockQuantity})"
                      },
                      foreground = when {
                        isOut -> StatusRed
                        isLow -> StatusAmber
                        else -> StatusGreen
                      },
                      background = when {
                        isOut -> StatusRedBg
                        isLow -> StatusAmberBg
                        else -> StatusGreenBg
                      },
                    )
                  }
                  OutlinedButton(onClick = { adjustingProduct = prod }) {
                    Icon(Icons.Outlined.Edit, contentDescription = null)
                    Text(" Ajuster")
                  }
                }
              }
            }
          }
        }
      } else {
        if (uiState.stockMovements.isEmpty()) {
          EmptyStateView(
            icon = Icons.Outlined.Inventory2,
            title = "Aucun mouvement enregistré",
            message = "Les entrées, sorties et ajustements de stock apparaîtront ici.",
          )
        } else {
          LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(uiState.stockMovements, key = { it.id }) { mv ->
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(mv.productName, fontWeight = FontWeight.SemiBold)
                    Text("${mv.movementType.label} • ${mv.reason}", style = MaterialTheme.typography.bodySmall)
                    Text(
                      "${mv.userName} • ${DateTimeFormatters.formatDateTime(mv.createdAt)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    val deltaStr = if (mv.quantityDelta >= 0) "+${mv.quantityDelta}" else "${mv.quantityDelta}"
                    MonoText(
                      text = deltaStr,
                      color = if (mv.quantityDelta >= 0) StatusGreen else StatusRed,
                    )
                    Text(
                      "${mv.previousStock} -> ${mv.newStock}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  adjustingProduct?.let { prod ->
    StockAdjustmentDialog(
      product = prod,
      onConfirm = { type, value, isAbs, reason ->
        onAdjustStock(prod.id, type, value, isAbs, reason)
        adjustingProduct = null
      },
      onDismiss = { adjustingProduct = null },
    )
  }
}

@Composable
private fun StockAdjustmentDialog(
  product: ProductEntity,
  onConfirm: (StockMovementType, Int, Boolean, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var mode by remember { mutableStateOf(StockMovementType.RESTOCK) }
  var quantityText by remember { mutableStateOf("") }
  var reason by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Stock : ${product.name}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Stock disponible actuel : ${product.stockQuantity}")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(
            selected = mode == StockMovementType.RESTOCK,
            onClick = { mode = StockMovementType.RESTOCK },
            label = { Text("Entrée (+)") },
          )
          FilterChip(
            selected = mode == StockMovementType.ADJUSTMENT,
            onClick = { mode = StockMovementType.ADJUSTMENT },
            label = { Text("Définir exact") },
          )
          FilterChip(
            selected = mode == StockMovementType.INITIAL,
            onClick = { mode = StockMovementType.INITIAL },
            label = { Text("Stock initial") },
          )
        }
        OutlinedTextField(
          value = quantityText,
          onValueChange = { quantityText = it },
          label = { Text(if (mode == StockMovementType.RESTOCK) "Quantité à ajouter" else "Nouvelle quantité") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = reason,
          onValueChange = { reason = it },
          label = { Text("Motif (ex: Livraison fournisseur, Inventaire)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      val qty = quantityText.trim().toIntOrNull()
      Button(
        onClick = {
          if (qty != null) {
            onConfirm(mode, qty, mode != StockMovementType.RESTOCK, reason)
          }
        },
        enabled = qty != null && qty >= 0,
      ) {
        Text("Valider")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Annuler") }
    },
  )
}
