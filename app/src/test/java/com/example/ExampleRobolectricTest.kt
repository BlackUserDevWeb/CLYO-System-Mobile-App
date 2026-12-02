package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.finance.MoneyCalculator
import com.example.domain.model.UserRole
import com.example.domain.security.RolePermissions
import com.example.security.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Clyosystem Mobile", appName)
  }

  @Test
  fun `password hashing verifies valid password and rejects wrong password`() {
    val hashed = PasswordHasher.hashPassword("SecretPos2026")
    assertTrue(PasswordHasher.verifyPassword("SecretPos2026", hashed.hashBase64, hashed.saltBase64))
    assertFalse(PasswordHasher.verifyPassword("WrongPass", hashed.hashBase64, hashed.saltBase64))
  }

  @Test
  fun `role permissions enforce strict separation`() {
    assertTrue(RolePermissions.canManageUsers(UserRole.ADMIN))
    assertFalse(RolePermissions.canManageUsers(UserRole.WAITER))
    assertFalse(RolePermissions.canManageUsers(UserRole.CASHIER))

    assertTrue(RolePermissions.canTakeOrders(UserRole.WAITER))
    assertFalse(RolePermissions.canManageBillsAndPayments(UserRole.WAITER))

    assertTrue(RolePermissions.canManageBillsAndPayments(UserRole.CASHIER))
    assertFalse(RolePermissions.canTakeOrders(UserRole.CASHIER))
    assertFalse(RolePermissions.canManageCatalogue(UserRole.CASHIER))
  }

  @Test
  fun `money calculator computes XOF taxes and split shares with zero rounding loss`() {
    val totals = MoneyCalculator.calculateBillTotals(
      subtotalMinor = 10_000_00L, // 10 000 FCFA
      discountMinor = 1_000_00L, // 1 000 FCFA discount
      taxRatePercent = 18.0,     // 18% TVA on 9 000 FCFA = 1 620 FCFA
      currencyCode = "XOF",
    )
    assertEquals(9_000_00L, totals.taxableBaseMinor)
    assertEquals(1_620_00L, totals.taxMinor)
    assertEquals(10_620_00L, totals.totalMinor)

    // Split 10 000 FCFA into 3 equal shares -> sum must equal 10 000 FCFA exactly
    val shares = MoneyCalculator.calculateSplitShares(
      remainingMinor = 10_000_00L,
      splitCount = 3,
      currencyCode = "XOF",
    )
    assertEquals(3, shares.size)
    assertEquals(10_000_00L, shares.sum())
    assertEquals(3_334_00L, shares[0])
    assertEquals(3_333_00L, shares[1])
    assertEquals(3_333_00L, shares[2])
  }
}
