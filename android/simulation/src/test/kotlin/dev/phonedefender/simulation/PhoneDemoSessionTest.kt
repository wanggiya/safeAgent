package dev.phonedefender.simulation

import dev.phonedefender.core.*
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class PhoneDemoSessionTest {
    @Test fun eachPhoneScenarioUsesTheRealCoreAndPassesItsOwnChecks() = runTest {
        val session = PhoneDemoSession(MemoryWorkflowStore())
        PhoneScenario.entries.forEach { assertTrue(session.run(it).passed, it.name) }
        assertEquals(4, session.history().size)
        assertEquals(2, session.applyEffects)
    }

    @Test fun historySurvivesSessionReplacementWithoutResurrectingRules() = runTest {
        val store = MemoryWorkflowStore()
        val first = PhoneDemoSession(store)
        val record = first.run(PhoneScenario.BLOCK)
        val reopened = PhoneDemoSession(store)
        assertEquals(record.incident.context.incidentId, reopened.history().single().incident.context.incidentId)
        assertTrue(reopened.history().single().passed)
        assertEquals(0, reopened.applyEffects)
        assertTrue(reopened.run(PhoneScenario.RECOVERY).passed)
        assertEquals(1, reopened.applyEffects)
    }

    @Test fun concurrentRequestsAreSerializedAndKeepSeparateHistory() = runTest {
        val session = PhoneDemoSession(MemoryWorkflowStore())
        val records = awaitAll(async { session.run(PhoneScenario.BLOCK) }, async { session.run(PhoneScenario.BLOCK) })
        assertTrue(records.all { it.passed })
        assertEquals(2, records.map { it.incident.context.incidentId }.distinct().size)
        assertEquals(2, session.history().size)
    }

    @Test fun anInterruptedSavedTestIsNeverReportedAsAPassedTest() = runTest {
        val store = MemoryWorkflowStore()
        val id = "phone-block-interrupted"
        val context = InvestigationContext(id, emptyList(), "v1")
        val proposal = Proposal("action", id, destination = Demo.target, ttlSeconds = 20,
            createdAtMillis = 1000, expiresAtMillis = 31_000, policyVersion = "v1",
            evidenceIds = listOf("obs"), rationale = "Fixture")
        val intent = ActionIntent(proposal, Mode.SIMULATION, PolicyEngine().digest(proposal, Mode.SIMULATION),
            "before", phase = ActionPhase.ACTIVE, receipt = ActionReceipt("action", "rule", Mode.SIMULATION),
            verification = Verification(Outcome.SUPPORTED, Mode.SIMULATION, listOf("endpoint")))
        store.transaction { data ->
            val incident = StoredIncident(context, Mode.SIMULATION, "before", actionId = "action")
                .event(IncidentState.CLOSED, "Interrupted before final test checks")
            StoreChange(data.copy(epoch = "before", incidents = mapOf(id to incident), actions = mapOf("action" to intent)), Unit)
        }
        val record = PhoneDemoSession(store).history().single()
        assertNotNull(record.action?.reconciliation)
        assertFalse(record.finished)
        assertFalse(record.passed)
    }
}
