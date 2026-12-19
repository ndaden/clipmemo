package com.danstudios.reelnotes.domain.util

data class ReelUrlInfo(
    val shortcode: String,
    val cleanUrl: String,
    val isShareLink: Boolean = false
)

object UrlParser {
    private val RESERVED_PATH_SEGMENTS = setOf(
        "share", "explore", "accounts", "direct", "stories", "about", "legal", "developer", "reels"
    )

    // Matches instagram.com/share/<token>, /share/reel/<token>, /share/reels/<token>, /share/p/<token>, /share/video/<token>
    private val INSTAGRAM_SHARE_URL_REGEX = Regex(
        """(?:https?://)?(?:www\.|m\.)?(?:instagram\.com|instagr\.am)/share/(?:(reel|reels|p|video)/)?([A-Za-z0-9_-]+)""",
        RegexOption.IGNORE_CASE
    )

    // Matches instagram.com/reel/SHORTCODE, /reels/SHORTCODE, /p/SHORTCODE, /tv/SHORTCODE, instagr.am/reel/SHORTCODE, etc.
    private val INSTAGRAM_DIRECT_URL_REGEX = Regex(
        """(?:https?://)?(?:www\.|m\.)?(?:instagram\.com|instagr\.am)/(reel|reels|p|tv)/([A-Za-z0-9_-]+)""",
        RegexOption.IGNORE_CASE
    )

    // Matches instagram.com/<username>/reel/SHORTCODE, /<username>/p/SHORTCODE, /<username>/tv/SHORTCODE, etc.
    private val INSTAGRAM_USER_PREFIXED_URL_REGEX = Regex(
        """(?:https?://)?(?:www\.|m\.)?(?:instagram\.com|instagr\.am)/([A-Za-z0-9_.]+)/(reel|reels|p|tv)/([A-Za-z0-9_-]+)""",
        RegexOption.IGNORE_CASE
    )

    // Broad matcher used to strip URLs from shared intent text
    private val ANY_INSTAGRAM_URL_REGEX = Regex(
        """(?:https?://)?(?:www\.|m\.)?(?:instagram\.com|instagr\.am)/\S+""",
        RegexOption.IGNORE_CASE
    )

    fun extractReelInfo(input: String): ReelUrlInfo? {
        // 1. Check /share/... redirect URLs first so "/share/reel/TOKEN" isn't mistaken for username "share"
        INSTAGRAM_SHARE_URL_REGEX.find(input)?.let { match ->
            val subType = match.groupValues[1].lowercase().takeIf { it.isNotBlank() }
            val token = match.groupValues[2]
            val path = if (subType != null) "share/$subType/$token/" else "share/$token/"
            return ReelUrlInfo(
                shortcode = token,
                cleanUrl = "https://www.instagram.com/$path",
                isShareLink = true
            )
        }

        // 2. Check direct canonical URLs (/reel/, /reels/, /p/, /tv/)
        INSTAGRAM_DIRECT_URL_REGEX.find(input)?.let { match ->
            val shortcode = match.groupValues[2]
            return ReelUrlInfo(
                shortcode = shortcode,
                cleanUrl = "https://www.instagram.com/reel/$shortcode/",
                isShareLink = false
            )
        }

        // 3. Check username-prefixed URLs (/<username>/reel/<shortcode>/)
        INSTAGRAM_USER_PREFIXED_URL_REGEX.findAll(input).forEach { match ->
            val username = match.groupValues[1].lowercase()
            if (username !in RESERVED_PATH_SEGMENTS) {
                val shortcode = match.groupValues[3]
                return ReelUrlInfo(
                    shortcode = shortcode,
                    cleanUrl = "https://www.instagram.com/reel/$shortcode/",
                    isShareLink = false
                )
            }
        }

        return null
    }

    fun extractCaptionFromSharedText(input: String): String {
        if (extractReelInfo(input) == null) return input.trim()
        return input
            .replace(Regex("""https?://\S+"""), "")
            .replace(ANY_INSTAGRAM_URL_REGEX, "")
            .trim()
    }

    fun extractAuthorFromSharedText(input: String): String? {
        val authorRegex = Regex("""(?:(?:vidéo|publication|post|reel)\s+de\s+|by\s+)@([A-Za-z0-9_.]+)""", RegexOption.IGNORE_CASE)
        val match = authorRegex.find(input)
        if (match != null) {
            return "@${match.groupValues[1]}"
        }
        val fallbackRegex = Regex("""@([A-Za-z0-9_.]+)""")
        return fallbackRegex.find(input)?.groupValues?.get(1)?.let { "@$it" }
    }
}
