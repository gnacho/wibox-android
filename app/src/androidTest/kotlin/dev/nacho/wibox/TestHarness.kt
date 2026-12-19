package dev.nacho.wibox

import dev.nacho.wibox.data.ActionCoordinator
import dev.nacho.wibox.data.AppScenario
import dev.nacho.wibox.data.InMemoryActionJournalStore
import dev.nacho.wibox.data.WiboxRepository
import dev.nacho.wibox.data.demo.DemoFixtures
import dev.nacho.wibox.data.demo.DemoScenario
import dev.nacho.wibox.data.demo.DemoWiboxProvider
import dev.nacho.wibox.data.demo.InMemoryDemoStore
import dev.nacho.wibox.update.AppRelease
import dev.nacho.wibox.update.AppUpdate
import dev.nacho.wibox.update.DownloadedUpdate
import dev.nacho.wibox.update.UpdateDownloadProgress
import dev.nacho.wibox.update.UpdateInstaller
import dev.nacho.wibox.update.UpdateRepository
import dev.nacho.wibox.update.UpdateViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

fun buildRepository(scenario: AppScenario = AppScenario.NORMAL): WiboxRepository {
    val fixtures = DemoFixtures.initial()
    val store = InMemoryDemoStore(fixtures.copy(settings = fixtures.settings.copy(scenario = DemoScenario.valueOf(scenario.name))))
    val provider = DemoWiboxProvider(persist = store::save)
    return WiboxRepository(
        provider = provider,
        operations = provider,
        actionCoordinator = ActionCoordinator(provider, InMemoryActionJournalStore()),
        restore = { provider.initializeDemo(store.load() ?: DemoFixtures.initial()) },
    )
}

/**
 * An inert updater for the instrumented screens: the installed version is not a release version,
 * so the check never asks GitHub and nothing is ever announced or downloaded.
 */
fun buildUpdateViewModel(): UpdateViewModel = UpdateViewModel(
    repository = object : UpdateRepository {
        override suspend fun availableUpdate(installedVersion: String): AppUpdate? = null
        override suspend fun checkNow(installedVersion: String): Result<AppUpdate?> = Result.success(null)
        override suspend fun skip(release: AppRelease) = Unit
    },
    installer = object : UpdateInstaller {
        override fun canInstall(): Boolean = false
        override fun openInstallSettings() = Unit
        override fun download(release: AppRelease): Flow<UpdateDownloadProgress> = emptyFlow()
        override fun install(version: String) = Unit
        override fun downloaded(): DownloadedUpdate? = null
        override fun deleteDownloaded() = Unit
    },
    installedVersion = "debug",
)
