package dev.phonedefender.core

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class PolicyEngineTest {
    private val engine = PolicyEngine()
    private val target = Destination("192.0.2.10", 443, Transport.TCP)
    private val observation = Observation("obs", "incident", Mode.SIMULATION, 1000, target,
        EvidenceKind.ENABLED_RULE_MATCH, "fixture")
    private val proposal = Proposal("p", "incident", destination = target, ttlSeconds = 20,
        createdAtMillis = 1000, expiresAtMillis = 31_000, policyVersion = "v1",
        evidenceIds = listOf("obs"), rationale = "fixture")
    private val policy = Policy("v1", Mode.SIMULATION, setOf(target))
    private val context = ValidationContext("incident", Mode.SIMULATION, 1000, listOf(observation))

    @Test fun validProposalCreatesCanonicalCapability() {
        val result = engine.validate(proposal, policy, context) as Decision.Accepted
        assertEquals(target, result.action.proposal.destination)
        assertEquals(64, result.action.digest.length)
    }

    @Test fun unsafeProposalsAreRejectedWithReasons() {
        val cases = listOf(
            proposal.copy(schemaVersion = 2) to Rejection.MALFORMED,
            proposal.copy(actionType = "shell") to Rejection.MALFORMED,
            proposal.copy(incidentId = "other") to Rejection.WRONG_INCIDENT,
            proposal.copy(policyVersion = "old") to Rejection.STALE_POLICY,
            proposal.copy(ttlSeconds = 0) to Rejection.INVALID_TTL,
            proposal.copy(ttlSeconds = 61) to Rejection.INVALID_TTL,
            proposal.copy(createdAtMillis = 1001) to Rejection.EXPIRED,
            proposal.copy(expiresAtMillis = 1000) to Rejection.EXPIRED,
            proposal.copy(expiresAtMillis = 32_000) to Rejection.EXPIRED,
            proposal.copy(destination = target.copy(ip = "*.example.com")) to Rejection.INVALID_DESTINATION,
            proposal.copy(destination = target.copy(ip = "192.0.2.0/24")) to Rejection.INVALID_DESTINATION,
            proposal.copy(destination = target.copy(port = 0)) to Rejection.INVALID_DESTINATION,
            proposal.copy(destination = target.copy(ip = "192.0.2.11")) to Rejection.DESTINATION_NOT_ENABLED,
            proposal.copy(evidenceIds = listOf("missing")) to Rejection.INVALID_EVIDENCE,
            proposal.copy(evidenceIds = listOf("obs", "obs")) to Rejection.MALFORMED
        )
        cases.forEach { (candidate, reason) ->
            assertEquals(Decision.Rejected(reason), engine.validate(candidate, policy, context), candidate.toString())
        }
    }

    @Test fun evidenceMustBeScopedFreshAndSupporting() {
        listOf(
            observation.copy(incidentId = "other") to Rejection.INVALID_EVIDENCE,
            observation.copy(mode = Mode.LIVE) to Rejection.INVALID_EVIDENCE,
            observation.copy(atMillis = 1001) to Rejection.INVALID_EVIDENCE,
            observation.copy(destination = target.copy(port = 80)) to Rejection.INVALID_EVIDENCE,
            observation.copy(kind = EvidenceKind.METADATA) to Rejection.UNSUPPORTED_EVIDENCE
        ).forEach { (obs, reason) ->
            assertEquals(Decision.Rejected(reason),
                engine.validate(proposal, policy, context.copy(observations = listOf(obs))))
        }
        assertEquals(Decision.Rejected(Rejection.INVALID_EVIDENCE),
            engine.validate(proposal.copy(createdAtMillis = 40_000, expiresAtMillis = 50_000),
                policy, context.copy(nowMillis = 40_000)))
    }

    @Test fun duplicatesBudgetsCooldownAndModeAreEnforced() {
        assertEquals(Decision.Rejected(Rejection.DUPLICATE),
            engine.validate(proposal, policy, context.copy(executedProposalIds = setOf("p"))))
        assertEquals(Decision.Rejected(Rejection.BUDGET_EXHAUSTED),
            engine.validate(proposal, policy, context.copy(actionBudgetRemaining = 0)))
        assertEquals(Decision.Rejected(Rejection.COOLDOWN),
            engine.validate(proposal, policy, context.copy(cooldownUntilMillis = 1001)))
        assertEquals(Decision.Rejected(Rejection.MODE_MISMATCH),
            engine.validate(proposal, policy, context.copy(mode = Mode.LIVE)))
        assertEquals(Decision.Rejected(Rejection.POLICY_DISABLED),
            engine.validate(proposal, policy.copy(enabled = false), context))
    }

    @Test fun approvalBindsActionVersionModeAndDeadline() {
        val approvalPolicy = policy.copy(requireApproval = true)
        val pending = engine.validate(proposal, approvalPolicy, context) as Decision.RequiresApproval
        val approval = Approval(pending.digest, "v1", 2000, Mode.SIMULATION)
        assertTrue(engine.validate(proposal, approvalPolicy, context.copy(approval = approval)) is Decision.Accepted)
        listOf(
            approval.copy(actionDigest = "wrong"),
            approval.copy(policyVersion = "old"),
            approval.copy(expiresAtMillis = 1000),
            approval.copy(mode = Mode.LIVE)
        ).forEach {
            assertEquals(Decision.Rejected(Rejection.INVALID_APPROVAL),
                engine.validate(proposal, approvalPolicy, context.copy(approval = it)))
        }
        assertEquals(Decision.Rejected(Rejection.INVALID_APPROVAL),
            engine.validate(proposal.copy(ttlSeconds = 21), approvalPolicy, context.copy(approval = approval)))
    }

    @Test fun strictDecoderRejectsUnknownFieldsEnumsAndOversizedInput() {
        val json = ProposalDecoder.encode(proposal)
        assertEquals(proposal, ProposalDecoder.decode(json))
        assertThrows(Exception::class.java) { ProposalDecoder.decode(json.dropLast(1) + ",\"extra\":1}") }
        assertThrows(Exception::class.java) { ProposalDecoder.decode(json.replace("\"TCP\"", "\"ANY\"")) }
        assertThrows(Exception::class.java) { ProposalDecoder.decode("x".repeat(16_385)) }
    }

    @Test fun literalParsingNormalizesIpv6WithoutAcceptingHostnamesOrScopes() {
        assertEquals(
            Destination("2001:db8:0:0:0:0:0:1", 443, Transport.TCP),
            target.copy(ip = "2001:db8::1").canonical()
        )
        listOf("localhost", "012.0.0.1", "256.1.1.1", "fe80::1%eth0", "::ffff:192.0.2.1").forEach {
            assertNull(target.copy(ip = it).canonical())
        }
    }
}
