package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.finance.MoneyCalculator
import com.example.ui.common.EmptyStateView
import com.example.ui.common.KpiCard
import com.example.ui.common.MonoText
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.viewmodel.OperationsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
  uiState: OperationsUiState,
  onBack: () -> Unit,
) {
  val stats = uiState.statistics
  val settings = uiState.settings
  val maxQty = (stats.topProducts.maxOfOrNull { it.quantitySold } ?: 1).coerceAtLeast(1)
  val totalPaymentsMinor = stats.paymentMethods.sumOf { it.totalMinor }.coerceAtLeast(1L)

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Statistiques d'activité") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour")
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        KpiCard(
          title = "Chiffre d'affaires journalier",
          value = MoneyCalculator.format(stats.dailyRevenueMinor, settings.currencyCode, settings.currencySymbol),
          icon = Icons.Outlined.Payments,
          accentColor = StatusGreen,
        )
      }
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          KpiCard(
            title = "Hebdomadaire (7j)",
            value = MoneyCalculator.format(stats.weeklyRevenueMinor, settings.currencyCode, settings.currencySymbol),
            icon = Icons.Outlined.TrendingUp,
            accentColor = StatusBlue,
            modifier = Modifier.weight(1f),
          )
          KpiCard(
            title = "Mensuel",
            value = MoneyCalculator.format(stats.monthlyRevenueMinor, settings.currencyCode, settings.currencySymbol),
            icon = Icons.Outlined.BarChart,
            accentColor = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f),
          )
        }
      }
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          KpiCard(
            title = "Total commandes",
            value = "${stats.totalOrdersCount}",
            subtitle = "${stats.completedOrdersCount} servie(s)",
            icon = Icons.AutoMirrored.Outlined.ReceiptLong,
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
          KpiCard(
            title = "Commandes annulées",
            value = "${stats.cancelledOrdersCount}",
            icon = Icons.Outlined.Cancel,
            accentColor = StatusRed,
            modifier = Modifier.weight(1f),
          )
        }
      }

      item {
        Text("Produits les plus vendus", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      }

      if (stats.topProducts.isEmpty()) {
        item {
          EmptyStateView(
            icon = Icons.Outlined.BarChart,
            title = "Pas encore de ventes",
            message = "Les produits les plus commandés apparaîtront ici.",
          )
        }
      } else {
        items(stats.topProducts) { itemStat ->
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(itemStat.productName, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                MonoText(
                  text = "${itemStat.quantitySold} u. • ${
                    MoneyCalculator.format(itemStat.revenueMinor, settings.currencyCode, settings.currencySymbol)
                  }",
                )
              }
              LinearProgressIndicator(
                progress = { itemStat.quantitySold.toFloat() / maxQty.toFloat() },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp),
              )
            }
          }
        }
      }

      item {
        Text("Modes de paiement utilisés", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      }

      if (stats.paymentMethods.isEmpty()) {
        item {
          Text(
            "Aucun encaissement enregistré pour le moment.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        items(stats.paymentMethods) { pm ->
          val ratio = pm.totalMinor.toFloat() / totalPaymentsMinor.toFloat()
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("${pm.methodLabel} (${pm.count})", fontWeight = FontWeight.SemiBold)
                MonoText(
                  text = MoneyCalculator.format(pm.totalMinor, settings.currencyCode, settings.currencySymbol),
                )
              }
              LinearProgressIndicator(
                progress = { ratio.coerceIn(0f, 1f) },
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp),
              )
            }
          }
        }
      }
    }
  }
}
