package tech.stpnk.openstore.ui.screen.updates

import android.content.Context
import android.content.SharedPreferences
import tech.stpnk.openstore.data.repository.UpdateExclusions
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import tech.stpnk.openstore.R
import tech.stpnk.openstore.data.model.AppUpdateRequestEntry
import tech.stpnk.openstore.di.AppModule
import tech.stpnk.openstore.internal.installer.ApkInstaller
import kotlinx.coroutines.CancellationException
import tech.stpnk.openstore.internal.catalogDeviceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class AppWithUpdates (
    val packageName: String,
    val appName: String,
    val installedVersionCode: Long,
    val installedVersionName: String,
    val iconUrl: String? = null,
    val latestVersionCode: Long? = null,
    val latestVersionName: String? = null,
    val appId: Int? = null,
    val installSource: String
)

data class UpdatesState(
    val isLoading: Boolean = false,
    val isCheckingUpdates: Boolean = false,
    val installedApps: List<AppUpdateRequestEntry> = emptyList(),
    val appsWithUpdates: List<AppWithUpdates> = emptyList(),
    val error: String? = null,
    val downloadingPackages: Set<String> = emptySet(),
    val installingPackages: Set<String> = emptySet(),
    val downloadProgress: Map<String, Int> = emptyMap(),
    val invalidDownloadedApkFiles: List<File>? = null,
    val invalidDownloadedAppPackage: String? = null,
    val invalidExpectedHash: String? = null,
    val invalidActualHash: String? = null
)

class UpdatesViewModel(private val apkInstaller: ApkInstaller) : ViewModel() {
    private val _state = MutableStateFlow(UpdatesState())
    val state: StateFlow<UpdatesState> = _state.asStateFlow()

