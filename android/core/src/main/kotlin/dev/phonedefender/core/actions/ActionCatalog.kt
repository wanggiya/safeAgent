package dev.phonedefender.core.actions

import dev.phonedefender.core.Mode
import dev.phonedefender.core.posture.*
import dev.phonedefender.core.radio.SensorFindingKind

enum class ProtectionLevel {
    SIMPLE, CAREFUL, EXPERT;
    companion object {
        val DEFAULT = SIMPLE
        fun fromStored(value: String?): ProtectionLevel = entries.firstOrNull { it.name == value } ?: DEFAULT
    }
}

enum class ActionTier { AUTOMATIC, TEMPORARY, GUIDED, NEVER }
enum class ActionAvailability { CATALOG_ONLY, UNIMPLEMENTED, FORBIDDEN }
enum class CatalogActor { USER, DETERMINISTIC, MODEL }

data class ActionTextKeys(val title: String, val why: String, val button: String)
data class ActionTtl(val minimumSeconds: Int, val defaultSeconds: Int, val maximumSeconds: Int) {
    init { require(minimumSeconds > 0 && defaultSeconds in minimumSeconds..maximumSeconds && maximumSeconds <= 60) }
}

/** Descriptive data only. Even CATALOG_ONLY does not grant an execution capability. */
data class ActionDefinition(val id: String, val tier: ActionTier, val availability: ActionAvailability,
    val simple: Boolean, val careful: Boolean, val expert: Boolean,
    val ttl: ActionTtl?, val requiresUndo: Boolean, val text: ActionTextKeys) {
    fun enabledAt(level: ProtectionLevel): Boolean = when (level) {
        ProtectionLevel.SIMPLE -> simple
        ProtectionLevel.CAREFUL -> careful
        ProtectionLevel.EXPERT -> expert
    }
}

sealed interface CatalogFinding {
    val mode: Mode
    data class Radio(val kind: SensorFindingKind, override val mode: Mode) : CatalogFinding
    data class Posture(val id: CheckId, val status: CheckStatus, override val mode: Mode) : CatalogFinding
}

/** Closed targets contain no model-controlled package, URL, address, setting intent or command. */
sealed interface CatalogTarget {
    data class Radio(val kind: SensorFindingKind) : CatalogTarget
    data class PhoneCheck(val id: CheckId) : CatalogTarget
    data class Settings(val screen: SettingsTarget, val recheck: CheckId) : CatalogTarget
}

data class CatalogContext(val mode: Mode, val level: ProtectionLevel = ProtectionLevel.DEFAULT,
    val actor: CatalogActor = CatalogActor.USER, val notificationConsent: Boolean = false)

data class CatalogRequest(val actionId: String, val ttlSeconds: Int? = null, val proposedTarget: String? = null) {
    override fun toString() = "CatalogRequest(fields=<untrusted>)"
}

/** UI recommendation only; never pass this to Enforcer or treat it as ValidatedAction. */
data class CatalogRecommendation(val definition: ActionDefinition, val target: CatalogTarget,
    val mode: Mode, val level: ProtectionLevel)

enum class CatalogRejection {
    UNKNOWN_ACTION, MODEL_SELECTION, TARGET_OVERRIDE, MODE_MISMATCH, FORBIDDEN,
    UNIMPLEMENTED, LEVEL_DISABLED, INAPPLICABLE, USER_INTERACTION_REQUIRED,
    SIMULATION_READ_ONLY, NOTIFICATION_NOT_ALLOWED, INVALID_TTL
}
sealed interface CatalogDecision {
    data class Recommended(val recommendation: CatalogRecommendation) : CatalogDecision
    data class Rejected(val reason: CatalogRejection) : CatalogDecision
}

object ActionCatalog {
    const val VERSION = "action-catalog-v1"
    const val EXPLAIN = "explain"
    const val SAVE_EVIDENCE = "save_evidence"
    const val NOTIFY = "notify"
    const val REVIEW_SETTINGS = "review_settings"
    const val BLOCK_DOMAIN = "block_domain"
    const val BLOCK_APP = "block_app_network"
    const val PAUSE_LINK = "pause_link"
    const val SILENT_DEVICE_CHANGE = "silent_device_change"

