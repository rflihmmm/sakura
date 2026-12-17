package id.rflihmmm.sakura.data

import androidx.compose.ui.graphics.ImageBitmap

data class GitHubUserProfile(
    val login: String,
    val name: String? = null,
    val avatarUrl: String? = null,
    val htmlUrl: String? = null,
    val blogUrl: String? = null,
    val avatarBitmap: ImageBitmap? = null,
)

interface GitHubUserClient {
    suspend fun fetchUser(username: String): Result<GitHubUserProfile>
    suspend fun fetchRepoContributors(repo: String): Result<List<GitHubUserProfile>>
}

expect fun createGitHubUserClient(): GitHubUserClient

private fun extractJsonString(json: String, key: String): String? {
    val regex = Regex(""""$key"\s*:\s*(?:null|"((?:[^"\\]|\\.)*)")""")
    val match = regex.find(json) ?: return null
    val raw = match.groups[1]?.value ?: return null
    return raw
        .replace("\\/", "/")
        .replace("\\\"", "\"")
        .replace("\\\\", "\\")
        .trim()
        .takeIf { it.isNotEmpty() }
}

internal fun parseGitHubUserJson(json: String, fallbackLogin: String): GitHubUserProfile {
    val login = extractJsonString(json, "login") ?: fallbackLogin
    val name = extractJsonString(json, "name")
    val avatarUrl = extractJsonString(json, "avatar_url")
    val htmlUrl = extractJsonString(json, "html_url")
    val blogUrl = (extractJsonString(json, "blog") ?: extractJsonString(json, "blog_url"))?.let { url ->
        if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
    }

    return GitHubUserProfile(
        login = login,
        name = name,
        avatarUrl = avatarUrl,
        htmlUrl = htmlUrl,
        blogUrl = blogUrl,
    )
}

internal fun parseGitHubContributorsJson(json: String): List<GitHubUserProfile> {
    val objectRegex = Regex("""\{[^{}]*\}""")
    return objectRegex.findAll(json).mapNotNull { match ->
        val obj = match.value
        val login = extractJsonString(obj, "login") ?: return@mapNotNull null
        val type = extractJsonString(obj, "type")
        if (type.equals("Bot", ignoreCase = true)) return@mapNotNull null
        GitHubUserProfile(
            login = login,
            avatarUrl = extractJsonString(obj, "avatar_url"),
            htmlUrl = extractJsonString(obj, "html_url") ?: "https://github.com/$login",
        )
    }.toList()
}
