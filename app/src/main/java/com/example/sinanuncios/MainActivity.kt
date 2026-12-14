package com.example.sinanuncios

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import java.io.ByteArrayInputStream

class MainActivity : Activity() {

    private lateinit var web: WebView
    private lateinit var urlBar: EditText
    private lateinit var progress: ProgressBar
    private val blocked = HashSet<String>()

    // Oculta elementos de anuncios que no se bloquean por dominio
    private val hideAdsJs = """
        (function(){
          var css='[id^="google_ads"],[id*="ad-container"],[class*="adsbygoogle"],' +
                  '.ad,.ads,.advert,.advertisement,.banner-ad,ins.adsbygoogle,' +
                  '[aria-label="Advertisement"],[data-ad-slot]{display:none!important}';
          var s=document.createElement('style'); s.innerHTML=css;
          document.head.appendChild(s);
        })();
    """.trimIndent()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadBlocklist()

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(8, 8, 8, 8)
        }
        val back = Button(this).apply { text = "◀"; setOnClickListener { if (web.canGoBack()) web.goBack() } }
        val fwd = Button(this).apply { text = "▶"; setOnClickListener { if (web.canGoForward()) web.goForward() } }
        val reload = Button(this).apply { text = "⟳"; setOnClickListener { web.reload() } }
        urlBar = EditText(this).apply {
            setSingleLine()
            hint = "Buscar o escribir URL"
            imeOptions = EditorInfo.IME_ACTION_GO
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnEditorActionListener { _, actionId, event ->
                if (actionId == EditorInfo.IME_ACTION_GO ||
                    (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
                ) {
                    go(text.toString()); hideKeyboard(); true
                } else false
            }
        }
        bar.addView(back); bar.addView(fwd); bar.addView(urlBar); bar.addView(reload)

        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
        }

        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.setSupportMultipleWindows(false)
            webViewClient = AdBlockClient()
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView, newProgress: Int) {
                    progress.progress = newProgress
                    progress.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
                }
            }
        }

        root.addView(bar)
        root.addView(progress, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 8))
        root.addView(web, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)

        val start = intent?.data?.toString() ?: "https://duckduckgo.com"
        go(start)
    }

    private fun go(input: String) {
        val t = input.trim()
        if (t.isEmpty()) return
        val url = when {
            t.startsWith("http://") || t.startsWith("https://") -> t
            t.contains(".") && !t.contains(" ") -> "https://$t"
            else -> "https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(t, "UTF-8")
        }
        web.loadUrl(url)
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(urlBar.windowToken, 0)
    }

    private fun loadBlocklist() {
        try {
            assets.open("hosts.txt").bufferedReader().useLines { lines ->
                lines.map { it.trim().lowercase() }
                    .filter { it.isNotEmpty() && !it.startsWith("#") }
                    .forEach { blocked.add(it) }
            }
        } catch (_: Exception) { }
    }

    private fun isBlocked(host: String): Boolean {
        var h = host.lowercase()
        while (true) {
            if (blocked.contains(h)) return true
            val dot = h.indexOf('.')
            if (dot < 0) return false
            h = h.substring(dot + 1)
            if (!h.contains('.')) return false
        }
    }

    inner class AdBlockClient : WebViewClient() {
        override fun shouldInterceptRequest(
            view: WebView, request: WebResourceRequest
        ): WebResourceResponse? {
            val host = request.url.host ?: return null
            return if (isBlocked(host)) {
                WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
            } else null
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            urlBar.setText(url)
        }

        override fun onPageFinished(view: WebView, url: String) {
            view.evaluateJavascript(hideAdsJs, null)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}
