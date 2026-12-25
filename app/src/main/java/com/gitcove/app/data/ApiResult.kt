package com.gitcove.app.data

sealed interface ApiResult<out T> {
    data class Ok<T>(val data: T) : ApiResult<T>
    data class Error(val error: AppError) : ApiResult<Nothing>
}

data class AppError(
    val message: String,
    val rateLimited: Boolean = false,
    val resetAtMillis: Long = 0L,
    val code: Int = 0
)

inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Ok -> ApiResult.Ok(transform(data))
    is ApiResult.Error -> this
}
