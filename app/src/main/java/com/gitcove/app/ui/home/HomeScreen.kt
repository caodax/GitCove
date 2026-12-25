package com.gitcove.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitcove.app.R
import com.gitcove.app.data.remote.RepositoryDto
import com.gitcove.app.ui.common.CollectMessages
import com.gitcove.app.ui.common.PagedContent
import com.gitcove.app.ui.common.RepoCard
import com.gitcove.app.ui.common.ScreenTopBar

@Composable
fun HomeScreen(
    onOpenRepo: (RepositoryDto) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    CollectMessages(viewModel.messages)

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar(title = stringResource(R.string.home_title))
        TabRow(selectedTabIndex = tab) {
            Tab(
                selected = tab == 0,
                onClick = { viewModel.selectTab(0) },
                text = { Text(stringResource(R.string.home_tab_hot)) }
            )
            Tab(
                selected = tab == 1,
                onClick = { viewModel.selectTab(1) },
                text = { Text(stringResource(R.string.home_tab_trending)) }
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = language == null,
                    onClick = { viewModel.selectLanguage(null) },
                    label = { Text(stringResource(R.string.home_language_all)) }
                )
            }
            items(HomeViewModel.LANGUAGES) { lang ->
                FilterChip(
                    selected = language == lang,
                    onClick = { viewModel.selectLanguage(lang) },
                    label = { Text(lang) }
                )
            }
        }
        PagedContent(
            state = state,
            onRefresh = viewModel::refresh,
            onLoadMore = viewModel::loadMore,
            emptyText = stringResource(R.string.home_empty),
            modifier = Modifier.weight(1f)
        ) { repo ->
            RepoCard(repo = repo, onClick = { onOpenRepo(repo) })
        }
    }
}
