package com.bestuzheff.foodcounter.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiKeyStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val prefs: SharedPreferences by lazy {
        runCatching {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                "foodcounter_secure",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            ) as SharedPreferences
        }.getOrElse {
            context.getSharedPreferences("foodcounter_secure_fallback", Context.MODE_PRIVATE)
        }
    }

    fun getKey(): String? =
        prefs.getString(KEY_DEEPSEEK, null)?.trim()?.takeIf { it.isNotEmpty() }

    fun hasKey(): Boolean = getKey() != null

    fun setKey(key: String?) {
        val value = key?.trim()?.takeIf { it.isNotEmpty() }
        prefs.edit().apply {
            if (value == null) remove(KEY_DEEPSEEK) else putString(KEY_DEEPSEEK, value)
        }.apply()
    }

    private companion object {
        const val KEY_DEEPSEEK = "deepseek_api_key"
    }
}
