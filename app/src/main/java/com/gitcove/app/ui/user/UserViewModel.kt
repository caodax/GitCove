package com.gitcove.app.ui.user

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gitcove.app.data.ApiResult
import com.gitcove.app.data.GitHubRepository
import com.gitcove.app.data.remote.RepositoryDto
import com.gitcove.app.data.remote.UserDto
import com.gitcove.app.ui.common.ListLoader
import com.gitcove.app.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UserProfileState(
    val loading: Boolean = true,
    val error: String? = null,
    val rateLimited: Boolean = false,
    val resetAtMillis: Long = 0L,
    val user: UserDto? = null
)

@HiltViewModel
class UserViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: GitHubRepository
) : ViewModel() {

    val login: String = savedStateHandle.get<String>("login") ?: ""

    private val _profile = MutableStateFlow(UserProfileState())
    val profile: StateFlow<UserProfileState> = _profile.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val repos = ListLoader<RepositoryDto>(viewModelScope, 20) { page ->
        repository.getUserRepositories(login, page)
    }
    val followers = ListLoader<UserDto>(viewModelScope, 20) { page ->
        repository.getFollowers(login, page)
    }
    val following = ListLoader<UserDto>(viewModelScope, 20) { page ->
        repository.getFollowing(login, page)
    }

    init {
        viewModelScope.launch { repos.messages.collect { _messages.tryEmit(it) } }
        viewModelScope.launch { followers.messages.collect { _messages.tryEmit(it) } }
        viewModelScope.launch { following.messages.collect { _messages.tryEmit(it) } }
        load()
    }

    fun load() {
        if (login.isBlank()) {
            _profile.update { it.copy(loading = false, error = "") }
            return
        }
        _profile.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.getUser(login)) {
                is ApiResult.Ok -> {
                    _profile.update {
                        it.copy(
                            loading = false,
                            user = result.data,
                            error = null,
                            rateLimited = false,
                            resetAtMillis = 0L
                        )
                    }
                    repos.refresh()
                    followers.refresh()
                    following.refresh()
                }
                is ApiResult.Error -> _profile.update {
                    it.copy(
                        loading = false,
                        error = result.error.message,
                        rateLimited = result.error.rateLimited,
                        resetAtMillis = result.error.resetAtMillis
                    )
                }
            }
        }
    }

    fun ensureLoaded(tabIndex: Int) {
        val loader = when (tabIndex) {
            0 -> repos
            1 -> followers
            else -> following
        }
        if (loader.state.value is UiState.Loading) loader.refresh()
    }
}
