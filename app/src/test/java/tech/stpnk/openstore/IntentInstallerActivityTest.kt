package tech.stpnk.openstore

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.net.Uri
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import tech.stpnk.openstore.internal.installer.IntentInstallerActivity

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class IntentInstallerActivityTest {
    @Test fun successfulExternalInstallationCompletesTheCallback() = checkResult(Activity.RESULT_OK, true)
    @Test fun cancelledExternalInstallationCompletesTheCallback() = checkResult(Activity.RESULT_CANCELED, false)

    private fun checkResult(resultCode: Int, expected: Boolean) {
        val context = RuntimeEnvironment.getApplication()
        val results = mutableListOf<Boolean>()
        val apkUri = Uri.parse("content://fixture.provider/test.apk")
        IntentInstallerActivity.launch(context, apkUri) {
            results.add(it)
        }
        val wrapperIntent = shadowOf(context).nextStartedActivity
        val controller = Robolectric.buildActivity(IntentInstallerActivity::class.java, wrapperIntent).setup()
        val activity = controller.get()
        val request = shadowOf(activity).nextStartedActivityForResult
        assertTrue(request.intent.getBooleanExtra(Intent.EXTRA_RETURN_RESULT, false))
        assertEquals(apkUri, request.intent.data)
        assertEquals("application/vnd.android.package-archive", request.intent.type)
        shadowOf(activity).receiveResult(request.intent, resultCode, null)
        assertEquals(listOf(expected), results)
        assertTrue(activity.isFinishing)
        controller.pause().stop().destroy()
    }
}
