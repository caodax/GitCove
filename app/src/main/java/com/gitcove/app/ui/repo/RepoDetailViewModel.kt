package com.gitcove.app.ui.repo

import android.content.Context
import android.util.Base64
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gitcove.app.R
import com.gitcove.app.data.ApiResult
import com.gitcove.app.data.GitHubRepository
import com.gitcove.app.data.local.TokenStore
import com.gitcove.app.data.remote.CommitDto
import com.gitcove.app.data.remote.ContentItem
import com.gitcove.app.data.remote.ErrorMapper
import com.gitcove.app.data.remote.IssueDto
import com.gitcove.app.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OpenedFile(
    val name: String,
    val path: String,
    val loading: Boolean = true,
    val content: String = "",
    val message: String? = null
)

data class RepoDetailState(
    val loading: Boolean = true,
    val error: String? = null,
    val rateLimited: Boolean = false,
    val resetAtMillis: Long = 0L,
    val repo: com.gitcove.app.data.remote.RepositoryDto? = null,
    val readmeLoading: Boolean = true,
    val readmeHtml: String? = null,
    val readmeFound: Boolean = true,
    val readmeError: String? = null,
    val languages: List<Pair<String, Long>> = emptyList(),
    val branches: List<String> = emptyList(),
    val branch: String? = null,
    val tab: Int = 0,
    val path: String = "",
    val files: UiState<List<ContentItem>> = UiState.Loading,
    val commits: UiState<List<CommitDto>> = UiState.Loading,
    val commitsPage: Int = 1,
    val commitsEnd: Boolean = false,
    val commitsLoadingMore: Boolean = false,
    val issues: UiState<List<IssueDto>> = UiState.Loading,
    val issuesPage: Int = 1,
    val issuesEnd: Boolean = false,
    val issuesLoadingMore: Boolean = false,
    val issuesOpenOnly: Boolean = true,
    val starred: Boolean = false,
    val watching: Boolean = false,
    val busy: Boolean = false,
    val openedFile: OpenedFile? = null
)

