package com.yadavjii.vidplus.shortszero

import java.net.URI
import java.net.URISyntaxException

/**
 * Native half of Shorts Zero: reads links that enter the app from outside (share sheet, link taps).
 * Mirrors parseLink/findLink in assets/www/js/shorts-zero.js. Both are tested against
 * shared/link-cases.tsv so they cannot drift apart. No Android imports, so it runs on the JVM.
 */
object ShortsZeroLinks {
    sealed class Link {
        data class Video(val id: String, val fromShorts: Boolean) : Link()
        data class Playlist(val id: String) : Link()
    }

    private val videoId = Regex("[A-Za-z0-9_-]{11}")
    private val playlistId = Regex("(PL|UU|OL|FL)[A-Za-z0-9_-]{10,62}")
    private val hasScheme = Regex("^[A-Za-z][A-Za-z0-9+.-]*:.*")
    private val webScheme = Regex("^[Hh][Tt][Tt][Pp][Ss]?://.*")
    private val subdomain = Regex("^(www|m|music)\\.")
    private val whitespace = Regex("\\s+")
    private val youtubeHosts = setOf("youtube.com", "youtube-nocookie.com")

    private fun toUri(text: String): URI? {
        val raw = text.trim()
        if (raw.isEmpty() || raw.any { it.isWhitespace() }) return null
        val web = webScheme.matches(raw)
        if (!web && hasScheme.matches(raw)) return null
        return try {
            URI(if (web) raw else "https://$raw")
        } catch (_: URISyntaxException) {
            null
        }
    }

    private fun hostOf(uri: URI): String? = uri.host?.lowercase()?.replace(subdomain, "")

    private fun query(uri: URI, name: String): String? =
        uri.rawQuery?.split('&')?.firstOrNull { it.startsWith("$name=") }?.substringAfter('=')

    fun parse(text: String): Link? {
        val uri = toUri(text) ?: return null
        if (uri.rawUserInfo != null) return null
        if (uri.port != -1 && !isDefaultPort(uri)) return null
        val host = hostOf(uri) ?: return null
        val parts = (uri.rawPath ?: "").split('/').filter { it.isNotEmpty() }
        var id: String? = null
        var fromShorts = false
        if (host == "youtu.be") {
            id = parts.getOrNull(0)
        } else if (host in youtubeHosts) {
            when (parts.getOrNull(0)) {
                "watch" -> id = query(uri, "v")
                "shorts", "embed", "live", "v" -> {
                    id = parts.getOrNull(1)
                    fromShorts = parts[0] == "shorts"
                }
                "playlist" -> {
                    val list = query(uri, "list") ?: return null
                    return if (playlistId.matches(list)) Link.Playlist(list) else null
                }
            }
        } else {
            return null
        }
        val found = id ?: return null
        return if (videoId.matches(found)) Link.Video(found, fromShorts) else null
    }

    private fun isDefaultPort(uri: URI): Boolean =
        (uri.scheme.equals("https", true) && uri.port == 443) || (uri.scheme.equals("http", true) && uri.port == 80)

    /** First YouTube link inside shared text. */
    fun find(text: String): Link? =
        text.take(4000).split(whitespace).asSequence()
            .map { word -> word.trimStart('(', '<', '"', '\'').trimEnd(')', '>', '"', '\'', '.', ',', '!', '?') }
            .mapNotNull { parse(it) }
            .firstOrNull()

    fun watchUrl(id: String): String = "https://www.youtube.com/watch?v=$id"

    fun isShortsUrl(text: String): Boolean {
        val uri = toUri(text) ?: return false
        val path = (uri.rawPath ?: "").lowercase()
        return hostOf(uri) in youtubeHosts && (path == "/shorts" || path.startsWith("/shorts/"))
    }

    /** Shorts URL to watch URL; null when there is no valid ID. Other URLs are returned unchanged. */
    fun toWatchUrl(text: String): String? {
        if (!isShortsUrl(text)) return text
        val link = parse(text) as? Link.Video ?: return null
        return watchUrl(link.id)
    }
}
