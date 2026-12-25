package com.gitcove.app.data.remote

import com.gitcove.app.data.local.TokenStore
import okhttp3.Interceptor
import okhttp3.Response

/**
 * 统一给每个请求加上 GitHub 要求的请求头，并在已登录时附带令牌。
 * 令牌只从本机安全存储读取，不写在代码里。
 */
class AuthInterceptor(private val tokenStore: TokenStore) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val builder = original.newBuilder()

        if (original.header("Accept") == null) {
            builder.header("Accept", "application/vnd.github+json")
        }
        builder.header("X-GitHub-Api-Version", "2022-11-28")
        builder.header("User-Agent", "GitHubClient-Android")

        val token = tokenStore.currentToken()
        if (!token.isNullOrBlank() && original.header("Authorization") == null) {
            builder.header("Authorization", "Bearer $token")
        }
        return chain.proceed(builder.build())
    }
}
