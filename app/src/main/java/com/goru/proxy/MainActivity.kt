package com.goru.proxy

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import kotlin.random.Random

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var web: WebView
    private lateinit var address: EditText
    private lateinit var lockButton: TextView
    private lateinit var status: TextView
    private var addressLocked = false
    private var proxyEnabled = false
    private var proxyHost = ""
    private var proxyPort = ""
    private var currentUrl = HOME
    private var freshSeed = 0
    private val executor: Executor = Executors.newSingleThreadExecutor()

    companion object { private const val HOME = "https://www.google.com" }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Int = 18): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.statusBarColor = Color.rgb(61, 19, 180)
        window.navigationBarColor = Color.BLACK
        window.decorView.systemUiVisibility = 0
        buildInterface()
        loadUrl(HOME)
    }

    private fun label(text: String, size: Float, color: Int = Color.WHITE): TextView =
        TextView(this).apply { this.text = text; textSize = size; setTextColor(color); gravity = Gravity.CENTER }

    private fun button(text: String, color: Int, onClick: () -> Unit): TextView =
        label(text, 15f).apply {
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(color, 22)
            setOnClickListener { onClick() }
        }

    @SuppressLint("SetJavaScriptEnabled")
    private fun buildInterface() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(246, 247, 255))
        }
        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(92, 20, 198), Color.rgb(47, 37, 202)))
        }
        header.addView(label("🦍  GORU ", 24f).apply { setTypeface(null, Typeface.BOLD) })
        header.addView(label("PROXY", 24f, Color.rgb(255, 199, 45)).apply { setTypeface(null, Typeface.BOLD) })
        header.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        header.addView(button("●", Color.TRANSPARENT) { showProxyPanel() })
        root.addView(header)

        val nav = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        nav.addView(button("‹", Color.rgb(20, 116, 242)) { if (web.canGoBack()) web.goBack() })
        nav.addView(button("›", Color.LTGRAY) { if (web.canGoForward()) web.goForward() })
        nav.addView(button("⟳", Color.rgb(0, 166, 125)) { web.reload() })
        nav.addView(button("⌂", Color.rgb(33, 130, 238)) { loadUrl(HOME) })
        val addressBox = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.WHITE, 24)
            setPadding(dp(8), 0, dp(8), 0)
        }
        lockButton = label("🔓", 18f, Color.BLACK).apply {
            setPadding(dp(5), dp(8), dp(5), dp(8))
            setOnClickListener {
                addressLocked = !addressLocked
                text = if (addressLocked) "🔒" else "🔓"
                Toast.makeText(this@MainActivity, if (addressLocked) "Address locked" else "Address unlocked", Toast.LENGTH_SHORT).show()
            }
        }
        addressBox.addView(lockButton)
        address = EditText(this).apply {
            setSingleLine(true); textSize = 14f; setTextColor(Color.BLACK)
            hint = "Search or type URL"; setPadding(dp(5), dp(8), dp(5), dp(8))
            imeOptions = EditorInfo.IME_ACTION_GO
            setBackgroundColor(Color.TRANSPARENT)
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_GO) { loadUrl(text.toString()); true } else false
            }
        }
        addressBox.addView(address, LinearLayout.LayoutParams(0, dp(44), 1f))
        nav.addView(addressBox, LinearLayout.LayoutParams(0, dp(48), 1f))
        root.addView(nav)

        status = label("Not connected to proxy", 12f, Color.DKGRAY).apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(3), dp(14), dp(3))
        }
        root.addView(status)

        val frame = FrameLayout(this)
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    if (!addressLocked && url != null) { currentUrl = url; address.setText(url) }
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    if (url != null) currentUrl = url
                    updateProxyIdentity()
                }
            }
            webChromeClient = WebChromeClient()
        }
        frame.addView(web, FrameLayout.LayoutParams(-1, -1))
        val floatColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        floatColumn.addView(button("🛡\nProxy Setup", Color.rgb(0, 119, 255)) { showProxyPanel() })
        val gap = View(this); floatColumn.addView(gap, LinearLayout.LayoutParams(1, dp(12)))
        floatColumn.addView(button("🧹\nWebsite Data\n& Fingerprint", Color.rgb(112, 30, 205)) { showPrivacyPanel() })
        val floatParams = FrameLayout.LayoutParams(dp(158), -2, Gravity.RIGHT or Gravity.BOTTOM)
        floatParams.setMargins(0, 0, dp(8), dp(16))
        frame.addView(floatColumn, floatParams)
        root.addView(frame, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun normalize(input: String): String {
        val value = input.trim()
        if (value.isEmpty()) return HOME
        return if (value.contains("://")) value else if (value.contains(".") && !value.contains(" ")) "https://$value" else "https://www.google.com/search?q=" + java.net.URLEncoder.encode(value, "UTF-8")
    }

    private fun loadUrl(value: String) {
        val url = normalize(value)
        currentUrl = url
        address.setText(url)
        web.loadUrl(url)
    }

    private fun showProxyPanel() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
        val host = EditText(this).apply { hint = "Proxy hostname or IP"; setSingleLine() }
        val port = EditText(this).apply { hint = "Port"; inputType = 2; setSingleLine() }
        box.addView(host); box.addView(port)
        if (proxyHost.isNotEmpty()) host.setText(proxyHost)
        if (proxyPort.isNotEmpty()) port.setText(proxyPort)
        AlertDialog.Builder(this).setTitle("Proxy Setup")
            .setMessage("HTTP proxy • applies only to this app's WebView")
            .setView(box)
            .setPositiveButton("Connect") { _, _ ->
                proxyHost = host.text.toString().trim(); proxyPort = port.text.toString().trim()
                if (proxyHost.isBlank() || proxyPort.toIntOrNull() == null) {
                    Toast.makeText(this, "Enter a valid proxy host and port", Toast.LENGTH_LONG).show()
                } else applyProxy()
            }
            .setNeutralButton(if (proxyEnabled) "Disconnect" else "Cancel") { _, _ -> if (proxyEnabled) removeProxy() }
            .setNegativeButton("Close", null).show()
    }

    private fun applyProxy() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            Toast.makeText(this, "Proxy override is not supported by this WebView version", Toast.LENGTH_LONG).show()
            return
        }
        try {
            val config = ProxyConfig.Builder().addProxyRule("$proxyHost:$proxyPort").build()
            ProxyController.getInstance().setProxyOverride(config, executor) {
                runOnUiThread {
                    proxyEnabled = true
                    status.text = "Proxy connected • $proxyHost:$proxyPort • checking exit IP…"
                    web.reload()
                    updateProxyIdentity()
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Could not apply proxy: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun removeProxy() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) return
        ProxyController.getInstance().clearProxyOverride(executor) {
            runOnUiThread { proxyEnabled = false; status.text = "Not connected to proxy"; web.reload() }
        }
    }

    private fun updateProxyIdentity() {
        if (!proxyEnabled) return
        web.evaluateJavascript("(async()=>{try{let r=await fetch('https://ipapi.co/json/');let j=await r.json();return (j.country_name||'Unknown country')+' • '+(j.ip||'IP unavailable')}catch(e){return 'Proxy connected • IP lookup unavailable'}})()") { result ->
            runOnUiThread { status.text = "Proxy: " + result.trim('"').replace("\\", "") }
        }
    }

    private fun showPrivacyPanel() {
        val actions = arrayOf(
            "Clear All Data + Fresh Fingerprint + Reload",
            "Clear Cookies Only",
            "Clear Cache Only",
            "Clear Browsing History"
        )
        AlertDialog.Builder(this).setTitle("Website Data & Fingerprint")
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> clearAllData()
                    1 -> { CookieManager.getInstance().removeAllCookies { web.reload() }; CookieManager.getInstance().flush() }
                    2 -> { web.clearCache(true); web.reload() }
                    3 -> { web.clearHistory(); Toast.makeText(this, "Browsing history cleared", Toast.LENGTH_SHORT).show() }
                }
            }.setNegativeButton("Close", null).show()
    }

    private fun clearAllData() {
        val keep = if (addressLocked) address.text.toString().ifBlank { currentUrl } else currentUrl
        CookieManager.getInstance().removeAllCookies {
            runOnUiThread {
                CookieManager.getInstance().flush()
                web.clearCache(true)
                web.clearHistory()
                web.clearFormData()
                android.webkit.WebStorage.getInstance().deleteAllData()
                freshSeed = Random.nextInt()
                applyFreshProfile()
                if (addressLocked) address.setText(keep)
                currentUrl = keep
                web.loadUrl(keep)
                Toast.makeText(this, "Website data cleared • fresh browser profile applied", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun applyFreshProfile() {
        val profiles = listOf(
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36",
            "Mozilla/5.0 (Linux; Android 13; SM-S918B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0.0.0 Mobile Safari/537.36",
            "Mozilla/5.0 (Linux; Android 12; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"
        )
        web.settings.userAgentString = profiles[Random.nextInt(profiles.size)] + " GoruFresh/" + (freshSeed.toUInt().toString(16))
    }

    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::web.isInitialized) { web.stopLoading(); web.destroy() }
        super.onDestroy()
    }
}
