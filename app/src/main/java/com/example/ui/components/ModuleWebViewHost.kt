package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.util.Base64
import android.view.ViewGroup
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.MimeTypeMap
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.ControlRoomModule
import com.example.ui.theme.PoliceNavy900
import kotlinx.coroutines.delay
import java.io.File

private const val VIRTUAL_HOST = "hathras-control.local"
private const val VIRTUAL_MODULES_PREFIX = "/modules/"
private const val VIRTUAL_BASE_URL = "https://$VIRTUAL_HOST$VIRTUAL_MODULES_PREFIX"
private const val TAG_WEBVIEW_DESTROYED = "hathras_webview_destroyed"

private sealed interface JsDialogState {
    data class Alert(val message: String, val result: JsResult) : JsDialogState
    data class Confirm(val message: String, val result: JsResult) : JsDialogState
    data class Prompt(
        val message: String,
        val defaultValue: String,
        val result: JsPromptResult
    ) : JsDialogState
}

/**
 * Intercepts requests for https://hathras-control.local/modules/<file> and serves the verbatim
 * bundled HTML files from app/src/main/assets/modules/ under a single secure HTTPS origin.
 */
private fun interceptModuleAssetRequest(
    context: Context,
    url: Uri
): WebResourceResponse? {
    if (url.host != VIRTUAL_HOST) return null
    val path = url.path ?: return null
    if (!path.startsWith(VIRTUAL_MODULES_PREFIX)) return null

    val fileName = path.removePrefix(VIRTUAL_MODULES_PREFIX)
    if (fileName.isBlank() || fileName.contains("..") || fileName.contains("/")) {
        return null
    }

    return try {
        val inputStream = context.assets.open("modules/$fileName")
        val mimeType = when {
            fileName.endsWith(".html", ignoreCase = true) -> "text/html"
            fileName.endsWith(".js", ignoreCase = true) -> "application/javascript"
            fileName.endsWith(".css", ignoreCase = true) -> "text/css"
            else -> "application/octet-stream"
        }
        val headers = mapOf(
            "Cache-Control" to "no-cache",
            "Access-Control-Allow-Origin" to "https://$VIRTUAL_HOST"
        )
        WebResourceResponse(mimeType, "UTF-8", 200, "OK", headers, inputStream)
    } catch (_: Exception) {
        null
    }
}

/**
 * Runtime JS bridge injected in onPageFinished without altering any bundled HTML file.
 * Enables window.print(), reliable clipboard writes, blob/data file exports, and real-time
 * localStorage snapshot syncing to the native Dashboard without needing a background WebView.
 */
