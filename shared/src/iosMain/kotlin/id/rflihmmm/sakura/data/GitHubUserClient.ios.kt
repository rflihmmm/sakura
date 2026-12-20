package id.rflihmmm.sakura.data

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.suspendCancellableCoroutine
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.dataTaskWithURL
import platform.Foundation.setValue
import platform.posix.memcpy
import kotlin.coroutines.resume

private class IosGitHubUserClient : GitHubUserClient {
    override suspend fun fetchUser(username: String): Result<GitHubUserProfile> {
        val body = fetchJson("https://api.github.com/users/$username")
            .getOrElse { return Result.failure(it) }
        val profile = parseGitHubUserJson(body, fallbackLogin = username)
        val bitmap = profile.avatarUrl?.let { fetchImageBitmap(it) }
        return Result.success(profile.copy(avatarBitmap = bitmap))
    }

    override suspend fun fetchRepoContributors(repo: String): Result<List<GitHubUserProfile>> {
        val body = fetchJson("https://api.github.com/repos/$repo/contributors")
            .getOrElse { return Result.failure(it) }
        return Result.success(parseGitHubContributorsJson(body))
    }

    override suspend fun fetchLatestRelease(repo: String): Result<GitHubRelease?> {
        val body = fetchJsonOrNullOn404("https://api.github.com/repos/$repo/releases/latest")
            .getOrElse { return Result.failure(it) }
            ?: return Result.success(null)
        return Result.success(parseGitHubReleaseJson(body))
    }

    private suspend fun fetchJson(endpoint: String): Result<String> {
        return fetchJsonOrNullOn404(endpoint, allow404 = false).mapCatching {
            it ?: error("GitHub API error: HTTP 404")
        }
    }

    private suspend fun fetchJsonOrNullOn404(endpoint: String, allow404: Boolean = true): Result<String?> {
        val url = NSURL.URLWithString(endpoint)
            ?: return Result.failure(IllegalArgumentException("Invalid GitHub URL"))

        return suspendCancellableCoroutine { cont ->
            val request = NSMutableURLRequest.requestWithURL(url).apply {
                setValue("application/vnd.github+json", forHTTPHeaderField = "Accept")
                setValue("Sakura-KMP-App", forHTTPHeaderField = "User-Agent")
            }
            val task = NSURLSession.sharedSession.dataTaskWithRequest(request) { data: NSData?, response, error ->
                if (!cont.isActive) return@dataTaskWithRequest
                if (error != null) {
                    cont.resume(Result.failure(IllegalStateException(error.localizedDescription)))
                    return@dataTaskWithRequest
                }
                val statusCode = (response as? NSHTTPURLResponse)?.statusCode?.toInt()
                if (allow404 && statusCode == 404) {
                    cont.resume(Result.success(null))
                    return@dataTaskWithRequest
                }
                if (statusCode != null && statusCode !in 200..299) {
                    cont.resume(Result.failure(IllegalStateException("GitHub API error: HTTP $statusCode")))
                    return@dataTaskWithRequest
                }
                val body = data?.let {
                    NSString.create(data = it, encoding = NSUTF8StringEncoding)?.toString()
                }
                if (body != null) {
                    cont.resume(Result.success(body))
                } else {
                    cont.resume(Result.failure(IllegalStateException("Empty GitHub response")))
                }
            }
            cont.invokeOnCancellation { task.cancel() }
            task.resume()
        }
    }

    private suspend fun fetchImageBitmap(imageUrl: String): ImageBitmap? {
        val url = NSURL.URLWithString(imageUrl) ?: return null
        return suspendCancellableCoroutine { cont ->
            val task = NSURLSession.sharedSession.dataTaskWithURL(url) { data: NSData?, _, _ ->
                if (!cont.isActive) return@dataTaskWithURL
                val bitmap = data?.toByteArray()?.let { bytes ->
                    runCatching { Image.makeFromEncoded(bytes).toComposeImageBitmap() }.getOrNull()
                }
                cont.resume(bitmap)
            }
            cont.invokeOnCancellation { task.cancel() }
            task.resume()
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    if (size <= 0) return ByteArray(0)
    val bytes = ByteArray(size)
    bytes.usePinned { pinned ->
        memcpy(pinned.addressOf(0), this.bytes, length)
    }
    return bytes
}

actual fun createGitHubUserClient(): GitHubUserClient {
    return IosGitHubUserClient()
}
