package dev.phonedefender.core

import kotlinx.serialization.Serializable
import java.net.InetAddress

@Serializable enum class Mode { SIMULATION, LIVE }
@Serializable enum class Transport { TCP, UDP }

/** Literal addresses only; DNS resolution is never performed for hostnames. */
@Serializable
data class Destination(val ip: String, val port: Int, val transport: Transport) {
    fun canonical(): Destination? {
        if (port !in 1..65535 || ip.length > 45) return null
        val bytes = if (':' in ip) {
            if (!ip.matches(Regex("[0-9a-fA-F:]+"))) return null
            runCatching { InetAddress.getByName(ip).address }.getOrNull()
                ?.takeIf { it.size == 16 } ?: return null
        } else {
            val parts = ip.split('.')
            if (parts.size != 4 || parts.any {
                !it.matches(Regex("0|[1-9][0-9]{0,2}")) || it.toInt() > 255
            }) return null
            parts.map { it.toInt().toByte() }.toByteArray()
        }
        return copy(ip = InetAddress.getByAddress(bytes).hostAddress)
    }
}

@Serializable enum class EvidenceKind { METADATA, ENABLED_RULE_MATCH, ENDPOINT_ARRIVAL, REQUEST_ATTEMPT }
@Serializable enum class ObservationOrigin { NETWORK, RADIO, POSTURE }
@Serializable
data class Observation(
    val id: String,
    val incidentId: String,
    val mode: Mode,
    val atMillis: Long,
    val destination: Destination?,
    val kind: EvidenceKind,
    val detail: String,
    val origin: ObservationOrigin = ObservationOrigin.NETWORK
)
@Serializable
data class Proposal(
    val id: String,
    val incidentId: String,
    val schemaVersion: Int = 1,
    val actionType: String = "temporary_destination_block",
    val destination: Destination,
    val ttlSeconds: Int,
    val createdAtMillis: Long,
    val expiresAtMillis: Long,
    val policyVersion: String,
    val evidenceIds: List<String>,
    val rationale: String
)
@Serializable
data class Policy(
    val version: String,
    val mode: Mode,
    val enabledDestinations: Set<Destination>,
    val maxTtlSeconds: Int = 60,
    val proposalValidityMillis: Long = 30_000,
    val evidenceMaxAgeMillis: Long = 30_000,
    val requireApproval: Boolean = false,
    val enabled: Boolean = true
)
@Serializable
data class Approval(
    val actionDigest: String,
    val policyVersion: String,
    val expiresAtMillis: Long,
    val mode: Mode
)
data class ValidationContext(
    val incidentId: String,
    val mode: Mode,
    val nowMillis: Long,
    val observations: List<Observation>,
    val executedProposalIds: Set<String> = emptySet(),
    val actionBudgetRemaining: Int = 1,
    val cooldownUntilMillis: Long = 0,
    val approval: Approval? = null
)
enum class Rejection {
    MALFORMED, WRONG_INCIDENT, MODE_MISMATCH, POLICY_DISABLED, STALE_POLICY,
    EXPIRED, INVALID_DESTINATION, DESTINATION_NOT_ENABLED, INVALID_TTL,
    INVALID_EVIDENCE, UNSUPPORTED_EVIDENCE, DUPLICATE, BUDGET_EXHAUSTED,
    COOLDOWN, INVALID_APPROVAL
}
sealed interface Decision {
    data class Accepted(val action: ValidatedAction) : Decision
    data class RequiresApproval(val digest: String) : Decision
    data class Rejected(val reason: Rejection) : Decision
}
/** Constructor is internal: external adapters cannot turn a raw proposal into an action. */
class ValidatedAction internal constructor(
    val proposal: Proposal,
    val mode: Mode,
    val digest: String
)
@Serializable enum class IncidentState {
    OBSERVED, INVESTIGATING, CHALLENGING, PROPOSING, VALIDATING,
    AWAITING_APPROVAL, EXECUTING, VERIFYING, CLOSED, CLOSED_NO_ACTION,
    REJECTED, INCONCLUSIVE, ROLLING_BACK, UNRESOLVED
}
@Serializable data class TimelineEvent(val sequence: Int, val state: IncidentState, val detail: String)
@Serializable data class ActionReceipt(val actionId: String, val ruleId: String, val mode: Mode)
@Serializable enum class Outcome { SUPPORTED, FAILED, INCONCLUSIVE }
@Serializable
data class Verification(val outcome: Outcome, val mode: Mode, val evidenceIds: List<String>)

interface Clock { fun nowMillis(): Long }
interface Enforcer {
    suspend fun apply(action: ValidatedAction): ActionReceipt
    suspend fun removeOwnedRule(ruleId: String)
    /** UNKNOWN must never be interpreted as not applied. Receipts survive rule removal. */
    suspend fun inspect(actionId: String): EnforcementStatus = EnforcementStatus.Unknown
}
sealed interface EnforcementStatus {
    data object Unknown : EnforcementStatus
    data object NotApplied : EnforcementStatus
    data class Applied(val receipt: ActionReceipt, val digest: String, val active: Boolean) : EnforcementStatus
}
interface Verifier { suspend fun check(receipt: ActionReceipt): Verification }
enum class Role { INVESTIGATOR, CHALLENGER, PLANNER, EXPLAINER }
@Serializable
data class InvestigationContext(
    val incidentId: String,
    val observations: List<Observation>,
    val policyVersion: String,
    val hypothesis: String? = null,
    val challenge: String? = null
)
interface ModelProvider {
    /** Output is untrusted. Empty planner output means no action proposed. */
    suspend fun respond(role: Role, context: InvestigationContext): String
}