    private fun definition(id: String, tier: ActionTier, availability: ActionAvailability = ActionAvailability.CATALOG_ONLY,
        simple: Boolean = true, careful: Boolean = true, expert: Boolean = true,
        ttl: ActionTtl? = null, undo: Boolean = false) = ActionDefinition(id, tier, availability,
        simple, careful, expert, ttl, undo, ActionTextKeys("action.$id.title", "action.$id.why", "action.$id.button"))

    private val definitions = listOf(
        definition(EXPLAIN, ActionTier.AUTOMATIC),
        // Optional manual evidence card is Expert-only. Existing background storage is unaffected.
        definition(SAVE_EVIDENCE, ActionTier.AUTOMATIC, simple = false, careful = false),
        definition(NOTIFY, ActionTier.AUTOMATIC),
        definition(REVIEW_SETTINGS, ActionTier.GUIDED),
        definition(BLOCK_DOMAIN, ActionTier.TEMPORARY, ActionAvailability.UNIMPLEMENTED,
            ttl = ActionTtl(1, 60, 60), undo = true),
        definition(BLOCK_APP, ActionTier.TEMPORARY, ActionAvailability.UNIMPLEMENTED,
            ttl = ActionTtl(1, 60, 60), undo = true),
        definition(PAUSE_LINK, ActionTier.TEMPORARY, ActionAvailability.UNIMPLEMENTED,
            ttl = ActionTtl(1, 60, 60), undo = true),
        definition(SILENT_DEVICE_CHANGE, ActionTier.NEVER, ActionAvailability.FORBIDDEN,
            simple = false, careful = false, expert = false)
    )
    private val byId = definitions.associateBy { it.id }
    val entries: List<ActionDefinition> get() = definitions.toList()
    fun find(id: String): ActionDefinition? = if (id.length in 1..64) byId[id] else null

    fun primaryAction(finding: CatalogFinding): String? = when (finding) {
        is CatalogFinding.Radio -> EXPLAIN // Includes UNKNOWN: the existing limits template is safe.
        is CatalogFinding.Posture -> when (finding.status) {
            CheckStatus.REVIEW -> if (finding.mode == Mode.LIVE) REVIEW_SETTINGS else EXPLAIN
            CheckStatus.UNKNOWN -> EXPLAIN
            CheckStatus.PASS, CheckStatus.OBSERVED -> null
        }
    }

    internal fun target(actionId: String, finding: CatalogFinding): CatalogTarget? = when (actionId) {
        EXPLAIN, SAVE_EVIDENCE -> when (finding) {
            is CatalogFinding.Radio -> CatalogTarget.Radio(finding.kind)
            is CatalogFinding.Posture -> CatalogTarget.PhoneCheck(finding.id)
        }
        NOTIFY -> (finding as? CatalogFinding.Radio)?.let { CatalogTarget.Radio(it.kind) }
        REVIEW_SETTINGS -> (finding as? CatalogFinding.Posture)?.takeIf { it.status == CheckStatus.REVIEW }
            ?.let { CatalogTarget.Settings(settingsFor(it.id), it.id) }
        else -> null
    }

    private fun settingsFor(id: CheckId): SettingsTarget = when (id) {
        CheckId.SCREEN_LOCK, CheckId.USER_CA -> SettingsTarget.SECURITY
        CheckId.ANDROID_VERSION, CheckId.SECURITY_PATCH -> SettingsTarget.UPDATE
        CheckId.DEVELOPER_OPTIONS, CheckId.USB_DEBUGGING -> SettingsTarget.DEVELOPER
        CheckId.INSTALL_CAPABILITY -> SettingsTarget.UNKNOWN_APPS
        CheckId.ACCESSIBILITY -> SettingsTarget.ACCESSIBILITY
        CheckId.DEVICE_ADMIN -> SettingsTarget.ADMINS
        CheckId.VPN -> SettingsTarget.VPN
        CheckId.PROXY -> SettingsTarget.NETWORK
        CheckId.WIFI_SECURITY -> SettingsTarget.WIFI
        CheckId.INSTALL_SOURCE, CheckId.PERMISSION_COMBINATIONS -> SettingsTarget.APPS
    }
}
