package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class ProductWithOptions(
  @Embedded val product: ProductEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "productId",
  )
  val options: List<ProductOptionEntity>,
)

data class OrderWithDetails(
  @Embedded val order: OrderEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "orderId",
  )
  val items: List<OrderItemEntity>,
  @Relation(
    parentColumn = "id",
    entityColumn = "orderId",
  )
  val history: List<OrderHistoryEntity>,
)

data class BillWithPayments(
  @Embedded val bill: BillEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "billId",
  )
  val payments: List<PaymentEntity>,
  @Relation(
    parentColumn = "id",
    entityColumn = "billId",
  )
  val orders: List<OrderEntity>,
)
