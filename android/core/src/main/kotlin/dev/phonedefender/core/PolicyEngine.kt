package dev.phonedefender.core

import kotlinx.serialization.json.Json
import java.security.MessageDigest
import dev.phonedefender.core.actions.*

object ProposalDecoder {
    private val json = Json {
        ignoreUnknownKeys = false
        isLenient = false
        coerceInputValues = false
    }
    fun decode(raw: String): Proposal {
        require(raw.length <= 16_384) { "Provider response exceeds limit" }
        return json.decodeFromString<Proposal>(raw)
    }
    fun encode(proposal: Proposal): String = json.encodeToString(Proposal.serializer(), proposal)
}

class PolicyEngine {
    /** Recommendation gate only: creates no ValidatedAction, approval, device operation or model call. */
    fun recommend(finding: CatalogFinding, context: CatalogContext): CatalogDecision? =
        ActionCatalog.primaryAction(finding)?.let { evaluateCatalog(CatalogRequest(it), finding, context) }

    fun evaluateCatalog(request: CatalogRequest, finding: CatalogFinding, context: CatalogContext): CatalogDecision {
        fun reject(reason: CatalogRejection) = CatalogDecision.Rejected(reason)
        val definition = ActionCatalog.find(request.actionId) ?: return reject(CatalogRejection.UNKNOWN_ACTION)
        if (context.actor == CatalogActor.MODEL) return reject(CatalogRejection.MODEL_SELECTION)
        if (request.proposedTarget != null) return reject(CatalogRejection.TARGET_OVERRIDE)
        if (finding.mode != context.mode) return reject(CatalogRejection.MODE_MISMATCH)
        if (definition.tier == ActionTier.NEVER || definition.availability == ActionAvailability.FORBIDDEN)
            return reject(CatalogRejection.FORBIDDEN)
        // No adapter/capability flag supplied by a caller can enable an unimplemented entry.
        if (definition.availability == ActionAvailability.UNIMPLEMENTED) return reject(CatalogRejection.UNIMPLEMENTED)
        if (!definition.enabledAt(context.level)) return reject(CatalogRejection.LEVEL_DISABLED)
        if (request.ttlSeconds != null && definition.ttl?.let {
                request.ttlSeconds in it.minimumSeconds..it.maximumSeconds } != true) return reject(CatalogRejection.INVALID_TTL)
        val target = ActionCatalog.target(definition.id, finding) ?: return reject(CatalogRejection.INAPPLICABLE)
        if (definition.tier == ActionTier.GUIDED) {
            if (finding.mode != Mode.LIVE) return reject(CatalogRejection.SIMULATION_READ_ONLY)
            if (context.actor != CatalogActor.USER) return reject(CatalogRejection.USER_INTERACTION_REQUIRED)
        }
        if (definition.id == ActionCatalog.NOTIFY && (finding.mode != Mode.LIVE || !context.notificationConsent))
            return reject(CatalogRejection.NOTIFICATION_NOT_ALLOWED)
        return CatalogDecision.Recommended(CatalogRecommendation(definition, target, finding.mode, context.level))
    }
    /** Informational workflow has no device capability. Unknown action types fail closed. */
    fun permitsExplanation(actionType: String, observation: Observation): Boolean =
        actionType == "explain" && observation.origin in setOf(ObservationOrigin.RADIO, ObservationOrigin.POSTURE) &&
            observation.destination == null && observation.kind == EvidenceKind.METADATA &&
            observation.atMillis >= 0 && observation.detail.length <= 2048 &&
            observation.id.isNotBlank() && observation.incidentId.isNotBlank()
    fun digest(proposal: Proposal, mode: Mode): String {
        val normalized = proposal.copy(
            destination = proposal.destination.canonical() ?: proposal.destination,
            evidenceIds = proposal.evidenceIds.sorted()
        )
        return MessageDigest.getInstance("SHA-256")
            .digest(("$mode:" + ProposalDecoder.encode(normalized)).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun validate(p: Proposal, policy: Policy, c: ValidationContext): Decision {
        fun reject(reason: Rejection) = Decision.Rejected(reason)
        if (p.schemaVersion != 1 || p.actionType != "temporary_destination_block" ||
            p.id.isBlank() || p.id.length > 128 || p.incidentId.length > 128 ||
            p.rationale.isBlank() || p.rationale.length > 2048 ||
            p.evidenceIds.isEmpty() || p.evidenceIds.size > 32 ||
            p.evidenceIds.any { it.isBlank() || it.length > 128 } ||
            p.evidenceIds.distinct().size != p.evidenceIds.size
        ) return reject(Rejection.MALFORMED)
        if (p.incidentId != c.incidentId) return reject(Rejection.WRONG_INCIDENT)
        if (policy.mode != c.mode) return reject(Rejection.MODE_MISMATCH)
        if (!policy.enabled) return reject(Rejection.POLICY_DISABLED)
        if (p.policyVersion != policy.version) return reject(Rejection.STALE_POLICY)
        if (p.createdAtMillis < 0 || p.createdAtMillis > c.nowMillis ||
            p.expiresAtMillis <= c.nowMillis ||
            p.expiresAtMillis <= p.createdAtMillis ||
            p.expiresAtMillis - p.createdAtMillis > policy.proposalValidityMillis
        ) return reject(Rejection.EXPIRED)
        val destination = p.destination.canonical()
            ?: return reject(Rejection.INVALID_DESTINATION)
        if (destination !in policy.enabledDestinations.mapNotNull { it.canonical() })
            return reject(Rejection.DESTINATION_NOT_ENABLED)
        if (p.ttlSeconds !in 1..policy.maxTtlSeconds) return reject(Rejection.INVALID_TTL)
        val evidence = p.evidenceIds.map { id ->
            c.observations.singleOrNull { it.id == id }
                ?: return reject(Rejection.INVALID_EVIDENCE)
        }
        if (evidence.any {
            it.incidentId != c.incidentId || it.mode != c.mode ||
            it.origin != ObservationOrigin.NETWORK || it.destination?.canonical() != destination ||
            it.atMillis < 0 || it.atMillis > c.nowMillis ||
            c.nowMillis - it.atMillis > policy.evidenceMaxAgeMillis
        }) return reject(Rejection.INVALID_EVIDENCE)
        if (evidence.none { it.kind == EvidenceKind.ENABLED_RULE_MATCH })
            return reject(Rejection.UNSUPPORTED_EVIDENCE)
        if (p.id in c.executedProposalIds) return reject(Rejection.DUPLICATE)
        if (c.actionBudgetRemaining <= 0) return reject(Rejection.BUDGET_EXHAUSTED)
        if (c.nowMillis < c.cooldownUntilMillis) return reject(Rejection.COOLDOWN)
        val canonicalProposal = p.copy(destination = destination)
        val digest = digest(canonicalProposal, c.mode)
        if (policy.requireApproval) {
            val approval = c.approval ?: return Decision.RequiresApproval(digest)
            if (approval.actionDigest != digest || approval.policyVersion != policy.version ||
                approval.expiresAtMillis <= c.nowMillis || approval.mode != c.mode
            ) return reject(Rejection.INVALID_APPROVAL)
        }
        return Decision.Accepted(ValidatedAction(canonicalProposal, c.mode, digest))
    }
}