private val RUNTIME_CAPABILITY_BRIDGE_JS = """
(function() {
  if (window.__hathrasBridgeInstalled) {
    if (window.__hathrasSyncStats) window.__hathrasSyncStats();
    return;
  }
  window.__hathrasBridgeInstalled = true;

  var syncTimer = null;
  window.__hathrasSyncStats = function() {
    try {
      if (!window.AndroidControlBridge || !window.AndroidControlBridge.syncPortalStats) return;
      var payload = JSON.stringify({
        ecc: window.localStorage.getItem('ecc_v2'),
        breakdown: window.localStorage.getItem('upPoliceBreakdownManagement_v2'),
        challans: window.localStorage.getItem('rsi_workshop_challans_v1'),
        master: window.localStorage.getItem('rsi_workshop_master_v1')
      });
      window.AndroidControlBridge.syncPortalStats(payload);
    } catch (e) {}
  };

  function scheduleSync() {
    if (syncTimer) clearTimeout(syncTimer);
    syncTimer = setTimeout(function() {
      syncTimer = null;
      window.__hathrasSyncStats();
    }, 150);
  }

  try {
    var origSet = Storage.prototype.setItem;
    var origRemove = Storage.prototype.removeItem;
    var origClear = Storage.prototype.clear;
    Storage.prototype.setItem = function(k, v) {
      origSet.apply(this, arguments);
      if (this === window.localStorage) scheduleSync();
    };
    Storage.prototype.removeItem = function(k) {
      origRemove.apply(this, arguments);
      if (this === window.localStorage) scheduleSync();
    };
    Storage.prototype.clear = function() {
      origClear.apply(this, arguments);
      if (this === window.localStorage) scheduleSync();
    };
  } catch (e) {}

  window.addEventListener('pagehide', function() { window.__hathrasSyncStats(); });
  window.__hathrasSyncStats();

  window.print = function() {
    if (window.AndroidControlBridge && window.AndroidControlBridge.printPage) {
      window.AndroidControlBridge.printPage();
    }
  };

  try {
    var origClipboard = navigator.clipboard;
    var writeFn = function(text) {
      return new Promise(function(resolve) {
        try {
          if (window.AndroidControlBridge && window.AndroidControlBridge.copyText) {
            window.AndroidControlBridge.copyText(String(text == null ? '' : text));
          }
          resolve();
        } catch (e) {
          resolve();
        }
      });
    };
    if (origClipboard) {
      try {
        origClipboard.writeText = writeFn;
      } catch (e) {
        Object.defineProperty(navigator, 'clipboard', {
          configurable: true,
          value: { writeText: writeFn }
        });
      }
    } else {
      Object.defineProperty(navigator, 'clipboard', {
        configurable: true,
        value: { writeText: writeFn }
      });
    }
  } catch (e) {}

  document.addEventListener('click', function(ev) {
    var el = ev.target;
    while (el && el.tagName !== 'A') {
      el = el.parentElement;
    }
    if (!el) return;
    var href = el.getAttribute('href') || '';
    var downloadName = el.getAttribute('download');
    if (href.indexOf('blob:') === 0) {
      ev.preventDefault();
      var fname = downloadName || 'export_file';
      fetch(href).then(function(r) { return r.blob(); }).then(function(blob) {
        var reader = new FileReader();
        reader.onloadend = function() {
          var res = String(reader.result || '');
          var comma = res.indexOf(',');
          var base64 = comma >= 0 ? res.slice(comma + 1) : res;
          var mime = blob.type || 'application/octet-stream';
          if (window.AndroidControlBridge && window.AndroidControlBridge.exportFile) {
            window.AndroidControlBridge.exportFile(fname, mime, base64);
          }
        };
        reader.readAsDataURL(blob);
      }).catch(function() {});
    } else if (href.indexOf('data:') === 0 && downloadName) {
      ev.preventDefault();
      var commaIdx = href.indexOf(',');
      if (commaIdx > 0) {
        var meta = href.slice(5, commaIdx);
        var mimeType = meta.split(';')[0] || 'application/octet-stream';
        var isBase64 = meta.indexOf('base64') >= 0;
        var payload = href.slice(commaIdx + 1);
        var b64 = isBase64 ? payload : btoa(unescape(encodeURIComponent(decodeURIComponent(payload))));
        if (window.AndroidControlBridge && window.AndroidControlBridge.exportFile) {
          window.AndroidControlBridge.exportFile(downloadName, mimeType, b64);
        }
      }
    }
  }, true);
})();
""".trimIndent()

