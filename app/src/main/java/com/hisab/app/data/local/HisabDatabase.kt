package com.hisab.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.hisab.app.data.local.dao.CashSessionDao
import com.hisab.app.data.local.dao.CustomerDao
import com.hisab.app.data.local.dao.ExpenseDao
import com.hisab.app.data.local.dao.HalkhataDao
import com.hisab.app.data.local.dao.LedgerDao
import com.hisab.app.data.local.dao.SaleDao
import com.hisab.app.data.local.dao.SettingsDao
import com.hisab.app.data.local.dao.SupplierDao
import com.hisab.app.data.local.dao.SupplierEntryDao
import com.hisab.app.data.local.entity.CashSession
import com.hisab.app.data.local.entity.Customer
import com.hisab.app.data.local.entity.Expense
import com.hisab.app.data.local.entity.HalkhataEvent
import com.hisab.app.data.local.entity.LedgerEntry
import com.hisab.app.data.local.entity.Sale
import com.hisab.app.data.local.entity.Settings
import com.hisab.app.data.local.entity.Supplier
import com.hisab.app.data.local.entity.SupplierEntry

@Database(
    entities = [
        Customer::class,
        LedgerEntry::class,
        Sale::class,
        Expense::class,
        Supplier::class,
        SupplierEntry::class,
        CashSession::class,
        HalkhataEvent::class,
        Settings::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class HisabDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun ledgerDao(): LedgerDao
    abstract fun saleDao(): SaleDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun supplierDao(): SupplierDao
    abstract fun supplierEntryDao(): SupplierEntryDao
    abstract fun cashSessionDao(): CashSessionDao
    abstract fun halkhataDao(): HalkhataDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile
        private var INSTANCE: HisabDatabase? = null

        fun getInstance(context: Context): HisabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HisabDatabase::class.java,
                    "hisab.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
