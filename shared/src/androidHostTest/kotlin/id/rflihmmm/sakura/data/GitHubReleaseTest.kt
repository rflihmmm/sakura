package id.rflihmmm.sakura.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GitHubReleaseTest {
    @Test
    fun parseGitHubReleaseJson_extractsTopLevelFieldsAndApkAsset() {
        val json = """
            {
              "url": "https://api.github.com/repos/rflihmmm/sakura/releases/123",
              "html_url": "https://github.com/rflihmmm/sakura/releases/tag/v1.2.0",
              "tag_name": "v1.2.0",
              "name": "Sakura v1.2.0",
              "prerelease": false,
              "published_at": "2026-12-20T08:00:00Z",
              "author": {
                "login": "rflihmmm",
                "html_url": "https://github.com/rflihmmm"
              },
              "assets": [
                {
                  "name": "checksums.txt",
                  "content_type": "text/plain",
                  "size": 512,
                  "browser_download_url": "https://github.com/rflihmmm/sakura/releases/download/v1.2.0/checksums.txt"
                },
                {
                  "name": "sakura-v1.2.0.apk",
                  "content_type": "application/vnd.android.package-archive",
                  "size": 15728640,
                  "browser_download_url": "https://github.com/rflihmmm/sakura/releases/download/v1.2.0/sakura-v1.2.0.apk"
                }
              ],
              "body": "- Added GitHub release updater\n- Redesigned About card"
            }
        """.trimIndent()

        val release = parseGitHubReleaseJson(json)
        assertNotNull(release)
        assertEquals("v1.2.0", release.tagName)
        assertEquals("Sakura v1.2.0", release.name)
        assertEquals("https://github.com/rflihmmm/sakura/releases/tag/v1.2.0", release.htmlUrl)
        assertFalse(release.isPrerelease)
        assertEquals("- Added GitHub release updater\n- Redesigned About card", release.body)
        assertEquals(2, release.assets.size)

        val apk = release.apkAsset
        assertNotNull(apk)
        assertEquals("sakura-v1.2.0.apk", apk.name)
        assertEquals(15728640L, apk.sizeBytes)
        assertEquals(
            "https://github.com/rflihmmm/sakura/releases/download/v1.2.0/sakura-v1.2.0.apk",
            apk.downloadUrl,
        )
    }

    @Test
    fun parseGitHubReleaseJson_returnsNullWhenTagMissing() {
        assertNull(parseGitHubReleaseJson("""{"message":"Not Found"}"""))
    }

    @Test
    fun isNewerVersion_comparesSemanticVersionsCorrectly() {
        assertTrue(isNewerVersion("1.0", "v1.1.0"))
        assertTrue(isNewerVersion("1.0.0", "v1.0.1"))
        assertTrue(isNewerVersion("v1.2.0-beta.1", "v1.2.0"))

        assertFalse(isNewerVersion("1.0", "v1.0.0"))
        assertFalse(isNewerVersion("v1.2.0", "v1.2.0"))
        assertFalse(isNewerVersion("v1.3.0", "v1.2.9"))
        assertFalse(isNewerVersion("", "v1.0.0"))
        assertFalse(isNewerVersion("1.0.0", "invalid-tag"))
    }
}
