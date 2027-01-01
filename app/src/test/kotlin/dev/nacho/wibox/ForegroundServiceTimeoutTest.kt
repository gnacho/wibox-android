package dev.nacho.wibox

import dev.nacho.wibox.ui.live.LiveSessionService
import org.junit.Assert.assertTrue
import org.junit.Test

class ForegroundServiceTimeoutTest {
    /** Android closes the app when a dataSync service ignores its time limit. */
    @Test
    fun everyDataSyncServiceHandlesItsTimeLimit() {
        listOf(ApiService::class.java, LiveSessionService::class.java).forEach { service ->
            assertTrue(
                service.simpleName,
                service.declaredMethods.any {
                    it.name == "onTimeout" &&
                        it.parameterTypes.toList() == listOf(Int::class.java, Int::class.java)
                },
            )
        }
    }
}
