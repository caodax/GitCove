package com.gitcove.app.data

import com.gitcove.app.data.local.CacheDao
import com.gitcove.app.data.local.CacheEntity
import com.gitcove.app.data.remote.BranchDto
import com.gitcove.app.data.remote.CommentDto
import com.gitcove.app.data.remote.CommitDto
import com.gitcove.app.data.remote.ContentItem
import com.gitcove.app.data.remote.ErrorMapper
import com.gitcove.app.data.remote.EventDto
import com.gitcove.app.data.remote.GitHubApi
import com.gitcove.app.data.remote.IssueDto
import com.gitcove.app.data.remote.NotificationDto
import com.gitcove.app.data.remote.RepositoryDto
import com.gitcove.app.data.remote.SubscriptionBody
import com.gitcove.app.data.remote.UserDto
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GitHubRepository @Inject constructor(
    private val api: GitHubApi,
    private val json: Json,
    private val errorMapper: ErrorMapper,
    private val cacheDao: CacheDao
) {

    private var cachedLogin: String? = null

    // ---------- 通用请求包装 ----------

    private suspend fun <T> call(block: suspend () -> Response<T>): ApiResult<T> {
        return try {
            val response = block()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) ApiResult.Ok(body) else ApiResult.Error(errorMapper.unknown())
            } else {
                ApiResult.Error(errorMapper.fromResponse(response))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            ApiResult.Error(errorMapper.timeout())
        } catch (e: IOException) {
            ApiResult.Error(errorMapper.network())
        } catch (e: Exception) {
            ApiResult.Error(errorMapper.unknown())
        }
    }

    private suspend fun action(block: suspend () -> Response<*>): ApiResult<Unit> {
        return try {
            val response = block()
            if (response.isSuccessful) {
                ApiResult.Ok(Unit)
            } else {
                ApiResult.Error(errorMapper.fromResponse(response))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            ApiResult.Error(errorMapper.timeout())
        } catch (e: IOException) {
            ApiResult.Error(errorMapper.network())
        } catch (e: Exception) {
            ApiResult.Error(errorMapper.unknown())
        }
    }

    // ---------- 搜索（GitHub 搜索最多返回 1000 条，即 50 页） ----------

    suspend fun searchRepositories(query: String, sort: String?, page: Int): ApiResult<List<RepositoryDto>> {
        if (page > 50) return ApiResult.Ok(emptyList())
        return call { api.searchRepositories(query = query, sort = sort, page = page) }.map { it.items }
    }

    suspend fun searchUsers(query: String, page: Int): ApiResult<List<UserDto>> {
        if (page > 50) return ApiResult.Ok(emptyList())
        return call { api.searchUsers(query = query, page = page) }.map { it.items }
    }

    suspend fun searchIssues(query: String, page: Int): ApiResult<List<IssueDto>> {
        if (page > 50) return ApiResult.Ok(emptyList())
        return call { api.searchIssues(query = query, page = page) }.map { it.items }
    }

    // ---------- 仓库 ----------

    suspend fun getRepository(owner: String, repo: String): ApiResult<RepositoryDto> =
        call { api.getRepository(owner, repo) }

    /** 返回 null 表示该仓库没有 README（404），不算错误 */
    suspend fun getReadmeHtml(owner: String, repo: String): ApiResult<String?> {
        return try {
            val response = api.getReadmeHtml(owner, repo)
            when {
                response.isSuccessful -> ApiResult.Ok(response.body()?.string().orEmpty())
                response.code() == 404 -> ApiResult.Ok(null)
                else -> ApiResult.Error(errorMapper.fromResponse(response))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            ApiResult.Error(errorMapper.timeout())
        } catch (e: IOException) {
            ApiResult.Error(errorMapper.network())
        } catch (e: Exception) {
            ApiResult.Error(errorMapper.unknown())
        }
    }

    private suspend fun getContentsElement(
        owner: String,
        repo: String,
        path: String,
        ref: String?
    ): ApiResult<JsonElement> =
        if (path.isEmpty()) {
            call { api.getContentsRoot(owner, repo, ref) }
        } else {
            call { api.getContents(owner, repo, path, ref) }
        }

    suspend fun getDirectoryContents(
        owner: String,
        repo: String,
        path: String,
        ref: String?
    ): ApiResult<List<ContentItem>> {
        return when (val result = getContentsElement(owner, repo, path, ref)) {
            is ApiResult.Ok -> {
                val element = result.data
                if (element !is JsonArray) {
                    ApiResult.Error(errorMapper.parse())
                } else {
                    try {
                        ApiResult.Ok(json.decodeFromJsonElement(ListSerializer(ContentItem.serializer()), element))
                    } catch (e: Exception) {
                        ApiResult.Error(errorMapper.parse())
                    }
                }
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun getFileContent(
        owner: String,
        repo: String,
        path: String,
        ref: String?
    ): ApiResult<ContentItem> {
        return when (val result = getContentsElement(owner, repo, path, ref)) {
            is ApiResult.Ok -> try {
                ApiResult.Ok(json.decodeFromJsonElement(ContentItem.serializer(), result.data))
            } catch (e: Exception) {
                ApiResult.Error(errorMapper.parse())
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun getCommits(owner: String, repo: String, sha: String?, page: Int): ApiResult<List<CommitDto>> =
        call { api.getCommits(owner, repo, sha, 20, page) }

    suspend fun getBranches(owner: String, repo: String): ApiResult<List<BranchDto>> =
        call { api.getBranches(owner, repo) }

    suspend fun getLanguages(owner: String, repo: String): ApiResult<Map<String, Long>> =
        call { api.getLanguages(owner, repo) }

    // ---------- 议题与 PR ----------

    suspend fun getIssues(owner: String, repo: String, state: String, page: Int): ApiResult<List<IssueDto>> =
        call { api.getIssues(owner, repo, state, 20, page) }

    suspend fun getIssue(owner: String, repo: String, number: Int): ApiResult<IssueDto> =
        call { api.getIssue(owner, repo, number) }

    suspend fun getIssueComments(
        owner: String,
        repo: String,
        number: Int,
        page: Int
    ): ApiResult<List<CommentDto>> =
        call { api.getIssueComments(owner, repo, number, 20, page) }

    // ---------- 星标 / 派生 / 关注 ----------

    suspend fun isStarred(owner: String, repo: String): ApiResult<Boolean> {
        return try {
            val response = api.checkStarred(owner, repo)
            when {
                response.isSuccessful -> ApiResult.Ok(true)
                response.code() == 404 -> ApiResult.Ok(false)
                else -> ApiResult.Error(errorMapper.fromResponse(response))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ApiResult.Error(errorMapper.network())
        } catch (e: Exception) {
            ApiResult.Error(errorMapper.unknown())
        }
    }

    suspend fun setStarred(owner: String, repo: String, starred: Boolean): ApiResult<Unit> =
        action { if (starred) api.starRepository(owner, repo) else api.unstarRepository(owner, repo) }

    /** 返回 true 表示已 watch（订阅）该仓库，404 表示未订阅 */
    suspend fun isWatching(owner: String, repo: String): ApiResult<Boolean> {
        return try {
            val response = api.getSubscription(owner, repo)
            when {
                response.isSuccessful -> {
                    val subscribed = ((response.body() as? JsonObject)?.get("subscribed") as? JsonPrimitive)
                        ?.content
                        ?.toBooleanStrictOrNull()
                    ApiResult.Ok(subscribed ?: true)
                }
                response.code() == 404 -> ApiResult.Ok(false)
                else -> ApiResult.Error(errorMapper.fromResponse(response))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ApiResult.Error(errorMapper.network())
        } catch (e: Exception) {
            ApiResult.Error(errorMapper.unknown())
        }
    }

    suspend fun forkRepository(owner: String, repo: String): ApiResult<RepositoryDto> =
        call { api.forkRepository(owner, repo) }

    suspend fun setWatching(owner: String, repo: String, watching: Boolean): ApiResult<Unit> =
        action { api.setSubscription(owner, repo, SubscriptionBody(subscribed = watching)) }

    // ---------- 用户 ----------

    suspend fun getMe(): ApiResult<UserDto> = call { api.getMe() }

    suspend fun getUser(login: String): ApiResult<UserDto> = call { api.getUser(login) }

    suspend fun getUserRepositories(login: String, page: Int): ApiResult<List<RepositoryDto>> =
        call { api.getUserRepositories(login, page = page) }

    suspend fun getMyRepositories(page: Int): ApiResult<List<RepositoryDto>> =
        call { api.getMyRepositories(page = page) }

    suspend fun getStarredRepositories(page: Int): ApiResult<List<RepositoryDto>> =
        call { api.getStarredRepositories(page = page) }

    suspend fun getFollowers(login: String, page: Int): ApiResult<List<UserDto>> {
        if (login.isBlank()) return ApiResult.Ok(emptyList())
        return call { api.getFollowers(login, page = page) }
    }

    suspend fun getFollowing(login: String, page: Int): ApiResult<List<UserDto>> {
        if (login.isBlank()) return ApiResult.Ok(emptyList())
        return call { api.getFollowing(login, page = page) }
    }

    // ---------- 通知 ----------

    suspend fun getNotifications(all: Boolean, page: Int): ApiResult<List<NotificationDto>> =
        call { api.getNotifications(all = all, page = page) }

    suspend fun markNotificationRead(id: String): ApiResult<Unit> =
        action { api.markNotificationRead(id) }

    suspend fun markAllNotificationsRead(): ApiResult<Unit> =
        action { api.markAllNotificationsRead() }

    // ---------- 关注动态 ----------

    suspend fun getFeed(page: Int): ApiResult<List<EventDto>> {
        // 官方 /feeds 响应里没有 timeline_urls，timeline_url 又固定指向网页版，
        // 拉下来必然为空，因此直接请求当前登录用户的 received_events。
        val login = cachedLogin ?: run {
            when (val me = call { api.getMe() }) {
                is ApiResult.Ok -> {
                    val name = me.data.login
                    if (name.isBlank()) return ApiResult.Error(errorMapper.unknown())
                    cachedLogin = name
                    name
                }
                is ApiResult.Error -> return me
            }
        }
        return when (val result = call { api.getReceivedEvents(login, page = page) }) {
            is ApiResult.Ok -> ApiResult.Ok(result.data)
            is ApiResult.Error -> {
                cachedLogin = null
                result
            }
        }
    }

    // ---------- 首页本地缓存 ----------

    suspend fun loadCachedRepositories(key: String): List<RepositoryDto>? {
        val entity = cacheDao.get(key) ?: return null
        if (System.currentTimeMillis() - entity.updatedAt > CACHE_TTL_MS) return null
        return try {
            json.decodeFromJsonElement(
                ListSerializer(RepositoryDto.serializer()),
                json.parseToJsonElement(entity.payload)
            )
        } catch (e: Exception) {
            null
        }
    }

    suspend fun saveCachedRepositories(key: String, repositories: List<RepositoryDto>) {
        if (repositories.isEmpty()) return
        try {
            val payload = json.encodeToString(ListSerializer(RepositoryDto.serializer()), repositories)
            cacheDao.put(
                CacheEntity(
                    cacheKey = key,
                    payload = payload,
                    updatedAt = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            // 缓存失败不影响正常浏览
        }
    }

    companion object {
        private const val CACHE_TTL_MS = 24 * 60 * 60 * 1000L
    }
}
