package com.hisab.app.data.repository

import kotlin.math.max

/**
 * Shared passbook calculation for both Customer (BAKI/JOMA) and Supplier (DENA/SHODH) ledgers.
 */
object LedgerCalculator {
    const val THIRTY_DAYS_MILLIS: Long = 30L * 24L * 60L * 60L * 1000L
    private const val ONE_DAY_MILLIS: Long = 24L * 60L * 60L * 1000L

    data class RawItem<T>(
        val item: T,
        val date: Long,
        val isDebit: Boolean,
        val amount: Double
    )

    data class RunningItem<T>(
        val item: T,
        val runningBalance: Double
    )

    data class LedgerSummary<T>(
        val runningItems: List<RunningItem<T>>,
        val totalBalance: Double,
        val oldestUnpaidDebitDate: Long?
    )

    fun <T> compute(items: List<RawItem<T>>): LedgerSummary<T> {
        var balance = 0.0
        var totalCredits = 0.0
        val debits = mutableListOf<Pair<Long, Double>>()

        val runningList = items.map { entry ->
            if (entry.isDebit) {
                balance += entry.amount
                debits.add(entry.date to entry.amount)
            } else {
                balance -= entry.amount
                totalCredits += entry.amount
            }
            RunningItem(entry.item, balance)
        }

        val oldestUnpaid = if (balance <= 0.001) {
            null
        } else {
            var remainingCredit = totalCredits
            var oldestDate: Long? = null
            for ((date, debitAmount) in debits) {
                if (remainingCredit >= debitAmount - 0.001) {
                    remainingCredit = max(0.0, remainingCredit - debitAmount)
                } else {
                    oldestDate = date
                    break
                }
            }
            oldestDate
        }

        return LedgerSummary(
            runningItems = runningList,
            totalBalance = balance,
            oldestUnpaidDebitDate = oldestUnpaid
        )
    }

    fun isOverdue30Days(oldestUnpaidDate: Long?, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return oldestUnpaidDate != null && (nowMillis - oldestUnpaidDate) > THIRTY_DAYS_MILLIS
    }

    fun daysSince(dateMillis: Long?, nowMillis: Long = System.currentTimeMillis()): Int {
        if (dateMillis == null) return 0
        return max(0L, (nowMillis - dateMillis) / ONE_DAY_MILLIS).toInt()
    }
}
