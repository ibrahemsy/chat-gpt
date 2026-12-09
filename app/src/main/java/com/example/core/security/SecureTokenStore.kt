package com.example.core.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface SecureTokenStore {
  fun saveGitHubToken(token: String)

  fun getGitHubToken(): String?

  fun hasGitHubToken(): Boolean

  fun clearGitHubToken()

  fun isHardwareBackedOrEncrypted(): Boolean
}

object TokenValidator {
  private val GITHUB_TOKEN_REGEX = Regex("^(gh[pousr]_[A-Za-z0-9_]{20,}|github_pat_[A-Za-z0-9_]{20,})$")

  fun validateGitHubToken(raw: String): ValidationResult {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) {
      return ValidationResult(isValid = false, errorKey = "empty")
    }
    if (trimmed.contains(" ") || trimmed.contains("\n")) {
      return ValidationResult(isValid = false, errorKey = "whitespace")
    }
    if (trimmed.length < 16) {
      return ValidationResult(isValid = false, errorKey = "too_short")
    }
    return ValidationResult(
      isValid = true,
      isStandardGitHubPrefix = GITHUB_TOKEN_REGEX.matches(trimmed),
    )
  }

  fun maskToken(token: String?): String {
    if (token.isNullOrBlank()) return ""
    val t = token.trim()
    if (t.length <= 8) return "••••••••"
    return "${t.take(4)}••••••••${t.takeLast(4)}"
  }

  fun sanitizeForLog(message: String): String {
    return message
      .replace(Regex("gh[pousr]_[A-Za-z0-9_]+"), "[REDACTED_TOKEN]")
      .replace(Regex("github_pat_[A-Za-z0-9_]+"), "[REDACTED_TOKEN]")
      .replace(Regex("Bearer\\s+[A-Za-z0-9_\\-\\.]+"), "Bearer [REDACTED]")
  }

  data class ValidationResult(
    val isValid: Boolean,
    val isStandardGitHubPrefix: Boolean = false,
    val errorKey: String? = null,
  )
}

/**
 * Encrypts sensitive tokens with AES-256-GCM using a key stored in AndroidKeyStore.
 * Never logs raw tokens. Supports graceful test-environment fallback if AndroidKeyStore
 * provider is unavailable in JVM unit tests.
 */
class AndroidKeystoreTokenStore(
  context: Context,
  private val prefsName: String = "secure_controller_vault",
) : SecureTokenStore {

  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

  private val keyAlias = "chatgpt_controller_github_aes_key"
  private var usingKeystore = false

  override fun saveGitHubToken(token: String) {
    val clean = token.trim()
    if (clean.isEmpty()) {
      clearGitHubToken()
      return
    }
    val payload = encrypt(clean)
    prefs.edit().putString(KEY_GITHUB_TOKEN_CIPHER, payload).apply()
  }

  override fun getGitHubToken(): String? {
    val stored = prefs.getString(KEY_GITHUB_TOKEN_CIPHER, null) ?: return null
    return decrypt(stored)
  }

  override fun hasGitHubToken(): Boolean = !getGitHubToken().isNullOrBlank()

  override fun clearGitHubToken() {
    prefs.edit().remove(KEY_GITHUB_TOKEN_CIPHER).apply()
  }

  override fun isHardwareBackedOrEncrypted(): Boolean = usingKeystore

  private fun getOrCreateKey(): SecretKey? {
    return try {
      val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
      val existing = keyStore.getKey(keyAlias, null) as? SecretKey
      if (existing != null) {
        usingKeystore = true
        return existing
      }
      val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
      val spec =
        KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
          )
          .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
          .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
          .setKeySize(256)
          .build()
      keyGen.init(spec)
      usingKeystore = true
      keyGen.generateKey()
    } catch (_: Throwable) {
      usingKeystore = false
      null
    }
  }

  private fun encrypt(plainText: String): String {
    val key = getOrCreateKey()
    if (key == null) {
      // Fallback obfuscation only if AndroidKeyStore is absent (e.g., host JVM Robolectric)
      val encoded = Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
      return "FALLBACK:$encoded"
    }
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, key)
    val iv = cipher.iv
    val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
    val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
    val cipherB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
    return "GCM:$ivB64:$cipherB64"
  }

  private fun decrypt(payload: String): String? {
    return try {
      when {
        payload.startsWith("GCM:") -> {
          val parts = payload.split(":")
          if (parts.size != 3) return null
          val iv = Base64.decode(parts[1], Base64.NO_WRAP)
          val cipherBytes = Base64.decode(parts[2], Base64.NO_WRAP)
          val key = getOrCreateKey() ?: return null
          val cipher = Cipher.getInstance(TRANSFORMATION)
          cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
          String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }
        payload.startsWith("FALLBACK:") -> {
          val raw = payload.removePrefix("FALLBACK:")
          String(Base64.decode(raw, Base64.NO_WRAP), Charsets.UTF_8)
        }
        else -> null
      }
    } catch (_: Throwable) {
      null
    }
  }

  companion object {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_GITHUB_TOKEN_CIPHER = "github_token_cipher_v1"
  }
}
