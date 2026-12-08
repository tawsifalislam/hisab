package com.hisab.app.data.local.entity

import androidx.room.Entity
import androidx.room.ColumnInfo

@Entity(tableName = "settings", primaryKeys = ["ownerId"])
data class Settings(
    val ownerId: String = "local",
    val shopName: String = "আমার দোকান",
    val shopAddress: String = "",
    val shopPhone: String = "",
    val messageTemplate: String = DEFAULT_MESSAGE_TEMPLATE,
    val halkhataTemplate: String = DEFAULT_HALKHATA_TEMPLATE,
    val pinHash: String? = null,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val DEFAULT_MESSAGE_TEMPLATE =
            "আসসালামু আলাইকুম {নাম}, আপনার {টাকা} বাকি আছে। দয়া করে শীঘ্রই পরিশোধ করবেন।"
        const val DEFAULT_HALKHATA_TEMPLATE =
            "শুভ নববর্ষ! {দোকান}-এর পক্ষ থেকে আগামী {তারিখ} তারিখে শুভ হালখাতা অনুষ্ঠানে আপনাকে সাদর আমন্ত্রণ। আপনার পূর্বের বাকি {টাকা} পরিশোধ করে নতুন খাতা শুরু করার অনুরোধ রইল।"
    }
}
