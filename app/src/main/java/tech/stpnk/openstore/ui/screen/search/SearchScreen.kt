package tech.stpnk.openstore.ui.screen.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import tech.stpnk.openstore.R
import tech.stpnk.openstore.ui.components.OnResumeEffect
import tech.stpnk.openstore.ui.components.tvFocusOutline
import tech.stpnk.openstore.ui.screen.updates.UpdatesContent
import tech.stpnk.openstore.ui.screen.updates.UpdatesViewModel
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(navController: NavController, updates: UpdatesViewModel) {
    val context = LocalContext.current
    val state by updates.state.collectAsState()
    var search by rememberSaveable { mutableStateOf("") }
    val submitSearch = {
        if (search.isNotBlank()) {
            navController.navigate("search/${URLEncoder.encode(search.trim(), "UTF-8")}")
        }
    }

    OnResumeEffect { updates.loadIfNeeded(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(
                        onClick = { updates.checkForUpdates(context) },
                        enabled = !state.isLoading && !state.isCheckingUpdates,
                        modifier = Modifier.tvFocusOutline()
                    ) {
                        Icon(painterResource(R.drawable.ic_refresh_24px), stringResource(R.string.check_updates))
                    }
                    IconButton(
                        onClick = { navController.navigate("settings") },
                        modifier = Modifier.tvFocusOutline()
                    ) {
                        Icon(painterResource(R.drawable.ic_settings_24px), stringResource(R.string.settings_title))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding).imePadding()) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(stringResource(R.string.search_title)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_search_24px), null) },
                trailingIcon = {
                    IconButton(
                        onClick = { submitSearch() },
                        enabled = search.isNotBlank(),
                        modifier = Modifier.tvFocusOutline()
                    ) {
                        Icon(painterResource(R.drawable.ic_search_24px), stringResource(R.string.search_title))
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).tvFocusOutline()
            )
            UpdatesContent(navController, updates, Modifier.weight(1f))
        }
    }
}
