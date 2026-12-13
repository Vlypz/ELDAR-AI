package ai.eldar.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SecureKeyStore {
    private const val PREFS = "eldar_secure_preferences"
    private const val KEY_ALIAS = "eldar_local_aes_gcm_v1"
    private const val KEY_API = "gemini_api_key"
    private const val KEY_MODEL = "gemini_model_id"
    private const val FB_API = "firebase_api_key"
    private const val FB_APP = "firebase_app_id"
    private const val FB_PROJECT = "firebase_project_id"
    private const val FB_WEB = "firebase_web_client_id"
    const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

    fun saveApiKey(context: Context, apiKey: String) = putEncrypted(context, KEY_API, apiKey.trim())
    fun loadApiKey(context: Context): String = getEncrypted(context, KEY_API).orEmpty()

    fun saveModelId(context: Context, modelId: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_MODEL, modelId.trim().ifEmpty { DEFAULT_MODEL }).apply()
    }

    fun loadModelId(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL

    fun saveFirebaseConfig(context: Context, config: FirebaseConfig) {
        putEncrypted(context, FB_API, config.apiKey.trim())
        putEncrypted(context, FB_APP, config.appId.trim())
        putEncrypted(context, FB_PROJECT, config.projectId.trim())
        putEncrypted(context, FB_WEB, config.webClientId.trim())
    }

    fun loadFirebaseConfig(context: Context): FirebaseConfig = FirebaseConfig(
        apiKey = getEncrypted(context, FB_API).orEmpty(),
        appId = getEncrypted(context, FB_APP).orEmpty(),
        projectId = getEncrypted(context, FB_PROJECT).orEmpty(),
        webClientId = getEncrypted(context, FB_WEB).orEmpty()
    )

    private fun putEncrypted(context: Context, prefKey: String, value: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (value.isEmpty()) {
            prefs.edit().remove(prefKey).apply()
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val encrypted = cipher.iv + cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        prefs.edit().putString(prefKey, Base64.encodeToString(encrypted, Base64.NO_WRAP)).apply()
    }

    private fun getEncrypted(context: Context, prefKey: String): String? {
        val encoded = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(prefKey, null) ?: return null
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= 12) return null
            val iv = combined.copyOfRange(0, 12)
            val encrypted = combined.copyOfRange(12, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
