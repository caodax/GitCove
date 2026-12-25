package com.gitcove.app.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gitcove.app.R
import com.gitcove.app.data.local.CacheDao
import com.gitcove.app.data.local.SettingsStore
import com.gitcove.app.data.local.ThemeMode
import com.gitcove.app.data.local.TokenStore
import com.gitcove.app.ui.common.formatBytes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
    private val tokenStore: TokenStore,
    private val cacheDao: CacheDao,
    @ApplicationContext private val context: Context
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settingsStore.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val loggedIn: StateFlow<Boolean> = tokenStore.token
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, tokenStore.currentToken() != null)

    private val _cacheSize = MutableStateFlow(formatBytes(0))
    val cacheSize: StateFlow<String> = _cacheSize.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        refreshCacheSize()
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch {
            settingsStore.setThemeMode(mode)
        }
    }

    private fun refreshCacheSize() {
        viewModelScope.launch {
            _cacheSize.value = try {
                formatBytes(cacheDao.totalBytes())
            } catch (e: Exception) {
                formatBytes(0)
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            try {
                cacheDao.clear()
            } catch (e: Exception) {
                // 清理失败时仍然刷新显示
            }
            _cacheSize.value = formatBytes(0)
            _messages.tryEmit(context.getString(R.string.settings_cache_cleared))
        }
    }

    fun logout() {
        tokenStore.clear()
        _messages.tryEmit(context.getString(R.string.logout_success))
    }
}
