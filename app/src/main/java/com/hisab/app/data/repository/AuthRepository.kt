package com.hisab.app.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.security.MessageDigest

data class AccountSession(
    val userId: String,
    val phone: String,
    val name: String,
    val recoveryEmail: String
)

class AccountAuthException(message: String) : IllegalStateException(message)

class AuthRepository(private val supabase: SupabaseClient) {
    fun currentRecoveryEmail(): String = supabase.auth.currentUserOrNull()?.email.orEmpty()

    val isConfigured: Boolean
        get() = supabase.supabaseUrl.startsWith("https://") &&
            supabase.supabaseKey.isNotBlank()

    suspend fun currentSession(): AccountSession? {
        supabase.auth.awaitInitialization()
        val user = supabase.auth.currentUserOrNull() ?: return null
        val phone = user.userMetadata?.get("phone")?.jsonPrimitive?.contentOrNull.orEmpty()
        return AccountSession(
            userId = user.id,
            phone = phone,
            name = user.userMetadata?.get("name")?.jsonPrimitive?.contentOrNull?.trim()?.ifBlank { null }
                ?: "দোকানদার",
            recoveryEmail = user.email.orEmpty()
        )
    }

    suspend fun register(name: String, mobile: String, recoveryEmail: String, pin: String): AccountSession {
        require(isValidMobile(mobile)) { "সঠিক ১১ সংখ্যার মোবাইল নম্বর দিন।" }
        require(isValidPin(pin)) { "৪ সংখ্যার পিন দিন।" }
        require(name.trim().isNotEmpty()) { "আপনার নাম লিখুন।" }
        require(EMAIL_REGEX.matches(recoveryEmail.trim())) { "সঠিক ইমেইল ঠিকানা দিন।" }
        val phone = normalizePhone(mobile)
        supabase.auth.signUpWith(Email) {
            email = recoveryEmail.trim().lowercase()
            password = authPassword(phone, pin)
            data = buildJsonObject {
                put("name", name.trim())
                put("phone", phone)
                put("recovery_email", recoveryEmail.trim().lowercase())
            }
        }
        return currentSession() ?: throw AccountAuthException(
            "অ্যাকাউন্ট তৈরি হয়েছে, কিন্তু সেশন পাওয়া যায়নি। Supabase Auth-এ Email confirmations বন্ধ করুন।"
        )
    }

    suspend fun signIn(mobile: String, email: String, pin: String): AccountSession {
        require(isValidMobile(mobile)) { "সঠিক ১১ সংখ্যার মোবাইল নম্বর দিন।" }
        require(isValidPin(pin)) { "৪ সংখ্যার পিন দিন।" }
        require(EMAIL_REGEX.matches(email.trim())) { "সঠিক ইমেইল ঠিকানা দিন।" }
        val phone = normalizePhone(mobile)
        supabase.auth.signInWith(Email) {
            this.email = email.trim().lowercase()
            password = authPassword(phone, pin)
        }
        val account = currentSession() ?: error("লগইন সেশন তৈরি করা যায়নি।")
        if (account.phone != phone) {
            supabase.auth.signOut()
            error("এই ইমেইলের সঙ্গে মোবাইল নম্বরটি মেলেনি।")
        }
        return account
    }

    suspend fun sendPinRecoveryCode(mobile: String, email: String) {
        require(isValidMobile(mobile)) { "সঠিক ১১ সংখ্যার মোবাইল নম্বর দিন।" }
        require(EMAIL_REGEX.matches(email.trim())) { "সঠিক ইমেইল ঠিকানা দিন।" }
        // Supabase's default email sender has rate limits; custom SMTP can be configured later in the Supabase dashboard.
        supabase.auth.signInWith(OTP) {
            this.email = email.trim().lowercase()
            createUser = false
        }
    }

    suspend fun resetPin(mobile: String, email: String, code: String, newPin: String) {
        require(isValidPin(newPin)) { "৪ সংখ্যার নতুন পিন দিন।" }
        val phone = normalizePhone(mobile)
        supabase.auth.verifyEmailOtp(
            type = OtpType.Email.EMAIL,
            email = email.trim().lowercase(),
            token = asciiDigits(code).trim()
        )
        val user = supabase.auth.currentUserOrNull()
        val accountPhone = user?.userMetadata?.get("phone")?.jsonPrimitive?.contentOrNull
        if (accountPhone != phone) {
            supabase.auth.signOut()
            error("এই মোবাইল নম্বর ও ইমেইল একই অ্যাকাউন্টের নয়।")
        }
        supabase.auth.updateUser {
            password = authPassword(phone, newPin)
        }
    }

    suspend fun requestRecoveryEmailChange(email: String) {
        require(EMAIL_REGEX.matches(email.trim())) { "সঠিক ইমেইল ঠিকানা দিন।" }
        supabase.auth.updateUser {
            this.email = email.trim().lowercase()
        }
    }

    suspend fun verifyRecoveryEmailChange(email: String, code: String) {
        supabase.auth.verifyEmailOtp(
            type = OtpType.Email.EMAIL_CHANGE,
            email = email.trim().lowercase(),
            token = code.trim()
        )
    }

    suspend fun signOut() {
        supabase.auth.signOut()
    }

    companion object {
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        private val MOBILE_REGEX = Regex("^01[0-9]{9}$")

        fun isValidMobile(mobile: String) = MOBILE_REGEX.matches(asciiDigits(mobile).trim())
        fun isValidPin(pin: String) = asciiDigits(pin).matches(Regex("^[0-9]{4}$"))
        fun normalizePhone(mobile: String) = "+88${asciiDigits(mobile).trim()}"

        private fun authPassword(phone: String, pin: String): String {
            val input = "hisab-account-pin-v1:$phone:${asciiDigits(pin)}".toByteArray(Charsets.UTF_8)
            return MessageDigest.getInstance("SHA-256")
                .digest(input)
                .joinToString("") { "%02x".format(it) }
        }

        private fun asciiDigits(value: String): String = buildString(value.length) {
            value.forEach { char ->
                append(if (char in '০'..'৯') '0' + (char - '০') else char)
            }
        }
    }
}
