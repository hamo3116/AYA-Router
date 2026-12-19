package com.aya.router

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    RouterHomeScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RouterHomeScreen(modifier: Modifier = Modifier) {
    var routerAddress by remember { mutableStateOf("http://192.168.1.1") }
    var currentUrl by remember { mutableStateOf("http://192.168.1.1") }
    var progress by remember { mutableIntStateOf(0) }
    var lastError by remember { mutableStateOf<String?>(null) }
    var reloadTrigger by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "AYA Router", style = MaterialTheme.typography.headlineSmall)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = routerAddress,
                onValueChange = { routerAddress = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Router URL / IP") }
            )
            Button(
                onClick = {
                    val normalized = normalizeUrl(routerAddress)
                    routerAddress = normalized
                    currentUrl = normalized
                    lastError = null
                    reloadTrigger++
                }
            ) {
                Text("Open")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                routerAddress = "http://192.168.1.1"
                currentUrl = "http://192.168.1.1"
                lastError = null
                reloadTrigger++
            }) { Text("192.168.1.1") }

            OutlinedButton(onClick = {
                routerAddress = "http://192.168.0.1"
                currentUrl = "http://192.168.0.1"
                lastError = null
                reloadTrigger++
            }) { Text("192.168.0.1") }

            OutlinedButton(onClick = {
                lastError = null
                reloadTrigger++
            }) { Text("Reload") }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth()
            )
        }

        lastError?.let { errorMsg ->
            Text(
                text = "تعذر التحميل: $errorMsg",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    lastError = error?.description?.toString() ?: "Connection error"
                                }
                            }
                        }
                        loadUrl(currentUrl)
                    }
                },
                update = { webView ->
                    if (reloadTrigger >= 0 && webView.url != currentUrl) {
                        webView.loadUrl(currentUrl)
                    } else if (reloadTrigger > 0) {
                        webView.reload()
                    }
                }
            )
        }
    }
}

private fun normalizeUrl(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return "http://192.168.1.1"
    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
    } else {
        "http://$trimmed"
    }
}
