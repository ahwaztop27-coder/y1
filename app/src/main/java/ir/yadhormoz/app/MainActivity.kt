package ir.yadhormoz.app

import android.app.Activity
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.net.http.SslError
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var loadingLayer: LinearLayout
    private lateinit var progress: ProgressBar
    private lateinit var offlineLayer: LinearLayout
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private val siteUrl = "https://yadhormoz.ir/"
    private val mainHost = "yadhormoz.ir"
    private val filePickerRequest = 5102
    private var pageLoaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(5, 5, 5)
        window.navigationBarColor = Color.rgb(5, 5, 5)
        window.decorView.systemUiVisibility = 0
        buildScreen()
        configureWebView()
        if (savedInstanceState != null && webView.restoreState(savedInstanceState) != null) {
            showLoading()
        } else {
            loadHome()
        }
    }

    private fun buildScreen() {
        val root = FrameLayout(this).apply { setBackgroundColor(Color.rgb(5, 5, 5)) }
        webView = WebView(this).apply { setBackgroundColor(Color.WHITE) }
        root.addView(webView, FrameLayout.LayoutParams(-1, -1))

        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(214, 168, 75))
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.TRANSPARENT)
            visibility = View.GONE
        }
        root.addView(progress, FrameLayout.LayoutParams(-1, dp(3), Gravity.TOP))

        loadingLayer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(28), dp(28), dp(28))
            setBackgroundColor(Color.rgb(5, 5, 5))
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.yadhormoz_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
        }
        loadingLayer.addView(logo, LinearLayout.LayoutParams(-1, dp(205)))
        val spinner = ProgressBar(this).apply {
            indeterminateTintList = android.content.res.ColorStateList.valueOf(Color.rgb(214, 168, 75))
        }
        loadingLayer.addView(spinner, LinearLayout.LayoutParams(dp(42), dp(42)).apply { topMargin = dp(26) })
        val loadingText = TextView(this).apply {
            text = "در حال ورود به یادهرمز…"
            textSize = 15f
            setTextColor(Color.rgb(225, 190, 115))
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        loadingLayer.addView(loadingText, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(15) })
        root.addView(loadingLayer, FrameLayout.LayoutParams(-1, -1))

        offlineLayer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(28), dp(28), dp(28))
            setBackgroundColor(Color.rgb(12, 12, 12))
            visibility = View.GONE
        }
        val offlineTitle = TextView(this).apply {
            text = "اتصال اینترنت برقرار نیست"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val retry = Button(this).apply {
            text = "تلاش دوباره"
            setOnClickListener { loadHome() }
        }
        offlineLayer.addView(offlineTitle, LinearLayout.LayoutParams(-1, -2))
        offlineLayer.addView(retry, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(18) })
        root.addView(offlineLayer, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    private fun configureWebView() {
        val s = webView.settings
        s.javaScriptEnabled = true // Required by the site's interactive features.
        s.domStorageEnabled = true
        s.databaseEnabled = true
        s.loadsImagesAutomatically = true
        s.javaScriptCanOpenWindowsAutomatically = false
        s.setSupportMultipleWindows(false)
        s.allowFileAccess = false
        s.allowContentAccess = true
        s.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        s.cacheMode = WebSettings.LOAD_DEFAULT
        s.mediaPlaybackRequiresUserGesture = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            s.safeBrowsingEnabled = true
        }
        s.userAgentString = s.userAgentString + " YadHormozAndroid/1.2"

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                val scheme = uri.scheme?.lowercase() ?: return true
                if (scheme == "https" && isTrustedHost(uri.host)) return false
                if (scheme == "http" && isTrustedHost(uri.host)) {
                    view.loadUrl(uri.buildUpon().scheme("https").build().toString())
                    return true
                }
                openExternal(uri)
                return true
            }

            @Suppress("DEPRECATION")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                val uri = Uri.parse(url)
                val scheme = uri.scheme?.lowercase() ?: return true
                if (scheme == "https" && isTrustedHost(uri.host)) return false
                if (scheme == "http" && isTrustedHost(uri.host)) {
                    view.loadUrl(uri.buildUpon().scheme("https").build().toString())
                    return true
                }
                openExternal(uri)
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                pageLoaded = false
                showLoading()
                offlineLayer.visibility = View.GONE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                pageLoaded = true
                loadingLayer.visibility = View.GONE
                progress.visibility = View.GONE
                offlineLayer.visibility = View.GONE
            }

            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: android.webkit.WebResourceError?) {
                if (request?.isForMainFrame == true) {
                    if (!isOnline()) {
                        loadingLayer.visibility = View.GONE
                        offlineLayer.visibility = View.VISIBLE
                    } else {
                        loadingLayer.visibility = View.GONE
                        Toast.makeText(this@MainActivity, "بارگذاری صفحه با خطا روبه‌رو شد", Toast.LENGTH_LONG).show()
                    }
                }
            }

            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                handler?.cancel() // Never bypass TLS certificate validation.
                loadingLayer.visibility = View.GONE
                Toast.makeText(this@MainActivity, "اتصال امن برقرار نشد؛ گواهی سایت را بررسی کنید", Toast.LENGTH_LONG).show()
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progress.progress = newProgress
                progress.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
                if (newProgress >= 100) loadingLayer.visibility = View.GONE
            }

            override fun onShowFileChooser(view: WebView?, callback: ValueCallback<Array<Uri>>?, params: FileChooserParams?): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                val mime = params?.acceptTypes?.filter { it.isNotBlank() }?.toTypedArray()?.takeIf { it.isNotEmpty() } ?: arrayOf("image/*", "application/pdf")
                val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = if (mime.size == 1) mime[0] else "*/*"
                    if (mime.size > 1) putExtra(Intent.EXTRA_MIME_TYPES, mime)
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, params?.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE)
                }
                return try {
                    startActivityForResult(Intent.createChooser(intent, "انتخاب فایل"), filePickerRequest)
                    true
                } catch (_: ActivityNotFoundException) {
                    fileCallback?.onReceiveValue(null)
                    fileCallback = null
                    false
                }
            }
        }

        webView.setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            val uri = Uri.parse(url)
            if (uri.scheme != "https" || !isTrustedHost(uri.host)) {
                openExternal(uri)
                return@DownloadListener
            }
            try {
                val request = DownloadManager.Request(uri)
                    .setMimeType(mimeType)
                    .addRequestHeader("User-Agent", userAgent)
                    .addRequestHeader("Cookie", CookieManager.getInstance().getCookie(url) ?: "")
                    .setTitle(URLUtil.guessFileName(url, contentDisposition, mimeType))
                    .setDescription("دریافت فایل از یادهرمز")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, URLUtil.guessFileName(url, contentDisposition, mimeType))
                (getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
                Toast.makeText(this, "دانلود آغاز شد", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(this, "امکان دانلود فایل وجود ندارد", Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun isTrustedHost(host: String?): Boolean = host != null && (host.equals(mainHost, true) || host.endsWith(".$mainHost", true))

    private fun showLoading() {
        loadingLayer.visibility = View.VISIBLE
        offlineLayer.visibility = View.GONE
    }

    private fun loadHome() {
        if (isOnline()) {
            showLoading()
            webView.loadUrl(siteUrl)
        } else {
            loadingLayer.visibility = View.GONE
            offlineLayer.visibility = View.VISIBLE
        }
    }

    private fun isOnline(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } else {
            @Suppress("DEPRECATION")
            cm.activeNetworkInfo?.isConnected == true
        }
    }

    private fun openExternal(uri: Uri) {
        when (uri.scheme?.lowercase()) {
            "mailto", "tel", "sms" -> try { startActivity(Intent(Intent.ACTION_VIEW, uri)) } catch (_: Exception) { Toast.makeText(this, "برنامه‌ای برای این پیوند پیدا نشد", Toast.LENGTH_SHORT).show() }
            "https", "http" -> try { startActivity(Intent(Intent.ACTION_VIEW, uri)) } catch (_: Exception) { }
            else -> Toast.makeText(this, "این نوع پیوند پشتیبانی نمی‌شود", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Compatibility with older Android versions")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == filePickerRequest) {
            val result = if (resultCode == RESULT_OK) {
                data?.clipData?.let { clip -> Array(clip.itemCount) { i -> clip.getItemAt(i).uri } }
                    ?: data?.data?.let { arrayOf(it) }
            } else null
            fileCallback?.onReceiveValue(result)
            fileCallback = null
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Compatibility with older Android versions")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        fileCallback?.onReceiveValue(null)
        fileCallback = null
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.webChromeClient = null
            webView.webViewClient = WebViewClient()
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.destroy()
        }
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
