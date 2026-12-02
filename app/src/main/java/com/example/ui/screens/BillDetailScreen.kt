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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Discount
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.BillWithPayments
import com.example.data.local.entity.OrderWithDetails
import com.example.data.local.entity.UserEntity
import com.example.domain.finance.MoneyCalculator
import com.example.domain.model.BillStatus
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethodType
import com.example.domain.model.RestaurantSettings
import com.example.domain.security.RolePermissions
import com.example.ui.common.BillStatusPill
import com.example.ui.common.DateTimeFormatters
import com.example.ui.common.MonoText
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BillDetailScreen(
  currentUser: UserEntity,
  billWithPayments: BillWithPayments?,
  linkedOrders: List<OrderWithDetails>,
  settings: RestaurantSettings,
  onApplyDiscount: (discountMinor: Long, label: String) -> Unit,
  onUpdateSplitCount: (Int) -> Unit,
  onRecordPayment: (amountMinor: Long, method: PaymentMethodType, refNote: String, idempotencyKey: String) -> Unit,
  onBack: () -> Unit,
) {
  var showDiscountDialog by remember { mutableStateOf(false) }
  var showPaymentDialog by remember { mutableStateOf(false) }
  var prefillPaymentMinor by remember { mutableStateOf<Long?>(null) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(billWithPayments?.bill?.billNumber ?: "Addition") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour")
          }
        },
      )
    },
  ) { innerPadding ->
    if (billWithPayments == null) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .padding(24.dp),
      ) {
        Text("Addition introuvable.")
      }
      return@Scaffold
    }

    val bill = billWithPayments.bill
    val activeOrders = linkedOrders.filter { it.order.status != OrderStatus.CANCELLED }
    val allItems = activeOrders.flatMap { it.items }
    val remaining = (bill.totalMinor - bill.paidMinor).coerceAtLeast(0L)
    val canPay = RolePermissions.canManageBillsAndPayments(currentUser.role) &&
      bill.status != BillStatus.PAID &&
      bill.status != BillStatus.CANCELLED &&
      remaining > 0L
    val splitShares = MoneyCalculator.calculateSplitShares(remaining, bill.splitCount, settings.currencyCode)

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Establishment & Bill Header
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              BillStatusPill(status = bill.status)
            }
            if (settings.address.isNotBlank()) {
              Text(settings.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (settings.phone.isNotBlank()) {
              Text("Tél : ${settings.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (settings.receiptHeaderInfo.isNotBlank()) {
              Text(settings.receiptHeaderInfo, style = MaterialTheme.typography.bodySmall)
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              MonoText(text = bill.billNumber)
              Text("Table ${bill.tableName}", fontWeight = FontWeight.SemiBold)
            }
            Text(
              "Commandes : ${activeOrders.joinToString(", ") { it.order.orderNumber }}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (bill.status == BillStatus.PAID) {
        item {
          Surface(
            color = StatusGreenBg,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, StatusGreen.copy(alpha = 0.35f)),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = StatusGreen)
              Text(
                "Addition intégralement réglée. La table ${bill.tableName} a été automatiquement libérée.",
                style = MaterialTheme.typography.bodyMedium,
                color = StatusGreen,
              )
            }
          }
        }
      }

      // Itemized Lines
      item {
        Text("Détail des articles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      }

      items(allItems, key = { it.id }) { line ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "${line.quantity} x ${line.productName}",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          MonoText(
            text = MoneyCalculator.format(line.lineTotalMinor, settings.currencyCode, settings.currencySymbol),
          )
        }
      }

      // Totals Breakdown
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
            SummaryRow("Sous-total", MoneyCalculator.format(bill.subtotalMinor, settings.currencyCode, settings.currencySymbol))
            if (bill.discountMinor > 0L) {
              val label = if (bill.discountLabel.isNotBlank()) "Réduction (${bill.discountLabel})" else "Réduction"
              SummaryRow(
                label,
                "-${MoneyCalculator.format(bill.discountMinor, settings.currencyCode, settings.currencySymbol)}",
              )
            }
            if (bill.taxMinor > 0L || bill.taxRateBps > 0) {
              val pct = bill.taxRateBps / 100.0
              SummaryRow(
                "TVA ($pct%)",
                MoneyCalculator.format(bill.taxMinor, settings.currencyCode, settings.currencySymbol),
              )
            }
            HorizontalDivider()
            SummaryRow(
              "Total TTC",
              MoneyCalculator.format(bill.totalMinor, settings.currencyCode, settings.currencySymbol),
              bold = true,
            )
            SummaryRow(
              "Déjà encaissé",
              MoneyCalculator.format(bill.paidMinor, settings.currencyCode, settings.currencySymbol),
            )
            SummaryRow(
              "Reste à payer",
              MoneyCalculator.format(remaining, settings.currencyCode, settings.currencySymbol),
              bold = true,
              highlight = remaining > 0L,
            )
          }
        }
      }

      // Discount & Split Controls
      if (canPay) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = { showDiscountDialog = true },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("bill_discount_btn"),
              ) {
                Icon(Icons.Outlined.Discount, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Réduction")
              }
              Button(
                onClick = {
                  prefillPaymentMinor = remaining
                  showPaymentDialog = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("bill_pay_full_btn"),
              ) {
                Icon(Icons.Outlined.Payments, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Encaisser")
              }
            }

            // Split Addition Card
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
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
                  Text("Diviser le solde restant", style = MaterialTheme.typography.titleSmall)
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                      onClick = { if (bill.splitCount > 1) onUpdateSplitCount(bill.splitCount - 1) },
                      modifier = Modifier.testTag("split_minus_btn"),
                    ) {
                      Icon(Icons.Outlined.Remove, contentDescription = "Moins de parts")
                    }
                    Text("${bill.splitCount} part(s)", fontWeight = FontWeight.Bold)
                    IconButton(
                      onClick = { if (bill.splitCount < 20) onUpdateSplitCount(bill.splitCount + 1) },
                      modifier = Modifier.testTag("split_plus_btn"),
                    ) {
                      Icon(Icons.Outlined.Add, contentDescription = "Plus de parts")
                    }
                  }
                }
                if (bill.splitCount > 1 && splitShares.isNotEmpty()) {
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    splitShares.forEachIndexed { idx, shareMinor ->
                      OutlinedButton(
                        onClick = {
                          prefillPaymentMinor = shareMinor
                          showPaymentDialog = true
                        },
                        modifier = Modifier.testTag("pay_split_share_$idx"),
                      ) {
                        Text(
                          "Part ${idx + 1} : ${
                            MoneyCalculator.format(shareMinor, settings.currencyCode, settings.currencySymbol)
                          }"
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

      // Payments Recorded on this Bill
      item {
        Text(
          "Paiements enregistrés (${billWithPayments.payments.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
      }

      if (billWithPayments.payments.isEmpty()) {
        item {
          Text(
            "Aucun paiement enregistré pour cette addition.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        items(billWithPayments.payments.sortedByDescending { it.createdAt }, key = { it.id }) { pay ->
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
              Column(modifier = Modifier.weight(1f)) {
                MonoText(text = pay.transactionNumber)
                Text(
                  "${pay.methodLabel} • ${pay.cashierName}",
                  style = MaterialTheme.typography.bodySmall,
                )
                if (pay.referenceNote.isNotBlank()) {
                  Text(
                    "Réf : ${pay.referenceNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  DateTimeFormatters.formatDateTime(pay.createdAt),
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

      if (settings.receiptFooterInfo.isNotBlank()) {
        item {
          Text(
            text = settings.receiptFooterInfo,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }

  if (showDiscountDialog && billWithPayments != null) {
    DiscountDialog(
      subtotalMinor = billWithPayments.bill.subtotalMinor,
      currencyCode = settings.currencyCode,
      currencySymbol = settings.currencySymbol,
      onApply = { minor, label ->
        onApplyDiscount(minor, label)
        showDiscountDialog = false
      },
      onDismiss = { showDiscountDialog = false },
    )
  }

  if (showPaymentDialog && billWithPayments != null) {
    val bill = billWithPayments.bill
    val remaining = (bill.totalMinor - bill.paidMinor).coerceAtLeast(0L)
    RecordPaymentDialog(
      remainingMinor = remaining,
      defaultAmountMinor = prefillPaymentMinor ?: remaining,
      settings = settings,
      onConfirm = { amountMinor, method, refNote, key ->
        onRecordPayment(amountMinor, method, refNote, key)
        showPaymentDialog = false
      },
      onDismiss = { showPaymentDialog = false },
    )
  }
}

@Composable
private fun SummaryRow(
  label: String,
  value: String,
  bold: Boolean = false,
  highlight: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    )
    MonoText(
      text = value,
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
      color = if (highlight) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun DiscountDialog(
  subtotalMinor: Long,
  currencyCode: String,
  currencySymbol: String,
  onApply: (Long, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var isPercent by remember { mutableStateOf(true) }
  var input by remember { mutableStateOf("") }
  var label by remember { mutableStateOf("") }

  val computedMinor = remember(input, isPercent, subtotalMinor) {
    if (isPercent) {
      val pct = input.trim().toIntOrNull() ?: 0
      MoneyCalculator.calculatePercentDiscountMinor(subtotalMinor, pct, currencyCode)
    } else {
      MoneyCalculator.parseMajorToMinor(input, currencyCode) ?: 0L
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Appliquer une réduction") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = isPercent, onClick = { isPercent = true }, label = { Text("Pourcentage (%)") })
          FilterChip(selected = !isPercent, onClick = { isPercent = false }, label = { Text("Montant fixe") })
        }
        OutlinedTextField(
          value = input,
          onValueChange = { input = it },
          label = { Text(if (isPercent) "Taux (%)" else "Montant ($currencySymbol)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("discount_value_input"),
        )
        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text("Libellé (ex: Geste commercial)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        MonoText(
          text = "Réduction calculée : ${MoneyCalculator.format(computedMinor, currencyCode, currencySymbol)}",
          color = MaterialTheme.colorScheme.secondary,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onApply(computedMinor, label.ifBlank { if (isPercent) "${input.trim()}%" else "Remise" }) },
        modifier = Modifier.testTag("confirm_discount_btn"),
      ) {
        Text("Appliquer")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Annuler") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordPaymentDialog(
  remainingMinor: Long,
  defaultAmountMinor: Long,
  settings: RestaurantSettings,
  onConfirm: (Long, PaymentMethodType, String, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedMethod by remember { mutableStateOf(PaymentMethodType.CASH) }
  var amountText by remember {
    mutableStateOf(MoneyCalculator.minorToEditableString(defaultAmountMinor, settings.currencyCode))
  }
  var referenceNote by remember { mutableStateOf("") }
  val idempotencyKey = remember { UUID.randomUUID().toString() }

  val parsedMinor = MoneyCalculator.parseMajorToMinor(amountText, settings.currencyCode)
  val isValidAmount = parsedMinor != null && parsedMinor > 0L && parsedMinor <= remainingMinor

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Enregistrer un paiement") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          "Solde restant dû : ${MoneyCalculator.format(remainingMinor, settings.currencyCode, settings.currencySymbol)}",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text("Mode de paiement", style = MaterialTheme.typography.labelMedium)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PaymentMethodType.entries.forEach { method ->
            val label = if (method == PaymentMethodType.OTHER) {
              settings.otherPaymentMethodLabel.ifBlank { method.label }
            } else method.label
            FilterChip(
              selected = selectedMethod == method,
              onClick = { selectedMethod = method },
              label = { Text(label) },
              modifier = Modifier.testTag("payment_method_${method.name}"),
            )
          }
        }
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it },
          label = { Text("Montant à encaisser (${settings.currencySymbol})") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          isError = amountText.isNotBlank() && !isValidAmount,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_amount_input"),
        )
        OutlinedTextField(
          value = referenceNote,
          onValueChange = { referenceNote = it },
          label = { Text("Référence manuelle facultative (ex: ID reçu)") },
          supportingText = { Text("Saisie manuelle sans données bancaires sensibles.") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (parsedMinor != null && isValidAmount) {
            onConfirm(parsedMinor, selectedMethod, referenceNote, idempotencyKey)
          }
        },
        enabled = isValidAmount,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
        modifier = Modifier.testTag("confirm_payment_btn"),
      ) {
        Text("Valider l'encaissement")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Annuler") }
    },
  )
}
