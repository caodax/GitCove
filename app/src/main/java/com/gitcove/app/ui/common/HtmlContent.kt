package com.gitcove.app.ui.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView

/**
 * 把 GitHub API 直接返回的 README 网页片段放进 WebView 展示，
 * 自动适配深色 / 浅色主题，链接点击后跳转到系统浏览器。
 */
@Composable
fun HtmlContent(html: String, modifier: Modifier = Modifier) {
    val background = MaterialTheme.colorScheme.surface
    val foreground = MaterialTheme.colorScheme.onSurface
    val dark = background.luminance() < 0.5f
    val styled = remember(html, dark, foreground, background) {
        wrapHtml(html, dark, foreground, background)
    }
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(background.toArgb())
                settings.javaScriptEnabled = false
                settings.domStorageEnabled = false
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val url = request?.url?.toString() ?: return false
                        return openExternally(view?.context, url)
                    }
                }
            }
        },
        update = { webView ->
            webView.setBackgroundColor(background.toArgb())
            webView.loadDataWithBaseURL("https://github.com/", styled, "text/html", "utf-8", null)
        }
    )
}

private fun openExternally(context: Context?, url: String): Boolean {
    if (context == null) return true
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        true
    }
}

private fun wrapHtml(html: String, dark: Boolean, foreground: Color, background: Color): String {
    val fg = hex(foreground)
    val bg = hex(background)
    val codeBg = if (dark) "#161B22" else "#F6F8FA"
    val border = if (dark) "#30363D" else "#D0D7DE"
    val link = if (dark) "#4493F8" else "#0969DA"
    val muted = if (dark) "#8D96A0" else "#57606A"
    return """
        <!DOCTYPE html>
        <html><head><meta charset="utf-8"/>
        <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
        <style>
        body{font-family:-apple-system,Roboto,sans-serif;font-size:14px;line-height:1.65;color:$fg;background:$bg;margin:0;padding:12px 14px;word-wrap:break-word;}
        a{color:$link;text-decoration:none;}
        img{max-width:100%;height:auto;}
        pre{background:$codeBg;padding:10px;border-radius:6px;overflow-x:auto;border:1px solid $border;}
        code{font-family:monospace;font-size:12px;}
        h1,h2{border-bottom:1px solid $border;padding-bottom:4px;}
        table{border-collapse:collapse;display:block;overflow-x:auto;}
        th,td{border:1px solid $border;padding:6px 10px;}
        blockquote{border-left:3px solid $border;margin:0;padding-left:10px;color:$muted;}
        </style></head><body>$html</body></html>
    """.trimIndent()
}

private fun hex(color: Color): String = String.format("#%06X", 0xFFFFFF and color.toArgb())
