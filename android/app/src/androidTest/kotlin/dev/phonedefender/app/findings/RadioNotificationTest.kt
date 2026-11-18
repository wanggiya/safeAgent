package dev.phonedefender.app.findings

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.core.radio.*
import org.junit.Assert.*
import org.junit.Test

class RadioNotificationTest {
    @Test fun optInAndSimulationGuardsAndAndroidDeliveryAreVerifiedWithoutRealRadioClaims() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val previouslyEnabled = RadioAlerts.enabled(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        val observation = RadioObservation(999, ObservationSource.SIMULATION, 0, SensorFindingKind.DEAUTH_FLOOD,
            0, 0, 1, NumericFindingEvidence(SensorFindingKind.DEAUTH_FLOOD, 6, listOf(15, 15, 15), 10, null),
            StreamQualitySnapshot(StreamQuality.NO_ANOMALIES_OBSERVED))
        try {
            RadioAlerts.channels(context)
            assertNotNull(manager.getNotificationChannel("radio-observations-high"))
            assertNotNull(manager.getNotificationChannel("radio-observations-review"))
            assertNotNull(manager.getNotificationChannel("radio-observations-info"))
            RadioAlerts.setEnabled(context, false)
            assertFalse(RadioAlerts.post(context, observation.copy(source = ObservationSource.LIVE, connection = 1)))
            RadioAlerts.setEnabled(context, true)
            assertFalse(RadioAlerts.post(context, observation)) // Examples never publish, even when allowed.
            assertTrue(RadioAlerts.permitted(context))
            // Exercise actual SDK delivery with an explicit SIMULATION title, bypassing the product's example guard only in this harness.
            val notification = NotificationCompat.Builder(context, RadioAlerts.notification(context, observation)).setSilent(true).build()
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                    Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) error("Grant test notification permission from external harness")
            manager.notify(899, notification)
            val deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5)
            var posted = manager.activeNotifications.firstOrNull { it.id == 899 }
            while (posted == null && System.nanoTime() < deadline) {
                Thread.sleep(50); posted = manager.activeNotifications.firstOrNull { it.id == 899 }
            }
            assertNotNull("SIMULATION notification should reach Android", posted)
            val delivered = posted!!.notification
            assertTrue(delivered.extras.getString(Notification.EXTRA_TITLE)!!.startsWith("SIMULATION:"))
            assertNotNull(delivered.contentIntent)
            assertEquals(Notification.VISIBILITY_PRIVATE, delivered.visibility)
        } finally {
            manager.cancel(899)
            RadioAlerts.setEnabled(context, previouslyEnabled)
        }
    }
}
