package com.hisab.app.data.local.entity

enum class EntryType(val bengaliLabel: String) {
    BAKI("বাকি"),
    JOMA("জমা")
}

enum class PaymentMethod(val bengaliLabel: String) {
    CASH("নগদ (হাতে)"),
    BKASH("বিকাশ"),
    NAGAD("নগদ (অ্যাপ)")
}

enum class ExpenseCategory(val bengaliLabel: String) {
    RENT("ভাড়া"),
    ELECTRICITY("বিদ্যুৎ"),
    SALARY("বেতন"),
    OTHER("অন্যান্য")
}

enum class SupplierEntryType(val bengaliLabel: String) {
    DENA("দেনা"),
    SHODH("পরিশোধ")
}
