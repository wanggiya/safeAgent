package dev.phonedefender.simulation

import dev.phonedefender.core.network.DnsDecision
import dev.phonedefender.core.network.DnsPolicy
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class DnsGuardSimulationTest {
    @Test fun exactRulesNormalizeAndAllowWins() {
        val policy = DnsPolicy(listOf("SAFE.example."), listOf("safe.example", "deny.example", "xn--bcher-kva.example"))
        assertEquals(DnsDecision.FORWARD, policy.decide("Safe.Example"))
        assertEquals(DnsDecision.REFUSE, policy.decide("DENY.example."))
        assertEquals(DnsDecision.FORWARD, policy.decide("sub.deny.example"))
        assertEquals(DnsDecision.REFUSE, policy.decide("xn--bcher-kva.example"))
        assertEquals(DnsDecision.FORWARD, DnsPolicy().decide("deny.example"))
    }

    @Test fun malformedNamesNeverForward() {
        for (name in listOf("", ".", "x..example", " x.example", "*.example", "https://x.example",
            "bücher.example", "-x.example", "a".repeat(64) + ".example", "x.".repeat(128))) {
            assertEquals(DnsDecision.INVALID, DnsPolicy().decide(name))
            assertThrows(IllegalArgumentException::class.java) { DnsPolicy(block = listOf(name)) }
        }
    }

    @Test fun queueIsBoundedAndExpiredRequestsCannotComplete() {
        val guard = DnsGuardSimulation()
        val session = guard.start()
        guard.readiness(session, true, true)
        val first = guard.submit("resolver.example").second!!
        repeat(63) { assertEquals(SimulatedDnsResult.QUEUED, guard.submit("resolver.example").first) }
        assertEquals(SimulatedDnsResult.QUEUE_FULL, guard.submit("resolver.example").first)
        assertEquals(0, guard.advanceTo(4_999))
        assertEquals(64, guard.advanceTo(5_000))
        assertFalse(guard.complete(session, first))
        assertEquals(SimulatedDnsResult.QUEUED, guard.submit("resolver.example").first)
    }

    @Test fun startupAndCleanupRejectStaleCallbacks() {
        val guard = DnsGuardSimulation(DnsPolicy(block = listOf("deny.example")))
        val failed = guard.start()
        guard.readiness(failed, true, false)
        assertEquals(DnsGuardState.DEGRADED, guard.state)
        assertEquals(SimulatedDnsResult.INACTIVE, guard.submit("deny.example").first)
        guard.stop()
        guard.cleanupVerified(failed)
        val active = guard.start()
        guard.readiness(failed, true, true)
        assertEquals(DnsGuardState.STARTING, guard.state)
        guard.readiness(active, true, true)
        assertEquals(SimulatedDnsResult.REFUSED, guard.submit("deny.example").first)
        val request = guard.submit("allow.example").second!!
        guard.stop()
        assertFalse(guard.complete(active, request))
        guard.cleanupVerified(failed)
        assertEquals(DnsGuardState.STOPPING, guard.state)
        guard.cleanupVerified(active)
        assertEquals(DnsGuardState.OFF, guard.state)
    }
}
