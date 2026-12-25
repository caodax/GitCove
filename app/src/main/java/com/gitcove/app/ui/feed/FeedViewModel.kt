package com.gitcove.app.ui.feed

import androidx.lifecycle.viewModelScope
import com.gitcove.app.data.ApiResult
import com.gitcove.app.data.GitHubRepository
import com.gitcove.app.data.local.TokenStore
import com.gitcove.app.data.remote.ErrorMapper
import com.gitcove.app.data.remote.EventDto
import com.gitcove.app.ui.common.PagedListViewModel
import com.gitcove.app.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val repository: GitHubRepository,
    private val tokenStore: TokenStore,
    private val errorMapper: ErrorMapper
) : PagedListViewModel<EventDto>() {

    val loggedIn: StateFlow<Boolean> = tokenStore.token
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, tokenStore.currentToken() != null)

    init {
        viewModelScope.launch {
            tokenStore.token.collect { token ->
                if (token == null) {
                    cancelLoads()
                    setState(UiState.Loading)
                } else {
                    refresh()
                }
            }
        }
    }

    override suspend fun fetchPage(page: Int): ApiResult<List<EventDto>> {
        if (tokenStore.currentToken() == null) return ApiResult.Error(errorMapper.loginRequired())
        return repository.getFeed(page)
    }
}
