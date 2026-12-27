package tech.stpnk.openstore

import android.app.Application
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Answers
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import tech.stpnk.openstore.data.repository.UpdateExclusions
import tech.stpnk.openstore.internal.installer.ApkInstaller
import tech.stpnk.openstore.ui.screen.updates.UpdatesViewModel
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class UpdatesInstallationTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private lateinit var updates: UpdatesViewModel
    private var finished: ((Boolean) -> Unit)? = null
    private var failed: ((Throwable) -> Unit)? = null
    private val packageName = "example.installation"

    @Before fun prepare() {
        UpdateExclusions(context).preferences.edit().clear().commit()
        val installer = mock(ApkInstaller::class.java) { call ->
            when (call.method.name) {
                "getContext" -> context
                "installApp" -> {
                    finished = call.getArgument(2)
                    failed = call.getArgument(3)
                    null
                }
                else -> Answers.RETURNS_DEFAULTS.answer(call)
            }
        }
        updates = UpdatesViewModel(installer)
    }

    @Test fun installationStaysActiveUntilInstallerFinishes() {
        updates.installApp(context, packageName, listOf(File(context.cacheDir, "downloaded.apk")))
        assertTrue(packageName in updates.state.value.installingPackages)
        assertTrue(packageName in updates.state.value.downloadingPackages)
        updates.cancelDownload(packageName)
        assertTrue(packageName in updates.state.value.installingPackages)
        finished!!(true)
        assertFalse(packageName in updates.state.value.installingPackages)
        assertFalse(packageName in updates.state.value.downloadingPackages)
    }

    @Test fun failedInstallationStopsTheBusyIndicator() {
        updates.installApp(context, packageName, emptyList())
        failed!!(IllegalStateException("Installation failed"))
        assertFalse(packageName in updates.state.value.installingPackages)
        assertFalse(packageName in updates.state.value.downloadingPackages)
    }

    @Test fun excludedAppNeverEntersInstallation() {
        UpdateExclusions(context).add(packageName, "Example", null)
        updates.installApp(context, packageName, emptyList())
        assertNull(finished)
        assertTrue(updates.state.value.installingPackages.isEmpty())
    }
}
