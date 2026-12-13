package dev.omalauncher

import dev.omalauncher.LauncherUpdates.Companion.compareVersions
import dev.omalauncher.LauncherUpdates.Companion.newerRelease
import dev.omalauncher.LauncherUpdates.Companion.trustedDownload
import java.net.URL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherUpdatesTest {
    private fun release(
        tag: String,
        draft: Boolean = false,
        prerelease: Boolean = false,
        digest: String = "sha256:${"a".repeat(64)}",
        host: String = "github.com",
    ): String {
        val name = "yd-home-${tag.removePrefix("v")}.apk"
        val url = "https://$host/ViVaLaDaniel/yd-home/releases/download/$tag/$name"
        return """{"tag_name":"$tag","draft":$draft,"prerelease":$prerelease,"assets":[{"name":"$name","state":"uploaded","size":1000,"digest":"$digest","browser_download_url":"$url"}]}"""
    }

    private fun releases(vararg r: String) = r.joinToString(",", "[", "]")

    @Test fun findsTheNewestNewerRelease() {
        val json = releases(release("v1.4.0"), release("v1.6.0"), release("v1.5.0"))
        val update = requireNotNull(newerRelease(json, "1.4.0"))
        assertEquals("1.6.0", update.version)
        assertEquals("https://github.com/ViVaLaDaniel/yd-home/releases/download/v1.6.0/yd-home-1.6.0.apk", update.url)
        assertEquals("a".repeat(64), update.digest)
    }

    @Test fun nothingWhenUpToDateOrAhead() {
        val json = releases(release("v1.4.0"), release("v1.3.0"))
        assertNull(newerRelease(json, "1.4.0"))
        assertNull(newerRelease(json, "1.5.0"))
    }

    @Test fun skipsDraftsPrereleasesAndOtherTags() {
        val json = releases(release("v2.0.0", draft = true), release("v1.9.0", prerelease = true), release("mesa-zink-26.2.4"), release("v1.4.0"))
        assertNull(newerRelease(json, "1.4.0"))
    }

    @Test fun ignoresAssetsWithoutTheExpectedDigestAndOrigin() {
        val json = releases(release("v2.0.0", digest = ""), release("v1.9.0", host = "example.test"), release("v1.4.0"))
        assertEquals("1.4.0", newerRelease(json, "1.3.0")?.version)
        assertNull(newerRelease("""[{"tag_name":"v3.0.0"}]""", "1.3.0"))
    }

    @Test fun downloadRedirectsAreLimitedToGitHubHttps() {
        assertTrue(trustedDownload(URL("https://release-assets.githubusercontent.com/update.apk")))
        assertFalse(trustedDownload(URL("http://github.com/update.apk")))
        assertFalse(trustedDownload(URL("https://github.com.example.test/update.apk")))
        assertFalse(trustedDownload(URL("https://github.com:9876/update.apk")))
    }

    @Test fun comparesVersionPartsAsNumbers() {
        assertTrue(compareVersions("1.10.0", "1.9.2") > 0)
        assertTrue(compareVersions("0.20.0", "1.0.0") < 0)
        assertEquals(0, compareVersions("1.4", "1.4.0"))
    }
}
