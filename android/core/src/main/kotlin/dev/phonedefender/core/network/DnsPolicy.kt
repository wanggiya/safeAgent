package dev.phonedefender.core.network

import java.util.Locale

enum class DnsDecision { FORWARD, REFUSE, INVALID }

/** User-entered exact names. International names must already be in ASCII A-label form. */
class DnsPolicy(allow: Collection<String> = emptyList(), block: Collection<String> = emptyList()) {
    private val allowed = normalizeRules(allow)
    private val blocked = normalizeRules(block)

    fun decide(rawName: String): DnsDecision {
        val name = normalize(rawName) ?: return DnsDecision.INVALID
        return if (name in blocked && name !in allowed) DnsDecision.REFUSE else DnsDecision.FORWARD
    }

    private fun normalizeRules(rules: Collection<String>): Set<String> {
        require(rules.size <= 1024)
        return rules.map { requireNotNull(normalize(it)) { "Invalid DNS rule name" } }.toSet()
    }

    private fun normalize(input: String): String? {
        if (input.length !in 1..254) return null
        val name = input.removeSuffix(".")
        if (name.length !in 1..253) return null
        if (name.split('.').any { label ->
            label.length !in 1..63 || label.first() == '-' || label.last() == '-' ||
                label.any { it !in 'a'..'z' && it !in 'A'..'Z' && it !in '0'..'9' && it != '-' }
        }) return null
        return name.lowercase(Locale.ROOT)
    }
}
