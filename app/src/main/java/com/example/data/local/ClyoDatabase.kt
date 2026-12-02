package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.local.dao.CatalogueDao
import com.example.data.local.dao.OrderBillDao
import com.example.data.local.dao.UserDao
import com.example.data.local.dao.ZoneTableDao
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderHistoryEntity
import com.example.data.local.entity.OrderItemEntity
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.ProductOptionEntity
import com.example.data.local.entity.RestaurantTableEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.ZoneEntity

@Database(
  entities = [
    UserEntity::class,
    ZoneEntity::class,
    RestaurantTableEntity::class,
    CategoryEntity::class,
    ProductEntity::class,
    ProductOptionEntity::class,
    BillEntity::class,
    OrderEntity::class,
    OrderItemEntity::class,
    OrderHistoryEntity::class,
    PaymentEntity::class,
    StockMovementEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
@TypeConverters(RoomConverters::class)
abstract class ClyoDatabase : RoomDatabase() {
  abstract fun userDao(): UserDao
  abstract fun zoneTableDao(): ZoneTableDao
  abstract fun catalogueDao(): CatalogueDao
  abstract fun orderBillDao(): OrderBillDao

  companion object {
    const val DATABASE_NAME = "clyosystem_mobile.db"

    @Volatile
    private var INSTANCE: ClyoDatabase? = null

    fun getInstance(context: Context): ClyoDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          ClyoDatabase::class.java,
          DATABASE_NAME,
        ).build().also { INSTANCE = it }
      }
    }
  }
}
