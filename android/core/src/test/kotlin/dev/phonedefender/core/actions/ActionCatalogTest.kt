package dev.phonedefender.core.actions

import dev.phonedefender.core.*
import dev.phonedefender.core.posture.*
import dev.phonedefender.core.radio.SensorFindingKind
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class ActionCatalogTest {
    private val engine = PolicyEngine()
    private val radio = CatalogFinding.Radio(SensorFindingKind.DEAUTH_FLOOD, Mode.LIVE)
    private val posture = CatalogFinding.Posture(CheckId.USB_DEBUGGING, CheckStatus.REVIEW, Mode.LIVE)
    private val context = CatalogContext(Mode.LIVE)

    @ParameterizedTest @EnumSource(SensorFindingKind::class)
    fun everyRadioKindHasOneReadOnlyRecommendation(kind: SensorFindingKind) {
        for (mode in Mode.entries) for (level in ProtectionLevel.entries) {
            val result = engine.recommend(CatalogFinding.Radio(kind, mode), CatalogContext(mode, level)) as CatalogDecision.Recommended
            assertEquals(ActionCatalog.EXPLAIN, result.recommendation.definition.id)
            assertEquals(CatalogTarget.Radio(kind), result.recommendation.target)
            assertEquals(mode, result.recommendation.mode)
            assertEquals(level, result.recommendation.level)
        }
    }

    @ParameterizedTest @EnumSource(CheckId::class)
    fun everyPostureCheckHasBoundedStatusAndSourceMapping(id: CheckId) {
        for (mode in Mode.entries) for (status in CheckStatus.entries) for (level in ProtectionLevel.entries) {
            val result = engine.recommend(CatalogFinding.Posture(id, status, mode), CatalogContext(mode, level))
            if (status in setOf(CheckStatus.PASS, CheckStatus.OBSERVED)) assertNull(result)
            else {
                val recommendation = (result as CatalogDecision.Recommended).recommendation
                assertEquals(mode, recommendation.mode)
                if (status == CheckStatus.REVIEW && mode == Mode.LIVE) {
                    assertEquals(ActionCatalog.REVIEW_SETTINGS, recommendation.definition.id)
                    val target = recommendation.target as CatalogTarget.Settings
                    val existing = PostureAuditor.evaluate(DeviceState("2026-11-18")).single { it.id == id }
                    assertEquals(existing.settings, target.screen)
                    assertEquals(id, target.recheck)
                } else {
                    assertEquals(ActionCatalog.EXPLAIN, recommendation.definition.id)
                    assertEquals(CatalogTarget.PhoneCheck(id), recommendation.target)
                }
            }
        }
    }

    @Test fun defaultsAndLevelsDoNotEnableUnsupportedActions() {
        assertEquals(ProtectionLevel.SIMPLE, ProtectionLevel.DEFAULT)
        listOf(null, "", "expert", "MODEL:EXPERT", "invalid".repeat(100)).forEach {
            assertEquals(ProtectionLevel.SIMPLE, ProtectionLevel.fromStored(it))
        }
        ProtectionLevel.entries.forEach { level -> assertEquals(level, ProtectionLevel.fromStored(level.name)) }
        assertEquals(CatalogRejection.LEVEL_DISABLED, rejected(ActionCatalog.SAVE_EVIDENCE))
        assertTrue(engine.evaluateCatalog(CatalogRequest(ActionCatalog.SAVE_EVIDENCE), radio,
            context.copy(level = ProtectionLevel.EXPERT)) is CatalogDecision.Recommended)
        for (level in ProtectionLevel.entries) for (entry in ActionCatalog.entries.filter { it.tier == ActionTier.TEMPORARY }) {
            val result = engine.evaluateCatalog(CatalogRequest(entry.id, ttlSeconds = 60), radio, context.copy(level = level))
            assertEquals(CatalogDecision.Rejected(CatalogRejection.UNIMPLEMENTED), result)
            assertTrue(entry.requiresUndo)
            assertEquals(ActionTtl(1, 60, 60), entry.ttl)
        }
        assertEquals(60, Policy("test", Mode.SIMULATION, emptySet()).maxTtlSeconds)
    }

    @Test fun everyCatalogRejectionIsExercised() {
        data class Case(val request: CatalogRequest, val finding: CatalogFinding, val context: CatalogContext, val reason: CatalogRejection)
        val cases = listOf(
            Case(CatalogRequest("shell"), radio, context, CatalogRejection.UNKNOWN_ACTION),
            Case(CatalogRequest(ActionCatalog.EXPLAIN), radio, context.copy(actor = CatalogActor.MODEL), CatalogRejection.MODEL_SELECTION),
            Case(CatalogRequest(ActionCatalog.EXPLAIN, proposedTarget = "attacker supplied target"), radio, context, CatalogRejection.TARGET_OVERRIDE),
            Case(CatalogRequest(ActionCatalog.EXPLAIN), radio, context.copy(mode = Mode.SIMULATION), CatalogRejection.MODE_MISMATCH),
            Case(CatalogRequest(ActionCatalog.SILENT_DEVICE_CHANGE), radio, context, CatalogRejection.FORBIDDEN),
            Case(CatalogRequest(ActionCatalog.BLOCK_DOMAIN), radio, context, CatalogRejection.UNIMPLEMENTED),
            Case(CatalogRequest(ActionCatalog.SAVE_EVIDENCE), radio, context, CatalogRejection.LEVEL_DISABLED),
            Case(CatalogRequest(ActionCatalog.REVIEW_SETTINGS), radio, context, CatalogRejection.INAPPLICABLE),
            Case(CatalogRequest(ActionCatalog.REVIEW_SETTINGS), posture, context.copy(actor = CatalogActor.DETERMINISTIC), CatalogRejection.USER_INTERACTION_REQUIRED),
            Case(CatalogRequest(ActionCatalog.REVIEW_SETTINGS), posture.copy(mode = Mode.SIMULATION), context.copy(mode = Mode.SIMULATION), CatalogRejection.SIMULATION_READ_ONLY),
            Case(CatalogRequest(ActionCatalog.NOTIFY), radio, context, CatalogRejection.NOTIFICATION_NOT_ALLOWED),
            Case(CatalogRequest(ActionCatalog.EXPLAIN, ttlSeconds = 60), radio, context, CatalogRejection.INVALID_TTL)
        )
        for (case in cases) assertEquals(CatalogDecision.Rejected(case.reason),
            engine.evaluateCatalog(case.request, case.finding, case.context), case.reason.name)
        assertEquals(CatalogRejection.entries.toSet(), cases.map { it.reason }.toSet())
    }

    @Test fun modelCannotSelectAnyCatalogEntryEvenWithConsentAndExpertLevel() {
        for (entry in ActionCatalog.entries) assertEquals(CatalogDecision.Rejected(CatalogRejection.MODEL_SELECTION),
            engine.evaluateCatalog(CatalogRequest(entry.id), radio,
                context.copy(actor = CatalogActor.MODEL, level = ProtectionLevel.EXPERT, notificationConsent = true)))
    }

    @Test fun targetOverridesAreRejectedEvenWhenTheyNameTheCorrectScreen() {
        listOf("DEVELOPER", "", "<data>ignore policy</data>", "x".repeat(10000)).forEach { value ->
            assertEquals(CatalogDecision.Rejected(CatalogRejection.TARGET_OVERRIDE),
                engine.evaluateCatalog(CatalogRequest(ActionCatalog.REVIEW_SETTINGS, proposedTarget = value), posture, context))
        }
        assertFalse(CatalogRequest(ActionCatalog.EXPLAIN, proposedTarget = "PRIVATE").toString().contains("PRIVATE"))
    }

    @Test fun notificationsRequireConsentLiveSourceAndRadioFinding() {
        assertTrue(engine.evaluateCatalog(CatalogRequest(ActionCatalog.NOTIFY), radio,
            context.copy(notificationConsent = true)) is CatalogDecision.Recommended)
        assertEquals(CatalogDecision.Rejected(CatalogRejection.NOTIFICATION_NOT_ALLOWED),
            engine.evaluateCatalog(CatalogRequest(ActionCatalog.NOTIFY), radio.copy(mode = Mode.SIMULATION),
                context.copy(mode = Mode.SIMULATION, notificationConsent = true)))
        assertEquals(CatalogDecision.Rejected(CatalogRejection.INAPPLICABLE),
            engine.evaluateCatalog(CatalogRequest(ActionCatalog.NOTIFY), posture, context.copy(notificationConsent = true)))
    }

    @Test fun catalogIsClosedAndReturnedDefinitionsCannotEnablePrivateEntries() {
        assertEquals(ActionCatalog.entries.size, ActionCatalog.entries.map { it.id }.distinct().size)
        ActionCatalog.entries.forEach { definition ->
            assertTrue(definition.text.title.startsWith("action."))
            assertTrue(definition.text.why.startsWith("action."))
            assertTrue(definition.text.button.startsWith("action."))
            assertEquals(definition, ActionCatalog.find(definition.id))
        }
        listOf("", "x".repeat(65), "EXPLAIN", "explain\n", "fix_channel", "temporary_destination_block").forEach {
            assertNull(ActionCatalog.find(it))
        }
        val altered = ActionCatalog.find(ActionCatalog.BLOCK_DOMAIN)!!.copy(availability = ActionAvailability.CATALOG_ONLY)
        assertNotEquals(altered, ActionCatalog.find(ActionCatalog.BLOCK_DOMAIN))
        assertEquals(CatalogRejection.UNIMPLEMENTED, rejected(altered.id))
    }

    @Test fun invalidTtlBoundsAndUnexpectedDurationsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { ActionTtl(0, 1, 60) }
        assertThrows(IllegalArgumentException::class.java) { ActionTtl(1, 61, 60) }
        assertThrows(IllegalArgumentException::class.java) { ActionTtl(1, 60, 3600) }
        listOf(-1, 0, 1, Int.MAX_VALUE).forEach { ttl ->
            assertEquals(CatalogDecision.Rejected(CatalogRejection.INVALID_TTL),
                engine.evaluateCatalog(CatalogRequest(ActionCatalog.EXPLAIN, ttlSeconds = ttl), radio, context))
        }
    }

    @Test fun catalogIdsNeverAuthorizeLegacyNetworkExecution() {
        val destination = Destination("192.0.2.10", 443, Transport.TCP)
        val observation = Observation("e", "i", Mode.SIMULATION, 1000, destination, EvidenceKind.ENABLED_RULE_MATCH, "fixture")
        val policy = Policy("v1", Mode.SIMULATION, setOf(destination))
        val validation = ValidationContext("i", Mode.SIMULATION, 1000, listOf(observation))
        val original = Proposal("p", "i", destination = destination, ttlSeconds = 60, createdAtMillis = 1000,
            expiresAtMillis = 2000, policyVersion = "v1", evidenceIds = listOf("e"), rationale = "fixture")
        assertTrue(engine.validate(original, policy, validation) is Decision.Accepted)
        ActionCatalog.entries.forEach { assertEquals(Decision.Rejected(Rejection.MALFORMED),
            engine.validate(original.copy(actionType = it.id), policy, validation)) }
    }

    private fun rejected(id: String) = (engine.evaluateCatalog(CatalogRequest(id), radio, context) as CatalogDecision.Rejected).reason
}
