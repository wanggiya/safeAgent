package dev.phonedefender.core.actions

import dev.phonedefender.core.posture.*

enum class GuidedOutcome { CHANGED, UNCHANGED, COULD_NOT_VERIFY }

/** A changed observation is not proof of remediation or attribution of the change. */
fun guidedOutcome(before: PostureResult, after: PostureResult?): GuidedOutcome = when {
    after == null || after.id != before.id || after.status == CheckStatus.UNKNOWN -> GuidedOutcome.COULD_NOT_VERIFY
    after == before -> GuidedOutcome.UNCHANGED
    else -> GuidedOutcome.CHANGED
}
