package tech.stpnk.openstore

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.UiModeManager
import android.content.res.Configuration
import android.provider.Settings
import tech.stpnk.openstore.internal.installer.DownloadService
import tech.stpnk.openstore.ui.screen.settings.getAppSetupState
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AppSetupStateTest {
    @Test fun disabledNotificationsOfferAppSettingsOnPhone() {
        val context = RuntimeEnvironment.getApplication()
        shadowOf(context.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, getAppSetupState(context).notificationIntent?.action)
    }

    @Test fun enabledNotificationsHideThePrompt() {
        val context = RuntimeEnvironment.getApplication()
        shadowOf(context.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(true)
        assertNull(getAppSetupState(context).notificationIntent)
    }

    @Test fun blockedDownloadChannelOffersChannelSettings() {
        val context = RuntimeEnvironment.getApplication()
        val manager = context.getSystemService(NotificationManager::class.java)
        shadowOf(manager).setNotificationsEnabled(true)
        manager.createNotificationChannel(NotificationChannel(DownloadService.CHANNEL_ID, "Downloads", NotificationManager.IMPORTANCE_NONE))
        val intent = getAppSetupState(context).notificationIntent
        assertEquals(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS, intent?.action)
        assertEquals(DownloadService.CHANNEL_ID, intent?.getStringExtra(Settings.EXTRA_CHANNEL_ID))
    }

    @Test fun televisionHidesTheNotificationPrompt() {
        val context = RuntimeEnvironment.getApplication()
        shadowOf(context.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)
        shadowOf(context.getSystemService(UiModeManager::class.java)).setCurrentModeType(Configuration.UI_MODE_TYPE_TELEVISION)
        assertNull(getAppSetupState(context).notificationIntent)
    }
}
