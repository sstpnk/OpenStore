package tech.stpnk.openstore.data.updater

import com.google.gson.annotations.SerializedName
import tech.stpnk.openstore.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class GitHubRelease(
    @SerializedName("tag_name") val tagName: String,
    @SerializedName("prerelease") val prerelease: Boolean = false,
    @SerializedName("draft") val draft: Boolean = false,
    @SerializedName("body") val body: String?,
    @SerializedName("html_url") val htmlUrl: String,
    @SerializedName("assets") val assets: List<GitHubReleaseAsset>?
)

data class GitHubReleaseAsset(
    @SerializedName("name") val name: String,
    @SerializedName("browser_download_url") val browserDownloadUrl: String,
    @SerializedName("size") val size: Long?
)

data class AppUpdateInfo(
    val latestVersion: String,
    val releaseNotes: String?,
    val releaseUrl: String,
    val downloadUrl: String?
)

data class AppUpdateResult(
    val hasUpdate: Boolean,
    val info: AppUpdateInfo? = null,
    val error: String? = null
)

object AppUpdater {

    private const val GITHUB_API = "https://api.github.com/repos/sstpnk/OpenStore/releases/latest"
    private val client = okhttp3.OkHttpClient.Builder()
        .callTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    suspend fun checkForUpdate(): AppUpdateResult = withContext(Dispatchers.IO) {
        try {
            val request = okhttp3.Request.Builder()
                .url(GITHUB_API)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.code == 404) return@withContext AppUpdateResult(hasUpdate = false)
                if (!response.isSuccessful) {
                    return@withContext AppUpdateResult(hasUpdate = false, error = "HTTP ${response.code}")
                }

                val body = response.body?.string() ?: return@withContext AppUpdateResult(hasUpdate = false, error = "Empty response")

                val release = com.google.gson.Gson().fromJson(body, GitHubRelease::class.java)

                if (release.prerelease || release.draft) return@withContext AppUpdateResult(hasUpdate = false)

                val latestTag = release.tagName.removePrefix("v")
                val currentVersion = BuildConfig.VERSION_NAME.removePrefix("git-").removePrefix("v")

                val hasUpdate = compareVersions(latestTag, currentVersion) > 0

                if (!hasUpdate) {
                    return@withContext AppUpdateResult(hasUpdate = false)
                }

                val apkAsset = release.assets?.find { it.name.endsWith(".apk") }

                AppUpdateResult(
                    hasUpdate = true,
                    info = AppUpdateInfo(
                        latestVersion = release.tagName,
                        releaseNotes = release.body,
                        releaseUrl = release.htmlUrl,
                        downloadUrl = apkAsset?.browserDownloadUrl
                    )
                )
            }
        } catch (e: java.io.IOException) {
            AppUpdateResult(hasUpdate = false, error = e.message)
        } catch (e: com.google.gson.JsonParseException) {
            AppUpdateResult(hasUpdate = false, error = e.message)
        }
    }

    private fun compareVersions(v1: String, v2: String): Int {
        val parts1 = v1.split(".").map { it.toIntOrNull() ?: 0 }
        val parts2 = v2.split(".").map { it.toIntOrNull() ?: 0 }

        val maxLen = maxOf(parts1.size, parts2.size)
        for (i in 0 until maxLen) {
            val p1 = parts1.getOrElse(i) { 0 }
            val p2 = parts2.getOrElse(i) { 0 }
            if (p1 != p2) return p1 - p2
        }
        return 0
    }
}
