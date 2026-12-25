package com.gitcove.app.ui.account

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gitcove.app.R
import com.gitcove.app.data.ApiResult
import com.gitcove.app.data.GitHubRepository
import com.gitcove.app.data.local.TokenStore
import com.gitcove.app.data.remote.RepositoryDto
import com.gitcove.app.data.remote.UserDto
import com.gitcove.app.ui.common.ListLoader
import com.gitcove.app.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUi(
    val token: String? = null,
    val user: UserDto? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val rateLimited: Boolean = false,
    val resetAtMillis: Long = 0L,
    val loginError: String? = null
)

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val repository: GitHubRepository,
    private val tokenStore: TokenStore,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _auth = MutableStateFlow(AuthUi())
    val auth: StateFlow<AuthUi> = _auth.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val repos = ListLoader<RepositoryDto>(viewModelScope, 20) { page ->
        repository.getMyRepositories(page)
    }
    val starred = ListLoader<RepositoryDto>(viewModelScope, 20) { page ->
        repository.getStarredRepositories(page)
    }
    val followers = ListLoader<UserDto>(viewModelScope, 20) { page ->
        repository.getFollowers(_auth.value.user?.login ?: "", page)
    }
    val following = ListLoader<UserDto>(viewModelScope, 20) { page ->
        repository.getFollowing(_auth.value.user?.login ?: "", page)
    }

    init {
        viewModelScope.launch { repos.messages.collect { _messages.tryEmit(it) } }
        viewModelScope.launch { starred.messages.collect { _messages.tryEmit(it) } }
        viewModelScope.launch { followers.messages.collect { _messages.tryEmit(it) } }
        viewModelScope.launch { following.messages.collect { _messages.tryEmit(it) } }
        viewModelScope.launch {
            tokenStore.token.collect { token ->
                if (token == null) {
                    _auth.value = AuthUi()
                    repos.reset()
                    starred.reset()
                    followers.reset()
                    following.reset()
                } else if (_auth.value.token != token) {
                    _auth.value = AuthUi(token = token, loading = true)
                    loadMe()
                }
            }
        }
    }

    fun login(rawToken: String) {
        val token = rawToken.trim()
        if (token.isEmpty()) {
            _auth.update { it.copy(loginError = context.getString(R.string.login_invalid_empty)) }
            return
        }
        if (_auth.value.loading) return
        _auth.value = AuthUi(token = token, loading = true)
        tokenStore.save(token)
        loadMe()
    }

    fun retryProfile() {
        if (tokenStore.currentToken() == null) return
        _auth.update { it.copy(loading = true, error = null) }
        loadMe()
    }

    private fun loadMe() {
        viewModelScope.launch {
            when (val result = repository.getMe()) {
                is ApiResult.Ok -> {
                    _auth.update {
                        it.copy(
                            user = result.data,
                            loading = false,
                            error = null,
                            rateLimited = false,
                            resetAtMillis = 0L,
                            loginError = null
                        )
                    }
                    refreshAll()
                }
                is ApiResult.Error -> {
                    if (result.error.code == 401) {
                        tokenStore.clear()
                        _messages.tryEmit(result.error.message)
                    } else {
                        _auth.update {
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
        }
    }

    fun refreshAll() {
        repos.refresh()
        starred.refresh()
        followers.refresh()
        following.refresh()
    }

    fun ensureLoaded(tabIndex: Int) {
        val loader = when (tabIndex) {
            0 -> repos
            1 -> starred
            2 -> followers
            else -> following
        }
        if (loader.state.value is UiState.Loading) loader.refresh()
    }
}
