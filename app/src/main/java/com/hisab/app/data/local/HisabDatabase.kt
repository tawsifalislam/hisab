package com.hisab.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.hisab.app.data.local.dao.CashSessionDao
import com.hisab.app.data.local.dao.CustomerDao
import com.hisab.app.data.local.dao.ExpenseDao
import com.hisab.app.data.local.dao.HalkhataDao
import com.hisab.app.data.local.dao.LedgerDao
import com.hisab.app.data.local.dao.SaleDao
import com.hisab.app.data.local.dao.SettingsDao
import com.hisab.app.data.local.dao.SupplierDao
import com.hisab.app.data.local.dao.SupplierEntryDao
import com.hisab.app.data.local.dao.SyncTombstoneDao
import com.hisab.app.data.local.entity.CashSession
import com.hisab.app.data.local.entity.Customer
import com.hisab.app.data.local.entity.Expense
import com.hisab.app.data.local.entity.HalkhataEvent
import com.hisab.app.data.local.entity.LedgerEntry
import com.hisab.app.data.local.entity.Sale
import com.hisab.app.data.local.entity.Settings
import com.hisab.app.data.local.entity.Supplier
import com.hisab.app.data.local.entity.SupplierEntry
import com.hisab.app.data.local.entity.SyncTombstone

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
        Settings::class,
        SyncTombstone::class
    ],
    version = 4,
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
    abstract fun syncTombstoneDao(): SyncTombstoneDao

    companion object {
        @Volatile
        private var INSTANCE: HisabDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val tables = listOf(
                    "customers", "ledger_entries", "sales", "expenses", "suppliers",
                    "supplier_entries", "cash_sessions", "halkhata_events"
                )
                tables.forEach { table ->
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN ownerId TEXT NOT NULL DEFAULT 'local'")
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN syncId TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("UPDATE `$table` SET syncId=lower(hex(randomblob(16)))")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_${table}_ownerId` ON `$table` (ownerId)")
                }
                db.execSQL("ALTER TABLE settings RENAME TO settings_legacy")
                db.execSQL(
                    """CREATE TABLE settings (
                        ownerId TEXT NOT NULL,
                        shopName TEXT NOT NULL,
                        shopAddress TEXT NOT NULL,
                        shopPhone TEXT NOT NULL,
                        messageTemplate TEXT NOT NULL,
                        halkhataTemplate TEXT NOT NULL,
                        pinHash TEXT,
                        updatedAt INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(ownerId)
                    )""".trimIndent()
                )
                db.execSQL(
                    """INSERT INTO settings (ownerId, shopName, shopAddress, shopPhone, messageTemplate, halkhataTemplate, pinHash, updatedAt)
                        SELECT 'local', shopName, shopAddress, shopPhone, messageTemplate, halkhataTemplate, pinHash, 0
                        FROM settings_legacy WHERE id=1""".trimIndent()
                )
                db.execSQL("DROP TABLE settings_legacy")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE sync_tombstones (
                        ownerId TEXT NOT NULL,
                        tableName TEXT NOT NULL,
                        recordId TEXT NOT NULL,
                        deletedAt INTEGER NOT NULL,
                        PRIMARY KEY(ownerId, tableName, recordId)
                    )""".trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sales ADD COLUMN product TEXT")
                db.execSQL("ALTER TABLE ledger_entries ADD COLUMN product TEXT")
            }
        }

        fun getInstance(context: Context): HisabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HisabDatabase::class.java,
                    "hisab.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build().also { INSTANCE = it }
            }
        }
    }
}
