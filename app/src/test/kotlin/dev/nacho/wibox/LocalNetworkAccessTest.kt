package dev.nacho.wibox

import dev.nacho.wibox.data.FirmwareResult
import dev.nacho.wibox.data.LanFirmwareInspector
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalNetworkAccessTest {
    @Test
    fun onlyAndroid17AndLaterNeedThePermission() {
        assertFalse(LocalNetworkAccess.isBlocked(36) { false })
        assertTrue(LocalNetworkAccess.isBlocked(37) { false })
        assertFalse(LocalNetworkAccess.isBlocked(37) { true })
    }

    @Test
    fun theFirmwareCheckSaysThePermissionIsMissingInsteadOfScanning() = runTest {
        val inspector = LanFirmwareInspector(
            userAuthCloudFactory = { error("must not log in") },
            credentials = { "account" to "password" },
            localNetworkBlocked = { true },
        )

        val result = inspector.inspect("dev-1")

        assertTrue((result as FirmwareResult.Unavailable).reason.contains("permiso"))
    }
}
