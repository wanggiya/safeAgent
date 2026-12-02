package dev.phonedefender.core.posture

import java.time.LocalDate
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class PostureAuditorTest {
    private val app = AppPosture("test.example", "Synthetic app", false, InstallOrigin.RECOGNIZED_STORE, false, false, false)
    private val healthy = DeviceState("2026-11-15", true, 33, "2026-10-01", false, false,
        listOf(app), true, emptySet(), emptySet(), 0, false, false, WifiSecurity.WPA3_PERSONAL)
    private fun result(id: CheckId, state: DeviceState) = PostureAuditor.evaluate(state).single { it.id == id }

    @ParameterizedTest @EnumSource(CheckId::class)
    fun `every check distinguishes observation from a passing check`(id: CheckId) {
        val expected = if (id in setOf(CheckId.ANDROID_VERSION, CheckId.USER_CA, CheckId.VPN, CheckId.WIFI_SECURITY)) CheckStatus.OBSERVED else CheckStatus.PASS
        assertEquals(expected, result(id, healthy).status)
    }

    @ParameterizedTest @EnumSource(CheckId::class)
    fun `missing evidence is unknown for every check rather than clean`(id: CheckId) {
        assertEquals(CheckStatus.UNKNOWN, result(id, DeviceState("2026-11-15")).status)
    }

    @ParameterizedTest @EnumSource(CheckId::class)
    fun `review conditions identify risk capabilities without treating VPN or version as malware`(id: CheckId) {
        val powerful = app.copy(origin = InstallOrigin.OTHER_OR_UNKNOWN, requestsInstall = true, smsGranted = true, requestsOverlay = true)
        val state = healthy.copy(secureLock = false, sdk = 28, securityPatch = "2020-01-01", developerOptions = true,
            usbDebugging = true, apps = listOf(powerful), accessibilityPackages = setOf(app.packageName),
            adminPackages = setOf(app.packageName), userCaCount = 1, vpn = true, proxy = true, wifiSecurity = WifiSecurity.OPEN)
        val expected = if (id in setOf(CheckId.ANDROID_VERSION, CheckId.VPN)) CheckStatus.OBSERVED else CheckStatus.REVIEW
        assertEquals(expected, result(id, state).status)
    }

    @Test fun `patch threshold boundary future dates and invalid clock are explicit`() {
        val today = LocalDate.parse(healthy.todayUtc)
        assertEquals(CheckStatus.PASS, result(CheckId.SECURITY_PATCH, healthy.copy(securityPatch = today.minusDays(180).toString())).status)
        assertEquals(CheckStatus.REVIEW, result(CheckId.SECURITY_PATCH, healthy.copy(securityPatch = today.minusDays(181).toString())).status)
        assertEquals(CheckStatus.UNKNOWN, result(CheckId.SECURITY_PATCH, healthy.copy(securityPatch = today.plusDays(1).toString())).status)
        assertEquals(CheckStatus.UNKNOWN, result(CheckId.SECURITY_PATCH, healthy.copy(todayUtc = "bad-date")).status)
        assertEquals(CheckStatus.UNKNOWN, result(CheckId.SECURITY_PATCH, healthy.copy(securityPatch = "bad-date")).status)
    }

    @Test fun `partial inventory never implies absent capability`() {
        val partial = healthy.copy(appsComplete = false, accessibilityPackages = setOf("missing.synthetic"))
        listOf(CheckId.INSTALL_CAPABILITY, CheckId.INSTALL_SOURCE, CheckId.PERMISSION_COMBINATIONS).forEach {
            assertEquals(CheckStatus.UNKNOWN, result(it, partial).status)
        }
        assertEquals(CheckStatus.REVIEW, result(CheckId.INSTALL_CAPABILITY,
            partial.copy(apps = listOf(app.copy(requestsInstall = true)))).status)
    }

    @Test fun `known absence of accessibility excludes this combination even with missing app inventory`() {
        val partial = healthy.copy(apps = null, appsComplete = false)
        assertEquals(CheckStatus.PASS, result(CheckId.PERMISSION_COMBINATIONS, partial).status)
    }

    @Test fun `SMS alone or requested overlay alone is not the combined access condition`() {
        val powerful = healthy.copy(apps = listOf(app.copy(smsGranted = true, requestsOverlay = true)))
        assertEquals(CheckStatus.PASS, result(CheckId.PERMISSION_COMBINATIONS, powerful).status)
        assertEquals(CheckStatus.REVIEW, result(CheckId.PERMISSION_COMBINATIONS,
            powerful.copy(accessibilityPackages = setOf(app.packageName))).status)
        assertEquals(CheckStatus.UNKNOWN, result(CheckId.PERMISSION_COMBINATIONS,
            powerful.copy(accessibilityPackages = null)).status)
    }

    @Test fun `external labels are bounded and result logs exclude them`() {
        val raw = "private-name\n\u202e" + "😀".repeat(100)
        val clean = cleanPostureLabel(raw)
        assertFalse(clean.contains('\n')); assertFalse(clean.contains('\u202e'))
        assertEquals(80, clean.codePointCount(0, clean.length))
        val state = healthy.copy(apps = listOf(app.copy(label = raw, requestsInstall = true)))
        val finding = result(CheckId.INSTALL_CAPABILITY, state)
        assertEquals(clean, finding.details.single())
        assertFalse(finding.toString().contains("private-name"))
        assertFalse(state.toString().contains("private-name"))
    }

    @Test fun `details are bounded even with many matching apps`() {
        val apps = (1..100).map { app.copy(packageName = "test.example$it", label = "App $it", requestsInstall = true) }
        assertEquals(8, result(CheckId.INSTALL_CAPABILITY, healthy.copy(apps = apps)).details.size)
        assertEquals(CheckId.entries.size, PostureAuditor.checks.map { it.id }.distinct().size)
    }
}
