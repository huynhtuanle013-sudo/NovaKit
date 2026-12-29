package com.nstudio.mtoolkit

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import com.nstudio.mtoolkit.databinding.ActivityWebviewBinding

class WebViewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWebviewBinding

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWebviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(binding.webView, true)

        binding.webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
        }

        binding.webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                val cookies = cookieManager.getCookie(url ?: TARGET_URL)
                if (!cookies.isNullOrEmpty() && cookies.contains("c_user=")) {
                    getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .edit()
                        .putString(KEY_COOKIE, cookies)
                        .apply()
                }
            }
        }

        binding.doneButton.setOnClickListener { finish() }
        binding.webView.loadUrl(TARGET_URL)
    }

    companion object {
        const val TARGET_URL = "https://m.facebook.com/"
        const val PREFS_NAME = "mtoolkit_prefs"
        const val KEY_COOKIE = "fb_cookie"
    }
}
