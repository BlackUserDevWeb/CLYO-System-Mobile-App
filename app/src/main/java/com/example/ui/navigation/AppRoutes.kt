package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object RouteDashboard

@Serializable
object RouteTables

@Serializable
data class RouteOrderTaking(
  val tableId: Long = -1L,
  val orderId: Long = -1L,
)

@Serializable
object RouteOrders

@Serializable
data class RouteOrderDetail(val orderId: Long)

@Serializable
object RouteBills

@Serializable
data class RouteBillDetail(val billId: Long)

@Serializable
object RouteCatalogue

@Serializable
object RouteMore

@Serializable
object RouteHistory

@Serializable
object RouteStocks

@Serializable
object RouteStatistics

@Serializable
object RouteUsers

@Serializable
object RouteManageTables

@Serializable
object RouteSettings
