package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BillWithPayments
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.OrderWithDetails
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.ProductWithOptions
import com.example.data.local.entity.RestaurantTableEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.ZoneEntity
import com.example.data.preferences.RestaurantPreferencesRepository
import com.example.data.repository.OrderItemDraft
import com.example.data.repository.PosRepository
import com.example.data.repository.RestaurantRepository
import com.example.domain.model.BillStatus
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethodType
import com.example.domain.model.RestaurantSettings
import com.example.domain.model.SelectedProductOption
import com.example.domain.model.TableStatus
import com.example.ui.common.DateTimeFormatters
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CartLineItem(
  val lineId: String = UUID.randomUUID().toString(),
  val productId: Long,
  val productName: String,
  val unitPriceMinor: Long,
  val quantity: Int,
  val selectedOptions: List<SelectedProductOption>,
  val comment: String,
) {
  val optionsExtraMinor: Long get() = selectedOptions.sumOf { it.extraPriceMinor }
  val unitTotalMinor: Long get() = unitPriceMinor + optionsExtraMinor
  val lineTotalMinor: Long get() = unitTotalMinor * quantity
}

data class OrderCartState(
  val selectedTableId: Long? = null,
  val targetOrderId: Long? = null,
  val covers: Int = 2,
  val items: List<CartLineItem> = emptyList(),
  val notes: String = "",
  val clientRequestId: String = UUID.randomUUID().toString(),
) {
  val totalMinor: Long get() = items.sumOf { it.lineTotalMinor }
  val totalItemsCount: Int get() = items.sumOf { it.quantity }
}

data class DashboardSummary(
  val occupiedTablesCount: Int = 0,
  val availableTablesCount: Int = 0,
  val awaitingPaymentTablesCount: Int = 0,
  val activeOrdersCount: Int = 0,
  val readyOrdersCount: Int = 0,
  val todayRevenueMinor: Long = 0L,
  val recentOrders: List<OrderWithDetails> = emptyList(),
  val lowStockCount: Int = 0,
)

data class ProductSalesStat(
  val productName: String,
  val quantitySold: Int,
  val revenueMinor: Long,
)

data class PaymentMethodStat(
  val methodLabel: String,
  val count: Int,
  val totalMinor: Long,
)

data class StatisticsSummary(
  val dailyRevenueMinor: Long = 0L,
  val weeklyRevenueMinor: Long = 0L,
  val monthlyRevenueMinor: Long = 0L,
  val totalOrdersCount: Int = 0,
  val completedOrdersCount: Int = 0,
  val cancelledOrdersCount: Int = 0,
  val topProducts: List<ProductSalesStat> = emptyList(),
  val paymentMethods: List<PaymentMethodStat> = emptyList(),
)

data class OperationsUiState(
  val zones: List<ZoneEntity> = emptyList(),
  val tables: List<RestaurantTableEntity> = emptyList(),
  val categories: List<CategoryEntity> = emptyList(),
  val products: List<ProductWithOptions> = emptyList(),
  val orders: List<OrderWithDetails> = emptyList(),
  val bills: List<BillWithPayments> = emptyList(),
  val payments: List<PaymentEntity> = emptyList(),
  val settings: RestaurantSettings = RestaurantSettings(),
  val dashboard: DashboardSummary = DashboardSummary(),
  val statistics: StatisticsSummary = StatisticsSummary(),
  val cart: OrderCartState = OrderCartState(),
  val isSubmitting: Boolean = false,
  val feedbackMessage: String? = null,
  val errorMessage: String? = null,
)

