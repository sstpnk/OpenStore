package tech.stpnk.openstore

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import tech.stpnk.openstore.ui.components.tvFocusOutline
import tech.stpnk.openstore.R
import tech.stpnk.openstore.data.updater.AppUpdater
import tech.stpnk.openstore.ui.screen.details.DetailsScreen
import tech.stpnk.openstore.ui.screen.results.ResultsScreen
import tech.stpnk.openstore.ui.screen.reviews.ReviewsScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import tech.stpnk.openstore.internal.installer.ApkInstaller
import tech.stpnk.openstore.ui.screen.updates.UpdatesViewModel
import tech.stpnk.openstore.ui.screen.updates.UpdatesViewModelFactory
import tech.stpnk.openstore.ui.screen.search.SearchScreen
import tech.stpnk.openstore.ui.screen.settings.ExclusionsScreen
import tech.stpnk.openstore.ui.screen.settings.SettingsScreen
import tech.stpnk.openstore.internal.catalogDeviceType
import tech.stpnk.openstore.ui.theme.AppTheme
import tech.stpnk.openstore.di.AppModule

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        createNotificationChannel()
        val cacheDir = externalCacheDir ?: cacheDir
        cacheDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.endsWith(".apk", ignoreCase = true)) {
                file.delete()
                println("CacheCleaner" + "Удален: ${file.name}")
            }
        }
        val imageLoader = ImageLoader.Builder(this)
            .okHttpClient { AppModule.okHttpClient }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(10L * 1024 * 1024)
                    .build()
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizeBytes(10 * 1024 * 1024)
                    .build()
            }
            .networkCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .build()
        Coil.setImageLoader(imageLoader)
        setContent {
            AppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    val duration = 300
                    val easing = FastOutSlowInEasing

                    val context = LocalContext.current
                    val updates: UpdatesViewModel = viewModel(
                        factory = UpdatesViewModelFactory(ApkInstaller(context.applicationContext))
                    )
                    var showUpdateDialog by remember { mutableStateOf(false) }
                    var updateInfo by remember { mutableStateOf<tech.stpnk.openstore.data.updater.AppUpdateInfo?>(null) }

                    LaunchedEffect(Unit) {
                        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
                        val checkUpdates = prefs.getBoolean("check_openstore_updates", true)
                        if (checkUpdates) {
                            val result = AppUpdater.checkForUpdate()
                            if (result.hasUpdate) {
                                updateInfo = result.info
                                showUpdateDialog = true
                            }
                        }
                    }

                    if (showUpdateDialog && updateInfo != null) {
                        AlertDialog(
                            onDismissRequest = { showUpdateDialog = false },
                            title = { Text(stringResource(R.string.update_available_title)) },
                            text = {
                                Text(
                                    stringResource(
                                        R.string.update_available_message,
                                        updateInfo!!.latestVersion,
                                        BuildConfig.VERSION_NAME
                                    )
                                )
                            },
                            confirmButton = {
                                TextButton( onClick = {
                                    val url = updateInfo!!.downloadUrl ?: updateInfo!!.releaseUrl
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    try {
                                        context.startActivity(intent)
                                    } catch (_: android.content.ActivityNotFoundException) {
                                        android.widget.Toast.makeText(context, R.string.no_browser, android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                    showUpdateDialog = false
                                }, modifier = Modifier.tvFocusOutline()) {
                                    Text(stringResource(R.string.update_download))
                                }
                            },
                            dismissButton = {
                                TextButton( onClick = { showUpdateDialog = false }, modifier = Modifier.tvFocusOutline()) {
                                    Text(stringResource(R.string.update_later))
                                }
                            }
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = "search",
                        enterTransition = {
                            slideInHorizontally(
                                initialOffsetX = { (it * 0.1f).toInt() },
                                animationSpec = tween(duration, easing = easing)
                            ) + fadeIn(animationSpec = tween(duration))
                        },
                        exitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { -(it * 0.1f).toInt() },
                                animationSpec = tween(duration, easing = easing)
                            ) + fadeOut(animationSpec = tween(duration))
                        },
                        popEnterTransition = {
                            slideInHorizontally(
                                initialOffsetX = { -(it * 0.1f).toInt() },
                                animationSpec = tween(duration, easing = easing)
                            ) + fadeIn(animationSpec = tween(duration))
                        },
                        popExitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { (it * 0.1f).toInt() },
                                animationSpec = tween(duration, easing = easing)
                            ) + fadeOut(animationSpec = tween(duration))
                        }
                    ) {
                        composable("search") {
                            SearchScreen(navController, updates)
                        }
                        composable("search/{query}") {
                            val query = it.arguments?.getString("query") ?: ""
                            ResultsScreen(query = query, navController = navController)
                        }
                        composable("app/{appId}?platform={platform}", deepLinks = listOf(
                            navDeepLink { uriPattern = "https://www.rustore.ru/catalog/app/{appId}" },
                            navDeepLink { uriPattern = "https://apps.rustore.ru/app/{appId}" },
                            navDeepLink { uriPattern = "https://www.rustore.ru/instruction?appName={appName}&utm_campaign={appId}" }
                        )) { backStackEntry ->
                            val itemId = backStackEntry.arguments?.getString("appId") ?: ""
                            val platform = if (context.catalogDeviceType() == "tv") "tv"
                                else backStackEntry.arguments?.getString("platform") ?: "mobile"
                            AnimatedVisibility(
                                visible = true,
                                enter = slideInHorizontally(initialOffsetX = { 1000 }) + fadeIn(),
                                exit = slideOutHorizontally(targetOffsetX = { -1000 }) + fadeOut()
                            ) {
                                DetailsScreen(itemId = itemId, appPlatform=platform, navController = navController)
                            }
                        }
                        composable("app/{packageName}/reviews") {
                            val packageName = it.arguments?.getString("packageName") ?: ""
                            ReviewsScreen(packageName = packageName, navController = navController)
                        }
                        composable("exclusions") {
                            ExclusionsScreen(navController)
                        }
                        composable("settings", deepLinks = listOf(
                            navDeepLink { uriPattern = "openstore://settings" }
                        )) {
                            SettingsScreen(navController = navController, updatesViewModel = updates)
                        }
                    }
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "openstore_download_channel",
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_description)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
}
