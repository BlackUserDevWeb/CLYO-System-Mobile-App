package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.BillStatus
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethodType
import com.example.domain.model.StockMovementType
import com.example.domain.model.SyncStatus
import com.example.domain.model.TableStatus
import com.example.domain.model.UserRole

@Entity(
  tableName = "users",
  indices = [Index(value = ["username"], unique = true)],
)
data class UserEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val username: String,
  val fullName: String,
  val role: UserRole,
  val passwordHash: String,
  val passwordSalt: String,
  val isActive: Boolean = true,
  val isDemo: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
)

@Entity(tableName = "zones")
data class ZoneEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val sortOrder: Int = 0,
  val isActive: Boolean = true,
  val isDemo: Boolean = false,
  val updatedAt: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
)

@Entity(
  tableName = "restaurant_tables",
  foreignKeys = [
    ForeignKey(
      entity = ZoneEntity::class,
      parentColumns = ["id"],
      childColumns = ["zoneId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["zoneId"])],
)
data class RestaurantTableEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val zoneId: Long,
  val name: String,
  val capacity: Int = 4,
  val status: TableStatus = TableStatus.AVAILABLE,
  val isActive: Boolean = true,
  val isDemo: Boolean = false,
  val updatedAt: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
)

@Entity(tableName = "categories")
data class CategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val description: String = "",
  val sortOrder: Int = 0,
  val isActive: Boolean = true,
  val isDemo: Boolean = false,
  val updatedAt: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
)

@Entity(
  tableName = "products",
  foreignKeys = [
    ForeignKey(
      entity = CategoryEntity::class,
      parentColumns = ["id"],
      childColumns = ["categoryId"],
      onDelete = ForeignKey.RESTRICT,
    )
  ],
  indices = [Index(value = ["categoryId"])],
)
data class ProductEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val categoryId: Long,
  val name: String,
  val description: String = "",
  val priceMinor: Long,
  val imageUri: String? = null,
  val isAvailable: Boolean = true,
  val trackStock: Boolean = true,
  val initialStock: Int = 0,
  val stockQuantity: Int = 0,
  val lowStockThreshold: Int = 5,
  val isDemo: Boolean = false,
  val updatedAt: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
)

@Entity(
  tableName = "product_options",
  foreignKeys = [
    ForeignKey(
      entity = ProductEntity::class,
      parentColumns = ["id"],
      childColumns = ["productId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["productId"])],
)
data class ProductOptionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val productId: Long,
  val name: String,
  val extraPriceMinor: Long = 0L,
  val isActive: Boolean = true,
)

@Entity(
  tableName = "bills",
  indices = [Index(value = ["billNumber"], unique = true), Index(value = ["tableId"])],
)
data class BillEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val billNumber: String,
  val tableId: Long,
  val tableName: String,
  val status: BillStatus = BillStatus.OPEN,
  val subtotalMinor: Long = 0L,
  val discountMinor: Long = 0L,
  val discountLabel: String = "",
  val taxRateBps: Int = 0,
  val taxMinor: Long = 0L,
  val totalMinor: Long = 0L,
  val paidMinor: Long = 0L,
  val splitCount: Int = 1,
  val createdAt: Long = System.currentTimeMillis(),
  val closedAt: Long? = null,
  val updatedAt: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
)

@Entity(
  tableName = "orders",
  indices = [
    Index(value = ["orderNumber"], unique = true),
    Index(value = ["tableId"]),
    Index(value = ["billId"]),
    Index(value = ["clientRequestId"], unique = true),
  ],
)
data class OrderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val orderNumber: String,
  val clientRequestId: String,
  val tableId: Long,
  val tableName: String,
  val zoneName: String,
  val covers: Int,
  val waiterId: Long,
  val waiterName: String,
  val billId: Long? = null,
  val status: OrderStatus = OrderStatus.PENDING,
  val notes: String = "",
  val cancellationReason: String? = null,
  val subtotalMinor: Long = 0L,
  val totalMinor: Long = 0L,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
)

@Entity(
  tableName = "order_items",
  foreignKeys = [
    ForeignKey(
      entity = OrderEntity::class,
      parentColumns = ["id"],
      childColumns = ["orderId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["orderId"])],
)
data class OrderItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val orderId: Long,
  val productId: Long,
  val productName: String,
  val unitPriceMinor: Long,
  val quantity: Int,
  val selectedOptionsJson: String = "[]",
  val optionsExtraMinor: Long = 0L,
  val lineTotalMinor: Long,
  val comment: String = "",
)

@Entity(
  tableName = "order_history",
  foreignKeys = [
    ForeignKey(
      entity = OrderEntity::class,
      parentColumns = ["id"],
      childColumns = ["orderId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["orderId"])],
)
data class OrderHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val orderId: Long,
  val orderNumber: String,
  val action: String,
  val details: String,
  val performedByUserId: Long,
  val performedByUserName: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "payments",
  foreignKeys = [
    ForeignKey(
      entity = BillEntity::class,
      parentColumns = ["id"],
      childColumns = ["billId"],
      onDelete = ForeignKey.RESTRICT,
    )
  ],
  indices = [
    Index(value = ["transactionNumber"], unique = true),
    Index(value = ["billId"]),
    Index(value = ["idempotencyKey"], unique = true),
  ],
)
data class PaymentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val transactionNumber: String,
  val idempotencyKey: String,
  val billId: Long,
  val billNumber: String,
  val tableName: String,
  val orderNumbersSummary: String,
  val amountMinor: Long,
  val method: PaymentMethodType,
  val methodLabel: String,
  val referenceNote: String = "",
  val cashierId: Long,
  val cashierName: String,
  val createdAt: Long = System.currentTimeMillis(),
  val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
)

@Entity(
  tableName = "stock_movements",
  indices = [Index(value = ["productId"])],
)
data class StockMovementEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val productId: Long,
  val productName: String,
  val movementType: StockMovementType,
  val quantityDelta: Int,
  val previousStock: Int,
  val newStock: Int,
  val reason: String,
  val userId: Long,
  val userName: String,
  val createdAt: Long = System.currentTimeMillis(),
)
