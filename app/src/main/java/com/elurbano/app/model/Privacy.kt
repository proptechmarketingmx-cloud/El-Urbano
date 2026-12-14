package com.elurbano.app.model

import android.content.Context
import android.provider.Settings
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class PrivacyConsentStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun hasDecision(): Boolean = preferences.contains(KEY_ACCEPTED)

    fun isAccepted(): Boolean = preferences.getBoolean(KEY_ACCEPTED, false)

    fun setAccepted(accepted: Boolean) {
        preferences.edit()
            .putBoolean(KEY_ACCEPTED, accepted)
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            .apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "privacy_consent"
        const val KEY_ACCEPTED = "participation_accepted"
        const val KEY_UPDATED_AT = "updated_at"
    }
}

object HourlyPseudonymizer {
    private val hourMillis = TimeUnit.HOURS.toMillis(1)

    fun createForCurrentDevice(context: Context, timestampMillis: Long = System.currentTimeMillis()): String {
        val deviceId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            ?: throw IllegalStateException("Android ID is unavailable")
        return create(deviceId, timestampMillis)
    }

    fun create(deviceId: String, timestampMillis: Long): String {
        require(deviceId.isNotBlank()) { "deviceId must not be blank" }
        val roundedHour = Math.floorDiv(timestampMillis, hourMillis) * hourMillis
        val input = "$deviceId:$roundedHour"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xff) }
    }
}
