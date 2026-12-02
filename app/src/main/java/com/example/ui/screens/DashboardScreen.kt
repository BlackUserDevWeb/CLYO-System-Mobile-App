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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventSeat
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.TableRestaurant
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.UserEntity
import com.example.domain.finance.MoneyCalculator
import com.example.domain.model.UserRole
import com.example.domain.security.RolePermissions
import com.example.ui.common.DateTimeFormatters
import com.example.ui.common.EmptyStateView
import com.example.ui.common.KpiCard
import com.example.ui.common.MonoText
import com.example.ui.common.OrderStatusPill
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.viewmodel.OperationsUiState

@Composable
fun DashboardScreen(
  currentUser: UserEntity,
  uiState: OperationsUiState,
  isDemoActive: Boolean,
  onOpenNewOrder: () -> Unit,
  onOpenTables: () -> Unit,
  onOpenBills: () -> Unit,
  onOpenOrderDetail: (Long) -> Unit,
  onOpenStocks: () -> Unit,
  onOpenStats: () -> Unit,
) {
  val dash = uiState.dashboard
  val settings = uiState.settings

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("dashboard_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Surface(
        color = MaterialTheme.colorScheme.primary,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = settings.restaurantName,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Surface(
              color = MaterialTheme.colorScheme.secondary,
              shape = MaterialTheme.shapes.small,
            ) {
              Text(
                text = currentUser.role.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
          Text(
            text = "Session : ${currentUser.fullName}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
          )
          if (isDemoActive) {
            Text(
              text = "Mode démonstration actif (données supprimables dans Paramètres)",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
            )
          }
        }
      }
    }

    // Quick Role Actions
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (RolePermissions.canTakeOrders(currentUser.role)) {
          Button(
            onClick = onOpenNewOrder,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("dashboard_new_order_btn"),
          ) {
            Icon(Icons.Outlined.AddShoppingCart, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Nouvelle commande", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
        if (RolePermissions.canManageBillsAndPayments(currentUser.role)) {
          Button(
            onClick = onOpenBills,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("dashboard_bills_btn"),
          ) {
            Icon(Icons.Outlined.Payments, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Additions & Caisse", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
        if (currentUser.role == UserRole.WAITER) {
          OutlinedButton(
            onClick = onOpenTables,
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
          ) {
            Icon(Icons.Outlined.TableRestaurant, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Plan des tables", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }

    // KPI Grid Row 1
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        KpiCard(
          title = "Tables occupées",
          value = "${dash.occupiedTablesCount + dash.awaitingPaymentTablesCount}",
          subtitle = "${dash.awaitingPaymentTablesCount} en attente paiement",
          icon = Icons.Outlined.TableRestaurant,
          accentColor = StatusBlue,
          modifier = Modifier.weight(1f),
        )
        KpiCard(
          title = "Tables disponibles",
          value = "${dash.availableTablesCount}",
          subtitle = "${uiState.tables.size} tables au total",
          icon = Icons.Outlined.EventSeat,
          accentColor = StatusGreen,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // KPI Grid Row 2
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        KpiCard(
          title = "Commandes en cours",
          value = "${dash.activeOrdersCount}",
          subtitle = "En attente / préparation / prêtes",
          icon = Icons.Outlined.Restaurant,
          accentColor = StatusAmber,
          modifier = Modifier.weight(1f),
        )
        KpiCard(
          title = "Commandes prêtes",
          value = "${dash.readyOrdersCount}",
          subtitle = "À servir en salle",
          icon = Icons.Outlined.CheckCircle,
          accentColor = StatusGreen,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Revenue KPI (Admin & Cashier, or summary)
    if (currentUser.role == UserRole.ADMIN || currentUser.role == UserRole.CASHIER) {
      item {
        KpiCard(
          title = "Chiffre d'affaires du jour",
          value = MoneyCalculator.format(dash.todayRevenueMinor, settings.currencyCode, settings.currencySymbol),
          subtitle = "Encaissements validés aujourd'hui",
          icon = Icons.Outlined.Payments,
          accentColor = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }

    // Low stock alert for Admin
    if (RolePermissions.canManageStocks(currentUser.role) && dash.lowStockCount > 0) {
      item {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenStocks),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
          border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.35f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.WarningAmber,
              contentDescription = "Alerte stock",
              tint = StatusRed,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${dash.lowStockCount} produit(s) en stock faible ou épuisé",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
              Text(
                text = "Appuyez pour ajuster les stocks",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
              )
            }
            Icon(
              imageVector = Icons.Outlined.Inventory2,
              contentDescription = null,
              tint = StatusRed,
            )
          }
        }
      }
    }

    if (RolePermissions.canViewStatistics(currentUser.role)) {
      item {
        OutlinedButton(
          onClick = onOpenStats,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        ) {
          Icon(Icons.Outlined.BarChart, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Consulter les statistiques détaillées")
        }
      }
    }

    // Recent Orders
    item {
      Text(
        text = "Dernières commandes",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
      )
    }

    if (dash.recentOrders.isEmpty()) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          EmptyStateView(
            icon = Icons.AutoMirrored.Outlined.ReceiptLong,
            title = "Aucune commande enregistrée",
            message = "Sélectionnez une table pour enregistrer votre première commande.",
          )
        }
      }
    } else {
      items(dash.recentOrders, key = { it.order.id }) { details ->
        val order = details.order
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenOrderDetail(order.id) }
            .testTag("recent_order_${order.id}"),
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
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                MonoText(text = order.orderNumber)
                OrderStatusPill(status = order.status)
              }
              Text(
                text = "${order.tableName} • ${order.covers} couverts • ${order.waiterName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
              MonoText(
                text = MoneyCalculator.format(order.totalMinor, settings.currencyCode, settings.currencySymbol),
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = DateTimeFormatters.formatTime(order.createdAt),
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
