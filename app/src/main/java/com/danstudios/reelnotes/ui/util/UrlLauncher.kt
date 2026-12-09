package com.danstudios.reelnotes.ui.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.danstudios.reelnotes.BuildConfig
import com.danstudios.reelnotes.R

object UrlLauncher {

    const val SAMPLE_REEL_URL = "https://www.instagram.com/reel/Cn2gskgLzBA"
    const val PLAY_STORE_PACKAGE_ID = "com.danstudios.clipmemo"

    fun buildPrivacyPolicyUrl(
        backendBaseUrl: String = BuildConfig.BACKEND_BASE_URL,
        language: String? = null
    ): String {
        val base = backendBaseUrl.trim().trimEnd('/')
        val cleanLang = language?.trim()?.lowercase()?.takeIf { it == "fr" || it == "en" }
        return if (cleanLang != null) {
            "$base/privacy?lang=$cleanLang"
        } else {
            "$base/privacy"
        }
    }

    fun buildPlayStoreMarketUri(packageId: String = PLAY_STORE_PACKAGE_ID): String {
        return "market://details?id=${packageId.trim()}"
    }

    fun buildPlayStoreWebUrl(packageId: String = PLAY_STORE_PACKAGE_ID): String {
        return "https://play.google.com/store/apps/details?id=${packageId.trim()}"
    }

    /**
     * Sanitizes a URL string by trimming whitespace and ensuring it has an http:// or https:// scheme.
     * Returns null if the URL is blank or empty.
     */
    fun sanitizeUrl(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return null
        return if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            "https://$trimmed"
        } else {
            trimmed
        }
    }

    /**
     * Unwraps context hierarchy to locate the host Activity if available.
     */
    private fun findActivity(context: Context): Activity? {
        var current = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

    /**
     * Safely opens an Instagram Reel.
     *
     * 1. Sanitizes the URL (ensures valid scheme).
     * 2. Attempts to open via the native Instagram app (com.instagram.android) if installed.
     * 3. Falls back gracefully to the device web browser if Instagram is unavailable.
     * 4. Displays a friendly Toast if no handler is installed, preventing any unhandled crash.
     */
    fun openInstagramReel(context: Context, rawUrl: String?) {
        val sanitized = sanitizeUrl(rawUrl)
        if (sanitized == null) {
            Toast.makeText(context, context.getString(R.string.error_invalid_url), Toast.LENGTH_SHORT).show()
            return
        }

        val uri = Uri.parse(sanitized)
        val activity = findActivity(context)
        val launchContext = activity ?: context

        // 1. Try launching directly in the Instagram app
        val instagramIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.instagram.android")
            if (activity == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        try {
            launchContext.startActivity(instagramIntent)
            return
        } catch (_: Exception) {
            // Instagram app is not installed or could not handle the intent, fall through to browser
        }

        // 2. Fallback to default web browser
        val browserIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            if (activity == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        try {
            launchContext.startActivity(browserIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, context.getString(R.string.error_no_browser), Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, context.getString(R.string.error_cannot_open_link), Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Safely opens a generic web URL in the device browser.
     */
    fun openWebUrl(context: Context, rawUrl: String?) {
        val sanitized = sanitizeUrl(rawUrl)
        if (sanitized == null) {
            Toast.makeText(context, context.getString(R.string.error_invalid_url), Toast.LENGTH_SHORT).show()
            return
        }

        val uri = Uri.parse(sanitized)
        val activity = findActivity(context)
        val launchContext = activity ?: context

        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            if (activity == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        try {
            launchContext.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, context.getString(R.string.error_no_browser), Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, context.getString(R.string.error_cannot_open_link), Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Opens the app listing directly in the Google Play Store app (where closed testers
     * can leave private testing feedback), falling back to the browser if Play Store is unavailable.
     */
    fun openPlayStoreListing(context: Context, packageId: String = PLAY_STORE_PACKAGE_ID) {
        val activity = findActivity(context)
        val launchContext = activity ?: context
        val marketUri = Uri.parse(buildPlayStoreMarketUri(packageId))

        // 1. Try explicit Google Play Store app first
        val playStoreIntent = Intent(Intent.ACTION_VIEW, marketUri).apply {
            setPackage("com.android.vending")
            if (activity == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        try {
            launchContext.startActivity(playStoreIntent)
            return
        } catch (_: Exception) {
            // Fall through to generic market:// or https:// fallback
        }

        // 2. Fallback to web Play Store URL
        openWebUrl(context, buildPlayStoreWebUrl(packageId))
    }

    /**
     * Opens a location, restaurant, or address query directly in Google Maps (or fallback web search).
     */
    fun openInMaps(context: Context, query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return

        val activity = findActivity(context)
        val launchContext = activity ?: context
        val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(trimmed)}")

        val gmapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage("com.google.android.apps.maps")
            if (activity == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        try {
            launchContext.startActivity(gmapsIntent)
            return
        } catch (_: Exception) {
            // Fall through to generic geo handler or web maps
        }

        val genericGeoIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            if (activity == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            launchContext.startActivity(genericGeoIntent)
            return
        } catch (_: Exception) {
            // Fall back to Google Maps web URL
        }

        openWebUrl(context, "https://www.google.com/maps/search/?api=1&query=${Uri.encode(trimmed)}")
    }

    /**
     * Safely opens the system share sheet.
     */
    fun shareText(context: Context, title: String, text: String, chooserTitle: String = "Partager") {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }

        val activity = findActivity(context)
        val launchContext = activity ?: context

        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            if (activity == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        try {
            launchContext.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, context.getString(R.string.error_cannot_share), Toast.LENGTH_SHORT).show()
        }
    }
}
