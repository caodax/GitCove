package com.gitcove.app.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gitcove.app.data.ApiResult
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * 所有“一页一页加载”的页面 ViewModel 的公共父类，子类只需要实现 fetchPage。
 */
abstract class PagedListViewModel<T> : ViewModel() {

    private val loader = ListLoader<T>(viewModelScope, 20) { page -> fetchPage(page) }

    val state: StateFlow<UiState<List<T>>> get() = loader.state
    val messages: SharedFlow<String> get() = loader.messages

    protected abstract suspend fun fetchPage(page: Int): ApiResult<List<T>>

    fun refresh() = loader.refresh()
    fun loadMore() = loader.loadMore()

    protected fun setState(value: UiState<List<T>>) = loader.setState(value)
    protected fun cancelLoads() = loader.cancel()
    protected fun resetLoader() = loader.reset()
    protected fun updateList(transform: (List<T>) -> List<T>) = loader.updateData(transform)
    protected fun emitMessage(message: String) = loader.emitMessage(message)
}
