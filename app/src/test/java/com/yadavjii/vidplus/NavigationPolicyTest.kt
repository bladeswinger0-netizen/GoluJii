package com.yadavjii.vidplus

import com.yadavjii.vidplus.web.NavigationPolicy
import com.yadavjii.vidplus.web.NavigationPolicy.Decision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationPolicyTest {
    private fun top(url: String) = NavigationPolicy.decide(url, true)
    private fun sub(url: String) = NavigationPolicy.decide(url, false)

    @Test
    fun appPagesStayInside() {
        assertEquals(Decision.Allow, top(NavigationPolicy.START_URL))
        assertEquals(Decision.Allow, top(NavigationPolicy.START_URL + "#watch-dQw4w9WgXcQ"))
    }

    @Test
    fun otherPathsOnTheAppHostAreBlocked() {
        listOf(
            "http://com.yadavjii.vidplus/assets/www/index.html",
            "https://com.yadavjii.vidplus/other",
            "https://com.yadavjii.vidplus/assets/www/../secret",
            "https://com.yadavjii.vidplus:8443/assets/www/index.html",
            "https://x@com.yadavjii.vidplus/assets/www/index.html"
        ).forEach { assertEquals(it, Decision.Block, top(it)) }
    }

    @Test
    fun webLinksLeaveTheApp() {
        val url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        assertEquals(Decision.External(url), top(url))
        assertEquals(Decision.External("https://policies.google.com/privacy"), top("https://policies.google.com/privacy"))
    }

    @Test
    fun shortsNavigationIsRewrittenOrBlocked() {
        assertEquals(
            Decision.External("https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
            top("https://m.youtube.com/shorts/dQw4w9WgXcQ")
        )
        assertEquals(Decision.Block, top("https://www.youtube.com/shorts"))
        assertEquals(Decision.Block, sub("https://www.youtube.com/shorts/dQw4w9WgXcQ"))
    }

    @Test
    fun dangerousSchemesAreBlocked() {
        listOf("javascript:alert(1)", "file:///etc/passwd", "content://x/y", "intent://x#Intent;end", "data:text/html,x", "market://details?id=x", "not a url")
            .forEach {
                assertEquals(it, Decision.Block, top(it))
                assertEquals(it, Decision.Block, sub(it))
            }
    }

    @Test
    fun playerFramesStayInside() {
        assertEquals(Decision.Allow, sub("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertEquals(Decision.Allow, sub("about:blank"))
        assertEquals(Decision.Block, sub("http://www.youtube.com/embed/dQw4w9WgXcQ"))
    }

    @Test
    fun sharedTextBecomesAValidatedRoute() {
        assertEquals("openshort-dQw4w9WgXcQ", NavigationPolicy.routeForSharedText("https://youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals("open-dQw4w9WgXcQ", NavigationPolicy.routeForSharedText("https://youtu.be/dQw4w9WgXcQ"))
        assertTrue(NavigationPolicy.isSafeRoute("openshort-dQw4w9WgXcQ"))
        assertEquals("ytlist-PLabcdefghij1234", NavigationPolicy.routeForSharedText("https://www.youtube.com/playlist?list=PLabcdefghij1234"))
        assertNull(NavigationPolicy.routeForSharedText("https://example.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(NavigationPolicy.isSafeRoute("open-dQw4w9WgXcQ"))
        assertFalse(NavigationPolicy.isSafeRoute("open-x';alert(1)//"))
        assertFalse(NavigationPolicy.isSafeRoute("prefs"))
    }
}
