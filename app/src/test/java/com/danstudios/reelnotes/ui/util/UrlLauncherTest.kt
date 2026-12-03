package com.danstudios.reelnotes.ui.util

import com.danstudios.reelnotes.domain.util.UrlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class UrlLauncherTest {

    @Test
    fun `sanitizeUrl returns null for null or blank input`() {
        assertNull(UrlLauncher.sanitizeUrl(null))
        assertNull(UrlLauncher.sanitizeUrl(""))
        assertNull(UrlLauncher.sanitizeUrl("   "))
    }

    @Test
    fun `sanitizeUrl prepends https when scheme is missing`() {
        val input = "www.instagram.com/reel/DDh2O36IEyL/"
        val expected = "https://www.instagram.com/reel/DDh2O36IEyL/"
        assertEquals(expected, UrlLauncher.sanitizeUrl(input))
    }

    @Test
    fun `sanitizeUrl preserves existing http and https schemes and trims whitespace`() {
        val httpInput = "  http://example.com/reel/123  "
        val expectedHttp = "http://example.com/reel/123"
        assertEquals(expectedHttp, UrlLauncher.sanitizeUrl(httpInput))

        val httpsInput = "  https://www.instagram.com/reel/DDh2O36IEyL/  "
        val expectedHttps = "https://www.instagram.com/reel/DDh2O36IEyL/"
        assertEquals(expectedHttps, UrlLauncher.sanitizeUrl(httpsInput))
    }

    @Test
    fun `sample reel URL is a valid extractable Instagram Reel URL`() {
        assertEquals("https://www.instagram.com/reel/Cn2gskgLzBA", UrlLauncher.SAMPLE_REEL_URL)
        val parsed = UrlParser.extractReelInfo(UrlLauncher.SAMPLE_REEL_URL)
        assertNotNull(parsed)
        assertEquals("Cn2gskgLzBA", parsed?.shortcode)
    }

    @Test
    fun `buildPrivacyPolicyUrl normalizes trailing slash and optional language query`() {
        assertEquals(
            "https://clipmemo.dnabil.ovh/privacy",
            UrlLauncher.buildPrivacyPolicyUrl("https://clipmemo.dnabil.ovh/")
        )
        assertEquals(
            "https://clipmemo.dnabil.ovh/privacy?lang=fr",
            UrlLauncher.buildPrivacyPolicyUrl("https://clipmemo.dnabil.ovh/", "fr")
        )
        assertEquals(
            "https://clipmemo.dnabil.ovh/privacy?lang=en",
            UrlLauncher.buildPrivacyPolicyUrl("https://clipmemo.dnabil.ovh", "EN")
        )
        assertEquals(
            "https://clipmemo.dnabil.ovh/privacy",
            UrlLauncher.buildPrivacyPolicyUrl("https://clipmemo.dnabil.ovh", "de")
        )
    }

    @Test
    fun `play store URIs target official com danstudios clipmemo package`() {
        assertEquals("com.danstudios.clipmemo", UrlLauncher.PLAY_STORE_PACKAGE_ID)
        assertEquals(
            "market://details?id=com.danstudios.clipmemo",
            UrlLauncher.buildPlayStoreMarketUri()
        )
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.danstudios.clipmemo",
            UrlLauncher.buildPlayStoreWebUrl()
        )
    }
}
