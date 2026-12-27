package tech.stpnk.openstore

import android.app.Application
import android.app.UiModeManager
import android.content.res.Configuration
import tech.stpnk.openstore.internal.catalogDeviceType
import tech.stpnk.openstore.internal.isTelevision
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DeviceEnvironmentTest {
    @Test fun televisionAlwaysUsesTvCatalog() {
        val context = RuntimeEnvironment.getApplication()
        shadowOf(context.getSystemService(UiModeManager::class.java)).setCurrentModeType(Configuration.UI_MODE_TYPE_TELEVISION)
        assertTrue(context.isTelevision())
        assertEquals("tv", context.catalogDeviceType())
    }

    @Test fun phoneUsesMobileCatalogByDefault() {
        val context = RuntimeEnvironment.getApplication()
        shadowOf(context.getSystemService(UiModeManager::class.java)).setCurrentModeType(Configuration.UI_MODE_TYPE_NORMAL)
        assertFalse(context.isTelevision())
        assertEquals("mobile", context.catalogDeviceType())
    }
}
