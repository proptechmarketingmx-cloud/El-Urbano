package com.elurbano.app.model

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit

private fun openEncryptedPreferences(context: Context, name: String): SharedPreferences =
    runCatching {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context.applicationContext,
            name,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.getOrElse {
        context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)
    }

class PrivacyConsentStore(context: Context) {
    private val preferences = openEncryptedPreferences(context, PREFERENCES_NAME)

    fun hasDecision(): Boolean = preferences.contains(KEY_ACCEPTED)

    fun isAccepted(): Boolean = preferences.getBoolean(KEY_ACCEPTED, false)

    fun setAccepted(accepted: Boolean) {
        preferences.edit()
            .putBoolean(KEY_ACCEPTED, accepted)
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            .apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "privacy_consent_secure"
        const val KEY_ACCEPTED = "participation_accepted"
        const val KEY_UPDATED_AT = "updated_at"
    }
}

/**
 * Almacena un UUID aleatorio por instalación dentro de EncryptedSharedPreferences.
 * Reemplaza por completo la lectura de ANDROID_ID para minimizar huella de hardware.
 */
class DeviceIdentityStore(
    context: Context,
    private val uuidGenerator: () -> String = { UUID.randomUUID().toString() }
) {
    private val preferences = openEncryptedPreferences(context, PREFERENCES_NAME)

    @Synchronized
    fun getOrCreateDeviceId(): String {
        val existing = preferences.getString(KEY_DEVICE_UUID, null)
        if (!existing.isNullOrBlank()) {
            return existing
        }
        val created = uuidGenerator()
        preferences.edit().putString(KEY_DEVICE_UUID, created).apply()
        return created
    }

    @Synchronized
    fun resetDeviceId() {
        preferences.edit().remove(KEY_DEVICE_UUID).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "device_identity_secure"
        const val KEY_DEVICE_UUID = "ephemeral_device_uuid"
    }
}

object HourlyPseudonymizer {
    private val hourMillis = TimeUnit.HOURS.toMillis(1)

    fun createForCurrentDevice(
        context: Context,
        timestampMillis: Long = System.currentTimeMillis()
    ): String {
        val deviceId = DeviceIdentityStore(context).getOrCreateDeviceId()
        return create(deviceId, timestampMillis)
    }

    fun create(deviceId: String, timestampMillis: Long): String {
        require(deviceId.isNotBlank()) { "deviceId must not be blank" }
        val roundedHour = Math.floorDiv(timestampMillis, hourMillis) * hourMillis
        val input = "$deviceId:$roundedHour"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xff) }
    }

    fun currentHourBucket(timestampMillis: Long = System.currentTimeMillis()): Long =
        Math.floorDiv(timestampMillis, hourMillis) * hourMillis
}
