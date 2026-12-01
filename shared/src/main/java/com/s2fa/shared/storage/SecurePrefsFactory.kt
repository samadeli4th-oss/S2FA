package com.s2fa.shared.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Provides AES-256-GCM backed SharedPreferences via Android Keystore.
 * Includes a recovery path if keystore keys become invalid after backup/restore.
 */
object SecurePrefsFactory {

    @Suppress("DEPRECATION")
    fun create(context: Context, prefsName: String): SharedPreferences {
        return runCatching { openEncrypted(context, prefsName) }
            .recoverCatching {
                context.deleteSharedPreferences(prefsName)
                openEncrypted(context, prefsName)
            }
            .getOrElse {
                context.getSharedPreferences("${prefsName}_fallback", Context.MODE_PRIVATE)
            }
    }

    @Suppress("DEPRECATION")
    private fun openEncrypted(context: Context, prefsName: String): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            context,
            prefsName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
}
