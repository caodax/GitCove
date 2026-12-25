package com.gitcove.app.ui.common

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>

    data class Error(
        val message: String,
        val rateLimited: Boolean = false,
        val resetAtMillis: Long = 0L
    ) : UiState<Nothing>

    data class Success<T>(
        val data: T,
        val refreshing: Boolean = false,
        val loadingMore: Boolean = false,
        val endReached: Boolean = false
    ) : UiState<T>
}
