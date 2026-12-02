package dev.phonedefender.app.sensor

import android.app.Activity
import android.app.PendingIntent
import android.content.*
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build

object SensorUsb {
    const val PERMISSION = "dev.phonedefender.app.USB_PERMISSION"
    fun matches(device: UsbDevice) = device.vendorId == 0x303A && device.productId == 0x1001
    fun devices(context: Context): List<UsbDevice> =
        context.getSystemService(UsbManager::class.java).deviceList.values.filter(::matches)

    /** Called only by a visible activity, never from a background reconnect loop. */
    fun connect(activity: Activity) {
        val manager = activity.getSystemService(UsbManager::class.java)
        val devices = devices(activity)
        if (devices.size != 1) {
            SensorStatusStore.transition(if (devices.isEmpty()) "Sensor offline — connect the USB-OTG port"
                else "Connect only one ESP32 sensor", SensorStatusStore.state.value.running)
            return
        }
        val device = devices.single()
        if (!manager.hasPermission(device)) {
            SensorStatusStore.transition("Waiting for USB permission", SensorStatusStore.state.value.running)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            val intent = Intent(PERMISSION).setPackage(activity.packageName)
            manager.requestPermission(device, PendingIntent.getBroadcast(activity, device.deviceId, intent, flags))
            return
        }
        try {
            activity.startForegroundService(Intent(activity, SensorService::class.java))
        } catch (_: RuntimeException) {
            SensorStatusStore.transition("Open the app and tap Connect to start the sensor", false)
        }
    }
}
