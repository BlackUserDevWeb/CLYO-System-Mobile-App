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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.domain.finance.MoneyCalculator
import com.example.domain.model.BillStatus
import com.example.ui.common.BillStatusPill
import com.example.ui.common.DateTimeFormatters
import com.example.ui.common.EmptyStateView
import com.example.ui.common.MonoText
import com.example.ui.viewmodel.OperationsUiState

private enum class BillFilter(val label: String) {
  OPEN("En cours"),
  PAID("Réglées"),
  ALL("Toutes"),
}

@Composable
fun BillsScreen(
  uiState: OperationsUiState,
  onOpenBill: (Long) -> Unit,
) {
  var filter by remember { mutableStateOf(BillFilter.OPEN) }
  val settings = uiState.settings

  val filteredBills = remember(uiState.bills, filter) {
    uiState.bills.filter { bwp ->
      when (filter) {
        BillFilter.OPEN -> bwp.bill.status == BillStatus.OPEN ||
          bwp.bill.status == BillStatus.AWAITING_PAYMENT ||
          bwp.bill.status == BillStatus.PARTIALLY_PAID
        BillFilter.PAID -> bwp.bill.status == BillStatus.PAID
        BillFilter.ALL -> bwp.bill.status != BillStatus.CANCELLED
      }
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
      Text("Gestion des additions", style = MaterialTheme.typography.titleLarge)
      Text(
        "Encaissements, divisions et paiements multiples par table",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(BillFilter.entries) { f ->
        FilterChip(
          selected = filter == f,
          onClick = { filter = f },
          label = { Text(f.label) },
        )
      }
    }

    if (filteredBills.isEmpty()) {
      EmptyStateView(
        icon = Icons.Outlined.Payments,
        title = "Aucune addition",
        message = "Les additions s'ouvrent automatiquement lors de la prise de commande sur une table.",
      )
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .testTag("bills_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(filteredBills, key = { it.bill.id }) { bwp ->
          val bill = bwp.bill
          val remaining = (bill.totalMinor - bill.paidMinor).coerceAtLeast(0L)
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onOpenBill(bill.id) }
              .testTag("bill_card_${bill.id}"),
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                  MonoText(text = bill.billNumber)
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = bill.tableName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
                BillStatusPill(status = bill.status)
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Total : ${MoneyCalculator.format(bill.totalMinor, settings.currencyCode, settings.currencySymbol)}",
                  style = MaterialTheme.typography.bodyMedium,
                )
                MonoText(
                  text = if (remaining > 0L) {
                    "Reste : ${MoneyCalculator.format(remaining, settings.currencyCode, settings.currencySymbol)}"
                  } else {
                    "Soldée"
                  },
                  color = if (remaining > 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                )
              }

              Text(
                text = "Ouverte le ${DateTimeFormatters.formatDateTime(bill.createdAt)} • ${bwp.payments.size} paiement(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}
