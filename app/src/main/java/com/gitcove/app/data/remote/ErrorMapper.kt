package com.gitcove.app.data.remote

import android.content.Context
import com.gitcove.app.R
import com.gitcove.app.data.AppError
import dagger.hilt.android.qualifiers.ApplicationContext
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ErrorMapper @Inject constructor(@ApplicationContext private val context: Context) {

    fun fromResponse(response: Response<*>): AppError {
        val code = response.code()
        val headers = response.headers()
        val remaining = headers["x-ratelimit-remaining"]
        val resetSeconds = headers["x-ratelimit-reset"]?.toLongOrNull() ?: 0L
        // 次级限流（secondary rate limit）不会把 remaining 打到 0，而是返回 retry-after
        val retryAfterSeconds = headers["retry-after"]?.trim()?.toLongOrNull()

        if (code == 403 && (remaining == "0" || retryAfterSeconds != null)) {
            val resetAtMillis = if (retryAfterSeconds != null) {
                System.currentTimeMillis() + retryAfterSeconds * 1000L
            } else {
                resetSeconds * 1000L
            }
            return AppError(
                message = context.getString(R.string.error_rate_limit),
                rateLimited = true,
                resetAtMillis = resetAtMillis,
                code = code
            )
        }
        if (code == 429) {
            return AppError(
                message = context.getString(R.string.error_rate_limit),
                rateLimited = true,
                resetAtMillis = resetSeconds * 1000L,
                code = code
            )
        }

        val messageRes = when (code) {
            401 -> R.string.error_unauthorized
            403 -> R.string.error_forbidden
            404 -> R.string.error_not_found
            422 -> R.string.error_unprocessable
            in 500..599 -> R.string.error_server
            else -> R.string.error_unknown
        }
        return AppError(message = context.getString(messageRes), code = code)
    }

    fun network(): AppError = AppError(context.getString(R.string.error_network))
    fun timeout(): AppError = AppError(context.getString(R.string.error_timeout))
    fun parse(): AppError = AppError(context.getString(R.string.error_parse))
    fun unknown(): AppError = AppError(context.getString(R.string.error_unknown))
    fun loginRequired(): AppError =
        AppError(context.getString(R.string.error_login_required), code = 401)
}
