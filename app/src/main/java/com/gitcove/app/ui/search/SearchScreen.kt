package com.gitcove.app.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitcove.app.R
import com.gitcove.app.data.local.SearchHistoryEntity
import com.gitcove.app.data.remote.RepositoryDto
import com.gitcove.app.ui.common.CollectMessages
import com.gitcove.app.ui.common.EmptyView
import com.gitcove.app.ui.common.IssueCard
import com.gitcove.app.ui.common.PagedContent
import com.gitcove.app.ui.common.RepoCard
import com.gitcove.app.ui.common.ScreenTopBar
import com.gitcove.app.ui.common.UserCard
import com.gitcove.app.ui.common.parseIssueTarget
import com.gitcove.app.ui.common.repoFullNameFromApiUrl

@Composable
fun SearchScreen(
    onOpenRepo: (RepositoryDto) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenIssue: (String, String, Int) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val searched by viewModel.searched.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectMessages(viewModel.messages)
    val focusManager = LocalFocusManager.current

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar(title = stringResource(R.string.tab_search))
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            placeholder = { Text(stringResource(R.string.search_hint)) },
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear))
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                viewModel.submit()
                focusManager.clearFocus()
            })
        )
        TabRow(selectedTabIndex = tab) {
            val titles = listOf(R.string.search_tab_repos, R.string.search_tab_users, R.string.search_tab_issues)
            titles.forEachIndexed { index, titleRes ->
                Tab(
                    selected = tab == index,
                    onClick = {
                        viewModel.selectTab(index)
                        focusManager.clearFocus()
                    },
                    text = { Text(stringResource(titleRes)) }
                )
            }
        }
        when {
            !searched -> {
                if (history.isEmpty()) {
                    EmptyView(message = stringResource(R.string.search_prompt))
                } else {
                    LazyColumn(Modifier.fillMaxSize()) {
                        item(key = "history_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 8.dp, top = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.search_history),
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = viewModel::clearHistory) {
                                    Text(stringResource(R.string.clear))
                                }
                            }
                        }
                        items(history, key = { it.query }) { item ->
                            HistoryRow(
                                item = item,
                                onClick = { viewModel.applyHistory(item) },
                                onDelete = { viewModel.deleteHistory(item.query) }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
            else -> {
                PagedContent(
                    state = state,
                    onRefresh = viewModel::refresh,
                    onLoadMore = viewModel::loadMore,
                    emptyText = stringResource(R.string.search_empty),
                    modifier = Modifier.weight(1f)
                ) { item ->
                    when (item) {
                        is SearchItem.Repo -> RepoCard(repo = item.repo, onClick = { onOpenRepo(item.repo) })
                        is SearchItem.User -> UserCard(user = item.user, onClick = { onOpenUser(item.user.login) })
                        is SearchItem.Issue -> IssueCard(
                            issue = item.issue,
                            subtitle = repoFullNameFromApiUrl(item.issue.repository_url),
                            onClick = {
                                val target = parseIssueTarget(item.issue)
                                if (target != null) {
                                    onOpenIssue(target.first, target.second, target.third)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(
    item: SearchHistoryEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.History,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = item.query,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = historyTypeLabel(item.type),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = stringResource(R.string.clear),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun historyTypeLabel(type: String): String = stringResource(
    when (type) {
        "user" -> R.string.search_type_user
        "issue" -> R.string.search_type_issue
        else -> R.string.search_type_repo
    }
)
