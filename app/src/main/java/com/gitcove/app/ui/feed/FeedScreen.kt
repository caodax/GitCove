package com.gitcove.app.ui.feed

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitcove.app.R
import com.gitcove.app.data.remote.EventDto
import com.gitcove.app.ui.common.AppCard
import com.gitcove.app.ui.common.Avatar
import com.gitcove.app.ui.common.CollectMessages
import com.gitcove.app.ui.common.LoginNeeded
import com.gitcove.app.ui.common.PagedContent
import com.gitcove.app.ui.common.ScreenTopBar
import com.gitcove.app.ui.common.relativeTime

@Composable
fun FeedScreen(
    onGoLogin: () -> Unit,
    viewModel: FeedViewModel = hiltViewModel()
) {
    val loggedIn by viewModel.loggedIn.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectMessages(viewModel.messages)

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar(title = stringResource(R.string.feed_title))
        if (!loggedIn) {
            LoginNeeded(
                message = stringResource(R.string.feed_login_needed),
                onGoLogin = onGoLogin
            )
        } else {
            PagedContent(
                state = state,
                onRefresh = viewModel::refresh,
                onLoadMore = viewModel::loadMore,
                emptyText = stringResource(R.string.feed_empty),
                modifier = Modifier.weight(1f)
            ) { event ->
                EventCard(event = event)
            }
        }
    }
}

@Composable
private fun EventCard(event: EventDto) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Avatar(url = event.actor.avatar_url, size = 32.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = eventTitle(event),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = event.repo.name + " · " + relativeTime(event.created_at),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun eventTitle(event: EventDto): String {
    val actor = event.actor.display_login?.takeIf { it.isNotBlank() } ?: event.actor.login
    val repo = event.repo.name
    val payload = event.payload
    return when (event.type) {
        "WatchEvent" -> stringResource(R.string.feed_watch, actor, repo)
        "ForkEvent" -> stringResource(R.string.feed_fork, actor, repo)
        "PushEvent" -> stringResource(R.string.feed_push, actor, repo, payload.size)
        "IssuesEvent" -> {
            val number = payload.issue?.number ?: 0
            when (payload.action) {
                "opened" -> stringResource(R.string.feed_issue_opened, actor, repo, number)
                "closed" -> stringResource(R.string.feed_issue_closed, actor, repo, number)
                else -> stringResource(R.string.feed_issue_action, actor, repo, number)
            }
        }
        "IssueCommentEvent" -> stringResource(
            R.string.feed_issue_comment, actor, repo, payload.issue?.number ?: 0
        )
        "PullRequestEvent" -> {
            val number = payload.pull_request?.number ?: 0
            when {
                payload.pull_request?.merged == true -> stringResource(R.string.feed_pr_merged, actor, repo, number)
                payload.action == "opened" -> stringResource(R.string.feed_pr_opened, actor, repo, number)
                else -> stringResource(R.string.feed_pr_action, actor, repo, number)
            }
        }
        "CreateEvent" -> stringResource(R.string.feed_create, actor, repo, refTypeName(payload.ref_type))
        "DeleteEvent" -> stringResource(R.string.feed_delete, actor, repo)
        "ReleaseEvent" -> stringResource(
            R.string.feed_release, actor, repo, payload.release?.tag_name ?: ""
        )
        "PublicEvent" -> stringResource(R.string.feed_public, actor, repo)
        else -> stringResource(R.string.feed_other, actor, repo)
    }
}

@Composable
private fun refTypeName(refType: String?): String = stringResource(
    when (refType) {
        "repository" -> R.string.ref_repository
        "branch" -> R.string.ref_branch
        "tag" -> R.string.ref_tag
        else -> R.string.ref_other
    }
)
