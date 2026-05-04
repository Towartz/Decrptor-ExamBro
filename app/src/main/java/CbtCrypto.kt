package com.ridev.cbtmanager

import android.util.Base64
import org.json.JSONObject
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object CbtCrypto {

    private const val PASSPHRASE  = "MySuperSecretKey123"
    private const val SALT_STR    = "MySaltValue"
    private const val ITERATIONS  = 65536
    private const val KEY_LEN     = 256  // bits

    // ── Key Derivation ─────────────────────────────────────────────────────────

    private fun deriveKey(): ByteArray {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(
            PASSPHRASE.toCharArray(),
            SALT_STR.toByteArray(Charsets.UTF_8),
            ITERATIONS,
            KEY_LEN
        )
        return factory.generateSecret(spec).encoded
    }

    // ── Decrypt ────────────────────────────────────────────────────────────────

    /**
     * Decrypt .cbt JSON string → returns decoded payload as JSONObject.
     * Throws on any error (bad format, wrong key, etc).
     */
    fun decode(cbtJson: String): JSONObject {
        val wrapper = JSONObject(cbtJson)
        val meta = wrapper.optJSONObject("meta")

        // If not encrypted, return payload directly
        if (meta == null || !meta.optBoolean("encrypted", false)) {
            return wrapper.optJSONObject("payload") ?: wrapper
        }

        val payloadB64 = wrapper.getString("payload")
        val raw = Base64.decode(payloadB64, Base64.DEFAULT)

        val key  = deriveKey()
        val iv   = raw.sliceArray(0..15)
        val ct   = raw.sliceArray(16 until raw.size)

        val keySpec = SecretKeySpec(key, "AES")
        val ivSpec  = IvParameterSpec(iv)
        val cipher  = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, keySpec, ivSpec)

        val plain = cipher.doFinal(ct)
        return JSONObject(String(plain, Charsets.UTF_8))
    }

    // ── Encrypt ────────────────────────────────────────────────────────────────

    /**
     * Encrypt a JSONObject payload → returns .cbt JSON string.
     */
    fun encode(payload: JSONObject): String {
        val plain  = payload.toString().toByteArray(Charsets.UTF_8)
        val key    = deriveKey()
        val keySpec = SecretKeySpec(key, "AES")

        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, keySpec)

        val iv  = cipher.iv
        val ct  = cipher.doFinal(plain)
        val raw = iv + ct

        val payloadB64 = Base64.encodeToString(raw, Base64.NO_WRAP)

        val wrapper = JSONObject()
        val meta = JSONObject().apply {
            put("version", 1)
            put("encrypted", true)
            put("algorithm", "AES-256-CBC")
        }
        wrapper.put("meta", meta)
        wrapper.put("payload", payloadB64)
        return wrapper.toString(2)
    }

    // ── Apply Replacements ─────────────────────────────────────────────────────

    data class ChangeEntry(val key: String, val oldVal: Any?, val newVal: Any)

    /**
     * Apply rep (replacement map) to decoded payload.
     * Only non-null, non-empty entries in rep are applied.
     * Returns modified copy + list of changes.
     */
    fun applyReplacements(
        payload: JSONObject,
        rep: JSONObject
    ): Pair<JSONObject, List<ChangeEntry>> {
        val result  = JSONObject(payload.toString())
        val changes = mutableListOf<ChangeEntry>()

        rep.keys().forEach { key ->
            if (key == "__comment__") return@forEach
            val newVal = rep.get(key)

            // Skip empty / null entries
            if (newVal == null || newVal == "" || newVal == JSONObject.NULL) return@forEach

            val oldVal = result.opt(key)

            // Type-aware coercion
            val coerced: Any = when (oldVal) {
                is Boolean -> when {
                    newVal is Boolean -> newVal
                    newVal.toString().lowercase() in listOf("true","1","yes") -> true
                    newVal.toString().lowercase() in listOf("false","0","no") -> false
                    else -> newVal
                }
                is Int -> newVal.toString().toIntOrNull() ?: newVal
                is Long -> newVal.toString().toLongOrNull() ?: newVal
                is Double -> newVal.toString().toDoubleOrNull() ?: newVal
                else -> newVal
            }

            if (oldVal != coerced) {
                result.put(key, coerced)
                changes.add(ChangeEntry(key, oldVal, coerced))
            }
        }

        return Pair(result, changes)
    }
}
