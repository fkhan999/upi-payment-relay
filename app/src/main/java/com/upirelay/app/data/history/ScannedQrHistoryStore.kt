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

    fun exportJson(): String {
        val entries = loadAll()
        val root = JSONObject().apply {
            put("version", 1)
            put("exportedAtMillis", System.currentTimeMillis())
            put("entries", toJsonArray(entries))
        }
        return root.toString(2)
    }

    fun importJson(rawJson: String): Result<List<ScannedQrHistoryEntry>> = runCatching {
        val trimmed = rawJson.trim()
        val array = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONObject(trimmed).getJSONArray("entries")
        }

        val imported = buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val rawUri = obj.getString("rawUri")
                add(
                    ScannedQrHistoryEntry(
                        id = obj.optString("id").takeIf { it.isNotEmpty() }
                            ?: UUID.randomUUID().toString(),
                        rawUri = rawUri,
                        payeeVpa = obj.optString("payeeVpa").takeIf { it.isNotEmpty() },
                        payeeName = obj.optString("payeeName").takeIf { it.isNotEmpty() },
                        amount = obj.optString("amount").takeIf { it.isNotEmpty() },
                        currency = obj.optString("currency").takeIf { it.isNotEmpty() },
                        scannedAtMillis = obj.optLong("scannedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val mergedByUri = LinkedHashMap<String, ScannedQrHistoryEntry>()
        for (entry in (loadAll() + imported).sortedByDescending { it.scannedAtMillis }) {
            mergedByUri.putIfAbsent(entry.rawUri, entry)
        }
        val merged = mergedByUri.values.toList()
        save(merged)
        merged
    }

    private fun save(entries: List<ScannedQrHistoryEntry>) {
        prefs.edit().putString(KEY_HISTORY, toJsonArray(entries).toString()).apply()
    }

    private fun toJsonArray(entries: List<ScannedQrHistoryEntry>): JSONArray {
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
        return array
    }

    companion object {
        private const val PREFS_NAME = "upi_relay_history"
        private const val KEY_HISTORY = "scanned_qr_history"
    }
}
