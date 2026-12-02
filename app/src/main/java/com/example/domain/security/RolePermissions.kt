package com.example.domain.security

import com.example.domain.model.UserRole

object RolePermissions {
  fun canManageUsers(role: UserRole): Boolean = role == UserRole.ADMIN

  fun canManageCatalogue(role: UserRole): Boolean = role == UserRole.ADMIN

  fun canManageZonesAndTables(role: UserRole): Boolean = role == UserRole.ADMIN

  fun canManageStocks(role: UserRole): Boolean = role == UserRole.ADMIN

  fun canViewStatistics(role: UserRole): Boolean = role == UserRole.ADMIN

  fun canEditRestaurantSettings(role: UserRole): Boolean = role == UserRole.ADMIN

  fun canTakeOrders(role: UserRole): Boolean = role == UserRole.ADMIN || role == UserRole.WAITER

  fun canModifyOrders(role: UserRole): Boolean = role == UserRole.ADMIN || role == UserRole.WAITER

  fun canCancelOrders(role: UserRole): Boolean = role == UserRole.ADMIN || role == UserRole.WAITER

  fun canUpdateOrderStatus(role: UserRole): Boolean = role == UserRole.ADMIN || role == UserRole.WAITER

  fun canRequestBill(role: UserRole): Boolean =
    role == UserRole.ADMIN || role == UserRole.WAITER || role == UserRole.CASHIER

  fun canManageBillsAndPayments(role: UserRole): Boolean =
    role == UserRole.ADMIN || role == UserRole.CASHIER

  fun canViewTransactionHistory(role: UserRole): Boolean =
    role == UserRole.ADMIN || role == UserRole.CASHIER
}
