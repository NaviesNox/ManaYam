package com.manayam.app.data.local.entity

import androidx.room.TypeConverter
import com.manayam.app.core.model.ChannelType
import com.manayam.app.core.model.ExpenseCategory
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.StockMovementType

class ManaYamTypeConverters {
    @TypeConverter
    fun fromChannelType(value: ChannelType): String = value.name

    @TypeConverter
    fun toChannelType(value: String): ChannelType = enumValueOf(value)

    @TypeConverter
    fun fromOrderKind(value: OrderKind): String = value.name

    @TypeConverter
    fun toOrderKind(value: String): OrderKind = enumValueOf(value)

    @TypeConverter
    fun fromPaymentStatus(value: PaymentStatus): String = value.name

    @TypeConverter
    fun toPaymentStatus(value: String): PaymentStatus = enumValueOf(value)

    @TypeConverter
    fun fromFulfillmentStatus(value: FulfillmentStatus): String = value.name

    @TypeConverter
    fun toFulfillmentStatus(value: String): FulfillmentStatus = enumValueOf(value)

    @TypeConverter
    fun fromExpenseCategory(value: ExpenseCategory): String = value.name

    @TypeConverter
    fun toExpenseCategory(value: String): ExpenseCategory = enumValueOf(value)

    @TypeConverter
    fun fromStockMovementType(value: StockMovementType): String = value.name

    @TypeConverter
    fun toStockMovementType(value: String): StockMovementType = enumValueOf(value)
}
