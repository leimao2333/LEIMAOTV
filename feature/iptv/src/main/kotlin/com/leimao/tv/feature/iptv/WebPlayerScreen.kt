package com.leimao.tv.feature.iptv

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.leimao.tv.core.designsystem.focus.FocusableCard
import com.leimao.tv.core.designsystem.focus.requestFocusWhenReady
import com.leimao.tv.core.designsystem.theme.TvText
import com.leimao.tv.core.model.Channel
import kotlinx.coroutines.delay
import android.graphics.Color as AndroidColor

/**
 * 网页直播播放页（LIVE-33）。
 *
 * ## 为什么直播端需要「网页」这条路
 *
 * 直连源（M3U / TXT）的地址是第三方聚合出来的流，断了就是断了 —— 用户能做的只有换源。
 * 而各台官网的直播页几乎不会下线：多一条「打开官网页面看」的路，等于给每个台配了一个
 * 不会失效的兜底。参考项目（utao）能长期可用，靠的就是这件事。
 *
 * ## 它和播放内核是两套东西
 *
 * 页面里的播放器由站点自己拉起（有的还是 iframe + 自研播放器），拿不到裸流地址，
 * 所以这里**不经过 Media3**：直接内嵌 WebView，再注入一段脚本把页面里的 `<video>`
 * 拎到全屏、解除静音、音量拉满、并持续把「被站点换掉的 video」重新接上。
 *
 * ## 为什么有两个显示模式
 *
 * - **全屏**（默认）：画面铺满，遥控器只管换台 —— 看电视的常态；
 * - **网页**：还原页面布局，站点自带的选集 / 清晰度 / 登录按钮都在 —— 需要操作站点时才用。
 *
 * 全屏模式会盖住站点自带的控件（脚本把 video 提到最上层），这不是缺陷而是取舍：
 * 电视上没人想用遥控器去点一个 12px 的齿轮。要操作页面就切到「网页」。
 */
