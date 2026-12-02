package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.TableRestaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.RestaurantTableEntity
import com.example.data.local.entity.UserEntity
import com.example.domain.finance.MoneyCalculator
import com.example.domain.model.BillStatus
import com.example.domain.model.OrderStatus
import com.example.domain.model.TableStatus
import com.example.domain.security.RolePermissions
import com.example.ui.common.EmptyStateView
import com.example.ui.common.MonoText
import com.example.ui.common.TableStatusPill
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusGreen
import com.example.ui.viewmodel.OperationsUiState

@Composable
fun TablesScreen(
  currentUser: UserEntity,
  uiState: OperationsUiState,
  onStartOrderForTable: (tableId: Long, defaultCovers: Int) -> Unit,
  onRequestBill: (tableId: Long) -> Unit,
  onOpenBill: (billId: Long) -> Unit,
  onOpenOrderDetail: (orderId: Long) -> Unit,
  onManageZonesAndTables: () -> Unit,
) {
  var selectedZoneId by remember { mutableStateOf<Long?>(null) }
  var selectedStatusFilter by remember { mutableStateOf<TableStatus?>(null) }
  var selectedTable by remember { mutableStateOf<RestaurantTableEntity?>(null) }

  val zoneMap = remember(uiState.zones) { uiState.zones.associateBy { it.id } }

  val filteredTables = remember(uiState.tables, selectedZoneId, selectedStatusFilter) {
    uiState.tables.filter { table ->
      (selectedZoneId == null || table.zoneId == selectedZoneId) &&
        (selectedStatusFilter == null || table.status == selectedStatusFilter)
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
      Column {
        Text("Plan de salle", style = MaterialTheme.typography.titleLarge)
        Text(
          "${uiState.tables.count { it.status == TableStatus.AVAILABLE }} disponibles sur ${uiState.tables.size}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (RolePermissions.canManageZonesAndTables(currentUser.role)) {
        OutlinedButton(
          onClick = onManageZonesAndTables,
          modifier = Modifier.testTag("manage_zones_tables_btn"),
        ) {
          Icon(Icons.Outlined.EditLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Gérer")
        }
      }
    }

    // Zone filter row
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item {
        FilterChip(
          selected = selectedZoneId == null,
          onClick = { selectedZoneId = null },
          label = { Text("Toutes zones") },
        )
      }
      items(uiState.zones, key = { it.id }) { zone ->
        FilterChip(
          selected = selectedZoneId == zone.id,
          onClick = { selectedZoneId = if (selectedZoneId == zone.id) null else zone.id },
          label = { Text(zone.name) },
        )
      }
    }

    // Status filter row
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item {
        FilterChip(
          selected = selectedStatusFilter == null,
          onClick = { selectedStatusFilter = null },
          label = { Text("Tous états") },
        )
      }
      items(TableStatus.entries) { status ->
        FilterChip(
          selected = selectedStatusFilter == status,
          onClick = { selectedStatusFilter = if (selectedStatusFilter == status) null else status },
          label = { Text(status.label) },
        )
      }
    }

    if (filteredTables.isEmpty()) {
      EmptyStateView(
        icon = Icons.Outlined.TableRestaurant,
        title = "Aucune table configurée",
        message = if (RolePermissions.canManageZonesAndTables(currentUser.role)) {
          "Créez des zones et des tables pour commencer la prise de commande."
        } else {
          "Demandez à un administrateur de configurer les zones et tables."
        },
        actionLabel = if (RolePermissions.canManageZonesAndTables(currentUser.role)) "Configurer les tables" else null,
        onAction = if (RolePermissions.canManageZonesAndTables(currentUser.role)) onManageZonesAndTables else null,
      )
    } else {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = when {
          maxWidth >= 900.dp -> 4
          maxWidth >= 600.dp -> 3
          else -> 2
        }
        LazyVerticalGrid(
          columns = GridCells.Fixed(columns),
          contentPadding = PaddingValues(16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier
            .fillMaxSize()
            .testTag("tables_grid"),
        ) {
          items(filteredTables, key = { it.id }) { table ->
            val activeBill = uiState.bills.firstOrNull {
              it.bill.tableId == table.id &&
                it.bill.status != BillStatus.PAID &&
                it.bill.status != BillStatus.CANCELLED
            }
            val borderColor = when (table.status) {
              TableStatus.AVAILABLE -> StatusGreen.copy(alpha = 0.45f)
              TableStatus.OCCUPIED -> StatusBlue.copy(alpha = 0.55f)
              TableStatus.AWAITING_PAYMENT -> StatusAmber.copy(alpha = 0.65f)
            }
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { selectedTable = table }
                .testTag("table_card_${table.id}"),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.5.dp, borderColor),
              shape = MaterialTheme.shapes.medium,
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = table.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Outlined.Group,
                      contentDescription = "Capacité",
                      modifier = Modifier.size(15.dp),
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                      text = "${table.capacity}",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Text(
                  text = zoneMap[table.zoneId]?.name ?: "Zone",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                TableStatusPill(status = table.status)

                if (activeBill != null) {
                  val due = (activeBill.bill.totalMinor - activeBill.bill.paidMinor).coerceAtLeast(0L)
                  MonoText(
                    text = MoneyCalculator.format(due, uiState.settings.currencyCode, uiState.settings.currencySymbol),
                    color = MaterialTheme.colorScheme.secondary,
                  )
                } else {
                  Text(
                    text = "Prête à accueillir",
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

  selectedTable?.let { table ->
    val activeBill = uiState.bills.firstOrNull {
      it.bill.tableId == table.id &&
        it.bill.status != BillStatus.PAID &&
        it.bill.status != BillStatus.CANCELLED
    }
    val tableOrders = uiState.orders.filter {
      it.order.tableId == table.id &&
        it.order.status != OrderStatus.CANCELLED &&
        (activeBill == null || it.order.billId == activeBill.bill.id)
    }

    AlertDialog(
      onDismissRequest = { selectedTable = null },
      title = {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("${table.name} (${zoneMap[table.zoneId]?.name ?: ""})")
          TableStatusPill(status = table.status)
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Capacité : ${table.capacity} couverts",
            style = MaterialTheme.typography.bodyMedium,
          )
          if (activeBill != null) {
            Text(
              "Addition : ${activeBill.bill.billNumber} — Reste dû : ${
                MoneyCalculator.format(
                  (activeBill.bill.totalMinor - activeBill.bill.paidMinor).coerceAtLeast(0L),
                  uiState.settings.currencyCode,
                  uiState.settings.currencySymbol,
                )
              }",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
          if (tableOrders.isNotEmpty()) {
            Text("Commandes associées :", style = MaterialTheme.typography.labelMedium)
            tableOrders.take(4).forEach { ord ->
              OutlinedButton(
                onClick = {
                  selectedTable = null
                  onOpenOrderDetail(ord.order.id)
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("${ord.order.orderNumber} • ${ord.order.status.label}")
              }
            }
          }
          if (RolePermissions.canTakeOrders(currentUser.role)) {
            Button(
              onClick = {
                selectedTable = null
                onStartOrderForTable(table.id, table.capacity.coerceAtMost(4))
              },
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("table_dialog_new_order_btn"),
            ) {
              Icon(Icons.Outlined.AddShoppingCart, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("Prendre une commande")
            }
          }
          if (activeBill != null && table.status == TableStatus.OCCUPIED && RolePermissions.canRequestBill(currentUser.role)) {
            OutlinedButton(
              onClick = {
                selectedTable = null
                onRequestBill(table.id)
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            ) {
              Text("Demander l'addition")
            }
          }
          if (activeBill != null && RolePermissions.canManageBillsAndPayments(currentUser.role)) {
            Button(
              onClick = {
                selectedTable = null
                onOpenBill(activeBill.bill.id)
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("table_dialog_open_bill_btn"),
            ) {
              Icon(Icons.Outlined.Payments, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("Gérer l'addition & Encaisser")
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { selectedTable = null }) {
          Text("Fermer")
        }
      },
    )
  }
}
