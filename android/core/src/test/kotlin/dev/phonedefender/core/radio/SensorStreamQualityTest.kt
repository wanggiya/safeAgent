package dev.phonedefender.core.radio

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class SensorStreamQualityTest {
    @Test fun `idle and explicit anomalies are distinct from observing no anomalies`() {
        assertEquals(StreamQuality.WAITING, assessStreamQuality(SensorTelemetrySnapshot(), 0, SensorByteSnapshot()).state)
        val samples = SensorTelemetrySnapshot(samples = 1)
        assertEquals(StreamQuality.NO_ANOMALIES_OBSERVED, assessStreamQuality(samples, 0, SensorByteSnapshot()).state)
        val bad = assessStreamQuality(samples.copy(sequenceGaps = 2), 1, SensorByteSnapshot())
        assertEquals(StreamQuality.DEGRADED, bad.state)
        assertEquals(setOf(StreamIssue.REJECTED_ROWS, StreamIssue.SEQUENCE_GAPS), bad.issues)
        assertEquals(StreamQuality.DEGRADED, assessStreamQuality(samples, 0, SensorByteSnapshot(enqueueRejected = 1)).state)
        assertEquals(StreamQuality.DEGRADED, assessStreamQuality(samples, 0, SensorByteSnapshot(undeliveredActive = 1)).state)
        assertEquals(StreamQuality.NO_ANOMALIES_OBSERVED, assessStreamQuality(samples, 0, SensorByteSnapshot(discardedClosing = 10)).state)
    }

    @Test fun `all sequence limitations produce explicit quality issues`() {
        val stats = SensorTelemetrySnapshot(samples = 5, missingSequence = 1, sequenceGaps = 1,
            duplicateSequence = 1, olderSequence = 1, clockRollbacks = 1)
        val quality = assessStreamQuality(stats, 0, SensorByteSnapshot())
        assertEquals(5, quality.issues.size)
        assertTrue(StreamIssue.MISSING_SEQUENCE in quality.issues)
        assertTrue(StreamIssue.UPTIME_ROLLBACK in quality.issues)
    }

    @Test fun `queue cancellation accounting distinguishes delivered and discarded bytes`() = runTest {
        val accounting = SensorByteAccounting()
        val queue = Channel<ByteArray>(2, onUndeliveredElement = { accounting.undelivered(it.size, true) })
        val a = byteArrayOf(1, 2); val b = byteArrayOf(3, 4, 5)
        accounting.read(5); queue.send(a); accounting.enqueued(2); queue.send(b); accounting.enqueued(3)
        val delivered = receiveSensorChunk(queue)!!; accounting.delivered(delivered.size)
        queue.cancel()
        val stats = accounting.snapshot()
        assertEquals(5L, stats.read); assertEquals(5L, stats.enqueued)
        assertEquals(2L, stats.delivered); assertEquals(3L, stats.discardedClosing)
        assertEquals(0L, stats.undeliveredActive); assertEquals(0L, stats.pending)
    }

    @Test fun `framing accounts CRLF empty lines and partial tail without retaining data`() {
        val rows = mutableListOf<String>()
        val framer = SensorLineFramer({ rows += it.toString(Charsets.UTF_8) }, {})
        framer.accept("ok\r\n\npart".toByteArray())
        assertTrue(framer.snapshot.balanced); assertEquals(4, framer.snapshot.pendingBytes)
        framer.reset()
        assertTrue(framer.snapshot.balanced); assertEquals(4L, framer.snapshot.partialDiscardBytes)
        assertEquals(2L, framer.snapshot.payloadBytes); assertEquals(3L, framer.snapshot.delimiterBytes)
        assertEquals(listOf("ok"), rows)
    }

    @Test fun `oversize discards are accounted through resynchronization`() {
        val framer = SensorLineFramer({}, {})
        framer.accept(ByteArray(8193) { 65 }); framer.accept("tail\nok\n".toByteArray())
        assertTrue(framer.snapshot.balanced)
        assertEquals(8197L, framer.snapshot.oversizedDiscardBytes)
        assertEquals(2L, framer.snapshot.completeRows)
        assertEquals(2L, framer.snapshot.payloadBytes)
    }

    @Test fun `syntax metadata distinguishes preflight from parser failure without values`() {
        val preflight = SensorEvent.decodeDetailed("{\"v\":1".toByteArray()) as SensorDecodeResult.Rejected
        val parser = SensorEvent.decodeDetailed("{\"private-ssid\":1 \"other\":2}".toByteArray()) as SensorDecodeResult.Rejected
        assertEquals(SyntaxStage.PREFLIGHT, preflight.syntaxStage)
        assertEquals(SyntaxStage.JSON_PARSER, parser.syntaxStage)
        val shape = SensorSyntaxShape.inspect("{\"private-ssid\":\"aa:bb:cc:dd:ee:ff\"}".toByteArray())
        assertEquals(0, shape.objectBalance); assertFalse(shape.unclosedString)
        assertFalse(shape.toString().contains("private-ssid")); assertFalse(shape.toString().contains("aa:bb"))
    }

    @Test fun `syntax shape classifies truncation controls and escaped punctuation`() {
        val truncated = SensorSyntaxShape.inspect("{\"x\":\"secret\\".toByteArray())
        assertTrue(truncated.unclosedString); assertTrue(truncated.danglingEscape)
        assertEquals(1, truncated.objectBalance)
        val control = SensorSyntaxShape.inspect("{\"x\":\"bad\tvalue\"}".toByteArray())
        assertEquals(1, control.rawStringControls)
        val punctuation = SensorSyntaxShape.inspect("{\"x\":\"[{}]\\\"\"}".toByteArray())
        assertEquals(0, punctuation.objectBalance); assertEquals(0, punctuation.arrayBalance)
        assertFalse(punctuation.unclosedString)
    }
}
