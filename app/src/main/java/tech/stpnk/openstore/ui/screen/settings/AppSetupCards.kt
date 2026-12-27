package tech.stpnk.openstore.ui.screen.settings

import android.app.NotificationManager
import android.content.Intent
import android.content.pm.verify.domain.DomainVerificationManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import tech.stpnk.openstore.R
import tech.stpnk.openstore.internal.isTelevision
import tech.stpnk.openstore.internal.installer.DownloadService
import tech.stpnk.openstore.ui.components.OnResumeEffect
import tech.stpnk.openstore.ui.components.tvFocusOutline

data class AppSetupState(val linksIntent: Intent? = null, val notificationIntent: Intent? = null)

@Composable
fun rememberAppSetupState(): AppSetupState {
    val context = LocalContext.current
    var state by remember { mutableStateOf(getAppSetupState(context)) }
    OnResumeEffect { state = getAppSetupState(context) }
    return state
}

internal fun getAppSetupState(context: android.content.Context): AppSetupState {
    val linksIntent = Intent("android.settings.APP_OPEN_BY_DEFAULT_SETTINGS", Uri.fromParts("package", context.packageName, null))
    val showLinks = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        linksIntent.resolveActivity(context.packageManager) != null) {
        val domains = context.getSystemService(DomainVerificationManager::class.java)
            ?.getDomainVerificationUserState(context.packageName)
        domains != null && (!domains.isLinkHandlingAllowed || domains.hostToStateMap.values.any {
            it != DomainVerificationUserState.DOMAIN_STATE_VERIFIED &&
                it != DomainVerificationUserState.DOMAIN_STATE_SELECTED
        })
    } else false

    val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    val channelBlocked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        context.getSystemService(NotificationManager::class.java)
            ?.getNotificationChannel(DownloadService.CHANNEL_ID)?.importance == NotificationManager.IMPORTANCE_NONE
    val showNotifications = !context.isTelevision() && (!notificationsEnabled || channelBlocked)
    val notificationIntent = if (!showNotifications) null else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(if (channelBlocked) Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS else Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, DownloadService.CHANNEL_ID)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    }
    return AppSetupState(if (showLinks) linksIntent else null, notificationIntent)
}

@Composable
fun AppSetupCards(state: AppSetupState) {
    val context = LocalContext.current
    Column {
        state.linksIntent?.let { intent ->
            SetupCard(R.string.unconfirmed_domains, R.drawable.ic_add_link_24px) { context.startActivity(intent) }
        }
        state.notificationIntent?.let { intent ->
            SetupCard(R.string.notifications_disabled, R.drawable.ic_notifications_unread_24px) { context.startActivity(intent) }
        }
    }
}

@Composable
private fun SetupCard(title: Int, icon: Int, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        ),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).tvFocusOutline()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(icon), null, Modifier.size(32.dp))
            Text(stringResource(title))
        }
    }
}
