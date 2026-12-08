package com.hisab.app.data.repository

import androidx.room.withTransaction
import com.hisab.app.data.local.HisabDatabase
import com.hisab.app.data.local.entity.EntryType
import com.hisab.app.data.local.entity.HalkhataEvent
import com.hisab.app.data.local.entity.LedgerEntry
import com.hisab.app.data.local.entity.PaymentMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class HalkhataReport(
    val collectedCashOnDay: Double,
    val discountGivenOnDay: Double,
    val waivedOnDay: Double,
    val totalRemainingBaki: Double
)

class HalkhataRepository(private val database: HisabDatabase) {
    private val halkhataDao = database.halkhataDao()
    private val ledgerDao = database.ledgerDao()

    fun observeAllEvents(): Flow<List<HalkhataEvent>> = halkhataDao.observeAll()

    fun observeLatestEvent(): Flow<HalkhataEvent?> = halkhataDao.observeLatest()

    suspend fun saveEvent(event: HalkhataEvent): Long = halkhataDao.insert(event)

    suspend fun updateEvent(event: HalkhataEvent) = halkhataDao.update(event)

    fun observeDayReport(startMillis: Long, endMillis: Long): Flow<HalkhataReport> {
        return ledgerDao.observeAll().combine(halkhataDao.observeAll()) { allEntries, _ ->
            val dayJoma = allEntries.filter {
                it.type == EntryType.JOMA && it.date >= startMillis && it.date < endMillis
            }
            val discountGiven = dayJoma
                .filter { it.description.contains("হালখাতা ছাড়") }
                .sumOf { it.amount }
            val waived = dayJoma
                .filter { it.description.contains("হালখাতা বাকি মাফ") }
                .sumOf { it.amount }
            val collectedCash = dayJoma
                .filter { !it.description.contains("হালখাতা ছাড়") && !it.description.contains("হালখাতা বাকি মাফ") }
                .sumOf { it.amount }
            val totalRemaining = allEntries.sumOf {
                if (it.type == EntryType.BAKI) it.amount else -it.amount
            }
            HalkhataReport(
                collectedCashOnDay = collectedCash,
                discountGivenOnDay = discountGiven,
                waivedOnDay = waived,
                totalRemainingBaki = totalRemaining
            )
        }
    }

    suspend fun settleWithDiscount(
        customerId: Long,
        eventDate: Long,
        currentBalance: Double,
        discountPercent: Double,
        paymentMethod: PaymentMethod = PaymentMethod.CASH
    ) {
        if (currentBalance <= 0.0) return
        val clampedDiscount = discountPercent.coerceIn(0.0, 100.0)
        val discountAmount = (currentBalance * clampedDiscount) / 100.0
        val payableAmount = (currentBalance - discountAmount).coerceAtLeast(0.0)

        database.withTransaction {
            if (payableAmount > 0.0) {
                ledgerDao.insert(
                    LedgerEntry(
                        customerId = customerId,
                        date = eventDate,
                        type = EntryType.JOMA,
                        amount = payableAmount,
                        description = "হালখাতা আদায়",
                        paymentMethod = paymentMethod
                    )
                )
            }
            if (discountAmount > 0.0) {
                ledgerDao.insert(
                    LedgerEntry(
                        customerId = customerId,
                        date = eventDate,
                        type = EntryType.JOMA,
                        amount = discountAmount,
                        description = "হালখাতা ছাড় (${clampedDiscount.toInt()}%)",
                        paymentMethod = PaymentMethod.CASH
                    )
                )
            }
        }
    }

    suspend fun waiveRemainingBaki(
        customerId: Long,
        eventDate: Long,
        currentBalance: Double
    ) {
        if (currentBalance <= 0.0) return
        ledgerDao.insert(
            LedgerEntry(
                customerId = customerId,
                date = eventDate,
                type = EntryType.JOMA,
                amount = currentBalance,
                description = "হালখাতা বাকি মাফ",
                paymentMethod = PaymentMethod.CASH
            )
        )
    }
}
