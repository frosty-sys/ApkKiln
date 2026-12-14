package com.frostysys.ui.tv

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color as AndroidColor
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.frostysys.WebContainerActivity
import com.frostysys.ui.theme.AmberAccent
import com.frostysys.ui.theme.BodyFontFamily
import com.frostysys.ui.theme.CoralAccent
import com.frostysys.ui.theme.CyanPrimary
import com.frostysys.ui.theme.DisplayFontFamily
import com.frostysys.ui.theme.EmeraldSuccess
import com.frostysys.ui.theme.MonoFontFamily
import com.frostysys.ui.theme.VioletSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

// Dedicated pure-Foundation obsidian palette for Ultra Performance screens.
// Zero Material 3 Surface/Card/Button/Switch wrappers, zero elevation shadows, zero gradient shaders.
private val UltraBg = Color(0xFF070A12)
private val UltraPanel = Color(0xFF101522)
private val UltraPanelAlt = Color(0xFF171E30)
private val UltraBorder = Color(0xFF263046)
private val UltraText = Color(0xFFF4F6FB)
private val UltraTextMuted = Color(0xFF94A3B8)
private val UltraDarkText = Color(0xFF070A12)
private val UltraShape = RoundedCornerShape(10.dp)
private val UltraCardShape = RoundedCornerShape(12.dp)

@Composable
private fun UltraTextLabel(
    text: String,
    color: Color = UltraText,
    fontSize: Float = 13.5f,
    fontWeight: FontWeight = FontWeight.Medium,
    useDisplay: Boolean = false,
    useMono: Boolean = false,
    maxLines: Int = 1,
    modifier: Modifier = Modifier
) {
    BasicText(
        text = text,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            color = color,
            fontSize = fontSize.sp,
            fontWeight = fontWeight,
            fontFamily = when {
                useMono -> MonoFontFamily
                useDisplay -> DisplayFontFamily
                else -> BodyFontFamily
            }
        ),
        modifier = modifier
    )
}

@Composable
private fun UltraFlatIconBtn(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    accent: Color = CyanPrimary,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    testTag: String
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .ultraGpuFocusScale(focused, 1.04f)
            .size(40.dp)
            .clip(UltraShape)
            .background(
                when {
                    focused -> Color.White
                    active -> accent
                    else -> UltraPanelAlt
                }
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) accent else UltraBorder,
                shape = UltraShape
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (focused || active) UltraDarkText else UltraText,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun UltraFlatPillBtn(
    label: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    accent: Color = CyanPrimary,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    testTag: String
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
            .ultraGpuFocusScale(focused, 1.03f)
            .height(40.dp)
            .clip(UltraShape)
            .background(
                when {
                    focused -> Color.White
                    selected -> accent
                    else -> UltraPanelAlt
                }
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) accent else if (selected) accent else UltraBorder,
                shape = UltraShape
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (focused || selected) UltraDarkText else accent,
                modifier = Modifier.size(17.dp)
            )
        }
        UltraTextLabel(
            text = label,
            color = if (focused || selected) UltraDarkText else UltraText,
            fontSize = 13f,
            fontWeight = FontWeight.Bold,
            useDisplay = true
        )
    }
}

// =============================================================================
// 1. ULTRA PERFORMANCE BROWSER TAB (Zero M3 chrome, Full Features, Fast WebView)
// =============================================================================

private const val ULTRA_DESKTOP_UA =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
private const val ULTRA_MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 13; TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

