package com.yadavjii.vidplus

import android.annotation.TargetApi
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.webkit.WebViewAssetLoader
import com.yadavjii.vidplus.shortszero.ShortsZeroLinks
import com.yadavjii.vidplus.web.NavigationPolicy

/**
 * Hosts the bundled web app. There is deliberately no JavaScript bridge: the only call from
 * native code into the page uses fixed text or a route validated by [NavigationPolicy].
 */
class MainActivity : Activity() {
    private var webView: WebView? = null
    private lateinit var content: FrameLayout
    private lateinit var fullscreenHolder: FrameLayout
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var pageReady = false
    private var pendingRoute: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            WebView.setWebContentsDebuggingEnabled(true)
        }

        val root = FrameLayout(this)
        content = FrameLayout(this).apply { setBackgroundColor(Color.rgb(14, 12, 26)) }
        fullscreenHolder = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
        }
        root.addView(content, matchParent())
        root.addView(fullscreenHolder, matchParent())
        setContentView(root)
        applySystemBarPadding(content)

        val view = createWebView()
        webView = view
        content.addView(view, matchParent())

        // A relaunch from Recents repeats the old intent; only a fresh start may use it.
        val fresh = savedInstanceState == null &&
            intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0
        val shared = if (fresh) routeFrom(intent) else null
        val restored = savedInstanceState != null && view.restoreState(savedInstanceState) != null
        if (!restored) {
            view.loadUrl(NavigationPolicy.START_URL + (shared?.let { "#$it" } ?: ""))
        }
    }

    private fun matchParent() = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )

    private fun createWebView(): WebView {
        val assetLoader = WebViewAssetLoader.Builder()
            .setDomain(NavigationPolicy.APP_HOST)
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()
        val view = WebView(this)
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            javaScriptCanOpenWindowsAutomatically = false
            setGeolocationEnabled(false)
            setSupportMultipleWindows(false)
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, false)

        view.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                assetLoader.shouldInterceptRequest(request.url)

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val decision = NavigationPolicy.decide(request.url.toString(), request.isForMainFrame)
                return when (decision) {
                    is NavigationPolicy.Decision.Allow -> false
                    is NavigationPolicy.Decision.Block -> true
                    is NavigationPolicy.Decision.External -> {
                        // Only a real tap may leave the app.
                        if (request.hasGesture()) openExternally(decision.url)
                        true
                    }
                }
            }

            override fun onPageFinished(view: WebView, url: String) {
                pageReady = true
                pendingRoute?.let { openRoute(it) }
                pendingRoute = null
            }

            @TargetApi(Build.VERSION_CODES.O)
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                // The old WebView is unusable. Remove it and rebuild the screen instead of crashing.
                content.removeView(view)
                view.destroy()
                webView = null
                recreate()
                return true
            }
        }

        view.webChromeClient = object : WebChromeClient() {
            override fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
                if (customViewCallback != null) {
                    callback.onCustomViewHidden()
                    return
                }
                customViewCallback = callback
                fullscreenHolder.addView(view, matchParent())
                fullscreenHolder.visibility = View.VISIBLE
                content.visibility = View.INVISIBLE
                applyImmersive(true)
            }

            override fun onHideCustomView() {
                leaveFullscreen()
            }
        }
        return view
    }

    private fun leaveFullscreen() {
        val callback = customViewCallback ?: return
        customViewCallback = null
        fullscreenHolder.removeAllViews()
        fullscreenHolder.visibility = View.GONE
        content.visibility = View.VISIBLE
        applyImmersive(false)
        callback.onCustomViewHidden()
    }

    /** targetSdk 35 draws edge to edge, so keep the page clear of system bars and the keyboard. */
    private fun applySystemBarPadding(target: View) {
        target.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or
                        WindowInsets.Type.displayCutout() or
                        WindowInsets.Type.ime()
                )
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                WindowInsets.CONSUMED
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(
                    insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom
                )
                @Suppress("DEPRECATION")
                insets.consumeSystemWindowInsets()
            }
        }
    }

    private fun applyImmersive(on: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val controller = window.insetsController ?: return
            if (on) {
                controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsets.Type.systemBars())
            } else {
                controller.show(WindowInsets.Type.systemBars())
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (on) {
                (View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
            } else {
                View.SYSTEM_UI_FLAG_VISIBLE
            }
        }
    }

    private fun openExternally(url: String) {
        val view = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)
        // This app also handles YouTube links, so it must be left out or the link would come straight back.
        val target = if (ShortsZeroLinks.find(url) == null) view else Intent.createChooser(view, null)
            .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(this, MainActivity::class.java)))
        try {
            startActivity(target)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show()
        }
    }

    private fun routeFrom(source: Intent?): String? {
        val text = when (source?.action) {
            Intent.ACTION_SEND -> source.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            Intent.ACTION_VIEW -> source.dataString
            else -> null
        } ?: return null
        val route = NavigationPolicy.routeForSharedText(text)
        if (route == null) Toast.makeText(this, R.string.no_video_link, Toast.LENGTH_SHORT).show()
        return route
    }

    private fun openRoute(route: String) {
        if (!NavigationPolicy.isSafeRoute(route)) return
        webView?.evaluateJavascript("location.hash='$route'", null)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val route = routeFrom(intent) ?: return
        leaveFullscreen()
        if (pageReady) openRoute(route) else pendingRoute = route
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView?.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Deprecated in Android API")
    override fun onBackPressed() {
        val view = webView
        when {
            customViewCallback != null -> leaveFullscreen()
            view != null && view.canGoBack() -> view.goBack()
            else -> {
                @Suppress("DEPRECATION")
                super.onBackPressed()
            }
        }
    }

    override fun onStop() {
        // No background playback: pause the player before the page is suspended.
        webView?.evaluateJavascript("window.AppHost&&window.AppHost.pause()", null)
        webView?.onPause()
        super.onStop()
    }

    override fun onStart() {
        super.onStart()
        webView?.onResume()
    }

    override fun onDestroy() {
        leaveFullscreen()
        webView?.let {
            content.removeView(it)
            it.stopLoading()
            it.destroy()
        }
        webView = null
        super.onDestroy()
    }
}
