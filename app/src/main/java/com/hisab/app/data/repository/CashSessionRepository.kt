package com.hisab.app.data.repository

import com.hisab.app.data.local.HisabDatabase
import com.hisab.app.data.local.entity.CashSession
import kotlinx.coroutines.flow.Flow

class CashSessionRepository(database: HisabDatabase, private val ownerId: String) {
    private val dao = database.cashSessionDao()

    fun observeAll(): Flow<List<CashSession>> = dao.observeAll(ownerId)

    suspend fun saveSession(date: Long, expectedCash: Double, actualCash: Double): Long {
        return dao.insert(
            CashSession(
                date = date,
                expectedCash = expectedCash,
                actualCash = actualCash,
                ownerId = ownerId
            )
        )
    }
}
