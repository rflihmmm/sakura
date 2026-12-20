package id.rflihmmm.sakura.data

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private class AndroidGitHubUserClient : GitHubUserClient {
    override suspend fun fetchUser(username: String): Result<GitHubUserProfile> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val body = fetchJson("https://api.github.com/users/$username")
                val profile = parseGitHubUserJson(body, fallbackLogin = username)
                val avatarBitmap = profile.avatarUrl?.let { fetchBitmap(it) }
                profile.copy(avatarBitmap = avatarBitmap)
            }
        }
    }

    override suspend fun fetchRepoContributors(repo: String): Result<List<GitHubUserProfile>> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val body = fetchJson("https://api.github.com/repos/$repo/contributors")
                parseGitHubContributorsJson(body)
            }
        }
    }

    override suspend fun fetchLatestRelease(repo: String): Result<GitHubRelease?> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val body = fetchJsonOrNullOn404("https://api.github.com/repos/$repo/releases/latest")
                    ?: return@runCatching null
                parseGitHubReleaseJson(body)
            }
        }
    }

    private fun fetchJson(endpoint: String): String {
        return fetchJsonOrNullOn404(endpoint, allow404 = false)
            ?: error("GitHub API error: HTTP 404")
    }

    private fun fetchJsonOrNullOn404(endpoint: String, allow404: Boolean = true): String? {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Sakura-KMP-App")
        }
        return try {
            val code = conn.responseCode
            if (allow404 && code == HttpURLConnection.HTTP_NOT_FOUND) {
                return null
            }
            if (code !in 200..299) {
                error("GitHub API error: HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchBitmap(imageUrl: String): ImageBitmap? {
        return runCatching {
            val conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("User-Agent", "Sakura-KMP-App")
            }
            try {
                if (conn.responseCode !in 200..299) return null
                val bytes = conn.inputStream.use { it.readBytes() }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}

actual fun createGitHubUserClient(): GitHubUserClient {
    return AndroidGitHubUserClient()
}
