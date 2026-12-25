package com.gitcove.app.data.remote

import kotlinx.serialization.json.JsonElement
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface GitHubApi {

    // ---------- 搜索 ----------
    @GET("search/repositories")
    suspend fun searchRepositories(
        @Query("q") query: String,
        @Query("sort") sort: String? = null,
        @Query("order") order: String = "desc",
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): Response<RepoSearchResponse>

    @GET("search/users")
    suspend fun searchUsers(
        @Query("q") query: String,
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): Response<UserSearchResponse>

    @GET("search/issues")
    suspend fun searchIssues(
        @Query("q") query: String,
        @Query("sort") sort: String? = null,
        @Query("order") order: String = "desc",
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): Response<IssueSearchResponse>

    // ---------- 仓库 ----------
    @GET("repos/{owner}/{repo}")
    suspend fun getRepository(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<RepositoryDto>

    @Headers("Accept: application/vnd.github.html+json")
    @GET("repos/{owner}/{repo}/readme")
    suspend fun getReadmeHtml(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<ResponseBody>

    @GET("repos/{owner}/{repo}/contents")
    suspend fun getContentsRoot(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("ref") ref: String?
    ): Response<JsonElement>

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getContents(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path") path: String,
        @Query("ref") ref: String?
    ): Response<JsonElement>

    @GET("repos/{owner}/{repo}/commits")
    suspend fun getCommits(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("sha") sha: String?,
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): Response<List<CommitDto>>

    @GET("repos/{owner}/{repo}/branches")
    suspend fun getBranches(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 100
    ): Response<List<BranchDto>>

    @GET("repos/{owner}/{repo}/languages")
    suspend fun getLanguages(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<Map<String, Long>>

    @GET("repos/{owner}/{repo}/issues")
    suspend fun getIssues(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("state") state: String,
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): Response<List<IssueDto>>

    @GET("repos/{owner}/{repo}/issues/{number}")
    suspend fun getIssue(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("number") number: Int
    ): Response<IssueDto>

    @GET("repos/{owner}/{repo}/issues/{number}/comments")
    suspend fun getIssueComments(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("number") number: Int,
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): Response<List<CommentDto>>

    // ---------- 星标 / 派生 / 关注 ----------
    @GET("user/starred/{owner}/{repo}")
    suspend fun checkStarred(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<ResponseBody>

    @PUT("user/starred/{owner}/{repo}")
    suspend fun starRepository(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<ResponseBody>

    @DELETE("user/starred/{owner}/{repo}")
    suspend fun unstarRepository(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<ResponseBody>

    @POST("repos/{owner}/{repo}/forks")
    suspend fun forkRepository(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<RepositoryDto>

    /** 仓库订阅状态：已关注返回 200，未关注返回 404 */
    @GET("repos/{owner}/{repo}/subscription")
    suspend fun getSubscription(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<JsonElement>

    @PUT("repos/{owner}/{repo}/subscription")
    suspend fun setSubscription(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: SubscriptionBody
    ): Response<ResponseBody>

    // ---------- 用户 ----------
    @GET("user")
    suspend fun getMe(): Response<UserDto>

    @GET("users/{username}")
    suspend fun getUser(@Path("username") username: String): Response<UserDto>

    @GET("users/{username}/repos")
    suspend fun getUserRepositories(
        @Path("username") username: String,
        @Query("sort") sort: String = "updated",
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): Response<List<RepositoryDto>>

    @GET("user/repos")
    suspend fun getMyRepositories(
        @Query("affiliation") affiliation: String = "owner",
        @Query("sort") sort: String = "updated",
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): Response<List<RepositoryDto>>

    @GET("user/starred")
    suspend fun getStarredRepositories(
        @Query("sort") sort: String = "created",
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): Response<List<RepositoryDto>>

    @GET("users/{username}/followers")
    suspend fun getFollowers(
        @Path("username") username: String,
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): Response<List<UserDto>>

    @GET("users/{username}/following")
    suspend fun getFollowing(
        @Path("username") username: String,
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): Response<List<UserDto>>

    // ---------- 通知 ----------
    @GET("notifications")
    suspend fun getNotifications(
        @Query("all") all: Boolean,
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): Response<List<NotificationDto>>

    @PUT("notifications/threads/{id}")
    suspend fun markNotificationRead(@Path("id") id: String): Response<ResponseBody>

    @PUT("notifications")
    suspend fun markAllNotificationsRead(): Response<ResponseBody>

    // ---------- 关注动态 ----------
    @GET("users/{username}/received_events")
    suspend fun getReceivedEvents(
        @Path("username") username: String,
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): Response<List<EventDto>>
}
