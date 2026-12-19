package dev.nacho.wibox

import android.app.Application
import dev.nacho.wibox.data.AppContainer
import dev.nacho.wibox.update.ApkUpdateInstaller
import dev.nacho.wibox.update.DataStoreUpdateStore
import dev.nacho.wibox.update.GitHubReleases
import dev.nacho.wibox.update.GitHubUpdateRepository
import dev.nacho.wibox.update.UpdateInstaller
import dev.nacho.wibox.update.UpdateRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class WiboxApplication : Application() {
    val container: AppContainer by lazy { AppContainer.local(this) }

    lateinit var updateRepository: UpdateRepository
        private set
    lateinit var updateInstaller: UpdateInstaller
        private set

    override fun onCreate() {
        super.onCreate()
        val http = updateHttpClient()
        updateRepository = GitHubUpdateRepository(
            fetchReleases = {
                withContext(Dispatchers.IO) {
                    GitHubReleases.fetch(http, UPDATE_OWNER, UPDATE_REPO)
                }
            },
            store = DataStoreUpdateStore(this),
        )
        updateInstaller = ApkUpdateInstaller(this, http)
    }

    companion object {
        /** The repository the app's releases are published from. */
        private const val UPDATE_OWNER = "gnacho"
        private const val UPDATE_REPO = "wibox-android"
    }

    // The updater talks to GitHub only: no credentials, no interceptors of the doorbell API.
    private fun updateHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
}
