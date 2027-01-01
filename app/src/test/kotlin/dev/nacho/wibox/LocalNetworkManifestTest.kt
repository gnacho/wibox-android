package dev.nacho.wibox

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalNetworkManifestTest {
    @Test
    fun theManifestDeclaresTheLocalNetworkPermission() {
        val manifest = File("src/main/AndroidManifest.xml").readText()

        assertTrue(manifest.contains("\"android.permission.ACCESS_LOCAL_NETWORK\""))
    }
}
