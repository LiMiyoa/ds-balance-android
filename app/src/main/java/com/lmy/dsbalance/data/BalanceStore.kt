package com.lmy.dsbalance.data

import android.annotation.SuppressLint
import android.content.Context
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString

data class RecordResult(
    val snapshot: BalanceSnapshot,
    val history: List<BalanceSnapshot>,
)

/**
 * App-private cache of the most recent balance and the locally recorded trend.
 * Only balance data is kept here; the API key is handled by [CredentialStore].
 */
@SuppressLint("ApplySharedPref") // Calls run on Dispatchers.IO; synchronous commits keep cache and history consistent.
class BalanceStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun readSnapshot(): BalanceSnapshot? {
        val raw = prefs.getString(KEY_SNAPSHOT, null) ?: return null
        return try {
            AppJson.decodeFromString<BalanceSnapshot>(raw)
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    @Synchronized
    fun readHistory(): List<BalanceSnapshot> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            AppJson.decodeFromString<List<BalanceSnapshot>>(raw)
        } catch (_: SerializationException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }

    @Synchronized
    fun record(snapshot: BalanceSnapshot): RecordResult {
        val updatedHistory = appendSnapshot(readHistory(), snapshot)
        prefs.edit()
            .putString(KEY_SNAPSHOT, AppJson.encodeToString(snapshot))
            .putString(KEY_HISTORY, AppJson.encodeToString(updatedHistory))
            .commit()
        return RecordResult(snapshot = snapshot, history = updatedHistory)
    }

    @Synchronized
    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).commit()
    }

    @Synchronized
    fun clearAll() {
        prefs.edit().clear().commit()
    }

    private companion object {
        const val PREFS_NAME = "ds_balance_local_data"
        const val KEY_SNAPSHOT = "latest_snapshot"
        const val KEY_HISTORY = "balance_history"
    }
}
