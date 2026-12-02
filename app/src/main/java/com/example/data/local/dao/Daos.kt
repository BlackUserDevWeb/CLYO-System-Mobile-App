package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BillWithPayments
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderHistoryEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.OrderWithDetails
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.ProductOptionEntity
import com.example.data.local.entity.ProductWithOptions
import com.example.data.local.entity.RestaurantTableEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.ZoneEntity
import com.example.domain.model.TableStatus
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
  @Query("SELECT * FROM users ORDER BY role ASC, fullName ASC")
  fun observeAllUsers(): Flow<List<UserEntity>>

  @Query("SELECT COUNT(*) FROM users")
  fun observeUserCount(): Flow<Int>

  @Query("SELECT COUNT(*) FROM users WHERE isDemo = 1")
  fun observeDemoUserCount(): Flow<Int>

  @Query("SELECT COUNT(*) FROM users")
  suspend fun getUserCount(): Int

  @Query("SELECT COUNT(*) FROM users WHERE role = :role AND isActive = 1")
  suspend fun countActiveByRole(role: UserRole): Int

  @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): UserEntity?

  @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
  fun observeById(id: Long): Flow<UserEntity?>

  @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
  suspend fun getByUsername(username: String): UserEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(user: UserEntity): Long

  @Update
  suspend fun update(user: UserEntity)

  @Query("DELETE FROM users WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM users WHERE isDemo = 1")
  suspend fun deleteDemoUsers()
}

@Dao
interface ZoneTableDao {
  @Query("SELECT * FROM zones ORDER BY sortOrder ASC, name ASC")
  fun observeZones(): Flow<List<ZoneEntity>>

  @Query("SELECT * FROM restaurant_tables ORDER BY name ASC")
  fun observeTables(): Flow<List<RestaurantTableEntity>>

  @Query("SELECT * FROM zones WHERE id = :id LIMIT 1")
  suspend fun getZoneById(id: Long): ZoneEntity?

  @Query("SELECT * FROM restaurant_tables WHERE id = :id LIMIT 1")
  suspend fun getTableById(id: Long): RestaurantTableEntity?

  @Query("SELECT COUNT(*) FROM restaurant_tables WHERE zoneId = :zoneId")
  suspend fun countTablesInZone(zoneId: Long): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertZone(zone: ZoneEntity): Long

  @Update
  suspend fun updateZone(zone: ZoneEntity)

  @Delete
  suspend fun deleteZone(zone: ZoneEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTable(table: RestaurantTableEntity): Long

  @Update
  suspend fun updateTable(table: RestaurantTableEntity)

  @Query("DELETE FROM restaurant_tables WHERE id = :id")
  suspend fun deleteTableById(id: Long)

  @Query("UPDATE restaurant_tables SET status = :status, updatedAt = :updatedAt WHERE id = :tableId")
  suspend fun updateTableStatus(tableId: Long, status: TableStatus, updatedAt: Long = System.currentTimeMillis())

  @Query("DELETE FROM restaurant_tables WHERE isDemo = 1")
  suspend fun deleteDemoTables()

  @Query("DELETE FROM zones WHERE isDemo = 1")
  suspend fun deleteDemoZones()
}

@Dao
interface CatalogueDao {
  @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
  fun observeCategories(): Flow<List<CategoryEntity>>

  @Transaction
  @Query("SELECT * FROM products ORDER BY name ASC")
  fun observeProductsWithOptions(): Flow<List<ProductWithOptions>>

  @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC LIMIT 300")
  fun observeStockMovements(): Flow<List<StockMovementEntity>>

  @Query("SELECT COUNT(*) FROM products WHERE categoryId = :categoryId")
  suspend fun countProductsInCategory(categoryId: Long): Int

  @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
  suspend fun getProductById(id: Long): ProductEntity?

  @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
  suspend fun getCategoryById(id: Long): CategoryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCategory(category: CategoryEntity): Long

  @Update
  suspend fun updateCategory(category: CategoryEntity)

