package com.yadavjii.vidplus.extractor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList

data class YouTubeVideo(
    val title: String,
    val url: String,
    val uploader: String,
    val durationSeconds: Long,
    val thumbnailUrl: String,
    val viewCount: Long = 0L,
    val uploaderVerified: Boolean = false
)

data class YouTubeSearchPage(
    val videos: List<YouTubeVideo>,
    val hasMore: Boolean
)


data class YouTubeCatalogItem(
    val type: String,
    val title: String,
    val url: String,
    val thumbnailUrl: String = "",
    val uploader: String = "",
    val itemCount: Long = 0L
)


data class YouTubeBrowsePage(
    val type: String,
    val title: String,
    val url: String,
    val videos: List<YouTubeVideo>,
    val hasMore: Boolean
)

object NewPipeEngine {
    @Volatile private var initialized = false
    private var activeExtractor: Any? = null
    private var activeQuery: String? = null
    private var nextPage: Any? = null

    @Synchronized
    fun initialize() {
        if (!initialized) {
            NewPipe.init(AndroidNewPipeDownloader())
            initialized = true
        }
    }

    private fun call(target: Any, name: String, vararg args: Any?): Any? {
        val method = target.javaClass.methods.firstOrNull {
            it.name == name &&
            it.parameterTypes.size == args.size &&
            it.parameterTypes.indices.all { i ->
                args[i] == null ||
                it.parameterTypes[i].isAssignableFrom(args[i]!!.javaClass)
            }
        } ?: return null

        return method.invoke(target, *args)
    }

    private fun property(target: Any, name: String): Any? =
        try {
            call(target, name)
        } catch (_: Exception) {
            null
        }

    private fun mapVideos(page: Any): List<YouTubeVideo> {
        val items = property(page, "getItems") as? List<*> ?: return emptyList()

        return items.mapNotNull { item ->
            if (item == null) return@mapNotNull null

            val type = property(item, "getInfoType")?.toString()
            if (type != null && !type.contains("STREAM", true)) {
                return@mapNotNull null
            }

            if (property(item, "isShortFormContent") == true) {
                return@mapNotNull null
            }

            val title = property(item, "getName")?.toString()
                ?.takeIf { it.isNotBlank() } ?: return@mapNotNull null

            val url = property(item, "getUrl")?.toString()
                ?.takeIf { it.startsWith("http") } ?: return@mapNotNull null

            val uploader = property(item, "getUploaderName")
                ?.toString().orEmpty()

            val duration = (property(item, "getDuration") as? Number)
                ?.toLong() ?: 0L

            val images = property(item, "getThumbnails") as? List<*>
            val thumbnail = images?.firstNotNullOfOrNull { image ->
                image?.let { property(it, "getUrl")?.toString() }
                    ?.takeIf { it.startsWith("http") }
            }.orEmpty()

            val views = (property(item, "getViewCount") as? Number)
                ?.toLong() ?: 0L
            val verified = property(item, "isUploaderVerified") as? Boolean
                ?: false

            YouTubeVideo(
                title, url, uploader, duration, thumbnail,
                views, verified
            )
        }
    }

    suspend fun search(
        query: String,
        loadMore: Boolean = false
    ): YouTubeSearchPage = withContext(Dispatchers.IO) {
        initialize()
        val cleanQuery = query.trim()
        require(cleanQuery.isNotEmpty()) { "Enter something to search." }

        val page: Any

        if (loadMore && activeQuery == cleanQuery &&
            activeExtractor != null && nextPage != null
        ) {
            val extractor = activeExtractor!!
            page = call(extractor, "getPage", nextPage)
                ?: error("Could not load the next search page.")
        } else {
            val service = ServiceList.YouTube
            val handler = call(service.searchQHFactory, "fromQuery", cleanQuery)
                ?: error("Could not create the YouTube search request.")

            val extractor = call(service, "getSearchExtractor", handler)
                ?: error("Could not create the YouTube search.")

            call(extractor, "fetchPage")
            page = property(extractor, "getInitialPage")
                ?: error("YouTube returned no search page.")

            activeExtractor = extractor
            activeQuery = cleanQuery
        }

        nextPage = property(page, "getNextPage")

        YouTubeSearchPage(
            videos = mapVideos(page),
            hasMore = nextPage != null
        )
    }

    suspend fun homeFeed(): YouTubeSearchPage =
        withContext(Dispatchers.IO) {
            initialize()

            val service = ServiceList.YouTube
            val kioskList = call(service, "getKioskList")
                ?: error("This YouTube extractor does not expose a kiosk feed.")

            val kioskId = property(kioskList, "getDefaultKioskId")?.toString()
                ?.takeIf { it.isNotBlank() }
                ?: error("No default YouTube feed is available.")

            val extractor = call(service, "getKioskExtractor", kioskId)
                ?: error("YouTube feed is currently unavailable.")

            call(extractor, "fetchPage")

            val page = property(extractor, "getInitialPage")
                ?: error("YouTube returned an empty Home feed.")

            val next = property(page, "getNextPage")

            YouTubeSearchPage(
                videos = mapVideos(page).distinctBy { it.url },
                hasMore = next != null
            )
        }

    
    suspend fun searchCatalog(query: String): List<YouTubeCatalogItem> {
        require(query.isNotBlank()) { "Search query cannot be empty." }

        return withContext(kotlinx.coroutines.Dispatchers.IO) {
            initialize()
            val service = ServiceList.YouTube
            val handler = service.searchQHFactory.fromQuery(query)
            val extractor = service.getSearchExtractor(handler)
            extractor.fetchPage()

            val page = property(extractor, "getInitialPage")
                ?: throw IllegalStateException("YouTube returned no search page.")

            val rawItems = property(page, "getItems") as? List<*>
                ?: emptyList<Any>()

            rawItems.mapNotNull { item ->
                if (item == null) return@mapNotNull null

                val type = property(item, "getInfoType")?.toString()?.uppercase()
                    ?: return@mapNotNull null

                if (type != "CHANNEL" && type != "PLAYLIST") {
                    return@mapNotNull null
                }

                val title = property(item, "getName")?.toString().orEmpty()
                val url = property(item, "getUrl")?.toString().orEmpty()
                if (title.isBlank() || url.isBlank()) return@mapNotNull null

                val thumbnails = property(item, "getThumbnails") as? List<*>
                val thumbnail = thumbnails?.firstOrNull()?.let {
                    property(it, "getUrl")?.toString().orEmpty()
                }.orEmpty()

                val uploader = property(item, "getUploaderName")?.toString()
                    ?: property(item, "getUploader")?.toString()
                    ?: ""

                val count = (property(item, "getStreamCount") as? Number)?.toLong()
                    ?: (property(item, "getSubscriberCount") as? Number)?.toLong()
                    ?: 0L

                YouTubeCatalogItem(
                    type = type,
                    title = title,
                    url = url,
                    thumbnailUrl = thumbnail,
                    uploader = uploader,
                    itemCount = count
                )
            }
        }
    }


