package com.hisab.app.data.repository

import androidx.room.withTransaction
import com.hisab.app.data.local.HisabDatabase
import com.hisab.app.data.local.entity.*
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.auth.auth
import com.hisab.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CloudCustomer(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    val name: String,
    val phone: String,
    val village: String,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long
)

@Serializable
data class CloudLedger(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("customer_id") val customerId: String,
    val date: Long,
    val type: String,
    val amount: Double,
    val description: String,
    val product: String? = null,
    @SerialName("payment_method") val paymentMethod: String,
    @SerialName("updated_at") val updatedAt: Long
)

@Serializable
data class CloudSupplier(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    val name: String,
    val phone: String,
    val village: String,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long
)

@Serializable
data class CloudDena(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("supplier_id") val supplierId: String,
    val date: Long,
    val type: String,
    val amount: Double,
    val description: String,
    @SerialName("payment_method") val paymentMethod: String,
    @SerialName("updated_at") val updatedAt: Long
)

@Serializable
data class CloudSale(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    val date: Long,
    val amount: Double,
    @SerialName("is_baki") val isBaki: Boolean,
    @SerialName("customer_id") val customerId: String? = null,
    val description: String,
    val product: String? = null,
    @SerialName("updated_at") val updatedAt: Long
)

@Serializable
data class CloudExpense(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    val date: Long,
    val amount: Double,
    val description: String,
    val category: String,
    @SerialName("updated_at") val updatedAt: Long
)

@Serializable
data class CloudCashSession(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    val date: Long,
    @SerialName("expected_cash") val expectedCash: Double,
    @SerialName("actual_cash") val actualCash: Double,
    @SerialName("updated_at") val updatedAt: Long
)

@Serializable
data class CloudHalkhata(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    val date: Long,
    @SerialName("discount_percent") val discountPercent: Double,
    @SerialName("carry_forward") val carryForward: Boolean,
    val note: String,
    @SerialName("updated_at") val updatedAt: Long
)

@Serializable
data class CloudSettings(
    @SerialName("owner_id") val ownerId: String,
    @SerialName("shop_name") val shopName: String,
    @SerialName("shop_address") val shopAddress: String,
    @SerialName("shop_phone") val shopPhone: String,
    @SerialName("message_template") val messageTemplate: String,
    @SerialName("halkhata_template") val halkhataTemplate: String,
    @SerialName("updated_at") val updatedAt: Long
)

@Serializable
data class CloudTombstone(
    @SerialName("owner_id") val ownerId: String,
    @SerialName("table_name") val tableName: String,
    @SerialName("record_id") val recordId: String,
    @SerialName("deleted_at") val deletedAt: Long
)

