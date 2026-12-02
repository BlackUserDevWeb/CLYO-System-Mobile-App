package com.example.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.BillStatus
import com.example.domain.model.OrderStatus
import com.example.domain.model.TableStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusBlueBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.StatusSlate
import com.example.ui.theme.StatusSlateBg

@Composable
fun StatusPill(
  text: String,
  foreground: Color,
  background: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = background,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, foreground.copy(alpha = 0.22f)),
  ) {
    Text(
      text = text,
      color = foreground,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun TableStatusPill(status: TableStatus, modifier: Modifier = Modifier) {
  val (fg, bg) = when (status) {
    TableStatus.AVAILABLE -> StatusGreen to StatusGreenBg
    TableStatus.OCCUPIED -> StatusBlue to StatusBlueBg
    TableStatus.AWAITING_PAYMENT -> StatusAmber to StatusAmberBg
  }
  StatusPill(text = status.label, foreground = fg, background = bg, modifier = modifier)
}

@Composable
fun OrderStatusPill(status: OrderStatus, modifier: Modifier = Modifier) {
  val (fg, bg) = when (status) {
    OrderStatus.PENDING -> StatusAmber to StatusAmberBg
    OrderStatus.IN_PREPARATION -> StatusBlue to StatusBlueBg
    OrderStatus.READY -> StatusGreen to StatusGreenBg
    OrderStatus.SERVED -> StatusSlate to StatusSlateBg
    OrderStatus.CANCELLED -> StatusRed to StatusRedBg
  }
  StatusPill(text = status.label, foreground = fg, background = bg, modifier = modifier)
}

@Composable
fun BillStatusPill(status: BillStatus, modifier: Modifier = Modifier) {
  val (fg, bg) = when (status) {
    BillStatus.OPEN -> StatusBlue to StatusBlueBg
    BillStatus.AWAITING_PAYMENT -> StatusAmber to StatusAmberBg
    BillStatus.PARTIALLY_PAID -> StatusAmber to StatusAmberBg
    BillStatus.PAID -> StatusGreen to StatusGreenBg
    BillStatus.CANCELLED -> StatusRed to StatusRedBg
  }
  StatusPill(text = status.label, foreground = fg, background = bg, modifier = modifier)
}

@Composable
fun MonoText(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  fontWeight: FontWeight = FontWeight.SemiBold,
) {
  Text(
    text = text,
    modifier = modifier,
    color = color,
    fontFamily = JetBrainsMonoFamily,
    fontWeight = fontWeight,
    style = MaterialTheme.typography.bodyMedium,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
  )
}

@Composable
fun KpiCard(
  title: String,
  value: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accentColor,
          modifier = Modifier.size(18.dp),
        )
      }
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun EmptyStateView(
  icon: ImageVector,
  title: String,
  message: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = title,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(44.dp),
    )
    Spacer(Modifier.height(12.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    if (actionLabel != null && onAction != null) {
      Spacer(Modifier.height(16.dp))
      Button(onClick = onAction) {
        Text(actionLabel)
      }
    }
  }
}

@Composable
fun ConfirmActionDialog(
  title: String,
  message: String,
  confirmLabel: String,
  isDestructive: Boolean = true,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, style = MaterialTheme.typography.titleLarge) },
    text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = if (isDestructive) {
          ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        } else {
          ButtonDefaults.buttonColors()
        },
        modifier = Modifier.testTag("confirm_dialog_button"),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) {
        Text("Annuler")
      }
    },
  )
}
