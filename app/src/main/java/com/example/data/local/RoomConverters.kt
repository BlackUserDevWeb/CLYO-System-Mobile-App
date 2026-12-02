package com.example.data.local

import androidx.room.TypeConverter
import com.example.domain.model.BillStatus
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethodType
import com.example.domain.model.StockMovementType
import com.example.domain.model.SyncStatus
import com.example.domain.model.TableStatus
import com.example.domain.model.UserRole

class RoomConverters {
  @TypeConverter fun fromUserRole(value: UserRole): String = value.name
  @TypeConverter fun toUserRole(value: String): UserRole = UserRole.valueOf(value)

  @TypeConverter fun fromTableStatus(value: TableStatus): String = value.name
  @TypeConverter fun toTableStatus(value: String): TableStatus = TableStatus.valueOf(value)

  @TypeConverter fun fromOrderStatus(value: OrderStatus): String = value.name
  @TypeConverter fun toOrderStatus(value: String): OrderStatus = OrderStatus.valueOf(value)

  @TypeConverter fun fromBillStatus(value: BillStatus): String = value.name
  @TypeConverter fun toBillStatus(value: String): BillStatus = BillStatus.valueOf(value)

  @TypeConverter fun fromPaymentMethodType(value: PaymentMethodType): String = value.name
  @TypeConverter fun toPaymentMethodType(value: String): PaymentMethodType = PaymentMethodType.valueOf(value)

  @TypeConverter fun fromStockMovementType(value: StockMovementType): String = value.name
  @TypeConverter fun toStockMovementType(value: String): StockMovementType = StockMovementType.valueOf(value)

  @TypeConverter fun fromSyncStatus(value: SyncStatus): String = value.name
  @TypeConverter fun toSyncStatus(value: String): SyncStatus = SyncStatus.valueOf(value)
}
