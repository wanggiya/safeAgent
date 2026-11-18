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
            assertEquals(1, backing.snapshot().incidents.size)
            assertTrue(workflow.state.value.incomplete)
        } finally { release.complete(Unit); workflow.close() }
    }
}
