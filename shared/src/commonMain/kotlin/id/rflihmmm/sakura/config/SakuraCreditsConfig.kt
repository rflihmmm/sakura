package id.rflihmmm.sakura.config

/**
 * Single source of truth for Sakura repository and maintainers displayed on the About screen.
 * Contributors are fetched automatically from GitHub's repository contributors API, excluding maintainers.
 */
object SakuraCreditsConfig {
    const val REPOSITORY: String = "rflihmmm/sakura"

    val maintainers: List<String> = listOf(
        "rflihmmm",
    )

    fun isMaintainer(login: String): Boolean {
        val normalized = login.trim()
        return maintainers.any { it.trim().equals(normalized, ignoreCase = true) }
    }
}
