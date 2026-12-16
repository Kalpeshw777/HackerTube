package org.hackertube.app.ui.player

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import org.hackertube.app.ui.common.openOnYouTube
import org.hackertube.app.ui.common.thumbnailUrls

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

/**
 * Persistent WebView-backed YouTube player. Designed to stay mounted across expand/minimize/PiP
 * and keep playing audio when the phone screen locks (when BackgroundPlaybackService is active).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubePlayerView(
  vid: String,
  useFrames: Boolean,
  autoplay: Boolean,
  isMiniMode: Boolean,
  playbackRate: Float = 1.0f,
  onWebViewReady: (WebView?) -> Unit,
  onStateChanged: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val activity = remember(context) { context.findActivity() }

  var playerStarted by remember(vid, autoplay) { mutableStateOf(autoplay || !useFrames) }
  var embedErrorCode by remember(vid) { mutableStateOf<Int?>(null) }
  var reloadNonce by remember(vid) { mutableIntStateOf(0) }
  var isFullscreen by remember { mutableStateOf(false) }

  val currentOnStateChanged by rememberUpdatedState(onStateChanged)
  val currentVid by rememberUpdatedState(vid)

  if (!playerStarted && useFrames && !isMiniMode) {
    val (primaryThumb, fallbackThumb) = remember(vid) { thumbnailUrls(vid, useFrames = true) }
    var thumbUrl by remember(vid) { mutableStateOf(primaryThumb) }
    Box(
      modifier = modifier
        .background(Color.Black)
        .clickable { playerStarted = true },
      contentAlignment = Alignment.Center,
    ) {
      AsyncImage(
        model = ImageRequest.Builder(context).data(thumbUrl).build(),
        contentDescription = "Play video",
        contentScale = ContentScale.Crop,
        onError = { if (thumbUrl != fallbackThumb) thumbUrl = fallbackThumb },
        modifier = Modifier.fillMaxSize(),
      )
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
        contentColor = Color.White,
        modifier = Modifier.size(width = 72.dp, height = 50.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(Icons.Default.PlayArrow, contentDescription = "Play", modifier = Modifier.size(34.dp))
        }
      }
    }
    return
  }

  if (embedErrorCode != null && !isMiniMode) {
    Box(
      modifier = modifier
        .background(Color(0xFF141414))
        .padding(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text(
          text = when (embedErrorCode) {
            101, 150 -> "This video's owner disabled embedded playback."
            100 -> "This video is unavailable or private on YouTube."
            else -> "Could not load embedded player (error $embedErrorCode)."
          },
          color = Color.White,
          style = MaterialTheme.typography.bodyMedium,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Button(
          onClick = { openOnYouTube(context, vid) },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
          Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(6.dp))
          Text("Watch on YouTube")
        }
        TextButton(onClick = {
          embedErrorCode = null
          reloadNonce++
        }) {
          Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(16.dp))
          Spacer(Modifier.size(4.dp))
          Text("Retry embed", color = Color.LightGray)
        }
      }
    }
    return
  }

  val customViewHolder = remember {
    object {
      var view: View? = null
      var callback: WebChromeClient.CustomViewCallback? = null
    }
  }

  fun exitFullscreen() {
    val decor = activity?.window?.decorView as? ViewGroup
    customViewHolder.view?.let { v -> decor?.removeView(v) }
    customViewHolder.view = null
    customViewHolder.callback?.onCustomViewHidden()
    customViewHolder.callback = null
    activity?.let { act ->
      act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
      val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
      controller.show(WindowInsetsCompat.Type.systemBars())
    }
    isFullscreen = false
  }

  BackHandler(enabled = isFullscreen) {
    exitFullscreen()
  }

  // Defer initial WebView inflation briefly so the expand transition stays 60/120fps on low-end devices.
  var mountWebView by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    delay(180)
    mountWebView = true
  }

  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  LaunchedEffect(playbackRate, mountWebView, vid) {
    if (mountWebView) {
      webViewRef?.evaluateJavascript("window.__htSetRate && window.__htSetRate($playbackRate);", null)
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      if (isFullscreen) exitFullscreen()
      onWebViewReady(null)
      webViewRef?.apply {
        stopLoading()
        loadUrl("about:blank")
        onPause()
        destroy()
      }
      webViewRef = null
    }
  }

  Box(modifier = modifier.background(Color.Black)) {
    if (!mountWebView) {
      val (primaryThumb, fallbackThumb) = remember(vid) { thumbnailUrls(vid, useFrames = useFrames) }
      var thumbUrl by remember(vid) { mutableStateOf(primaryThumb) }
      AsyncImage(
        model = ImageRequest.Builder(context).data(thumbUrl).build(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        onError = { if (thumbUrl != fallbackThumb) thumbUrl = fallbackThumb },
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      AndroidView(
        factory = { ctx ->
          object : WebView(ctx) {
            override fun onWindowVisibilityChanged(visibility: Int) {
              // Prevent Android from suspending WebView media timers when screen locks or window hides
              if (visibility == View.VISIBLE) {
                super.onWindowVisibilityChanged(visibility)
              } else {
                super.onWindowVisibilityChanged(View.VISIBLE)
              }
            }
          }.apply {
            setBackgroundColor(AndroidColor.BLACK)
            layoutParams = ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
            )
            settings.apply {
              javaScriptEnabled = true
              domStorageEnabled = true
              mediaPlaybackRequiresUserGesture = false
              loadWithOverviewMode = true
              useWideViewPort = true
              cacheMode = WebSettings.LOAD_DEFAULT
              mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
              userAgentString =
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
            }
            addJavascriptInterface(
              object {
                @JavascriptInterface
                fun onStateChange(state: Int) {
                  post { currentOnStateChanged(state) }
                }

                @JavascriptInterface
                fun onError(code: Int) {
                  post { embedErrorCode = code }
                }
              },
              "AndroidBridge",
            )
            webViewClient = object : WebViewClient() {
              override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                val host = request.url?.host.orEmpty()
                val allowed = host.contains("youtube.com") ||
                  host.contains("youtube-nocookie.com") ||
                  host.contains("youtu.be") ||
                  host.contains("hackertube.org") ||
                  host.contains("googlevideo.com") ||
                  host.contains("ytimg.com")
                return if (allowed && url.contains("/embed/")) {
                  false
                } else if (!allowed || url.contains("watch?v=")) {
                  openOnYouTube(ctx, currentVid)
                  true
                } else {
                  false
                }
              }
            }
            webChromeClient = object : WebChromeClient() {
              override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view == null) return
                if (customViewHolder.view != null) {
                  callback?.onCustomViewHidden()
                  return
                }
                val decor = activity?.window?.decorView as? FrameLayout ?: return
                customViewHolder.view = view
                customViewHolder.callback = callback
                view.setBackgroundColor(AndroidColor.BLACK)
                decor.addView(
                  view,
                  FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                  ),
                )
                activity.let { act ->
                  act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                  val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
                  controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                  controller.hide(WindowInsetsCompat.Type.systemBars())
                }
                isFullscreen = true
              }

              override fun onHideCustomView() {
                exitFullscreen()
              }
            }
            val html = buildYouTubeEmbedHtml(vid, autoplay, playbackRate)
            tag = "$vid:$reloadNonce"
            loadDataWithBaseURL("https://hackertube.org/", html, "text/html", "utf-8", null)
            webViewRef = this
            onWebViewReady(this)
          }
        },
        update = { webView ->
          val tagKey = "$vid:$reloadNonce"
          if (webView.tag != tagKey) {
            webView.tag = tagKey
            val safeVid = vid.replace(Regex("[^A-Za-z0-9_-]"), "")
            // If IFrame player is already ready, swap video seamlessly without full HTML reload
            webView.evaluateJavascript(
              """
              (function() {
                if (window.__htLoadVideo) { window.__htLoadVideo('$safeVid'); return 'ok'; }
                return 'reload';
              })();
              """.trimIndent(),
            ) { result ->
              if (result != "\"ok\"") {
                val html = buildYouTubeEmbedHtml(vid, autoplay, playbackRate)
                webView.loadDataWithBaseURL("https://hackertube.org/", html, "text/html", "utf-8", null)
              }
            }
          }
        },
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

private fun buildYouTubeEmbedHtml(vid: String, autoplay: Boolean, playbackRate: Float): String {
  val safeVid = vid.replace(Regex("[^A-Za-z0-9_-]"), "")
  val auto = if (autoplay) 1 else 0
  val safeRate = playbackRate.coerceIn(0.5f, 2.0f)
  return """
    <!doctype html>
    <html>
    <head>
      <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
      <style>
        html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
        #player { position: fixed; inset: 0; width: 100%; height: 100%; }
      </style>
      <script>
        // Keep embedded playback alive when screen locks or app is backgrounded
        (function() {
          try {
            Object.defineProperty(document, 'hidden', { get: function() { return false; }, configurable: true });
            Object.defineProperty(document, 'visibilityState', { get: function() { return 'visible'; }, configurable: true });
            var origDocAdd = document.addEventListener.bind(document);
            document.addEventListener = function(type, listener, opts) {
              if (type === 'visibilitychange' || type === 'webkitvisibilitychange') return;
              return origDocAdd(type, listener, opts);
            };
            var origWinAdd = window.addEventListener.bind(window);
            window.addEventListener = function(type, listener, opts) {
              if (type === 'visibilitychange' || type === 'webkitvisibilitychange' || type === 'pagehide') return;
              return origWinAdd(type, listener, opts);
            };
          } catch (e) {}
        })();
      </script>
    </head>
    <body>
      <div id="player"></div>
      <script src="https://www.youtube.com/iframe_api"></script>
      <script>
        var player = null;
        var desiredRate = $safeRate;
        window.__htPlay = function() { try { if (player && player.playVideo) player.playVideo(); } catch(e) {} };
        window.__htPause = function() { try { if (player && player.pauseVideo) player.pauseVideo(); } catch(e) {} };
        window.__htSetRate = function(rate) {
          desiredRate = rate;
          try { if (player && player.setPlaybackRate) player.setPlaybackRate(rate); } catch(e) {}
        };
        window.__htLoadVideo = function(v) {
          try {
            if (player && player.loadVideoById) { player.loadVideoById(v); return true; }
          } catch(e) {}
          return false;
        };
        function onYouTubeIframeAPIReady() {
          player = new YT.Player('player', {
            width: '100%',
            height: '100%',
            videoId: '$safeVid',
            host: 'https://www.youtube-nocookie.com',
            playerVars: {
              autoplay: $auto,
              playsinline: 1,
              rel: 0,
              modestbranding: 1,
              fs: 1,
              origin: 'https://hackertube.org'
            },
            events: {
              onReady: function() {
                try { if (desiredRate !== 1.0 && player && player.setPlaybackRate) player.setPlaybackRate(desiredRate); } catch(e) {}
              },
              onStateChange: function(e) {
                if (e.data === 1 && desiredRate !== 1.0) {
                  try { if (player && player.setPlaybackRate) player.setPlaybackRate(desiredRate); } catch(err) {}
                }
                if (window.AndroidBridge) {
                  AndroidBridge.onStateChange(e.data);
                }
              },
              onError: function(e) {
                if (window.AndroidBridge) {
                  AndroidBridge.onError(e.data || -1);
                }
              }
            }
          });
        }
      </script>
    </body>
    </html>
  """.trimIndent()
}
