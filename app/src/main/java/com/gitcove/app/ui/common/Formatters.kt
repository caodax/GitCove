package com.gitcove.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.gitcove.app.R
import com.gitcove.app.data.remote.IssueDto
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun formatCount(count: Int): String =
    if (count >= 10000) String.format(Locale.CHINA, "%.1f万", count / 10000f) else count.toString()

fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(Locale.CHINA, "%.1f KB", bytes / 1024f)
    else -> String.format(Locale.CHINA, "%.1f MB", bytes / (1024f * 1024f))
}

fun parseIsoTime(iso: String?): Long? {
    if (iso.isNullOrBlank()) return null
    return try {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        format.parse(iso)?.time
    } catch (e: Exception) {
        null
    }
}

private fun formatDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(millis))

@Composable
fun relativeTime(iso: String?): String {
    val millis = parseIsoTime(iso) ?: return ""
    val diff = System.currentTimeMillis() - millis
    val minute = 60_000L
    val hour = 60 * minute
    val day = 24 * hour
    return when {
        diff < 0 -> formatDate(millis)
        diff < minute -> stringResource(R.string.time_just_now)
        diff < hour -> stringResource(R.string.time_minutes_ago, (diff / minute).toInt())
        diff < day -> stringResource(R.string.time_hours_ago, (diff / hour).toInt())
        diff < 30 * day -> stringResource(R.string.time_days_ago, (diff / day).toInt())
        else -> formatDate(millis)
    }
}

@Composable
fun remainingTimeText(resetAtMillis: Long): String {
    val diff = resetAtMillis - System.currentTimeMillis()
    return when {
        diff <= 0 -> stringResource(R.string.time_less_than_minute)
        diff < 60_000 -> stringResource(R.string.time_seconds, (diff / 1000).toInt().coerceAtLeast(1))
        diff < 3_600_000 -> stringResource(R.string.time_minutes, (diff / 60_000).toInt())
        else -> stringResource(R.string.time_hours, (diff / 3_600_000).toInt())
    }
}

fun languageColor(language: String?): Color = when (language?.lowercase()) {
    "kotlin" -> Color(0xFFA97BFF)
    "java" -> Color(0xFFB07219)
    "python" -> Color(0xFF3572A5)
    "javascript" -> Color(0xFFF1E05A)
    "typescript" -> Color(0xFF3178C6)
    "go" -> Color(0xFF00ADD8)
    "rust" -> Color(0xFFDEA584)
    "c", "c++", "cpp", "h" -> Color(0xFF555555)
    "c#" -> Color(0xFF178600)
    "swift" -> Color(0xFFF05138)
    "dart" -> Color(0xFF00B4AB)
    "ruby" -> Color(0xFF701516)
    "php" -> Color(0xFF4F5D95)
    "shell" -> Color(0xFF89E051)
    "html" -> Color(0xFFE34C26)
    "css" -> Color(0xFF563D7C)
    "vue" -> Color(0xFF41B883)
    else -> Color(0xFF8B949E)
}

fun labelColor(hex: String): Color {
    return try {
        val cleaned = hex.removePrefix("#")
        Color(("FF$cleaned").toLong(16))
    } catch (e: Exception) {
        Color(0xFF8B949E)
    }
}

fun repoFullNameFromApiUrl(url: String?): String {
    if (url.isNullOrBlank()) return ""
    val marker = "/repos/"
    val index = url.indexOf(marker)
    return if (index >= 0) url.substring(index + marker.length).trim('/') else ""
}

fun parseIssueTarget(issue: IssueDto): Triple<String, String, Int>? {
    val full = repoFullNameFromApiUrl(issue.repository_url)
    if (full.contains("/")) {
        val owner = full.substringBefore("/")
        val repo = full.substringAfter("/")
        if (owner.isNotBlank() && repo.isNotBlank() && issue.number > 0) {
            return Triple(owner, repo, issue.number)
        }
    }
    val html = issue.html_url ?: return null
    val parts = html
        .removePrefix("https://github.com/")
        .removePrefix("http://github.com/")
        .split("/")
    if (parts.size >= 4) {
        val number = parts[3].toIntOrNull() ?: return null
        if (parts[0].isNotBlank() && parts[1].isNotBlank()) {
            return Triple(parts[0], parts[1], number)
        }
    }
    return null
}

fun daysAgo(days: Int): String {
    val calendar = Calendar.getInstance()
    calendar.add(Calendar.DAY_OF_YEAR, -days)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
}
