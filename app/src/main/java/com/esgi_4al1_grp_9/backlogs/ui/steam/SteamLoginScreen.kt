package com.esgi_4al1_grp_9.backlogs.ui.steam

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.esgi_4al1_grp_9.backlogs.data.remote.steam.SteamOpenId

/**
 * Shows Steam's login page. When Steam sends the user to SteamOpenId.RETURN_TO, we stop there
 * and give the parameters of that address to onCallback.
 */
@SuppressLint("SetJavaScriptEnabled")   // Steam's login page needs JavaScript
@Composable
fun SteamLoginScreen(onCallback: (Map<String, String>) -> Unit) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            val webView = WebView(context)
            webView.settings.javaScriptEnabled = true
            webView.settings.domStorageEnabled = true

            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val url = request.url
                    if (!SteamOpenId.isCallback(url.toString())) {
                        return false   // a normal Steam page: let the WebView load it
                    }

                    val params = mutableMapOf<String, String>()
                    for (name in url.queryParameterNames) {
                        params[name] = url.getQueryParameter(name) ?: ""
                    }
                    onCallback(params)
                    return true   // don't load the fake address
                }
            }

            webView.loadUrl(SteamOpenId.loginUrl())
            webView
        },
    )
}
