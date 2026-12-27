package tech.stpnk.openstore.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import tech.stpnk.openstore.R
import tech.stpnk.openstore.data.repository.UpdateExclusions
import tech.stpnk.openstore.internal.catalogDeviceType
import tech.stpnk.openstore.ui.components.AppIcon
import tech.stpnk.openstore.ui.components.OnResumeEffect
import tech.stpnk.openstore.ui.components.tvFocusOutline

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExclusionsScreen(navController: NavController) {
    val context = LocalContext.current
    val exclusions = remember { UpdateExclusions(context) }
    var entries by remember { mutableStateOf(exclusions.entries()) }
    OnResumeEffect { entries = exclusions.entries() }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.update_exclusions)) },
            navigationIcon = {
                IconButton(onClick = { navController.popBackStack() }, modifier = Modifier.tvFocusOutline()) {
                    Icon(painterResource(R.drawable.ic_arrow_back_24px), stringResource(R.string.back_button_desc))
                }
            }
        )
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Text(stringResource(R.string.update_exclusions_description), Modifier.padding(vertical = 8.dp)) }
            if (entries.isEmpty()) {
                item { Text(stringResource(R.string.no_update_exclusions), Modifier.padding(vertical = 16.dp)) }
            }
            items(entries, key = { it.packageName }) { app ->
                Card(
                    onClick = { navController.navigate("app/${app.packageName}?platform=${context.catalogDeviceType()}") },
                    modifier = Modifier.fillMaxWidth().tvFocusOutline()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (app.iconUrl != null) {
                            AppIcon(app.iconUrl, Modifier.size(48.dp))
                        } else Icon(painterResource(R.drawable.ic_android_24px), null, Modifier.size(48.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(app.packageName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(
                            onClick = { exclusions.remove(app.packageName); entries = exclusions.entries() },
                            modifier = Modifier.tvFocusOutline()
                        ) {
                            Icon(painterResource(R.drawable.ic_close_24px), stringResource(R.string.remove_update_exclusion))
                        }
                    }
                }
            }
        }
    }
}
