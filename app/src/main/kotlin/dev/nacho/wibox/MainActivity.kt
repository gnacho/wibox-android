package dev.nacho.wibox

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import dev.nacho.wibox.update.UpdateViewModel

class MainActivity : ComponentActivity() {
    private val container by lazy { (application as WiboxApplication).container }

    private val updateViewModel: UpdateViewModel by viewModels {
        val app = application as WiboxApplication
        UpdateViewModel.factory(
            app.updateRepository,
            app.updateInstaller,
            BuildConfig.VERSION_NAME,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dev.nacho.wibox.ApiService.start(this)
        // Only the builds with the local API take connections from the network here.
        if (BuildConfig.WIBOX_API_TOKEN.isNotEmpty()) {
            LocalNetworkAccess.request(this) {
                Toast.makeText(this, R.string.local_network_denied_api, Toast.LENGTH_LONG).show()
            }
        }
        enableEdgeToEdge()
        setContent {
            WiboxApp(
                repository = container.repository,
                updateViewModel = updateViewModel,
                onExit = ::finish,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    override fun onDestroy() {
        // El container vive en el Application (singleton): no se cierra por ciclo de Activity.
        super.onDestroy()
    }
}
