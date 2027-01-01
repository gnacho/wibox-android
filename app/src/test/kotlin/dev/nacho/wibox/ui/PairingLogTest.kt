package dev.nacho.wibox.ui

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import dev.nacho.wibox.core.cloud.ProviderError
import dev.nacho.wibox.data.ActionCoordinator
import dev.nacho.wibox.data.InMemoryActionJournalStore
import dev.nacho.wibox.data.WiboxRepository
import dev.nacho.wibox.data.demo.DemoFixtures
import dev.nacho.wibox.data.demo.DemoWiboxProvider
import dev.nacho.wibox.data.demo.InMemoryDemoStore
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PairingLogTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun acceptingAnInvitationLeavesItsCodeOutOfTheLog() = runTest {
        val store = InMemoryDemoStore()
        val provider = DemoWiboxProvider(persist = store::save)
        var accepted: String? = null
        val repository = WiboxRepository(
            provider = provider,
            operations = provider,
            actionCoordinator = ActionCoordinator(provider, InMemoryActionJournalStore()),
            restore = { provider.initializeDemo(store.load() ?: DemoFixtures.initial()) },
            realInvitationAcceptor = { invitation, _ ->
                accepted = invitation.inviteCode
                throw ProviderError.InvitationUsed("test")
            },
        )
        try {
            repository.prepare()
            Log.lines.clear()
            val viewModel = PairingViewModel(repository, SavedStateHandle(), StandardTestDispatcher(testScheduler))
            viewModel.updateCodeInput(
                "https://example.invalid/invite?InviteCode=CODE123&OwnerId=owner&OemId=G0021" +
                    "&AppVersion=1&DeviceId=DEMO9440002&From=QrInvite&AppId=2021",
            )
            viewModel.validateCode()
            viewModel.bindDevice()
            advanceUntilIdle()

            assertEquals("CODE123", accepted)
            assertTrue(Log.lines.any { it.contains("DEMO9440002") })
            assertTrue(Log.lines.none { it.contains("CODE123") })
        } finally {
            repository.close()
        }
    }
}