    suspend fun browseCatalog(url: String): YouTubeBrowsePage {
        require(url.startsWith("https://") || url.startsWith("http://")) {
            "A valid channel or playlist URL is required."
        }

        return withContext(kotlinx.coroutines.Dispatchers.IO) {
            initialize()

            val service = ServiceList.YouTube
            val normalized = url.lowercase()

            val type = when {
                normalized.contains("list=") ||
                    normalized.contains("/playlist") -> "PLAYLIST"
                normalized.contains("/channel/") ||
                    normalized.contains("/@") ||
                    normalized.contains("/c/") ||
                    normalized.contains("/user/") -> "CHANNEL"
                else -> throw IllegalArgumentException(
                    "This link is not recognized as a YouTube channel or playlist."
                )
            }

            val extractor = when (type) {
                "PLAYLIST" -> call(service, "getPlaylistExtractor", url)
                else -> call(service, "getChannelExtractor", url)
            } ?: throw IllegalStateException(
                "Could not open this YouTube $type."
            )

            call(extractor, "fetchPage")

            val page = property(extractor, "getInitialPage")
                ?: throw IllegalStateException("This page returned no content.")

            val title = property(extractor, "getName")?.toString()
                ?.takeIf { it.isNotBlank() }
                ?: if (type == "CHANNEL") "YouTube Channel" else "YouTube Playlist"

            val videos = mapVideos(page)

            val nextPage = property(page, "getNextPage")

            YouTubeBrowsePage(
                type = type,
                title = title,
                url = url,
                videos = videos,
                hasMore = nextPage != null
            )
        }
    }

suspend fun resolveStream(videoUrl: String): String =
        withContext(Dispatchers.IO) {
            initialize()

            val service = ServiceList.YouTube
            val linkHandler = call(service.streamLHFactory, "fromUrl", videoUrl)
                ?: error("Unsupported video link.")

            val extractor = call(service, "getStreamExtractor", linkHandler)
                ?: error("Could not open this video.")

            call(extractor, "fetchPage")

            val infoClass = Class.forName(
                "org.schabi.newpipe.extractor.stream.StreamInfo"
            )

            val infoMethod = infoClass.methods.firstOrNull {
                it.name == "getInfo" &&
                it.parameterTypes.size == 1 &&
                it.parameterTypes[0].isAssignableFrom(extractor.javaClass)
            } ?: error("Stream information API unavailable.")

            val info = infoMethod.invoke(null, extractor)
                ?: error("Could not extract stream information.")

            // Prefer adaptive DASH: audio and video can be separate
            // representations inside the same streaming presentation.
            val dashUrl = property(info, "getDashMpdUrl")
                ?.toString()
                ?.takeIf {
                    it.startsWith("https://") || it.startsWith("http://")
                }

            if (dashUrl != null) return@withContext dashUrl

            // HLS is the next adaptive-streaming option.
            val hlsUrl = property(info, "getHlsUrl")
                ?.toString()
                ?.takeIf {
                    it.startsWith("https://") || it.startsWith("http://")
                }

            if (hlsUrl != null) return@withContext hlsUrl

            // Progressive fallback: choose the highest combined A/V stream
            // up to 2160p. Never deliberately select a video-only stream.
            val streams = property(info, "getVideoStreams") as? List<*>
                ?: emptyList<Any>()

            val candidates = streams.mapNotNull { stream ->
                if (stream == null || property(stream, "isVideoOnly") == true) {
                    return@mapNotNull null
                }

                val url = property(stream, "getContent")?.toString()
                    ?: property(stream, "getUrl")?.toString()

                if (url.isNullOrBlank() ||
                    !(url.startsWith("https://") || url.startsWith("http://"))
                ) return@mapNotNull null

                val resolution = property(stream, "getResolution")
                    ?.toString()
                    ?.filter { it.isDigit() }
                    ?.toIntOrNull() ?: 0

                if (resolution > 2160) return@mapNotNull null

                val bitrate = (property(stream, "getBitrate") as? Number)
                    ?.toLong() ?: 0L

                Triple(url, resolution, bitrate)
            }

            candidates.maxWithOrNull(
                compareBy<Triple<String, Int, Long>> { it.second }
                    .thenBy { it.third }
            )?.first ?: error(
                "No compatible adaptive or combined audio/video stream " +
                "was provided by the source."
            )
        }
}
