package dev.phonedefender.app.models

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.core.*
import dev.phonedefender.core.actions.CatalogFinding
import dev.phonedefender.core.models.*
import dev.phonedefender.core.radio.SensorFindingKind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ModelLedgerTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val prefs = context.getSharedPreferences("model-ledger-v1", Context.MODE_PRIVATE)
    private fun restored(block: suspend () -> Unit) = runBlocking {
        val before = prefs.getString("state", null)
        try { check(prefs.edit().remove("state").commit()); block() }
        finally { check(prefs.edit().putString("state", before).commit()) }
    }
    private val clock = object : Clock { override fun nowMillis() = 86_400_000L }
    private fun request(id: String) = ExplanationRequest(id, CatalogFinding.Radio(SensorFindingKind.DEAUTH_FLOOD, Mode.SIMULATION))
    private val failingProvider = object : ModelProvider {
        override suspend fun respond(role: Role, context: InvestigationContext): String = error("Synthetic offline provider")
    }
    @Test fun defaultOffAndBudgetReservationSurviveStoreReopen() = restored {
        val controls = ModelControls(PreferenceModelLedger(context), clock)
        assertFalse(controls.status().consent)
        controls.consent(true); controls.limit(1)
        val result = ModelRouter(controls, clock, failingProvider).explain(request("synthetic-private-identity"), true)
        assertEquals(RouteReason.PROVIDER_FAILED, result.reason)
        val reopened = ModelControls(PreferenceModelLedger(context), clock)
        assertTrue(reopened.status().consent); assertEquals(1, reopened.status().used)
        assertEquals(RouteReason.INCIDENT_BUDGET,
            ModelRouter(reopened, clock, failingProvider).explain(request("synthetic-private-identity"), true).reason)
        assertFalse(prefs.getString("state", "")!!.contains("synthetic-private-identity"))
        reopened.consent(false); reopened.consent(true)
        assertEquals(RouteReason.DAILY_BUDGET, ModelRouter(reopened, clock, failingProvider).explain(request("next"), true).reason)
    }
    @Test fun corruptLedgerBlocksCloudAndDoesNotSilentlyResetBudget() = restored {
        check(prefs.edit().putString("state", "{corrupted-synthetic-record").commit())
        val result = ModelRouter(ModelControls(PreferenceModelLedger(context), clock), clock, failingProvider)
            .explain(request("synthetic"), true)
        assertEquals(RouteReason.STORAGE_UNAVAILABLE, result.reason)
        assertEquals(ExplanationSource.TEMPLATE, result.source)
        assertEquals("{corrupted-synthetic-record", prefs.getString("state", null))
    }
}
