package com.example.dorm.data.server

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import java.security.KeyStore
import java.time.LocalDate
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class ServerStore(context: Context) {
    private val prefs = context.getSharedPreferences("real_backend_v1", Context.MODE_PRIVATE)
    private val alias = "dorm_real_backend_session_v1"
    private val origin = ServerConfig.BASE_URL
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    private fun b64(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun bytes(s: String) = Base64.decode(s, Base64.NO_WRAP)
    fun saveToken(token: String) {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = b64(c.iv) + ":" + b64(c.doFinal(token.toByteArray(Charsets.UTF_8)))
        check(prefs.edit().putString("token:$origin", encrypted).commit())
    }
    fun token(): String? = runCatching {
        val saved = prefs.getString("token:$origin", null) ?: return null
        val parts = saved.split(':')
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes(parts[0])))
        String(c.doFinal(bytes(parts[1])), Charsets.UTF_8)
    }.getOrNull()
    fun clearToken() { prefs.edit().remove("token:$origin").commit() }
    private fun account(p: ServerProfile) = "$origin:${p.id}:${p.dormId}"
    private fun readSlots(key: String) = runCatching { JSONArray(prefs.getString(key, "[]")).objects().map { parseSlot(it) } }.getOrDefault(emptyList())
    private fun json(slots: List<ServerSlot>) = JSONArray().apply { slots.forEach { put(slotJson(it)) } }.toString()
    fun own(p: ServerProfile) = readSlots("own:${account(p)}")
    fun saveOwn(p: ServerProfile, slots: List<ServerSlot>) { check(prefs.edit().putString("own:${account(p)}", json(slots)).commit()) }
    fun guide(p: ServerProfile): Set<Int> = prefs.getStringSet("guide:${account(p)}", emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
    fun saveGuide(p: ServerProfile, steps: Set<Int>) { prefs.edit().putStringSet("guide:${account(p)}", steps.map { it.toString() }.toSet()).apply() }
    fun cache(p: ServerProfile, day: LocalDate): Pair<List<ServerSlot>, Long>? {
        val k = "slots:${account(p)}:$day"
        val stamp = prefs.getLong("updated:$k", 0)
        return if (stamp == 0L) null else readSlots(k) to stamp
    }
    fun saveCache(p: ServerProfile, day: LocalDate, slots: List<ServerSlot>) {
        val k = "slots:${account(p)}:$day"
        prefs.edit().putString(k, json(slots)).putLong("updated:$k", System.currentTimeMillis()).apply()
    }
}
