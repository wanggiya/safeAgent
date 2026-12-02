package dev.phonedefender.core

import dev.phonedefender.core.posture.*
import dev.phonedefender.core.radio.*
import java.security.MessageDigest

data class FindingCase(val observation: Observation, val title: String, val alternatives: String,
    val limits: String, val advice: String)

/** Only enums/numbers and static templates cross this boundary. Never app labels or sensor strings. */
object FindingAdapters {
    private fun id(key: String): String = "finding-" + MessageDigest.getInstance("SHA-256")
        .digest(key.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    fun radioIncidentId(epoch: String, observationId: Long, source: ObservationSource): String {
        require(RadioHistoryPolicy.validEpoch(epoch) && observationId > 0)
        return id("radio:$epoch:$source:$observationId")
    }
    fun radio(epoch: String, radio: RadioObservation): FindingCase {
        require(RadioHistoryPolicy.validEpoch(epoch)); RadioHistoryPolicy.validate(radio)
        val key = radioIncidentId(epoch, radio.id, radio.source)
        val template = RadioExplanations.forKind(radio.kind)
        val detail = "${radio.kind}; connection=${radio.connection}; triggers=${radio.triggers}; " +
            "quality=${radio.quality.state}; issues=${radio.quality.issues.sortedBy { it.name }}; ${radio.evidence.report()}"
        return FindingCase(Observation(key, key, if (radio.source == ObservationSource.LIVE) Mode.LIVE else Mode.SIMULATION,
            radio.lastMillis, null, EvidenceKind.METADATA, detail, ObservationOrigin.RADIO),
            template.title, template.alternatives, template.limits, template.nextSteps)
    }
    fun posture(epoch: String, result: PostureResult, now: Long): FindingCase? {
        require(RadioHistoryPolicy.validEpoch(epoch) && now >= 0)
        if (result.status !in setOf(CheckStatus.REVIEW, CheckStatus.UNKNOWN)) return null
        val key = id("posture:$epoch:${result.id}:${result.status}")
        return FindingCase(Observation(key, key, Mode.LIVE, now, null, EvidenceKind.METADATA,
            "${result.id}; status=${result.status}; severity=${result.severity}; app details omitted", ObservationOrigin.POSTURE),
            "Phone check: ${result.id.name.lowercase().replace('_', ' ')}",
            "Review items can be expected configuration; UNKNOWN means information was unavailable.",
            "Read-only current-profile snapshot, possibly incomplete. Not proof of compromise or safety.",
            "Review the ${result.id.name.lowercase().replace('_', ' ')} result in Phone security checks. Change settings only after reviewing their purpose, then rerun checks.")
    }
}

enum class FindingDisposition { SAVED, DUPLICATE, CAPACITY, REJECTED }

/** Atomic explanation + audit commit. No model, enforcer, verifier, network or settings handle. */
class FindingInvestigation(private val store: WorkflowStore, private val policy: PolicyEngine = PolicyEngine()) {
    suspend fun run(case: FindingCase, epoch: String, actionType: String = "explain"): FindingDisposition {
        require(RadioHistoryPolicy.validEpoch(epoch))
        val o = case.observation
        if (!policy.permitsExplanation(actionType, o) || o.id != o.incidentId || o.id.length > 128 ||
            listOf(case.title, case.alternatives, case.limits, case.advice).any { it.length > 2048 }) return FindingDisposition.REJECTED
        return store.transaction { data ->
            when {
                o.incidentId in data.incidents -> StoreChange(data, FindingDisposition.DUPLICATE)
                data.incidents.values.count { it.context.policyVersion == "finding-explain-v1" && it.mode == o.mode } >=
                    (if (o.mode == Mode.LIVE) 150 else 50) -> StoreChange(data, FindingDisposition.CAPACITY)
                else -> {
                    val incident = StoredIncident(InvestigationContext(o.incidentId, listOf(o), "finding-explain-v1"), o.mode, epoch)
                        .event(IncidentState.OBSERVED, "${o.mode}/${o.origin}: ${case.title}")
                        .event(IncidentState.INVESTIGATING, "Offline template; no model calls. Evidence: ${o.detail}")
                        .event(IncidentState.CHALLENGING, "Benign alternatives: ${case.alternatives} Limits: ${case.limits}")
                        .event(IncidentState.VALIDATING, "Policy finding-explain-v1 permits explain only; no enforcement capability")
                        .event(IncidentState.CLOSED_NO_ACTION, "Advice: ${case.advice}")
                    StoreChange(data.copy(incidents = data.incidents + (o.incidentId to incident)), FindingDisposition.SAVED)
                }
            }
        }
    }
}
