package com.gitcove.app.ui.account

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitcove.app.R
import com.gitcove.app.data.remote.RepositoryDto
import com.gitcove.app.data.remote.UserDto
import com.gitcove.app.ui.common.AppCard
import com.gitcove.app.ui.common.CollectMessages
import com.gitcove.app.ui.common.ErrorView
import com.gitcove.app.ui.common.LoadingView
import com.gitcove.app.ui.common.PagedContent
import com.gitcove.app.ui.common.ProfileHeader
import com.gitcove.app.ui.common.RepoCard
import com.gitcove.app.ui.common.ScreenTopBar
import com.gitcove.app.ui.common.UserCard

@Composable
fun AccountScreen(
    onOpenRepo: (RepositoryDto) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: AccountViewModel = hiltViewModel()
) {
    val auth by viewModel.auth.collectAsStateWithLifecycle()
    CollectMessages(viewModel.messages)
    Column(Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = stringResource(R.string.me_title),
            actions = {
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.settings_title)
                    )
                }
            }
        )
        val user = auth.user
        when {
            auth.token == null -> LoginContent(
                loading = auth.loading,
                error = auth.loginError,
                onLogin = viewModel::login
            )
            user != null -> LoggedInContent(
                user = user,
                viewModel = viewModel,
                onOpenRepo = onOpenRepo,
                onOpenUser = onOpenUser
            )
            auth.error != null -> ErrorView(
                message = auth.error.orEmpty(),
                rateLimited = auth.rateLimited,
                resetAtMillis = auth.resetAtMillis,
                onRetry = viewModel::retryProfile
            )
            else -> LoadingView()
        }
    }
}

@Composable
private fun LoginContent(
    loading: Boolean,
    error: String?,
    onLogin: (String) -> Unit
) {
    var input by rememberSaveable { mutableStateOf("") }
    var showToken by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.login_title),
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.login_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.login_token_hint)) },
            singleLine = true,
            visualTransformation = if (showToken) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                IconButton(onClick = { showToken = !showToken }) {
                    Icon(
                        imageVector = if (showToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null
                    )
                }
            },
            isError = error != null
        )
        if (error != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = { onLogin(input) },
            enabled = !loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.login_verifying))
            } else {
                Text(stringResource(R.string.login_button))
            }
        }
        Spacer(Modifier.height(20.dp))
        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text(
                    text = stringResource(R.string.login_step_title),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(Modifier.height(8.dp))
                val steps = listOf(
                    R.string.login_step_1,
                    R.string.login_step_2,
                    R.string.login_step_3,
                    R.string.login_step_4
                )
                steps.forEach { step ->
                    Text(
                        text = stringResource(step),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.login_expired_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LoggedInContent(
    user: UserDto,
    viewModel: AccountViewModel,
    onOpenRepo: (RepositoryDto) -> Unit,
    onOpenUser: (String) -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val reposState by viewModel.repos.state.collectAsStateWithLifecycle()
    val starredState by viewModel.starred.state.collectAsStateWithLifecycle()
    val followersState by viewModel.followers.state.collectAsStateWithLifecycle()
    val followingState by viewModel.following.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        ProfileHeader(user = user)
        val titles = listOf(
            R.string.profile_repos,
            R.string.profile_starred,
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
                state = starredState,
                onRefresh = { viewModel.starred.refresh() },
                onLoadMore = { viewModel.starred.loadMore() },
                emptyText = stringResource(R.string.profile_starred_empty),
                modifier = Modifier.weight(1f)
            ) { repo -> RepoCard(repo = repo, onClick = { onOpenRepo(repo) }) }

            2 -> PagedContent(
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
