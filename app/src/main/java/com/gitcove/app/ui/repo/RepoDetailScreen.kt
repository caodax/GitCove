@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.gitcove.app.ui.repo

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitcove.app.R
import com.gitcove.app.data.remote.CommitDto
import com.gitcove.app.ui.common.Avatar
import com.gitcove.app.ui.common.CollectMessages
import com.gitcove.app.ui.common.EmptyView
import com.gitcove.app.ui.common.ErrorView
import com.gitcove.app.ui.common.HtmlContent
import com.gitcove.app.ui.common.IssueCard
import com.gitcove.app.ui.common.LoadingView
import com.gitcove.app.ui.common.ScreenTopBar
import com.gitcove.app.ui.common.UiState
import com.gitcove.app.ui.common.formatBytes
import com.gitcove.app.ui.common.formatCount
import com.gitcove.app.ui.common.languageColor
import com.gitcove.app.ui.common.relativeTime
import java.util.Locale

@Composable
fun RepoDetailScreen(
    onBack: () -> Unit,
    onOpenIssue: (String, String, Int) -> Unit,
    onOpenUser: (String) -> Unit,
    viewModel: RepoDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectMessages(viewModel.messages)
    var showBranches by remember { mutableStateOf(false) }

    BackHandler {
        when {
            state.openedFile != null -> viewModel.closeFile()
            state.tab == 1 && state.path.isNotEmpty() -> viewModel.navigateUp()
            else -> onBack()
        }
    }

    val opened = state.openedFile
    val title = when {
        opened != null -> opened.name
        state.repo != null -> state.repo?.full_name ?: ""
        else -> stringResource(R.string.repo_detail_title)
    }

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = title,
            onBack = { if (state.openedFile != null) viewModel.closeFile() else onBack() },
            actions = {
                if (opened == null && state.repo != null) {
                    TextButton(
                        onClick = { showBranches = true },
                        enabled = state.branches.isNotEmpty()
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountTree,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = state.branch ?: state.repo?.default_branch ?: "",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 120.dp)
                        )
                    }
                }
            }
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                opened != null -> FileContentView(file = opened)
                state.loading -> LoadingView()
                state.error != null -> ErrorView(
                    message = state.error.orEmpty(),
                    rateLimited = state.rateLimited,
                    resetAtMillis = state.resetAtMillis,
                    onRetry = viewModel::retry
                )
                state.repo != null -> RepoContent(
                    state = state,
                    viewModel = viewModel,
                    onOpenIssue = onOpenIssue,
                    onOpenUser = onOpenUser
                )
                else -> LoadingView()
            }
        }
    }

    if (showBranches) {
        ModalBottomSheet(onDismissRequest = { showBranches = false }) {
            Text(
                text = stringResource(R.string.repo_branches),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                items(state.branches) { branch ->
                    val selected = branch == state.branch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showBranches = false
                                viewModel.selectBranch(branch)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (selected) Icons.Default.Check else Icons.Default.AccountTree,
                            contentDescription = null,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = branch,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun RepoContent(
    state: RepoDetailState,
    viewModel: RepoDetailViewModel,
    onOpenIssue: (String, String, Int) -> Unit,
    onOpenUser: (String) -> Unit
) {
    val repo = state.repo ?: return
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(url = repo.owner?.avatar_url, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = repo.full_name.ifBlank { repo.name },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val ownerLogin = repo.owner?.login
                    if (!ownerLogin.isNullOrBlank()) {
                        Text(
                            text = ownerLogin,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onOpenUser(ownerLogin) }
                        )
                    }
                }
            }
            if (!repo.description.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = repo.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionPill(
                    icon = if (state.starred) Icons.Default.Star else Icons.Default.StarBorder,
                    text = stringResource(if (state.starred) R.string.repo_starred else R.string.repo_star) +
                        " " + formatCount(repo.stargazers_count),
                    active = state.starred,
                    enabled = !state.busy,
                    onClick = viewModel::toggleStar
                )
                ActionPill(
                    icon = Icons.AutoMirrored.Filled.CallSplit,
                    text = stringResource(R.string.repo_fork) + " " + formatCount(repo.forks_count),
                    active = false,
                    enabled = !state.busy,
                    onClick = viewModel::fork
                )
                ActionPill(
                    icon = Icons.Default.Visibility,
                    text = stringResource(if (state.watching) R.string.repo_watching else R.string.repo_watch) +
                        " " + formatCount(repo.subscribers_count),
                    active = state.watching,
                    enabled = !state.busy,
                    onClick = viewModel::toggleWatch
                )
            }
            if (state.languages.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                LanguageBar(languages = state.languages)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val licenseName = repo.license?.name ?: repo.license?.spdx_id
                Text(
                    text = stringResource(R.string.repo_license) + "：" +
                        (licenseName ?: stringResource(R.string.repo_license_unknown)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.repo_updated) + "：" +
                        relativeTime(repo.pushed_at ?: repo.updated_at),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        ScrollableTabRow(selectedTabIndex = state.tab, edgePadding = 8.dp) {
            val tabs = listOf(
                R.string.repo_tab_readme,
                R.string.repo_tab_files,
                R.string.repo_tab_commits,
                R.string.repo_tab_issues
            )
            tabs.forEachIndexed { index, titleRes ->
                Tab(
                    selected = state.tab == index,
                    onClick = { viewModel.selectTab(index) },
                    text = { Text(stringResource(titleRes)) }
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (state.tab) {
                0 -> ReadmeTab(state = state, onRetry = viewModel::retryReadme)
                1 -> FilesTab(state = state, viewModel = viewModel)
                2 -> CommitsTab(state = state, viewModel = viewModel)
                else -> RepoIssuesTab(state = state, viewModel = viewModel, onOpenIssue = onOpenIssue)
            }
        }
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    text: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val container = if (active) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (active) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = container,
        contentColor = contentColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(text = text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun LanguageBar(languages: List<Pair<String, Long>>) {
    val total = languages.sumOf { it.second }.coerceAtLeast(1L)
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        ) {
            languages.forEach { (name, count) ->
                val weight = (count.toFloat() / total.toFloat()).coerceAtLeast(0.02f)
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .fillMaxHeight()
                        .background(languageColor(name))
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            languages.take(6).forEach { (name, count) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(languageColor(name))
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "$name ${String.format(Locale.CHINA, "%.1f", count * 100f / total)}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadmeTab(state: RepoDetailState, onRetry: () -> Unit) {
    val html = state.readmeHtml
    when {
        html != null -> HtmlContent(html = html, modifier = Modifier.fillMaxSize())
        state.readmeLoading -> LoadingView()
        state.readmeError != null -> ErrorView(
            message = state.readmeError.orEmpty(),
            onRetry = onRetry
        )
        !state.readmeFound -> EmptyView(message = stringResource(R.string.repo_no_readme))
        else -> LoadingView()
    }
}

@Composable
private fun FilesTab(state: RepoDetailState, viewModel: RepoDetailViewModel) {
    Column(Modifier.fillMaxSize()) {
        if (state.path.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.navigateUp() }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.repo_parent_dir) + "  /" + state.path,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider()
        }
        when (val files = state.files) {
            UiState.Loading -> LoadingView()
            UiState.Empty -> EmptyView(message = stringResource(R.string.repo_file_empty))
            is UiState.Error -> ErrorView(
                message = files.message,
                rateLimited = files.rateLimited,
                resetAtMillis = files.resetAtMillis,
                onRetry = viewModel::retryFiles
            )
            is UiState.Success -> LazyColumn(Modifier.fillMaxSize()) {
                items(files.data) { item ->
                    val isDir = item.type == "dir"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isDir) viewModel.openDir(item) else viewModel.openFile(item)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isDir) Icons.Default.Folder else Icons.AutoMirrored.Filled.InsertDriveFile,
                            contentDescription = null,
                            tint = if (isDir) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (!isDir && item.size > 0) {
                            Text(
                                text = formatBytes(item.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun CommitsTab(state: RepoDetailState, viewModel: RepoDetailViewModel) {
    when (val commits = state.commits) {
        UiState.Loading -> LoadingView()
        UiState.Empty -> EmptyView(message = stringResource(R.string.repo_commits_empty))
        is UiState.Error -> ErrorView(
            message = commits.message,
            rateLimited = commits.rateLimited,
            resetAtMillis = commits.resetAtMillis,
            onRetry = viewModel::retryCommits
        )
        is UiState.Success -> LazyColumn(Modifier.fillMaxSize()) {
            items(commits.data) { commit ->
                CommitRow(commit = commit)
                HorizontalDivider()
            }
            if (!commits.endReached) {
                item(key = "more_commits") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(
                            onClick = viewModel::loadMoreCommits,
                            enabled = !state.commitsLoadingMore
                        ) {
                            if (state.commitsLoadingMore) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = stringResource(
                                    if (state.commitsLoadingMore) R.string.list_loading_more else R.string.load_more
                                )
                            )
                        }
                    }
                }
            } else {
                item(key = "commits_end") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.list_no_more),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommitRow(commit: CommitDto) {
    val message = commit.commit.message.lineSequence().firstOrNull().orEmpty().ifBlank { "-" }
    val authorName = commit.author?.login ?: commit.commit.author.name
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(url = commit.author?.avatar_url, size = 32.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (authorName.isNotBlank()) {
                    Text(
                        text = authorName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = commit.sha.take(7),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val date = commit.commit.author.date
                if (!date.isNullOrBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = relativeTime(date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RepoIssuesTab(
    state: RepoDetailState,
    viewModel: RepoDetailViewModel,
    onOpenIssue: (String, String, Int) -> Unit
) {
    val repo = state.repo
    val owner = repo?.owner?.login ?: repo?.full_name?.substringBefore("/") ?: ""
    val repoName = repo?.name ?: ""
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = state.issuesOpenOnly,
                onClick = { viewModel.setIssueFilter(true) },
                label = { Text(stringResource(R.string.issues_tab_open)) }
            )
            FilterChip(
                selected = !state.issuesOpenOnly,
                onClick = { viewModel.setIssueFilter(false) },
                label = { Text(stringResource(R.string.issues_tab_closed)) }
            )
        }
        when (val issues = state.issues) {
            UiState.Loading -> LoadingView()
            UiState.Empty -> EmptyView(message = stringResource(R.string.issues_empty))
            is UiState.Error -> ErrorView(
                message = issues.message,
                rateLimited = issues.rateLimited,
                resetAtMillis = issues.resetAtMillis,
                onRetry = viewModel::retryIssues
            )
            is UiState.Success -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(issues.data) { issue ->
                    IssueCard(
                        issue = issue,
                        onClick = { onOpenIssue(owner, repoName, issue.number) }
                    )
                }
                item(key = "issues_footer") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            state.issuesLoadingMore -> Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.list_loading_more),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            issues.endReached -> Text(
                                text = stringResource(R.string.list_no_more),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            else -> TextButton(onClick = viewModel::loadMoreIssues) {
                                Text(stringResource(R.string.load_more))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FileContentView(file: OpenedFile) {
    val message = file.message
    when {
        file.loading -> LoadingView()
        message != null -> EmptyView(message = message)
        else -> Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            SelectionContainer {
                Box(Modifier.horizontalScroll(rememberScrollState())) {
                    Text(
                        text = file.content,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        softWrap = false
                    )
                }
            }
        }
    }
}
