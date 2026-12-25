package com.gitcove.app.ui.issues

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitcove.app.R
import com.gitcove.app.data.remote.CommentDto
import com.gitcove.app.ui.common.AppCard
import com.gitcove.app.ui.common.Avatar
import com.gitcove.app.ui.common.ErrorView
import com.gitcove.app.ui.common.LabelRow
import com.gitcove.app.ui.common.LoadingView
import com.gitcove.app.ui.common.ScreenTopBar
import com.gitcove.app.ui.common.relativeTime

@Composable
fun IssueDetailScreen(
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit,
    viewModel: IssueDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        val title = if (state.number > 0) {
            stringResource(R.string.issue_detail_title) + " #${state.number}"
        } else {
            stringResource(R.string.issue_detail_title)
        }
        ScreenTopBar(title = title, onBack = onBack)
        when {
            state.loading -> LoadingView()
            state.error != null -> ErrorView(
                message = state.error.orEmpty(),
                rateLimited = state.rateLimited,
                resetAtMillis = state.resetAtMillis,
                onRetry = viewModel::load
            )
            state.issue != null -> IssueContent(
                state = state,
                viewModel = viewModel,
                onOpenUser = onOpenUser
            )
            else -> LoadingView()
        }
    }
}

@Composable
private fun IssueContent(
    state: IssueDetailState,
    viewModel: IssueDetailViewModel,
    onOpenUser: (String) -> Unit
) {
    val issue = state.issue ?: return
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "issue_header") {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val open = issue.state == "open"
                    val stateColor = if (open) Color(0xFF1A7F37) else Color(0xFF8250DF)
                    Icon(
                        imageVector = if (issue.pull_request != null) {
                            Icons.AutoMirrored.Filled.CallMerge
                        } else {
                            Icons.Default.BugReport
                        },
                        contentDescription = null,
                        tint = stateColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(if (open) R.string.issue_state_open else R.string.issue_state_closed),
                        style = MaterialTheme.typography.labelLarge,
                        color = stateColor
                    )
                    if (issue.pull_request != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.issues_pull_request),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = issue.title,
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(url = issue.user?.avatar_url, size = 24.dp)
                    Spacer(Modifier.width(6.dp))
                    val login = issue.user?.login
                    if (!login.isNullOrBlank()) {
                        Text(
                            text = login,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onOpenUser(login) }
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = relativeTime(issue.created_at),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (issue.labels.isNotEmpty()) {
            item(key = "issue_labels") {
                Column {
                    Text(
                        text = stringResource(R.string.issue_labels),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    LabelRow(labels = issue.labels)
                }
            }
        }

        if (issue.assignees.isNotEmpty()) {
            item(key = "issue_assignees") {
                Column {
                    Text(
                        text = stringResource(R.string.issue_assignees),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        issue.assignees.forEach { assignee ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable(enabled = assignee.login.isNotBlank()) {
                                    onOpenUser(assignee.login)
                                }
                            ) {
                                Avatar(url = assignee.avatar_url, size = 22.dp)
                                Spacer(Modifier.width(4.dp))
                                Text(text = assignee.login, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        item(key = "issue_body") {
            AppCard(Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    SelectionContainer {
                        Text(
                            text = issue.body?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.issue_no_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (issue.body.isNullOrBlank()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }

        item(key = "comments_header") {
            Column {
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.issue_comments_title, issue.comments),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        when {
            state.commentsLoading -> item(key = "comments_loading") {
                CommentsLoadingRow()
            }
            state.commentsError != null -> item(key = "comments_error") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = state.commentsError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = viewModel::retryComments) {
                        Text(stringResource(R.string.retry))
                    }
                }
            }
            state.comments.isEmpty() && state.commentsEnd -> item(key = "comments_empty") {
                Text(
                    text = stringResource(R.string.issue_no_comments),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(state.comments, key = { it.id }) { comment ->
            CommentItem(comment = comment, onOpenUser = onOpenUser)
        }

        if (state.commentsLoadingMore) {
            item(key = "comments_more_loading") {
                CommentsLoadingRow()
            }
        } else if (!state.commentsEnd && state.commentsError == null && state.comments.isNotEmpty()) {
            item(key = "comments_more") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(onClick = viewModel::loadMoreComments) {
                        Text(stringResource(R.string.issue_comments_load_more))
                    }
                }
            }
        } else if (state.commentsEnd && state.comments.isNotEmpty() && state.commentsError == null) {
            item(key = "comments_end") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.issue_comments_no_more),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentItem(comment: CommentDto, onOpenUser: (String) -> Unit) {
    val login = comment.user?.login
    AppCard(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(url = comment.user?.avatar_url, size = 24.dp)
                Spacer(Modifier.width(8.dp))
                if (!login.isNullOrBlank()) {
                    Text(
                        text = login,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { onOpenUser(login) }
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = relativeTime(comment.created_at),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            SelectionContainer {
                Text(
                    text = comment.body.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun CommentsLoadingRow() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.loading),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
