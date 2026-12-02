package dev.phonedefender.core.models

import dev.phonedefender.core.Mode
import dev.phonedefender.core.actions.CatalogFinding
import dev.phonedefender.core.radio.SensorFindingKind
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class ExplanationSessionTest {
    private fun request(id: String = "case") = ExplanationRequest(id, CatalogFinding.Radio(SensorFindingKind.DEAUTH_FLOOD, Mode.SIMULATION))
    @Test fun `binding shows template data without making model call and double taps admit one job`() = runTest {
        var calls = 0
        val waiting = CompletableDeferred<RoutedExplanation>()
        val session = ExplanationSession(this) { _, _ -> calls++; waiting.await() }
        session.bind(request()); assertEquals(0, calls)
        assertTrue(ExplanationPrivacy.template(session.state.value.request!!).startsWith("SIMULATION."))
        session.start(true); session.start(true); testScheduler.runCurrent()
        assertEquals(1, calls); assertTrue(session.state.value.busy)
        waiting.complete(RoutedExplanation("Generic", ExplanationSource.CLOUD))
        testScheduler.runCurrent(); assertEquals("Generic", session.state.value.result?.text)
    }
    @Test fun `recreation binding same request preserves pending result without extra call`() = runTest {
        val waiting = CompletableDeferred<RoutedExplanation>(); var calls = 0
        val session = ExplanationSession(this) { _, _ -> calls++; waiting.await() }
        session.bind(request()); session.start(true); testScheduler.runCurrent()
        session.bind(request()); assertTrue(session.state.value.busy)
        waiting.complete(RoutedExplanation("Answer", ExplanationSource.CLOUD_CACHE)); testScheduler.runCurrent()
        session.bind(request()); assertEquals(1, calls); assertEquals(ExplanationSource.CLOUD_CACHE, session.state.value.result?.source)
    }
    @Test fun `cancel and rebind reject late noncooperative results`() = runTest {
        val waiting = CompletableDeferred<Unit>()
        val session = ExplanationSession(this) { _, _ -> withContext(NonCancellable) {
            waiting.await(); RoutedExplanation("Late old answer", ExplanationSource.CLOUD)
        } }
        session.bind(request("old")); session.start(true); testScheduler.runCurrent()
        session.cancel(); session.bind(request("new")); waiting.complete(Unit); testScheduler.runCurrent()
        assertNull(session.state.value.result); assertEquals("new", session.state.value.request?.incidentId)
        assertFalse(session.state.value.busy)
    }
    @Test fun `provider errors retain offline fallback and controls can clear previously shown cloud text`() = runTest {
        val session = ExplanationSession(this) { _, _ -> error("private model error") }
        session.bind(request()); session.start(false); testScheduler.runCurrent()
        assertEquals(ExplanationSource.TEMPLATE, session.state.value.result?.source)
        assertFalse(session.state.value.result!!.text.contains("private model error"))
        session.clearResult(); assertNull(session.state.value.result)
    }
    @Test fun `cancel clears busy immediately and records cancellation without automatic retry`() = runTest {
        var calls = 0
        val session = ExplanationSession(this) { _, _ -> calls++; awaitCancellation() }
        session.bind(request()); session.start(true); testScheduler.runCurrent(); session.cancel()
        assertFalse(session.state.value.busy); assertTrue(session.state.value.cancelled)
        testScheduler.runCurrent(); assertEquals(1, calls); assertNull(session.state.value.result)
    }
}
