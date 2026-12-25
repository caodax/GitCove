package com.gitcove.app.ui.issues

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gitcove.app.data.ApiResult
import com.gitcove.app.data.GitHubRepository
import com.gitcove.app.data.remote.CommentDto
import com.gitcove.app.data.remote.IssueDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class IssueDetailState(
    val loading: Boolean = true,
    val error: String? = null,
    val rateLimited: Boolean = false,
    val resetAtMillis: Long = 0L,
    val issue: IssueDto? = null,
    val number: Int = 0,
    val comments: List<CommentDto> = emptyList(),
    val commentsPage: Int = 0,
    val commentsEnd: Boolean = false,
    val commentsLoading: Boolean = false,
    val commentsLoadingMore: Boolean = false,
    val commentsError: String? = null
)

@HiltViewModel
class IssueDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: GitHubRepository
) : ViewModel() {

    private val owner: String = savedStateHandle.get<String>("owner") ?: ""
    private val repoName: String = savedStateHandle.get<String>("repo") ?: ""
    private val number: Int = savedStateHandle.get<Int>("number") ?: 0

    private val _state = MutableStateFlow(IssueDetailState(number = number))
    val state: StateFlow<IssueDetailState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update {
            it.copy(
                loading = true,
                error = null,
                rateLimited = false,
                resetAtMillis = 0L,
                comments = emptyList(),
                commentsPage = 0,
                commentsEnd = false,
                commentsError = null,
                commentsLoading = false,
                commentsLoadingMore = false
            )
        }
        viewModelScope.launch {
            when (val result = repository.getIssue(owner, repoName, number)) {
                is ApiResult.Ok -> {
                    _state.update { it.copy(loading = false, issue = result.data) }
                    loadComments(reset = true)
                }
                is ApiResult.Error -> _state.update {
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

    fun loadMoreComments() = loadComments(reset = false)

    fun retryComments() = loadComments(reset = true)

    private fun loadComments(reset: Boolean) {
        val snapshot = _state.value
        if (!reset && (snapshot.commentsEnd || snapshot.commentsLoadingMore)) return
        val nextPage = if (reset) 1 else snapshot.commentsPage + 1
        _state.update {
            it.copy(
                commentsLoading = reset,
                commentsLoadingMore = !reset,
                commentsError = null
            )
        }
        viewModelScope.launch {
            when (val result = repository.getIssueComments(owner, repoName, number, nextPage)) {
                is ApiResult.Ok -> {
                    val existing = if (reset) emptyList() else _state.value.comments
                    val merged = existing + result.data
                    _state.update {
                        it.copy(
                            comments = merged,
                            commentsPage = nextPage,
                            commentsEnd = result.data.size < 20,
                            commentsLoading = false,
                            commentsLoadingMore = false,
                            commentsError = null
                        )
                    }
                }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        commentsLoading = false,
                        commentsLoadingMore = false,
                        commentsError = result.error.message
                    )
                }
            }
        }
    }
}
