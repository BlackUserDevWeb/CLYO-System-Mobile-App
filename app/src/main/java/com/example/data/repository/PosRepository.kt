package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.ClyoDatabase
import com.example.data.local.dao.CatalogueDao
import com.example.data.local.dao.OrderBillDao
import com.example.data.local.dao.ZoneTableDao
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BillWithPayments
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderHistoryEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.OrderWithDetails
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.UserEntity
import com.example.domain.finance.MoneyCalculator
import com.example.domain.model.BillStatus
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethodType
import com.example.domain.model.RestaurantSettings
import com.example.domain.model.SelectedProductOption
import com.example.domain.model.StockMovementType
import com.example.domain.model.TableStatus
import com.example.domain.security.RolePermissions
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class OrderItemDraft(
  val productId: Long,
  val productName: String,
  val unitPriceMinor: Long,
  val quantity: Int,
  val selectedOptions: List<SelectedProductOption>,
  val comment: String,
) {
  val optionsExtraMinor: Long get() = selectedOptions.sumOf { it.extraPriceMinor }
  val lineTotalMinor: Long get() = (unitPriceMinor + optionsExtraMinor) * quantity
}

class PosRepository(
  private val database: ClyoDatabase,
  private val orderBillDao: OrderBillDao,
  private val zoneTableDao: ZoneTableDao,
  private val catalogueDao: CatalogueDao,
) {
  private val json = Json { ignoreUnknownKeys = true }
  private val datePrefixFmt = DateTimeFormatter.ofPattern("yyyyMMdd")

  val ordersWithDetails: Flow<List<OrderWithDetails>> = orderBillDao.observeOrdersWithDetails()
  val billsWithPayments: Flow<List<BillWithPayments>> = orderBillDao.observeBillsWithPayments()
  val payments: Flow<List<PaymentEntity>> = orderBillDao.observePayments()
  val allOrderItems: Flow<List<OrderItemEntity>> = orderBillDao.observeAllOrderItems()

  fun observeOrder(orderId: Long): Flow<OrderWithDetails?> = orderBillDao.observeOrderWithDetails(orderId)
  fun observeBill(billId: Long): Flow<BillWithPayments?> = orderBillDao.observeBillWithPayments(billId)

  suspend fun submitOrder(
    actor: UserEntity,
    tableId: Long,
    covers: Int,
    items: List<OrderItemDraft>,
    notes: String,
    settings: RestaurantSettings,
    clientRequestId: String,
  ): Result<Long> {
    if (!RolePermissions.canTakeOrders(actor.role)) {
      return Result.failure(SecurityException("Votre rôle ne permet pas la prise de commande."))
    }
    if (items.isEmpty()) {
      return Result.failure(IllegalArgumentException("Ajoutez au moins un article à la commande."))
    }
    if (covers < 1) {
      return Result.failure(IllegalArgumentException("Le nombre de couverts doit être d'au moins 1."))
    }

    return database.withTransaction {
      // Idempotency guard against duplicate taps
      val existingDuplicate = orderBillDao.findOrderByClientRequestId(clientRequestId)
      if (existingDuplicate != null) {
        return@withTransaction Result.success(existingDuplicate.id)
      }

      val table = zoneTableDao.getTableById(tableId)
        ?: return@withTransaction Result.failure(IllegalArgumentException("Table introuvable."))
      val zone = zoneTableDao.getZoneById(table.zoneId)
      val now = System.currentTimeMillis()

      // Verify product availability & compute exact totals
      for (draft in items) {
        val product = catalogueDao.getProductById(draft.productId)
          ?: return@withTransaction Result.failure(IllegalArgumentException("Produit introuvable : ${draft.productName}"))
        if (!product.isAvailable) {
          return@withTransaction Result.failure(IllegalStateException("Le produit \"${product.name}\" est actuellement indisponible."))
        }
      }

      val activeBill = orderBillDao.getActiveBillForTable(tableId) ?: run {
        val billCount = orderBillDao.countBills() + 1
        val billNum = "ADD-${LocalDate.now().format(datePrefixFmt)}-${billCount.toString().padStart(4, '0')}"
        val newBill = BillEntity(
          billNumber = billNum,
          tableId = table.id,
          tableName = table.name,
          status = BillStatus.OPEN,
          taxRateBps = (settings.taxRatePercent * 100).toInt(),
          createdAt = now,
          updatedAt = now,
        )
        val newBillId = orderBillDao.insertBill(newBill)
        newBill.copy(id = newBillId)
      }

      val orderCount = orderBillDao.countOrders() + 1
      val orderNum = "CMD-${LocalDate.now().format(datePrefixFmt)}-${orderCount.toString().padStart(4, '0')}"
      val orderSubtotal = items.sumOf { it.lineTotalMinor }

      val orderId = orderBillDao.insertOrder(
        OrderEntity(
          orderNumber = orderNum,
          clientRequestId = clientRequestId,
          tableId = table.id,
          tableName = table.name,
          zoneName = zone?.name ?: "",
          covers = covers,
          waiterId = actor.id,
          waiterName = actor.fullName,
          billId = activeBill.id,
          status = OrderStatus.PENDING,
          notes = notes.trim(),
          subtotalMinor = orderSubtotal,
          totalMinor = orderSubtotal,
          createdAt = now,
          updatedAt = now,
        )
      )

      val itemEntities = items.map { draft ->
        OrderItemEntity(
          orderId = orderId,
          productId = draft.productId,
          productName = draft.productName,
          unitPriceMinor = draft.unitPriceMinor,
          quantity = draft.quantity,
          selectedOptionsJson = json.encodeToString(draft.selectedOptions),
          optionsExtraMinor = draft.optionsExtraMinor,
          lineTotalMinor = draft.lineTotalMinor,
          comment = draft.comment.trim(),
        )
      }
      orderBillDao.insertOrderItems(itemEntities)

      orderBillDao.insertOrderHistory(
        OrderHistoryEntity(
          orderId = orderId,
          orderNumber = orderNum,
          action = "CREATION",
          details = "Commande créée (${items.sumOf { it.quantity }} articles) pour ${table.name} ($covers couverts).",
          performedByUserId = actor.id,
          performedByUserName = actor.fullName,
          createdAt = now,
        )
      )

      if (settings.autoDecrementStock) {
        for (draft in items) {
          val product = catalogueDao.getProductById(draft.productId) ?: continue
          if (product.trackStock) {
            val prev = product.stockQuantity
            val next = (prev - draft.quantity).coerceAtLeast(0)
            catalogueDao.updateProductStock(product.id, next, now)
            catalogueDao.insertStockMovement(
              StockMovementEntity(
                productId = product.id,
                productName = product.name,
                movementType = StockMovementType.SALE,
                quantityDelta = next - prev,
                previousStock = prev,
                newStock = next,
                reason = "Vente $orderNum",
                userId = actor.id,
                userName = actor.fullName,
                createdAt = now,
              )
            )
          }
        }
      }

      recalculateBillLocked(activeBill.id, settings)
      refreshTableStatusLocked(table.id)
      Result.success(orderId)
    }
  }

  suspend fun addItemsToOrder(
    actor: UserEntity,
    orderId: Long,
    newItems: List<OrderItemDraft>,
    settings: RestaurantSettings,
  ): Result<Unit> {
    if (!RolePermissions.canModifyOrders(actor.role)) {
      return Result.failure(SecurityException("Votre rôle ne permet pas de modifier cette commande."))
    }
    if (newItems.isEmpty()) {
      return Result.failure(IllegalArgumentException("Sélectionnez au moins un article à ajouter."))
    }

    return database.withTransaction {
      val order = orderBillDao.getOrderById(orderId)
        ?: return@withTransaction Result.failure(IllegalArgumentException("Commande introuvable."))
      if (order.status == OrderStatus.CANCELLED) {
        return@withTransaction Result.failure(IllegalStateException("Impossible de modifier une commande annulée."))
      }
      val bill = order.billId?.let { orderBillDao.getBillById(it) }
      if (bill?.status == BillStatus.PAID) {
        return@withTransaction Result.failure(IllegalStateException("L'addition associée est déjà réglée."))
      }

      for (draft in newItems) {
        val product = catalogueDao.getProductById(draft.productId)
          ?: return@withTransaction Result.failure(IllegalArgumentException("Produit introuvable : ${draft.productName}"))
        if (!product.isAvailable) {
          return@withTransaction Result.failure(IllegalStateException("Le produit \"${product.name}\" est indisponible."))
        }
      }

      val now = System.currentTimeMillis()
      val itemEntities = newItems.map { draft ->
        OrderItemEntity(
          orderId = order.id,
          productId = draft.productId,
          productName = draft.productName,
          unitPriceMinor = draft.unitPriceMinor,
          quantity = draft.quantity,
          selectedOptionsJson = json.encodeToString(draft.selectedOptions),
          optionsExtraMinor = draft.optionsExtraMinor,
          lineTotalMinor = draft.lineTotalMinor,
          comment = draft.comment.trim(),
        )
      }
      orderBillDao.insertOrderItems(itemEntities)

      val allItems = orderBillDao.getItemsForOrder(order.id)
      val newSubtotal = allItems.sumOf { it.lineTotalMinor }
      orderBillDao.updateOrder(
        order.copy(
          subtotalMinor = newSubtotal,
          totalMinor = newSubtotal,
          updatedAt = now,
        )
      )

      orderBillDao.insertOrderHistory(
        OrderHistoryEntity(
          orderId = order.id,
          orderNumber = order.orderNumber,
          action = "AJOUT_ARTICLES",
          details = "Ajout de ${newItems.sumOf { it.quantity }} article(s) à la commande.",
          performedByUserId = actor.id,
          performedByUserName = actor.fullName,
          createdAt = now,
        )
      )

      if (settings.autoDecrementStock) {
        for (draft in newItems) {
          val product = catalogueDao.getProductById(draft.productId) ?: continue
          if (product.trackStock) {
            val prev = product.stockQuantity
            val next = (prev - draft.quantity).coerceAtLeast(0)
            catalogueDao.updateProductStock(product.id, next, now)
            catalogueDao.insertStockMovement(
              StockMovementEntity(
                productId = product.id,
                productName = product.name,
                movementType = StockMovementType.SALE,
                quantityDelta = next - prev,
                previousStock = prev,
                newStock = next,
                reason = "Ajout sur ${order.orderNumber}",
                userId = actor.id,
                userName = actor.fullName,
                createdAt = now,
              )
            )
          }
        }
      }

      if (order.billId != null) {
        recalculateBillLocked(order.billId, settings)
      }
      refreshTableStatusLocked(order.tableId)
      Result.success(Unit)
    }
  }

  suspend fun updateOrderStatus(
    actor: UserEntity,
    orderId: Long,
    newStatus: OrderStatus,
  ): Result<Unit> {
    if (!RolePermissions.canUpdateOrderStatus(actor.role)) {
      return Result.failure(SecurityException("Votre rôle ne permet pas de changer le statut d'une commande."))
    }
    if (newStatus == OrderStatus.CANCELLED) {
      return Result.failure(IllegalArgumentException("Utilisez l'action d'annulation avec motif."))
    }

    return database.withTransaction {
      val order = orderBillDao.getOrderById(orderId)
        ?: return@withTransaction Result.failure(IllegalArgumentException("Commande introuvable."))
      if (order.status == OrderStatus.CANCELLED) {
        return@withTransaction Result.failure(IllegalStateException("Une commande annulée ne peut plus changer de statut."))
      }
      if (order.status == newStatus) return@withTransaction Result.success(Unit)

      val now = System.currentTimeMillis()
      val oldStatus = order.status
      orderBillDao.updateOrder(order.copy(status = newStatus, updatedAt = now))
      orderBillDao.insertOrderHistory(
        OrderHistoryEntity(
          orderId = order.id,
          orderNumber = order.orderNumber,
          action = "CHANGEMENT_STATUT",
          details = "Statut modifié : ${oldStatus.label} -> ${newStatus.label}.",
          performedByUserId = actor.id,
          performedByUserName = actor.fullName,
          createdAt = now,
        )
      )
      refreshTableStatusLocked(order.tableId)
      Result.success(Unit)
    }
  }

  suspend fun cancelOrder(
    actor: UserEntity,
    orderId: Long,
    reason: String,
    settings: RestaurantSettings,
  ): Result<Unit> {
    if (!RolePermissions.canCancelOrders(actor.role)) {
      return Result.failure(SecurityException("Votre rôle ne permet pas d'annuler une commande."))
    }
    val cleanReason = reason.trim()
    if (cleanReason.length < 3) {
      return Result.failure(IllegalArgumentException("Un motif d'annulation est obligatoire (3 caractères minimum)."))
    }

    return database.withTransaction {
      val order = orderBillDao.getOrderById(orderId)
        ?: return@withTransaction Result.failure(IllegalArgumentException("Commande introuvable."))
      if (order.status == OrderStatus.CANCELLED) {
        return@withTransaction Result.failure(IllegalStateException("Cette commande est déjà annulée."))
      }
      val bill = order.billId?.let { orderBillDao.getBillById(it) }
      if (bill?.status == BillStatus.PAID || (bill != null && bill.paidMinor > 0L)) {
        return@withTransaction Result.failure(IllegalStateException("Impossible d'annuler une commande liée à une addition déjà encaissée."))
      }

      val now = System.currentTimeMillis()
      orderBillDao.updateOrder(
        order.copy(
          status = OrderStatus.CANCELLED,
          cancellationReason = cleanReason,
          updatedAt = now,
        )
      )
      orderBillDao.insertOrderHistory(
        OrderHistoryEntity(
          orderId = order.id,
          orderNumber = order.orderNumber,
          action = "ANNULATION",
          details = "Commande annulée. Motif : $cleanReason",
          performedByUserId = actor.id,
          performedByUserName = actor.fullName,
          createdAt = now,
        )
      )

      if (settings.autoDecrementStock) {
        val items = orderBillDao.getItemsForOrder(order.id)
        for (item in items) {
          val product = catalogueDao.getProductById(item.productId) ?: continue
          if (product.trackStock) {
            val prev = product.stockQuantity
            val next = prev + item.quantity
            catalogueDao.updateProductStock(product.id, next, now)
            catalogueDao.insertStockMovement(
              StockMovementEntity(
                productId = product.id,
                productName = product.name,
                movementType = StockMovementType.CANCEL_RESTORE,
                quantityDelta = item.quantity,
                previousStock = prev,
                newStock = next,
                reason = "Annulation ${order.orderNumber}",
                userId = actor.id,
                userName = actor.fullName,
                createdAt = now,
              )
            )
          }
        }
      }

      if (order.billId != null) {
        recalculateBillLocked(order.billId, settings)
      }
      refreshTableStatusLocked(order.tableId)
      Result.success(Unit)
    }
  }

  suspend fun requestBillForTable(actor: UserEntity, tableId: Long): Result<Long> {
    if (!RolePermissions.canRequestBill(actor.role)) {
      return Result.failure(SecurityException("Action non autorisée."))
    }
    return database.withTransaction {
      val bill = orderBillDao.getActiveBillForTable(tableId)
        ?: return@withTransaction Result.failure(IllegalStateException("Aucune addition ouverte pour cette table."))
      if (bill.status == BillStatus.OPEN) {
        orderBillDao.updateBill(
          bill.copy(status = BillStatus.AWAITING_PAYMENT, updatedAt = System.currentTimeMillis())
        )
      }
      refreshTableStatusLocked(tableId)
      Result.success(bill.id)
    }
  }

  suspend fun applyDiscountToBill(
    actor: UserEntity,
    billId: Long,
    discountMinor: Long,
    discountLabel: String,
    settings: RestaurantSettings,
  ): Result<Unit> {
    if (!RolePermissions.canManageBillsAndPayments(actor.role)) {
      return Result.failure(SecurityException("Action réservée au caissier ou à l'administrateur."))
    }
    return database.withTransaction {
      val bill = orderBillDao.getBillById(billId)
        ?: return@withTransaction Result.failure(IllegalArgumentException("Addition introuvable."))
      if (bill.status == BillStatus.PAID || bill.status == BillStatus.CANCELLED) {
        return@withTransaction Result.failure(IllegalStateException("Cette addition est déjà clôturée."))
      }
      val safeDiscount = discountMinor.coerceIn(0L, bill.subtotalMinor)
      val totals = MoneyCalculator.calculateBillTotals(
        subtotalMinor = bill.subtotalMinor,
        discountMinor = safeDiscount,
        taxRatePercent = settings.taxRatePercent,
        currencyCode = settings.currencyCode,
      )
      if (totals.totalMinor < bill.paidMinor) {
        return@withTransaction Result.failure(IllegalStateException("La réduction ferait passer le total en dessous du montant déjà payé."))
      }
      val now = System.currentTimeMillis()
      val updatedStatus = if (bill.paidMinor >= totals.totalMinor && totals.totalMinor > 0L) {
        BillStatus.PAID
      } else bill.status

      orderBillDao.updateBill(
        bill.copy(
          discountMinor = totals.discountMinor,
          discountLabel = discountLabel.trim(),
          taxRateBps = (settings.taxRatePercent * 100).toInt(),
          taxMinor = totals.taxMinor,
          totalMinor = totals.totalMinor,
          status = updatedStatus,
          closedAt = if (updatedStatus == BillStatus.PAID) now else null,
          updatedAt = now,
        )
      )
      refreshTableStatusLocked(bill.tableId)
      Result.success(Unit)
    }
  }

  suspend fun updateBillSplitCount(
    actor: UserEntity,
    billId: Long,
    splitCount: Int,
  ): Result<Unit> {
    if (!RolePermissions.canManageBillsAndPayments(actor.role)) {
      return Result.failure(SecurityException("Action réservée au caissier ou à l'administrateur."))
    }
    val safeSplit = splitCount.coerceIn(1, 20)
    val bill = orderBillDao.getBillById(billId)
      ?: return Result.failure(IllegalArgumentException("Addition introuvable."))
    orderBillDao.updateBill(bill.copy(splitCount = safeSplit, updatedAt = System.currentTimeMillis()))
    return Result.success(Unit)
  }

  suspend fun recordPayment(
    actor: UserEntity,
    billId: Long,
    amountMinor: Long,
    method: PaymentMethodType,
    settings: RestaurantSettings,
    referenceNote: String,
    idempotencyKey: String,
  ): Result<PaymentEntity> {
    if (!RolePermissions.canManageBillsAndPayments(actor.role)) {
      return Result.failure(SecurityException("L'enregistrement des paiements est réservé au caissier ou à l'administrateur."))
    }
    if (amountMinor <= 0L) {
      return Result.failure(IllegalArgumentException("Le montant du paiement doit être supérieur à zéro."))
    }

    return database.withTransaction {
      val existingDuplicate = orderBillDao.findPaymentByIdempotencyKey(idempotencyKey)
      if (existingDuplicate != null) {
        return@withTransaction Result.success(existingDuplicate)
      }

      val bill = orderBillDao.getBillById(billId)
        ?: return@withTransaction Result.failure(IllegalArgumentException("Addition introuvable."))
      if (bill.status == BillStatus.PAID || bill.status == BillStatus.CANCELLED) {
        return@withTransaction Result.failure(IllegalStateException("Cette addition est déjà réglée ou annulée."))
      }

      val remaining = (bill.totalMinor - bill.paidMinor).coerceAtLeast(0L)
      if (amountMinor > remaining) {
        return@withTransaction Result.failure(
          IllegalArgumentException("Le montant dépasse le solde restant dû (${MoneyCalculator.format(remaining, settings.currencyCode, settings.currencySymbol)}).")
        )
      }

      val now = System.currentTimeMillis()
      val txnCount = orderBillDao.countPayments() + 1
      val txnNumber = "TXN-${LocalDate.now().format(datePrefixFmt)}-${txnCount.toString().padStart(4, '0')}"
      val orders = orderBillDao.getOrdersForBill(bill.id).filter { it.status != OrderStatus.CANCELLED }
      val orderSummary = orders.joinToString(", ") { it.orderNumber }
      val methodLabel = if (method == PaymentMethodType.OTHER) {
        settings.otherPaymentMethodLabel.ifBlank { method.label }
      } else {
        method.label
      }

      val paymentEntity = PaymentEntity(
        transactionNumber = txnNumber,
        idempotencyKey = idempotencyKey,
        billId = bill.id,
        billNumber = bill.billNumber,
        tableName = bill.tableName,
        orderNumbersSummary = orderSummary,
        amountMinor = amountMinor,
        method = method,
        methodLabel = methodLabel,
        referenceNote = referenceNote.trim(),
        cashierId = actor.id,
        cashierName = actor.fullName,
        createdAt = now,
      )
      val paymentId = orderBillDao.insertPayment(paymentEntity)

      val newPaidMinor = bill.paidMinor + amountMinor
      val isFullyPaid = newPaidMinor >= bill.totalMinor
      val newBillStatus = if (isFullyPaid) BillStatus.PAID else BillStatus.PARTIALLY_PAID

      orderBillDao.updateBill(
        bill.copy(
          paidMinor = newPaidMinor,
          status = newBillStatus,
          closedAt = if (isFullyPaid) now else null,
          updatedAt = now,
        )
      )

      refreshTableStatusLocked(bill.tableId)
      Result.success(paymentEntity.copy(id = paymentId))
    }
  }

  private suspend fun recalculateBillLocked(billId: Long, settings: RestaurantSettings) {
    val bill = orderBillDao.getBillById(billId) ?: return
    val activeOrders = orderBillDao.getOrdersForBill(billId).filter { it.status != OrderStatus.CANCELLED }
    val now = System.currentTimeMillis()

    if (activeOrders.isEmpty() && bill.paidMinor == 0L) {
      orderBillDao.updateBill(
        bill.copy(
          subtotalMinor = 0L,
          discountMinor = 0L,
          taxMinor = 0L,
          totalMinor = 0L,
          status = BillStatus.CANCELLED,
          closedAt = now,
          updatedAt = now,
        )
      )
      return
    }

    val subtotal = activeOrders.sumOf { it.totalMinor }
    val totals = MoneyCalculator.calculateBillTotals(
      subtotalMinor = subtotal,
      discountMinor = bill.discountMinor.coerceAtMost(subtotal),
      taxRatePercent = settings.taxRatePercent,
      currencyCode = settings.currencyCode,
    )
    orderBillDao.updateBill(
      bill.copy(
        subtotalMinor = totals.subtotalMinor,
        discountMinor = totals.discountMinor,
        taxRateBps = (settings.taxRatePercent * 100).toInt(),
        taxMinor = totals.taxMinor,
        totalMinor = totals.totalMinor,
        updatedAt = now,
      )
    )
  }

  private suspend fun refreshTableStatusLocked(tableId: Long) {
    val activeBill = orderBillDao.getActiveBillForTable(tableId)
    val newStatus = when (activeBill?.status) {
      null, BillStatus.PAID, BillStatus.CANCELLED -> TableStatus.AVAILABLE
      BillStatus.AWAITING_PAYMENT, BillStatus.PARTIALLY_PAID -> TableStatus.AWAITING_PAYMENT
      BillStatus.OPEN -> TableStatus.OCCUPIED
    }
    zoneTableDao.updateTableStatus(tableId, newStatus)
  }
}
