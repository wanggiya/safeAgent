package dev.phonedefender.core.radio

/** One bounded stream per instance; no Android, transport, model, enforcer or network handles. */
class RadioRules(private val rules: List<RadioRule> = listOf(DeauthFloodRule(), EvilTwinRule(), BeaconFloodRule())) {
    private var source: String? = null
    private var timestamp: Double? = null
    private var sequence: Long? = null
    fun reset() { rules.forEach { it.reset() }; source = null; timestamp = null; sequence = null }
    fun feedLine(line: String): List<Finding> = decoded(SensorEvent.decode(line))
    fun feedLine(bytes: ByteArray): List<Finding> = decoded(SensorEvent.decode(bytes))
    private fun decoded(event: SensorEvent?): List<Finding> {
        if (event != null) return feed(event)
        reset() // An unreadable sample must not bridge a sustained-evidence window.
        return emptyList()
    }
    fun feed(event: SensorEvent): List<Finding> {
        if ((source != null && source != event.src) || timestamp?.let { event.ts < it } == true) reset()
        val previous = sequence
        if (event.seq != null && previous != null) {
            if (event.seq <= previous) return emptyList() // duplicate/out-of-order input is not new evidence
            if (event.seq - previous > 1) rules.forEach { it.reset() } // missing samples break sustained evidence
        }
        source = event.src; timestamp = event.ts; sequence = event.seq
        return rules.mapNotNull { it.feed(event) }
    }
}
