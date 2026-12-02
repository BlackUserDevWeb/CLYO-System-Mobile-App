package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.UserEntity
import com.example.domain.finance.MoneyCalculator
import com.example.domain.model.OrderStatus
import com.example.domain.security.RolePermissions
import com.example.ui.common.DateTimeFormatters
import com.example.ui.common.EmptyStateView
import com.example.ui.common.MonoText
import com.example.ui.common.OrderStatusPill
import com.example.ui.viewmodel.OperationsUiState

@Composable
fun OrdersScreen(
  currentUser: UserEntity,
  uiState: OperationsUiState,
  onOpenOrderDetail: (Long) -> Unit,
  onOpenNewOrder: () -> Unit,
) {
  var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }
  var query by remember { mutableStateOf("") }

  val filteredOrders = remember(uiState.orders, statusFilter, query) {
    uiState.orders.filter { details ->
      val o = details.order
      (statusFilter == null || o.status == statusFilter) &&
        (query.isBlank() ||
          o.orderNumber.contains(query, ignoreCase = true) ||
          o.tableName.contains(query, ignoreCase = true) ||
          o.waiterName.contains(query, ignoreCase = true))
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text("Suivi des commandes", style = MaterialTheme.typography.titleLarge)
      if (RolePermissions.canTakeOrders(currentUser.role)) {
        Button(
          onClick = onOpenNewOrder,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
          modifier = Modifier.testTag("orders_new_btn"),
        ) {
          Icon(Icons.Outlined.AddShoppingCart, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("Prendre")
        }
      }
    }

    OutlinedTextField(
      value = query,
      onValueChange = { query = it },
      placeholder = { Text("Rechercher par numéro, table ou serveur...") },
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
          selected = statusFilter == null,
          onClick = { statusFilter = null },
          label = { Text("Toutes (${uiState.orders.size})") },
        )
      }
      items(OrderStatus.entries) { status ->
        val count = uiState.orders.count { it.order.status == status }
        FilterChip(
          selected = statusFilter == status,
          onClick = { statusFilter = if (statusFilter == status) null else status },
          label = { Text("${status.label} ($count)") },
        )
      }
    }

    if (filteredOrders.isEmpty()) {
      EmptyStateView(
        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
        title = "Aucune commande correspondante",
        message = "Les commandes créées apparaîtront ici en temps réel.",
      )
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .testTag("orders_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(filteredOrders, key = { it.order.id }) { details ->
          val o = details.order
          val itemCount = details.items.sumOf { it.quantity }
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onOpenOrderDetail(o.id) }
              .testTag("order_card_${o.id}"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                MonoText(text = o.orderNumber)
                OrderStatusPill(status = o.status)
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "${o.tableName} (${o.zoneName}) • ${o.covers} couverts • $itemCount article(s)",
                  style = MaterialTheme.typography.bodyMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Serveur : ${o.waiterName} • ${DateTimeFormatters.formatDateTime(o.createdAt)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                MonoText(
                  text = MoneyCalculator.format(o.totalMinor, uiState.settings.currencyCode, uiState.settings.currencySymbol),
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }
  }
}
