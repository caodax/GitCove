package com.gitcove.app.ui.home

import androidx.lifecycle.viewModelScope
import com.gitcove.app.data.ApiResult
import com.gitcove.app.data.GitHubRepository
import com.gitcove.app.data.remote.RepositoryDto
import com.gitcove.app.ui.common.PagedListViewModel
import com.gitcove.app.ui.common.UiState
import com.gitcove.app.ui.common.daysAgo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: GitHubRepository
) : PagedListViewModel<RepositoryDto>() {

    private val _tab = MutableStateFlow(0)
    val tab = _tab.asStateFlow()

    private val _language = MutableStateFlow<String?>(null)
    val language = _language.asStateFlow()

    init {
        viewModelScope.launch {
            val cached = repository.loadCachedRepositories(cacheKey(_tab.value, _language.value))
            if (!cached.isNullOrEmpty()) {
                setState(UiState.Success(data = cached, endReached = true))
            }
            refresh()
        }
    }

    fun selectTab(index: Int) {
        if (_tab.value == index) return
        _tab.value = index
        reload()
    }

    fun selectLanguage(language: String?) {
        if (_language.value == language) return
        _language.value = language
        reload()
    }

    private fun reload() {
        cancelLoads()
        setState(UiState.Loading)
        refresh()
    }

    override suspend fun fetchPage(page: Int): ApiResult<List<RepositoryDto>> {
        val tabIndex = _tab.value
        val selectedLanguage = _language.value
        val result = repository.searchRepositories(
            query = buildQuery(tabIndex, selectedLanguage),
            sort = "stars",
            page = page
        )
        if (result is ApiResult.Ok && page == 1) {
            repository.saveCachedRepositories(cacheKey(tabIndex, selectedLanguage), result.data)
        }
        return result
    }

    private fun buildQuery(tabIndex: Int, language: String?): String {
        val base = if (tabIndex == 0) {
            // 热门：星标数超过 3 万
            "stars:>30000"
        } else {
            // 趋势：最近 30 天创建、且已有一定星标的新仓库
            "created:>${daysAgo(30)} stars:>20"
        }
        return if (language.isNullOrBlank()) base else "$base language:\"$language\""
    }

    private fun cacheKey(tabIndex: Int, language: String?): String =
        "home:$tabIndex:${language ?: "all"}"

    companion object {
        val LANGUAGES = listOf(
            "Kotlin", "Java", "Python", "JavaScript", "TypeScript",
            "Go", "Rust", "C++", "C#", "Swift", "Dart", "Ruby", "PHP"
        )
    }
}
