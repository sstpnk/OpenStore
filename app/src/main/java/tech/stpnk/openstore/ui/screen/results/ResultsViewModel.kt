package tech.stpnk.openstore.ui.screen.results

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import tech.stpnk.openstore.R
import tech.stpnk.openstore.data.model.SearchResult
import tech.stpnk.openstore.di.AppModule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update

data class Platform(
    val label: Int,
    val value: String,
    val icon: Int
)
data class ResultsState(
    val selectedPlatform: Platform = Platform(R.string.mobile_label, "mobile", R.drawable.ic_mobile_24px),
)

class ResultsViewModel(private val query: String, private val television: Boolean) : ViewModel() {
    private val _state = MutableStateFlow(ResultsState(
        selectedPlatform = if (television) Platform(R.string.tv_label, "tv", R.drawable.ic_tv_gen_24px)
            else Platform(R.string.mobile_label, "mobile", R.drawable.ic_mobile_24px)
    ))
    val state: StateFlow<ResultsState> = _state.asStateFlow()
    @OptIn(ExperimentalCoroutinesApi::class)
    val searchFlow: Flow<PagingData<SearchResult>> = state.flatMapLatest {
        AppModule.searchRepository.search(query, it.selectedPlatform.value).flow
    }.cachedIn(viewModelScope)

    fun selectPlatform(newPlatform: Platform) {
        if (!television) _state.update { it.copy(selectedPlatform = newPlatform) }
    }

}

class ResultsViewModelFactory(
    private val query: String,
    private val television: Boolean
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ResultsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ResultsViewModel(query, television) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
