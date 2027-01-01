package dev.nacho.wibox

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

/**
 * Since Android 17 an app needs a permission to reach devices on its own network. Without it TCP
 * times out and UDP fails, so the callers check here first instead of waiting.
 */
object LocalNetworkAccess {
    const val PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"
    private const val FIRST_SDK = 37

    fun isBlocked(context: Context): Boolean = isBlocked(Build.VERSION.SDK_INT) {
        context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED
    }

    internal fun isBlocked(sdk: Int, granted: () -> Boolean): Boolean = sdk >= FIRST_SDK && !granted()

    /** Asks for the permission if it is missing. Call it from onCreate, before the activity starts. */
    fun request(activity: ComponentActivity, onDenied: () -> Unit) {
        val launcher = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) onDenied()
        }
        if (isBlocked(activity)) launcher.launch(PERMISSION)
    }
}
