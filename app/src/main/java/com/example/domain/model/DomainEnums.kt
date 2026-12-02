package com.example.domain.model

import kotlinx.serialization.Serializable

enum class UserRole(val label: String) {
  ADMIN("Administrateur"),
  WAITER("Serveur"),
  CASHIER("Caissier"),
}

enum class TableStatus(val label: String) {
  AVAILABLE("Disponible"),
  OCCUPIED("Occupée"),
  AWAITING_PAYMENT("En attente de paiement"),
}

enum class OrderStatus(val label: String) {
  PENDING("En attente"),
  IN_PREPARATION("En préparation"),
  READY("Prête"),
  SERVED("Servie"),
  CANCELLED("Annulée"),
}

enum class BillStatus(val label: String) {
  OPEN("Ouverte"),
  AWAITING_PAYMENT("En attente de paiement"),
  PARTIALLY_PAID("Partiellement payée"),
  PAID("Réglée"),
  CANCELLED("Annulée"),
}

enum class PaymentMethodType(val label: String) {
  CASH("Espèces"),
  MOBILE_MONEY("Mobile Money"),
  CARD("Carte bancaire"),
  OTHER("Autre"),
}

enum class StockMovementType(val label: String) {
  INITIAL("Stock initial"),
  RESTOCK("Entrée de stock"),
  SALE("Sortie vente"),
  ADJUSTMENT("Ajustement manuel"),
  CANCEL_RESTORE("Retour annulation"),
}

enum class SyncStatus {
  LOCAL_ONLY,
  PENDING_SYNC,
  SYNCED,
}

@Serializable
data class SelectedProductOption(
  val optionId: Long,
  val name: String,
  val extraPriceMinor: Long,
)

data class RestaurantSettings(
  val restaurantName: String = "Le Bistrot Clyosystem",
  val logoUri: String? = null,
  val address: String = "",
  val phone: String = "",
  val currencyCode: String = "XOF",
  val currencySymbol: String = "FCFA",
  val taxRatePercent: Double = 0.0,
  val receiptHeaderInfo: String = "",
  val receiptFooterInfo: String = "Merci de votre visite.",
  val otherPaymentMethodLabel: String = "Bon / Chèque",
  val autoDecrementStock: Boolean = true,
)
