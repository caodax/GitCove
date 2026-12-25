package com.gitcove.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    val id: Long = 0,
    val login: String = "",
    val avatar_url: String? = null,
    val html_url: String? = null,
    val name: String? = null,
    val bio: String? = null,
    val company: String? = null,
    val location: String? = null,
    val blog: String? = null,
    val followers: Int = 0,
    val following: Int = 0,
    val public_repos: Int = 0,
    val created_at: String? = null,
    val type: String? = null
)

@Serializable
data class LicenseDto(
    val key: String? = null,
    val name: String? = null,
    val spdx_id: String? = null
)

@Serializable
data class RepositoryDto(
    val id: Long = 0,
    val name: String = "",
    val full_name: String = "",
    val owner: UserDto? = null,
    @SerialName("private")
    val isPrivate: Boolean = false,
    val html_url: String? = null,
    val description: String? = null,
    val fork: Boolean = false,
    val homepage: String? = null,
    val language: String? = null,
    val forks_count: Int = 0,
    val stargazers_count: Int = 0,
    val watchers_count: Int = 0,
    val subscribers_count: Int = 0,
    val open_issues_count: Int = 0,
    val default_branch: String = "main",
    val topics: List<String> = emptyList(),
    val license: LicenseDto? = null,
    val created_at: String? = null,
    val updated_at: String? = null,
    val pushed_at: String? = null,
    val archived: Boolean = false
)

@Serializable
data class RepoSearchResponse(
    val total_count: Int = 0,
    val incomplete_results: Boolean = false,
    val items: List<RepositoryDto> = emptyList()
)

@Serializable
data class UserSearchResponse(
    val total_count: Int = 0,
    val incomplete_results: Boolean = false,
    val items: List<UserDto> = emptyList()
)

@Serializable
data class IssueSearchResponse(
    val total_count: Int = 0,
    val incomplete_results: Boolean = false,
    val items: List<IssueDto> = emptyList()
)

@Serializable
data class LabelDto(
    val name: String = "",
    val color: String = "8B949E",
    val description: String? = null
)

@Serializable
data class PullRequestRefDto(
    val url: String? = null,
    val html_url: String? = null,
    val merged_at: String? = null
)

@Serializable
data class IssueDto(
    val id: Long = 0,
    val number: Int = 0,
    val title: String = "",
    val state: String = "open",
    val user: UserDto? = null,
    val body: String? = null,
    val labels: List<LabelDto> = emptyList(),
    val assignees: List<UserDto> = emptyList(),
    val comments: Int = 0,
    val created_at: String? = null,
    val updated_at: String? = null,
    val closed_at: String? = null,
    val html_url: String? = null,
    val repository_url: String? = null,
    val pull_request: PullRequestRefDto? = null,
    val draft: Boolean = false
)

@Serializable
data class CommentDto(
    val id: Long = 0,
    val user: UserDto? = null,
    val body: String? = null,
    val created_at: String? = null,
    val updated_at: String? = null,
    val html_url: String? = null
)

@Serializable
data class CommitAuthorDto(
    val name: String = "",
    val email: String = "",
    val date: String? = null
)

@Serializable
data class CommitInfoDto(
    val message: String = "",
    val author: CommitAuthorDto = CommitAuthorDto()
)

@Serializable
data class CommitDto(
    val sha: String = "",
    val commit: CommitInfoDto = CommitInfoDto(),
    val author: UserDto? = null,
    val html_url: String? = null
)

@Serializable
data class BranchCommitDto(
    val sha: String = ""
)

@Serializable
data class BranchDto(
    val name: String = "",
    val commit: BranchCommitDto = BranchCommitDto()
)

@Serializable
data class ContentItem(
    val name: String = "",
    val path: String = "",
    val sha: String = "",
    val type: String = "",
    val size: Long = 0,
    val encoding: String? = null,
    val content: String? = null,
    val download_url: String? = null,
    val html_url: String? = null
)

@Serializable
data class SubscriptionBody(
    val subscribed: Boolean,
    val ignored: Boolean = false
)

@Serializable
data class NotificationSubject(
    val title: String = "",
    val url: String? = null,
    val type: String = "",
    val latest_comment_url: String? = null
)

@Serializable
data class NotificationRepository(
    val id: Long = 0,
    val name: String = "",
    val full_name: String = "",
    val html_url: String? = null,
    val owner: UserDto? = null
)

@Serializable
data class NotificationDto(
    val id: String = "",
    val unread: Boolean = false,
    val reason: String = "",
    val updated_at: String? = null,
    val subject: NotificationSubject = NotificationSubject(),
    val repository: NotificationRepository = NotificationRepository()
)

@Serializable
data class EventActor(
    val login: String = "",
    val display_login: String? = null,
    val avatar_url: String? = null
)

@Serializable
data class EventRepo(
    val id: Long = 0,
    val name: String = "",
    val url: String? = null
)

@Serializable
data class EventIssue(
    val number: Int = 0,
    val title: String = "",
    val html_url: String? = null
)

@Serializable
data class EventPullRequest(
    val number: Int = 0,
    val title: String = "",
    val html_url: String? = null,
    val merged: Boolean = false
)

@Serializable
data class EventRelease(
    val tag_name: String = "",
    val name: String? = null,
    val html_url: String? = null
)

@Serializable
data class EventPayload(
    val action: String? = null,
    val ref: String? = null,
    val ref_type: String? = null,
    val size: Int = 0,
    val issue: EventIssue? = null,
    val pull_request: EventPullRequest? = null,
    val release: EventRelease? = null
)

@Serializable
data class EventDto(
    val id: String = "",
    val type: String = "",
    val actor: EventActor = EventActor(),
    val repo: EventRepo = EventRepo(),
    val payload: EventPayload = EventPayload(),
    val created_at: String? = null
)
