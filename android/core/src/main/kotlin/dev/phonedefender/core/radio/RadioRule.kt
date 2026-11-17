package dev.phonedefender.core.radio

/** Stateful, single-consumer detector. Source changes and uptime rollback start a new baseline. */
abstract class RadioRule(private val eventType: String) {
    private var source: String? = null
    private var timestamp: Double? = null
    fun feed(event: SensorEvent): Finding? {
        if (event.type != eventType) return null
        if ((source != null && source != event.src) || timestamp?.let { event.ts < it } == true) clearState()
        source = event.src; timestamp = event.ts
        return detect(event)
    }
    fun reset() { clearState(); source = null; timestamp = null }
    protected abstract fun detect(event: SensorEvent): Finding?
    protected abstract fun clearState()
}
