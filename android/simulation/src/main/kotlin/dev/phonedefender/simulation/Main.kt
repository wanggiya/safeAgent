package dev.phonedefender.simulation

import kotlinx.coroutines.runBlocking

fun main(args: Array<String>) = runBlocking {
    println("SIMULATION - no live phone protection")
    if (args.contentEquals(arrayOf("--recovery"))) {
        runRecoveryDemo()
        return@runBlocking
    }
    require(args.isEmpty()) { "Usage: simulation [--recovery]" }
    val report = Demo.run()
    report.result.timeline.forEach { println("${it.sequence}. ${it.state}: ${it.detail}") }
    println("Simulated verification: ${report.result.verification?.outcome}")
    println("Target restored after simulated expiry: ${report.restoredAfterExpiry}")
    check(report.baselineArrivals == 2)
    check(report.result.verification?.outcome == dev.phonedefender.core.Outcome.SUPPORTED)
    check(report.restoredAfterExpiry)
}
