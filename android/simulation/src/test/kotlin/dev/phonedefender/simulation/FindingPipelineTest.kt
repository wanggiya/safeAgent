package dev.phonedefender.simulation

import dev.phonedefender.core.*
import dev.phonedefender.core.radio.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class FindingPipelineTest {
    @Test fun syntheticSensorRowsProduceOnlyLabelledExplanationAudit(): Unit = runBlocking {
        val rules = RadioRules(); val log = RadioObservationLog(); val store = MemoryWorkflowStore()
        val runner = FindingInvestigation(store)
        repeat(3) { n ->
            val row = buildJsonObject {
                put("v", 1); put("ts", n * 1000); put("src", "sim"); put("seq", n)
                put("type", "deauth_rate"); put("data", buildJsonObject { put("ch", 6); put("per_s", 15) })
            }.toString()
            rules.feedLine(row).forEach { finding ->
                val group = log.add(finding, ObservationSource.SIMULATION, 0, n * 1000L,
                    StreamQualitySnapshot(StreamQuality.NO_ANOMALIES_OBSERVED)).observation
                runner.run(FindingAdapters.radio("11111111-1111-1111-1111-111111111111", group),
                    "11111111-1111-1111-1111-111111111111")
            }
        }
        val saved = store.snapshot()
        assertEquals(Mode.SIMULATION, saved.incidents.values.single().mode)
        assertEquals(IncidentState.CLOSED_NO_ACTION, saved.incidents.values.single().state)
        assertTrue(saved.actions.isEmpty())
    }
}