@Serializable
data class RestoreRequest(
    val id: String = "",
    @SerialName("user_id") val userId: String,
    val name: String,
    @SerialName("shop_name") val shopName: String,
    val phone: String,
    @SerialName("whatsapp_number") val whatsappNumber: String,
    @SerialName("contact_number") val contactNumber: String,
    @SerialName("recovery_email") val recoveryEmail: String,
    val address: String = "",
    val status: String = "pending",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class RestoreSnapshot(
    val customers: List<CloudCustomer>,
    val ledger: List<CloudLedger>,
    val suppliers: List<CloudSupplier>,
    val dena: List<CloudDena>,
    val sales: List<CloudSale>,
    val expenses: List<CloudExpense>,
    val cashSessions: List<CloudCashSession>,
    val halkhataEvents: List<CloudHalkhata>,
    val settings: List<CloudSettings>,
    val tombstones: List<CloudTombstone> = emptyList()
) {
    val totalRows: Int
        get() = customers.size + ledger.size + suppliers.size + dena.size +
            sales.size + expenses.size + cashSessions.size + halkhataEvents.size + settings.size
}

class CloudSyncRepository(
    private val supabase: SupabaseClient,
    private val database: HisabDatabase
) {
    suspend fun claimLegacyLocalData(ownerId: String) {
        database.withTransaction {
            database.customerDao().transferOwner("local", ownerId)
            database.ledgerDao().transferOwner("local", ownerId)
            database.saleDao().transferOwner("local", ownerId)
            database.expenseDao().transferOwner("local", ownerId)
            database.supplierDao().transferOwner("local", ownerId)
            database.supplierEntryDao().transferOwner("local", ownerId)
            database.cashSessionDao().transferOwner("local", ownerId)
            database.halkhataDao().transferOwner("local", ownerId)
            database.settingsDao().transferOwner("local", ownerId)
        }
    }

    suspend fun download(ownerId: String): RestoreSnapshot {
        val remoteTombstones = readOwned<CloudTombstone>("sync_tombstones", ownerId)
        val localTombstones = database.syncTombstoneDao().getAllForOwner(ownerId).map {
            CloudTombstone(ownerId, it.tableName, it.recordId, it.deletedAt)
        }
        val tombstones = (remoteTombstones + localTombstones)
            .distinctBy { Triple(it.ownerId, it.tableName, it.recordId) }
        val deleted = tombstones.map { it.tableName to it.recordId }.toSet()
        return RestoreSnapshot(
            customers = readOwned<CloudCustomer>("customers", ownerId).filterNot { "customers" to it.id in deleted },
            ledger = readOwned<CloudLedger>("baki_ledger_entries", ownerId).filterNot { "baki_ledger_entries" to it.id in deleted },
            suppliers = readOwned<CloudSupplier>("suppliers", ownerId).filterNot { "suppliers" to it.id in deleted },
            dena = readOwned<CloudDena>("dena_entries", ownerId).filterNot { "dena_entries" to it.id in deleted },
            sales = readOwned<CloudSale>("sales", ownerId).filterNot { "sales" to it.id in deleted },
            expenses = readOwned<CloudExpense>("expenses", ownerId).filterNot { "expenses" to it.id in deleted },
            cashSessions = readOwned<CloudCashSession>("cash_sessions", ownerId).filterNot { "cash_sessions" to it.id in deleted },
            halkhataEvents = readOwned<CloudHalkhata>("halkhata_events", ownerId).filterNot { "halkhata_events" to it.id in deleted },
            settings = readOwned<CloudSettings>("settings", ownerId),
            tombstones = tombstones
        )
    }

    suspend fun uploadLocal(ownerId: String, remote: RestoreSnapshot? = null) {
        val customerDao = database.customerDao()
        val ledgerDao = database.ledgerDao()
        val supplierDao = database.supplierDao()
        val denaDao = database.supplierEntryDao()
        val saleDao = database.saleDao()
        val expenseDao = database.expenseDao()
        val customerIds = customerDao.getAllOnce(ownerId).associate { it.id to it.syncId }
        val supplierIds = supplierDao.getAllOnce(ownerId).associate { it.id to it.syncId }
        val customerTimes = remote?.customers?.associate { it.id to it.updatedAt }.orEmpty()
        val ledgerTimes = remote?.ledger?.associate { it.id to it.updatedAt }.orEmpty()
        val supplierTimes = remote?.suppliers?.associate { it.id to it.updatedAt }.orEmpty()
        val denaTimes = remote?.dena?.associate { it.id to it.updatedAt }.orEmpty()
        val saleTimes = remote?.sales?.associate { it.id to it.updatedAt }.orEmpty()
        val expenseTimes = remote?.expenses?.associate { it.id to it.updatedAt }.orEmpty()
        val cashSessionTimes = remote?.cashSessions?.associate { it.id to it.updatedAt }.orEmpty()
        val halkhataTimes = remote?.halkhataEvents?.associate { it.id to it.updatedAt }.orEmpty()

        upsert("customers", customerDao.getAllOnce(ownerId).filter {
            customerTimes[it.syncId]?.let { updated -> it.updatedAt >= updated } ?: true
        }.map {
            CloudCustomer(it.syncId, ownerId, it.name, it.phone, it.village, it.createdAt, it.updatedAt)
        }, "owner_id,id")
        upsert("suppliers", supplierDao.getAllOnce(ownerId).filter {
            supplierTimes[it.syncId]?.let { updated -> it.updatedAt >= updated } ?: true
        }.map {
            CloudSupplier(it.syncId, ownerId, it.name, it.phone, it.village, it.createdAt, it.updatedAt)
        }, "owner_id,id")
        upsert("baki_ledger_entries", ledgerDao.getAllOnce(ownerId).filter {
            ledgerTimes[it.syncId]?.let { updated -> it.updatedAt >= updated } ?: true
        }.map { entry ->
            val customerId = customerIds[entry.customerId]
                ?: error("Ledger entry references a customer outside the active account.")
            CloudLedger(entry.syncId, ownerId, customerId, entry.date, entry.type.name, entry.amount,
                entry.description, entry.product, entry.paymentMethod.name, entry.updatedAt)
        }, "owner_id,id")
        upsert("dena_entries", denaDao.getAllOnce(ownerId).filter {
            denaTimes[it.syncId]?.let { updated -> it.updatedAt >= updated } ?: true
        }.map { entry ->
            val supplierId = supplierIds[entry.supplierId]
                ?: error("Supplier entry references a supplier outside the active account.")
            CloudDena(entry.syncId, ownerId, supplierId, entry.date, entry.type.name, entry.amount,
                entry.description, entry.paymentMethod.name, entry.updatedAt)
        }, "owner_id,id")
        upsert("sales", saleDao.getAllOnce(ownerId).filter {
            saleTimes[it.syncId]?.let { updated -> it.updatedAt >= updated } ?: true
        }.map { sale ->
            CloudSale(sale.syncId, ownerId, sale.date, sale.amount, sale.isBaki,
                sale.customerId?.let(customerIds::get), sale.description, sale.product, sale.updatedAt)
        }, "owner_id,id")
        upsert("expenses", expenseDao.getAllOnce(ownerId).filter {
            expenseTimes[it.syncId]?.let { updated -> it.updatedAt >= updated } ?: true
        }.map {
            CloudExpense(it.syncId, ownerId, it.date, it.amount, it.description, it.category.name, it.updatedAt)
        }, "owner_id,id")
        upsert("cash_sessions", database.cashSessionDao().getAllOnce(ownerId).filter {
            cashSessionTimes[it.syncId]?.let { updated -> it.updatedAt >= updated } ?: true
        }.map {
            CloudCashSession(it.syncId, ownerId, it.date, it.expectedCash, it.actualCash, it.updatedAt)
        }, "owner_id,id")
        upsert("halkhata_events", database.halkhataDao().getAllOnce(ownerId).filter {
            halkhataTimes[it.syncId]?.let { updated -> it.updatedAt >= updated } ?: true
        }.map {
            CloudHalkhata(it.syncId, ownerId, it.date, it.discountPercent, it.carryForward, it.note, it.updatedAt)
        }, "owner_id,id")
        val settings = database.settingsDao().getSettingsOnce(ownerId)
        if (settings != null && (remote?.settings?.firstOrNull()?.updatedAt?.let { settings.updatedAt >= it } ?: true)) {
            upsert("settings", listOf(CloudSettings(ownerId, settings.shopName, settings.shopAddress,
                settings.shopPhone, settings.messageTemplate, settings.halkhataTemplate, settings.updatedAt)), "owner_id")
        }
    }

    suspend fun restore(ownerId: String, snapshot: RestoreSnapshot) {
        database.withTransaction {
            val oldSettings = database.settingsDao().getSettingsOnce(ownerId)
            val oldCustomers = database.customerDao().getAllOnce(ownerId).associate { it.syncId to it.id }
            val oldLedger = database.ledgerDao().getAllOnce(ownerId).associate { it.syncId to it.id }
            val oldSuppliers = database.supplierDao().getAllOnce(ownerId).associate { it.syncId to it.id }
            val oldDena = database.supplierEntryDao().getAllOnce(ownerId).associate { it.syncId to it.id }
            val oldSales = database.saleDao().getAllOnce(ownerId).associate { it.syncId to it.id }
            val oldExpenses = database.expenseDao().getAllOnce(ownerId).associate { it.syncId to it.id }
            val oldCashSessions = database.cashSessionDao().getAllOnce(ownerId).associate { it.syncId to it.id }
            val oldHalkhata = database.halkhataDao().getAllOnce(ownerId).associate { it.syncId to it.id }
            database.ledgerDao().deleteForOwner(ownerId)
            database.saleDao().deleteForOwner(ownerId)
            database.expenseDao().deleteForOwner(ownerId)
            database.supplierEntryDao().deleteForOwner(ownerId)
            database.cashSessionDao().deleteForOwner(ownerId)
            database.halkhataDao().deleteForOwner(ownerId)
            database.customerDao().deleteForOwner(ownerId)
            database.supplierDao().deleteForOwner(ownerId)
            database.settingsDao().deleteForOwner(ownerId)

            val customerIds = snapshot.customers.associate { cloud ->
                cloud.id to database.customerDao().insert(
                    Customer(id = oldCustomers[cloud.id] ?: 0L, name = cloud.name, phone = cloud.phone, village = cloud.village,
                        createdAt = cloud.createdAt, ownerId = ownerId, syncId = cloud.id, updatedAt = cloud.updatedAt)
                )
            }
            val supplierIds = snapshot.suppliers.associate { cloud ->
                cloud.id to database.supplierDao().insert(
                    Supplier(id = oldSuppliers[cloud.id] ?: 0L, name = cloud.name, phone = cloud.phone, village = cloud.village,
                        createdAt = cloud.createdAt, ownerId = ownerId, syncId = cloud.id, updatedAt = cloud.updatedAt)
                )
            }
            snapshot.ledger.forEach { cloud ->
                val customerId = customerIds[cloud.customerId]
                    ?: error("Cloud ledger entry references a missing customer.")
                database.ledgerDao().insert(
                    LedgerEntry(id = oldLedger[cloud.id] ?: 0L, customerId = customerId, date = cloud.date,
                        type = EntryType.valueOf(cloud.type), amount = cloud.amount,
                        description = cloud.description, product = cloud.product,
                        paymentMethod = PaymentMethod.valueOf(cloud.paymentMethod),
                        ownerId = ownerId, syncId = cloud.id, updatedAt = cloud.updatedAt)
                )
            }
            snapshot.dena.forEach { cloud ->
                val supplierId = supplierIds[cloud.supplierId]
                    ?: error("Cloud supplier entry references a missing supplier.")
                database.supplierEntryDao().insert(
                    SupplierEntry(id = oldDena[cloud.id] ?: 0L, supplierId = supplierId, date = cloud.date,
                        type = SupplierEntryType.valueOf(cloud.type), amount = cloud.amount,
                        description = cloud.description, paymentMethod = PaymentMethod.valueOf(cloud.paymentMethod),
                        ownerId = ownerId, syncId = cloud.id, updatedAt = cloud.updatedAt)
                )
            }
            snapshot.sales.forEach { cloud ->
                database.saleDao().insert(
                    Sale(id = oldSales[cloud.id] ?: 0L, date = cloud.date, amount = cloud.amount, isBaki = cloud.isBaki,
                        customerId = cloud.customerId?.let(customerIds::get), description = cloud.description,
                        product = cloud.product,
                        ownerId = ownerId, syncId = cloud.id, updatedAt = cloud.updatedAt)
                )
            }
            snapshot.expenses.forEach { cloud ->
                database.expenseDao().insert(
                    Expense(id = oldExpenses[cloud.id] ?: 0L, date = cloud.date, amount = cloud.amount, description = cloud.description,
                        category = ExpenseCategory.valueOf(cloud.category), ownerId = ownerId,
                        syncId = cloud.id, updatedAt = cloud.updatedAt)
                )
            }
            snapshot.cashSessions.forEach { cloud ->
                database.cashSessionDao().insert(
                    CashSession(id = oldCashSessions[cloud.id] ?: 0L, date = cloud.date, expectedCash = cloud.expectedCash, actualCash = cloud.actualCash,
                        ownerId = ownerId, syncId = cloud.id, updatedAt = cloud.updatedAt)
                )
            }
            snapshot.halkhataEvents.forEach { cloud ->
                database.halkhataDao().insert(
                    HalkhataEvent(id = oldHalkhata[cloud.id] ?: 0L, date = cloud.date, discountPercent = cloud.discountPercent,
                        carryForward = cloud.carryForward, note = cloud.note, ownerId = ownerId,
                        syncId = cloud.id, updatedAt = cloud.updatedAt)
                )
            }
            val cloudSettings = snapshot.settings.firstOrNull()
            if (cloudSettings != null || oldSettings != null) {
                val remote = cloudSettings
                database.settingsDao().upsert(
                    Settings(
                        ownerId = ownerId,
                        shopName = remote?.shopName ?: oldSettings!!.shopName,
                        shopAddress = remote?.shopAddress ?: oldSettings!!.shopAddress,
                        shopPhone = remote?.shopPhone ?: oldSettings!!.shopPhone,
                        messageTemplate = remote?.messageTemplate ?: oldSettings!!.messageTemplate,
                        halkhataTemplate = remote?.halkhataTemplate ?: oldSettings!!.halkhataTemplate,
                        pinHash = oldSettings?.pinHash,
                        updatedAt = remote?.updatedAt ?: oldSettings!!.updatedAt
                    )
                )
            }
        }
    }

    suspend fun syncAccount(ownerId: String) {
        val remote = download(ownerId)
        val localTombstones = database.syncTombstoneDao().getAllForOwner(ownerId).map {
            CloudTombstone(ownerId, it.tableName, it.recordId, it.deletedAt)
        }
        val tombstones = (remote.tombstones + localTombstones)
            .distinctBy { Triple(it.ownerId, it.tableName, it.recordId) }
        uploadLocal(ownerId, remote)
        upsert("sync_tombstones", tombstones, "owner_id,table_name,record_id")
        val deletionOrder = listOf(
            "baki_ledger_entries", "dena_entries", "sales", "expenses", "cash_sessions",
            "halkhata_events", "customers", "suppliers"
        )
        tombstones.sortedBy { deletionOrder.indexOf(it.tableName) }.forEach { tombstone ->
            supabase.from(tombstone.tableName).delete {
                filter {
                    eq("owner_id", ownerId)
                    eq("id", tombstone.recordId)
                }
            }
        }
        restore(ownerId, download(ownerId))
    }


    @Serializable
    data class AppFeedback(
        @SerialName("user_id") val userId: String? = null,
        val name: String = "",
        @SerialName("shop_name") val shopName: String = "",
        val phone: String = "",
        val rating: Int? = null,
        val message: String,
        @SerialName("app_version") val appVersion: String = BuildConfig.VERSION_NAME
    )

    /** Returns true if emailed, false if only saved. Throws if both fail. */
    suspend fun submitFeedback(feedback: AppFeedback): Boolean {
        // 1) Edge Function: saves row + emails owner via Brevo (no mail app).
        try {
            val token = supabase.auth.currentSessionOrNull()?.accessToken
                ?: BuildConfig.SUPABASE_ANON_KEY
            val body = JSONObject().apply {
                put("user_id", feedback.userId ?: JSONObject.NULL)
                put("name", feedback.name); put("shop_name", feedback.shopName)
                put("phone", feedback.phone)
                put("rating", feedback.rating ?: JSONObject.NULL)
                put("message", feedback.message); put("app_version", feedback.appVersion)
            }.toString()
            val result = withContext(Dispatchers.IO) {
                val conn = URL(BuildConfig.SUPABASE_URL.trimEnd('/') +
                    "/functions/v1/send-feedback").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 15000; conn.readTimeout = 20000
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("apikey", BuildConfig.SUPABASE_ANON_KEY)
                conn.setRequestProperty("Authorization", "Bearer $token")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.readText().orEmpty()
                code to text
            }
            if (result.first in 200..299) {
                return JSONObject(result.second).optBoolean("emailed", false)
            }
        } catch (_: Exception) { /* fall through to table insert */ }
        // 2) Fallback: direct table insert so feedback is never lost.
        supabase.from("app_feedback").insert(feedback)
        return false
    }

    suspend fun createRestoreRequest(request: RestoreRequest) {
        supabase.from("restore_requests").insert(request)
    }

    suspend fun getRestoreRequests(ownerId: String): List<RestoreRequest> {
        return supabase.from("restore_requests").select {
            filter { eq("user_id", ownerId) }
        }.decodeList<RestoreRequest>().sortedByDescending { it.createdAt }
    }

    suspend fun markRestoreRequestCompleted(ownerId: String, requestId: String) {
        supabase.from("restore_requests").update(
            mapOf("status" to "completed")
        ) {
            filter {
                eq("id", requestId)
                eq("user_id", ownerId)
            }
        }
    }

    private suspend inline fun <reified T : Any> readOwned(table: String, ownerId: String): List<T> {
        val rows = mutableListOf<T>()
        var offset = 0L
        while (true) {
            val page = supabase.from(table).select {
                filter { eq("owner_id", ownerId) }
                range(offset, offset + PAGE_SIZE - 1)
            }.decodeList<T>()
            rows += page
            if (page.size.toLong() < PAGE_SIZE) return rows
            offset += PAGE_SIZE
        }
    }

    private suspend inline fun <reified T : Any> upsert(table: String, rows: List<T>, conflict: String) {
        if (rows.isEmpty()) return
        rows.chunked(UPSERT_BATCH_SIZE).forEach { batch ->
            supabase.from(table).upsert(batch) {
                onConflict = conflict
            }
        }
    }

    private companion object {
        const val PAGE_SIZE = 1000L
        const val UPSERT_BATCH_SIZE = 500
    }
}
