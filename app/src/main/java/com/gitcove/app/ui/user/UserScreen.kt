package com.gitcove.app.ui.user

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitcove.app.R
import com.gitcove.app.data.remote.RepositoryDto
import com.gitcove.app.data.remote.UserDto
import com.gitcove.app.ui.common.CollectMessages
import com.gitcove.app.ui.common.ErrorView
import com.gitcove.app.ui.common.LoadingView
import com.gitcove.app.ui.common.PagedContent
import com.gitcove.app.ui.common.ProfileHeader
import com.gitcove.app.ui.common.RepoCard
import com.gitcove.app.ui.common.ScreenTopBar
import com.gitcove.app.ui.common.UserCard

@Composable
fun UserScreen(
    onBack: () -> Unit,
    onOpenRepo: (RepositoryDto) -> Unit,
    onOpenUser: (String) -> Unit,
    viewModel: UserViewModel = hiltViewModel()
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    CollectMessages(viewModel.messages)
    Column(Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = profile.user?.login ?: viewModel.login.ifBlank { stringResource(R.string.user_type_user) },
            onBack = onBack
        )
        val user = profile.user
        when {
            user != null -> UserContent(
                user = user,
                viewModel = viewModel,
                onOpenRepo = onOpenRepo,
                onOpenUser = onOpenUser
            )
            profile.loading -> LoadingView()
            else -> ErrorView(
                message = profile.error.orEmpty(),
                rateLimited = profile.rateLimited,
                resetAtMillis = profile.resetAtMillis,
                onRetry = viewModel::load
            )
        }
    }
}

@Composable
private fun UserContent(
    user: UserDto,
    viewModel: UserViewModel,
    onOpenRepo: (RepositoryDto) -> Unit,
    onOpenUser: (String) -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val reposState by viewModel.repos.state.collectAsStateWithLifecycle()
    val followersState by viewModel.followers.state.collectAsStateWithLifecycle()
    val followingState by viewModel.following.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        ProfileHeader(user = user)
        val titles = listOf(
            R.string.profile_repos,
            R.string.profile_followers,
            R.string.profile_following
        )
        TabRow(selectedTabIndex = tab) {
            titles.forEachIndexed { index, titleRes ->
                Tab(
                    selected = tab == index,
                    onClick = {
                        tab = index
                        viewModel.ensureLoaded(index)
                    },
                    text = { Text(stringResource(titleRes)) }
                )
            }
        }
        when (tab) {
            0 -> PagedContent(
                state = reposState,
                onRefresh = { viewModel.repos.refresh() },
                onLoadMore = { viewModel.repos.loadMore() },
                emptyText = stringResource(R.string.profile_repos_empty),
                modifier = Modifier.weight(1f)
            ) { repo -> RepoCard(repo = repo, onClick = { onOpenRepo(repo) }) }

            1 -> PagedContent(
                state = followersState,
                onRefresh = { viewModel.followers.refresh() },
                onLoadMore = { viewModel.followers.loadMore() },
                emptyText = stringResource(R.string.profile_followers_empty),
                modifier = Modifier.weight(1f)
            ) { follower -> UserCard(user = follower, onClick = { onOpenUser(follower.login) }) }

            else -> PagedContent(
                state = followingState,
                onRefresh = { viewModel.following.refresh() },
                onLoadMore = { viewModel.following.loadMore() },
                emptyText = stringResource(R.string.profile_following_empty),
                modifier = Modifier.weight(1f)
            ) { following -> UserCard(user = following, onClick = { onOpenUser(following.login) }) }
        }
    }
}
