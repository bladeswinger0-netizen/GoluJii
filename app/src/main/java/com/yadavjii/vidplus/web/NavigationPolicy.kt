package com.yadavjii.vidplus.web

import com.yadavjii.vidplus.shortszero.ShortsZeroLinks
import java.net.URI
import java.net.URISyntaxException

/** Decides where every WebView navigation may go. Pure Kotlin so it is unit tested. */
object NavigationPolicy {
    /** YouTube asks WebView apps to use the application ID as the player's Referer domain. */
    const val APP_HOST = "com.yadavjii.vidplus"
    const val APP_PATH = "/assets/www/"
    const val START_URL = "https://$APP_HOST${APP_PATH}index.html"

    sealed class Decision {
        /** Load inside the WebView. */
        object Allow : Decision()
        /** Hand to another app or the browser. */
        data class External(val url: String) : Decision()
        object Block : Decision()
    }

    private val routeHash = Regex("(open|openshort|ytlist)-[A-Za-z0-9_-]{11,64}")

    fun decide(url: String, isMainFrame: Boolean): Decision {
        val uri = try {
            URI(url)
        } catch (_: URISyntaxException) {
            return Decision.Block
        }
        val scheme = uri.scheme?.lowercase()
        if (!isMainFrame) {
            // The player and its own sub-frames stay inside; never to a Shorts page.
            val ok = (scheme == "https" && !ShortsZeroLinks.isShortsUrl(url)) || url == "about:blank"
            return if (ok) Decision.Allow else Decision.Block
        }
        if (scheme != "https" && scheme != "http") return Decision.Block
        if (uri.host.equals(APP_HOST, ignoreCase = true)) {
            val path = uri.normalize().rawPath ?: ""
            val ours = scheme == "https" && uri.port == -1 && uri.rawUserInfo == null && path.startsWith(APP_PATH)
            return if (ours) Decision.Allow else Decision.Block
        }
        val safe = ShortsZeroLinks.toWatchUrl(url) ?: return Decision.Block
        return Decision.External(safe)
    }

    /** App URL for text shared into the app, or null when it has no usable YouTube link. */
    fun routeForSharedText(text: String): String? = when (val link = ShortsZeroLinks.find(text)) {
        is ShortsZeroLinks.Link.Video -> (if (link.fromShorts) "openshort-" else "open-") + link.id
        is ShortsZeroLinks.Link.Playlist -> "ytlist-${link.id}"
        null -> null
    }

    /** Guard before a route is placed into JavaScript. */
    fun isSafeRoute(route: String): Boolean = routeHash.matches(route)
}
