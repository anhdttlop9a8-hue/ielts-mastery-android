package com.ieltsmastery.app.print

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * Print-Ready A4 PDF Exporter using Rust-generated HTML5/CSS3 + Android WebView PrintDocumentAdapter.
 * Keeps APK lightweight while supporting Wi-Fi printing and Save-as-PDF natively on Android 10-17.
 */
object AndroidExamPrinter {
    private var activeWebView: WebView? = null

    fun printA4Html(
        activityContext: Context,
        jobName: String,
        htmlContent: String,
        onError: (String) -> Unit = {},
    ) {
        runCatching {
            val webView = WebView(activityContext)
            webView.settings.javaScriptEnabled = false
            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean = false

                override fun onPageFinished(view: WebView, url: String?) {
                    val printManager =
                        activityContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    if (printManager == null) {
                        onError("PrintManager không khả dụng trên thiết bị này.")
                        activeWebView = null
                        return
                    }
                    val adapter = view.createPrintDocumentAdapter(jobName)
                    val attributes = PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build()
                    printManager.print(jobName, adapter, attributes)
                    activeWebView = null
                }
            }
            activeWebView = webView
            webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
        }.onFailure { err ->
            activeWebView = null
            onError(err.message ?: "Không thể khởi chạy Android PrintManager.")
        }
    }
}
