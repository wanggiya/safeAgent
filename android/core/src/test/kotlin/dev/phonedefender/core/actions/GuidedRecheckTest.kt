package dev.phonedefender.core.actions

import dev.phonedefender.core.posture.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class GuidedRecheckTest {
    private val before = PostureResult(CheckId.USB_DEBUGGING, "Debugging", CheckStatus.REVIEW,
        PostureSeverity.LOW, "Enabled", SettingsTarget.DEVELOPER)
    @Test fun missingUnknownOrWrongCheckNeverClaimsVerification() {
        listOf(null, before.copy(status = CheckStatus.UNKNOWN), before.copy(id = CheckId.VPN)).forEach {
            assertEquals(GuidedOutcome.COULD_NOT_VERIFY, guidedOutcome(before, it))
        }
    }
    @Test fun identicalObservationIsUnchanged() { assertEquals(GuidedOutcome.UNCHANGED, guidedOutcome(before, before.copy())) }
    @Test fun passingObservationIsChangedNotProofOfFix() {
        assertEquals(GuidedOutcome.CHANGED, guidedOutcome(before, before.copy(status = CheckStatus.PASS)))
    }
    @Test fun changedReviewMetadataDoesNotNeedToPass() {
        assertEquals(GuidedOutcome.CHANGED, guidedOutcome(before, before.copy(explanation = "Different observed data")))
    }
}
