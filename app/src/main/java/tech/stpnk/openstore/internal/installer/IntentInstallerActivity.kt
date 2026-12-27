package tech.stpnk.openstore.internal.installer

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class IntentInstallerActivity : ComponentActivity() {
    private val installer = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        callbacks.remove(intent.getStringExtra(REQUEST_ID))?.invoke(result.resultCode == Activity.RESULT_OK)
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            @Suppress("DEPRECATION")
            val installIntent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                setDataAndType(intent.data, "application/vnd.android.package-archive")
                putExtra(Intent.EXTRA_RETURN_RESULT, true)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                installer.launch(installIntent)
            } catch (_: android.content.ActivityNotFoundException) {
                callbacks.remove(intent.getStringExtra(REQUEST_ID))?.invoke(false)
                finish()
            }
        }
    }

    companion object {
        private const val REQUEST_ID = "installation_request_id"
        private val callbacks = ConcurrentHashMap<String, (Boolean) -> Unit>()

        fun launch(context: Context, apk: Uri, onFinished: (Boolean) -> Unit) {
            val requestId = UUID.randomUUID().toString()
            callbacks[requestId] = onFinished
            try {
                context.startActivity(Intent(context, IntentInstallerActivity::class.java).apply {
                    data = apk
                    putExtra(REQUEST_ID, requestId)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                })
            } catch (error: RuntimeException) {
                callbacks.remove(requestId)
                throw error
            }
        }
    }
}