@HiltViewModel
class RepoDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: GitHubRepository,
    private val tokenStore: TokenStore,
    private val errorMapper: ErrorMapper,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val owner: String = savedStateHandle.get<String>("owner") ?: ""
    private val repoName: String = savedStateHandle.get<String>("repo") ?: ""

    private val _state = MutableStateFlow(RepoDetailState())
    val state: StateFlow<RepoDetailState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    // 子请求 Job：快速切换仓库/分支时取消旧请求，避免旧响应覆盖新状态
    private var readmeJob: Job? = null
    private var languagesJob: Job? = null
    private var branchesJob: Job? = null
    private var filesJob: Job? = null
    private var fileJob: Job? = null
    private var commitsJob: Job? = null
    private var issuesJob: Job? = null

    private fun cancelSubJobs() {
        readmeJob?.cancel()
        languagesJob?.cancel()
        branchesJob?.cancel()
        filesJob?.cancel()
        fileJob?.cancel()
        commitsJob?.cancel()
        issuesJob?.cancel()
    }

    init {
        load()
    }

    fun load() {
        cancelSubJobs()
        _state.value = RepoDetailState()
        viewModelScope.launch {
            when (val result = repository.getRepository(owner, repoName)) {
                is ApiResult.Ok -> {
                    val repo = result.data
                    _state.update {
                        it.copy(loading = false, repo = repo, branch = repo.default_branch)
                    }
                    loadReadme()
                    loadLanguages()
                    loadBranches()
                    if (tokenStore.currentToken() != null) {
                        checkStarred()
                        checkWatching()
                    }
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

    fun retry() = load()

    // ---------- README ----------

    private fun loadReadme() {
        readmeJob?.cancel()
        _state.update { it.copy(readmeLoading = true, readmeError = null) }
        readmeJob = viewModelScope.launch {
            when (val result = repository.getReadmeHtml(owner, repoName)) {
                is ApiResult.Ok -> _state.update {
                    it.copy(
                        readmeLoading = false,
                        readmeHtml = result.data,
                        readmeFound = result.data != null
                    )
                }
                is ApiResult.Error -> _state.update {
                    it.copy(readmeLoading = false, readmeError = result.error.message)
                }
            }
        }
    }

    fun retryReadme() = loadReadme()

    // ---------- 语言构成 ----------

    private fun loadLanguages() {
        languagesJob?.cancel()
        languagesJob = viewModelScope.launch {
            val result = repository.getLanguages(owner, repoName)
            if (result is ApiResult.Ok) {
                val sorted = result.data.entries
                    .sortedByDescending { it.value }
                    .map { it.key to it.value }
                _state.update { it.copy(languages = sorted) }
            }
        }
    }

    // ---------- 分支 ----------

    private fun loadBranches() {
        branchesJob?.cancel()
        branchesJob = viewModelScope.launch {
            val result = repository.getBranches(owner, repoName)
            if (result is ApiResult.Ok) {
                _state.update {
                    it.copy(branches = result.data.map { branch -> branch.name }.filter { it.isNotBlank() })
                }
            }
        }
    }

    fun selectBranch(name: String) {
        if (name.isBlank() || name == _state.value.branch) return
        // 旧分支的在途响应必须作废，否则会覆盖新分支的数据
        filesJob?.cancel()
        commitsJob?.cancel()
        _state.update {
            it.copy(
                branch = name,
                path = "",
                files = UiState.Loading,
                commits = UiState.Loading,
                commitsPage = 1,
                commitsEnd = false,
                commitsLoadingMore = false
            )
        }
        when (_state.value.tab) {
            1 -> loadFiles("")
            2 -> loadCommits(reset = true)
        }
    }

    // ---------- Tab 切换 ----------

    fun selectTab(index: Int) {
        _state.update { it.copy(tab = index) }
        val current = _state.value
        when (index) {
            1 -> if (current.files is UiState.Loading) loadFiles(current.path)
            2 -> if (current.commits is UiState.Loading) loadCommits(reset = true)
            3 -> if (current.issues is UiState.Loading) loadIssues(reset = true)
        }
    }

    // ---------- 文件浏览 ----------

    private fun loadFiles(path: String) {
        filesJob?.cancel()
        _state.update { it.copy(path = path, files = UiState.Loading) }
        val ref = _state.value.branch
        filesJob = viewModelScope.launch {
            when (val result = repository.getDirectoryContents(owner, repoName, path, ref)) {
                is ApiResult.Ok -> {
                    val items = result.data.sortedWith(
                        compareBy<ContentItem> { if (it.type == "dir") 0 else 1 }
                            .thenBy { it.name.lowercase() }
                    )
                    _state.update {
                        it.copy(
                            files = if (items.isEmpty()) {
                                UiState.Empty
                            } else {
                                UiState.Success(data = items, endReached = true)
                            }
                        )
                    }
                }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        files = UiState.Error(
                            message = result.error.message,
                            rateLimited = result.error.rateLimited,
                            resetAtMillis = result.error.resetAtMillis
                        )
                    )
                }
            }
        }
    }

    fun openDir(item: ContentItem) {
        if (item.type == "dir") loadFiles(item.path)
    }

    fun navigateUp() {
        val path = _state.value.path
        if (path.isEmpty()) return
        loadFiles(path.substringBeforeLast("/", ""))
    }

    fun retryFiles() = loadFiles(_state.value.path)

    fun openFile(item: ContentItem) {
        if (item.type != "file") return
        _state.update {
            it.copy(openedFile = OpenedFile(name = item.name, path = item.path, loading = true))
        }
        val ref = _state.value.branch
        fileJob?.cancel()
        fileJob = viewModelScope.launch {
            when (val result = repository.getFileContent(owner, repoName, item.path, ref)) {
                is ApiResult.Ok -> {
                    val file = result.data
                    val raw = file.content
                    if (raw.isNullOrBlank()) {
                        val messageRes = if (file.size > 1_000_000L) {
                            R.string.file_too_large
                        } else {
                            R.string.file_unavailable
                        }
                        _state.update {
                            it.copy(
                                openedFile = OpenedFile(
                                    name = item.name,
                                    path = item.path,
                                    loading = false,
                                    message = context.getString(messageRes)
                                )
                            )
                        }
                        return@launch
                    }
                    val text = try {
                        String(
                            Base64.decode(
                                raw.replace("\n", "").replace("\r", ""),
                                Base64.DEFAULT
                            ),
                            Charsets.UTF_8
                        )
                    } catch (e: Exception) {
                        null
                    }
                    if (text == null || text.indexOf('\u0000') >= 0) {
                        _state.update {
                            it.copy(
                                openedFile = OpenedFile(
                                    name = item.name,
                                    path = item.path,
                                    loading = false,
                                    message = context.getString(R.string.file_binary)
                                )
                            )
                        }
                        return@launch
                    }
                    val display = if (text.length > MAX_FILE_CHARS) {
                        text.take(MAX_FILE_CHARS) + "\n\n…… " + context.getString(R.string.file_truncated)
                    } else {
                        text
                    }
                    _state.update {
                        it.copy(
                            openedFile = OpenedFile(
                                name = item.name,
                                path = item.path,
                                loading = false,
                                content = display
                            )
                        )
                    }
                }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        openedFile = OpenedFile(
                            name = item.name,
                            path = item.path,
                            loading = false,
                            message = result.error.message
                        )
                    )
                }
            }
        }
    }

    fun closeFile() {
        _state.update { it.copy(openedFile = null) }
    }

    // ---------- 提交历史 ----------

    private fun loadCommits(reset: Boolean) {
        commitsJob?.cancel()
        val snapshot = _state.value
        if (!reset && (snapshot.commitsEnd || snapshot.commitsLoadingMore)) return
        val nextPage = if (reset) 1 else snapshot.commitsPage + 1
        if (reset) {
            _state.update {
                it.copy(
                    commits = UiState.Loading,
                    commitsPage = 1,
                    commitsEnd = false,
                    commitsLoadingMore = false
                )
            }
        } else {
            _state.update { it.copy(commitsLoadingMore = true) }
        }
        val branch = _state.value.branch
        commitsJob = viewModelScope.launch {
            when (val result = repository.getCommits(owner, repoName, branch, nextPage)) {
                is ApiResult.Ok -> {
                    val current = _state.value.commits
                    val existing = if (reset || current !is UiState.Success) emptyList() else current.data
                    val merged = existing + result.data
                    val end = result.data.size < 20
                    _state.update {
                        it.copy(
                            commitsLoadingMore = false,
                            commitsPage = nextPage,
                            commitsEnd = end,
                            commits = if (merged.isEmpty()) {
                                UiState.Empty
                            } else {
                                UiState.Success(data = merged, endReached = end)
                            }
                        )
                    }
                }
                is ApiResult.Error -> {
                    if (reset) {
                        _state.update {
                            it.copy(
                                commitsLoadingMore = false,
                                commits = UiState.Error(
                                    message = result.error.message,
                                    rateLimited = result.error.rateLimited,
                                    resetAtMillis = result.error.resetAtMillis
                                )
                            )
                        }
                    } else {
                        _state.update { it.copy(commitsLoadingMore = false) }
                        _messages.tryEmit(result.error.message)
                    }
                }
            }
        }
    }

    fun retryCommits() = loadCommits(reset = true)

    fun loadMoreCommits() {
        if (_state.value.commits is UiState.Success) loadCommits(reset = false)
    }

    // ---------- 仓库议题 ----------

    private fun loadIssues(reset: Boolean) {
        issuesJob?.cancel()
        val snapshot = _state.value
        if (!reset && (snapshot.issuesEnd || snapshot.issuesLoadingMore)) return
        val nextPage = if (reset) 1 else snapshot.issuesPage + 1
        if (reset) {
            _state.update {
                it.copy(
                    issues = UiState.Loading,
                    issuesPage = 1,
                    issuesEnd = false,
                    issuesLoadingMore = false
                )
            }
        } else {
            _state.update { it.copy(issuesLoadingMore = true) }
        }
        val stateFilter = if (_state.value.issuesOpenOnly) "open" else "closed"
        issuesJob = viewModelScope.launch {
            when (val result = repository.getIssues(owner, repoName, stateFilter, nextPage)) {
                is ApiResult.Ok -> {
                    val current = _state.value.issues
                    val existing = if (reset || current !is UiState.Success) emptyList() else current.data
                    val merged = existing + result.data
                    val end = result.data.size < 20
                    _state.update {
                        it.copy(
                            issuesLoadingMore = false,
                            issuesPage = nextPage,
                            issuesEnd = end,
                            issues = if (merged.isEmpty()) {
                                UiState.Empty
                            } else {
                                UiState.Success(data = merged, endReached = end)
                            }
                        )
                    }
                }
                is ApiResult.Error -> {
                    if (reset) {
                        _state.update {
                            it.copy(
                                issuesLoadingMore = false,
                                issues = UiState.Error(
                                    message = result.error.message,
                                    rateLimited = result.error.rateLimited,
                                    resetAtMillis = result.error.resetAtMillis
                                )
                            )
                        }
                    } else {
                        _state.update { it.copy(issuesLoadingMore = false) }
                        _messages.tryEmit(result.error.message)
                    }
                }
            }
        }
    }

    fun retryIssues() = loadIssues(reset = true)

    fun loadMoreIssues() {
        if (_state.value.issues is UiState.Success) loadIssues(reset = false)
    }

    fun setIssueFilter(openOnly: Boolean) {
        if (_state.value.issuesOpenOnly == openOnly) return
        _state.update {
            it.copy(
                issuesOpenOnly = openOnly,
                issues = UiState.Loading,
                issuesPage = 1,
                issuesEnd = false,
                issuesLoadingMore = false
            )
        }
        loadIssues(reset = true)
    }

    // ---------- 星标 / 派生 / 关注 ----------

    private fun checkStarred() {
        viewModelScope.launch {
            val result = repository.isStarred(owner, repoName)
            if (result is ApiResult.Ok) {
                _state.update { it.copy(starred = result.data) }
            }
        }
    }

    private fun checkWatching() {
        viewModelScope.launch {
            val result = repository.isWatching(owner, repoName)
            if (result is ApiResult.Ok) {
                _state.update { it.copy(watching = result.data) }
            }
        }
    }

    private fun requireLogin(): Boolean {
        if (tokenStore.currentToken() != null) return true
        _messages.tryEmit(errorMapper.loginRequired().message)
        return false
    }

    fun toggleStar() {
        if (!requireLogin()) return
        val snapshot = _state.value
        if (snapshot.repo == null || snapshot.busy) return
        val target = !snapshot.starred
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val result = repository.setStarred(owner, repoName, target)) {
                is ApiResult.Ok -> {
                    val delta = if (target) 1 else -1
                    _state.update { s ->
                        val current = s.repo
                        s.copy(
                            busy = false,
                            starred = target,
                            repo = if (current != null) {
                                current.copy(
                                    stargazers_count = (current.stargazers_count + delta).coerceAtLeast(0)
                                )
                            } else {
                                null
                            }
                        )
                    }
                    _messages.tryEmit(
                        context.getString(if (target) R.string.repo_star_success else R.string.repo_unstar_success)
                    )
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(busy = false) }
                    _messages.tryEmit(result.error.message)
                }
            }
        }
    }

    fun fork() {
        if (!requireLogin()) return
        if (_state.value.repo == null || _state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val result = repository.forkRepository(owner, repoName)) {
                is ApiResult.Ok -> {
                    _state.update { it.copy(busy = false) }
                    _messages.tryEmit(context.getString(R.string.repo_fork_success))
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(busy = false) }
                    _messages.tryEmit(result.error.message)
                }
            }
        }
    }

    fun toggleWatch() {
        if (!requireLogin()) return
        if (_state.value.repo == null || _state.value.busy) return
        val previous = _state.value.watching
        val target = !previous
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val result = repository.setWatching(owner, repoName, target)) {
                is ApiResult.Ok -> {
                    // 订阅接口成功后再以真实 subscription 状态为准，避免本地乐观更新与实际状态不一致
                    val confirmed = (repository.isWatching(owner, repoName) as? ApiResult.Ok)?.data ?: target
                    val delta = when {
                        confirmed == previous -> 0
                        confirmed -> 1
                        else -> -1
                    }
                    _state.update { s ->
                        val current = s.repo
                        s.copy(
                            busy = false,
                            watching = confirmed,
                            repo = if (current != null) {
                                current.copy(
                                    subscribers_count = (current.subscribers_count + delta).coerceAtLeast(0)
                                )
                            } else {
                                null
                            }
                        )
                    }
                    _messages.tryEmit(
                        context.getString(if (target) R.string.repo_watch_success else R.string.repo_unwatch_success)
                    )
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(busy = false) }
                    _messages.tryEmit(result.error.message)
                }
            }
        }
    }

    companion object {
        private const val MAX_FILE_CHARS = 200_000
    }
}
