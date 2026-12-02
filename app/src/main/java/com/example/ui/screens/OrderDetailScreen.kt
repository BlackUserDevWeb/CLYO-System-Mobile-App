package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.OrderWithDetails
import com.example.data.local.entity.UserEntity
import com.example.domain.finance.MoneyCalculator
import com.example.domain.model.BillStatus
import com.example.domain.model.OrderStatus
import com.example.domain.model.RestaurantSettings
import com.example.domain.model.SelectedProductOption
import com.example.domain.security.RolePermissions
import com.example.ui.common.DateTimeFormatters
import com.example.ui.common.MonoText
import com.example.ui.common.OrderStatusPill
import kotlinx.serialization.json.Json

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OrderDetailScreen(
  currentUser: UserEntity,
  orderDetails: OrderWithDetails?,
  billStatus: BillStatus?,
  settings: RestaurantSettings,
  onUpdateStatus: (OrderStatus) -> Unit,
  onAddItems: (OrderWithDetails) -> Unit,
  onCancelOrder: (String) -> Unit,
  onOpenBill: (Long) -> Unit,
  onRequestBill: (Long) -> Unit,
  onBack: () -> Unit,
) {
  var showCancelDialog by remember { mutableStateOf(false) }
  var cancelReason by remember { mutableStateOf("") }
  val json = remember { Json { ignoreUnknownKeys = true } }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(orderDetails?.order?.orderNumber ?: "Détail commande") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour")
          }
        },
      )
    },
  ) { innerPadding ->
    if (orderDetails == null) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .padding(24.dp),
      ) {
        Text("Commande introuvable.")
      }
      return@Scaffold
    }

    val order = orderDetails.order
    val canModify = RolePermissions.canModifyOrders(currentUser.role) &&
      order.status != OrderStatus.CANCELLED &&
      billStatus != BillStatus.PAID

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Header Summary Card
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              MonoText(text = order.orderNumber)
              OrderStatusPill(status = order.status)
            }
            Text("Table : ${order.tableName} (${order.zoneName}) • ${order.covers} couverts")
            Text(
              "Serveur : ${order.waiterName}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              "Créée le : ${DateTimeFormatters.formatDateTime(order.createdAt)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (order.notes.isNotBlank()) {
              Text(
                "Note commande : ${order.notes}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
              )
            }
            if (!order.cancellationReason.isNullOrBlank()) {
              Text(
                "Motif d'annulation : ${order.cancellationReason}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }

      // Status transitions & Actions
      if (order.status != OrderStatus.CANCELLED) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (RolePermissions.canUpdateOrderStatus(currentUser.role)) {
              Text("Changer le statut", style = MaterialTheme.typography.titleSmall)
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf(
                  OrderStatus.PENDING,
                  OrderStatus.IN_PREPARATION,
                  OrderStatus.READY,
                  OrderStatus.SERVED,
                ).forEach { target ->
                  val isCurrent = order.status == target
                  OutlinedButton(
                    onClick = { onUpdateStatus(target) },
                    enabled = !isCurrent,
                    modifier = Modifier.testTag("order_status_btn_${target.name}"),
                  ) {
                    Text(target.label)
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (canModify) {
                Button(
                  onClick = { onAddItems(orderDetails) },
                  colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("order_add_items_btn"),
                ) {
                  Icon(Icons.Outlined.Add, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("Ajouter articles")
                }
              }
              if (order.billId != null && RolePermissions.canManageBillsAndPayments(currentUser.role)) {
                Button(
                  onClick = { onOpenBill(order.billId) },
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("order_open_bill_btn"),
                ) {
                  Icon(Icons.Outlined.Payments, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("Addition")
                }
              } else if (billStatus == BillStatus.OPEN && RolePermissions.canRequestBill(currentUser.role)) {
                OutlinedButton(
                  onClick = { onRequestBill(order.tableId) },
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                ) {
                  Text("Demander addition")
                }
              }
            }

            if (RolePermissions.canCancelOrders(currentUser.role) && billStatus != BillStatus.PAID) {
              OutlinedButton(
                onClick = { showCancelDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("order_cancel_btn"),
              ) {
                Icon(Icons.Outlined.Cancel, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Annuler la commande")
              }
            }
          }
        }
      }

      // Items List
      item {
        Text("Articles commandés", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      }

      items(orderDetails.items, key = { it.id }) { item ->
        val options = remember(item.selectedOptionsJson) {
          try {
            json.decodeFromString<List<SelectedProductOption>>(item.selectedOptionsJson)
          } catch (_: Exception) {
            emptyList()
          }
        }
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "${item.quantity} x ${item.productName}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              if (options.isNotEmpty()) {
                Text(
                  text = options.joinToString(", ") { it.name },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (item.comment.isNotBlank()) {
                Text(
                  text = "Note : ${item.comment}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            }
            MonoText(
              text = MoneyCalculator.format(item.lineTotalMinor, settings.currencyCode, settings.currencySymbol),
            )
          }
        }
      }

      item {
        HorizontalDivider()
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Total commande", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          MonoText(
            text = MoneyCalculator.format(order.totalMinor, settings.currencyCode, settings.currencySymbol),
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      // Modification Audit History
      item {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Outlined.History, contentDescription = null)
          Text("Historique des modifications", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
      }

      items(orderDetails.history.sortedByDescending { it.createdAt }, key = { it.id }) { hist ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(hist.action, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              Text(
                DateTimeFormatters.formatDateTime(hist.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(hist.details, style = MaterialTheme.typography.bodySmall)
            Text(
              "Par : ${hist.performedByUserName}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }

  if (showCancelDialog) {
    AlertDialog(
      onDismissRequest = { showCancelDialog = false },
      title = { Text("Annuler la commande") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Veuillez indiquer le motif d'annulation (obligatoire) :")
          OutlinedTextField(
            value = cancelReason,
            onValueChange = { cancelReason = it },
            label = { Text("Motif d'annulation") },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("cancel_reason_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onCancelOrder(cancelReason)
            showCancelDialog = false
          },
          enabled = cancelReason.trim().length >= 3,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_cancel_order_btn"),
        ) {
          Text("Confirmer l'annulation")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCancelDialog = false }) {
          Text("Fermer")
        }
      },
    )
  }
}
