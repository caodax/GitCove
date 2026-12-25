package com.gitcove.app.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Commit
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitcove.app.R
import com.gitcove.app.data.remote.NotificationDto
import com.gitcove.app.ui.common.AppCard
import com.gitcove.app.ui.common.CollectMessages
import com.gitcove.app.ui.common.LoginNeeded
import com.gitcove.app.ui.common.PagedContent
import com.gitcove.app.ui.common.ScreenTopBar
import com.gitcove.app.ui.common.relativeTime

@Composable
fun NotificationsScreen(
    onOpenIssue: (String, String, Int) -> Unit,
    onOpenRepo: (String, String) -> Unit,
    onGoLogin: () -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val loggedIn by viewModel.loggedIn.collectAsStateWithLifecycle()
    val showAll by viewModel.showAll.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectMessages(viewModel.messages)

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = stringResource(R.string.notify_title),
            actions = {
                if (loggedIn) {
                    IconButton(onClick = viewModel::markAllRead) {
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = stringResource(R.string.notify_mark_all_read)
                        )
                    }
                }
            }
        )
        if (!loggedIn) {
            LoginNeeded(
                message = stringResource(R.string.notify_login_needed),
                onGoLogin = onGoLogin
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = showAll,
                    onClick = { viewModel.setShowAll(true) },
                    label = { Text(stringResource(R.string.notify_all)) }
                )
                FilterChip(
                    selected = !showAll,
                    onClick = { viewModel.setShowAll(false) },
                    label = { Text(stringResource(R.string.notify_unread)) }
                )
            }
            PagedContent(
                state = state,
                onRefresh = viewModel::refresh,
                onLoadMore = viewModel::loadMore,
                emptyText = stringResource(R.string.notify_empty),
                modifier = Modifier.weight(1f)
            ) { notification ->
                NotificationCard(
                    notification = notification,
                    onClick = {
                        viewModel.openNotification(notification)
                        when (val target = viewModel.targetOf(notification)) {
                            is NotificationTarget.Issue -> onOpenIssue(target.owner, target.repo, target.number)
                            is NotificationTarget.Repo -> onOpenRepo(target.owner, target.repo)
                            null -> Unit
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun NotificationCard(notification: NotificationDto, onClick: () -> Unit) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (notification.unread) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        }
                    )
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = when (notification.subject.type) {
                    "Issue" -> Icons.Default.BugReport
                    "PullRequest" -> Icons.AutoMirrored.Filled.CallMerge
                    "Release" -> Icons.Default.NewReleases
                    "Commit" -> Icons.Default.Commit
                    "Discussion" -> Icons.AutoMirrored.Filled.Chat
                    "CheckSuite", "WorkflowRun" -> Icons.Default.Build
                    else -> Icons.Default.Notifications
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = notification.subject.title.ifBlank { stringResource(R.string.notify_reason_default) },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (notification.unread) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = notification.repository.full_name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = reasonLabel(notification.reason) + " · " + relativeTime(notification.updated_at),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun reasonLabel(reason: String): String = stringResource(
    when (reason) {
        "assign" -> R.string.notify_reason_assign
        "author" -> R.string.notify_reason_author
        "comment" -> R.string.notify_reason_comment
        "ci_activity" -> R.string.notify_reason_ci
        "invitation" -> R.string.notify_reason_invitation
        "manual" -> R.string.notify_reason_manual
        "mention" -> R.string.notify_reason_mention
        "review_requested" -> R.string.notify_reason_review_requested
        "state_change" -> R.string.notify_reason_state_change
        "subscribed" -> R.string.notify_reason_subscribed
        "team_mention" -> R.string.notify_reason_team_mention
        "security_alert" -> R.string.notify_reason_security
        "approval_requested" -> R.string.notify_reason_approval
        else -> R.string.notify_reason_default
    }
)
