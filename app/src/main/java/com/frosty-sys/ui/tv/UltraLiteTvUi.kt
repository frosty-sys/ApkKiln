package com.frostysys.ui.tv

import android.content.Context
import android.graphics.Bitmap
import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsInputHdmi
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import com.frostysys.ui.theme.AppFontManager
import com.frostysys.ui.theme.AppFontPickerDialog
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.material.icons.filled.Memory
import com.frostysys.R
import com.frostysys.RnaHomeInterceptorService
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
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

// Smoked-obsidian palette matching the usual RNA. TV UI closely with zero animation/shadow overhead
private val LiteBg = Color(0xFF0A0D14)
private val LiteSurface = Color(0xFF141824)
private val LiteGlassCapsule = Color(0x8A141824)
private val LiteSurfaceAlt = Color(0xFF1C2131)
private val LiteSurfaceFocused = Color(0xFFFFFFFF)
private val LiteTextDark = Color(0xFF0B0E17)
private val LiteTextPrimary = Color(0xFFF5F7FC)
private val LiteTextMuted = Color(0xFFA6AEBF)
private val LiteBorder = Color(0x33FFFFFF)
private val LiteVignetteBrush = Brush.verticalGradient(
    0.0f to Color(0x70080B12),
    0.22f to Color(0x18080B12),
    0.55f to Color(0x30080B12),
    1.0f to Color(0xD8080B12)
)

private val LitePillShape = RoundedCornerShape(32.dp)
private val LiteCardShape = RoundedCornerShape(20.dp)
private val LiteTileShape = RoundedCornerShape(18.dp)
private val LiteBannerShape = RoundedCornerShape(14.dp)

/**
 * Ultra Mode Static Wallpaper Backdrop:
 * - Decodes at 1280x720 RGB_565 (half memory vs ARGB_8888, zero 4K decode stall)
 * - Uses a single smooth cinema vignette matching the usual RNA. TV look with zero animation overhead
 */
@Composable
internal fun UltraLiteWallpaperBackdrop(
    activeWallpaperUri: String
) {
    val context = LocalContext.current
    val solidBackdrop = TvPerformanceMode.isUltraSolidBackdrop
    val lowMemBitmaps = TvPerformanceMode.isUltraLowMemBitmaps
    val wallpaperRequest = remember(activeWallpaperUri, lowMemBitmaps) {
        ImageRequest.Builder(context)
            .data(activeWallpaperUri)
            .size(if (lowMemBitmaps) 1280 else 1920, if (lowMemBitmaps) 720 else 1080)
            .bitmapConfig(if (lowMemBitmaps) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
            .crossfade(false)
            .build()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LiteBg)
    ) {
        if (!solidBackdrop && activeWallpaperUri.isNotBlank()) {
            AsyncImage(
                model = wallpaperRequest,
                contentDescription = "RNA. TV Wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LiteVignetteBrush)
            )
        }
    }
}

/**
 * Ultra Mode Top Bar:
 * Mirrors RNA. TV's exact smoked-glass pill styling and D-Pad focus order with zero shadows/springs.
 */
