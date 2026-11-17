package dev.phonedefender.app.posture

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import dev.phonedefender.core.posture.*
import java.security.KeyStore
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.CancellationException

/** User-triggered metadata read. No root/ADB, traffic capture, settings writes or network calls. */
class AndroidDeviceStateReader(private val context: Context) {
    private fun <T> read(block: () -> T): T? = try { block() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { null }

    @Suppress("DEPRECATION")
    fun snapshot(): DeviceState {
        val pm = context.packageManager
        var complete = true
        val inventoryLimits = mutableSetOf<InventoryLimit>()
        fun incomplete(reason: InventoryLimit) { complete = false; inventoryLimits += reason }
        val packages = read { pm.getInstalledPackages(PackageManager.GET_PERMISSIONS) }
        if (packages == null) incomplete(InventoryLimit.PACKAGE_METADATA)
        if (packages != null && packages.size > 1024) incomplete(InventoryLimit.APP_LIMIT)
        val apps = packages?.take(1024)?.mapNotNull { info ->
            if (!validPackage(info.packageName)) { incomplete(InventoryLimit.PACKAGE_METADATA); return@mapNotNull null }
            if (info.applicationInfo == null) incomplete(InventoryLimit.PACKAGE_METADATA)
            val permissions = info.requestedPermissions.orEmpty()
            val flags = info.requestedPermissionsFlags
            if (permissions.size > 256) incomplete(InventoryLimit.PERMISSION_LIMIT)
            if (permissions.isNotEmpty() && (flags == null || flags.size < permissions.size)) incomplete(InventoryLimit.PERMISSION_METADATA)
            val requested = permissions.take(256)
            fun granted(permission: String): Boolean {
                val index = requested.indexOf(permission)
                return index >= 0 && (flags?.getOrNull(index)?.and(PackageInfo.REQUESTED_PERMISSION_GRANTED) ?: 0) != 0
            }
            val installer = read {
                if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(info.packageName).installingPackageName
                else pm.getInstallerPackageName(info.packageName)
            }
            val label = read { info.applicationInfo?.loadLabel(pm)?.toString() } ?: info.packageName
            val applicationFlags = info.applicationInfo?.flags ?: 0
            AppPosture(info.packageName, cleanPostureLabel(label),
                applicationFlags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0,
                if (installer in recognizedInstallers) InstallOrigin.RECOGNIZED_STORE else InstallOrigin.OTHER_OR_UNKNOWN,
                Manifest.permission.REQUEST_INSTALL_PACKAGES in requested,
                listOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS).any(::granted),
                Manifest.permission.SYSTEM_ALERT_WINDOW in requested)
        }
        val accessibility = read {
            val services = context.getSystemService(AccessibilityManager::class.java)
                .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            if (services.size > 1024 || services.any { !validPackage(it.resolveInfo?.serviceInfo?.packageName) }) return@read null
            services.map { it.resolveInfo.serviceInfo.packageName }.toSet()
        }
        val admins = read {
            val entries = context.getSystemService(DevicePolicyManager::class.java).activeAdmins.orEmpty()
            if (entries.size > 1024 || entries.any { !validPackage(it.packageName) }) return@read null
            entries.map { it.packageName }.toSet()
        }
        val caCount = read {
            val store = KeyStore.getInstance("AndroidCAStore"); store.load(null)
            val aliases = store.aliases(); var examined = 0; var count = 0
            while (aliases.hasMoreElements()) {
                if (++examined > 2048) return@read null
                if (aliases.nextElement().startsWith("user:")) count++
            }
            count
        }
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val vpn = read { cm.allNetworks.any { cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true } }
        val proxy = read { cm.defaultProxy?.let { !it.host.isNullOrBlank() || !it.pacFileUrl?.toString().isNullOrBlank() } ?: false }
        val wifi = read {
            if (Build.VERSION.SDK_INT < 31) return@read null
            val info = cm.getNetworkCapabilities(cm.activeNetwork)?.transportInfo as? WifiInfo ?: return@read null
            when (info.currentSecurityType) {
                WifiInfo.SECURITY_TYPE_OPEN -> WifiSecurity.OPEN
                WifiInfo.SECURITY_TYPE_WEP -> WifiSecurity.WEP
                WifiInfo.SECURITY_TYPE_PSK -> WifiSecurity.WPA_PERSONAL
                WifiInfo.SECURITY_TYPE_SAE -> WifiSecurity.WPA3_PERSONAL
                WifiInfo.SECURITY_TYPE_EAP -> WifiSecurity.ENTERPRISE
                WifiInfo.SECURITY_TYPE_OWE -> WifiSecurity.ENHANCED_OPEN
                else -> WifiSecurity.OTHER
            }
        }
        return DeviceState(LocalDate.now(ZoneOffset.UTC).toString(),
            secureLock = read { context.getSystemService(KeyguardManager::class.java).isDeviceSecure },
            sdk = Build.VERSION.SDK_INT, securityPatch = Build.VERSION.SECURITY_PATCH.take(32),
            developerOptions = read { Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED) == 1 },
            usbDebugging = read { Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED) == 1 },
            apps = apps, appsComplete = complete, accessibilityPackages = accessibility, adminPackages = admins,
            userCaCount = caCount, vpn = vpn, proxy = proxy, wifiSecurity = wifi, inventoryLimits = inventoryLimits.toSet())
    }

    companion object {
        private val recognizedInstallers = setOf("com.android.vending", "com.sec.android.app.samsungapps", "org.fdroid.fdroid", "com.amazon.venezia")
        private fun validPackage(value: String?) = value != null && value.length <= 255 &&
            (value == "android" || Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+").matches(value))
    }
}
