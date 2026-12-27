package tech.stpnk.openstore.ui.screen.updates

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import tech.stpnk.openstore.internal.catalogDeviceType
import tech.stpnk.openstore.ui.components.tvFocusOutline
import tech.stpnk.openstore.R
import tech.stpnk.openstore.ui.components.InstallationProgressIndicator
import tech.stpnk.openstore.ui.components.AppIcon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesContent(
    navController: NavController,
    viewModel: UpdatesViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    var showHashDetails by remember { mutableStateOf(false) }

    if (state.invalidDownloadedApkFiles != null && state.invalidDownloadedAppPackage != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearInvalidDownloadState() },
            title = { Text(stringResource(R.string.invalid_download_hash_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.invalid_download_hash_message))
                    Spacer(modifier = Modifier.size(12.dp))
                    TextButton( onClick = { showHashDetails = !showHashDetails }, modifier = Modifier.tvFocusOutline()) {
                        Text(stringResource(R.string.show_hashes))
                    }
                    if (showHashDetails) {
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.expected_hash, state.invalidExpectedHash ?: ""))
                        Text(stringResource(R.string.actual_hash, state.invalidActualHash ?: ""))
                    }
                }
            },
            confirmButton = {
                TextButton( onClick = { viewModel.retryDownloadAfterInvalid(context) }, modifier = Modifier.tvFocusOutline()) {
                    Text(stringResource(R.string.download_again))
                }
            },
            dismissButton = {
                TextButton( onClick = { viewModel.installAsIsAfterInvalid(context) }, modifier = Modifier.tvFocusOutline()) {
                    Text(stringResource(R.string.install_as_is))
                }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (state.isCheckingUpdates) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.checking_updates))
            }
        } else if (state.error != null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(R.string.loading_error))
                TextButton( onClick = { viewModel.checkForUpdates(context) }, modifier = Modifier.tvFocusOutline()) {
                    Text(stringResource(R.string.check_updates))
                }
            }
        } else if (state.appsWithUpdates.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.weight(1f))

                Icon(
                    painter = painterResource(R.drawable.ic_check_circle_24px),
                    contentDescription = null,
                    modifier = Modifier.size(80.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.size(16.dp))
                Text(
                    stringResource(R.string.all_apps_updated),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                Spacer(modifier = Modifier.weight(1f))
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        stringResource(R.string.available_updates, state.appsWithUpdates.size),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                items(state.appsWithUpdates, key = { it.packageName }) { app ->
                    UpdateAppCard(
                        app = app,
                        isDownloading = state.downloadingPackages.contains(app.packageName),
                        isInstalling = state.installingPackages.contains(app.packageName),
                        downloadProgress = state.downloadProgress[app.packageName] ?: 0,
                        onUpdateClick = { viewModel.downloadAndUpdateApp(context, app) },
                        onCancelClick = { viewModel.cancelDownload(app.packageName) },
                        onCardClick = { navController.navigate("app/${app.packageName}?platform=${context.catalogDeviceType()}") }
                    )
                }
            }
        }
    }
}

@Composable
fun UpdateAppCard(
    app: AppWithUpdates,
    isDownloading: Boolean,
    isInstalling: Boolean,
    downloadProgress: Int,
    onUpdateClick: () -> Unit,
    onCancelClick: () -> Unit,
    onCardClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .tvFocusOutline().clickable(onClick = onCardClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (app.iconUrl != null) {
                AppIcon(
                    app.iconUrl,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_android_24px),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = app.appName,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${app.installedVersionCode} → ${app.latestVersionCode}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
//                Text(
//                    text = "from ${app.installSource}",
//                    fontSize = 12.sp,
//                    color = MaterialTheme.colorScheme.secondary,
//                    maxLines = 1,
//                    overflow = TextOverflow.Ellipsis
//                )
                if (isDownloading) {
                    Spacer(modifier = Modifier.size(4.dp))
                    if (isInstalling) {
                        Text(stringResource(R.string.installing), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        InstallationProgressIndicator(Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(
                            progress = { downloadProgress / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (isDownloading) {
                FilledTonalIconButton( onClick = onCancelClick, enabled = !isInstalling, modifier = Modifier.tvFocusOutline()) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close_24px),
                        contentDescription = null
                    )
                }
            } else {
                FilledTonalButton(modifier = Modifier.tvFocusOutline(), onClick = onUpdateClick) {
                    Text(stringResource(R.string.update))
                }
            }
        }
    }
}
