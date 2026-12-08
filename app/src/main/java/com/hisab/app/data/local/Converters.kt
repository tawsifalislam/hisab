package com.hisab.app.data.local

import androidx.room.TypeConverter
import com.hisab.app.data.local.entity.EntryType
import com.hisab.app.data.local.entity.ExpenseCategory
import com.hisab.app.data.local.entity.PaymentMethod
import com.hisab.app.data.local.entity.SupplierEntryType

class Converters {
    @TypeConverter
    fun fromEntryType(value: EntryType): String = value.name

    @TypeConverter
    fun toEntryType(value: String): EntryType = EntryType.valueOf(value)

    @TypeConverter
    fun fromPaymentMethod(value: PaymentMethod): String = value.name

    @TypeConverter
    fun toPaymentMethod(value: String): PaymentMethod = PaymentMethod.valueOf(value)

    @TypeConverter
    fun fromExpenseCategory(value: ExpenseCategory): String = value.name

    @TypeConverter
    fun toExpenseCategory(value: String): ExpenseCategory = ExpenseCategory.valueOf(value)

    @TypeConverter
    fun fromSupplierEntryType(value: SupplierEntryType): String = value.name

    @TypeConverter
    fun toSupplierEntryType(value: String): SupplierEntryType = SupplierEntryType.valueOf(value)
}
