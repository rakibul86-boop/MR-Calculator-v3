package com.example

import com.example.data.OpenSourceLibrary
import com.example.data.prefs.AppMetadataConfig
import com.example.data.prefs.FeatureFlagsConfig
import com.example.data.prefs.PolicyConfig
import com.example.data.remote.RemoteConfigParser
import com.example.util.SupportedLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V3FeaturesTest {

    @Test
    fun deriveGitHubLatestReleaseApiUrl_handlesValidAndInvalidUrls() {
        assertEquals(
            "https://api.github.com/repos/example/calcx-pro/releases/latest",
            RemoteConfigParser.deriveGitHubLatestReleaseApiUrl("https://github.com/example/calcx-pro")
        )
        assertEquals(
            "https://api.github.com/repos/example/calcx-pro/releases/latest",
            RemoteConfigParser.deriveGitHubLatestReleaseApiUrl("https://github.com/example/calcx-pro.git")
        )
        assertEquals("", RemoteConfigParser.deriveGitHubLatestReleaseApiUrl("http://github.com/example/calcx-pro"))
        assertEquals("", RemoteConfigParser.deriveGitHubLatestReleaseApiUrl("https://gitlab.com/example/calcx-pro"))
        assertEquals("", RemoteConfigParser.deriveGitHubLatestReleaseApiUrl("https://github.com/onlyowner"))
    }

    @Test
    fun parseGitHubReleaseJson_parsesAssetsAndBlocksInsecureUrls() {
        val json = """
            {
              "tag_name": "v3.1.0",
              "name": "CalcX Pro 3.1.0",
              "body": "Bug fixes and performance improvements.",
              "published_at": "2026-12-26T10:00:00Z",
              "html_url": "https://github.com/example/calcx-pro/releases/tag/v3.1.0",
              "zipball_url": "https://api.github.com/repos/example/calcx-pro/zipball/v3.1.0",
              "assets": [
                {
                  "name": "CalcX-Pro-v3.1.0-universal.apk",
                  "browser_download_url": "https://github.com/example/calcx-pro/releases/download/v3.1.0/app.apk",
                  "size": 19234567,
                  "content_type": "application/vnd.android.package-archive"
                },
                {
                  "name": "bad-http.apk",
                  "browser_download_url": "http://evil.example.com/bad.apk",
                  "size": 1234,
                  "content_type": "application/octet-stream"
                }
              ]
            }
        """.trimIndent()

        val parsed = RemoteConfigParser.parseGitHubReleaseJson(json)
        assertNotNull(parsed)
        assertEquals("v3.1.0", parsed!!.tagName)
        assertEquals("CalcX Pro 3.1.0", parsed.releaseName)
        assertEquals(1, parsed.assets.size)
        assertEquals("CalcX-Pro-v3.1.0-universal.apk", parsed.assets.first().name)
        assertNull(RemoteConfigParser.parseGitHubReleaseJson("{}"))
    }

    @Test
    fun isNewerVersion_comparesNumericComponentsProperly() {
        assertTrue(RemoteConfigParser.isNewerVersion("3.0", "3.0.1"))
        assertTrue(RemoteConfigParser.isNewerVersion("3.0", "v3.1"))
        assertTrue(RemoteConfigParser.isNewerVersion("2.9.9", "3.0"))
        assertFalse(RemoteConfigParser.isNewerVersion("3.0", "3.0.0"))
        assertFalse(RemoteConfigParser.isNewerVersion("3.1", "3.0.9"))
        assertFalse(RemoteConfigParser.isNewerVersion("3.0", "invalid"))
    }

    @Test
    fun canSubmitFeedback_enforcesCooldownWindow() {
        val base = 1_700_000_000_000L
        assertTrue(RemoteConfigParser.canSubmitFeedback(0L, base))
        assertFalse(RemoteConfigParser.canSubmitFeedback(base, base + 10_000L))
        assertTrue(RemoteConfigParser.canSubmitFeedback(base, base + RemoteConfigParser.FEEDBACK_COOLDOWN_MS))
    }

    @Test
    fun supportedLanguage_resolvesNativeLanguagesAndRtl() {
        assertEquals(SupportedLanguage.ENGLISH, SupportedLanguage.fromCode("en"))
        assertEquals(SupportedLanguage.HINDI, SupportedLanguage.fromCode("hi"))
        assertEquals(SupportedLanguage.BENGALI, SupportedLanguage.fromCode("bn"))
        assertEquals(SupportedLanguage.URDU, SupportedLanguage.fromCode("ur"))
        assertEquals(SupportedLanguage.ARABIC, SupportedLanguage.fromCode("AR"))
        assertEquals(SupportedLanguage.ENGLISH, SupportedLanguage.fromCode("xx"))

        assertFalse(SupportedLanguage.ENGLISH.isRtl)
        assertFalse(SupportedLanguage.HINDI.isRtl)
        assertFalse(SupportedLanguage.BENGALI.isRtl)
        assertTrue(SupportedLanguage.URDU.isRtl)
        assertTrue(SupportedLanguage.ARABIC.isRtl)
    }

    @Test
    fun parseFromMap_sanitizesV3Urls() {
        val raw = mapOf<String, Any?>(
            "configVersion" to 5L,
            "displayAppName" to "CalcX Pro",
            "latestVersionName" to "3.0",
            "latestVersionCode" to 3L,
            "githubRepoUrl" to "https://github.com/example/calcx-pro",
            "universalApkUrl" to "http://insecure.example.com/app.apk",
            "telegramSupportUrl" to "https://t.me/example_support",
            "releaseSha256" to "deadbeef",
            "releaseFileSize" to "18.2 MB"
        )
        val (_, meta, _) = RemoteConfigParser.parseFromMap(
            data = raw,
            fallbackMeta = AppMetadataConfig(),
            fallbackPolicy = PolicyConfig(),
            fallbackFlags = FeatureFlagsConfig()
        )
        assertEquals("CalcX Pro", meta.displayAppName)
        assertEquals("https://github.com/example/calcx-pro", meta.githubRepoUrl)
        assertEquals("", meta.universalApkUrl)
        assertEquals("https://t.me/example_support", meta.telegramSupportUrl)
        assertEquals("deadbeef", meta.releaseSha256)
        assertEquals("18.2 MB", meta.releaseFileSize)
    }

    @Test
    fun encodeDecodeLicensesJson_preservesHttpsLicenseUrlAndBlocksHttp() {
        val libs = listOf(
            OpenSourceLibrary(
                name = "Test Lib",
                version = "1.0",
                organization = "Test Org",
                licenseType = "Apache License 2.0",
                copyrightNotice = "Copyright Test",
                licenseText = "Text",
                licenseUrl = "https://www.apache.org/licenses/LICENSE-2.0"
            ),
            OpenSourceLibrary(
                name = "Insecure Lib",
                version = "1.0",
                organization = "Test Org",
                licenseType = "Custom",
                copyrightNotice = "Copyright Test",
                licenseText = "Text",
                licenseUrl = "http://insecure.example.com/license"
            )
        )
        val encoded = RemoteConfigParser.encodeLicensesJson(libs)
        val decoded = RemoteConfigParser.decodeLicensesJson(encoded)
        assertEquals(2, decoded.size)
        assertEquals("https://www.apache.org/licenses/LICENSE-2.0", decoded[0].licenseUrl)
        assertEquals("", decoded[1].licenseUrl)
    }
}
