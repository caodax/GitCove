package com.gitcove.app.ui.search

import androidx.lifecycle.viewModelScope
import com.gitcove.app.data.ApiResult
import com.gitcove.app.data.GitHubRepository
import com.gitcove.app.data.map
import com.gitcove.app.data.local.SearchHistoryDao
import com.gitcove.app.data.local.SearchHistoryEntity
import com.gitcove.app.data.remote.IssueDto
import com.gitcove.app.data.remote.RepositoryDto
import com.gitcove.app.data.remote.UserDto
import com.gitcove.app.ui.common.PagedListViewModel
import com.gitcove.app.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SearchItem {
    data class Repo(val repo: RepositoryDto) : SearchItem
    data class User(val user: UserDto) : SearchItem
    data class Issue(val issue: IssueDto) : SearchItem
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: GitHubRepository,
    private val historyDao: SearchHistoryDao
) : PagedListViewModel<SearchItem>() {

    val query = MutableStateFlow("")

    private val _tab = MutableStateFlow(0)
    val tab = _tab.asStateFlow()

    private val _searched = MutableStateFlow(false)
    val searched = _searched.asStateFlow()

    private var submittedQuery = ""

    val history: StateFlow<List<SearchHistoryEntity>> = historyDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onQueryChange(value: String) {
        query.value = value
        if (value.isBlank()) {
            cancelLoads()
            _searched.value = false
            submittedQuery = ""
            setState(UiState.Loading)
        }
    }

    fun submit() {
        val q = query.value.trim()
        if (q.isEmpty()) return
        submittedQuery = q
        _searched.value = true
        saveHistory(q)
        restartLoad()
    }

    fun selectTab(index: Int) {
        if (_tab.value == index) return
        _tab.value = index
        if (_searched.value && submittedQuery.isNotBlank()) {
            saveHistory(submittedQuery)
            restartLoad()
        }
    }

    fun applyHistory(entity: SearchHistoryEntity) {
        query.value = entity.query
        _tab.value = tabIndexOf(entity.type)
        submit()
    }

    fun deleteHistory(query: String) {
        viewModelScope.launch { historyDao.delete(query) }
    }

    fun clearHistory() {
        viewModelScope.launch { historyDao.clear() }
    }

    private fun restartLoad() {
        cancelLoads()
        setState(UiState.Loading)
        refresh()
    }

    private fun saveHistory(q: String) {
        val type = typeKey(_tab.value)
        viewModelScope.launch {
            historyDao.insert(
                SearchHistoryEntity(query = q, type = type, timestamp = System.currentTimeMillis())
            )
        }
    }

    override suspend fun fetchPage(page: Int): ApiResult<List<SearchItem>> {
        val q = submittedQuery
        if (q.isBlank()) return ApiResult.Ok(emptyList())
        return when (_tab.value) {
            1 -> repository.searchUsers(q, page).map { list -> list.map { SearchItem.User(it) } }
            2 -> repository.searchIssues(q, page).map { list -> list.map { SearchItem.Issue(it) } }
            else -> repository.searchRepositories(q, sort = null, page = page)
                .map { list -> list.map { SearchItem.Repo(it) } }
        }
    }

    private fun typeKey(tabIndex: Int): String = when (tabIndex) {
        1 -> "user"
        2 -> "issue"
        else -> "repo"
    }

    private fun tabIndexOf(type: String): Int = when (type) {
        "user" -> 1
        "issue" -> 2
        else -> 0
    }
}
