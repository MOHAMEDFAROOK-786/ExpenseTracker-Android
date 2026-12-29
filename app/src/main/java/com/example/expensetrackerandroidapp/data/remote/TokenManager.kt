package com.example.expensetrackerandroidapp.data.remote


import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONObject

object TokenManager {

    private const val KEY_ALIAS = "expensetrack_jwt_key"
    private const val PREFS_NAME = "expensetrack_secure_prefs"
    private const val TOKEN_KEY = "encrypted_jwt_token"
    private const val ANDROID_KEY_STORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    fun saveToken(context: Context, token: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())

        val encryptedBytes = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val encrypted = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)

        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(TOKEN_KEY, "$iv:$encrypted")
            .apply()
    }

    fun getToken(context: Context): String? {
        val preferences = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val storedValue = preferences.getString(TOKEN_KEY, null) ?: return null

        return try {
            val parts = storedValue.split(":", limit = 2)
            require(parts.size == 2)

            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val encryptedBytes = Base64.decode(parts[1], Base64.NO_WRAP)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateSecretKey(),
                GCMParameterSpec(128, iv)
            )

            String(cipher.doFinal(encryptedBytes), Charsets.UTF_8)
        } catch (exception: Exception) {
            preferences.edit().remove(TOKEN_KEY).apply()
            null
        }
    }
    fun getValidToken(context: Context): String? {
        val token = getToken(context) ?: return null

        return try {
            val parts = token.split('.')

            require(parts.size == 3)

            val payloadBytes = Base64.decode(
                parts[1],
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )

            val payload = JSONObject(
                String(payloadBytes, Charsets.UTF_8)
            )

            val expiration = payload.optLong("exp", 0L)
            val currentTime = System.currentTimeMillis() / 1000

            if (expiration > currentTime) {
                token
            } else {
                clearToken(context)
                null
            }

        } catch (exception: Exception) {
            clearToken(context)
            null
        }
    }

    fun clearToken(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(TOKEN_KEY)
            .apply()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE)
        keyStore.load(null)

        val existingKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existingKey != null) {
            return existingKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEY_STORE
        )

        val keySpec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        keyGenerator.init(keySpec)
        return keyGenerator.generateKey()
    }
}
