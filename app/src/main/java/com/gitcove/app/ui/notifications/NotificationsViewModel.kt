package com.gitcove.app.ui.notifications

import android.content.Context
import androidx.lifecycle.viewModelScope
import com.gitcove.app.R
import com.gitcove.app.data.ApiResult
import com.gitcove.app.data.GitHubRepository
import com.gitcove.app.data.local.TokenStore
import com.gitcove.app.data.remote.ErrorMapper
import com.gitcove.app.data.remote.NotificationDto
import com.gitcove.app.ui.common.PagedListViewModel
import com.gitcove.app.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface NotificationTarget {
    data class Issue(val owner: String, val repo: String, val number: Int) : NotificationTarget
    data class Repo(val owner: String, val repo: String) : NotificationTarget
}

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repository: GitHubRepository,
    private val tokenStore: TokenStore,
    private val errorMapper: ErrorMapper,
    @ApplicationContext private val context: Context
) : PagedListViewModel<NotificationDto>() {

    private val _showAll = MutableStateFlow(true)
    val showAll = _showAll.asStateFlow()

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

    fun setShowAll(showAll: Boolean) {
        if (_showAll.value == showAll) return
        _showAll.value = showAll
        cancelLoads()
        setState(UiState.Loading)
        refresh()
    }

    override suspend fun fetchPage(page: Int): ApiResult<List<NotificationDto>> {
        if (tokenStore.currentToken() == null) return ApiResult.Error(errorMapper.loginRequired())
        return repository.getNotifications(_showAll.value, page)
    }

    fun openNotification(notification: NotificationDto) {
        if (!notification.unread) return
        updateList { list ->
            list.map { if (it.id == notification.id) it.copy(unread = false) else it }
        }
        viewModelScope.launch {
            val result = repository.markNotificationRead(notification.id)
            if (result is ApiResult.Error) {
                emitMessage(result.error.message)
            }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            when (val result = repository.markAllNotificationsRead()) {
                is ApiResult.Ok -> {
                    updateList { list -> list.map { it.copy(unread = false) } }
                    emitMessage(context.getString(R.string.notify_mark_all_success))
                }
                is ApiResult.Error -> emitMessage(result.error.message)
            }
        }
    }

    fun targetOf(notification: NotificationDto): NotificationTarget? {
        val fullName = notification.repository.full_name
        val owner = if (fullName.contains("/")) {
            fullName.substringBefore("/")
        } else {
            notification.repository.owner?.login ?: ""
        }
        val repo = if (fullName.contains("/")) {
            fullName.substringAfter("/")
        } else {
            notification.repository.name
        }
        if (owner.isBlank() || repo.isBlank()) return null

        val type = notification.subject.type
        val url = notification.subject.url
        if ((type == "Issue" || type == "PullRequest") && !url.isNullOrBlank()) {
            val number = url.substringAfterLast("/").toIntOrNull()
            if (number != null) return NotificationTarget.Issue(owner, repo, number)
        }
        return NotificationTarget.Repo(owner, repo)
    }
}
