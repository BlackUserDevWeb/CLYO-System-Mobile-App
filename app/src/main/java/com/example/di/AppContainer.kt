package com.example.di

import android.content.Context
import com.example.data.local.ClyoDatabase
import com.example.data.preferences.RestaurantPreferencesRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.PosRepository
import com.example.data.repository.RestaurantRepository

class AppContainer(context: Context) {
  val database: ClyoDatabase = ClyoDatabase.getInstance(context)
  val preferencesRepository: RestaurantPreferencesRepository =
    RestaurantPreferencesRepository(context.applicationContext)

  val authRepository: AuthRepository = AuthRepository(
    userDao = database.userDao(),
    preferencesRepository = preferencesRepository,
  )

  val restaurantRepository: RestaurantRepository = RestaurantRepository(
    database = database,
    userDao = database.userDao(),
    zoneTableDao = database.zoneTableDao(),
    catalogueDao = database.catalogueDao(),
    orderBillDao = database.orderBillDao(),
    preferencesRepository = preferencesRepository,
  )

  val posRepository: PosRepository = PosRepository(
    database = database,
    orderBillDao = database.orderBillDao(),
    zoneTableDao = database.zoneTableDao(),
    catalogueDao = database.catalogueDao(),
  )
}
