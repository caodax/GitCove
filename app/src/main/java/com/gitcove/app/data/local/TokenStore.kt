package com.gitcove.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 令牌存储：优先用系统密钥库（Android Keystore）生成 AES 密钥做 GCM 加密，
 * 密文放在应用私有的 SharedPreferences 里；退出登录时全部清空。
 */
@Singleton
class TokenStore @Inject constructor(@ApplicationContext private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _token = MutableStateFlow<String?>(null)
    val token: StateFlow<String?> = _token.asStateFlow()

    init {
        _token.value = readToken()
    }

    fun currentToken(): String? = _token.value

    @Synchronized
    fun save(rawToken: String) {
        val value = rawToken.trim()
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val cipherText = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            prefs.edit()
                .remove(KEY_PLAIN)
                .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .putString(KEY_CIPHER, Base64.encodeToString(cipherText, Base64.NO_WRAP))
                .apply()
        } catch (e: Exception) {
            // 密钥库异常时不再落明文：清掉本机所有持久化凭据，仅保留本次运行的内存态
            prefs.edit()
                .remove(KEY_PLAIN)
                .remove(KEY_IV)
                .remove(KEY_CIPHER)
                .apply()
        }
        _token.value = value
    }

    @Synchronized
    fun clear() {
        prefs.edit().clear().apply()
        _token.value = null
    }

    private fun readToken(): String? {
        // 清理旧版本可能遗留的明文令牌
        if (prefs.contains(KEY_PLAIN)) {
            prefs.edit().remove(KEY_PLAIN).apply()
        }
        val iv = prefs.getString(KEY_IV, null) ?: return null
        val cipherText = prefs.getString(KEY_CIPHER, null) ?: return null
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(),
                GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP))
            )
            val bytes = cipher.doFinal(Base64.decode(cipherText, Base64.NO_WRAP))
            String(bytes, Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    companion object {
        private const val PREFS_NAME = "github_auth"
        private const val KEY_IV = "token_iv"
        private const val KEY_CIPHER = "token_cipher"
        private const val KEY_PLAIN = "token_plain"
        private const val KEY_ALIAS = "github_client_token_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
