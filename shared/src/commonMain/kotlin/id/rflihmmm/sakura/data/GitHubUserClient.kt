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

data class GitHubReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long = 0L,
    val contentType: String? = null,
)

data class GitHubRelease(
    val tagName: String,
    val name: String? = null,
    val body: String? = null,
    val htmlUrl: String,
    val publishedAt: String? = null,
    val isPrerelease: Boolean = false,
    val assets: List<GitHubReleaseAsset> = emptyList(),
) {
    val apkAsset: GitHubReleaseAsset?
        get() = assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
}

interface GitHubUserClient {
    suspend fun fetchUser(username: String): Result<GitHubUserProfile>
    suspend fun fetchRepoContributors(repo: String): Result<List<GitHubUserProfile>>
    suspend fun fetchLatestRelease(repo: String): Result<GitHubRelease?>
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

internal fun parseGitHubReleaseJson(json: String): GitHubRelease? {
    val topLevel = extractTopLevelJsonFields(json)
    val tagName = topLevel["tag_name"]?.let(::unescapeJsonString)?.takeIf { it.isNotEmpty() }
        ?: return null
    val htmlUrl = topLevel["html_url"]?.let(::unescapeJsonString)?.takeIf { it.isNotEmpty() }
        ?: return null
    val name = topLevel["name"]?.let(::unescapeJsonString)?.takeIf { it.isNotEmpty() }
    val body = topLevel["body"]?.let(::unescapeJsonString)?.takeIf { it.isNotEmpty() }
    val publishedAt = topLevel["published_at"]?.let(::unescapeJsonString)?.takeIf { it.isNotEmpty() }
    val isPrerelease = topLevel["prerelease"] == "true"

    val assetsRaw = topLevel["assets"]
    val assets = if (assetsRaw != null && assetsRaw.startsWith("[")) {
        splitTopLevelJsonObjects(assetsRaw).mapNotNull { assetJson ->
            val assetFields = extractTopLevelJsonFields(assetJson)
            val assetName = assetFields["name"]?.let(::unescapeJsonString)?.takeIf { it.isNotEmpty() }
                ?: return@mapNotNull null
            val downloadUrl = assetFields["browser_download_url"]?.let(::unescapeJsonString)?.takeIf { it.isNotEmpty() }
                ?: return@mapNotNull null
            val sizeBytes = assetFields["size"]?.toLongOrNull() ?: 0L
            val contentType = assetFields["content_type"]?.let(::unescapeJsonString)?.takeIf { it.isNotEmpty() }
            GitHubReleaseAsset(
                name = assetName,
                downloadUrl = downloadUrl,
                sizeBytes = sizeBytes,
                contentType = contentType,
            )
        }
    } else {
        emptyList()
    }

    return GitHubRelease(
        tagName = tagName,
        name = name,
        body = body,
        htmlUrl = htmlUrl,
        publishedAt = publishedAt,
        isPrerelease = isPrerelease,
        assets = assets,
    )
}

/**
 * Compares semantic version strings (e.g. "1.0", "v1.2.0", "1.2.0-beta.1") and returns true
 * if [latestTag] represents a newer release than [currentVersion].
 */
internal fun normalizeVersionTag(raw: String): String {
    return raw.trim().removePrefix("v").removePrefix("V").trim()
}

internal fun isNewerVersion(currentVersion: String, latestTag: String): Boolean {
    val current = parseVersionParts(currentVersion) ?: return false
    val latest = parseVersionParts(latestTag) ?: return false

    val maxLen = maxOf(current.numbers.size, latest.numbers.size)
    for (i in 0 until maxLen) {
        val curNum = current.numbers.getOrElse(i) { 0 }
        val latNum = latest.numbers.getOrElse(i) { 0 }
        if (latNum != curNum) {
            return latNum > curNum
        }
    }

    // Equal numeric version: stable release is newer than a prerelease of the same version.
    return current.isPrerelease && !latest.isPrerelease
}

private data class ParsedVersion(
    val numbers: List<Int>,
    val isPrerelease: Boolean,
)

private fun parseVersionParts(raw: String): ParsedVersion? {
    val trimmed = raw.trim().removePrefix("v").removePrefix("V").trim()
    if (trimmed.isEmpty()) return null
    val withoutBuild = trimmed.substringBefore("+")
    val dashIndex = withoutBuild.indexOf('-')
    val core = if (dashIndex >= 0) withoutBuild.substring(0, dashIndex) else withoutBuild
    val isPrerelease = dashIndex >= 0
    val parts = core.split('.').map { segment ->
        segment.toIntOrNull() ?: return null
    }
    if (parts.isEmpty()) return null
    return ParsedVersion(numbers = parts, isPrerelease = isPrerelease)
}

private fun unescapeJsonString(rawQuotedOrPlain: String): String {
    val inner = if (rawQuotedOrPlain.startsWith("\"") && rawQuotedOrPlain.endsWith("\"") && rawQuotedOrPlain.length >= 2) {
        rawQuotedOrPlain.substring(1, rawQuotedOrPlain.length - 1)
    } else {
        rawQuotedOrPlain
    }
    val sb = StringBuilder(inner.length)
    var i = 0
    while (i < inner.length) {
        val c = inner[i]
        if (c == '\\' && i + 1 < inner.length) {
            when (val next = inner[i + 1]) {
                'n' -> sb.append('\n')
                'r' -> sb.append('\r')
                't' -> sb.append('\t')
                '"' -> sb.append('"')
                '\\' -> sb.append('\\')
                '/' -> sb.append('/')
                else -> sb.append(next)
            }
            i += 2
        } else {
            sb.append(c)
            i++
        }
    }
    return sb.toString().trim()
}

private fun extractTopLevelJsonFields(jsonObject: String): Map<String, String> {
    val result = LinkedHashMap<String, String>()
    val s = jsonObject.trim()
    if (!s.startsWith("{")) return result
    var i = 1
    while (i < s.length) {
        i = skipWhitespace(s, i)
        if (i >= s.length || s[i] == '}') break
        if (s[i] == ',') {
            i++
            continue
        }
        if (s[i] != '"') {
            i++
            continue
        }
        val keyEnd = findStringEnd(s, i)
        val key = unescapeJsonString(s.substring(i, keyEnd + 1))
        i = skipWhitespace(s, keyEnd + 1)
        if (i >= s.length || s[i] != ':') break
        i = skipWhitespace(s, i + 1)
        if (i >= s.length) break
        val valueStart = i
        val valueEnd = findValueEnd(s, valueStart)
        val rawValue = s.substring(valueStart, valueEnd + 1).trim()
        if (rawValue != "null") {
            result[key] = rawValue
        }
        i = valueEnd + 1
    }
    return result
}

private fun splitTopLevelJsonObjects(jsonArray: String): List<String> {
    val result = mutableListOf<String>()
    val s = jsonArray.trim()
    if (!s.startsWith("[")) return result
    var i = 1
    while (i < s.length) {
        i = skipWhitespace(s, i)
        if (i >= s.length || s[i] == ']') break
        if (s[i] == ',') {
            i++
            continue
        }
        val end = findValueEnd(s, i)
        val item = s.substring(i, end + 1).trim()
        if (item.startsWith("{")) {
            result.add(item)
        }
        i = end + 1
    }
    return result
}

private fun skipWhitespace(s: String, start: Int): Int {
    var i = start
    while (i < s.length && s[i].isWhitespace()) i++
    return i
}

private fun findStringEnd(s: String, startQuote: Int): Int {
    var i = startQuote + 1
    while (i < s.length) {
        val c = s[i]
        if (c == '\\') {
            i += 2
            continue
        }
        if (c == '"') return i
        i++
    }
    return s.length - 1
}

private fun findValueEnd(s: String, start: Int): Int {
    if (start >= s.length) return s.length - 1
    return when (s[start]) {
        '"' -> findStringEnd(s, start)
        '{', '[' -> {
            var depth = 0
            var i = start
            while (i < s.length) {
                when (s[i]) {
                    '"' -> i = findStringEnd(s, i)
                    '{', '[' -> depth++
                    '}', ']' -> {
                        depth--
                        if (depth == 0) return i
                    }
                }
                i++
            }
            s.length - 1
        }
        else -> {
            var i = start
            while (i < s.length && s[i] != ',' && s[i] != '}' && s[i] != ']' && !s[i].isWhitespace()) {
                i++
            }
            (i - 1).coerceAtLeast(start)
        }
    }
}
