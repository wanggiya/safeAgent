package dev.phonedefender.app.investigation

import dev.phonedefender.core.*
import dev.phonedefender.core.posture.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class FindingWorkflowTest {
    @Test fun queueOverflowIsVisibleAndStorageFailureDoesNotStopNextCase(): Unit = runBlocking {
        val entered = CompletableDeferred<Unit>(); val release = CompletableDeferred<Unit>()
        val backing = MemoryWorkflowStore()
        var calls = 0
        val store = object : WorkflowStore by backing {
            override suspend fun <T> transaction(block: (WorkflowSnapshot) -> StoreChange<T>): T {
                calls++; entered.complete(Unit); release.await()
                if (calls == 1) throw StorageException("synthetic failure")
                return backing.transaction(block)
            }
        }
        val workflow = FindingWorkflow(store)
        val case = FindingAdapters.posture(RuntimeEpoch.current, PostureResult(CheckId.USER_CA, "", CheckStatus.UNKNOWN,
            PostureSeverity.INFO, "", SettingsTarget.SECURITY), 1)!!
        try {
            workflow.submit(case); withTimeout(3000) { entered.await() }
            repeat(20) { workflow.submit(case) }
            assertTrue(workflow.state.value.incomplete)
            release.complete(Unit)
            withTimeout(10000) { while (workflow.state.value.pending != 0) delay(20) }
            assertEquals(17, calls)
            assertEquals(17L, workflow.state.value.completed)
            assertEquals(1L, workflow.state.value.saved)
            assertEquals(15L, workflow.state.value.duplicates)
            assertEquals(1L, workflow.state.value.storageFailures)
            assertEquals(4L, workflow.state.value.dropped)
            assertEquals(0L, workflow.state.value.timeouts)
            assertEquals(1, backing.snapshot().incidents.size)
            assertTrue(workflow.state.value.incomplete)
        } finally { release.complete(Unit); workflow.close() }
    }
    @Test fun timedOutCaseDoesNotPreventNextCaseBeingSaved(): Unit = runBlocking {
        val backing = MemoryWorkflowStore()
        var calls = 0
        val store = object : WorkflowStore by backing {
            override suspend fun <T> transaction(block: (WorkflowSnapshot) -> StoreChange<T>): T {
                if (++calls == 1) awaitCancellation()
                return backing.transaction(block)
            }
        }
        val workflow = FindingWorkflow(store, caseTimeoutMillis = 1000)
        val adapted = FindingAdapters.posture(RuntimeEpoch.current, PostureResult(CheckId.USER_CA, "", CheckStatus.UNKNOWN,
            PostureSeverity.INFO, "", SettingsTarget.SECURITY), 1)!!
        val case = adapted.copy(observation = adapted.observation.copy(mode = Mode.SIMULATION))
        try {
            workflow.submit(case); workflow.submit(case)
            withTimeout(10000) { while (workflow.state.value.pending != 0) delay(20) }
            assertEquals(1L, workflow.state.value.timeouts)
            assertEquals(1L, workflow.state.value.saved)
            assertEquals(0L, workflow.state.value.storageFailures)
            assertEquals(2L, workflow.state.value.completed)
            assertTrue(workflow.state.value.incomplete)
            assertEquals(1, backing.snapshot().incidents.size)
        } finally { workflow.close() }
    }
    @Test fun capacityAndPolicyRejectionRemainSeparateFromSavedCases(): Unit = runBlocking {
        val store = MemoryWorkflowStore()
        store.transaction { before ->
            val full = (1..50).associate { n ->
                val id = "finding-budget-$n"
                id to StoredIncident(InvestigationContext(id, emptyList(), "finding-explain-v1"), Mode.SIMULATION, RuntimeEpoch.current)
            }
            StoreChange(before.copy(incidents = full), Unit)
        }
        val adapted = FindingAdapters.posture(RuntimeEpoch.current, PostureResult(CheckId.USER_CA, "", CheckStatus.UNKNOWN,
            PostureSeverity.INFO, "", SettingsTarget.SECURITY), 1)!!
        val workflow = FindingWorkflow(store)
        try {
            workflow.submit(adapted.copy(observation = adapted.observation.copy(mode = Mode.SIMULATION)))
            workflow.submit(adapted.copy(observation = adapted.observation.copy(origin = ObservationOrigin.NETWORK)))
            workflow.submit(adapted)
            withTimeout(10000) { while (workflow.state.value.pending != 0) delay(20) }
            assertEquals(1L, workflow.state.value.capacity)
            assertEquals(1L, workflow.state.value.rejected)
            assertEquals(1L, workflow.state.value.saved)
            assertEquals(0L, workflow.state.value.storageFailures)
            assertEquals(3L, workflow.state.value.completed)
            assertEquals(51, store.snapshot().incidents.size)
        } finally { workflow.close() }
    }
    @Test fun timeoutAfterCommitKeepsSavedHistoryAndExplicitRetryDeduplicates(): Unit = runBlocking {
        val backing = MemoryWorkflowStore()
        var calls = 0
        val store = object : WorkflowStore by backing {
            override suspend fun <T> transaction(block: (WorkflowSnapshot) -> StoreChange<T>): T {
                val result = backing.transaction(block)
                if (++calls == 1) awaitCancellation()
                return result
            }
        }
        val adapted = FindingAdapters.posture(RuntimeEpoch.current, PostureResult(CheckId.USER_CA, "", CheckStatus.UNKNOWN,
            PostureSeverity.INFO, "", SettingsTarget.SECURITY), 1)!!
        val case = adapted.copy(observation = adapted.observation.copy(mode = Mode.SIMULATION))
        val workflow = FindingWorkflow(store, caseTimeoutMillis = 1000)
        try {
            workflow.submit(case)
            withTimeout(10000) { while (workflow.state.value.pending != 0) delay(20) }
            assertEquals(1L, workflow.state.value.timeouts)
            assertEquals(0L, workflow.state.value.saved)
            assertEquals(1, workflow.history().size)
            assertEquals(1, calls) // No automatic replay after an ambiguous commit.
            workflow.submit(case)
            withTimeout(10000) { while (workflow.state.value.pending != 0) delay(20) }
            assertEquals(1L, workflow.state.value.duplicates)
            assertEquals(1, workflow.history().size)
        } finally { workflow.close() }
    }
}
