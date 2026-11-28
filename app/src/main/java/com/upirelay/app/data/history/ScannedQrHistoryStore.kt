package com.upirelay.app.data.history

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ScannedQrHistoryEntry(
    val id: String,
    val rawUri: String,
    val payeeVpa: String?,
    val payeeName: String?,
    val amount: String?,
    val currency: String?,
    val scannedAtMillis: Long
)

/**
 * Persists scanned QR history locally on-device using SharedPreferences + JSON.
 * Never transmits any data off-device.
 */
class ScannedQrHistoryStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun loadAll(): List<ScannedQrHistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        ScannedQrHistoryEntry(
                            id = obj.getString("id"),
                            rawUri = obj.getString("rawUri"),
                            payeeVpa = obj.optString("payeeVpa").takeIf { it.isNotEmpty() },
                            payeeName = obj.optString("payeeName").takeIf { it.isNotEmpty() },
                            amount = obj.optString("amount").takeIf { it.isNotEmpty() },
                            currency = obj.optString("currency").takeIf { it.isNotEmpty() },
                            scannedAtMillis = obj.getLong("scannedAtMillis")
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun add(
        rawUri: String,
        payeeVpa: String?,
        payeeName: String?,
        amount: String?,
        currency: String?
    ): List<ScannedQrHistoryEntry> {
        val current = loadAll().filterNot { it.rawUri == rawUri }
        val entry = ScannedQrHistoryEntry(
            id = UUID.randomUUID().toString(),
            rawUri = rawUri,
            payeeVpa = payeeVpa,
            payeeName = payeeName,
            amount = amount,
            currency = currency,
            scannedAtMillis = System.currentTimeMillis()
        )
        val updated = listOf(entry) + current
        save(updated)
        return updated
    }

    fun removeByIds(ids: Set<String>): List<ScannedQrHistoryEntry> {
        val updated = loadAll().filterNot { it.id in ids }
        save(updated)
        return updated
    }

    fun remove(id: String): List<ScannedQrHistoryEntry> {
        val updated = loadAll().filterNot { it.id == id }
        save(updated)
        return updated
    }

    fun clear(): List<ScannedQrHistoryEntry> {
        prefs.edit().remove(KEY_HISTORY).apply()
        return emptyList()
    }

    private fun save(entries: List<ScannedQrHistoryEntry>) {
        val array = JSONArray()
        for (entry in entries) {
            val obj = JSONObject().apply {
                put("id", entry.id)
                put("rawUri", entry.rawUri)
                put("payeeVpa", entry.payeeVpa ?: "")
                put("payeeName", entry.payeeName ?: "")
                put("amount", entry.amount ?: "")
                put("currency", entry.currency ?: "")
                put("scannedAtMillis", entry.scannedAtMillis)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "upi_relay_history"
        private const val KEY_HISTORY = "scanned_qr_history"
    }
}