  @Query("DELETE FROM categories WHERE id = :id")
  suspend fun deleteCategoryById(id: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertProduct(product: ProductEntity): Long

  @Update
  suspend fun updateProduct(product: ProductEntity)

  @Query("DELETE FROM products WHERE id = :id")
  suspend fun deleteProductById(id: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOptions(options: List<ProductOptionEntity>)

  @Query("DELETE FROM product_options WHERE productId = :productId")
  suspend fun deleteOptionsForProduct(productId: Long)

  @Query("UPDATE products SET stockQuantity = :newStock, updatedAt = :updatedAt WHERE id = :productId")
  suspend fun updateProductStock(productId: Long, newStock: Int, updatedAt: Long = System.currentTimeMillis())

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStockMovement(movement: StockMovementEntity): Long

  @Query("DELETE FROM products WHERE isDemo = 1")
  suspend fun deleteDemoProducts()

  @Query("DELETE FROM categories WHERE isDemo = 1")
  suspend fun deleteDemoCategories()
}

@Dao
interface OrderBillDao {
  @Transaction
  @Query("SELECT * FROM orders ORDER BY createdAt DESC")
  fun observeOrdersWithDetails(): Flow<List<OrderWithDetails>>

  @Transaction
  @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
  fun observeOrderWithDetails(orderId: Long): Flow<OrderWithDetails?>

  @Transaction
  @Query("SELECT * FROM bills ORDER BY createdAt DESC")
  fun observeBillsWithPayments(): Flow<List<BillWithPayments>>

  @Transaction
  @Query("SELECT * FROM bills WHERE id = :billId LIMIT 1")
  fun observeBillWithPayments(billId: Long): Flow<BillWithPayments?>

  @Query("SELECT * FROM payments ORDER BY createdAt DESC")
  fun observePayments(): Flow<List<PaymentEntity>>

  @Query("SELECT * FROM order_items")
  fun observeAllOrderItems(): Flow<List<OrderItemEntity>>

  @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
  suspend fun getOrderById(id: Long): OrderEntity?

  @Query("SELECT * FROM orders WHERE clientRequestId = :clientRequestId LIMIT 1")
  suspend fun findOrderByClientRequestId(clientRequestId: String): OrderEntity?

  @Query("SELECT * FROM orders WHERE tableId = :tableId AND status != 'CANCELLED' ORDER BY createdAt ASC")
  suspend fun getNonCancelledOrdersForTable(tableId: Long): List<OrderEntity>

  @Query("SELECT * FROM orders WHERE billId = :billId")
  suspend fun getOrdersForBill(billId: Long): List<OrderEntity>

  @Query("SELECT * FROM order_items WHERE orderId = :orderId")
  suspend fun getItemsForOrder(orderId: Long): List<OrderItemEntity>

  @Query("SELECT * FROM bills WHERE tableId = :tableId AND status NOT IN ('PAID', 'CANCELLED') LIMIT 1")
  suspend fun getActiveBillForTable(tableId: Long): BillEntity?

  @Query("SELECT * FROM bills WHERE id = :billId LIMIT 1")
  suspend fun getBillById(billId: Long): BillEntity?

  @Query("SELECT * FROM payments WHERE idempotencyKey = :key LIMIT 1")
  suspend fun findPaymentByIdempotencyKey(key: String): PaymentEntity?

  @Query("SELECT * FROM payments WHERE billId = :billId")
  suspend fun getPaymentsForBill(billId: Long): List<PaymentEntity>

  @Query("SELECT COUNT(*) FROM orders")
  suspend fun countOrders(): Int

  @Query("SELECT COUNT(*) FROM bills")
  suspend fun countBills(): Int

  @Query("SELECT COUNT(*) FROM payments")
  suspend fun countPayments(): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertOrder(order: OrderEntity): Long

  @Update
  suspend fun updateOrder(order: OrderEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOrderItems(items: List<OrderItemEntity>)

  @Query("DELETE FROM order_items WHERE orderId = :orderId")
  suspend fun deleteOrderItems(orderId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOrderHistory(history: OrderHistoryEntity): Long

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertBill(bill: BillEntity): Long

  @Update
  suspend fun updateBill(bill: BillEntity)

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertPayment(payment: PaymentEntity): Long

  @Query("SELECT COUNT(*) FROM orders WHERE tableId = :tableId")
  suspend fun countOrdersForTable(tableId: Long): Int

  @Query("SELECT COUNT(*) FROM order_items WHERE productId = :productId")
  suspend fun countOrderItemsForProduct(productId: Long): Int
}
