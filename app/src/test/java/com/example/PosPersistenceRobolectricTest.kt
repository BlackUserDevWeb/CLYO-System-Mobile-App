package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ClyoDatabase
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RestaurantTableEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.ZoneEntity
import com.example.data.repository.OrderItemDraft
import com.example.data.repository.PosRepository
import com.example.domain.model.BillStatus
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethodType
import com.example.domain.model.RestaurantSettings
import com.example.domain.model.TableStatus
import com.example.domain.model.UserRole
import com.example.security.PasswordHasher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PosPersistenceRobolectricTest {

  private lateinit var db: ClyoDatabase
  private lateinit var posRepository: PosRepository
  private lateinit var waiter: UserEntity
  private lateinit var cashier: UserEntity
  private var tableId: Long = 0L
  private var productId: Long = 0L
  private val settings = RestaurantSettings(
    currencyCode = "XOF",
    currencySymbol = "FCFA",
    taxRatePercent = 0.0,
    autoDecrementStock = true,
  )

  @Before
  fun setup() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, ClyoDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    posRepository = PosRepository(db, db.orderBillDao(), db.zoneTableDao(), db.catalogueDao())

    val wHash = PasswordHasher.hashPassword("waiter123")
    val wId = db.userDao().insert(
      UserEntity(
        username = "serveur1",
        fullName = "Serveur Test",
        role = UserRole.WAITER,
        passwordHash = wHash.hashBase64,
        passwordSalt = wHash.saltBase64,
      )
    )
    waiter = db.userDao().getById(wId)!!

    val cHash = PasswordHasher.hashPassword("cashier123")
    val cId = db.userDao().insert(
      UserEntity(
        username = "caissier1",
        fullName = "Caissier Test",
        role = UserRole.CASHIER,
        passwordHash = cHash.hashBase64,
        passwordSalt = cHash.saltBase64,
      )
    )
    cashier = db.userDao().getById(cId)!!

    val zoneId = db.zoneTableDao().insertZone(ZoneEntity(name = "Salle"))
    tableId = db.zoneTableDao().insertTable(
      RestaurantTableEntity(zoneId = zoneId, name = "T1", capacity = 4)
    )
    val catId = db.catalogueDao().insertCategory(CategoryEntity(name = "Plats"))
    productId = db.catalogueDao().insertProduct(
      ProductEntity(
        categoryId = catId,
        name = "Poulet Braisé",
        priceMinor = 5_000_00L,
        isAvailable = true,
        trackStock = true,
        initialStock = 10,
        stockQuantity = 10,
      )
    )
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `order lifecycle updates table status, decrements stock, and closes table after multi-payment`() = runTest {
    val orderResult = posRepository.submitOrder(
      actor = waiter,
      tableId = tableId,
      covers = 2,
      items = listOf(
        OrderItemDraft(
          productId = productId,
          productName = "Poulet Braisé",
          unitPriceMinor = 5_000_00L,
          quantity = 2,
          selectedOptions = emptyList(),
          comment = "",
        )
      ),
      notes = "Service rapide",
      settings = settings,
      clientRequestId = "req-001",
    )
    assertTrue(orderResult.isSuccess)
    val orderId = orderResult.getOrThrow()

    // Table should now be OCCUPIED and stock decremented from 10 to 8
    assertEquals(TableStatus.OCCUPIED, db.zoneTableDao().getTableById(tableId)!!.status)
    assertEquals(8, db.catalogueDao().getProductById(productId)!!.stockQuantity)

    // Duplicate clientRequestId should return same order without double stock deduction
    val dupOrder = posRepository.submitOrder(
      actor = waiter,
      tableId = tableId,
      covers = 2,
      items = listOf(
        OrderItemDraft(productId, "Poulet Braisé", 5_000_00L, 2, emptyList(), "")
      ),
      notes = "",
      settings = settings,
      clientRequestId = "req-001",
    )
    assertEquals(orderId, dupOrder.getOrThrow())
    assertEquals(8, db.catalogueDao().getProductById(productId)!!.stockQuantity)

    // Request bill -> table flips to AWAITING_PAYMENT
    val billId = posRepository.requestBillForTable(waiter, tableId).getOrThrow()
    assertEquals(TableStatus.AWAITING_PAYMENT, db.zoneTableDao().getTableById(tableId)!!.status)

    // Waiter cannot record payment (RBAC check)
    val forbiddenPay = posRepository.recordPayment(
      actor = waiter,
      billId = billId,
      amountMinor = 10_000_00L,
      method = PaymentMethodType.CASH,
      settings = settings,
      referenceNote = "",
      idempotencyKey = "pay-forbidden",
    )
    assertTrue(forbiddenPay.isFailure)

    // Cashier pays 4000 FCFA (partial)
    val p1 = posRepository.recordPayment(
      actor = cashier,
      billId = billId,
      amountMinor = 4_000_00L,
      method = PaymentMethodType.CASH,
      settings = settings,
      referenceNote = "",
      idempotencyKey = "pay-1",
    )
    assertTrue(p1.isSuccess)
    assertEquals(BillStatus.PARTIALLY_PAID, db.orderBillDao().getBillById(billId)!!.status)
    assertEquals(TableStatus.AWAITING_PAYMENT, db.zoneTableDao().getTableById(tableId)!!.status)

    // Cashier pays remaining 6000 FCFA via Mobile Money
    val p2 = posRepository.recordPayment(
      actor = cashier,
      billId = billId,
      amountMinor = 6_000_00L,
      method = PaymentMethodType.MOBILE_MONEY,
      settings = settings,
      referenceNote = "MM-8891",
      idempotencyKey = "pay-2",
    )
    assertTrue(p2.isSuccess)

    // Bill is PAID and table is automatically AVAILABLE again
    val closedBill = db.orderBillDao().getBillById(billId)!!
    assertEquals(BillStatus.PAID, closedBill.status)
    assertNotNull(closedBill.closedAt)
    assertEquals(TableStatus.AVAILABLE, db.zoneTableDao().getTableById(tableId)!!.status)
  }

  @Test
  fun `cancelling order restores stock, logs history, and frees table`() = runTest {
    val orderId = posRepository.submitOrder(
      actor = waiter,
      tableId = tableId,
      covers = 2,
      items = listOf(
        OrderItemDraft(productId, "Poulet Braisé", 5_000_00L, 3, emptyList(), "")
      ),
      notes = "",
      settings = settings,
      clientRequestId = "req-cancel-1",
    ).getOrThrow()

    assertEquals(7, db.catalogueDao().getProductById(productId)!!.stockQuantity)

    val cancelRes = posRepository.cancelOrder(waiter, orderId, "Client parti", settings)
    assertTrue(cancelRes.isSuccess)
    assertEquals(10, db.catalogueDao().getProductById(productId)!!.stockQuantity)
    assertEquals(TableStatus.AVAILABLE, db.zoneTableDao().getTableById(tableId)!!.status)

    val details = posRepository.observeOrder(orderId).first()!!
    assertEquals(OrderStatus.CANCELLED, details.order.status)
    assertEquals(2, details.history.size) // CREATION + ANNULATION
  }

  @Test
  fun `file-backed Room database persists users, orders, and payments across restart`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbName = "restart_verify_clyo.db"
    context.deleteDatabase(dbName)

    val db1 = Room.databaseBuilder(context, ClyoDatabase::class.java, dbName)
      .allowMainThreadQueries()
      .build()
    val repo1 = PosRepository(db1, db1.orderBillDao(), db1.zoneTableDao(), db1.catalogueDao())

    val h = PasswordHasher.hashPassword("admin123")
    val adminId = db1.userDao().insert(
      UserEntity(
        username = "patron",
        fullName = "Patron Test",
        role = UserRole.ADMIN,
        passwordHash = h.hashBase64,
        passwordSalt = h.saltBase64,
      )
    )
    val admin = db1.userDao().getById(adminId)!!
    val zId = db1.zoneTableDao().insertZone(ZoneEntity(name = "Terrasse"))
    val tId = db1.zoneTableDao().insertTable(RestaurantTableEntity(zoneId = zId, name = "Ter-1", capacity = 4))
    val cId = db1.catalogueDao().insertCategory(CategoryEntity(name = "Boissons"))
    val pId = db1.catalogueDao().insertProduct(
      ProductEntity(categoryId = cId, name = "Bissap", priceMinor = 1_500_00L, isAvailable = true)
    )

    val orderId = repo1.submitOrder(
      actor = admin,
      tableId = tId,
      covers = 2,
      items = listOf(OrderItemDraft(pId, "Bissap", 1_500_00L, 2, emptyList(), "")),
      notes = "",
      settings = settings,
      clientRequestId = "restart-req-1",
    ).getOrThrow()
    val billId = db1.orderBillDao().getActiveBillForTable(tId)!!.id
    repo1.recordPayment(admin, billId, 3_000_00L, PaymentMethodType.CASH, settings, "", "restart-pay-1").getOrThrow()
    db1.close()

    // Reopen database simulating app restart
    val db2 = Room.databaseBuilder(context, ClyoDatabase::class.java, dbName)
      .allowMainThreadQueries()
      .build()
    assertEquals("patron", db2.userDao().getById(adminId)?.username)
    assertEquals(OrderStatus.PENDING, db2.orderBillDao().getOrderById(orderId)?.status)
    assertEquals(BillStatus.PAID, db2.orderBillDao().getBillById(billId)?.status)
    assertEquals(TableStatus.AVAILABLE, db2.zoneTableDao().getTableById(tId)?.status)
    assertEquals(1, db2.orderBillDao().getPaymentsForBill(billId).size)
    db2.close()
    context.deleteDatabase(dbName)
  }
}
