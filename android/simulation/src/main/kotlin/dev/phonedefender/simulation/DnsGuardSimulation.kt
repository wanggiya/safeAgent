package dev.phonedefender.simulation

import dev.phonedefender.core.network.DnsDecision
import dev.phonedefender.core.network.DnsPolicy

enum class DnsGuardState { OFF, STARTING, DNS_FILTERING_LIMITED, DEGRADED, STOPPING }
enum class SimulatedDnsResult { INACTIVE, INVALID, REFUSED, QUEUE_FULL, QUEUED }

/** Virtual clock and synthetic handles only. One instance models a serial event loop. */
class DnsGuardSimulation(private val policy: DnsPolicy = DnsPolicy()) {
    var state = DnsGuardState.OFF
        private set
    private var generation = 0L
    private var nextRequest = 0L
    private var now = 0L
    private val pending = mutableMapOf<Long, Long>()

    fun start(): Long {
        check(state == DnsGuardState.OFF)
        state = DnsGuardState.STARTING
        return ++generation
    }

    fun readiness(session: Long, engineReady: Boolean, resolverProbePassed: Boolean) {
        if (session != generation || state != DnsGuardState.STARTING) return
        state = if (engineReady && resolverProbePassed) DnsGuardState.DNS_FILTERING_LIMITED else DnsGuardState.DEGRADED
    }

    fun submit(name: String): Pair<SimulatedDnsResult, Long?> {
        if (state != DnsGuardState.DNS_FILTERING_LIMITED) return SimulatedDnsResult.INACTIVE to null
        return when (policy.decide(name)) {
            DnsDecision.INVALID -> SimulatedDnsResult.INVALID to null
            DnsDecision.REFUSE -> SimulatedDnsResult.REFUSED to null
            DnsDecision.FORWARD -> {
                if (pending.size >= 64) return SimulatedDnsResult.QUEUE_FULL to null
                val id = ++nextRequest
                pending[id] = now
                SimulatedDnsResult.QUEUED to id
            }
        }
    }

    fun advanceTo(millis: Long): Int {
        require(millis >= now)
        now = millis
        val previousSize = pending.size
        pending.values.removeAll { now - it >= 5_000 }
        return previousSize - pending.size
    }

    fun complete(session: Long, request: Long): Boolean =
        session == generation && state == DnsGuardState.DNS_FILTERING_LIMITED && pending.remove(request) != null

    fun stop() {
        if (state == DnsGuardState.OFF) return
        state = DnsGuardState.STOPPING
        pending.clear()
    }

    fun cleanupVerified(session: Long) {
        if (session == generation && state == DnsGuardState.STOPPING) state = DnsGuardState.OFF
    }
}