@Composable
internal fun UltraLiteTopBar(
    activeProfile: TvUserProfile,
    onProfileClick: () -> Unit,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    showBrowserTab: Boolean = true,
    homeTabFocusRequester: FocusRequester,
    downContentFocusRequester: FocusRequester,
    currentTime: String,
    sleepTimerRemainingSeconds: Int,
    onSearchClick: () -> Unit,
    onAiAssistantClick: () -> Unit,
    onDevicesClick: () -> Unit,
    onPowerHubClick: () -> Unit,
    onHdmiClick: () -> Unit,
    onWallpaperClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val profileFocus = remember { FocusRequester() }
    val searchFocus = remember { FocusRequester() }
    val aiVoiceFocus = remember { FocusRequester() }
    val appsTabFocus = remember { FocusRequester() }
    val browserTabFocus = remember { FocusRequester() }
    val devicesFocus = remember { FocusRequester() }
    val controlsFocus = remember { FocusRequester() }
    val hdmiFocus = remember { FocusRequester() }
    val wallpaperFocus = remember { FocusRequester() }
    val settingsFocus = remember { FocusRequester() }

    fun Modifier.liteDownRedirect(): Modifier = this.onPreviewKeyEvent { event ->
        if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_DOWN
        ) {
            runCatching { downContentFocusRequester.requestFocus() }.isSuccess
        } else {
            false
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Profile Pill
            var profileFocused by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .clip(LitePillShape)
                    .background(if (profileFocused) LiteSurfaceFocused else LiteGlassCapsule)
                    .border(
                        width = if (profileFocused) 2.dp else 1.dp,
                        color = if (profileFocused) CyanPrimary else LiteBorder,
                        shape = LitePillShape
                    )
                    .focusRequester(profileFocus)
                    .focusProperties { right = searchFocus }
                    .liteDownRedirect()
                    .onFocusChanged { profileFocused = it.isFocused }
                    .clickable { onProfileClick() }
                    .padding(start = 5.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
                    .testTag("tv_profile_switcher_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TvProfileAvatarImage(
                    avatarUri = activeProfile.avatarUri,
                    contentDescription = activeProfile.name,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                )
                Text(
                    text = activeProfile.name.take(10),
                    color = if (profileFocused) LiteTextDark else LiteTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }

            // Capsule 1: Search, AI Mic, Home, Apps, (Optional Browser)
            Row(
                modifier = Modifier
                    .clip(LitePillShape)
                    .background(LiteGlassCapsule)
                    .border(1.dp, LiteBorder, LitePillShape)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                LiteTopIconBtn(
                    icon = Icons.Default.Search,
                    contentDescription = "Search",
                    onClick = onSearchClick,
                    testTag = "tv_search_button",
                    modifier = Modifier
                        .focusRequester(searchFocus)
                        .focusProperties {
                            left = profileFocus
                            right = aiVoiceFocus
                        }
                        .liteDownRedirect()
                )
                LiteTopIconBtn(
                    icon = Icons.Default.Mic,
                    contentDescription = "AI Voice Assistant",
                    tintAccent = CyanPrimary,
                    onClick = onAiAssistantClick,
                    testTag = "tv_ai_assistant_button",
                    modifier = Modifier
                        .focusRequester(aiVoiceFocus)
                        .focusProperties {
                            left = searchFocus
                            right = homeTabFocusRequester
                        }
                        .liteDownRedirect()
                )
                LiteTopTabBtn(
                    title = "Home",
                    selected = selectedTab == 0,
                    onClick = { onSelectTab(0) },
                    testTag = "tv_tab_home",
                    modifier = Modifier
                        .focusRequester(homeTabFocusRequester)
                        .focusProperties {
                            left = aiVoiceFocus
                            right = appsTabFocus
                        }
                        .liteDownRedirect()
                )
                LiteTopTabBtn(
                    title = "Apps",
                    selected = selectedTab == 1,
                    onClick = { onSelectTab(1) },
                    testTag = "tv_tab_apps",
                    modifier = Modifier
                        .focusRequester(appsTabFocus)
                        .focusProperties {
                            left = homeTabFocusRequester
                            right = if (showBrowserTab) browserTabFocus else devicesFocus
                        }
                        .liteDownRedirect()
                )
                if (showBrowserTab) {
                    LiteTopTabBtn(
                        title = "Browser",
                        selected = selectedTab == 2,
                        onClick = { onSelectTab(2) },
                        testTag = "tv_tab_browser",
                        modifier = Modifier
                            .focusRequester(browserTabFocus)
                            .focusProperties {
                                left = appsTabFocus
                                right = devicesFocus
                            }
                            .liteDownRedirect()
                    )
                }
            }

            // Capsule 2: Devices, Controls, HDMI, Wallpapers, Settings
            Row(
                modifier = Modifier
                    .clip(LitePillShape)
                    .background(LiteGlassCapsule)
                    .border(1.dp, LiteBorder, LitePillShape)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                LiteTopIconBtn(
                    icon = Icons.Default.Devices,
                    contentDescription = "Devices",
                    onClick = onDevicesClick,
                    testTag = "tv_devices_top_button",
                    modifier = Modifier
                        .focusRequester(devicesFocus)
                        .focusProperties {
                            left = if (showBrowserTab) browserTabFocus else appsTabFocus
                            right = controlsFocus
                        }
                        .liteDownRedirect()
                )
                LiteTopIconBtn(
                    icon = Icons.Default.Tune,
                    contentDescription = "Control Center",
                    onClick = onPowerHubClick,
                    testTag = "tv_power_hub_button",
                    modifier = Modifier
                        .focusRequester(controlsFocus)
                        .focusProperties {
                            left = devicesFocus
                            right = hdmiFocus
                        }
                        .liteDownRedirect()
                )
                LiteTopIconBtn(
                    icon = Icons.Default.SettingsInputHdmi,
                    contentDescription = "HDMI Input",
                    onClick = onHdmiClick,
                    testTag = "tv_hdmi_button",
                    modifier = Modifier
                        .focusRequester(hdmiFocus)
                        .focusProperties {
                            left = controlsFocus
                            right = wallpaperFocus
                        }
                        .liteDownRedirect()
                )
                LiteTopIconBtn(
                    icon = Icons.Default.Wallpaper,
                    contentDescription = "Wallpapers",
                    onClick = onWallpaperClick,
                    testTag = "tv_wallpaper_button",
                    modifier = Modifier
                        .focusRequester(wallpaperFocus)
                        .focusProperties {
                            left = hdmiFocus
                            right = settingsFocus
                        }
                        .liteDownRedirect()
                )
                LiteTopIconBtn(
                    icon = Icons.Default.Settings,
                    contentDescription = "Android Settings",
                    onClick = onSettingsClick,
                    testTag = "tv_settings_button",
                    modifier = Modifier
                        .focusRequester(settingsFocus)
                        .focusProperties { left = wallpaperFocus }
                        .liteDownRedirect()
                )
            }
        }

        // Right: Ultra badge + Sleep timer + Clock
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (sleepTimerRemainingSeconds > 0) {
                val mins = sleepTimerRemainingSeconds / 60
                val secs = sleepTimerRemainingSeconds % 60
                Row(
                    modifier = Modifier
                        .clip(LitePillShape)
                        .background(LiteSurface)
                        .border(1.dp, CyanPrimary, LitePillShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Bedtime,
                        contentDescription = "Sleep Timer",
                        tint = CyanPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", mins, secs),
                        color = CyanPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(LitePillShape)
                    .background(LiteSurface)
                    .border(1.dp, LiteBorder, LitePillShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("tv_brand_header")
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = "Ultra Mode",
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = currentTime.ifBlank { "9:02" },
                    color = LiteTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun LiteTopTabBtn(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val highlighted = selected || focused
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(LitePillShape)
            .background(
                when {
                    focused -> LiteSurfaceFocused
                    selected -> Color(0xFFDCE2F6)
                    else -> Color.Transparent
                }
            )
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) CyanPrimary else Color.Transparent,
                shape = LitePillShape
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Text(
            text = title,
            color = if (highlighted) LiteTextDark else LiteTextPrimary,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun LiteTopIconBtn(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    tintAccent: Color = LiteTextPrimary,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (focused) LiteSurfaceFocused else Color.Transparent)
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) CyanPrimary else Color.Transparent,
                shape = CircleShape
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (focused) LiteTextDark else tintAccent,
            modifier = Modifier.size(19.dp)
        )
    }
}

/**
 * Ultra Mode Home Tab:
 * Same layout (optional YouTube Search Bar, optional Recent Apps row, Favorites 1-Row or 2-Row dock)
 * with zero shadows, zero animations, zero animateItem() allocations, and instant focus borders.
 */
@Composable
internal fun UltraLiteHomeTab(
    showRecentAppsRow: Boolean,
    singleRowHomeApps: Boolean,
    showYoutubeSearchBar: Boolean,
    youtubeSearchQuery: String,
    onYoutubeSearchQueryChange: (String) -> Unit,
    isYoutubeKeyboardOpen: Boolean,
    isYoutubeInlineEditing: Boolean,
    onYoutubeInlineEditingChange: (Boolean) -> Unit,
    onOpenYoutubeRnaKeyboard: () -> Unit,
    onSubmitYoutubeSearch: (String) -> Unit,
    youtubeSearchFocusRequester: FocusRequester,
    youtubeSearchSubmitBtnFocusRequester: FocusRequester,
    appIconShape: TvAppIconShape,
    recentApps: List<UnifiedLauncherApp>,
    favoriteApps: List<UnifiedLauncherApp>,
    topBarFocusRequester: FocusRequester,
    firstContentFocusRequester: FocusRequester,
    movingAppKey: String?,
    onMoveApp: (appKey: String, delta: Int) -> Unit,
    onFinishMovingApp: () -> Unit,
    onLaunchApp: (UnifiedLauncherApp) -> Unit,
    onLongPressRecentApp: (UnifiedLauncherApp) -> Unit,
    onLongPressApp: (UnifiedLauncherApp) -> Unit,
    onAddExistingAppsClick: () -> Unit,
    onCreateRnaAppClick: () -> Unit
) {
    val recentVisible = showRecentAppsRow && recentApps.isNotEmpty()
    val firstRecentFocus = remember { FocusRequester() }
    val firstFavFocus = remember { FocusRequester() }
    val homeListState = rememberLazyListState()
    val singleRowState = rememberLazyListState()
    val twoRowState = rememberLazyGridState()
    val isWideBanner = appIconShape.isWideBanner
    val youtubeKbActive = showYoutubeSearchBar && isYoutubeKeyboardOpen

    LaunchedEffect(youtubeKbActive) {
        if (youtubeKbActive) {
            runCatching { homeListState.scrollToItem(0) }
        }
    }

    LazyColumn(
        state = homeListState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("tv_home_list"),
        contentPadding = PaddingValues(
            top = if (showYoutubeSearchBar) 14.dp else 92.dp,
            bottom = if (youtubeKbActive) 256.dp else 22.dp
        ),
        verticalArrangement = if (youtubeKbActive) Arrangement.Top else Arrangement.Bottom
    ) {
        if (showYoutubeSearchBar) {
            item(key = "lite_yt_bar") {
                UltraLiteYoutubeSearchBar(
                    query = youtubeSearchQuery,
                    onQueryChange = onYoutubeSearchQueryChange,
                    isInlineEditing = isYoutubeInlineEditing,
                    onInlineEditingChange = onYoutubeInlineEditingChange,
                    onOpenRnaKeyboard = onOpenYoutubeRnaKeyboard,
                    onSubmitSearch = onSubmitYoutubeSearch,
                    searchFocusRequester = youtubeSearchFocusRequester,
                    firstContentFocusRequester = firstContentFocusRequester,
                    submitBtnFocusRequester = youtubeSearchSubmitBtnFocusRequester,
                    upFocusRequester = topBarFocusRequester,
                    downFocusRequester = if (recentVisible) firstRecentFocus else firstFavFocus
                )
            }
        }

        if (recentVisible) {
            item(key = "lite_recent") {
                val upFromRecent = if (showYoutubeSearchBar) youtubeSearchFocusRequester else topBarFocusRequester
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 38.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = CyanPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Recent Apps",
                            color = LiteTextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 38.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tv_recent_apps_row")
                    ) {
                        itemsIndexed(
                            items = recentApps,
                            key = { _, app -> "lite_recent_${app.uniqueKey}" }
                        ) { index, app ->
                            val mod = Modifier
                                .then(
                                    if (index == 0) {
                                        if (!showYoutubeSearchBar) {
                                            Modifier
                                                .focusRequester(firstContentFocusRequester)
                                                .focusRequester(firstRecentFocus)
                                        } else {
                                            Modifier.focusRequester(firstRecentFocus)
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .onPreviewKeyEvent { ev ->
                                    if (ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                                        when (ev.nativeKeyEvent.keyCode) {
                                            KeyEvent.KEYCODE_DPAD_UP -> runCatching { upFromRecent.requestFocus() }.isSuccess
                                            KeyEvent.KEYCODE_DPAD_DOWN -> runCatching { firstFavFocus.requestFocus() }.isSuccess
                                            else -> false
                                        }
                                    } else false
                                }
                            UltraLiteRecentCard(
                                app = app,
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onLongPressRecentApp(app) },
                                modifier = mod
                            )
                        }
                    }
                }
            }
        }

        item(key = "lite_favorites") {
            Text(
                text = "Favorites",
                color = LiteTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 38.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            val upFromTopFav = when {
                recentVisible -> firstRecentFocus
                showYoutubeSearchBar -> youtubeSearchFocusRequester
                else -> topBarFocusRequester
            }

            if (singleRowHomeApps) {
                LazyRow(
                    state = singleRowState,
                    contentPadding = PaddingValues(horizontal = 38.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isWideBanner) 16.dp else 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isWideBanner) 116.dp else 110.dp)
                        .testTag("tv_favorites_row")
                ) {
                    itemsIndexed(
                        items = favoriteApps,
                        key = { _, app -> app.uniqueKey }
                    ) { index, app ->
                        val isMovingThis = movingAppKey == app.uniqueKey
                        val mod = Modifier
                            .then(
                                if (index == 0) {
                                    if (!recentVisible && !showYoutubeSearchBar) {
                                        Modifier
                                            .focusRequester(firstContentFocusRequester)
                                            .focusRequester(firstFavFocus)
                                    } else {
                                        Modifier.focusRequester(firstFavFocus)
                                    }
                                } else Modifier
                            )
                            .onPreviewKeyEvent { ev ->
                                if (!isMovingThis &&
                                    ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                                    ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                                ) {
                                    runCatching { upFromTopFav.requestFocus() }.isSuccess
                                } else false
                            }
                        UltraLiteAppTile(
                            app = app,
                            appIconShape = appIconShape,
                            isMoving = isMovingThis,
                            onMoveLeft = { onMoveApp(app.uniqueKey, -1) },
                            onMoveRight = { onMoveApp(app.uniqueKey, 1) },
                            onMoveUp = { onMoveApp(app.uniqueKey, -1) },
                            onMoveDown = { onMoveApp(app.uniqueKey, 1) },
                            onFinishMove = onFinishMovingApp,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onLongPressApp(app) },
                            modifier = mod
                        )
                    }

                    item(key = "lite_add_apps") {
                        val attachFirst = favoriteApps.isEmpty() && !recentVisible && !showYoutubeSearchBar
                        UltraLiteActionTile(
                            title = "Add Apps",
                            icon = Icons.Default.Add,
                            accent = CyanPrimary,
                            appIconShape = appIconShape,
                            onClick = onAddExistingAppsClick,
                            testTag = "tv_home_end_add_apps",
                            modifier = Modifier
                                .then(
                                    when {
                                        attachFirst -> Modifier
                                            .focusRequester(firstContentFocusRequester)
                                            .focusRequester(firstFavFocus)
                                        favoriteApps.isEmpty() -> Modifier.focusRequester(firstFavFocus)
                                        else -> Modifier
                                    }
                                )
                                .onPreviewKeyEvent { ev ->
                                    if (ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                                        ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                                    ) runCatching { upFromTopFav.requestFocus() }.isSuccess else false
                                }
                        )
                    }

                    item(key = "lite_create_rna") {
                        UltraLiteActionTile(
                            title = "Create App",
                            icon = Icons.Default.Widgets,
                            accent = VioletSecondary,
                            appIconShape = appIconShape,
                            onClick = onCreateRnaAppClick,
                            testTag = "tv_home_end_create_rna",
                            modifier = Modifier.onPreviewKeyEvent { ev ->
                                if (ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                                    ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                                ) runCatching { upFromTopFav.requestFocus() }.isSuccess else false
                            }
                        )
                    }
                }
            } else {
                LazyHorizontalGrid(
                    state = twoRowState,
                    rows = GridCells.Fixed(2),
                    contentPadding = PaddingValues(horizontal = 38.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isWideBanner) 16.dp else 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isWideBanner) 236.dp else 224.dp)
                        .testTag("tv_favorites_row")
                ) {
                    itemsIndexed(
                        items = favoriteApps,
                        key = { _, app -> app.uniqueKey }
                    ) { index, app ->
                        val isTopRow = (index % 2 == 0)
                        val isMovingThis = movingAppKey == app.uniqueKey
                        val mod = Modifier
                            .then(
                                if (index == 0) {
                                    if (!recentVisible && !showYoutubeSearchBar) {
                                        Modifier
                                            .focusRequester(firstContentFocusRequester)
                                            .focusRequester(firstFavFocus)
                                    } else {
                                        Modifier.focusRequester(firstFavFocus)
                                    }
                                } else Modifier
                            )
                            .then(
                                if (isTopRow) {
                                    Modifier.onPreviewKeyEvent { ev ->
                                        if (!isMovingThis &&
                                            ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                                            ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                                        ) runCatching { upFromTopFav.requestFocus() }.isSuccess else false
                                    }
                                } else Modifier
                            )
                        UltraLiteAppTile(
                            app = app,
                            appIconShape = appIconShape,
                            isMoving = isMovingThis,
                            onMoveLeft = { onMoveApp(app.uniqueKey, -2) },
                            onMoveRight = { onMoveApp(app.uniqueKey, 2) },
                            onMoveUp = { onMoveApp(app.uniqueKey, -1) },
                            onMoveDown = { onMoveApp(app.uniqueKey, 1) },
                            onFinishMove = onFinishMovingApp,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onLongPressApp(app) },
                            modifier = mod
                        )
                    }

                    item(key = "lite_add_apps") {
                        val attachFirst = favoriteApps.isEmpty() && !recentVisible && !showYoutubeSearchBar
                        val isTopRow = (favoriteApps.size % 2 == 0)
                        UltraLiteActionTile(
                            title = "Add Apps",
                            icon = Icons.Default.Add,
                            accent = CyanPrimary,
                            appIconShape = appIconShape,
                            onClick = onAddExistingAppsClick,
                            testTag = "tv_home_end_add_apps",
                            modifier = Modifier
                                .then(
                                    when {
                                        attachFirst -> Modifier
                                            .focusRequester(firstContentFocusRequester)
                                            .focusRequester(firstFavFocus)
                                        favoriteApps.isEmpty() -> Modifier.focusRequester(firstFavFocus)
                                        else -> Modifier
                                    }
                                )
                                .then(
                                    if (isTopRow) {
                                        Modifier.onPreviewKeyEvent { ev ->
                                            if (ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                                                ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                                            ) runCatching { upFromTopFav.requestFocus() }.isSuccess else false
                                        }
                                    } else Modifier
                                )
                        )
                    }

                    item(key = "lite_create_rna") {
                        UltraLiteActionTile(
                            title = "Create App",
                            icon = Icons.Default.Widgets,
                            accent = VioletSecondary,
                            appIconShape = appIconShape,
                            onClick = onCreateRnaAppClick,
                            testTag = "tv_home_end_create_rna"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UltraLiteYoutubeSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    isInlineEditing: Boolean,
    onInlineEditingChange: (Boolean) -> Unit,
    onOpenRnaKeyboard: () -> Unit,
    onSubmitSearch: (String) -> Unit,
    searchFocusRequester: FocusRequester,
    firstContentFocusRequester: FocusRequester,
    submitBtnFocusRequester: FocusRequester,
    upFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val inlineFieldFocus = remember { FocusRequester() }
    val clearBtnFocus = remember { FocusRequester() }
    var barFocused by remember { mutableStateOf(false) }
    var clearFocused by remember { mutableStateOf(false) }
    var submitFocused by remember { mutableStateOf(false) }
    val ytRed = Color(0xFFE52D27)

    LaunchedEffect(isInlineEditing) {
        if (isInlineEditing) {
            delay(40L)
            runCatching { inlineFieldFocus.requestFocus() }
            keyboardController?.show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 38.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .height(48.dp)
                .clip(LitePillShape)
                .background(LiteSurface)
                .border(
                    width = if (barFocused || submitFocused || clearFocused) 2.dp else 1.dp,
                    color = if (barFocused || submitFocused || clearFocused) Color.White else LiteBorder,
                    shape = LitePillShape
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ytRed)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("YT", color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.CenterStart
            ) {
                if (isInlineEditing) {
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        cursorBrush = SolidColor(CyanPrimary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmitSearch(query) }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(inlineFieldFocus)
                            .onFocusChanged { barFocused = it.isFocused }
                            .onPreviewKeyEvent { ev ->
                                if (ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                                    when (ev.nativeKeyEvent.keyCode) {
                                        KeyEvent.KEYCODE_BACK -> {
                                            onInlineEditingChange(false)
                                            keyboardController?.hide()
                                            runCatching { searchFocusRequester.requestFocus() }
                                            true
                                        }
                                        KeyEvent.KEYCODE_DPAD_UP -> {
                                            onInlineEditingChange(false)
                                            runCatching { upFocusRequester.requestFocus() }.isSuccess
                                        }
                                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                                            onInlineEditingChange(false)
                                            runCatching { downFocusRequester.requestFocus() }.isSuccess
                                        }
                                        else -> false
                                    }
                                } else false
                            }
                            .testTag("home_youtube_search_inline_field")
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .focusRequester(firstContentFocusRequester)
                            .focusRequester(searchFocusRequester)
                            .onFocusChanged { barFocused = it.isFocused }
                            .onPreviewKeyEvent { ev ->
                                val native = ev.nativeKeyEvent
                                if (native.action == KeyEvent.ACTION_DOWN) {
                                    when (native.keyCode) {
                                        KeyEvent.KEYCODE_DPAD_UP -> runCatching { upFocusRequester.requestFocus() }.isSuccess
                                        KeyEvent.KEYCODE_DPAD_DOWN -> runCatching { downFocusRequester.requestFocus() }.isSuccess
                                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                            val next = if (query.isNotEmpty()) clearBtnFocus else submitBtnFocusRequester
                                            runCatching { next.requestFocus() }.isSuccess
                                        }
                                        else -> false
                                    }
                                } else false
                            }
                            .clickable { onOpenRnaKeyboard() }
                            .testTag("home_youtube_search_input_trigger"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = query.ifBlank { "Search YouTube..." },
                            color = if (query.isNotBlank()) Color.White else LiteTextMuted,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (query.isNotEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (clearFocused) Color.White else LiteSurfaceAlt)
                        .focusRequester(clearBtnFocus)
                        .onFocusChanged { clearFocused = it.isFocused }
                        .onPreviewKeyEvent { ev ->
                            if (ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                                when (ev.nativeKeyEvent.keyCode) {
                                    KeyEvent.KEYCODE_DPAD_UP -> runCatching { upFocusRequester.requestFocus() }.isSuccess
                                    KeyEvent.KEYCODE_DPAD_DOWN -> runCatching { downFocusRequester.requestFocus() }.isSuccess
                                    KeyEvent.KEYCODE_DPAD_LEFT -> runCatching { searchFocusRequester.requestFocus() }.isSuccess
                                    KeyEvent.KEYCODE_DPAD_RIGHT -> runCatching { submitBtnFocusRequester.requestFocus() }.isSuccess
                                    else -> false
                                }
                            } else false
                        }
                        .clickable {
                            onQueryChange("")
                            runCatching { searchFocusRequester.requestFocus() }
                        }
                        .testTag("home_youtube_search_clear_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = if (clearFocused) LiteTextDark else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (submitFocused) Color.White else ytRed)
                    .focusRequester(submitBtnFocusRequester)
                    .onFocusChanged { submitFocused = it.isFocused }
                    .onPreviewKeyEvent { ev ->
                        if (ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                            when (ev.nativeKeyEvent.keyCode) {
                                KeyEvent.KEYCODE_DPAD_UP -> runCatching { upFocusRequester.requestFocus() }.isSuccess
                                KeyEvent.KEYCODE_DPAD_DOWN -> runCatching { downFocusRequester.requestFocus() }.isSuccess
                                KeyEvent.KEYCODE_DPAD_LEFT -> {
                                    val prev = if (query.isNotEmpty()) clearBtnFocus else searchFocusRequester
                                    runCatching { prev.requestFocus() }.isSuccess
                                }
                                else -> false
                            }
                        } else false
                    }
                    .clickable { onSubmitSearch(query) }
                    .testTag("home_youtube_search_submit_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search YouTube",
                    tint = if (submitFocused) ytRed else Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun UltraLiteRecentCard(
    app: UnifiedLauncherApp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .width(204.dp)
            .height(58.dp)
            .clip(LiteCardShape)
            .background(if (focused) LiteSurfaceAlt else LiteSurface)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) Color.White else LiteBorder,
                shape = LiteCardShape
            )
            .onFocusChanged { focused = it.isFocused }
            .tvPressAndHoldClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("recent_app_card_${app.uniqueKey}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(LiteBg)
        ) {
            UltraLiteAppIconGraphic(app = app, isWideBanner = false, clipShape = CircleShape)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = app.title,
            color = if (focused) Color.White else LiteTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = "Launch ${app.title}",
            tint = if (focused) CyanPrimary else LiteTextMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Ultra Mode All Apps Tab:
 * Fast flat grid with zero shadows, zero scale animations, and minimal recomposition.
 */
@Composable
internal fun UltraLiteAppsTab(
    allApps: List<UnifiedLauncherApp>,
    appIconShape: TvAppIconShape,
    topBarFocusRequester: FocusRequester,
    firstContentFocusRequester: FocusRequester,
    movingAppKey: String?,
    onMoveApp: (appKey: String, delta: Int) -> Unit,
    onFinishMovingApp: () -> Unit,
    onLaunchApp: (UnifiedLauncherApp) -> Unit,
    onLongPressApp: (UnifiedLauncherApp) -> Unit,
    onAddExistingAppsClick: () -> Unit,
    onCreateRnaAppClick: () -> Unit
) {
    val isWideBanner = appIconShape.isWideBanner
    val isCircle = appIconShape == TvAppIconShape.CIRCLE
    val columnsPerRow = if (isWideBanner) 5 else 7
    val rows = remember(allApps, columnsPerRow) { allApps.chunked(columnsPerRow) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tv_all_apps_list"),
        contentPadding = PaddingValues(horizontal = 38.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "lite_apps_header") {
            Text(
                text = "All Apps",
                color = LiteTextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        itemsIndexed(rows) { rowIndex, rowApps ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (slotIndex in 0 until columnsPerRow) {
                    val app = rowApps.getOrNull(slotIndex)
                    if (app != null) {
                        val isMovingThis = movingAppKey == app.uniqueKey
                        val mod = Modifier
                            .then(
                                if (rowIndex == 0 && slotIndex == 0) {
                                    Modifier.focusRequester(firstContentFocusRequester)
                                } else Modifier
                            )
                            .then(
                                if (rowIndex == 0) {
                                    Modifier.onPreviewKeyEvent { ev ->
                                        if (!isMovingThis &&
                                            ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                                            ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                                        ) runCatching { topBarFocusRequester.requestFocus() }.isSuccess else false
                                    }
                                } else Modifier
                            )
                        UltraLiteAppTile(
                            app = app,
                            appIconShape = appIconShape,
                            isMoving = isMovingThis,
                            onMoveLeft = { onMoveApp(app.uniqueKey, -1) },
                            onMoveRight = { onMoveApp(app.uniqueKey, 1) },
                            onMoveUp = { onMoveApp(app.uniqueKey, -columnsPerRow) },
                            onMoveDown = { onMoveApp(app.uniqueKey, columnsPerRow) },
                            onFinishMove = onFinishMovingApp,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onLongPressApp(app) },
                            modifier = mod
                        )
                    } else {
                        Spacer(modifier = Modifier.width(if (isWideBanner) 152.dp else 86.dp))
                    }
                }
            }
        }

        item(key = "lite_apps_actions") {
            val attachFirst = allApps.isEmpty()
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = LiteBorder)
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiteFlatButton(
                    text = "Add Existing Apps to Home",
                    icon = Icons.Default.Add,
                    accent = CyanPrimary,
                    onClick = onAddExistingAppsClick,
                    modifier = Modifier
                        .weight(1f)
                        .then(if (attachFirst) Modifier.focusRequester(firstContentFocusRequester) else Modifier)
                )
                LiteFlatButton(
                    text = "Create New RNA. App",
                    icon = Icons.Default.Widgets,
                    accent = VioletSecondary,
                    onClick = onCreateRnaAppClick,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun UltraLiteAppTile(
    app: UnifiedLauncherApp,
    appIconShape: TvAppIconShape,
    isMoving: Boolean,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onFinishMove: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val itemFocus = remember { FocusRequester() }
    val isWideBanner = appIconShape.isWideBanner
    val tileShape = remember(appIconShape) { resolveComposeShapeForAppIcon(appIconShape) }

    LaunchedEffect(isMoving) {
        if (isMoving) {
            runCatching { itemFocus.requestFocus() }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(if (isWideBanner) 156.dp else 90.dp)
            .focusRequester(itemFocus)
            .onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { ev ->
                if (!isMoving) return@onPreviewKeyEvent false
                val native = ev.nativeKeyEvent
                if (native.action == KeyEvent.ACTION_DOWN) {
                    when (native.keyCode) {
                        KeyEvent.KEYCODE_DPAD_LEFT -> { onMoveLeft(); true }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> { onMoveRight(); true }
                        KeyEvent.KEYCODE_DPAD_UP -> { onMoveUp(); true }
                        KeyEvent.KEYCODE_DPAD_DOWN -> { onMoveDown(); true }
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_NUMPAD_ENTER,
                        KeyEvent.KEYCODE_BUTTON_A,
                        KeyEvent.KEYCODE_BACK,
                        KeyEvent.KEYCODE_ESCAPE -> { onFinishMove(); true }
                        else -> true
                    }
                } else true
            }
            .tvPressAndHoldClickable(
                onClick = { if (isMoving) onFinishMove() else onClick() },
                onLongClick = { if (isMoving) onFinishMove() else onLongClick() }
            )
            .testTag("circular_app_icon_${app.uniqueKey}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .then(
                    if (isWideBanner) Modifier.size(width = 148.dp, height = 84.dp)
                    else Modifier.size(76.dp)
                )
                .clip(tileShape)
                .background(LiteGlassCapsule)
                .border(
                    width = when {
                        isMoving -> 3.dp
                        focused -> 3.dp
                        else -> 1.2.dp
                    },
                    color = when {
                        isMoving -> AmberAccent
                        focused -> Color.White
                        else -> LiteBorder
                    },
                    shape = tileShape
                )
        ) {
            UltraLiteAppIconGraphic(app = app, isWideBanner = isWideBanner, clipShape = tileShape)
            if (isMoving) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AmberAccent)
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "◀ MOVE ▶",
                        color = LiteTextDark,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isMoving) "◀ ${app.title} ▶" else app.title,
            color = when {
                isMoving -> AmberAccent
                focused -> Color.White
                else -> LiteTextPrimary
            },
            fontSize = 12.sp,
            fontWeight = if (focused || isMoving) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun UltraLiteActionTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    appIconShape: TvAppIconShape,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val isWideBanner = appIconShape.isWideBanner
    val tileShape = remember(appIconShape) { resolveComposeShapeForAppIcon(appIconShape) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(if (isWideBanner) 156.dp else 90.dp)
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .then(
                    if (isWideBanner) Modifier.size(width = 148.dp, height = 84.dp)
                    else Modifier.size(76.dp)
                )
                .clip(tileShape)
                .background(if (focused) accent else LiteGlassCapsule)
                .border(
                    width = if (focused) 2.5.dp else 1.2.dp,
                    color = if (focused) Color.White else accent.copy(alpha = 0.7f),
                    shape = tileShape
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (focused) LiteTextDark else accent,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            color = if (focused) Color.White else LiteTextPrimary,
            fontSize = 12.sp,
            fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UltraLiteAppIconGraphic(
    app: UnifiedLauncherApp,
    isWideBanner: Boolean,
    clipShape: androidx.compose.ui.graphics.Shape
) {
    val context = LocalContext.current
    if (isWideBanner && app.customLogoUri.isNullOrBlank()) {
        val bannerBitmap = remember(app.packageName, app.cachedBannerBitmap) {
            app.cachedBannerBitmap
                ?: TvAppRamCache.bannerBitmaps[app.packageName]
                ?: app.nativeBanner?.let { d ->
                    runCatching {
                        d.toBitmap(240, 135, Bitmap.Config.RGB_565).asImageBitmap().also {
                            TvAppRamCache.bannerBitmaps[app.packageName] = it
                        }
                    }.getOrNull()
                }
        }
        if (bannerBitmap != null) {
            Image(
                bitmap = bannerBitmap,
                contentDescription = app.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(clipShape)
            )
            return
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(LiteSurfaceAlt)
                .padding(horizontal = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                UltraLiteSquareIcon(context = context, app = app, clipShape = RoundedCornerShape(10.dp))
            }
            Text(
                text = app.title,
                color = LiteTextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        return
    }
    UltraLiteSquareIcon(
        context = context,
        app = app,
        clipShape = clipShape,
        usePlayStoreCustomIcon = !isWideBanner
    )
}

@Composable
private fun UltraLiteSquareIcon(
    context: Context,
    app: UnifiedLauncherApp,
    clipShape: androidx.compose.ui.graphics.Shape,
    usePlayStoreCustomIcon: Boolean = false
) {
    if (usePlayStoreCustomIcon && app.packageName == "com.android.vending" && app.customLogoUri.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(clipShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_play_store_custom),
                contentDescription = app.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize(0.62f)
                    .padding(start = 2.dp)
            )
        }
        return
    }
    val ramCached = remember(app.uniqueKey, app.customLogoUri, app.cachedBitmap) {
        app.cachedBitmap
            ?: app.customLogoUri?.let { TvAppRamCache.iconBitmaps[it] }
            ?: TvAppRamCache.iconBitmaps[app.packageName]
    }
    when {
        ramCached != null -> {
            Image(
                bitmap = ramCached,
                contentDescription = app.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(clipShape)
            )
        }
        !app.customLogoUri.isNullOrBlank() -> {
            val req = remember(app.customLogoUri) {
                ImageRequest.Builder(context)
                    .data(app.customLogoUri)
                    .size(96, 96)
                    .bitmapConfig(Bitmap.Config.RGB_565)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = req,
                contentDescription = app.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(clipShape)
            )
        }
        app.packageName == RNA_FILE_EXPLORER_PACKAGE_NAME -> {
            Image(
                painter = painterResource(id = R.drawable.ic_file_explorer_logo),
                contentDescription = "RNA File Explorer",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(clipShape)
            )
        }
        app.packageName == RNAAI_PACKAGE_NAME -> {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground_img),
                contentDescription = "RNA AI",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(clipShape)
            )
        }
        app.packageName == RNA_BROWSER_APP_PACKAGE_NAME -> {
            Image(
                painter = painterResource(id = R.drawable.ic_rna_browser_logo),
                contentDescription = "RNA Browser",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(clipShape)
            )
        }
        app.packageName == RNA_HELP_PACKAGE_NAME -> {
            Image(
                painter = painterResource(id = R.drawable.ic_rna_help_logo),
                contentDescription = "RNA Help",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(clipShape)
            )
        }
        app.packageName == RNA_ADB_PACKAGE_NAME -> {
            Image(
                painter = painterResource(id = R.drawable.ic_rna_adb_tools_logo),
                contentDescription = "ADB Tools",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(clipShape)
            )
        }
        else -> {
            val fallbackBitmap = remember(app.packageName, app.nativeIcon) {
                app.nativeIcon?.let { d ->
                    runCatching {
                        d.toBitmap(96, 96).asImageBitmap().also {
                            TvAppRamCache.iconBitmaps[app.packageName] = it
                        }
                    }.getOrNull()
                }
            }
            if (fallbackBitmap != null) {
                Image(
                    bitmap = fallbackBitmap,
                    contentDescription = app.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(clipShape)
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize().background(LiteSurfaceAlt)
                ) {
                    Text(
                        text = app.title.take(1).uppercase(),
                        color = CyanPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun LiteFlatButton(
    text: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(44.dp)
            .clip(LiteCardShape)
            .background(if (focused) accent else LiteSurface)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) Color.White else accent,
                shape = LiteCardShape
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() }
            .padding(horizontal = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (focused) LiteTextDark else accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = if (focused) LiteTextDark else LiteTextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            maxLines = 1
        )
    }
}

/**
 * Ultra Mode Control Panel:
 * Visually mirrors RNA. TV's Control Center (same 5 tabs and sidebar layout) using
 * flat solid surfaces, zero radial gradients, zero AnimatedContent, and zero scale transforms.
 */
@Composable
internal fun UltraLiteControlPanelDialog(
    context: Context,
    initialTab: ControlPanelTab,
    onTabChanged: (ControlPanelTab) -> Unit,
    showRecentAppsRow: Boolean,
    onToggleRecentAppsRow: (Boolean) -> Unit,
    singleRowHomeApps: Boolean,
    onToggleSingleRowHomeApps: (Boolean) -> Unit,
    showYoutubeSearchBar: Boolean,
    onToggleYoutubeSearchBar: (Boolean) -> Unit,
    onClearRecentApps: () -> Unit,
    performanceModeEnabled: Boolean,
    onTogglePerformanceMode: (Boolean) -> Unit,
    ultraModeEnabled: Boolean,
    onToggleUltraMode: (Boolean) -> Unit,
    browserFastPerformanceMode: Boolean,
    onToggleBrowserFastPerformanceMode: (Boolean) -> Unit,
    browserAsStandaloneApp: Boolean = false,
    onToggleBrowserAsStandaloneApp: (Boolean) -> Unit = {},
    helpAppEnabled: Boolean = true,
    onToggleHelpAppEnabled: (Boolean) -> Unit = {},
    adbAppEnabled: Boolean = true,
    onToggleAdbAppEnabled: (Boolean) -> Unit = {},
    onOpenAdbTools: () -> Unit = {},
    autoKillBackgroundApps: Boolean = true,
    onToggleAutoKillBackgroundApps: (Boolean) -> Unit = {},
    updateRemindersEnabled: Boolean = true,
    onToggleUpdateReminders: (Boolean) -> Unit = {},
    splashScreenEnabled: Boolean,
    onToggleSplashScreen: (Boolean) -> Unit,
    selectedAppIconShape: TvAppIconShape,
    onSelectAppIconShape: (TvAppIconShape) -> Unit,
    liveWallpaperResolution: LiveWallpaperResolution,
    onSelectLiveWallpaperResolution: (LiveWallpaperResolution) -> Unit,
    liveWallpaperPreviewEnabled: Boolean,
    onToggleLiveWallpaperPreview: (Boolean) -> Unit,
    ambientIdleMinutes: Int,
    onSelectAmbientIdleMinutes: (Int) -> Unit,
    askWhoIsWatchingOnBoot: Boolean,
    onToggleAskWhoIsWatchingOnBoot: (Boolean) -> Unit,
    usbBootAutoBackEnabled: Boolean,
    onToggleUsbBootAutoBack: (Boolean) -> Unit,
    openRnaAtBootEnabled: Boolean,
    onToggleOpenRnaAtBoot: (Boolean) -> Unit,
    replaceGoogleAssistantEnabled: Boolean,
    onToggleReplaceGoogleAssistant: (Boolean) -> Unit,
    aiTtsEnabled: Boolean,
    onToggleAiTts: (Boolean) -> Unit,
    rnaAiAppEnabled: Boolean,
    onToggleRnaAiAppEnabled: (Boolean) -> Unit,
    onOpenRnaAiSettings: () -> Unit,
    onOpenKeyRemapper: () -> Unit,
    onOpenTriggersAndMacros: () -> Unit,
    onOpenKeyLinksEditor: () -> Unit,
    onOpenVoiceAssistant: () -> Unit,
    onOpenUpdatesDrawer: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenDevices: () -> Unit,
    onOpenRnaStudioSettings: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    sleepTimerRemainingSeconds: Int,
    onSetSleepTimerMinutes: (Int) -> Unit,
    nightWarmthIntensity: Float,
    onChangeNightWarmth: (Float) -> Unit,
    onLaunchAmbientMode: () -> Unit,
    showScreenTimeAsApp: Boolean = false,
    onToggleScreenTimeAsApp: (Boolean) -> Unit = {},
    showNowPlayingWidget: Boolean = false,
    onToggleNowPlayingWidget: (Boolean) -> Unit = {},
    homeWidgetsEnabled: Boolean = false,
    onToggleHomeWidgets: (Boolean) -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onOpenScreenTime: () -> Unit = {},
    onOpenCustomDisplay: () -> Unit = {},
    onOpenSlideshowManager: () -> Unit = {},
    isParentProfile: Boolean = false,
    onOpenParentsApp: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var imeControllerBridgeEnabled by remember {
        mutableStateOf(RnaKeyLinksRegistry.isControllerOverKeyboardImeEnabled(context))
    }
    var isTestingNetwork by remember { mutableStateOf(false) }
    var showFontPickerDialog by remember { mutableStateOf(false) }
    var downloadMbps by remember { mutableStateOf<Double?>(null) }
    var latencyMs by remember { mutableStateOf<Long?>(null) }
    var localIpAddress by remember { mutableStateOf("...") }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            localIpAddress = getDeviceLocalIpAddress()
        }
    }

    fun runSpeedTest() {
        if (isTestingNetwork) return
        isTestingNetwork = true
        scope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val pingStart = System.nanoTime()
                    val pingConn = (URL("https://www.google.com/generate_204").openConnection() as HttpURLConnection).apply {
                        connectTimeout = 4000
                        readTimeout = 4000
                    }
                    pingConn.responseCode
                    pingConn.disconnect()
                    latencyMs = ((System.nanoTime() - pingStart) / 1_000_000L).coerceAtLeast(1L)

                    val dlStart = System.nanoTime()
                    val dlConn = (URL("https://images.unsplash.com/photo-1534447677768-be436bb09401?w=2400&q=90").openConnection() as HttpURLConnection).apply {
                        connectTimeout = 6000
                        readTimeout = 6000
                        useCaches = false
                    }
                    var totalBytes = 0L
                    dlConn.inputStream.use { input ->
                        val buf = ByteArray(16 * 1024)
                        var read: Int
                        while (input.read(buf).also { read = it } != -1) totalBytes += read
                    }
                    dlConn.disconnect()
                    val elapsedSec = ((System.nanoTime() - dlStart) / 1_000_000_000.0).coerceAtLeast(0.05)
                    downloadMbps = ((totalBytes * 8.0) / elapsedSec) / 1_000_000.0
                } catch (_: Exception) {
                    latencyMs = -1L
                } finally {
                    isTestingNetwork = false
                }
            }
        }
    }

    val cpDialogShape = RoundedCornerShape(28.dp)
    val cpDialogBg = Color(0xFF141620)
    val cpRailBg = Color(0xFF1A1D2B)
    val cpTileBg = Color(0xFF1E2130)
    val cpBorder = Color(0x33FFFFFF)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE005070D))
                .testTag("tv_rna_settings_dialog"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.88f)
                    .clip(cpDialogShape)
                    .background(cpDialogBg)
                    .border(1.dp, cpBorder, cpDialogShape)
            ) {
                // Left Sidebar (Unified M3 Tonal Rail, Flat GPU-Fast)
                Column(
                    modifier = Modifier
                        .width(252.dp)
                        .fillMaxHeight()
                        .background(cpRailBg)
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(CyanPrimary.copy(alpha = 0.18f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = null,
                                        tint = CyanPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = "Control Panel",
                                    color = Color.White,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            var closeFocused by remember { mutableStateOf(false) }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (closeFocused) Color.White else Color(0xFF222534))
                                    .border(
                                        width = if (closeFocused) 2.dp else 1.dp,
                                        color = if (closeFocused) Color.White else Color(0x38FFFFFF),
                                        shape = CircleShape
                                    )
                                    .onFocusChanged { closeFocused = it.isFocused }
                                    .clickable { onDismiss() }
                                    .testTag("tv_rna_settings_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = if (closeFocused) Color(0xFF12131A) else Color(0xFFE4E1E9),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color(0x22FFFFFF))
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ControlPanelTab.entries.forEach { tab ->
                                val isSel = selectedTab == tab
                                var tabFocused by remember { mutableStateOf(false) }
                                val tabShape = RoundedCornerShape(16.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(tabShape)
                                        .background(
                                            when {
                                                tabFocused -> Color.White
                                                isSel -> tab.accent.copy(alpha = 0.16f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .border(
                                            width = if (tabFocused) 2.dp else if (isSel) 1.dp else 0.dp,
                                            color = when {
                                                tabFocused -> Color.White
                                                isSel -> tab.accent.copy(alpha = 0.45f)
                                                else -> Color.Transparent
                                            },
                                            shape = tabShape
                                        )
                                        .onFocusChanged { tabFocused = it.isFocused }
                                        .clickable {
                                            selectedTab = tab
                                            onTabChanged(tab)
                                        }
                                        .padding(horizontal = 12.dp)
                                        .testTag("control_tab_${tab.name.lowercase()}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    tabFocused -> Color(0xFF12131A).copy(alpha = 0.10f)
                                                    isSel -> tab.accent.copy(alpha = 0.22f)
                                                    else -> Color(0xFF222534)
                                                }
                                            )
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = null,
                                            tint = when {
                                                tabFocused -> Color(0xFF12131A)
                                                isSel -> tab.accent
                                                else -> Color(0xFFA0A5BA)
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = tab.title,
                                        color = when {
                                            tabFocused -> Color(0xFF12131A)
                                            isSel -> Color.White
                                            else -> Color(0xFFB4B9CE)
                                        },
                                        fontFamily = BodyFontFamily,
                                        fontWeight = if (isSel || tabFocused) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "RNA. TV  v${com.frostysys.BuildConfig.VERSION_NAME}",
                        color = Color(0xFF7B829C),
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                // Hairline Divider
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(Color(0x22FFFFFF))
                )

                // Right Content Pane
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 28.dp, vertical = 22.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(selectedTab.accent.copy(alpha = 0.18f))
                                .border(1.dp, selectedTab.accent.copy(alpha = 0.40f), CircleShape)
                        ) {
                            Icon(
                                imageVector = selectedTab.icon,
                                contentDescription = null,
                                tint = selectedTab.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = selectedTab.title,
                            color = Color.White,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0x20FFFFFF))
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    when (selectedTab) {
                        ControlPanelTab.HOME_LAYOUT -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                            item {
                                val currentFont = AppFontManager.selectedOption
                                val currentFontFamily = remember(currentFont.id) {
                                    AppFontManager.getPreviewFontFamily(currentFont)
                                }
                                var fontFocused by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .ultraGpuFocusScale(fontFocused, 1.02f)
                                        .height(58.dp)
                                        .clip(LiteCardShape)
                                        .background(if (fontFocused) CyanPrimary else LiteBg)
                                        .border(
                                            width = if (fontFocused) 1.5.dp else 1.dp,
                                            color = if (fontFocused) Color.White else LiteBorder,
                                            shape = LiteCardShape
                                        )
                                        .onFocusChanged { fontFocused = it.isFocused }
                                        .clickable { showFontPickerDialog = true }
                                        .padding(horizontal = 14.dp)
                                        .testTag("tv_home_settings_font_btn"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.TextFields,
                                            contentDescription = null,
                                            tint = if (fontFocused) LiteTextDark else CyanPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Font",
                                            color = if (fontFocused) LiteTextDark else LiteTextPrimary,
                                            fontFamily = BodyFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp
                                        )
                                    }
                                    Text(
                                        text = currentFont.displayName,
                                        color = if (fontFocused) LiteTextDark else CyanPrimary,
                                        fontFamily = currentFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LiteToggleTile(
                                        title = "Single-Row Apps",
                                        icon = Icons.Default.ViewCarousel,
                                        checked = singleRowHomeApps,
                                        accent = CyanPrimary,
                                        onToggle = onToggleSingleRowHomeApps,
                                        modifier = Modifier.weight(1f).testTag("toggle_single_row_home_apps")
                                    )
                                    LiteToggleTile(
                                        title = "Recent Apps Row",
                                        icon = Icons.Default.History,
                                        checked = showRecentAppsRow,
                                        accent = VioletSecondary,
                                        onToggle = onToggleRecentAppsRow,
                                        modifier = Modifier.weight(1f).testTag("toggle_recent_apps_row")
                                    )
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LiteToggleTile(
                                        title = "Ask Profile on Boot",
                                        icon = Icons.Default.AccountCircle,
                                        checked = askWhoIsWatchingOnBoot,
                                        accent = CyanPrimary,
                                        onToggle = onToggleAskWhoIsWatchingOnBoot,
                                        modifier = Modifier.weight(1f).testTag("toggle_who_is_watching_boot")
                                    )
                                    LiteToggleTile(
                                        title = "Startup Splash Screen",
                                        icon = Icons.Default.AutoAwesomeMotion,
                                        checked = splashScreenEnabled,
                                        accent = AmberAccent,
                                        onToggle = onToggleSplashScreen,
                                        modifier = Modifier.weight(1f).testTag("toggle_splash_screen")
                                    )
                                }
                            }
                            item {
                                LiteToggleTile(
                                    title = "YouTube Search Bar",
                                    icon = Icons.Default.PlayCircleOutline,
                                    checked = showYoutubeSearchBar,
                                    accent = Color(0xFFFF3B3B),
                                    onToggle = onToggleYoutubeSearchBar,
                                    modifier = Modifier.fillMaxWidth().testTag("toggle_youtube_search_bar")
                                )
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LiteToggleTile(
                                        title = "Now Playing Widget",
                                        icon = Icons.Default.MusicNote,
                                        checked = showNowPlayingWidget,
                                        accent = CyanPrimary,
                                        onToggle = onToggleNowPlayingWidget,
                                        modifier = Modifier.weight(1f).testTag("toggle_now_playing_widget")
                                    )
                                    LiteToggleTile(
                                        title = "Home Widgets",
                                        icon = Icons.Default.Widgets,
                                        checked = homeWidgetsEnabled,
                                        accent = VioletSecondary,
                                        onToggle = onToggleHomeWidgets,
                                        modifier = Modifier.weight(1f).testTag("toggle_home_widgets")
                                    )
                                }
                            }
                            item {
                                LiteToggleTile(
                                    title = "Screen Time in Apps",
                                    icon = Icons.Default.HourglassTop,
                                    checked = showScreenTimeAsApp,
                                    accent = AmberAccent,
                                    onToggle = onToggleScreenTimeAsApp,
                                    modifier = Modifier.fillMaxWidth().testTag("toggle_screen_time_app")
                                )
                            }
                            item {
                                var isDefaultLauncherActive by remember {
                                    val p = context.getSharedPreferences(RnaHomeInterceptorService.PREFS_NAME, Context.MODE_PRIVATE)
                                    mutableStateOf(p.getBoolean(RnaHomeInterceptorService.KEY_INTERCEPT_HOME, true))
                                }
                                LiteToggleTile(
                                    title = "Set RNA. TV as Default Launcher",
                                    icon = Icons.Default.Tv,
                                    checked = isDefaultLauncherActive,
                                    accent = CyanPrimary,
                                    onToggle = { next ->
                                        isDefaultLauncherActive = next
                                        context.getSharedPreferences(RnaHomeInterceptorService.PREFS_NAME, Context.MODE_PRIVATE)
                                            .edit().putBoolean(RnaHomeInterceptorService.KEY_INTERCEPT_HOME, next).apply()
                                        if (next && RnaAdbEngine.isConnected) {
                                            scope.launch { RnaAdbEngine.killStockLaunchersViaAdb(context) }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("toggle_set_rna_default_launcher")
                                )
                            }
                            item {
                                val adbConnState by RnaAdbEngine.connectionState.collectAsState()
                                val adbReady = adbConnState.status == AdbConnectionStatus.CONNECTED
                                var forceReplace by remember { mutableStateOf(RnaAdbEngine.isForceReplaceLauncherEnabled(context)) }
                                LiteToggleTile(
                                    title = "Force Replace Stock Launcher (ADB)",
                                    icon = Icons.Default.Android,
                                    checked = forceReplace,
                                    accent = EmeraldSuccess,
                                    onToggle = { next ->
                                        if (!adbReady) {
                                            Toast.makeText(context, "Connect ADB Tools first", Toast.LENGTH_SHORT).show()
                                            return@LiteToggleTile
                                        }
                                        scope.launch {
                                            val res = if (next) RnaAdbEngine.forceReplaceStockLauncher(context) else RnaAdbEngine.restoreStockTvHome(context)
                                            if (res.success) {
                                                forceReplace = next
                                                Toast.makeText(context, if (next) "Stock launcher disabled via ADB" else "Stock launcher restored", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, res.error.ifBlank { "ADB failed" }, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("toggle_adb_force_replace_launcher")
                                )
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LiteToggleTile(
                                        title = "Open RNA TV at Boot",
                                        icon = Icons.Default.Launch,
                                        checked = openRnaAtBootEnabled,
                                        accent = AmberAccent,
                                        onToggle = onToggleOpenRnaAtBoot,
                                        modifier = Modifier.weight(1f).testTag("toggle_open_rna_at_boot")
                                    )
                                    LiteToggleTile(
                                        title = "USB Boot Auto-Back",
                                        icon = Icons.Default.Usb,
                                        checked = usbBootAutoBackEnabled,
                                        accent = EmeraldSuccess,
                                        onToggle = onToggleUsbBootAutoBack,
                                        modifier = Modifier.weight(1f).testTag("toggle_usb_boot_auto_back")
                                    )
                                }
                            }
                        }
                    }

                    ControlPanelTab.ICON_SHAPES -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier.fillMaxSize().testTag("tv_settings_app_icon_shapes_row"),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(TvAppIconShape.entries, key = { _, s -> s.id }) { _, shapeOpt ->
                                val isSel = selectedAppIconShape == shapeOpt
                                var focused by remember { mutableStateOf(false) }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(66.dp)
                                        .clip(LiteCardShape)
                                        .background(
                                            when {
                                                focused -> VioletSecondary
                                                isSel -> LiteSurfaceAlt
                                                else -> LiteBg
                                            }
                                        )
                                        .border(
                                            width = if (focused || isSel) 2.dp else 1.dp,
                                            color = if (focused) Color.White else if (isSel) CyanPrimary else LiteBorder,
                                            shape = LiteCardShape
                                        )
                                        .onFocusChanged { focused = it.isFocused }
                                        .clickable { onSelectAppIconShape(shapeOpt) }
                                        .testTag("icon_shape_chip_${shapeOpt.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (isSel) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = if (focused) LiteTextDark else CyanPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = shapeOpt.label,
                                            color = if (focused) LiteTextDark else LiteTextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ControlPanelTab.WALLPAPERS_AMBIENT -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                LiteToggleTile(
                                    title = "Live Wallpaper Previews",
                                    icon = Icons.Default.PlayCircleOutline,
                                    checked = liveWallpaperPreviewEnabled,
                                    accent = EmeraldSuccess,
                                    onToggle = onToggleLiveWallpaperPreview,
                                    modifier = Modifier.fillMaxWidth().testTag("toggle_live_wallpaper_preview")
                                )
                            }
                            item {
                                LiteChipRowSection(
                                    title = "Live Wallpaper Resolution",
                                    accent = EmeraldSuccess,
                                    options = LiveWallpaperResolution.entries.map { it.label to (liveWallpaperResolution == it) },
                                    onSelect = { idx -> onSelectLiveWallpaperResolution(LiveWallpaperResolution.entries[idx]) }
                                )
                            }
                            item {
                                val idleOptions = listOf(0, 1, 3, 5, 10, 15, 20, 25, 30)
                                LiteChipRowSection(
                                    title = "Ambient Idle Timer",
                                    accent = CyanPrimary,
                                    options = idleOptions.map { (if (it == 0) "Off" else "${it}m") to (ambientIdleMinutes == it) },
                                    onSelect = { idx -> onSelectAmbientIdleMinutes(idleOptions[idx]) }
                                )
                            }
                            item {
                                val warmthPresets = listOf(0f to "Off", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%")
                                LiteChipRowSection(
                                    title = "Night Warmth",
                                    accent = AmberAccent,
                                    options = warmthPresets.map { (lvl, lbl) -> lbl to (kotlin.math.abs(nightWarmthIntensity - lvl) < 0.08f) },
                                    onSelect = { idx -> onChangeNightWarmth(warmthPresets[idx].first) }
                                )
                            }
                            item {
                                val sleepPresets = listOf(0 to "Off", 15 to "15m", 30 to "30m", 60 to "60m")
                                val activeMins = sleepTimerRemainingSeconds / 60
                                LiteChipRowSection(
                                    title = "Sleep Timer",
                                    accent = VioletSecondary,
                                    options = sleepPresets.map { (mins, lbl) ->
                                        lbl to ((mins == 0 && sleepTimerRemainingSeconds == 0) || (mins > 0 && activeMins in (mins - 5)..mins))
                                    },
                                    onSelect = { idx -> onSetSleepTimerMinutes(sleepPresets[idx].first) }
                                )
                            }
                        }
                    }

                    ControlPanelTab.AI_SYSTEM -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LiteToggleTile(
                                        title = "Ultra Performance",
                                        icon = Icons.Default.Bolt,
                                        checked = ultraModeEnabled,
                                        accent = EmeraldSuccess,
                                        onToggle = onToggleUltraMode,
                                        modifier = Modifier.weight(1f).testTag("toggle_ultra_mode")
                                    )
                                    LiteToggleTile(
                                        title = "Performance",
                                        icon = Icons.Default.Speed,
                                        checked = performanceModeEnabled,
                                        accent = CyanPrimary,
                                        onToggle = onTogglePerformanceMode,
                                        modifier = Modifier.weight(1f).testTag("toggle_performance_mode")
                                    )
                                }
                            }
                            item {
                                var showUltraSettings by remember { mutableStateOf(true) }
                                var ultraAnims by remember { mutableStateOf(TvPerformanceMode.isUltraAnimationsEnabled) }
                                var ultraSolidBg by remember { mutableStateOf(TvPerformanceMode.isUltraSolidBackdrop) }
                                var ultraLowMem by remember { mutableStateOf(TvPerformanceMode.isUltraLowMemBitmaps) }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(LiteCardShape)
                                        .background(LiteBg)
                                        .border(1.dp, EmeraldSuccess.copy(alpha = 0.45f), LiteCardShape)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    var headerFocused by remember { mutableStateOf(false) }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (headerFocused) EmeraldSuccess else LiteSurfaceAlt)
                                            .border(
                                                width = if (headerFocused) 1.5.dp else 1.dp,
                                                color = if (headerFocused) Color.White else LiteBorder,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .onFocusChanged { headerFocused = it.isFocused }
                                            .clickable { showUltraSettings = !showUltraSettings }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("control_panel_ultra_settings_btn"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Tune,
                                                contentDescription = "Ultra Settings",
                                                tint = if (headerFocused) LiteTextDark else EmeraldSuccess,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Ultra Settings",
                                                color = if (headerFocused) LiteTextDark else LiteTextPrimary,
                                                fontFamily = DisplayFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp
                                            )
                                        }
                                        Text(
                                            text = if (showUltraSettings) "HIDE" else "OPEN",
                                            color = if (headerFocused) LiteTextDark else EmeraldSuccess,
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                    if (showUltraSettings) {
                                        LiteToggleTile(
                                            title = "Ultra Optimized Animations (GPU 90ms)",
                                            icon = Icons.Default.AutoAwesome,
                                            checked = ultraAnims,
                                            accent = EmeraldSuccess,
                                            onToggle = { next ->
                                                ultraAnims = next
                                                TvPerformanceMode.setUltraAnimationsEnabled(context, next)
                                            },
                                            modifier = Modifier.fillMaxWidth().testTag("toggle_ultra_optimized_animations")
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            LiteToggleTile(
                                                title = "Pure Solid Backdrop",
                                                icon = Icons.Default.Wallpaper,
                                                checked = ultraSolidBg,
                                                accent = CyanPrimary,
                                                onToggle = { next ->
                                                    ultraSolidBg = next
                                                    TvPerformanceMode.setUltraSolidBackdrop(context, next)
                                                },
                                                modifier = Modifier.weight(1f).testTag("toggle_ultra_solid_backdrop")
                                            )
                                            LiteToggleTile(
                                                title = "Low-RAM Bitmaps",
                                                icon = Icons.Default.Memory,
                                                checked = ultraLowMem,
                                                accent = AmberAccent,
                                                onToggle = { next ->
                                                    ultraLowMem = next
                                                    TvPerformanceMode.setUltraLowMemBitmaps(context, next)
                                                },
                                                modifier = Modifier.weight(1f).testTag("toggle_ultra_low_mem_bitmaps")
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LiteToggleTile(
                                        title = "Browser Fast Mode",
                                        icon = Icons.Default.FlashOn,
                                        checked = browserFastPerformanceMode,
                                        accent = CyanPrimary,
                                        onToggle = onToggleBrowserFastPerformanceMode,
                                        modifier = Modifier.weight(1f).testTag("toggle_browser_fast_mode")
                                    )
                                    LiteToggleTile(
                                        title = "Browser as Standalone App",
                                        icon = Icons.Default.Language,
                                        checked = browserAsStandaloneApp,
                                        accent = EmeraldSuccess,
                                        onToggle = onToggleBrowserAsStandaloneApp,
                                        modifier = Modifier.weight(1f).testTag("toggle_browser_standalone_app")
                                    )
                                }
                            }
                            item {
                                var isCleaningRam by remember { mutableStateOf(false) }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LiteToggleTile(
                                        title = "Auto-Kill Closed Apps (ADB)",
                                        icon = Icons.Default.CleaningServices,
                                        checked = autoKillBackgroundApps,
                                        accent = AmberAccent,
                                        onToggle = { next ->
                                            onToggleAutoKillBackgroundApps(next)
                                            if (next && RnaAdbEngine.isConnected) {
                                                scope.launch {
                                                    TvResourceOptimizer.killUnusedAppsViaAdb(context, activeForegroundPackage = null, trimCaches = false)
                                                }
                                            } else if (next) {
                                                Toast.makeText(context, "Connect ADB Tools first", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.weight(1f).testTag("toggle_auto_kill_bg_apps")
                                    )
                                    LiteFlatButton(
                                        text = if (isCleaningRam) "Stopping..." else "Kill Unused Apps (ADB)",
                                        icon = Icons.Default.Memory,
                                        accent = EmeraldSuccess,
                                        onClick = {
                                            if (!isCleaningRam) {
                                                isCleaningRam = true
                                                scope.launch {
                                                    val report = TvResourceOptimizer.killUnusedAppsViaAdb(context, activeForegroundPackage = null, trimCaches = true)
                                                    isCleaningRam = false
                                                    val msg = if (!report.adbConnected) {
                                                        "Connect ADB Tools first"
                                                    } else {
                                                        "Stopped ${report.killedPackageCount} apps • ${report.availableRamMb} MB free"
                                                    }
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).testTag("btn_free_tv_ram_now")
                                    )
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LiteToggleTile(
                                        title = "ADB Tools in Apps",
                                        icon = Icons.Default.Terminal,
                                        checked = adbAppEnabled,
                                        accent = EmeraldSuccess,
                                        onToggle = onToggleAdbAppEnabled,
                                        modifier = Modifier.weight(1f).testTag("toggle_adb_app_enabled")
                                    )
                                    LiteToggleTile(
                                        title = "Help App in Apps",
                                        icon = Icons.Default.HelpOutline,
                                        checked = helpAppEnabled,
                                        accent = EmeraldSuccess,
                                        onToggle = onToggleHelpAppEnabled,
                                        modifier = Modifier.weight(1f).testTag("toggle_help_app_enabled")
                                    )
                                }
                            }
                            item {
                                LiteToggleTile(
                                    title = "Update Reminders",
                                    icon = Icons.Default.NotificationsActive,
                                    checked = updateRemindersEnabled,
                                    accent = CyanPrimary,
                                    onToggle = onToggleUpdateReminders,
                                    modifier = Modifier.fillMaxWidth().testTag("toggle_update_reminders")
                                )
                            }
                            item {
                                LiteToggleTile(
                                    title = "RNA Keyboard IME Bridge",
                                    icon = Icons.Default.Keyboard,
                                    checked = imeControllerBridgeEnabled,
                                    accent = VioletSecondary,
                                    onToggle = { next ->
                                        imeControllerBridgeEnabled = next
                                        RnaKeyLinksRegistry.setControllerOverKeyboardImeEnabled(context, next)
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("tv_settings_ime_controller_bridge_row")
                                )
                            }
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(LiteCardShape)
                                        .background(LiteBg)
                                        .border(1.dp, LiteBorder, LiteCardShape)
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = when {
                                                isTestingNetwork -> "Testing..."
                                                downloadMbps != null -> String.format(Locale.US, "%.1f Mbps • %d ms", downloadMbps, latencyMs ?: 0L)
                                                else -> "IP: $localIpAddress"
                                            },
                                            color = CyanPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    LiteFlatButton(
                                        text = if (isTestingNetwork) "Testing..." else "Speed Test",
                                        icon = Icons.Default.Speed,
                                        accent = CyanPrimary,
                                        onClick = { runSpeedTest() },
                                        modifier = Modifier.testTag("control_panel_run_speed_test_btn")
                                    )
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LiteToggleTile(
                                        title = "RNA. AI App",
                                        icon = Icons.Default.AutoAwesome,
                                        checked = rnaAiAppEnabled,
                                        accent = CyanPrimary,
                                        onToggle = onToggleRnaAiAppEnabled,
                                        modifier = Modifier.weight(1f).testTag("toggle_rna_ai_app")
                                    )
                                    LiteToggleTile(
                                        title = "AI Voice Readout",
                                        icon = Icons.Default.RecordVoiceOver,
                                        checked = aiTtsEnabled,
                                        accent = VioletSecondary,
                                        onToggle = onToggleAiTts,
                                        modifier = Modifier.weight(1f).testTag("toggle_ai_tts")
                                    )
                                }
                            }
                            item {
                                LiteToggleTile(
                                    title = "Replace Google Assistant",
                                    icon = Icons.Default.Mic,
                                    checked = replaceGoogleAssistantEnabled,
                                    accent = AmberAccent,
                                    onToggle = { next ->
                                        onToggleReplaceGoogleAssistant(next)
                                        if (next && !RnaHomeInterceptorService.isAccessibilityServiceEnabled(context)) {
                                            Toast.makeText(context, "Enable RNA. TV Accessibility Service", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("toggle_replace_google_assistant")
                                )
                            }
                            item {
                                ControlPanelAiRouterSection(context = context)
                            }
                        }
                    }

                    ControlPanelTab.FUNCTIONS -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item { LiteFnCard("ADB Tools", Icons.Default.Terminal, EmeraldSuccess, onOpenAdbTools, Modifier.testTag("btn_open_adb_tools_from_hub")) }
                            item { LiteFnCard("Screen Time", Icons.Default.BarChart, CyanPrimary, onOpenScreenTime, Modifier.testTag("btn_open_screen_time_from_hub")) }
                            item { LiteFnCard("Display & DPI", Icons.Default.AspectRatio, VioletSecondary, onOpenCustomDisplay, Modifier.testTag("btn_open_custom_display_from_hub")) }
                            item { LiteFnCard("Backup & Restore", Icons.Default.Backup, EmeraldSuccess, onOpenBackupRestore, Modifier.testTag("btn_open_backup_restore_from_hub")) }
                            item { LiteFnCard("Photo Slideshow", Icons.Default.PhotoLibrary, AmberAccent, onOpenSlideshowManager, Modifier.testTag("btn_open_slideshow_from_hub")) }
                            if (isParentProfile) {
                                item { LiteFnCard("Parental Controls", Icons.Default.Shield, CoralAccent, onOpenParentsApp, Modifier.testTag("btn_open_parents_from_hub")) }
                            }
                            item { LiteFnCard("Triggers & Macros", Icons.Default.FlashOn, AmberAccent, onOpenTriggersAndMacros, Modifier.testTag("btn_open_triggers_macros_from_hub")) }
                            item { LiteFnCard(if (com.frostysys.BuildConfig.IS_FDROID) "Updates" else "Updates & Apps", Icons.Default.SystemUpdateAlt, EmeraldSuccess, onOpenUpdatesDrawer, Modifier.testTag("power_hub_updates_button")) }
                            item { LiteFnCard("Button Remapper", Icons.Default.SettingsRemote, CyanPrimary, onOpenKeyRemapper, Modifier.testTag("btn_open_remapper_from_hub")) }
                            item { LiteFnCard("Key Link Editor", Icons.Default.SportsEsports, VioletSecondary, onOpenKeyLinksEditor, Modifier.testTag("btn_open_key_links_from_hub")) }
                            item { LiteFnCard("RNA TV Keyboard", Icons.Default.Keyboard, AmberAccent, { com.frostysys.RnaTvKeyboardBridge.openStandaloneSettings(context) }, Modifier.testTag("btn_select_rna_ime")) }
                            item { LiteFnCard("Wallpapers", Icons.Default.Wallpaper, CyanPrimary, onOpenWallpapers, Modifier.testTag("power_hub_wallpapers_button")) }
                            item { LiteFnCard("Ambient Mode", Icons.Default.Tv, VioletSecondary, onLaunchAmbientMode, Modifier.testTag("power_hub_ambient_button")) }
                            item { LiteFnCard("Devices & Remote", Icons.Default.Devices, EmeraldSuccess, onOpenDevices, Modifier.testTag("power_hub_devices_button")) }
                            item { LiteFnCard("Voice AI", Icons.Default.GraphicEq, AmberAccent, onOpenVoiceAssistant, Modifier.testTag("btn_open_voice_ai_from_hub")) }
                            item { LiteFnCard("RNA AI Settings", Icons.Default.AutoAwesome, CyanPrimary, onOpenRnaAiSettings, Modifier.testTag("btn_open_rna_ai_settings_from_hub")) }
                            item { LiteFnCard("Studio Settings", Icons.Default.Edit, VioletSecondary, onOpenRnaStudioSettings, Modifier.testTag("power_hub_studio_button")) }
                            item { LiteFnCard("Android Settings", Icons.Default.Settings, CyanPrimary, { launchNormalAndroidSettings(context) }, Modifier.testTag("power_hub_android_settings_button")) }
                            item { LiteFnCard("Setup Wizard", Icons.Default.RestartAlt, EmeraldSuccess, onOpenSetupWizard, Modifier.testTag("power_hub_setup_wizard_button")) }
                            item { LiteFnCard("Clear Recent Apps", Icons.Default.DeleteSweep, CoralAccent, onClearRecentApps, Modifier.testTag("btn_clear_recent_apps")) }
                        }
                    }
                }
            }
        }
    }
    }

    if (showFontPickerDialog) {
        AppFontPickerDialog(
            isTv = true,
            isDarkTheme = true,
            onDismiss = { showFontPickerDialog = false }
        )
    }
}

@Composable
private fun LiteToggleTile(
    title: String,
    icon: ImageVector,
    checked: Boolean,
    accent: Color,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val tileShape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .ultraGpuFocusScale(focused, 1.02f)
            .height(62.dp)
            .clip(tileShape)
            .background(if (focused) Color.White else Color(0xFF1E2130))
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = when {
                    focused -> Color.White
                    checked -> accent.copy(alpha = 0.40f)
                    else -> Color(0x28FFFFFF)
                },
                shape = tileShape
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable { onToggle(!checked) }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            focused -> Color(0xFF12131A).copy(alpha = 0.10f)
                            checked -> accent.copy(alpha = 0.18f)
                            else -> Color(0xFF282C3E)
                        }
                    )
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = when {
                        focused -> Color(0xFF12131A)
                        checked -> accent
                        else -> Color(0xFF9EA4BA)
                    },
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                color = if (focused) Color(0xFF12131A) else Color.White,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(
                    when {
                        focused -> Color(0xFF12131A)
                        checked -> accent
                        else -> Color(0xFF2A2E40)
                    }
                )
                .padding(horizontal = 11.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (checked) "ON" else "OFF",
                color = when {
                    focused -> Color.White
                    checked -> Color(0xFF12131A)
                    else -> Color(0xFF9EA4BA)
                },
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun LiteChipRowSection(
    title: String,
    accent: Color,
    options: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit
) {
    val sectionShape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(sectionShape)
            .background(Color(0xFF1E2130))
            .border(1.dp, Color(0x28FFFFFF), sectionShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            color = Color.White,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEachIndexed { idx, (label, selected) ->
                var focused by remember { mutableStateOf(false) }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            when {
                                focused -> Color.White
                                selected -> accent
                                else -> Color(0xFF282C3E)
                            }
                        )
                        .border(
                            width = if (focused) 2.dp else 1.dp,
                            color = if (focused || selected) Color.White else Color(0x28FFFFFF),
                            shape = RoundedCornerShape(50)
                        )
                        .onFocusChanged { focused = it.isFocused }
                        .clickable { onSelect(idx) }
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = label,
                        color = if (focused || selected) Color(0xFF12131A) else Color(0xFFE4E1E9),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun LiteFnCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .ultraGpuFocusScale(focused, 1.025f)
            .fillMaxWidth()
            .height(68.dp)
            .clip(cardShape)
            .background(if (focused) Color.White else Color(0xFF1E2130))
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) Color.White else Color(0x28FFFFFF),
                shape = cardShape
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (focused) Color(0xFF12131A).copy(alpha = 0.10f)
                    else accent.copy(alpha = 0.18f)
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (focused) Color(0xFF12131A) else accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Text(
            text = title,
            color = if (focused) Color(0xFF12131A) else Color.White,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
