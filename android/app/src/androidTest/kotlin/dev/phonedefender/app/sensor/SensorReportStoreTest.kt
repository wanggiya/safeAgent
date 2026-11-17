package dev.phonedefender.app.sensor

import android.util.AtomicFile
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import java.io.File

class SensorReportStoreTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "a2-report-store-test.txt"
    @Before @After fun cleanTestFile() { AtomicFile(File(context.filesDir, name)).delete() }

    @Test fun savedSnapshotSurvivesNewStoreInstance() = runBlocking {
        val report = "A2 test snapshot\nDEAUTH_FLOOD channel=6 reportedCounts=[15, 16, 17]"
        assertTrue(SensorReportStore(context, name).save(report))
        assertEquals(report, SensorReportStore(context, name).read())
    }

    @Test fun oversizedWritePreservesPreviousSnapshot() = runBlocking {
        val store = SensorReportStore(context, name)
        assertTrue(store.save("previous snapshot"))
        assertFalse(store.save("x".repeat(SensorReportStore.MAX_BYTES + 1)))
        assertEquals("previous snapshot", store.read())
    }

    @Test fun oversizedOrInvalidUtf8FileIsNotLoaded() = runBlocking {
        val file = File(context.filesDir, name)
        file.writeBytes(ByteArray(SensorReportStore.MAX_BYTES + 1) { 65 })
        assertNull(SensorReportStore(context, name).read())
        file.writeBytes(byteArrayOf(0xC3.toByte()))
        assertNull(SensorReportStore(context, name).read())
    }
}