    private var loadedSources: Triple<String?, Boolean, Set<String>>? = null
    private val exclusions = UpdateExclusions(apkInstaller.context)
    private val exclusionsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "packages") {
            val excluded = exclusions.packages
            excluded.forEach { cancelDownload(it) }
            _state.update { state -> state.copy(
                appsWithUpdates = state.appsWithUpdates.filterNot { it.packageName in excluded },
                downloadingPackages = state.downloadingPackages - excluded,
                installingPackages = state.installingPackages - excluded,
                downloadProgress = state.downloadProgress - excluded
            ) }
        }
    }

    init { exclusions.preferences.registerOnSharedPreferenceChangeListener(exclusionsListener) }

    override fun onCleared() {
        exclusions.preferences.unregisterOnSharedPreferenceChangeListener(exclusionsListener)
    }

    fun loadIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val sources = Triple(prefs.getString("updates_sources", DEFAULT_SOURCES), prefs.getBoolean("updates_check_all", false), exclusions.packages)
        if (loadedSources != sources) loadAndCheckUpdates(context)
    }

    private val cancelDownloads = mutableMapOf<String, () -> Unit>()

    companion object {
        private const val DEFAULT_SOURCES = "tech.stpnk.openstore;tech.stpnk.openstore.nightly;tech.stpnk.openstore.debug;dev.mi6e4ka.openstore;dev.mi6e4ka.openstore.nightly;dev.mi6e4ka.openstore.debug;ru.vk.store"
    }

    fun loadAndCheckUpdates(context: Context) {
        if (state.value.isLoading || state.value.isCheckingUpdates) return
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val requestedSources = Triple(prefs.getString("updates_sources", DEFAULT_SOURCES), prefs.getBoolean("updates_check_all", false), exclusions.packages)
        viewModelScope.launch {
            // Загружаем список приложений
            _state.update { it.copy(isLoading = true, error = null) }
            val installedApps = try {
                withContext(Dispatchers.IO) {
                    getInstalledApps(context)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "Unable to read installed applications", isLoading = false) }
                return@launch
            }
            _state.update { it.copy(installedApps = installedApps, isLoading = false) }

            loadedSources = requestedSources
            try {
                checkForUpdatesInternal(installedApps, context.catalogDeviceType())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isCheckingUpdates = false, error = e.message ?: "Unable to check updates") }
            }
        }
    }

    fun checkForUpdates(context: Context) {
        loadAndCheckUpdates(context)
    }

    private suspend fun checkForUpdatesInternal(installedApps: List<AppUpdateRequestEntry>, deviceType: String) {
        _state.update { it.copy(isCheckingUpdates = true, appsWithUpdates = emptyList()) }

        val rawUpdates = AppModule.searchRepository.getBatchUpdates(installedApps, deviceType)

        if (rawUpdates.isEmpty()) {
            _state.update {
                it.copy(
                    isCheckingUpdates = false,
                    appsWithUpdates = emptyList()
                )
            }
            return
        }

        val detailsUpdates = AppModule.searchRepository.getBatchItemDetails(rawUpdates.map {it.packageName}, deviceType)

        val detailsByPackageName = detailsUpdates.associateBy {it.packageName}
        val installedAppsByPackageName = installedApps.associateBy {it.packageName}

        val appsWithUpdates = rawUpdates.mapNotNull {
            if (exclusions.contains(it.packageName)) return@mapNotNull null
            val details = detailsByPackageName[it.packageName] ?: return@mapNotNull null
            val installedApp = installedAppsByPackageName[it.packageName] ?: return@mapNotNull null
            AppWithUpdates(
                packageName = it.packageName,
                appName = it.appName,
                installedVersionCode = installedApp.versionCode,
                installedVersionName = installedApp.versionName,
                iconUrl = details.iconUrl,
                latestVersionCode = details.versionCode,
                latestVersionName = "?",
                appId = it.appId,
                installSource = installedApp.installSource
            )
        }

        _state.update {
            it.copy(
                isCheckingUpdates = false,
                appsWithUpdates = appsWithUpdates
            )
        }
    }

    fun downloadAndUpdateApp(context: Context, app: AppWithUpdates) {
        if (app.appId == null || exclusions.contains(app.packageName)) return

        viewModelScope.launch {
            _state.update {
                it.copy(
                    downloadingPackages = it.downloadingPackages + app.packageName,
                    downloadProgress = it.downloadProgress + (app.packageName to 0)
                )
            }

            try {
                val appFiles = withContext(Dispatchers.IO) {
                    AppModule.searchRepository.getAppFiles(
                        app.appId,
                        firstInstall = false,
                        supportedAbis = Build.SUPPORTED_ABIS.toList(),
                        withoutSplits = false,
                        deviceType = context.catalogDeviceType()
                    )
                }

                cancelDownloads[app.packageName] = apkInstaller.downloadFilesWithProgress(
                    appFiles,
                    onProgress = { percent, _, _ ->
                        _state.update {
                            it.copy(downloadProgress = it.downloadProgress + (app.packageName to percent))
                        }
                    },
                    onSuccess = { apkFiles ->
                        installApp(context, app.packageName, apkFiles)
                    },
                    onError = { error ->
                        handleError(context, app.packageName, error)
                    },
                    onCancel = {
                        _state.update {
                            it.copy(
                                downloadingPackages = it.downloadingPackages - app.packageName,
                                downloadProgress = it.downloadProgress - app.packageName
                            )
                        }
                    },
                    onInvalidHash = { apkFiles, expectedHash, actualHash ->
                        _state.update {
                            it.copy(
                                downloadingPackages = it.downloadingPackages - app.packageName,
                                downloadProgress = it.downloadProgress - app.packageName,
                                invalidDownloadedApkFiles = apkFiles,
                                invalidDownloadedAppPackage = app.packageName,
                                invalidExpectedHash = expectedHash,
                                invalidActualHash = actualHash
                            )
                        }
                    }
                )
            } catch (e: Exception) {
                handleError(context, app.packageName, e)
            }
        }
    }

    internal fun installApp(context: Context, packageName: String, apkFiles: List<File>) {
        if (exclusions.contains(packageName)) {
            _state.update { it.copy(
                downloadingPackages = it.downloadingPackages - packageName,
                installingPackages = it.installingPackages - packageName,
                downloadProgress = it.downloadProgress - packageName
            ) }
            return
        }
        _state.update { it.copy(
            downloadingPackages = it.downloadingPackages + packageName,
            installingPackages = it.installingPackages + packageName
        ) }
        apkInstaller.installApp(
            packageName = packageName,
            apkFiles = apkFiles,
            onSessionFinished = { success ->
                _state.update {
                    it.copy(
                        downloadingPackages = it.downloadingPackages - packageName,
                        installingPackages = it.installingPackages - packageName,
                        downloadProgress = it.downloadProgress - packageName,
                        appsWithUpdates = if (success) {
                            it.appsWithUpdates.filter { app -> app.packageName != packageName }
                        } else it.appsWithUpdates
                    )
                }
                if (success) {
                    apkInstaller.cleanApkFiles(apkFiles.map { it.name })
                }
            },
            onError = { error ->
                handleError(context, packageName, error)
            }
        )
    }

    private fun handleError(context: Context, packageName: String, error: Throwable) {
        if (error.message?.contains("Failed to allocate") == true) {
            Toast.makeText(context, R.string.insufficient_memory, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, R.string.loading_error, Toast.LENGTH_SHORT).show()
        }
        _state.update {
            it.copy(
                downloadingPackages = it.downloadingPackages - packageName,
                installingPackages = it.installingPackages - packageName,
                downloadProgress = it.downloadProgress - packageName
            )
        }
    }

    fun cancelDownload(packageName: String) {
        if (packageName in state.value.installingPackages) return
        cancelDownloads[packageName]?.invoke()
        cancelDownloads.remove(packageName)
    }

    fun retryDownloadAfterInvalid(context: Context) {
        val packageName = state.value.invalidDownloadedAppPackage ?: return
        _state.update {
            it.copy(
                invalidDownloadedAppPackage = null,
                invalidDownloadedApkFiles = null,
                invalidExpectedHash = null,
                invalidActualHash = null
            )
        }
        val app = state.value.appsWithUpdates.find { it.packageName == packageName } ?: return
        downloadAndUpdateApp(context, app)
    }

    fun installAsIsAfterInvalid(context: Context) {
        val packageName = state.value.invalidDownloadedAppPackage ?: return
        val apkFiles = state.value.invalidDownloadedApkFiles ?: return
        _state.update {
            it.copy(
                invalidDownloadedAppPackage = null,
                invalidDownloadedApkFiles = null,
                invalidExpectedHash = null,
                invalidActualHash = null
            )
        }
        installApp(context, packageName, apkFiles)
    }

    fun clearInvalidDownloadState() {
        _state.update {
            it.copy(
                invalidDownloadedAppPackage = null,
                invalidDownloadedApkFiles = null,
                invalidExpectedHash = null,
                invalidActualHash = null
            )
        }
    }

    private fun getInstalledApps(context: Context): List<AppUpdateRequestEntry> {
        val pm = context.packageManager
        val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(0)
        }

        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

        val allowedSources = prefs.getString("updates_sources", DEFAULT_SOURCES)?.split(";") ?: listOf()
        val allowAllSources = prefs.getBoolean("updates_check_all", false)

        return packages
            .filter { !exclusions.contains(it.packageName) && !isSystemApp(it) && (allowAllSources || allowedSources.contains(getInstallSource(pm, it.packageName))) }
            .map { packageInfo ->
                val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    packageInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    packageInfo.versionCode.toLong()
                }
                println("package "+packageInfo.packageName+" from "+getInstallSource(pm, packageInfo.packageName))
                AppUpdateRequestEntry(
                    packageName = packageInfo.packageName,
                    appName = pm.getApplicationLabel(packageInfo.applicationInfo!!).toString(),
                    versionCode = versionCode,
                    versionName = packageInfo.versionName ?: "Unknown",
                    installSource = getInstallSource(pm, packageInfo.packageName)
                )
            }
    }

    private fun isSystemApp(packageInfo: PackageInfo): Boolean {
        return (packageInfo.applicationInfo?.flags?.and(ApplicationInfo.FLAG_SYSTEM) ?: 0) != 0
    }

    private fun getInstallSource(pm: PackageManager, packageName: String): String {
        val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } catch (e: Exception) {
                null
            }
        } else {
            @Suppress("DEPRECATION")
            pm.getInstallerPackageName(packageName)
        }
        return installer ?: "null"
    }
}