class OperationsViewModel(
  private val restaurantRepository: RestaurantRepository,
  private val posRepository: PosRepository,
  private val preferencesRepository: RestaurantPreferencesRepository,
) : ViewModel() {

  private val _cart = MutableStateFlow(OrderCartState())
  private val _isSubmitting = MutableStateFlow(false)
  private val _feedback = MutableStateFlow<String?>(null)
  private val _error = MutableStateFlow<String?>(null)

  private data class CoreDataBundle(
    val zones: List<ZoneEntity>,
    val tables: List<RestaurantTableEntity>,
    val categories: List<CategoryEntity>,
    val products: List<ProductWithOptions>,
    val orders: List<OrderWithDetails>,
    val bills: List<BillWithPayments>,
    val payments: List<PaymentEntity>,
    val allOrderItems: List<OrderItemEntity>,
    val settings: RestaurantSettings,
  )

  private val coreDataFlow: Flow<CoreDataBundle> = combine(
    combine(
      restaurantRepository.zones,
      restaurantRepository.tables,
      restaurantRepository.categories,
      restaurantRepository.productsWithOptions,
    ) { zones, tables, categories, products ->
      listOf(zones, tables, categories, products)
    },
    combine(
      posRepository.ordersWithDetails,
      posRepository.billsWithPayments,
      posRepository.payments,
      posRepository.allOrderItems,
      preferencesRepository.settingsFlow,
    ) { orders, bills, payments, items, settings ->
      listOf(orders, bills, payments, items, settings)
    },
  ) { part1, part2 ->
    @Suppress("UNCHECKED_CAST")
    CoreDataBundle(
      zones = part1[0] as List<ZoneEntity>,
      tables = part1[1] as List<RestaurantTableEntity>,
      categories = part1[2] as List<CategoryEntity>,
      products = part1[3] as List<ProductWithOptions>,
      orders = part2[0] as List<OrderWithDetails>,
      bills = part2[1] as List<BillWithPayments>,
      payments = part2[2] as List<PaymentEntity>,
      allOrderItems = part2[3] as List<OrderItemEntity>,
      settings = part2[4] as RestaurantSettings,
    )
  }

  val uiState: StateFlow<OperationsUiState> = combine(
    coreDataFlow,
    _cart,
    _isSubmitting,
    _feedback,
    _error,
  ) { data, cart, submitting, feedback, error ->
    val today = LocalDate.now()
    val weekStart = today.minusDays(6)
    val monthStart = today.withDayOfMonth(1)

    val activeOrders = data.orders.filter {
      it.order.status == OrderStatus.PENDING ||
        it.order.status == OrderStatus.IN_PREPARATION ||
        it.order.status == OrderStatus.READY
    }
    val readyOrders = data.orders.filter { it.order.status == OrderStatus.READY }
    val occupiedCount = data.tables.count { it.status == TableStatus.OCCUPIED }
    val awaitingCount = data.tables.count { it.status == TableStatus.AWAITING_PAYMENT }
    val availableCount = data.tables.count { it.status == TableStatus.AVAILABLE }
    val lowStockCount = data.products.count {
      it.product.trackStock && it.product.stockQuantity <= it.product.lowStockThreshold
    }

    var dailyRev = 0L
    var weeklyRev = 0L
    var monthlyRev = 0L
    data.payments.forEach { p ->
      val pDate = DateTimeFormatters.toLocalDate(p.createdAt)
      if (pDate == today) dailyRev += p.amountMinor
      if (!pDate.isBefore(weekStart) && !pDate.isAfter(today)) weeklyRev += p.amountMinor
      if (!pDate.isBefore(monthStart) && !pDate.isAfter(today)) monthlyRev += p.amountMinor
    }

    val cancelledOrderIds = data.orders
      .filter { it.order.status == OrderStatus.CANCELLED }
      .map { it.order.id }
      .toSet()

    val topProducts = data.allOrderItems
      .filter { it.orderId !in cancelledOrderIds }
      .groupBy { it.productName }
      .map { (name, lines) ->
        ProductSalesStat(
          productName = name,
          quantitySold = lines.sumOf { it.quantity },
          revenueMinor = lines.sumOf { it.lineTotalMinor },
        )
      }
      .sortedByDescending { it.quantitySold }
      .take(8)

    val paymentMethods = data.payments
      .groupBy { it.methodLabel }
      .map { (label, list) ->
        PaymentMethodStat(
          methodLabel = label,
          count = list.size,
          totalMinor = list.sumOf { it.amountMinor },
        )
      }
      .sortedByDescending { it.totalMinor }

    OperationsUiState(
      zones = data.zones,
      tables = data.tables,
      categories = data.categories,
      products = data.products,
      orders = data.orders,
      bills = data.bills,
      payments = data.payments,
      settings = data.settings,
      dashboard = DashboardSummary(
        occupiedTablesCount = occupiedCount,
        availableTablesCount = availableCount,
        awaitingPaymentTablesCount = awaitingCount,
        activeOrdersCount = activeOrders.size,
        readyOrdersCount = readyOrders.size,
        todayRevenueMinor = dailyRev,
        recentOrders = data.orders.take(6),
        lowStockCount = lowStockCount,
      ),
      statistics = StatisticsSummary(
        dailyRevenueMinor = dailyRev,
        weeklyRevenueMinor = weeklyRev,
        monthlyRevenueMinor = monthlyRev,
        totalOrdersCount = data.orders.size,
        completedOrdersCount = data.orders.count { it.order.status == OrderStatus.SERVED },
        cancelledOrdersCount = cancelledOrderIds.size,
        topProducts = topProducts,
        paymentMethods = paymentMethods,
      ),
      cart = cart,
      isSubmitting = submitting,
      feedbackMessage = feedback,
      errorMessage = error,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = OperationsUiState(),
  )

  fun observeOrder(orderId: Long): Flow<OrderWithDetails?> = posRepository.observeOrder(orderId)
  fun observeBill(billId: Long): Flow<BillWithPayments?> = posRepository.observeBill(billId)

  fun clearMessages() {
    _feedback.value = null
    _error.value = null
  }

  fun startOrderForTable(tableId: Long, defaultCovers: Int = 2) {
    _cart.value = OrderCartState(
      selectedTableId = tableId,
      targetOrderId = null,
      covers = defaultCovers.coerceAtLeast(1),
      clientRequestId = UUID.randomUUID().toString(),
    )
  }

  fun startAddingToOrder(order: OrderWithDetails) {
    _cart.value = OrderCartState(
      selectedTableId = order.order.tableId,
      targetOrderId = order.order.id,
      covers = order.order.covers,
      clientRequestId = UUID.randomUUID().toString(),
    )
  }

  fun selectTableForCart(tableId: Long, defaultCovers: Int) {
    _cart.update { it.copy(selectedTableId = tableId, covers = defaultCovers.coerceAtLeast(1)) }
  }

  fun updateCartCovers(covers: Int) {
    _cart.update { it.copy(covers = covers.coerceIn(1, 50)) }
  }

  fun updateCartNotes(notes: String) {
    _cart.update { it.copy(notes = notes) }
  }

  fun addProductToCart(
    productWithOptions: ProductWithOptions,
    quantity: Int,
    selectedOptions: List<SelectedProductOption>,
    comment: String,
  ) {
    val product = productWithOptions.product
    if (!product.isAvailable) {
      _error.value = "Ce produit est indisponible."
      return
    }
    if (quantity < 1) return

    _cart.update { current ->
      val sortedOptIds = selectedOptions.map { it.optionId }.sorted()
      val existingIndex = current.items.indexOfFirst { line ->
        line.productId == product.id &&
          line.selectedOptions.map { it.optionId }.sorted() == sortedOptIds &&
          line.comment.trim() == comment.trim()
      }
      val updatedItems = if (existingIndex >= 0) {
        current.items.mapIndexed { idx, line ->
          if (idx == existingIndex) line.copy(quantity = line.quantity + quantity) else line
        }
      } else {
        current.items + CartLineItem(
          productId = product.id,
          productName = product.name,
          unitPriceMinor = product.priceMinor,
          quantity = quantity,
          selectedOptions = selectedOptions,
          comment = comment.trim(),
        )
      }
      current.copy(items = updatedItems)
    }
  }

  fun updateCartLineQuantity(lineId: String, newQuantity: Int) {
    _cart.update { current ->
      val updated = if (newQuantity <= 0) {
        current.items.filterNot { it.lineId == lineId }
      } else {
        current.items.map { if (it.lineId == lineId) it.copy(quantity = newQuantity) else it }
      }
      current.copy(items = updated)
    }
  }

  fun removeCartLine(lineId: String) {
    _cart.update { current ->
      current.copy(items = current.items.filterNot { it.lineId == lineId })
    }
  }

  fun clearCart() {
    _cart.value = OrderCartState()
  }

  fun submitCurrentCart(actor: UserEntity, onSuccess: (Long) -> Unit) {
    val currentCart = _cart.value
    val tableId = currentCart.selectedTableId
    if (tableId == null) {
      _error.value = "Veuillez sélectionner une table."
      return
    }
    if (currentCart.items.isEmpty()) {
      _error.value = "Le panier est vide."
      return
    }

    val drafts = currentCart.items.map {
      OrderItemDraft(
        productId = it.productId,
        productName = it.productName,
        unitPriceMinor = it.unitPriceMinor,
        quantity = it.quantity,
        selectedOptions = it.selectedOptions,
        comment = it.comment,
      )
    }

    viewModelScope.launch {
      _isSubmitting.value = true
      val settings = uiState.value.settings
      val targetOrderId = currentCart.targetOrderId
      if (targetOrderId != null) {
        posRepository.addItemsToOrder(actor, targetOrderId, drafts, settings)
          .onSuccess {
            _cart.value = OrderCartState()
            _feedback.value = "Articles ajoutés à la commande."
            onSuccess(targetOrderId)
          }
          .onFailure { _error.value = it.message ?: "Impossible d'ajouter les articles." }
      } else {
        posRepository.submitOrder(
          actor = actor,
          tableId = tableId,
          covers = currentCart.covers,
          items = drafts,
          notes = currentCart.notes,
          settings = settings,
          clientRequestId = currentCart.clientRequestId,
        )
          .onSuccess { orderId ->
            _cart.value = OrderCartState()
            _feedback.value = "Commande enregistrée avec succès."
            onSuccess(orderId)
          }
          .onFailure { _error.value = it.message ?: "Impossible d'enregistrer la commande." }
      }
      _isSubmitting.value = false
    }
  }

  fun updateOrderStatus(actor: UserEntity, orderId: Long, status: OrderStatus) {
    viewModelScope.launch {
      posRepository.updateOrderStatus(actor, orderId, status)
        .onSuccess { _feedback.value = "Statut mis à jour : ${status.label}" }
        .onFailure { _error.value = it.message ?: "Erreur lors de la mise à jour." }
    }
  }

  fun cancelOrder(actor: UserEntity, orderId: Long, reason: String) {
    viewModelScope.launch {
      posRepository.cancelOrder(actor, orderId, reason, uiState.value.settings)
        .onSuccess { _feedback.value = "Commande annulée." }
        .onFailure { _error.value = it.message ?: "Impossible d'annuler la commande." }
    }
  }

  fun requestBillForTable(actor: UserEntity, tableId: Long, onBillReady: (Long) -> Unit = {}) {
    viewModelScope.launch {
      posRepository.requestBillForTable(actor, tableId)
        .onSuccess { billId ->
          _feedback.value = "Addition passée en attente de paiement."
          onBillReady(billId)
        }
        .onFailure { _error.value = it.message ?: "Aucune addition ouverte pour cette table." }
    }
  }

  fun applyDiscount(actor: UserEntity, billId: Long, discountMinor: Long, label: String) {
    viewModelScope.launch {
      posRepository.applyDiscountToBill(actor, billId, discountMinor, label, uiState.value.settings)
        .onSuccess { _feedback.value = "Réduction appliquée à l'addition." }
        .onFailure { _error.value = it.message ?: "Impossible d'appliquer la réduction." }
    }
  }

  fun setBillSplitCount(actor: UserEntity, billId: Long, splitCount: Int) {
    viewModelScope.launch {
      posRepository.updateBillSplitCount(actor, billId, splitCount)
        .onFailure { _error.value = it.message ?: "Erreur de division de l'addition." }
    }
  }

  fun recordPayment(
    actor: UserEntity,
    billId: Long,
    amountMinor: Long,
    method: PaymentMethodType,
    referenceNote: String,
    idempotencyKey: String,
    onCompleted: (PaymentEntity) -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      posRepository.recordPayment(
        actor = actor,
        billId = billId,
        amountMinor = amountMinor,
        method = method,
        settings = uiState.value.settings,
        referenceNote = referenceNote,
        idempotencyKey = idempotencyKey,
      )
        .onSuccess { payment ->
          _feedback.value = "Paiement ${payment.transactionNumber} enregistré."
          onCompleted(payment)
        }
        .onFailure { _error.value = it.message ?: "Erreur lors de l'enregistrement du paiement." }
      _isSubmitting.value = false
    }
  }
}
