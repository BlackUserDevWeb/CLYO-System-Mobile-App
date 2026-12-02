package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.UserEntity
import com.example.domain.finance.MoneyCalculator
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethodType
import com.example.ui.common.DateTimeFormatters
import com.example.ui.common.EmptyStateView
import com.example.ui.common.MonoText
import com.example.ui.common.OrderStatusPill
import com.example.ui.viewmodel.OperationsUiState
import java.time.LocalDate

private enum class DateFilterOption(val label: String) {
  ALL("Toutes dates"),
  TODAY("Aujourd'hui"),
  LAST_7_DAYS("7 derniers jours"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
  uiState: OperationsUiState,
  users: List<UserEntity>,
  onOpenOrderDetail: (Long) -> Unit,
  onOpenBill: (Long) -> Unit,
  onBack: () -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Terminées, 1 = Annulées, 2 = Paiements
  var searchQuery by remember { mutableStateOf("") }
  var dateFilter by remember { mutableStateOf(DateFilterOption.ALL) }
  var selectedUserId by remember { mutableStateOf<Long?>(null) }
  var selectedMethod by remember { mutableStateOf<PaymentMethodType?>(null) }

  val settings = uiState.settings
  val today = remember { LocalDate.now() }

  fun matchesDate(epochMillis: Long): Boolean {
    val d = DateTimeFormatters.toLocalDate(epochMillis)
    return when (dateFilter) {
      DateFilterOption.ALL -> true
      DateFilterOption.TODAY -> d == today
      DateFilterOption.LAST_7_DAYS -> !d.isBefore(today.minusDays(6)) && !d.isAfter(today)
    }
  }

  val completedOrders = remember(uiState.orders, searchQuery, dateFilter, selectedUserId) {
    uiState.orders.filter { details ->
      val o = details.order
      o.status == OrderStatus.SERVED &&
        matchesDate(o.createdAt) &&
        (selectedUserId == null || o.waiterId == selectedUserId) &&
        (searchQuery.isBlank() || o.orderNumber.contains(searchQuery, ignoreCase = true) ||
          o.tableName.contains(searchQuery, ignoreCase = true))
    }
  }

  val cancelledOrders = remember(uiState.orders, searchQuery, dateFilter, selectedUserId) {
    uiState.orders.filter { details ->
      val o = details.order
      o.status == OrderStatus.CANCELLED &&
        matchesDate(o.createdAt) &&
        (selectedUserId == null || o.waiterId == selectedUserId) &&
        (searchQuery.isBlank() || o.orderNumber.contains(searchQuery, ignoreCase = true) ||
          o.tableName.contains(searchQuery, ignoreCase = true))
    }
  }

  val filteredPayments = remember(uiState.payments, searchQuery, dateFilter, selectedUserId, selectedMethod) {
    uiState.payments.filter { p ->
      matchesDate(p.createdAt) &&
        (selectedUserId == null || p.cashierId == selectedUserId) &&
        (selectedMethod == null || p.method == selectedMethod) &&
        (searchQuery.isBlank() ||
          p.transactionNumber.contains(searchQuery, ignoreCase = true) ||
          p.billNumber.contains(searchQuery, ignoreCase = true) ||
          p.orderNumbersSummary.contains(searchQuery, ignoreCase = true))
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Historique & Transactions") },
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
        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Terminées (${completedOrders.size})") })
        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Annulées (${cancelledOrders.size})") })
        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Paiements (${filteredPayments.size})") })
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Rechercher par N° commande, addition ou transaction...") },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp),
      )

      // Date Filter
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(DateFilterOption.entries) { opt ->
          FilterChip(
            selected = dateFilter == opt,
            onClick = { dateFilter = opt },
            label = { Text(opt.label) },
          )
        }
        items(users, key = { it.id }) { u ->
          FilterChip(
            selected = selectedUserId == u.id,
            onClick = { selectedUserId = if (selectedUserId == u.id) null else u.id },
            label = { Text(u.fullName) },
          )
        }
      }

      if (selectedTab == 2) {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          item {
            FilterChip(
              selected = selectedMethod == null,
              onClick = { selectedMethod = null },
              label = { Text("Tous modes") },
            )
          }
          items(PaymentMethodType.entries) { m ->
            val label = if (m == PaymentMethodType.OTHER) settings.otherPaymentMethodLabel else m.label
            FilterChip(
              selected = selectedMethod == m,
              onClick = { selectedMethod = if (selectedMethod == m) null else m },
              label = { Text(label) },
            )
          }
        }
      }

      when (selectedTab) {
        0, 1 -> {
          val list = if (selectedTab == 0) completedOrders else cancelledOrders
          if (list.isEmpty()) {
            EmptyStateView(
              icon = Icons.Outlined.History,
              title = "Aucun élément",
              message = "Aucune commande ne correspond aux filtres sélectionnés.",
            )
          } else {
            LazyColumn(
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(list, key = { it.order.id }) { details ->
                val o = details.order
                Card(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenOrderDetail(o.id) },
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      MonoText(text = o.orderNumber)
                      OrderStatusPill(status = o.status)
                    }
                    Text("${o.tableName} • Serveur : ${o.waiterName}")
                    if (!o.cancellationReason.isNullOrBlank()) {
                      Text(
                        "Motif : ${o.cancellationReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                      )
                    }
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        DateTimeFormatters.formatDateTime(o.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      MonoText(
                        text = MoneyCalculator.format(o.totalMinor, settings.currencyCode, settings.currencySymbol),
                      )
                    }
                  }
                }
              }
            }
          }
        }

        else -> {
          if (filteredPayments.isEmpty()) {
            EmptyStateView(
              icon = Icons.Outlined.History,
              title = "Aucune transaction",
              message = "Aucun paiement enregistré ne correspond aux filtres sélectionnés.",
            )
          } else {
            LazyColumn(
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(filteredPayments, key = { it.id }) { pay ->
                Card(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenBill(pay.billId) },
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                      MonoText(text = pay.transactionNumber)
                      Text("${pay.billNumber} • ${pay.tableName} • ${pay.methodLabel}")
                      if (pay.orderNumbersSummary.isNotBlank()) {
                        Text(
                          "Commandes : ${pay.orderNumbersSummary}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Text(
                        "${pay.cashierName} • ${DateTimeFormatters.formatDateTime(pay.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    MonoText(
                      text = MoneyCalculator.format(pay.amountMinor, settings.currencyCode, settings.currencySymbol),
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
  }
}