private class AndroidControlBridge(
    private val context: Context,
    private val webViewProvider: () -> WebView?,
    private val moduleTitle: String,
    private val onStatsSnapshot: (String) -> Unit
) {
    @JavascriptInterface
    fun syncPortalStats(snapshotJson: String) {
        val webView = webViewProvider()
        if (webView != null) {
            webView.post { onStatsSnapshot(snapshotJson) }
        } else {
            onStatsSnapshot(snapshotJson)
        }
    }

    @JavascriptInterface
    fun printPage() {
        val webView = webViewProvider() ?: return
        webView.post {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            if (printManager != null) {
                val jobName = "$moduleTitle - प्रिंट"
                val adapter = webView.createPrintDocumentAdapter(jobName)
                printManager.print(jobName, adapter, PrintAttributes.Builder().build())
            }
        }
    }

    @JavascriptInterface
    fun copyText(text: String) {
        val webView = webViewProvider() ?: return
        webView.post {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(moduleTitle, text))
        }
    }

    @JavascriptInterface
    fun exportFile(fileName: String, mimeType: String, base64Data: String) {
        val webView = webViewProvider() ?: return
        webView.post {
            try {
                val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\- ]"), "_").ifBlank { "export.dat" }
                val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                val resolvedMime = mimeType.ifBlank {
                    MimeTypeMap.getSingleton()
                        .getMimeTypeFromExtension(safeName.substringAfterLast('.', ""))
                        ?: "application/octet-stream"
                }

                // Save copy to Downloads on Android 10+ (zero permissions via MediaStore)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                        put(MediaStore.Downloads.MIME_TYPE, resolvedMime)
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (uri != null) {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    }
                }

                // Also write to cache/exports for immediate sharing via FileProvider
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val outFile = File(exportDir, safeName)
                outFile.writeBytes(bytes)

                val shareUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = resolvedMime
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    putExtra(Intent.EXTRA_SUBJECT, safeName)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                Toast.makeText(context, "फ़ाइल तैयार है: $safeName", Toast.LENGTH_SHORT).show()
                context.startActivity(Intent.createChooser(shareIntent, safeName))
            } catch (_: Exception) {
                Toast.makeText(context, "फ़ाइल सहेजने में समस्या आई", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ModuleWebViewHost(
    module: ControlRoomModule,
    onBackToDashboard: () -> Unit,
    onPortalStatsSnapshot: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webViewGeneration by remember(module.id) { mutableIntStateOf(0) }
    var autoRecoverCount by remember(module.id) { mutableIntStateOf(0) }
    var pendingAutoRecover by remember(module.id) { mutableStateOf(false) }
    var rendererCrashed by remember(module.id) { mutableStateOf(false) }
    var isLoading by remember(module.id, webViewGeneration) { mutableStateOf(true) }
    var jsDialog by remember { mutableStateOf<JsDialogState?>(null) }
    var promptInput by remember { mutableStateOf("") }

    // Pending geolocation callback while requesting runtime permission
    var pendingGeoOrigin by remember { mutableStateOf<String?>(null) }
    var pendingGeoCallback by remember { mutableStateOf<GeolocationPermissions.Callback?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        pendingGeoCallback?.invoke(pendingGeoOrigin, granted, false)
        pendingGeoOrigin = null
        pendingGeoCallback = null
    }

    // Zero-permission system file picker for <input type="file">
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        pendingFileCallback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
        pendingFileCallback = null
    }

    // Sync localStorage snapshot before leaving module
    fun handleExitToDashboard() {
        val wv = webViewRef
        if (wv != null && wv.tag != TAG_WEBVIEW_DESTROYED) {
            try {
                wv.evaluateJavascript(
                    "if(window.__hathrasSyncStats){window.__hathrasSyncStats();}",
                    null
                )
            } catch (_: Exception) {
            }
        }
        onBackToDashboard()
    }

    // Bounded single auto-recovery after renderer crash (never infinite loop)
    LaunchedEffect(pendingAutoRecover) {
        if (pendingAutoRecover) {
            delay(350L)
            pendingAutoRecover = false
            rendererCrashed = false
            webViewGeneration += 1
        }
    }

    // Pause / resume Chromium renderer cleanly with Activity lifecycle
    DisposableEffect(lifecycleOwner, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = webViewRef ?: return@LifecycleEventObserver
            if (wv.tag == TAG_WEBVIEW_DESTROYED) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> wv.onResume()
                Lifecycle.Event.ON_PAUSE -> wv.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler {
        val currentWebView = webViewRef
        if (currentWebView != null && currentWebView.tag != TAG_WEBVIEW_DESTROYED && currentWebView.canGoBack()) {
            currentWebView.goBack()
        } else {
            handleExitToDashboard()
        }
    }

    DisposableEffect(module.id) {
        onDispose {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            pendingGeoOrigin = null
            pendingGeoCallback = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Slim official top navigation bar with safe-area top status bar padding
        Surface(
            color = PoliceNavy900,
            contentColor = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("module_top_bar")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { handleExitToDashboard() },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("module_back_button")
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_back_button),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = module.title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                            .testTag("module_title_text")
                    )
                }

                if (isLoading && !rendererCrashed) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = Color(0xFF60A5FA),
                        trackColor = Color(0xFF1E3A5F)
                    )
                } else {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = Color(0xFF1E3A5F)
                    )
                }
            }
        }

        // Full-screen WebView hosting the unmodified HTML file from same origin
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (rendererCrashed) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "मॉड्यूल रीलोड करना आवश्यक है",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "डिवाइस मेमोरी कम होने के कारण पेज बंद हो गया था। आपका सेव डेटा सुरक्षित है।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            autoRecoverCount = 0
                            rendererCrashed = false
                            webViewGeneration += 1
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PoliceNavy900),
                        modifier = Modifier.testTag("module_reload_button")
                    ) {
                        Text("मॉड्यूल पुनः लोड करें", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                key(module.id, webViewGeneration) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("module_webview"),
                        onRelease = { view ->
                            if (webViewRef === view) {
                                webViewRef = null
                            }
                            safeDestroyWebView(view, "AndroidControlBridge")
                        },
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                                }
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.setGeolocationEnabled(true)
                                settings.allowFileAccess = false
                                settings.allowContentAccess = true
                                settings.javaScriptCanOpenWindowsAutomatically = true
                                settings.setSupportMultipleWindows(false)
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.builtInZoomControls = false
                                settings.displayZoomControls = false
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE

                                val bridge = AndroidControlBridge(
                                    context = ctx,
                                    webViewProvider = { webViewRef },
                                    moduleTitle = module.title,
                                    onStatsSnapshot = onPortalStatsSnapshot
                                )
                                addJavascriptInterface(bridge, "AndroidControlBridge")

                                webViewClient = object : WebViewClient() {
                                    override fun shouldInterceptRequest(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): WebResourceResponse? {
                                        val uri = request?.url ?: return null
                                        return interceptModuleAssetRequest(ctx, uri)
                                            ?: super.shouldInterceptRequest(view, request)
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val uri = request?.url ?: return false
                                        val scheme = uri.scheme?.lowercase().orEmpty()

                                        // Handle phone dialing, SMS, email externally (zero CALL_PHONE permission)
                                        if (scheme == "tel") {
                                            launchExternalIntent(ctx, Intent(Intent.ACTION_DIAL, uri))
                                            return true
                                        }
                                        if (scheme == "sms" || scheme == "smsto" || scheme == "mailto") {
                                            launchExternalIntent(ctx, Intent(Intent.ACTION_SENDTO, uri))
                                            return true
                                        }

                                        // Allow same-origin HTML modules inside WebView
                                        if (uri.host == VIRTUAL_HOST) {
                                            return false
                                        }

                                        // Keep embedded sub-frames (e.g., Google Maps iframe) inside WebView
                                        if (!request.isForMainFrame) {
                                            return false
                                        }

                                        // Open WhatsApp, external Google Maps links, and other external links externally
                                        if (scheme == "http" || scheme == "https" || scheme == "whatsapp") {
                                            launchExternalIntent(ctx, Intent(Intent.ACTION_VIEW, uri))
                                            return true
                                        }

                                        return false
                                    }

                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        isLoading = true
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                        if (url != null && url.startsWith("https://$VIRTUAL_HOST")) {
                                            view?.evaluateJavascript(RUNTIME_CAPABILITY_BRIDGE_JS, null)
                                        }
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?
                                    ): Boolean {
                                        // Handle renderer termination gracefully without double-destroy or crash loops
                                        if (webViewRef === view) {
                                            webViewRef = null
                                        }
                                        if (view != null) {
                                            safeDestroyWebView(view, "AndroidControlBridge")
                                        }
                                        if (autoRecoverCount < 1) {
                                            autoRecoverCount += 1
                                            pendingAutoRecover = true
                                        } else {
                                            rendererCrashed = true
                                        }
                                        return true
                                    }
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onGeolocationPermissionsShowPrompt(
                                        origin: String?,
                                        callback: GeolocationPermissions.Callback?
                                    ) {
                                        if (origin == null || callback == null) return
                                        val hasFine = ContextCompat.checkSelfPermission(
                                            ctx,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        ) == PackageManager.PERMISSION_GRANTED
                                        val hasCoarse = ContextCompat.checkSelfPermission(
                                            ctx,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        ) == PackageManager.PERMISSION_GRANTED

                                        if (hasFine || hasCoarse) {
                                            callback.invoke(origin, true, false)
                                        } else {
                                            pendingGeoOrigin = origin
                                            pendingGeoCallback = callback
                                            locationPermissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                    }

                                    override fun onJsAlert(
                                        view: WebView?,
                                        url: String?,
                                        message: String?,
                                        result: JsResult?
                                    ): Boolean {
                                        if (result == null) return false
                                        jsDialog = JsDialogState.Alert(message.orEmpty(), result)
                                        return true
                                    }

                                    override fun onJsConfirm(
                                        view: WebView?,
                                        url: String?,
                                        message: String?,
                                        result: JsResult?
                                    ): Boolean {
                                        if (result == null) return false
                                        jsDialog = JsDialogState.Confirm(message.orEmpty(), result)
                                        return true
                                    }

                                    override fun onJsPrompt(
                                        view: WebView?,
                                        url: String?,
                                        message: String?,
                                        defaultValue: String?,
                                        result: JsPromptResult?
                                    ): Boolean {
                                        if (result == null) return false
                                        promptInput = defaultValue.orEmpty()
                                        jsDialog = JsDialogState.Prompt(
                                            message = message.orEmpty(),
                                            defaultValue = defaultValue.orEmpty(),
                                            result = result
                                        )
                                        return true
                                    }

                                    override fun onShowFileChooser(
                                        webView: WebView?,
                                        filePathCallback: ValueCallback<Array<Uri>>?,
                                        fileChooserParams: FileChooserParams?
                                    ): Boolean {
                                        pendingFileCallback?.onReceiveValue(null)
                                        pendingFileCallback = filePathCallback
                                        val acceptTypes = fileChooserParams?.acceptTypes
                                            ?.filter { it.isNotBlank() }
                                            ?.flatMap { it.split(",") }
                                            ?.map { it.trim() }
                                            ?.filter { it.isNotBlank() }
                                            ?.map { type ->
                                                when {
                                                    type.contains("/") -> type
                                                    type.equals(".json", ignoreCase = true) -> "application/json"
                                                    type.equals(".png", ignoreCase = true) -> "image/png"
                                                    type.equals(".jpg", ignoreCase = true) ||
                                                        type.equals(".jpeg", ignoreCase = true) -> "image/jpeg"
                                                    else -> "*/*"
                                                }
                                            }
                                            ?.distinct()
                                            .orEmpty()
                                            .ifEmpty { listOf("*/*") }

                                        return try {
                                            fileChooserLauncher.launch(acceptTypes.toTypedArray())
                                            true
                                        } catch (_: Exception) {
                                            pendingFileCallback?.onReceiveValue(null)
                                            pendingFileCallback = null
                                            false
                                        }
                                    }
                                }

                                webViewRef = this
                                loadUrl(VIRTUAL_BASE_URL + module.file)
                            }
                        }
                    )
                }
            }
        }
    }

    // Native Compose Dialogs for JS alert() / confirm() / prompt()
    when (val dialog = jsDialog) {
        is JsDialogState.Alert -> {
            AlertDialog(
                onDismissRequest = {
                    dialog.result.confirm()
                    jsDialog = null
                },
                title = { Text(module.title, style = MaterialTheme.typography.titleMedium) },
                text = { Text(dialog.message, style = MaterialTheme.typography.bodyMedium) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            dialog.result.confirm()
                            jsDialog = null
                        }
                    ) {
                        Text(stringResource(R.string.dialog_ok))
                    }
                }
            )
        }

        is JsDialogState.Confirm -> {
            AlertDialog(
                onDismissRequest = {
                    dialog.result.cancel()
                    jsDialog = null
                },
                title = { Text(module.title, style = MaterialTheme.typography.titleMedium) },
                text = { Text(dialog.message, style = MaterialTheme.typography.bodyMedium) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            dialog.result.confirm()
                            jsDialog = null
                        }
                    ) {
                        Text(stringResource(R.string.dialog_ok))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            dialog.result.cancel()
                            jsDialog = null
                        }
                    ) {
                        Text(stringResource(R.string.dialog_cancel))
                    }
                }
            )
        }

        is JsDialogState.Prompt -> {
            AlertDialog(
                onDismissRequest = {
                    dialog.result.cancel()
                    jsDialog = null
                },
                title = { Text(module.title, style = MaterialTheme.typography.titleMedium) },
                text = {
                    Column {
                        if (dialog.message.isNotBlank()) {
                            Text(
                                text = dialog.message,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }
                        OutlinedTextField(
                            value = promptInput,
                            onValueChange = { promptInput = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            dialog.result.confirm(promptInput)
                            jsDialog = null
                        }
                    ) {
                        Text(stringResource(R.string.dialog_ok))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            dialog.result.cancel()
                            jsDialog = null
                        }
                    ) {
                        Text(stringResource(R.string.dialog_cancel))
                    }
                }
            )
        }

        null -> Unit
    }
}

private fun launchExternalIntent(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "यह लिंक खोलने के लिए ऐप उपलब्ध नहीं है", Toast.LENGTH_SHORT).show()
    }
}

private fun safeDestroyWebView(webView: WebView, jsInterfaceName: String? = null) {
    if (webView.tag == TAG_WEBVIEW_DESTROYED) return
    webView.tag = TAG_WEBVIEW_DESTROYED
    try {
        webView.stopLoading()
        webView.onPause()
        if (jsInterfaceName != null) {
            webView.removeJavascriptInterface(jsInterfaceName)
        }
        webView.webChromeClient = null
        webView.webViewClient = WebViewClient()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.removeAllViews()
        webView.destroy()
    } catch (_: Exception) {
        // Ignore teardown errors if renderer already exited
    }
}
