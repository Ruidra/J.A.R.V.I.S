package com.example.data.security

import android.util.Base64
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoHelper {
    // 16-byte fixed IV for local vault encryption
    private val INIT_VECTOR = "JarvisVaultIv16b".toByteArray(Charsets.UTF_8)
    private val MASTER_SEED = "JARVIS_OFFLINE_SECURE_ENCRYPTED_VAULT_KEY_2026".toByteArray(Charsets.UTF_8)

    private fun getSecretKey(): SecretKeySpec {
        val sha = MessageDigest.getInstance("SHA-256")
        val keyBytes = sha.digest(MASTER_SEED).copyOf(16) // 128-bit AES key
        return SecretKeySpec(keyBytes, "AES")
    }

    fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return try {
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            val keySpec = getSecretKey()
            val ivSpec = IvParameterSpec(INIT_VECTOR)
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, ivSpec)
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(encrypted, Base64.NO_WRAP)
        } catch (e: Exception) {
            plainText
        }
    }

    fun decrypt(cipherText: String): String {
        if (cipherText.isEmpty()) return ""
        return try {
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            val keySpec = getSecretKey()
            val ivSpec = IvParameterSpec(INIT_VECTOR)
            cipher.init(Cipher.DECRYPT_MODE, keySpec, ivSpec)
            val decoded = Base64.decode(cipherText, Base64.NO_WRAP)
            String(cipher.doFinal(decoded), Charsets.UTF_8)
        } catch (e: Exception) {
            cipherText
        }
    }

    fun hashPasscode(passcode: String): String {
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(passcode.toByteArray(Charsets.UTF_8))
            digest.joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            passcode
        }
    }
}
