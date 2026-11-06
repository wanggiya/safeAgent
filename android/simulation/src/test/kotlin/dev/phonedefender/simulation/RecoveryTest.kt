package dev.phonedefender.simulation

import dev.phonedefender.core.*
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class RecoveryTest {
    @TempDir lateinit var directory: Path
    private val clock = FakeClock()
    private val enforcer = SimulatedEnforcer(clock)
    private val policy = Policy("v1", Mode.SIMULATION, setOf(Demo.target))
    private val verifier = object : Verifier {
        override suspend fun check(receipt: ActionReceipt) = Verification(Outcome.SUPPORTED, Mode.SIMULATION, listOf("endpoint"))
    }
    private fun store() = FileWorkflowStore(directory.resolve("workflow.json"))
    private fun context(id: String = "i") = InvestigationContext(id, listOf(Observation(
        "obs", id, Mode.SIMULATION, clock.nowMillis(), Demo.target, EvidenceKind.ENABLED_RULE_MATCH, "fixture"
    )), "v1")
    private fun proposal(id: String = "i") = Proposal("action-" + id, id, destination = Demo.target,
        ttlSeconds = 20, createdAtMillis = clock.nowMillis(), expiresAtMillis = clock.nowMillis() + 30_000,
        policyVersion = "v1", evidenceIds = listOf("obs"), rationale = "Enabled fixture rule")
    private fun runner(
        store: WorkflowStore = store(), epoch: String = "first", id: String = "i",
        adapter: Enforcer = enforcer, model: ModelProvider = FakeModelProvider(proposal(id)),
        verification: Verifier = verifier
    ) = Investigation(clock, PolicyEngine(), model, adapter, verification, store = store, epoch = epoch)

    private class Crash : Error("Simulated process termination")
    private suspend fun expectCrash(block: suspend () -> Unit) {
        try { block(); fail<Unit>("Expected injected crash") } catch (_: Crash) { }
    }
    private class FailingStore(
        private val delegate: WorkflowStore,
        private val reject: (WorkflowSnapshot, WorkflowSnapshot) -> Boolean
    ) : WorkflowStore {
        override val operationMutex get() = delegate.operationMutex
        override suspend fun snapshot() = delegate.snapshot()
        override suspend fun <T> transaction(block: (WorkflowSnapshot) -> StoreChange<T>): T =
            delegate.transaction { before ->
                block(before).also { if (reject(before, it.snapshot)) throw StorageException("Injected failed commit") }
            }
    }

    @Test fun failedIntentCommitNeverDispatchesAndRollsBackReservation(): Unit = runBlocking {
        val failing = FailingStore(store()) { before, after -> before.actions.isEmpty() && after.actions.isNotEmpty() }
        try { runner(failing).run(context(), policy); fail<Unit>("Expected storage failure") }
        catch (_: StorageException) { }
        assertEquals(0, enforcer.applyCount)
        val reopened = store().snapshot()
        assertTrue(reopened.actions.isEmpty())
        assertTrue(reopened.cooldowns.isEmpty())
        assertEquals(3, reopened.incidents.getValue("i").modelCalls)
        RecoveryCoordinator(store(), enforcer, clock, "second").reconcile()
        assertEquals(IncidentState.INCONCLUSIVE, store().snapshot().incidents.getValue("i").state)
    }

    @Test fun crashAfterIntentBeforeApplyIsCancelledWithoutReplay(): Unit = runBlocking {
        val crashBefore = object : Enforcer by enforcer {
            override suspend fun apply(action: ValidatedAction): ActionReceipt = throw Crash()
        }
        expectCrash { runner(adapter = crashBefore).run(context(), policy) }
        assertEquals(ActionPhase.PREPARED, store().snapshot().actions.getValue("action-i").phase)
        assertEquals(RecoveryReport(1, 0), RecoveryCoordinator(store(), enforcer, clock, "second").reconcile())
        assertEquals(0, enforcer.applyCount)
        assertEquals(ActionPhase.RESOLVED, store().snapshot().actions.getValue("action-i").phase)
    }

    @Test fun crashAfterApplyBeforeReceiptIsRecoveredWithoutDuplicateEffect(): Unit = runBlocking {
        val crashAfter = object : Enforcer by enforcer {
            override suspend fun apply(action: ValidatedAction): ActionReceipt {
                enforcer.apply(action)
                throw Crash()
            }
        }
        expectCrash { runner(adapter = crashAfter).run(context(), policy) }
        assertFalse(enforcer.allows(Demo.target))
        assertNull(store().snapshot().actions.getValue("action-i").receipt)
        val oldTimeline = store().snapshot().incidents.getValue("i").timeline
        assertEquals(RecoveryReport(1, 0), RecoveryCoordinator(store(), enforcer, clock, "second").reconcile())
        assertTrue(enforcer.allows(Demo.target))
        assertEquals(1, enforcer.applyCount)
        val timeline = store().snapshot().incidents.getValue("i").timeline
        assertEquals(oldTimeline, timeline.take(oldTimeline.size))
        assertEquals((1..timeline.size).toList(), timeline.map { it.sequence })
        assertEquals(RecoveryReport(0, 0), RecoveryCoordinator(store(), enforcer, clock, "third").reconcile())
        assertEquals(1, enforcer.applyCount)
    }

    @Test fun failedReceiptCommitLeavesIntentAvailableOnDisk(): Unit = runBlocking {
        val failing = FailingStore(store()) { before, after ->
            before.actions["action-i"]?.receipt == null && after.actions["action-i"]?.receipt != null
        }
        try { runner(failing).run(context(), policy); fail<Unit>("Expected storage failure") }
        catch (_: StorageException) { }
        assertEquals(1, enforcer.applyCount)
        assertNull(store().snapshot().actions.getValue("action-i").receipt)
        RecoveryCoordinator(store(), enforcer, clock, "second").reconcile()
        assertTrue(enforcer.allows(Demo.target))
        assertEquals(1, enforcer.applyCount)
    }

    @Test fun repeatedRestartsPreserveBudgetCooldownAndNeverReapply(): Unit = runBlocking {
        runner().run(context(), policy)
        repeat(3) { RecoveryCoordinator(store(), enforcer, clock, "restart-" + it).reconcile() }
        assertTrue(enforcer.allows(Demo.target))
        assertEquals(IncidentState.REJECTED, runner(epoch = "restart-2").run(context(), policy).state)
        val cooled = runner(epoch = "restart-2", id = "other").run(context("other"), policy)
        assertEquals(IncidentState.REJECTED, cooled.state)
        assertTrue(cooled.timeline.any { it.detail == Rejection.COOLDOWN.name })
        assertEquals(3, store().snapshot().incidents.getValue("i").modelCalls)
        assertEquals(1, enforcer.applyCount)
        clock.advance(60_000)
        assertEquals(IncidentState.CLOSED, runner(epoch = "restart-2", id = "later").run(context("later"), policy).state)
    }

    @Test fun distinctCoordinatorsAndStoreHandlesCannotDispatchSameIncidentTwice(): Unit = runBlocking {
        val results = awaitAll(async { runner().run(context(), policy) }, async { runner().run(context(), policy) })
        assertEquals(1, enforcer.applyCount)
        assertEquals(1, results.count { it.state == IncidentState.REJECTED })
    }

    @Test fun unknownEnforcementRemainsUnresolvedAndBlocksNewDispatch(): Unit = runBlocking {
        runner().run(context(), policy)
        val unknown = object : Enforcer by enforcer {
            override suspend fun inspect(actionId: String) = EnforcementStatus.Unknown
        }
        repeat(2) {
            assertEquals(RecoveryReport(0, 1), RecoveryCoordinator(store(), unknown, clock, "second").reconcile())
        }
        val result = runner(epoch = "second", id = "other", adapter = unknown).run(context("other"), policy)
        assertEquals(IncidentState.UNRESOLVED, result.state)
        assertEquals(1, enforcer.applyCount)
        assertNotEquals(ActionPhase.RESOLVED, store().snapshot().actions.getValue("action-i").phase)
    }

    @Test fun failedOrUnconfirmedRemovalRemainsRetryable(): Unit = runBlocking {
        runner().run(context(), policy)
        val noRemoval = object : Enforcer by enforcer {
            override suspend fun removeOwnedRule(ruleId: String) = Unit
        }
        assertEquals(RecoveryReport(0, 1), RecoveryCoordinator(store(), noRemoval, clock, "second").reconcile())
        assertEquals(ActionPhase.REMOVE_PENDING, store().snapshot().actions.getValue("action-i").phase)
        val failedRemoval = object : Enforcer by enforcer {
            override suspend fun removeOwnedRule(ruleId: String): Unit = error("Disconnected")
        }
        assertEquals(RecoveryReport(0, 1), RecoveryCoordinator(store(), failedRemoval, clock, "second").reconcile())
        assertEquals(RecoveryReport(1, 0), RecoveryCoordinator(store(), enforcer, clock, "second").reconcile())
        assertTrue(enforcer.allows(Demo.target))
    }

    @Test fun failedVerificationRecordsAndConfirmsRollback(): Unit = runBlocking {
        val failed = object : Verifier {
            override suspend fun check(receipt: ActionReceipt) = Verification(Outcome.FAILED, Mode.SIMULATION, listOf("unexpected-arrival"))
        }
        val result = runner(verification = failed).run(context(), policy)
        assertEquals(IncidentState.CLOSED, result.state)
        assertEquals(Outcome.FAILED, result.verification?.outcome)
        assertEquals(ActionPhase.RESOLVED, store().snapshot().actions.getValue("action-i").phase)
        assertTrue(enforcer.allows(Demo.target))
    }

    @Test fun approvalIsPersistedConsumedOnceAndRevalidated(): Unit = runBlocking {
        val approvalPolicy = policy.copy(requireApproval = true)
        runner().run(context(), approvalPolicy)
        assertEquals(0, enforcer.applyCount)
        val digest = PolicyEngine().digest(proposal(), Mode.SIMULATION)
        val approval = Approval(digest, "v1", clock.nowMillis() + 1000, Mode.SIMULATION)
        assertEquals(IncidentState.CLOSED, runner().approve("i", approval, approvalPolicy).state)
        assertTrue(digest in store().snapshot().consumedApprovalDigests)
        assertEquals(IncidentState.REJECTED, runner().approve("i", approval, approvalPolicy).state)
        assertEquals(1, enforcer.applyCount)
    }

    @Test fun pendingApprovalExpiresOnRestartAndChangedPolicyRejects(): Unit = runBlocking {
        val approvalPolicy = policy.copy(requireApproval = true)
        runner().run(context(), approvalPolicy)
        val approval = Approval(PolicyEngine().digest(proposal(), Mode.SIMULATION), "v1", 2000, Mode.SIMULATION)
        assertEquals(IncidentState.REJECTED, runner().approve("i", approval, approvalPolicy.copy(version = "v2")).state)
        assertEquals(0, enforcer.applyCount)
        runner(id = "pending").run(context("pending"), approvalPolicy)
        RecoveryCoordinator(store(), enforcer, clock, "second").reconcile()
        assertEquals(IncidentState.INCONCLUSIVE, store().snapshot().incidents.getValue("pending").state)
        assertEquals(IncidentState.REJECTED, runner(epoch = "second").approve("pending", approval, approvalPolicy).state)
    }

    @Test fun corruptedAndUnsupportedStoresFailClosed(): Unit = runBlocking {
        Files.writeString(directory.resolve("workflow.json"), "{broken")
        try { runner().run(context(), policy); fail<Unit>("Expected storage error") } catch (_: StorageException) { }
        assertEquals(0, enforcer.applyCount)
        Files.writeString(directory.resolve("workflow.json"), "{\"schemaVersion\":99}")
        try { store().snapshot(); fail<Unit>("Expected unsupported schema error") } catch (_: StorageException) { }
    }

    @Test fun anAbandonedTemporaryWriteCannotReplaceLastCommittedSnapshot(): Unit = runBlocking {
        runner().run(context(), policy)
        val before = store().snapshot()
        Files.writeString(directory.resolve("workflow.json.pending"), "{incomplete")
        assertEquals(before, store().snapshot())
    }

    @Test fun restartedClockCannotExtendOldRuleOrReuseOldMonotonicCooldown(): Unit = runBlocking {
        runner().run(context(), policy)
        clock.advance(5000)
        val newClock = FakeClock()
        RecoveryCoordinator(store(), enforcer, newClock, "second").reconcile()
        assertTrue(enforcer.allows(Demo.target))
        assertEquals(1, enforcer.applyCount)
        assertEquals(newClock.nowMillis() + 60_000, store().snapshot().cooldowns.single().untilMillis)
    }

    @Test fun changedReceiptIdentityNeverAuthorizesRemovingAnotherRule(): Unit = runBlocking {
        runner().run(context(), policy)
        var removals = 0
        val altered = object : Enforcer by enforcer {
            override suspend fun inspect(actionId: String): EnforcementStatus {
                val actual = enforcer.inspect(actionId) as EnforcementStatus.Applied
                return actual.copy(digest = "wrong")
            }
            override suspend fun removeOwnedRule(ruleId: String) { removals++ }
        }
        assertEquals(RecoveryReport(0, 1), RecoveryCoordinator(store(), altered, clock, "second").reconcile())
        assertEquals(0, removals)
        assertFalse(enforcer.allows(Demo.target))
    }

    @Test fun auditAndConsumedBudgetCannotBeRewrittenByATransaction(): Unit = runBlocking {
        runner().run(context(), policy)
        val before = store().snapshot()
        try {
            store().transaction { data -> StoreChange(data.copy(incidents = emptyMap()), Unit) }
            fail<Unit>("Expected rejected history deletion")
        } catch (_: StorageException) { }
        try {
            store().transaction { data ->
                StoreChange(data.copy(incidents = data.incidents + ("i" to data.incidents.getValue("i").copy(modelCalls = 0))), Unit)
            }
            fail<Unit>("Expected rejected budget reset")
        } catch (_: StorageException) { }
        assertEquals(before, store().snapshot())
    }

    @Test fun recoveryStorageFailureCannotReportRuleRemovalAsDurablyResolved(): Unit = runBlocking {
        runner().run(context(), policy)
        val failing = FailingStore(store()) { before, after ->
            before.actions["action-i"]?.phase != ActionPhase.RESOLVED &&
                after.actions["action-i"]?.phase == ActionPhase.RESOLVED
        }
        try {
            RecoveryCoordinator(failing, enforcer, clock, "second").reconcile()
            fail<Unit>("Expected failed resolution commit")
        } catch (_: StorageException) { }
        assertTrue(enforcer.allows(Demo.target))
        assertEquals(ActionPhase.REMOVE_PENDING, store().snapshot().actions.getValue("action-i").phase)
        assertEquals(RecoveryReport(1, 0), RecoveryCoordinator(store(), enforcer, clock, "second").reconcile())
    }

    @Test fun alreadyExpiredActionStillRecoversItsLostReceipt(): Unit = runBlocking {
        val expiredBeforeCrash = object : Enforcer by enforcer {
            override suspend fun apply(action: ValidatedAction): ActionReceipt {
                enforcer.apply(action)
                clock.advance(20_000)
                throw Crash()
            }
        }
        expectCrash { runner(adapter = expiredBeforeCrash).run(context(), policy) }
        assertEquals(RecoveryReport(1, 0), RecoveryCoordinator(store(), enforcer, clock, "second").reconcile())
        val action = store().snapshot().actions.getValue("action-i")
        assertNotNull(action.receipt)
        assertEquals("RULE_INACTIVE_CONFIRMED", action.reconciliation?.finding)
        assertEquals(1, enforcer.applyCount)
    }
}
