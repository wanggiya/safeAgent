package dev.phonedefender.app.models

import android.content.Context
import dev.phonedefender.core.Clock
import dev.phonedefender.core.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Single app process. No raw IDs, prompt text, model response, key or API endpoint is stored. */
class PreferenceModelLedger(context: Context) : ModelLedgerStore {
    private val preferences = context.applicationContext.getSharedPreferences("model-ledger-v1", Context.MODE_PRIVATE)
    override suspend fun <T> transaction(change: (ModelLedger) -> LedgerChange<T>): T = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val raw = preferences.getString("state", null)
            check(raw == null || raw.length <= 150_000)
            val old = if (raw == null) ModelLedger() else json.decodeFromString<ModelLedger>(raw)
            old.validate()
            val result = change(old)
            result.state.validate()
            if (result.state != old) {
                val encoded = json.encodeToString(result.state)
                check(encoded.length <= 150_000)
                check(preferences.edit().putString("state", encoded).commit())
            }
            result.result
        }
    }
    companion object {
        private val lock = Any()
        private val json = Json { ignoreUnknownKeys = false }
    }
}

/** One controls object per app process, shared by settings and future M5 router. */
object AppModelControls {
    @Volatile private var instance: ModelControls? = null
    fun get(context: Context): ModelControls = instance ?: synchronized(this) {
        instance ?: ModelControls(PreferenceModelLedger(context), object : Clock {
            override fun nowMillis() = System.currentTimeMillis()
        }).also { instance = it }
    }
}
