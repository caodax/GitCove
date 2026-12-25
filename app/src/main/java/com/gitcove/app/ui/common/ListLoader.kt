package com.gitcove.app.ui.common

import com.gitcove.app.data.ApiResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 通用分页加载器：维护 首屏加载 / 下拉刷新 / 加载更多 / 到底 / 失败提示 全套状态。
 */
class ListLoader<T>(
    private val scope: CoroutineScope,
    private val perPage: Int = 20,
    private val fetch: suspend (Int) -> ApiResult<List<T>>
) {
    private val _state = MutableStateFlow<UiState<List<T>>>(UiState.Loading)
    val state: StateFlow<UiState<List<T>>> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var page = 1
    private var job: Job? = null
    private var loadingMore = false

    fun setState(value: UiState<List<T>>) {
        _state.value = value
    }

    fun cancel() {
        job?.cancel()
        job = null
        loadingMore = false
    }

    fun reset() {
        cancel()
        page = 1
        _state.value = UiState.Loading
    }

    fun refresh() {
        if (job?.isActive == true) return
        loadingMore = false
        val previous = _state.value
        _state.value = if (previous is UiState.Success) {
            previous.copy(refreshing = true, loadingMore = false)
        } else {
            UiState.Loading
        }
        job = scope.launch {
            when (val result = fetch(1)) {
                is ApiResult.Ok -> {
                    page = 1
                    _state.value = if (result.data.isEmpty()) {
                        UiState.Empty
                    } else {
                        UiState.Success(data = result.data, endReached = result.data.size < perPage)
                    }
                }
                is ApiResult.Error -> {
                    if (previous is UiState.Success) {
                        _state.value = previous.copy(refreshing = false, loadingMore = false)
                        _messages.tryEmit(result.error.message)
                    } else {
                        _state.value = UiState.Error(
                            message = result.error.message,
                            rateLimited = result.error.rateLimited,
                            resetAtMillis = result.error.resetAtMillis
                        )
                    }
                }
            }
        }
    }

    fun loadMore() {
        val current = _state.value
        if (loadingMore || job?.isActive == true) return
        if (current !is UiState.Success || current.endReached) return
        loadingMore = true
        _state.value = current.copy(loadingMore = true)
        val nextPage = page + 1
        job = scope.launch {
            when (val result = fetch(nextPage)) {
                is ApiResult.Ok -> {
                    page = nextPage
                    val merged = current.data + result.data
                    _state.value = UiState.Success(data = merged, endReached = result.data.size < perPage)
                }
                is ApiResult.Error -> {
                    _state.value = current.copy(loadingMore = false)
                    _messages.tryEmit(result.error.message)
                }
            }
            loadingMore = false
        }
    }

    fun updateData(transform: (List<T>) -> List<T>) {
        val current = _state.value
        if (current is UiState.Success) {
            _state.value = current.copy(data = transform(current.data))
        }
    }

    fun emitMessage(message: String) {
        _messages.tryEmit(message)
    }
}
