package dev.phonedefender.core.radio

import kotlinx.serialization.json.JsonObject

/** Data-only heuristic finding. It is not a Proposal, approval or ValidatedAction. */
data class Finding(val kind: String, val severity: String, val summary: String, val evidence: JsonObject) {
    override fun toString() = "Finding(kind=$kind, severity=$severity, evidence=<untrusted>)"
}
