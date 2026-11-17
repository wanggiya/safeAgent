package dev.phonedefender.core.radio

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import kotlinx.serialization.json.*

/** Synthetic only. Matching field shape is not attribution of actual USB losses. */
class SensorMeasuredFragmentationTest {
    private fun row(seq: Int, reordered: Boolean = false): ByteArray {
        val measurement = """{"window_ms":3000,"count":30,"deauth_count":20,"disassoc_count":10}"""
        val fields = if (reordered) """"measurement":$measurement,"ch":6,"per_s":10"""
            else """"ch":6,"per_s":10,"measurement":$measurement"""
        fun make(pad: String) = """{"v":1,"seq":$seq,"ts":1000,"src":"sim","type":"deauth_rate","data":{$fields,"probe":"$pad"}}"""
        val empty = make("")
        require(empty.length <= 225)
        return make("x".repeat(225 - empty.length)).toByteArray().also {
            assertEquals(225, it.size); assertNotNull(SensorEvent.decode(it))
        }
    }

    @Test fun everySplitOf225ByteMeasuredRowsPreservesExactBytesAndDecoding() {
        for (reordered in listOf(false, true)) {
            val expected = row(100, reordered)
            val wire = expected + byteArrayOf(10)
            for (split in 0..wire.size) {
                val received = mutableListOf<ByteArray>()
                val framer = SensorLineFramer({ received += it }, { fail("Unexpected framing rejection") })
                framer.accept(wire.copyOfRange(0, split)); framer.accept(wire.copyOfRange(split, wire.size))
                assertArrayEquals(expected, received.single(), "split=$split reordered=$reordered")
                assertNotNull(SensorEvent.decode(received.single()))
                assertTrue(framer.snapshot.balanced)
            }
        }
    }

    @Test fun splitEscapesAndMultibyteUnknownDataPreserveStrictValidation() {
        val base = Json.parseToJsonElement(row(100).decodeToString()).jsonObject
        val objectWithEscapes = JsonObject(base + ("untrusted" to JsonPrimitive("\\\"{}[]:\n\t雪🙂")))
        val expected = objectWithEscapes.toString().toByteArray()
        val wire = expected + byteArrayOf(13, 10)
        for (width in listOf(1, 7, 31, 32, 63, 64, 65, 225, 226, 512, 2048)) {
            val received = mutableListOf<ByteArray>()
            val framer = SensorLineFramer({ received += it }, { fail("Unexpected framing rejection") })
            wire.toList().chunked(width).forEach { framer.accept(it.toByteArray()) }
            assertArrayEquals(expected, received.single())
            assertNotNull(SensorEvent.decode(received.single()))
            assertTrue(framer.snapshot.balanced)
        }
    }

    @Test fun upstreamCorruptionAndDroppedRowsCanMatchReportedShapeWithBalancedPhoneAccounting() {
        fun corrupted(seq: Int): ByteArray {
            // Deliberately corrupt one quote, without changing length; do not model this as an actual USB defect.
            val bytes = row(seq).also { it[1] = 'x'.code.toByte() }
            val shape = SensorSyntaxShape.inspect(bytes)
            assertEquals(1, shape.objectBalance); assertEquals(0, shape.arrayBalance)
            assertTrue(shape.unclosedString); assertFalse(shape.danglingEscape)
            assertEquals(0, shape.rawStringControls)
            assertEquals(BoundaryKind.OBJECT, shape.first); assertEquals(BoundaryKind.OBJECT, shape.last)
            assertEquals(SyntaxStage.PREFLIGHT, (SensorEvent.decodeDetailed(bytes) as SensorDecodeResult.Rejected).syntaxStage)
            return bytes + byteArrayOf(10)
        }
        // Two rejected rows plus four deliberately omitted rows mean six missing positions.
        // All corruption/omission occurs before the simulated serial API counter boundary.
        val damaged = row(100) + byteArrayOf(10) + corrupted(101) + row(104) + byteArrayOf(10) +
            corrupted(105) + row(108) + byteArrayOf(10) + row(109) + byteArrayOf(10)
        val telemetry = SensorTelemetry(); var rejected = 0
        val framer = SensorLineFramer({ bytes ->
            when (val result = SensorEvent.decodeDetailed(bytes)) {
                is SensorDecodeResult.Valid -> telemetry.observe(result.event)
                is SensorDecodeResult.Rejected -> { rejected++; assertEquals(225, bytes.size) }
            }
        }, { fail("Unexpected framing rejection") })
        val accounting = SensorByteAccounting()
        damaged.toList().chunked(64).forEach {
            val chunk = it.toByteArray()
            accounting.read(chunk.size); accounting.enqueued(chunk.size); accounting.delivered(chunk.size)
            framer.accept(chunk)
        }
        assertEquals(2, rejected)
        assertEquals(6L, telemetry.snapshot.sequenceGaps)
        assertEquals(4L, telemetry.snapshot.samples)
        assertTrue(framer.snapshot.balanced)
        assertEquals(accounting.snapshot().read, accounting.snapshot().delivered)
        assertEquals(0L, accounting.snapshot().enqueueRejected)
        assertEquals(StreamQuality.DEGRADED, assessStreamQuality(telemetry.snapshot, 2, accounting.snapshot()).state)
    }
}