private fun loadUltraBookmarks(prefs: SharedPreferences, profileKey: String): List<TvBrowserBookmark> {
    val raw = prefs.getString("bookmarks_$profileKey", null)
    if (raw.isNullOrBlank()) {
        return listOf(
            TvBrowserBookmark("Google", "https://www.google.com"),
            TvBrowserBookmark("YouTube", "https://www.youtube.com"),
            TvBrowserBookmark("Wikipedia", "https://www.wikipedia.org"),
            TvBrowserBookmark("Poki Games", "https://poki.com"),
            TvBrowserBookmark("Reddit", "https://www.reddit.com"),
            TvBrowserBookmark("GitHub", "https://github.com")
        )
    }
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            TvBrowserBookmark(
                title = obj.optString("title", "Site"),
                url = obj.optString("url", "https://www.google.com")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveUltraBookmarks(
    prefs: SharedPreferences,
    profileKey: String,
    bookmarks: List<TvBrowserBookmark>
) {
    val arr = JSONArray()
    bookmarks.forEach { b ->
        arr.put(
            JSONObject().apply {
                put("title", b.title)
                put("url", b.url)
            }
        )
    }
    prefs.edit().putString("bookmarks_$profileKey", arr.toString()).apply()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun UltraLiteBrowserTab(
    initialUrl: String,
    activeProfileId: String = "default",
    isolateProfileWebData: Boolean = false,
    isFullScreen: Boolean,
    onToggleFullScreen: (Boolean) -> Unit,
    launcherTopBarFocusRequester: FocusRequester,
    firstToolbarFocusRequester: FocusRequester,
    onExitToHomeTab: () -> Unit
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val controlPrefs = remember {
        context.getSharedPreferences(WebContainerActivity.PREFS_WEB_CONTROLS, Context.MODE_PRIVATE)
    }
    val bookmarkNamespace = if (isolateProfileWebData) "profile_$activeProfileId" else "shared_default"
    var bookmarks by remember(bookmarkNamespace) {
        mutableStateOf(loadUltraBookmarks(controlPrefs, bookmarkNamespace))
    }

    val startUrl = remember(initialUrl) {
        initialUrl.trim().ifBlank { "https://www.google.com" }
    }
    var urlInput by remember(startUrl) { mutableStateOf(startUrl) }
    var activeUrl by remember(startUrl) { mutableStateOf(startUrl) }
    var currentPageTitle by remember { mutableStateOf("RNA Browser") }
    var isLoading by remember { mutableStateOf(false) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Feature states matching standard RNA Browser
    var isPrivateMode by remember { mutableStateOf(false) }
    var isDesktopUa by remember { mutableStateOf(true) }
    var textZoomPercent by remember { mutableIntStateOf(100) }
    var isMouseMode by remember { mutableStateOf(false) }
    var showUrlModal by remember { mutableStateOf(false) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    // HTML5 Fullscreen custom video view
    var customVideoView by remember { mutableStateOf<View?>(null) }
    var customVideoCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // Virtual Mouse cursor state
    var canvasSize by remember { mutableStateOf(IntSize(1280, 720)) }
    var cursorX by remember { mutableFloatStateOf(0.5f) }
    var cursorY by remember { mutableFloatStateOf(0.45f) }
    val webCanvasFocusRequester = remember { FocusRequester() }

    val isCurrentBookmarked = remember(bookmarks, activeUrl) {
        bookmarks.any { it.url.equals(activeUrl, ignoreCase = true) }
    }

    fun resolveUrlOrSearch(raw: String): String {
        val cleaned = raw.trim()
        return when {
            cleaned.startsWith("http://", true) || cleaned.startsWith("https://", true) -> cleaned
            cleaned.contains('.') && !cleaned.contains(' ') -> "https://$cleaned"
            else -> "https://www.google.com/search?q=${Uri.encode(cleaned)}"
        }
    }

    fun navigateTo(raw: String) {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return
        val resolved = resolveUrlOrSearch(cleaned)
        urlInput = resolved
        activeUrl = resolved
        webViewRef?.loadUrl(resolved)
        keyboardController?.hide()
        com.frostysys.RnaTvInputMethodService.instance?.forceHideKeyboard()
    }

    fun dispatchMouseClickAtCursor() {
        val wv = webViewRef ?: return
        val px = (cursorX * canvasSize.width).coerceIn(1f, (canvasSize.width - 1).coerceAtLeast(1).toFloat())
        val py = (cursorY * canvasSize.height).coerceIn(1f, (canvasSize.height - 1).coerceAtLeast(1).toFloat())
        val now = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, px, py, 0)
        val up = MotionEvent.obtain(now, now + 35L, MotionEvent.ACTION_UP, px, py, 0)
        wv.dispatchTouchEvent(down)
        wv.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    DisposableEffect(Unit) {
        onDispose {
            val wv = webViewRef
            if (isPrivateMode) {
                TvBrowserHistoryStore.wipePrivateSessionData(wv)
            }
            runCatching { customVideoCallback?.onCustomViewHidden() }
            runCatching {
                wv?.stopLoading()
                wv?.destroy()
            }
            webViewRef = null
        }
    }

    BackHandler {
        when {
            customVideoView != null -> {
                runCatching { customVideoCallback?.onCustomViewHidden() }
                customVideoView = null
                customVideoCallback = null
            }
            showUrlModal -> showUrlModal = false
            showBookmarksDialog -> showBookmarksDialog = false
            showHistoryDialog -> showHistoryDialog = false
            isMouseMode -> {
                isMouseMode = false
                firstToolbarFocusRequester.safeRequestFocus()
            }
            webViewRef?.canGoBack() == true -> webViewRef?.goBack()
            isFullScreen -> onToggleFullScreen(false)
            else -> {
                if (isPrivateMode) {
                    TvBrowserHistoryStore.wipePrivateSessionData(webViewRef)
                }
                onExitToHomeTab()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(UltraBg)
            .testTag("ultra_lite_browser_root")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!isFullScreen && customVideoView == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isPrivateMode) Color(0xFF171127) else UltraPanel)
                        .border(1.dp, if (isPrivateMode) VioletSecondary.copy(alpha = 0.5f) else UltraBorder)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyDown) {
                                when (ev.nativeKeyEvent.keyCode) {
                                    KeyEvent.KEYCODE_DPAD_UP -> {
                                        runCatching { launcherTopBarFocusRequester.requestFocus() }.isSuccess
                                    }
                                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                                        if (isMouseMode) {
                                            webCanvasFocusRequester.safeRequestFocus()
                                            true
                                        } else false
                                    }
                                    else -> false
                                }
                            } else false
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UltraFlatIconBtn(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = { webViewRef?.takeIf { it.canGoBack() }?.goBack() },
                        modifier = Modifier.focusRequester(firstToolbarFocusRequester),
                        testTag = "ultra_browser_back"
                    )
                    UltraFlatIconBtn(
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Forward",
                        onClick = { webViewRef?.takeIf { it.canGoForward() }?.goForward() },
                        testTag = "ultra_browser_forward"
                    )
                    UltraFlatIconBtn(
                        icon = Icons.Default.Refresh,
                        contentDescription = "Reload",
                        onClick = { webViewRef?.reload() },
                        testTag = "ultra_browser_reload"
                    )
                    UltraFlatIconBtn(
                        icon = Icons.Default.Home,
                        contentDescription = "Home",
                        onClick = { navigateTo("https://www.google.com") },
                        testTag = "ultra_browser_home"
                    )

                    // Address / Search Pill -> Opens full D-Pad safe URL & Quick Sites Modal
                    var addrFocused by remember { mutableStateOf(false) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(UltraShape)
                            .background(if (addrFocused) Color.White else UltraBg)
                            .border(
                                width = if (addrFocused) 2.dp else 1.dp,
                                color = when {
                                    addrFocused -> CyanPrimary
                                    isPrivateMode -> VioletSecondary
                                    else -> UltraBorder
                                },
                                shape = UltraShape
                            )
                            .onFocusChanged { addrFocused = it.isFocused }
                            .clickable { showUrlModal = true }
                            .focusable()
                            .padding(horizontal = 12.dp)
                            .testTag("ultra_browser_url_input")
                    ) {
                        if (isPrivateMode) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(VioletSecondary)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                UltraTextLabel(
                                    text = "PRIVATE",
                                    color = Color.White,
                                    fontSize = 9.5f,
                                    fontWeight = FontWeight.Black,
                                    useDisplay = true
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = if (addrFocused) UltraDarkText else CyanPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        UltraTextLabel(
                            text = urlInput.ifBlank { "Search Google or type URL..." },
                            color = if (addrFocused) UltraDarkText else UltraText,
                            fontSize = 12.5f,
                            useMono = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Bookmark current page toggle
                    UltraFlatIconBtn(
                        icon = if (isCurrentBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "Bookmark Page",
                        accent = AmberAccent,
                        active = isCurrentBookmarked,
                        onClick = {
                            val updated = if (isCurrentBookmarked) {
                                bookmarks.filterNot { it.url.equals(activeUrl, ignoreCase = true) }
                            } else {
                                val title = currentPageTitle.ifBlank {
                                    Uri.parse(activeUrl).host ?: activeUrl
                                }.take(32)
                                bookmarks + TvBrowserBookmark(title = title, url = activeUrl)
                            }
                            bookmarks = updated
                            saveUltraBookmarks(controlPrefs, bookmarkNamespace, updated)
                            Toast.makeText(
                                context,
                                if (isCurrentBookmarked) "Removed bookmark" else "Bookmarked",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        testTag = "ultra_browser_star_bookmark"
                    )

                    // Bookmarks List Modal
                    UltraFlatIconBtn(
                        icon = Icons.Default.Bookmarks,
                        contentDescription = "Bookmarks",
                        accent = AmberAccent,
                        onClick = { showBookmarksDialog = true },
                        testTag = "ultra_browser_bookmarks"
                    )

                    // History Manager
                    UltraFlatIconBtn(
                        icon = Icons.Default.History,
                        contentDescription = "History",
                        accent = CyanPrimary,
                        onClick = { showHistoryDialog = true },
                        testTag = "ultra_browser_history"
                    )

                    // Private / Incognito Mode
                    UltraFlatIconBtn(
                        icon = Icons.Default.VisibilityOff,
                        contentDescription = "Private Mode",
                        accent = VioletSecondary,
                        active = isPrivateMode,
                        onClick = {
                            val next = !isPrivateMode
                            isPrivateMode = next
                            TvBrowserHistoryStore.applyPrivateModeToWebView(webViewRef, next)
                            if (!next) {
                                TvBrowserHistoryStore.wipePrivateSessionData(webViewRef)
                            }
                            Toast.makeText(
                                context,
                                if (next) "Private Mode ON" else "Private session cleared",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        testTag = "ultra_browser_private"
                    )

                    // Desktop / Mobile UA Toggle
                    UltraFlatIconBtn(
                        icon = if (isDesktopUa) Icons.Default.DesktopWindows else Icons.Default.Smartphone,
                        contentDescription = if (isDesktopUa) "Desktop Mode" else "Mobile Mode",
                        accent = EmeraldSuccess,
                        active = isDesktopUa,
                        onClick = {
                            val nextDesktop = !isDesktopUa
                            isDesktopUa = nextDesktop
                            webViewRef?.let { wv ->
                                wv.settings.userAgentString = if (nextDesktop) ULTRA_DESKTOP_UA else ULTRA_MOBILE_UA
                                wv.reload()
                            }
                            Toast.makeText(
                                context,
                                if (nextDesktop) "Desktop site" else "Mobile site",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        testTag = "ultra_browser_ua_toggle"
                    )

                    // Virtual Mouse Pointer Mode
                    UltraFlatIconBtn(
                        icon = Icons.Default.Mouse,
                        contentDescription = "Virtual Mouse",
                        accent = CyanPrimary,
                        active = isMouseMode,
                        onClick = {
                            val next = !isMouseMode
                            isMouseMode = next
                            if (next) {
                                webCanvasFocusRequester.safeRequestFocus()
                            }
                            Toast.makeText(
                                context,
                                if (next) "Mouse Mode ON (Back to exit)" else "D-Pad Mode",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        testTag = "ultra_browser_mouse_mode"
                    )

                    // Zoom Out / Zoom In
                    UltraFlatIconBtn(
                        icon = Icons.Default.ZoomOut,
                        contentDescription = "Zoom Out",
                        onClick = {
                            textZoomPercent = (textZoomPercent - 15).coerceIn(70, 175)
                            webViewRef?.settings?.textZoom = textZoomPercent
                        },
                        testTag = "ultra_browser_zoom_out"
                    )
                    UltraFlatIconBtn(
                        icon = Icons.Default.ZoomIn,
                        contentDescription = "Zoom In",
                        onClick = {
                            textZoomPercent = (textZoomPercent + 15).coerceIn(70, 175)
                            webViewRef?.settings?.textZoom = textZoomPercent
                        },
                        testTag = "ultra_browser_zoom_in"
                    )

                    UltraFlatIconBtn(
                        icon = Icons.Default.Fullscreen,
                        contentDescription = "Fullscreen",
                        onClick = { onToggleFullScreen(true) },
                        testTag = "ultra_browser_fullscreen"
                    )
                    UltraFlatIconBtn(
                        icon = Icons.Default.Close,
                        contentDescription = "Exit Browser",
                        accent = CoralAccent,
                        onClick = {
                            if (isPrivateMode) {
                                TvBrowserHistoryStore.wipePrivateSessionData(webViewRef)
                            }
                            onExitToHomeTab()
                        },
                        testTag = "ultra_browser_exit"
                    )
                }
            }

            if (isLoading && customVideoView == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(UltraBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((loadProgress.coerceIn(8, 100) / 100f))
                            .background(if (isPrivateMode) VioletSecondary else CyanPrimary)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { canvasSize = it }
                    .focusRequester(webCanvasFocusRequester)
                    .then(
                        if (isMouseMode) {
                            Modifier
                                .focusable()
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                    val step = 0.032f
                                    when (ev.nativeKeyEvent.keyCode) {
                                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                                            cursorX = (cursorX - step).coerceIn(0.01f, 0.99f)
                                            true
                                        }
                                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                            cursorX = (cursorX + step).coerceIn(0.01f, 0.99f)
                                            true
                                        }
                                        KeyEvent.KEYCODE_DPAD_UP -> {
                                            if (cursorY <= 0.04f) {
                                                val wv = webViewRef
                                                if (wv != null && wv.scrollY > 0) {
                                                    wv.scrollBy(0, -140)
                                                } else {
                                                    isMouseMode = false
                                                    firstToolbarFocusRequester.safeRequestFocus()
                                                }
                                            } else {
                                                cursorY = (cursorY - step).coerceIn(0.01f, 0.99f)
                                            }
                                            true
                                        }
                                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                                            if (cursorY >= 0.95f) {
                                                webViewRef?.scrollBy(0, 140)
                                            } else {
                                                cursorY = (cursorY + step).coerceIn(0.01f, 0.99f)
                                            }
                                            true
                                        }
                                        KeyEvent.KEYCODE_DPAD_CENTER,
                                        KeyEvent.KEYCODE_ENTER,
                                        KeyEvent.KEYCODE_BUTTON_A -> {
                                            dispatchMouseClickAtCursor()
                                            true
                                        }
                                        KeyEvent.KEYCODE_BACK -> {
                                            isMouseMode = false
                                            firstToolbarFocusRequester.safeRequestFocus()
                                            true
                                        }
                                        else -> false
                                    }
                                }
                        } else Modifier
                    )
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setBackgroundColor(AndroidColor.parseColor("#070A12"))
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                builtInZoomControls = false
                                displayZoomControls = false
                                setSupportMultipleWindows(false)
                                cacheMode = WebSettings.LOAD_DEFAULT
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                mediaPlaybackRequiresUserGesture = false
                                userAgentString = ULTRA_DESKTOP_UA
                                textZoom = textZoomPercent
                            }
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                                runCatching {
                                    val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
                                    val req = DownloadManager.Request(Uri.parse(url)).apply {
                                        setMimeType(mimetype)
                                        addRequestHeader("User-Agent", userAgent)
                                        setTitle(fileName)
                                        setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                                    }
                                    val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                                    dm?.enqueue(req)
                                    Toast.makeText(ctx, "Downloading $fileName", Toast.LENGTH_SHORT).show()
                                }.onFailure {
                                    Toast.makeText(ctx, "Download failed", Toast.LENGTH_SHORT).show()
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val u = request?.url?.toString().orEmpty()
                                    if (u.startsWith("http://") || u.startsWith("https://")) {
                                        return false
                                    }
                                    return true
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                    isLoading = true
                                    loadProgress = 12
                                    if (!url.isNullOrBlank()) {
                                        urlInput = url
                                        activeUrl = url
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                    loadProgress = 100
                                    if (!url.isNullOrBlank()) {
                                        urlInput = url
                                        activeUrl = url
                                        val pageTitle = view?.title?.trim().orEmpty().ifBlank { url }
                                        currentPageTitle = pageTitle
                                        if (!isPrivateMode) {
                                            TvBrowserHistoryStore.recordVisit(
                                                context = ctx,
                                                profileId = bookmarkNamespace,
                                                url = url,
                                                title = pageTitle
                                            )
                                        }
                                    }
                                }
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                }

                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                    if (!title.isNullOrBlank()) {
                                        currentPageTitle = title
                                    }
                                }

                                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                    customVideoView = view
                                    customVideoCallback = callback
                                }

                                override fun onHideCustomView() {
                                    customVideoView = null
                                    customVideoCallback = null
                                }
                            }
                            loadUrl(activeUrl)
                            webViewRef = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Flat Virtual Mouse Cursor Overlay
                if (isMouseMode && customVideoView == null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = cursorX * size.width
                        val cy = cursorY * size.height
                        val arrow = Path().apply {
                            moveTo(cx, cy)
                            lineTo(cx, cy + 24f)
                            lineTo(cx + 6.5f, cy + 18.5f)
                            lineTo(cx + 12f, cy + 27f)
                            lineTo(cx + 15.5f, cy + 25f)
                            lineTo(cx + 10.5f, cy + 16.5f)
                            lineTo(cx + 18f, cy + 16.5f)
                            close()
                        }
                        drawPath(arrow, color = CyanPrimary)
                        drawPath(arrow, color = Color.White, style = Stroke(width = 2.2f))
                        drawCircle(color = Color.White, radius = 2.5f, center = Offset(cx, cy))
                    }
                }

                if (isFullScreen && customVideoView == null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        UltraFlatIconBtn(
                            icon = Icons.Default.FullscreenExit,
                            contentDescription = "Exit Fullscreen",
                            onClick = { onToggleFullScreen(false) },
                            testTag = "ultra_browser_exit_fullscreen"
                        )
                    }
                }
            }
        }

        // Fullscreen HTML5 Video Container
        val videoView = customVideoView
        if (videoView != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            (videoView.parent as? ViewGroup)?.removeView(videoView)
                            addView(
                                videoView,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    // Flat URL & Quick Sites Input Modal (100% D-Pad / System IME / RNA Keyboard Safe)
    if (showUrlModal) {
        var typed by remember(activeUrl) { mutableStateOf(activeUrl) }
        val rnaDefaultIme = isRnaKeyboardDefaultIme(context)
        var showUltraRnaKb by remember { mutableStateOf(rnaDefaultIme) }
        val fieldFocus = remember { FocusRequester() }
        val goBtnFocus = remember { FocusRequester() }
        val firstChipFocus = remember { FocusRequester() }
        val firstQuickFocus = remember { FocusRequester() }

        Dialog(
            onDismissRequest = {
                showUltraRnaKb = false
                com.frostysys.RnaTvInputMethodService.instance?.forceHideKeyboard()
                showUrlModal = false
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            EnableSystemKeyboardInDialog()
            val dialogView = LocalView.current
            val dialogKb = LocalSoftwareKeyboardController.current
            val dialogFocusManager = LocalFocusManager.current

            fun submitAndClose() {
                dialogKb?.hide()
                com.frostysys.RnaTvInputMethodService.instance?.forceHideKeyboard()
                showUltraRnaKb = false
                navigateTo(typed)
                showUrlModal = false
            }

            fun cancelAndClose() {
                dialogKb?.hide()
                com.frostysys.RnaTvInputMethodService.instance?.forceHideKeyboard()
                showUltraRnaKb = false
                showUrlModal = false
            }

            LaunchedEffect(showUrlModal, rnaDefaultIme) {
                if (showUrlModal && !rnaDefaultIme) {
                    delay(80L)
                    openDeviceDefaultKeyboard(
                        context = context,
                        view = dialogView,
                        focusRequester = fieldFocus,
                        keyboardController = dialogKb
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC05070D))
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 24.dp, start = 36.dp, end = 36.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(UltraPanel)
                        .border(1.5.dp, CyanPrimary, RoundedCornerShape(16.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UltraTextLabel(
                            text = "URL or Search",
                            color = UltraText,
                            fontSize = 15f,
                            fontWeight = FontWeight.Bold,
                            useDisplay = true
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("https://", "www.", ".com", ".org", "Clear").forEachIndexed { idx, token ->
                                UltraFlatPillBtn(
                                    label = token,
                                    onClick = { if (token == "Clear") typed = "" else typed += token },
                                    modifier = if (idx == 0) Modifier.focusRequester(firstChipFocus) else Modifier,
                                    testTag = "ultra_url_chip_$idx"
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        var inputFocused by remember { mutableStateOf(false) }
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(UltraShape)
                                .background(UltraBg)
                                .border(
                                    width = if (inputFocused) 2.dp else 1.dp,
                                    color = if (inputFocused) CyanPrimary else UltraBorder,
                                    shape = UltraShape
                                )
                                .padding(horizontal = 14.dp)
                        ) {
                            BasicTextField(
                                value = typed,
                                onValueChange = { typed = it },
                                readOnly = rnaDefaultIme,
                                singleLine = true,
                                cursorBrush = SolidColor(CyanPrimary),
                                textStyle = TextStyle(
                                    color = UltraText,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 14.sp
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = { submitAndClose() },
                                    onSearch = { submitAndClose() },
                                    onDone = { submitAndClose() },
                                    onSend = { submitAndClose() }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(fieldFocus)
                                    .onFocusChanged { inputFocused = it.isFocused }
                                    .tvKeyboardFieldTrigger(
                                        context = context,
                                        view = dialogView,
                                        focusRequester = fieldFocus,
                                        keyboardController = dialogKb,
                                        onOpenRnaKeyboard = { showUltraRnaKb = true },
                                        onSubmit = { submitAndClose() },
                                        onEscapeUp = { firstChipFocus.safeRequestFocus() },
                                        onEscapeDown = { firstQuickFocus.safeRequestFocus() },
                                        onEscapeRight = { goBtnFocus.safeRequestFocus() },
                                        onBackDismiss = { cancelAndClose() },
                                        isReadOnly = rnaDefaultIme,
                                        focusManager = dialogFocusManager
                                    )
                                    .testTag("ultra_url_modal_field")
                            )
                        }
                        UltraFlatPillBtn(
                            label = "Go",
                            accent = CyanPrimary,
                            selected = true,
                            onClick = { submitAndClose() },
                            modifier = Modifier.focusRequester(goBtnFocus),
                            testTag = "ultra_url_modal_go"
                        )
                    }

                    val quickSites = remember {
                        listOf(
                            "Google" to "https://www.google.com",
                            "YouTube" to "https://www.youtube.com",
                            "DuckDuckGo" to "https://duckduckgo.com",
                            "Wikipedia" to "https://www.wikipedia.org",
                            "Reddit" to "https://www.reddit.com",
                            "Twitch" to "https://www.twitch.tv",
                            "GitHub" to "https://github.com",
                            "Poki" to "https://poki.com"
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(quickSites) { idx, (label, siteUrl) ->
                            UltraFlatPillBtn(
                                label = label,
                                onClick = {
                                    dialogKb?.hide()
                                    com.frostysys.RnaTvInputMethodService.instance?.forceHideKeyboard()
                                    showUltraRnaKb = false
                                    navigateTo(siteUrl)
                                    showUrlModal = false
                                },
                                modifier = if (idx == 0) Modifier.focusRequester(firstQuickFocus) else Modifier,
                                testTag = "ultra_quick_site_$idx"
                            )
                        }
                    }
                }

                if (rnaDefaultIme) {
                    RnaTvKeyboardOverlay(
                        visible = showUltraRnaKb,
                        currentText = typed,
                        fieldHint = "Search Google or type URL...",
                        showTextPreviewBar = true,
                        onTextChange = { typed = it },
                        onCommitChar = { typed += it },
                        onBackspace = { if (typed.isNotEmpty()) typed = typed.dropLast(1) },
                        onSearchOrSubmit = { submitAndClose() },
                        onDismiss = {
                            showUltraRnaKb = false
                            goBtnFocus.safeRequestFocus()
                        }
                    )
                }
            }
        }
    }

    // Flat Bookmarks Manager Modal
    if (showBookmarksDialog) {
        Dialog(
            onDismissRequest = { showBookmarksDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC05070D)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .fillMaxHeight(0.75f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(UltraPanel)
                        .border(1.5.dp, AmberAccent.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bookmarks,
                                contentDescription = null,
                                tint = AmberAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            UltraTextLabel(
                                text = "Bookmarks",
                                color = UltraText,
                                fontSize = 18f,
                                fontWeight = FontWeight.Bold,
                                useDisplay = true
                            )
                        }
                        UltraFlatIconBtn(
                            icon = Icons.Default.Close,
                            contentDescription = "Close Bookmarks",
                            onClick = { showBookmarksDialog = false },
                            testTag = "ultra_bookmarks_close"
                        )
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(bookmarks) { idx, bm ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                var itemFocused by remember { mutableStateOf(false) }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(UltraShape)
                                        .background(if (itemFocused) Color.White else UltraPanelAlt)
                                        .border(
                                            width = if (itemFocused) 2.dp else 1.dp,
                                            color = if (itemFocused) AmberAccent else UltraBorder,
                                            shape = UltraShape
                                        )
                                        .onFocusChanged { itemFocused = it.isFocused }
                                        .clickable {
                                            navigateTo(bm.url)
                                            showBookmarksDialog = false
                                        }
                                        .focusable()
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("ultra_bookmark_item_$idx")
                                ) {
                                    UltraTextLabel(
                                        text = bm.title,
                                        color = if (itemFocused) UltraDarkText else UltraText,
                                        fontSize = 14f,
                                        fontWeight = FontWeight.Bold,
                                        useDisplay = true
                                    )
                                    UltraTextLabel(
                                        text = bm.url,
                                        color = if (itemFocused) Color(0xFF334155) else UltraTextMuted,
                                        fontSize = 11.5f,
                                        useMono = true
                                    )
                                }
                                UltraFlatIconBtn(
                                    icon = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete Bookmark",
                                    accent = CoralAccent,
                                    onClick = {
                                        val updated = bookmarks.filterNot { it.url == bm.url }
                                        bookmarks = updated
                                        saveUltraBookmarks(controlPrefs, bookmarkNamespace, updated)
                                    },
                                    testTag = "ultra_bookmark_del_$idx"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Shared History Manager Dialog
    if (showHistoryDialog) {
        TvBrowserHistoryDialog(
            profileId = bookmarkNamespace,
            onOpenUrl = { urlToOpen ->
                navigateTo(urlToOpen)
                showHistoryDialog = false
            },
            onDismiss = { showHistoryDialog = false }
        )
    }
}

// =============================================================================
// 2. ULTRA PERFORMANCE RNA AI SCREEN (Pure Foundation, Zero M3 Expressive)
// =============================================================================

@Composable
internal fun UltraLiteRnaAiScreen(
    prefs: SharedPreferences,
    allApps: List<UnifiedLauncherApp>,
    initialTab: Int = 0,
    onLaunchAppByPackageOrName: (String) -> Unit,
    onOpenUrlInRnaBrowser: (String) -> Unit,
    onLaunchLiveVoiceAssistant: () -> Unit,
    onStartAutonomousAgentWithGoal: (String) -> Unit,
    onExitApp: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    var customSettings by remember { mutableStateOf(loadRnaAiSettings(prefs)) }
    var savedSessions by remember { mutableStateOf(loadRnaAiChatSessions(prefs)) }
    val historySyncVersion by RnaAiHistorySync.version.collectAsState()
    LaunchedEffect(historySyncVersion) {
        if (historySyncVersion > 0L) {
            savedSessions = loadRnaAiChatSessions(prefs)
        }
    }
    var activeSessionId by remember {
        mutableStateOf(savedSessions.firstOrNull()?.id ?: "chat_${System.currentTimeMillis()}")
    }
    var isIncognito by remember { mutableStateOf(false) }
    var incognitoMessages by remember { mutableStateOf<List<RnaAiChatMessage>>(emptyList()) }
    var activeSection by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var inputText by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }
    var showHistoryPanel by remember { mutableStateOf(false) }
    var showFallbackManagerDialog by remember { mutableStateOf(false) }

    val routerConfigVersion by RnaFreeAiRouter.configVersion.collectAsState()
    val liveModelBadge by RnaFreeAiRouter.activeProviderAndModelBadge.collectAsState()
    val activeModelBadge = remember(routerConfigVersion, liveModelBadge) {
        liveModelBadge.ifBlank { RnaFreeAiRouter.getActiveCompactModelBadge(context) }
    }

    val activeMessages = remember(isIncognito, incognitoMessages, savedSessions, activeSessionId) {
        if (isIncognito) incognitoMessages
        else savedSessions.firstOrNull { it.id == activeSessionId }?.messages.orEmpty()
    }
    val listState = rememberLazyListState()
    val inputFocus = remember { FocusRequester() }
    val historyFirstFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        RnaGoogleSttController.preWarm(context)
        RnaTtsController.preWarm(context)
        RnaFreeAiRouter.preWarmProviderCatalogs(context)
    }

    LaunchedEffect(activeMessages.size) {
        if (activeMessages.isNotEmpty()) {
            runCatching { listState.scrollToItem(activeMessages.lastIndex) }
        }
    }

    fun appendMessage(msg: RnaAiChatMessage) {
        if (isIncognito) {
            incognitoMessages = incognitoMessages + msg
            return
        }
        val now = System.currentTimeMillis()
        val idx = savedSessions.indexOfFirst { it.id == activeSessionId }
        val updated = if (idx >= 0) {
            val cur = savedSessions[idx]
            val title = if (cur.title == "New Chat" && msg.role == "user") msg.text.take(30) else cur.title
            savedSessions.toMutableList().apply {
                removeAt(idx)
                add(0, cur.copy(title = title, updatedAt = now, messages = cur.messages + msg, lastModelUsed = msg.modelUsedBadge ?: cur.lastModelUsed))
            }
        } else {
            val title = if (msg.role == "user") msg.text.take(30).ifBlank { "Chat" } else "Chat"
            listOf(RnaAiChatSession(activeSessionId, title, now, listOf(msg), msg.modelUsedBadge)) + savedSessions
        }
        savedSessions = updated
        saveRnaAiChatSessions(prefs, updated)
    }

    fun sendQuery(raw: String) {
        val q = raw.trim()
        if (q.isEmpty() || isThinking) return
        inputText = ""
        activeSection = 0
        keyboardController?.hide()
        val userMsg = RnaAiChatMessage(id = "u_${System.currentTimeMillis()}", role = "user", text = q)
        val snapshot = activeMessages + userMsg
        appendMessage(userMsg)
        isThinking = true
        scope.launch {
            val res = generateRnaAiChatResponse(context, snapshot, allApps, customSettings)
            isThinking = false
            appendMessage(
                RnaAiChatMessage(
                    id = "a_${System.currentTimeMillis()}",
                    role = "ai",
                    text = res.replyText,
                    actionSummary = res.toolsSummary,
                    modelUsedBadge = res.modelUsedBadge
                )
            )
            if (!res.openBrowserUrl.isNullOrBlank()) {
                onOpenUrlInRnaBrowser(res.openBrowserUrl)
            } else if (!res.openAppTarget.isNullOrBlank()) {
                onLaunchAppByPackageOrName(res.openAppTarget)
            } else if (!res.agentGoal.isNullOrBlank()) {
                onStartAutonomousAgentWithGoal(res.agentGoal)
            }
        }
    }

    BackHandler {
        when {
            showFallbackManagerDialog -> showFallbackManagerDialog = false
            showHistoryPanel -> showHistoryPanel = false
            activeSection != 0 -> activeSection = 0
            else -> onExitApp()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(UltraBg)
            .testTag("ultra_lite_rna_ai_root")
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Left Flat Rail
            Column(
                modifier = Modifier
                    .width(240.dp)
                    .fillMaxHeight()
                    .background(UltraPanel)
                    .border(1.dp, UltraBorder)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UltraTextLabel("RNA AI", color = CyanPrimary, fontSize = 18f, fontWeight = FontWeight.Bold, useDisplay = true)
                    UltraFlatIconBtn(
                        icon = Icons.Default.Close,
                        contentDescription = "Exit AI",
                        accent = CoralAccent,
                        onClick = onExitApp,
                        testTag = "ultra_ai_exit_btn"
                    )
                }

                UltraFlatPillBtn(
                    label = "New Chat",
                    icon = Icons.Default.Add,
                    accent = EmeraldSuccess,
                    onClick = {
                        isIncognito = false
                        activeSessionId = "chat_${System.currentTimeMillis()}"
                        activeSection = 0
                        inputFocus.safeRequestFocus()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ultra_ai_new_chat_btn"
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    UltraFlatPillBtn(
                        label = "Chat",
                        selected = activeSection == 0,
                        onClick = { activeSection = 0 },
                        modifier = Modifier.weight(1f),
                        testTag = "ultra_ai_tab_chat"
                    )
                    UltraFlatPillBtn(
                        label = "Explore",
                        selected = activeSection == 1,
                        onClick = { activeSection = 1 },
                        modifier = Modifier.weight(1f),
                        testTag = "ultra_ai_tab_explore"
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    UltraFlatPillBtn(
                        label = "Voice",
                        icon = Icons.Default.Mic,
                        accent = VioletSecondary,
                        onClick = onLaunchLiveVoiceAssistant,
                        modifier = Modifier.weight(1f),
                        testTag = "ultra_ai_live_voice"
                    )
                    UltraFlatPillBtn(
                        label = "Settings",
                        icon = Icons.Default.Settings,
                        selected = activeSection == 2,
                        onClick = { activeSection = 2 },
                        modifier = Modifier.weight(1f),
                        testTag = "ultra_ai_tab_settings"
                    )
                }

                UltraFlatPillBtn(
                    label = "History",
                    icon = Icons.Default.History,
                    accent = CyanPrimary,
                    selected = showHistoryPanel,
                    onClick = { showHistoryPanel = !showHistoryPanel },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ultra_ai_history_btn"
                )

                UltraFlatPillBtn(
                    label = if (isIncognito) "Private: ON" else "Private Chat",
                    icon = Icons.Default.VisibilityOff,
                    accent = AmberAccent,
                    selected = isIncognito,
                    onClick = {
                        isIncognito = !isIncognito
                        if (isIncognito) incognitoMessages = emptyList()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ultra_ai_incognito_btn"
                )

                Spacer(modifier = Modifier.weight(1f))
            }

            // Right Stage
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UltraTextLabel(
                        text = when (activeSection) {
                            1 -> "Explore"
                            2 -> "AI Settings"
                            else -> if (isIncognito) "Private Chat" else "Conversation"
                        },
                        fontSize = 20f,
                        fontWeight = FontWeight.Bold,
                        useDisplay = true
                    )
                    UltraFlatPillBtn(
                        label = activeModelBadge,
                        icon = Icons.Default.AutoAwesome,
                        accent = CyanPrimary,
                        onClick = { showFallbackManagerDialog = true },
                        testTag = "ultra_ai_model_badge_btn"
                    )
                }

                when (activeSection) {
                    0 -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(top = 4.dp, bottom = 4.dp, end = 64.dp)
                            ) {
                                if (activeMessages.isEmpty()) {
                                    item {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(UltraCardShape)
                                                .background(UltraPanel)
                                                .border(1.dp, UltraBorder, UltraCardShape)
                                                .padding(20.dp)
                                        ) {
                                            UltraTextLabel(
                                                text = "Ask anything, open apps, or control your TV.",
                                                color = UltraTextMuted,
                                                fontSize = 15f,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                } else {
                                    items(activeMessages, key = { it.id }) { msg ->
                                        val isUser = msg.role == "user"
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(UltraCardShape)
                                                .background(if (isUser) UltraPanelAlt else UltraPanel)
                                                .border(
                                                    1.dp,
                                                    if (isUser) CyanPrimary.copy(alpha = 0.45f) else UltraBorder,
                                                    UltraCardShape
                                                )
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                UltraTextLabel(
                                                    text = if (isUser) "YOU" else (msg.modelUsedBadge ?: activeModelBadge),
                                                    color = if (isUser) CyanPrimary else EmeraldSuccess,
                                                    fontSize = 11f,
                                                    fontWeight = FontWeight.Bold,
                                                    useMono = true
                                                )
                                                if (!isUser) {
                                                    UltraFlatIconBtn(
                                                        icon = Icons.Default.VolumeUp,
                                                        contentDescription = "Read aloud",
                                                        onClick = { RnaTtsController.speak(context, msg.text) },
                                                        testTag = "ultra_ai_speak_${msg.id}"
                                                    )
                                                }
                                            }
                                            if (isUser) {
                                                UltraTextLabel(
                                                    text = msg.text,
                                                    color = UltraText,
                                                    fontSize = 14.5f,
                                                    maxLines = 200
                                                )
                                            } else {
                                                RnaMarkdownBlockView(
                                                    markdown = msg.text,
                                                    textColor = UltraText,
                                                    headingColor = Color.White,
                                                    accentColor = CyanPrimary,
                                                    fontSize = 14.5.sp,
                                                    lineHeight = 21.sp,
                                                    blockSpacing = 6.dp
                                                )
                                            }
                                        }
                                    }
                                }
                                if (isThinking) {
                                    item {
                                        UltraTextLabel("Thinking...", color = CyanPrimary, fontSize = 13.5f, useMono = true)
                                    }
                                }
                            }

                            TvRightSideScrollArrows(
                                listState = listState,
                                accentColor = CyanPrimary,
                                upTestTag = "ultra_ai_scroll_up_btn",
                                downTestTag = "ultra_ai_scroll_down_btn",
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 4.dp)
                            )
                        }

                        // Flat Prompt Input Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            var boxFocused by remember { mutableStateOf(false) }
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(UltraCardShape)
                                    .background(UltraPanel)
                                    .border(
                                        width = if (boxFocused) 2.dp else 1.dp,
                                        color = if (boxFocused) CyanPrimary else UltraBorder,
                                        shape = UltraCardShape
                                    )
                                    .padding(horizontal = 14.dp)
                            ) {
                                if (inputText.isEmpty()) {
                                    UltraTextLabel("Type a message...", color = UltraTextMuted, fontSize = 14f)
                                }
                                BasicTextField(
                                    value = inputText,
                                    onValueChange = { inputText = it },
                                    singleLine = true,
                                    cursorBrush = SolidColor(CyanPrimary),
                                    textStyle = TextStyle(color = UltraText, fontFamily = BodyFontFamily, fontSize = 14.sp),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(onSend = { sendQuery(inputText) }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(inputFocus)
                                        .onFocusChanged { boxFocused = it.isFocused }
                                        .testTag("ultra_ai_input")
                                )
                            }
                            UltraFlatPillBtn(
                                label = "Send",
                                icon = Icons.AutoMirrored.Filled.Send,
                                accent = CyanPrimary,
                                selected = true,
                                onClick = { sendQuery(inputText) },
                                testTag = "ultra_ai_send_btn"
                            )
                        }
                    }

                    1 -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(EXPLORE_PROMPTS) { item ->
                                var cardFocused by remember { mutableStateOf(false) }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .ultraGpuFocusScale(cardFocused, 1.015f)
                                        .clip(UltraCardShape)
                                        .background(if (cardFocused) Color.White else UltraPanel)
                                        .border(1.dp, if (cardFocused) CyanPrimary else UltraBorder, UltraCardShape)
                                        .onFocusChanged { cardFocused = it.isFocused }
                                        .clickable { sendQuery(item.prompt) }
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    UltraTextLabel(
                                        text = item.category,
                                        color = if (cardFocused) UltraDarkText else CyanPrimary,
                                        fontSize = 10.5f,
                                        fontWeight = FontWeight.Bold,
                                        useMono = true
                                    )
                                    UltraTextLabel(
                                        text = item.title,
                                        color = if (cardFocused) UltraDarkText else UltraText,
                                        fontSize = 15f,
                                        fontWeight = FontWeight.Bold,
                                        useDisplay = true
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                UltraFlatPillBtn(
                                    label = "Manage Providers & Models ($activeModelBadge)",
                                    icon = Icons.Default.Tune,
                                    accent = CyanPrimary,
                                    onClick = { showFallbackManagerDialog = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "ultra_ai_manage_models_btn"
                                )
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Balanced", "Concise", "Detailed", "Friendly").forEach { tone ->
                                        UltraFlatPillBtn(
                                            label = tone,
                                            selected = customSettings.chatbotTone.equals(tone, true),
                                            onClick = {
                                                val updated = customSettings.copy(chatbotTone = tone)
                                                customSettings = updated
                                                saveRnaAiSettings(prefs, updated)
                                            },
                                            testTag = "ultra_ai_tone_$tone"
                                        )
                                    }
                                }
                            }
                            item {
                                UltraFlatPillBtn(
                                    label = if (customSettings.agentAutoScreenshot) "Agent Auto-Vision: ON" else "Agent Auto-Vision: OFF",
                                    icon = Icons.Default.AutoAwesome,
                                    selected = customSettings.agentAutoScreenshot,
                                    onClick = {
                                        val updated = customSettings.copy(agentAutoScreenshot = !customSettings.agentAutoScreenshot)
                                        customSettings = updated
                                        saveRnaAiSettings(prefs, updated)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "ultra_ai_vision_toggle"
                                )
                            }
                            item {
                                val nextYtBehavior = when (customSettings.youtubeLinkBehavior) {
                                    YT_BEHAVIOR_YOUTUBE_APP -> YT_BEHAVIOR_BROWSER_ONLY
                                    YT_BEHAVIOR_BROWSER_ONLY -> YT_BEHAVIOR_ASK_DIALOG
                                    else -> YT_BEHAVIOR_YOUTUBE_APP
                                }
                                val ytLabel = when (customSettings.youtubeLinkBehavior) {
                                    YT_BEHAVIOR_YOUTUBE_APP -> "YouTube Links: YouTube App"
                                    YT_BEHAVIOR_BROWSER_ONLY -> "YouTube Links: RNA Browser"
                                    else -> "YouTube Links: Ask Every Time"
                                }
                                UltraFlatPillBtn(
                                    label = ytLabel,
                                    icon = Icons.Default.PlayArrow,
                                    selected = true,
                                    onClick = {
                                        val updated = customSettings.copy(youtubeLinkBehavior = nextYtBehavior)
                                        customSettings = updated
                                        saveRnaAiSettings(prefs, updated)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "ultra_ai_yt_behavior_toggle"
                                )
                            }
                        }
                    }
                }
            }

            // Right-Side History Panel
            if (showHistoryPanel) {
                LaunchedEffect(Unit) {
                    historyFirstFocus.safeRequestFocus()
                }
                Column(
                    modifier = Modifier
                        .width(290.dp)
                        .fillMaxHeight()
                        .background(UltraPanel)
                        .border(1.dp, UltraBorder)
                        .padding(16.dp)
                        .testTag("ultra_ai_history_panel"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UltraTextLabel("History", color = UltraText, fontSize = 17f, fontWeight = FontWeight.Bold, useDisplay = true)
                        UltraFlatIconBtn(
                            icon = Icons.Default.Close,
                            contentDescription = "Close History",
                            accent = CyanPrimary,
                            onClick = { showHistoryPanel = false },
                            modifier = if (savedSessions.isEmpty()) Modifier.focusRequester(historyFirstFocus) else Modifier,
                            testTag = "ultra_ai_history_close_btn"
                        )
                    }
                    if (savedSessions.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            UltraTextLabel("No history yet", color = UltraTextMuted, fontSize = 13f)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(savedSessions, key = { _, s -> s.id }) { index, session ->
                                val selected = !isIncognito && session.id == activeSessionId
                                var rowFocused by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(UltraShape)
                                        .background(
                                            when {
                                                rowFocused -> Color.White
                                                selected -> UltraPanelAlt
                                                else -> UltraBg
                                            }
                                        )
                                        .border(1.dp, if (selected) CyanPrimary else UltraBorder, UltraShape)
                                        .then(if (index == 0) Modifier.focusRequester(historyFirstFocus) else Modifier)
                                        .onFocusChanged { rowFocused = it.isFocused }
                                        .clickable {
                                            isIncognito = false
                                            activeSessionId = session.id
                                            activeSection = 0
                                            showHistoryPanel = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UltraTextLabel(
                                        text = session.title,
                                        color = if (rowFocused) UltraDarkText else UltraText,
                                        fontSize = 13f,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showFallbackManagerDialog) {
            FreeAiFallbackManagerDialog(
                context = context,
                onDismiss = { showFallbackManagerDialog = false }
            )
        }
    }
}

// =============================================================================
// 3. ULTRA PERFORMANCE FILE EXPLORER (Pure Foundation, Zero M3 Expressive)
// =============================================================================

@Composable
internal fun UltraLiteFileExplorerScreen(
    initialPath: String? = null,
    initialCategory: String? = null,
    pickerMode: FileExplorerPickerMode = FileExplorerPickerMode.NONE,
    onFilePicked: ((File) -> Unit)? = null,
    onSelectWallpaperImage: ((String) -> Unit)? = null,
    onSelectLiveWallpaperVideo: ((String) -> Unit)? = null,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storageRoot = remember { Environment.getExternalStorageDirectory() }
    var hasStoragePerm by remember { mutableStateOf(hasFullStorageAccess(context)) }

    val defaultDir = remember(initialPath, initialCategory, pickerMode) {
        when {
            !initialPath.isNullOrBlank() && File(initialPath).isDirectory -> File(initialPath)
            pickerMode == FileExplorerPickerMode.IMAGES_FOR_WALLPAPER || initialCategory == "IMAGES" ->
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).takeIf { it.exists() } ?: storageRoot
            pickerMode == FileExplorerPickerMode.VIDEOS_FOR_LIVE_WALLPAPER || initialCategory == "VIDEO" ->
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES).takeIf { it.exists() } ?: storageRoot
            initialCategory == "DOWNLOADS" ->
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).takeIf { it.exists() } ?: storageRoot
            initialCategory == "AUDIO" ->
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC).takeIf { it.exists() } ?: storageRoot
            else -> storageRoot
        }
    }

    var currentDir by remember { mutableStateOf(defaultDir) }
    var fileList by remember { mutableStateOf<List<File>>(emptyList()) }
    var activeVideoFile by remember { mutableStateOf<File?>(null) }
    var activeAudioFile by remember { mutableStateOf<File?>(null) }
    var activeImageFile by remember { mutableStateOf<File?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }

    val quickFolders = remember {
        listOf(
            Triple("Internal", Icons.Default.Storage, storageRoot),
            Triple("Downloads", Icons.Default.Download, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)),
            Triple("Movies", Icons.Default.Movie, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)),
            Triple("Music", Icons.Default.AudioFile, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)),
            Triple("Pictures", Icons.Default.Image, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)),
            Triple("Documents", Icons.Default.InsertDriveFile, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS))
        )
    }

    LaunchedEffect(currentDir.absolutePath, refreshTick, hasStoragePerm) {
        fileList = withContext(Dispatchers.IO) {
            runCatching {
                currentDir.listFiles()
                    ?.filter { !it.name.startsWith(".") }
                    ?.sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase(Locale.US) }))
                    ?: emptyList()
            }.getOrDefault(emptyList())
        }
    }

    fun openFileItem(file: File) {
        if (file.isDirectory) {
            currentDir = file
            return
        }
        val ext = file.extension.lowercase(Locale.US)
        if (pickerMode == FileExplorerPickerMode.IMAGES_FOR_WALLPAPER && onSelectWallpaperImage != null) {
            onSelectWallpaperImage(Uri.fromFile(file).toString())
            onClose()
            return
        }
        if (pickerMode == FileExplorerPickerMode.VIDEOS_FOR_LIVE_WALLPAPER && onSelectLiveWallpaperVideo != null) {
            onSelectLiveWallpaperVideo(Uri.fromFile(file).toString())
            onClose()
            return
        }
        if (onFilePicked != null) {
            onFilePicked(file)
            return
        }
        when (ext) {
            "mp4", "mkv", "webm", "avi", "mov", "m4v", "ts", "3gp" -> activeVideoFile = file
            "mp3", "wav", "flac", "aac", "ogg", "m4a", "opus" -> activeAudioFile = file
            "jpg", "jpeg", "png", "webp", "bmp", "gif" -> activeImageFile = file
            "apk" -> launchPackageInstallerForApk(context, file)
            "rna" -> launchRnaPackageInstaller(context, file)
            else -> launchOpenWithChooser(context, file)
        }
    }

    BackHandler {
        when {
            activeVideoFile != null -> activeVideoFile = null
            activeAudioFile != null -> activeAudioFile = null
            activeImageFile != null -> activeImageFile = null
            currentDir.absolutePath != storageRoot.absolutePath && currentDir.parentFile != null -> {
                currentDir = currentDir.parentFile!!
            }
            else -> onClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(UltraBg)
            .testTag("ultra_lite_file_explorer_root")
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Left Storage Rail
            Column(
                modifier = Modifier
                    .width(220.dp)
                    .fillMaxHeight()
                    .background(UltraPanel)
                    .border(1.dp, UltraBorder)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UltraTextLabel("Files", color = CyanPrimary, fontSize = 18f, fontWeight = FontWeight.Bold, useDisplay = true)
                    UltraFlatIconBtn(
                        icon = Icons.Default.Close,
                        contentDescription = "Close",
                        accent = CoralAccent,
                        onClick = onClose,
                        testTag = "ultra_files_close_btn"
                    )
                }

                quickFolders.forEach { (label, icon, dir) ->
                    UltraFlatPillBtn(
                        label = label,
                        icon = icon,
                        selected = currentDir.absolutePath == dir.absolutePath,
                        onClick = {
                            if (dir.exists()) currentDir = dir
                            else Toast.makeText(context, "$label folder unavailable", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ultra_files_nav_${label.lowercase()}"
                    )
                }
            }

            // Right File Browser Stage
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UltraFlatIconBtn(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Up",
                        onClick = {
                            val parent = currentDir.parentFile
                            if (parent != null && currentDir.absolutePath != storageRoot.absolutePath) {
                                currentDir = parent
                            } else {
                                onClose()
                            }
                        },
                        testTag = "ultra_files_up_btn"
                    )
                    UltraTextLabel(
                        text = currentDir.absolutePath.removePrefix(storageRoot.absolutePath).ifBlank { "/Internal Storage" },
                        color = UltraText,
                        fontSize = 15f,
                        fontWeight = FontWeight.Bold,
                        useMono = true,
                        modifier = Modifier.weight(1f)
                    )
                    UltraFlatIconBtn(
                        icon = Icons.Default.Refresh,
                        contentDescription = "Refresh",
                        onClick = {
                            hasStoragePerm = hasFullStorageAccess(context)
                            refreshTick++
                        },
                        testTag = "ultra_files_refresh_btn"
                    )
                }

                if (!hasStoragePerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    UltraFlatPillBtn(
                        label = "Grant All Files Access",
                        icon = Icons.Default.Storage,
                        accent = AmberAccent,
                        selected = true,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        testTag = "ultra_files_grant_perm_btn"
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (fileList.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(UltraCardShape)
                                    .background(UltraPanel)
                                    .border(1.dp, UltraBorder, UltraCardShape)
                                    .padding(20.dp)
                            ) {
                                UltraTextLabel("Folder is empty", color = UltraTextMuted, fontSize = 14f)
                            }
                        }
                    } else {
                        itemsIndexed(fileList, key = { _, f -> f.absolutePath }) { idx, item ->
                            var focused by remember { mutableStateOf(false) }
                            val ext = item.extension.lowercase(Locale.US)
                            val rowIcon = when {
                                item.isDirectory -> Icons.Default.Folder
                                ext in setOf("mp4", "mkv", "webm", "avi", "mov") -> Icons.Default.Movie
                                ext in setOf("mp3", "wav", "flac", "aac", "ogg", "m4a") -> Icons.Default.MusicNote
                                ext in setOf("jpg", "jpeg", "png", "webp") -> Icons.Default.Image
                                ext == "apk" -> Icons.Default.Android
                                else -> Icons.Default.InsertDriveFile
                            }
                            val iconTint = when {
                                item.isDirectory -> AmberAccent
                                ext in setOf("mp4", "mkv", "webm", "avi", "mov") -> CyanPrimary
                                ext in setOf("mp3", "wav", "flac", "aac", "ogg", "m4a") -> EmeraldSuccess
                                ext == "apk" -> VioletSecondary
                                else -> UltraTextMuted
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .ultraGpuFocusScale(focused, 1.015f)
                                    .clip(UltraShape)
                                    .background(if (focused) Color.White else UltraPanel)
                                    .border(1.dp, if (focused) CyanPrimary else UltraBorder, UltraShape)
                                    .onFocusChanged { focused = it.isFocused }
                                    .clickable { openFileItem(item) }
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                                    .testTag("ultra_file_item_$idx"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = rowIcon,
                                        contentDescription = null,
                                        tint = if (focused) UltraDarkText else iconTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    UltraTextLabel(
                                        text = item.name,
                                        color = if (focused) UltraDarkText else UltraText,
                                        fontSize = 14f,
                                        fontWeight = if (item.isDirectory) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UltraTextLabel(
                                        text = if (item.isDirectory) "DIR" else "${(item.length() / 1024L).coerceAtLeast(1L)} KB",
                                        color = if (focused) UltraDarkText else UltraTextMuted,
                                        fontSize = 11.5f,
                                        useMono = true
                                    )
                                    if (!item.isDirectory) {
                                        UltraFlatIconBtn(
                                            icon = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete",
                                            accent = CoralAccent,
                                            onClick = {
                                                scope.launch(Dispatchers.IO) {
                                                    item.delete()
                                                    withContext(Dispatchers.Main) { refreshTick++ }
                                                }
                                            },
                                            testTag = "ultra_file_del_$idx"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        activeVideoFile?.let { vf ->
            BuiltInVideoPlayerOverlay(file = vf, onClose = { activeVideoFile = null })
        }
        activeAudioFile?.let { af ->
            UltraLiteAudioPlayerOverlay(file = af, onClose = { activeAudioFile = null })
        }
        activeImageFile?.let { imf ->
            BuiltInImageViewerOverlay(file = imf, onClose = { activeImageFile = null })
        }
    }
}

// =============================================================================
// 4. ULTRA PERFORMANCE AUDIO PLAYER OVERLAY (Pure Flat, Zero Glow, Icon-Only)
// =============================================================================

@Composable
internal fun UltraLiteAudioPlayerOverlay(
    file: File,
    onClose: () -> Unit
) {
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(1) }
    var isLooping by remember { mutableStateOf(false) }
    var isPrepared by remember(file.absolutePath) { mutableStateOf(false) }
    val playBtnFocus = remember { FocusRequester() }

    val mediaPlayer = remember(file.absolutePath) {
        MediaPlayer().apply {
            setOnErrorListener { _, _, _ ->
                isPrepared = false
                isPlaying = false
                true
            }
            runCatching {
                setDataSource(file.absolutePath)
                prepare()
                isPrepared = true
                durationMs = duration.coerceAtLeast(1)
                start()
                isPlaying = true
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(40L)
        playBtnFocus.safeRequestFocus()
    }

    DisposableEffect(mediaPlayer) {
        onDispose {
            isPrepared = false
            runCatching { if (mediaPlayer.isPlaying) mediaPlayer.stop() }
            runCatching { mediaPlayer.release() }
        }
    }

    LaunchedEffect(mediaPlayer, isPlaying, isPrepared) {
        while (isPlaying && isPrepared) {
            runCatching { if (mediaPlayer.isPlaying) currentPosMs = mediaPlayer.currentPosition }
            delay(250L)
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE8060910))
                .onPreviewKeyEvent { ev ->
                    if (ev.type == KeyEventType.KeyDown && ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_BACK) {
                        onClose()
                        true
                    } else false
                }
        ) {
            Column(
                modifier = Modifier
                    .width(560.dp)
                    .clip(UltraCardShape)
                    .background(UltraPanel)
                    .border(1.dp, UltraBorder, UltraCardShape)
                    .padding(24.dp)
                    .testTag("ultra_audio_player_card"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UltraTextLabel(
                        text = if (isPlaying) "NOW PLAYING" else "PAUSED",
                        color = if (isPlaying) EmeraldSuccess else UltraTextMuted,
                        fontSize = 11.5f,
                        fontWeight = FontWeight.Bold,
                        useMono = true
                    )
                    UltraFlatIconBtn(
                        icon = Icons.Default.Close,
                        contentDescription = "Close",
                        accent = CoralAccent,
                        onClick = onClose,
                        testTag = "ultra_audio_close"
                    )
                }

                UltraTextLabel(
                    text = file.nameWithoutExtension.ifBlank { file.name },
                    color = UltraText,
                    fontSize = 20f,
                    fontWeight = FontWeight.Bold,
                    useDisplay = true,
                    maxLines = 2
                )

                // Flat Seekbar
                val progress = (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                var barFocused by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { barFocused = it.isFocused }
                            .onPreviewKeyEvent { ev ->
                                if (ev.type == KeyEventType.KeyDown && isPrepared) {
                                    when (ev.nativeKeyEvent.keyCode) {
                                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                                            val next = (currentPosMs - 10_000).coerceAtLeast(0)
                                            runCatching { mediaPlayer.seekTo(next); currentPosMs = next }
                                            true
                                        }
                                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                            val next = (currentPosMs + 10_000).coerceAtMost(durationMs)
                                            runCatching { mediaPlayer.seekTo(next); currentPosMs = next }
                                            true
                                        }
                                        else -> false
                                    }
                                } else false
                            }
                            .focusable()
                            .padding(vertical = 8.dp)
                            .testTag("ultra_audio_seekbar")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (barFocused) 10.dp else 6.dp)
                                .clip(CircleShape)
                                .background(UltraPanelAlt)
                                .border(if (barFocused) 1.5.dp else 0.dp, if (barFocused) Color.White else Color.Transparent, CircleShape)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(if (barFocused) EmeraldSuccess else CyanPrimary)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        UltraTextLabel(formatDurationMs(currentPosMs.toLong()), color = CyanPrimary, fontSize = 12f, useMono = true)
                        UltraTextLabel(formatDurationMs(durationMs.toLong()), color = UltraTextMuted, fontSize = 12f, useMono = true)
                    }
                }

                // Icon-only transport row (no "Pause" text, zero glow)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UltraFlatIconBtn(
                        icon = Icons.Default.Replay10,
                        contentDescription = "Rewind 10s",
                        onClick = {
                            if (isPrepared) {
                                val next = (currentPosMs - 10_000).coerceAtLeast(0)
                                runCatching { mediaPlayer.seekTo(next); currentPosMs = next }
                            }
                        },
                        testTag = "ultra_audio_rw"
                    )
                    UltraFlatIconBtn(
                        icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        accent = EmeraldSuccess,
                        active = true,
                        onClick = {
                            if (isPrepared) {
                                runCatching {
                                    if (mediaPlayer.isPlaying) {
                                        mediaPlayer.pause()
                                        isPlaying = false
                                    } else {
                                        mediaPlayer.start()
                                        isPlaying = true
                                    }
                                }
                            }
                        },
                        modifier = Modifier.focusRequester(playBtnFocus),
                        testTag = "ultra_audio_play_pause"
                    )
                    UltraFlatIconBtn(
                        icon = Icons.Default.Forward10,
                        contentDescription = "Forward 10s",
                        onClick = {
                            if (isPrepared) {
                                val next = (currentPosMs + 10_000).coerceAtMost(durationMs)
                                runCatching { mediaPlayer.seekTo(next); currentPosMs = next }
                            }
                        },
                        testTag = "ultra_audio_ff"
                    )
                    UltraFlatIconBtn(
                        icon = Icons.Default.Repeat,
                        contentDescription = "Loop",
                        accent = AmberAccent,
                        active = isLooping,
                        onClick = {
                            isLooping = !isLooping
                            runCatching { mediaPlayer.isLooping = isLooping }
                        },
                        testTag = "ultra_audio_loop"
                    )
                }
            }
        }
    }
}
