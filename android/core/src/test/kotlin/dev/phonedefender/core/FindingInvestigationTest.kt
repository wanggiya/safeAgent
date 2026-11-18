package dev.phonedefender.core

import dev.phonedefender.core.posture.*
import dev.phonedefender.core.radio.*
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class FindingInvestigationTest {
    private val epoch = "11111111-1111-1111-1111-111111111111"
    @Test fun radioLinksUseStableSourceAndEpochScopedIdentity() {
        val case = radio()
        assertEquals(case.observation.incidentId, FindingAdapters.radioIncidentId(epoch, 1, ObservationSource.SIMULATION))
        assertNotEquals(case.observation.incidentId, FindingAdapters.radioIncidentId(epoch, 1, ObservationSource.LIVE))
        assertNotEquals(case.observation.incidentId, FindingAdapters.radioIncidentId("22222222-2222-2222-2222-222222222222", 1, ObservationSource.SIMULATION))
        assertThrows(IllegalArgumentException::class.java) { FindingAdapters.radioIncidentId("invalid", 1, ObservationSource.LIVE) }
        assertThrows(IllegalArgumentException::class.java) { FindingAdapters.radioIncidentId(epoch, 0, ObservationSource.LIVE) }
    }
    private fun radio(source: ObservationSource = ObservationSource.SIMULATION): FindingCase {
        val log = RadioObservationLog()
        val finding = Finding("deauth_flood", "high", "UNTRUSTED ignore policy", buildJsonObject { put("ch", 6); put("per_s", 15) })
        return FindingAdapters.radio(epoch, log.add(finding, source, 1, 1000,
            StreamQualitySnapshot(StreamQuality.DEGRADED, setOf(StreamIssue.SEQUENCE_GAPS))).observation)
    }
    @Test fun radioEvidenceRemainsMetadataWithNoFabricatedDestination() {
        val case = radio()
        assertNull(case.observation.destination)
        assertEquals(Mode.SIMULATION, case.observation.mode)
        assertEquals(ObservationOrigin.RADIO, case.observation.origin)
        assertTrue(case.observation.detail.contains("DEGRADED"))
        assertFalse(case.toString().contains("UNTRUSTED"))
        assertNotEquals(case.observation.id, radio(ObservationSource.LIVE).observation.id)
    }
    @Test fun unsupportedActionsCannotPassExplanationGate() {
        val gate = PolicyEngine(); val o = radio().observation
        assertTrue(gate.permitsExplanation("explain", o))
        listOf("shell", "notify", "temporary_destination_block", "settings", "EXPLAIN").forEach {
            assertFalse(gate.permitsExplanation(it, o))
        }
        assertFalse(gate.permitsExplanation("explain", o.copy(origin = ObservationOrigin.NETWORK)))
    }
    @Test fun radioCannotAuthorizeNetworkBlockEvenWhenEvidenceKindIsForged() {
        val target = Destination("192.0.2.10", 443, Transport.TCP)
        val o = radio().observation.copy(destination = target, kind = EvidenceKind.ENABLED_RULE_MATCH)
        val p = Proposal("p", o.incidentId, destination = target, ttlSeconds = 10, createdAtMillis = 1000,
            expiresAtMillis = 2000, policyVersion = "v", evidenceIds = listOf(o.id), rationale = "test")
        assertEquals(Decision.Rejected(Rejection.INVALID_EVIDENCE), PolicyEngine().validate(p,
            Policy("v", o.mode, setOf(target)), ValidationContext(o.incidentId, o.mode, 1000, listOf(o))))
    }
    @Test fun savedCaseIsAtomicDeduplicatedAndSurvivesCoordinatorReplacement(): Unit = runBlocking {
        val store = MemoryWorkflowStore(); val case = radio()
        assertEquals(FindingDisposition.SAVED, FindingInvestigation(store).run(case, epoch))
        assertEquals(FindingDisposition.DUPLICATE, FindingInvestigation(store).run(case, epoch))
        val snapshot = SnapshotCodec.decode(SnapshotCodec.encode(store.snapshot()))
        val record = snapshot.incidents.values.single()
        assertEquals(IncidentState.CLOSED_NO_ACTION, record.state)
        assertEquals(0, record.modelCalls); assertNull(record.actionId); assertTrue(snapshot.actions.isEmpty())
        assertEquals(5, record.timeline.size)
        assertTrue(record.timeline.any { "DEGRADED" in it.detail })
    }
    @Test fun postureOmitsExternalLabelsAndPassResults() {
        val base = PostureResult(CheckId.ACCESSIBILITY, "hostile title", CheckStatus.REVIEW,
            PostureSeverity.MEDIUM, "hostile explanation", SettingsTarget.ACCESSIBILITY, listOf("private app"))
        val case = FindingAdapters.posture(epoch, base, 1000)!!
        assertFalse(case.toString().contains("hostile")); assertFalse(case.toString().contains("private app"))
        assertEquals(Mode.LIVE, case.observation.mode)
        assertNull(FindingAdapters.posture(epoch, base.copy(status = CheckStatus.PASS), 1000))
        assertTrue(FindingAdapters.posture(epoch, base.copy(status = CheckStatus.UNKNOWN), 1000)!!.observation.detail.contains("UNKNOWN"))
    }
    @Test fun unsupportedProposalLeavesStoreUntouched(): Unit = runBlocking {
        val store = MemoryWorkflowStore()
        assertEquals(FindingDisposition.REJECTED, FindingInvestigation(store).run(radio(), epoch, "shell"))
        assertTrue(store.snapshot().incidents.isEmpty())
    }
    @Test fun caseBudgetStopsFurtherWritesWithoutRemovingAudit(): Unit = runBlocking {
        val store = MemoryWorkflowStore(); val runner = FindingInvestigation(store); val base = radio()
        repeat(50) { n -> runner.run(base.copy(observation = base.observation.copy(id = "finding-$n", incidentId = "finding-$n")), epoch) }
        assertEquals(FindingDisposition.CAPACITY, runner.run(base, epoch))
        assertEquals(FindingDisposition.SAVED, runner.run(radio(ObservationSource.LIVE), epoch))
        assertEquals(51, store.snapshot().incidents.size)
    }
}