@Composable
fun WebPlayerScreen(
    channel: Channel,
    favorite: Boolean,
    onToggleFavorite: () -> Unit,
    onSwitchChannel: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    /**
     * WebView 的持有者。
     *
     * **刻意不是 Compose 状态**：第一版把实例写进 `mutableStateOf`，在 `AndroidView` 的
     * factory 里赋值 —— 赋值触发重组合，而 `DisposableEffect(webView)` 的 key 随之变化，
     * 于是「刚创建好、页面刚加载完」的 WebView 立刻被当成旧实例销毁了。
     * 实测日志：`Application attempted to call on a destroyed WebView`，界面永远停在
     * 「正在打开网页直播…」。改成普通字段后，生命周期只由 `key(streamUrl)` 决定。
     */
    val web = remember { WebViewHolder() }
    var progress by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    /** 全屏 = 把 video 拎出来铺满；false = 还原页面，让用户能点站点自己的按钮 */
    var fullscreen by remember { mutableStateOf(true) }

    /** 网页操控模式：方向键改为在页面的可点元素之间移动焦点（见 [INJECT_SCRIPT] 的 `__lmNav`） */
    var pageMode by remember { mutableStateOf(false) }

    var hudVisible by remember { mutableStateOf(true) }
    var hudTick by remember { mutableIntStateOf(0) }
    var reloadTick by remember { mutableIntStateOf(0) }

    val rootFocus = remember { FocusRequester() }
    val firstButtonFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) { rootFocus.requestFocusWhenReady() }

    // HUD 与播放页同一条规矩：只回答「这是哪个台」，答完就让开画面（PLAY-10）
    LaunchedEffect(hudVisible, hudTick) {
        if (!hudVisible) return@LaunchedEffect
        delay(WEB_HUD_AUTO_HIDE_MS)
        hudVisible = false
    }

    // 换台 / 换页之后重新亮一次：用户按 ↑↓ 时最想知道的就是「现在是什么台」
    LaunchedEffect(channel.id, reloadTick) {
        hudVisible = true
        hudTick++
    }

    LaunchedEffect(hudVisible) {
        if (hudVisible) firstButtonFocus.requestFocusWhenReady() else rootFocus.requestFocusWhenReady()
    }

    // 注入模式的切换：脚本在页面里跑着，这里只改它的状态，不重新加载页面
    LaunchedEffect(fullscreen, pageMode) {
        web.script(modeScript(fullscreen))
        if (pageMode) web.script("window.__lmFocusFirst && window.__lmFocusFirst()")
    }

    BackHandler {
        when {
            pageMode -> pageMode = false
            hudVisible -> hudVisible = false
            else -> onBack()
        }
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black)
                .focusRequester(rootFocus)
                .focusable()
                .onPreviewKeyEvent { event ->
                    // HUD 开着时把按键放行给焦点系统：方向键在按钮之间走、OK 点按钮。
                    // 只拦返回键 —— 焦点在按钮上时系统返回不一定能传到 BackHandler
                    if (hudVisible) {
                        if (event.key == Key.Back && event.type == KeyEventType.KeyDown) {
                            hudVisible = false
                            return@onPreviewKeyEvent true
                        }
                        if (event.type == KeyEventType.KeyDown) {
                            hudTick++
                        }
                        return@onPreviewKeyEvent false
                    }
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                    hudVisible = true
                    hudTick++
                    handleWebKey(
                        key = event.key,
                        pageMode = pageMode,
                        web = web,
                        onExitPageMode = { pageMode = false },
                        onSwitchChannel = onSwitchChannel,
                        onToggleFullscreen = { fullscreen = !fullscreen },
                        onReload = { reloadTick++ },
                        onBack = onBack,
                    )
                    // 一律消费：网页台没有别的按键消费者，放行只会让事件继续往上冒
                    true
                },
    ) {
        key(channel.streamUrl) {
            // 这一块的存活期 = 一个页面地址。切台时 key 变化，旧 WebView 在这里被销毁，
            // 新的一块拿全新的实例 —— 不做「复用同一个 WebView 换 URL」，
            // 站点自己的播放器会留下上一个台的定时器与播放器实例，换台后常常「只有声音没有画面」
            DisposableEffect(Unit) {
                onDispose { web.destroy() }
            }
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    createWebView(
                        context = ctx,
                        onProgress = { progress = it },
                        onStarted = {
                            loading = true
                            error = null
                        },
                        onFinished = { view ->
                            loading = false
                            // 注入必须在 onPageFinished 之后：脚本要拿 document.body 与 <video>，
                            // 早了页面还没解析完，注入进去的定时器找不到任何元素
                            view.runScript(INJECT_SCRIPT)
                            view.runScript(modeScript(fullscreen))
                        },
                        onError = { message ->
                            loading = false
                            error = message
                        },
                    ).apply {
                        web.view = this
                        loadUrl(channel.streamUrl)
                    }
                },
            )
        }

        // 重载：同一个 URL 再走一遍（站点的播放器偶尔会卡在「转圈不动」）
        LaunchedEffect(reloadTick) {
            if (reloadTick == 0) return@LaunchedEffect
            loading = true
            error = null
            web.reload()
        }

        // 加载进度：网页直播的等待比直连流长得多（要下整页 JS），
        // 不给进度的话「黑屏十几秒」和「页面坏了」在用户眼里一模一样
        if (loading && error == null) {
            WebLoadingPill(progress = progress, modifier = Modifier.align(Alignment.TopCenter))
        }

        error?.let { message ->
            WebErrorPanel(
                message = message,
                onRetry = { reloadTick++ },
                onBack = onBack,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        if (hudVisible) {
            WebHud(
                channel = channel,
                favorite = favorite,
                fullscreen = fullscreen,
                pageMode = pageMode,
                firstButtonFocus = firstButtonFocus,
                onTogglePlay = { web.script("window.__lmToggle && window.__lmToggle()") },
                onToggleFullscreen = { fullscreen = !fullscreen },
                onTogglePageMode = {
                    pageMode = true
                    hudVisible = false
                },
                onReload = { reloadTick++ },
                onToggleFavorite = onToggleFavorite,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        // 网页操控模式的常驻提示：这个模式下方向键不再换台，
        // 不给提示的话用户会以为遥控器失灵了
        if (pageMode) {
            PageModeHint(modifier = Modifier.align(Alignment.TopStart))
        }
    }
}

/**
 * 按键分发。只在 HUD 收起、且不在网页操控模式时走到这里。
 *
 * 网页操控模式下方向键改调 JS：页面里的焦点移动由脚本按可视元素计算，
 * 比把按键交给 WebView 更可控（WebView 自己会把方向键当成滚动，页面常常一动不动）。
 */
private fun handleWebKey(
    key: Key,
    pageMode: Boolean,
    web: WebViewHolder,
    onExitPageMode: () -> Unit,
    onSwitchChannel: (Int) -> Unit,
    onToggleFullscreen: () -> Unit,
    onReload: () -> Unit,
    onBack: () -> Unit,
) {
    if (pageMode) {
        when (key) {
            Key.Back -> onExitPageMode()
            Key.DirectionLeft -> web.script("window.__lmNav && window.__lmNav(-1)")
            Key.DirectionRight -> web.script("window.__lmNav && window.__lmNav(1)")
            Key.DirectionUp -> web.script("window.scrollBy(0, -240)")
            Key.DirectionDown -> web.script("window.scrollBy(0, 240)")
            Key.DirectionCenter, Key.Enter, Key.NumPadEnter ->
                web.script("window.__lmOk && window.__lmOk()")
            else -> Unit
        }
        return
    }
    when (key) {
        Key.DirectionUp -> onSwitchChannel(-1)
        Key.DirectionDown -> onSwitchChannel(1)
        // 左右键切显示模式而不是快进：网页直播的进度由站点控制，快进没有意义
        Key.DirectionLeft, Key.DirectionRight -> onToggleFullscreen()
        Key.Menu -> onReload()
        Key.Back -> onBack()
        else -> Unit
    }
}

/**
 * WebView 的持有者（LIVE-33）。
 *
 * 一个普通的可变字段，**不是 Compose 状态**。原因见 [WebPlayerScreen] 里的注释：
 * 把实例写进 `mutableStateOf` 会在赋值时触发重组合，而 effect 的 key 又盯着它，
 * 结果是「刚加载完的页面被自己销毁」。生命周期改由 `key(streamUrl)` 决定之后，
 * 这里只负责「拿到当前实例」和「销毁它」。
 */
private class WebViewHolder {
    var view: WebView? = null

    fun script(js: String) {
        view?.runScript(js)
    }

    fun reload() {
        view?.reload()
    }

    /**
     * 销毁。先摘出视图树再 `destroy()`：还在 attach 状态下直接销毁，
     * 部分盒子上会崩在 native 层（且 `CrashArchive` 抓不到 Java 堆栈）。
     */
    fun destroy() {
        val v = view ?: return
        view = null
        runCatching { (v.parent as? ViewGroup)?.removeView(v) }
        runCatching { v.stopLoading() }
        runCatching { v.destroy() }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createWebView(
    context: android.content.Context,
    onProgress: (Int) -> Unit,
    onStarted: () -> Unit,
    onFinished: (WebView) -> Unit,
    onError: (String) -> Unit,
): WebView =
    WebView(context).apply {
        setBackgroundColor(AndroidColor.BLACK)
        // 不让 WebView 抢焦点：所有按键由 Compose 层统一决定是换台、开 HUD 还是转发给页面。
        // 一旦它拿到焦点，返回键会被它当成「页面后退」，用户按半天退不出去
        isFocusable = false
        isFocusableInTouchMode = false
        settings.apply {
            javaScriptEnabled = true
            // localStorage / sessionStorage：官网直播页靠它记住清晰度与线路选择，
            // 禁了它每次进来都从默认档起（`databaseEnabled` 已废弃，不需要单独开）
            domStorageEnabled = true
            // 站点自己的播放器多半是「用户点了才播」，这里放开限制：
            // 电视上没人会去点屏幕，不放开就永远是黑屏
            mediaPlaybackRequiresUserGesture = false
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(false)
            // 页面按 100% 宽度排版，再整体缩放到屏幕内 —— 网页模式要能看到整页
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            cacheMode = WebSettings.LOAD_DEFAULT
            // 官网直播页大量依赖 localStorage 记住清晰度/线路，禁了它每次进来都从默认档起
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }
        webChromeClient =
            object : WebChromeClient() {
                override fun onProgressChanged(
                    view: WebView?,
                    newProgress: Int,
                ) {
                    onProgress(newProgress)
                }
            }
        webViewClient =
            object : WebViewClient() {
                override fun onPageStarted(
                    view: WebView?,
                    url: String?,
                    favicon: android.graphics.Bitmap?,
                ) {
                    onStarted()
                }

                override fun onPageFinished(
                    view: WebView?,
                    url: String?,
                ) {
                    view?.let(onFinished)
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    // 只认主文档的失败：页面里的广告位 / 统计脚本挂掉不该弹错误面板
                    if (request?.isForMainFrame == true) {
                        onError(error?.description?.toString()?.takeIf { it.isNotBlank() } ?: "页面打不开")
                    }
                }

                /**
                 * API 21 / 22 只回调这个废弃版本（minSdk 是 21，这两档设备还在一线）。
                 *
                 * 老接口没有 `isForMainFrame`，只能拿 `failingUrl` 与当前地址比 ——
                 * 不比的话，页面里任何一个图片挂了都会弹「这个网页打不开」。
                 */
                @Deprecated("API < 23 的兼容分支")
                override fun onReceivedError(
                    view: WebView?,
                    errorCode: Int,
                    description: String?,
                    failingUrl: String?,
                ) {
                    if (failingUrl != null && failingUrl == view?.url) {
                        onError(description?.takeIf { it.isNotBlank() } ?: "页面打不开")
                    }
                }
            }
    }

private fun WebView.runScript(script: String) {
    runCatching { evaluateJavascript(script, null) }
}

/**
 * 切换显示模式的脚本。抽成函数是因为它在两处调用（页面加载完成后 / 用户切模式时），
 * 内联两次就得把同一段带引号的字符串写两遍，改一处漏一处是迟早的事。
 */
private fun modeScript(fullscreen: Boolean): String {
    val mode = if (fullscreen) "full" else "page"
    return "window.__lmSetMode && window.__lmSetMode('$mode')"
}

@Composable
private fun WebLoadingPill(
    progress: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .padding(top = 28.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xB3000000))
                .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Text(
            text = if (progress in 1..99) "正在打开网页直播 $progress%" else "正在打开网页直播…",
            style = TvText.current.hint,
            color = Color.White,
        )
    }
}

@Composable
private fun WebErrorPanel(
    message: String,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xF21A1A1A))
                .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = "这个网页打不开", style = TvText.current.title, color = Color.White)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = message, style = TvText.current.hint, color = Color(0xFFB0B0B0))
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FocusableCard(onClick = onRetry) {
                Text(text = "重试", style = TvText.current.label, color = MaterialTheme.colorScheme.onSurface)
            }
            FocusableCard(onClick = onBack) {
                Text(text = "回主页", style = TvText.current.label, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun PageModeHint(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .padding(20.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xB3000000))
                .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = "网页操控：←→ 选按钮 · OK 点击 · 返回退出",
            style = TvText.current.hint,
            color = Color.White,
        )
    }
}

