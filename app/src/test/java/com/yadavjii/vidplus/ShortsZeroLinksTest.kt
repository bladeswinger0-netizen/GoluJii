package com.yadavjii.vidplus

import com.yadavjii.vidplus.shortszero.ShortsZeroLinks
import com.yadavjii.vidplus.shortszero.ShortsZeroLinks.Link
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ShortsZeroLinksTest {
    private fun sharedCases(): List<Pair<String, String>> {
        val file = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "shared/link-cases.tsv") }
            .first { it.isFile }
        return file.readLines().filter { it.isNotBlank() }.map { it.substringBefore('\t') to it.substringAfter('\t') }
    }

    private fun describe(link: Link?) = when (link) {
        null -> "none"
        is Link.Playlist -> "playlist:${link.id}"
        is Link.Video -> (if (link.fromShorts) "short:" else "video:") + link.id
    }

    @Test
    fun matchesTheSharedCasesUsedByJavaScript() {
        val cases = sharedCases()
        assertTrue(cases.size > 25)
        val wrong = cases.filter { (input, expected) -> describe(ShortsZeroLinks.parse(input)) != expected }
        assertEquals(emptyList<Pair<String, String>>(), wrong)
    }

    @Test
    fun convertsShortsLinks() {
        assertEquals(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            ShortsZeroLinks.toWatchUrl("https://youtube.com/shorts/dQw4w9WgXcQ?feature=share")
        )
        assertNull(ShortsZeroLinks.toWatchUrl("https://youtube.com/shorts"))
        assertNull(ShortsZeroLinks.toWatchUrl("https://www.youtube.com/shorts/bad"))
        assertEquals("https://example.com/shorts/x", ShortsZeroLinks.toWatchUrl("https://example.com/shorts/x"))
        assertFalse(ShortsZeroLinks.isShortsUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
    }

    @Test
    fun findsALinkInSharedText() {
        val found = ShortsZeroLinks.find("Look (https://youtube.com/shorts/dQw4w9WgXcQ).")
        assertEquals(Link.Video("dQw4w9WgXcQ", true), found)
        assertNull(ShortsZeroLinks.find("nothing https://example.com here"))
    }
}
