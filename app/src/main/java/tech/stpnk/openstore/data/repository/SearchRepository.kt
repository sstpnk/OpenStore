package tech.stpnk.openstore.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import tech.stpnk.openstore.BuildConfig
import tech.stpnk.openstore.data.api.ApiClient
import tech.stpnk.openstore.data.model.AppCommentsComments
import tech.stpnk.openstore.data.model.AppRatingResponseBody
import tech.stpnk.openstore.data.model.AppUpdateRequest
import tech.stpnk.openstore.data.model.AppUpdateRequestEntry
import tech.stpnk.openstore.data.model.AppUpdateResponseEntry
import tech.stpnk.openstore.data.model.BatchItemDetailsRequest
import tech.stpnk.openstore.data.model.DownloadLinkRequest
import tech.stpnk.openstore.data.model.DownloadLinkResponseItem
import tech.stpnk.openstore.data.model.ItemDetails
import tech.stpnk.openstore.data.model.SearchResult
import tech.stpnk.openstore.data.model.ShortItemDetails
import tech.stpnk.openstore.data.paging.SearchPagingSource

class SearchRepository {
    private val apiService = ApiClient.service

    fun search(query: String, deviceType : String): Pager<Int, SearchResult> {
        return Pager(
            config = PagingConfig(
                pageSize = 20,
                initialLoadSize = 20,
                enablePlaceholders = false
            ),
            pagingSourceFactory = { SearchPagingSource(apiService, query, deviceType) }
        )
    }

    suspend fun getItemDetails(packageName: String, deviceType: String): ItemDetails {
        return apiService.getItemDetails(deviceType, packageName).body
    }

    suspend fun getAppFiles(id: Int, firstInstall: Boolean, supportedAbis: List<String>, withoutSplits: Boolean, deviceType: String): List<DownloadLinkResponseItem> {
        val req = DownloadLinkRequest(
            appId = id,
            firstInstall = firstInstall,
            screenDensity = 420,
            sdkVersion = BuildConfig.CLIENT_SDK_VERSION,
            withoutSplits = withoutSplits,
            supportedAbis = supportedAbis
        )
        return  apiService.getAppDownloadLink(deviceType, req).downloadUrls
    }

    suspend fun getAppRating(packageName: String): AppRatingResponseBody {
        return apiService.getAppRating(packageName).body
    }

    suspend fun getAppComments(packageName: String, pageSize: Int, sortBy: String): List<AppCommentsComments> {
        return apiService.getAppComments(packageName, pageSize = pageSize, sortBy = sortBy).body.content
    }

    suspend fun getBatchUpdates(apps: List<AppUpdateRequestEntry>, deviceType: String): List<AppUpdateResponseEntry> {
        return apiService.getBatchUpdates(deviceType, AppUpdateRequest(content = apps)).body.content
    }

    suspend fun getBatchItemDetails(packageNames: List<String>, deviceType: String) : List<ShortItemDetails> {
        return apiService.getBatchItemDetails(deviceType = deviceType, request = BatchItemDetailsRequest(packageNames = packageNames))
    }
}
