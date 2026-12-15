package com.hisab.app.data.repository

import android.content.Context
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.api.client.extensions.android.http.AndroidHttp
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.ByteArrayContent
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.google.api.services.drive.model.File as DriveFile
import com.hisab.app.data.local.HisabDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream

@Serializable
data class DriveBackupSnapshot(
    val ownerId: String,
    val createdAt: Long,
    val snapshot: RestoreSnapshot,
    val pinHash: String? = null
)

data class DriveBackupFile(
    val id: String,
    val name: String,
    val modifiedTimeMillis: Long?
)

class DriveBackupRepository(
    private val context: Context,
    private val database: HisabDatabase,
    private val cloudSyncRepository: CloudSyncRepository
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val backupPreferences = context.getSharedPreferences("drive_backups", Context.MODE_PRIVATE)

    fun lastBackupTime(ownerId: String): Long =
        backupPreferences.getLong("last_backup:$ownerId", 0L)

    fun lastBackupTime(ownerId: String, account: GoogleSignInAccount): Long =
        backupPreferences.getLong(accountBackupPreferenceKey(ownerId, account), 0L)

    suspend fun signOut(): Unit = Unit

    suspend fun backup(ownerId: String, account: GoogleSignInAccount): Long = withContext(Dispatchers.IO) {
        val drive = createDrive(account)
        val snapshot = buildSnapshot(ownerId)
        val bytes = json.encodeToString(snapshot).toByteArray(Charsets.UTF_8)
        val existing = listFiles(drive)
        val first = existing.sortedByDescending { it.modifiedTimeMillis ?: 0L }.firstOrNull()
        val media = ByteArrayContent("application/json", bytes)

        if (first != null) {
            val metadata = DriveFile().setName("hisab-backup.json")
            drive.files().update(first.id, metadata, media).execute()
            existing.drop(1).forEach { duplicate ->
                drive.files().update(duplicate.id, DriveFile().setTrashed(true)).execute()
            }
        } else {
            val folderId = getOrCreateBackupFolder(drive)
            val metadata = DriveFile()
                .setName("hisab-backup.json")
                .setMimeType("application/json")
                .setParents(listOf(folderId))
            drive.files().create(metadata, media).setFields("id").execute()
        }

        val now = System.currentTimeMillis()
        backupPreferences.edit()
            .putLong("last_backup:$ownerId", now)
            .putLong(accountBackupPreferenceKey(ownerId, account), now)
            .apply()
        now
    }

    suspend fun listBackups(ownerId: String, account: GoogleSignInAccount): List<DriveBackupFile> =
        withContext(Dispatchers.IO) {
            val drive = createDrive(account)
            listFiles(drive)
        }

    suspend fun restore(
        ownerId: String,
        account: GoogleSignInAccount,
        fileId: String
    ) = withContext(Dispatchers.IO) {
        val drive = createDrive(account)
        val output = ByteArrayOutputStream()
        drive.files().get(fileId).executeMediaAndDownloadTo(output)
        val backup = json.decodeFromString<DriveBackupSnapshot>(output.toString(Charsets.UTF_8.name()))
        validateOwner(backup.ownerId, ownerId)
        backup.snapshot.validateForOwner(ownerId)

        cloudSyncRepository.restore(ownerId, backup.snapshot)
        val settings = database.settingsDao().getSettingsOnce(ownerId)
        if (settings != null) {
            database.settingsDao().upsert(settings.copy(pinHash = backup.pinHash))
        }
        cloudSyncRepository.syncAccount(ownerId)
    }

    private fun createDrive(account: GoogleSignInAccount): Drive {
        val credential = GoogleAccountCredential.usingOAuth2(
            context,
            listOf(DriveScopes.DRIVE_FILE)
        )
        credential.selectedAccount = account.account
        return Drive.Builder(
            AndroidHttp.newCompatibleTransport(),
            GsonFactory.getDefaultInstance(),
            credential
        ).setApplicationName("Hisab").build()
    }

    private fun accountBackupPreferenceKey(ownerId: String, account: GoogleSignInAccount): String {
        val accountId = account.id ?: account.email ?: "unknown"
        return "last_backup:$ownerId:$accountId"
    }

    private fun getOrCreateBackupFolder(drive: Drive): String {
        val result = drive.files().list()
            .setQ("name='Hisab Backup' and mimeType='application/vnd.google-apps.folder' and 'root' in parents and trashed=false")
            .setSpaces("drive")
            .setFields("files(id,name)")
            .setPageSize(10)
            .execute()
        val existing = result.files?.firstOrNull()
        if (existing != null) return existing.id

        val metadata = DriveFile()
            .setName("Hisab Backup")
            .setMimeType("application/vnd.google-apps.folder")
        return drive.files().create(metadata).setFields("id").execute().id
    }

    private fun listFiles(drive: Drive): List<DriveBackupFile> {
        val files = mutableListOf<DriveBackupFile>()
        var pageToken: String? = null
        do {
            val request = drive.files().list()
                .setQ("name='hisab-backup.json' and trashed=false")
                .setSpaces("drive")
                .setFields("nextPageToken,files(id,name,modifiedTime)")
                .setOrderBy("modifiedTime desc")
                .setPageSize(100)
            pageToken?.let(request::setPageToken)
            val result = request.execute()
            files += result.files.orEmpty().map {
                DriveBackupFile(
                    id = it.id,
                    name = it.name,
                    modifiedTimeMillis = it.modifiedTime?.value
                )
            }
            pageToken = result.nextPageToken
        } while (pageToken != null)
        return files
    }

    private suspend fun buildSnapshot(ownerId: String): DriveBackupSnapshot {
        val customerIds = database.customerDao().getAllOnce(ownerId).associate { it.syncId to it.id }
        val supplierIds = database.supplierDao().getAllOnce(ownerId).associate { it.syncId to it.id }
        val snapshot = RestoreSnapshot(
            customers = database.customerDao().getAllOnce(ownerId).map {
                CloudCustomer(it.syncId, ownerId, it.name, it.phone, it.village, it.createdAt, it.updatedAt)
            },
            ledger = database.ledgerDao().getAllOnce(ownerId).map { entry ->
                val customerSyncId = database.customerDao().getById(entry.customerId, ownerId)?.syncId
                    ?: error("Ledger entry belongs to a missing customer.")
                CloudLedger(
                    entry.syncId, ownerId, customerSyncId, entry.date, entry.type.name, entry.amount,
                    entry.description, entry.product, entry.paymentMethod.name, entry.updatedAt
                )
            },
            suppliers = database.supplierDao().getAllOnce(ownerId).map {
                CloudSupplier(it.syncId, ownerId, it.name, it.phone, it.village, it.createdAt, it.updatedAt)
            },
            dena = database.supplierEntryDao().getAllOnce(ownerId).map { entry ->
                val supplierSyncId = database.supplierDao().getById(entry.supplierId, ownerId)?.syncId
                    ?: error("Supplier entry belongs to a missing supplier.")
                CloudDena(
                    entry.syncId, ownerId, supplierSyncId, entry.date, entry.type.name, entry.amount,
                    entry.description, entry.paymentMethod.name, entry.updatedAt
                )
            },
            sales = database.saleDao().getAllOnce(ownerId).map {
                val customerSyncId = it.customerId?.let { id ->
                    database.customerDao().getById(id, ownerId)?.syncId
                }
                CloudSale(
                    it.syncId, ownerId, it.date, it.amount, it.isBaki, customerSyncId,
                    it.description, it.product, it.updatedAt
                )
            },
            expenses = database.expenseDao().getAllOnce(ownerId).map {
                CloudExpense(it.syncId, ownerId, it.date, it.amount, it.description, it.category.name, it.updatedAt)
            },
            cashSessions = database.cashSessionDao().getAllOnce(ownerId).map {
                CloudCashSession(it.syncId, ownerId, it.date, it.expectedCash, it.actualCash, it.updatedAt)
            },
            halkhataEvents = database.halkhataDao().getAllOnce(ownerId).map {
                CloudHalkhata(it.syncId, ownerId, it.date, it.discountPercent, it.carryForward, it.note, it.updatedAt)
            },
            settings = database.settingsDao().getSettingsOnce(ownerId)?.let { settings ->
                listOf(
                    CloudSettings(
                        ownerId, settings.shopName, settings.shopAddress, settings.shopPhone,
                        settings.messageTemplate, settings.halkhataTemplate, settings.updatedAt
                    )
                )
            }.orEmpty()
        )
        val pinHash = database.settingsDao().getSettingsOnce(ownerId)?.pinHash
        return DriveBackupSnapshot(ownerId, System.currentTimeMillis(), snapshot, pinHash)
    }

    private fun validateOwner(fileOwnerId: String, ownerId: String) {
        if (fileOwnerId != ownerId) error("ব্যাকআপটি এই অ্যাকাউন্টের নয়")
    }

    private fun RestoreSnapshot.validateForOwner(ownerId: String) {
        val wrongOwner = customers.any { it.ownerId != ownerId } ||
            ledger.any { it.ownerId != ownerId } ||
            suppliers.any { it.ownerId != ownerId } ||
            dena.any { it.ownerId != ownerId } ||
            sales.any { it.ownerId != ownerId } ||
            expenses.any { it.ownerId != ownerId } ||
            cashSessions.any { it.ownerId != ownerId } ||
            halkhataEvents.any { it.ownerId != ownerId } ||
            settings.any { it.ownerId != ownerId } ||
            tombstones.any { it.ownerId != ownerId }
        if (wrongOwner) error("অন্য অ্যাকাউন্টের ডেটা মিশানো হয়েছে")
    }
}