@Composable
private fun WebHud(
    channel: Channel,
    favorite: Boolean,
    fullscreen: Boolean,
    pageMode: Boolean,
    firstButtonFocus: FocusRequester,
    onTogglePlay: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onTogglePageMode: () -> Unit,
    onReload: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000))))
                .padding(horizontal = 48.dp, vertical = 12.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = channel.name,
                    style = TvText.current.title,
                    color = Color.White,
                )
                Text(
                    text = if (fullscreen) "网页直播 · 全屏" else "网页直播 · 网页模式",
                    style = TvText.current.hint,
                    color = Color(0xFFB0B0B0),
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HudButton(
                    text = "播放 / 暂停",
                    focusRequester = firstButtonFocus,
                    onClick = onTogglePlay,
                )
                HudButton(
                    text = if (fullscreen) "切到网页模式" else "切到全屏",
                    onClick = onToggleFullscreen,
                )
                HudButton(
                    text = if (pageMode) "退出网页操控" else "网页操控",
                    onClick = onTogglePageMode,
                )
                HudButton(text = "重载页面", onClick = onReload)
                HudButton(
                    text = if (favorite) "取消收藏" else "收藏",
                    onClick = onToggleFavorite,
                )
            }
        }
    }
}

@Composable
private fun HudButton(
    text: String,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
) {
    FocusableCard(
        onClick = onClick,
        focusRequester = focusRequester,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(text = text, style = TvText.current.label, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * 注入脚本。与参考项目同一套思路，但收敛成一份通用实现（不为每个站点写一份）：
 *
 * 1. 找到页面里的 `<video>`（含被站点重建后的新元素）；
 * 2. 全屏模式把它提成 `position:fixed` 铺满，网页模式还原样式；
 * 3. 解除静音、音量拉满、`playsinline` —— 电视上这三条不设，画面会动但没声音；
 * 4. 1.2 秒轮询一次：站点换台 / 换清晰度会**重建 video 元素**，只 hook 一次的话
 *    第二次换台就黑屏了（参考项目里那段 1 秒轮询解决的就是这个问题）；
 * 5. 暴露 `__lmToggle` / `__lmNav` / `__lmOk` / `__lmFocusFirst` 给遥控器用。
 *
 * 用 `window.__lm` 做幂等标记：`onPageFinished` 可能因为站点的前端路由被多次触发，
 * 重复注入会让轮询器越叠越多。
 */
private val INJECT_SCRIPT =
    """
    (function () {
      if (window.__lm) { return; }
      window.__lm = { mode: 'full' };
      var style = document.createElement('style');
      style.textContent = 'html,body{overflow-x:hidden!important}::-webkit-scrollbar{width:0;height:0}';
      (document.head || document.documentElement).appendChild(style);

      function video() { return document.querySelector('video'); }

      function applyFull(v) {
        v.style.position = 'fixed';
        v.style.top = '0';
        v.style.left = '0';
        v.style.width = '100vw';
        v.style.height = '100vh';
        v.style.zIndex = '2147483647';
        v.style.objectFit = 'contain';
        v.style.background = '#000';
        v.style.transform = 'translateZ(0)';
      }

      function clearFull(v) {
        ['position', 'top', 'left', 'width', 'height', 'zIndex', 'objectFit', 'background', 'transform']
          .forEach(function (k) { v.style[k] = ''; });
      }

      function hook() {
        var v = video();
        if (!v) { return; }
        if (window.__lm.mode === 'full') { applyFull(v); } else { clearFull(v); }
        if (!v.__lmHooked) {
          v.__lmHooked = true;
          v.muted = false;
          v.volume = 1;
          v.setAttribute('playsinline', '');
          v.setAttribute('webkit-playsinline', '');
        }
        if (v.paused) {
          var p = v.play();
          if (p && p.catch) { p.catch(function () {}); }
        }
      }

      setInterval(hook, 1200);

      window.__lmSetMode = function (m) { window.__lm.mode = m; hook(); };
      window.__lmToggle = function () {
        var v = video();
        if (!v) { return; }
        if (v.paused) { v.play(); } else { v.pause(); }
      };

      function clickables() {
        var nodes = document.querySelectorAll('a,button,input,[tabindex],li,div[onclick]');
        var list = [];
        for (var i = 0; i < nodes.length; i++) {
          var r = nodes[i].getBoundingClientRect();
          if (r.width > 8 && r.height > 8 && r.bottom > 0 && r.top < window.innerHeight * 2) {
            list.push(nodes[i]);
          }
        }
        return list;
      }

      window.__lmFocusFirst = function () {
        var list = clickables();
        if (list.length) { list[0].focus(); }
      };

      window.__lmNav = function (delta) {
        var list = clickables();
        if (!list.length) { return; }
        var idx = list.indexOf(document.activeElement);
        idx = idx < 0 ? 0 : (idx + delta + list.length) % list.length;
        list[idx].focus();
        list[idx].scrollIntoView({ block: 'center' });
      };

      window.__lmOk = function () {
        var el = document.activeElement;
        if (el && el !== document.body && el !== document.documentElement) { el.click(); }
      };
    })();
    """.trimIndent()

/** HUD 自动收起时间：与播放页的 HUD 同一条尺度（答完「这是哪个台」就该让开） */
private const val WEB_HUD_AUTO_HIDE_MS = 4_000L
