package com.frostysys.ui.tv

import android.Manifest
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.media.AudioManager
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.KeyEvent
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.RestartAlt
import com.frostysys.ui.theme.AppFontManager
import com.frostysys.ui.theme.AppFontPickerDialog
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsInputComposite
import androidx.compose.material.icons.filled.SettingsInputHdmi
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.frostysys.BuildConfig
import com.frostysys.R
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.frostysys.RnaFileExplorerActivity
import com.frostysys.RnaHomeInterceptorService
import com.frostysys.RnaTvInputMethodService
import com.frostysys.data.TvAppCustomEntity
import com.frostysys.data.model.RnaApp
import com.frostysys.ui.theme.AmberAccent
import com.frostysys.ui.theme.BodyFontFamily
import com.frostysys.ui.theme.CoralAccent
import com.frostysys.ui.theme.CyanPrimary
import com.frostysys.ui.theme.DisplayFontFamily
import com.frostysys.ui.theme.EmeraldSuccess
import com.frostysys.ui.theme.MonoFontFamily
import com.frostysys.ui.theme.VioletSecondary
import com.frostysys.ui.wizard.decodeDataUriToImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

const val KEY_SPLASH_SCREEN_ENABLED = "tv_splash_screen_enabled"
const val KEY_YOUTUBE_SEARCH_BAR_ENABLED = "show_youtube_search_bar_on_home"
const val RNA_FILE_EXPLORER_PACKAGE_NAME = "com.rna.fileexplorer"
const val RNA_FILE_EXPLORER_UNIQUE_KEY = "builtin_rna_file_explorer"

object ControlPanelReturnState {
    @Volatile
    var returnToFunctionsFromStudio: Boolean = false
}

/**
 * Crash-proof FocusRequester extension that never throws IllegalStateException
 * when a target node is not yet composed or scrolled off-screen.
 */
internal fun FocusRequester.safeRequestFocus(): Boolean {
    return try {
        requestFocus()
        true
    } catch (_: Throwable) {
        false
    }
}

/**
 * Pre-decoded Native App Model & Singleton RAM Cache so all Home Screen and All Apps
 * icons and 16:9 Android TV banners remain permanently in memory and render on Frame 1.
 */
internal data class LoadedNativeApp(
    val packageName: String,
    val label: String,
    val drawable: Drawable?,
    val bitmap: ImageBitmap?,
    val systemLastTimeUsed: Long,
    val bannerDrawable: Drawable? = null,
    val bannerBitmap: ImageBitmap? = null
)

internal object TvAppRamCache {
    @Volatile
    var loadedNativeApps: List<LoadedNativeApp> = emptyList()
    val iconBitmaps = ConcurrentHashMap<String, ImageBitmap>()
    val bannerBitmaps = ConcurrentHashMap<String, ImageBitmap>()
}

/**
 * Lightweight disk cache for ALL installed apps (Favorites + All Apps) metadata & PNG icons
 * so both Home Favorites and the Apps Drawer hydrate synchronously on Frame 1 before Android's
 * full PackageManager scan finishes.
 */
internal object FavoriteAppsDiskCache {
    private const val PREFS_NAME = "rna_fav_apps_fast_cache_v1"
    private const val KEY_META_JSON = "all_apps_meta_json_v2"
    private const val KEY_LEGACY_META_JSON = "fav_apps_meta_json"

    private fun iconDir(context: Context): File =
        File(context.filesDir, "fav_icons_cache").apply { if (!exists()) mkdirs() }

    private fun safeFileName(pkg: String): String =
        pkg.replace(Regex("[^a-zA-Z0-9._-]"), "_")

    fun hydrateSynchronously(context: Context): List<LoadedNativeApp> {
        if (TvAppRamCache.loadedNativeApps.isNotEmpty()) return TvAppRamCache.loadedNativeApps
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_META_JSON, null)
                ?: prefs.getString(KEY_LEGACY_META_JSON, null)
                ?: return emptyList()
            val arr = JSONArray(raw)
            val dir = iconDir(context)
            val decodeOpts = android.graphics.BitmapFactory.Options().apply {
                inPreferredConfig = if (TvPerformanceMode.isUltraMode && TvPerformanceMode.isUltraLowMemBitmaps) {
                    android.graphics.Bitmap.Config.RGB_565
                } else {
                    android.graphics.Bitmap.Config.ARGB_8888
                }
            }
            val result = mutableListOf<LoadedNativeApp>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val pkg = obj.optString("pkg", "").trim()
                val label = obj.optString("label", "").trim()
                if (pkg.isEmpty() || label.isEmpty()) continue
                val lastUsed = obj.optLong("lastUsed", 0L)
                val safeName = safeFileName(pkg)

                val iconBmp = TvAppRamCache.iconBitmaps[pkg] ?: run {
                    val f = File(dir, "$safeName.png")
                    if (f.exists() && f.length() > 64L) {
                        android.graphics.BitmapFactory.decodeFile(f.absolutePath, decodeOpts)
                            ?.asImageBitmap()
                            ?.also { TvAppRamCache.iconBitmaps[pkg] = it }
                    } else null
                }
                val bannerBmp = TvAppRamCache.bannerBitmaps[pkg] ?: run {
                    val bf = File(dir, "${safeName}_banner.png")
                    if (bf.exists() && bf.length() > 64L) {
                        android.graphics.BitmapFactory.decodeFile(bf.absolutePath, decodeOpts)
                            ?.asImageBitmap()
                            ?.also { TvAppRamCache.bannerBitmaps[pkg] = it }
                    } else null
                }
                result.add(
                    LoadedNativeApp(
                        packageName = pkg,
                        label = label,
                        drawable = null,
                        bitmap = iconBmp,
                        systemLastTimeUsed = lastUsed,
                        bannerDrawable = null,
                        bannerBitmap = bannerBmp
                    )
                )
            }
            if (result.isNotEmpty()) {
                TvAppRamCache.loadedNativeApps = result
            }
            result
        }.getOrDefault(emptyList())
    }

    fun persistFavoritesSnapshot(
        context: Context,
        nativeApps: List<LoadedNativeApp>,
        @Suppress("UNUSED_PARAMETER") favoritePackages: Set<String>
    ) {
        runCatching {
            val dir = iconDir(context)
            val arr = JSONArray()
            val validFileNames = HashSet<String>(nativeApps.size * 2)
            nativeApps.forEach { app ->
                arr.put(
                    JSONObject().apply {
                        put("pkg", app.packageName)
                        put("label", app.label)
                        put("lastUsed", app.systemLastTimeUsed)
                    }
                )
                val safeName = safeFileName(app.packageName)
                val iconFileName = "$safeName.png"
                val bannerFileName = "${safeName}_banner.png"
                validFileNames.add(iconFileName)
                validFileNames.add(bannerFileName)

                val iconFile = File(dir, iconFileName)
                if (!iconFile.exists() || iconFile.length() < 64L) {
                    app.bitmap?.let { imgBmp ->
                        runCatching {
                            val androidBmp = imgBmp.asAndroidBitmap()
                            FileOutputStream(iconFile).use { fos ->
                                androidBmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 88, fos)
                            }
                        }
                    }
                }
                val bannerFile = File(dir, bannerFileName)
                if (!bannerFile.exists() || bannerFile.length() < 64L) {
                    app.bannerBitmap?.let { bannerImg ->
                        runCatching {
                            val androidBmp = bannerImg.asAndroidBitmap()
                            FileOutputStream(bannerFile).use { fos ->
                                androidBmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 84, fos)
                            }
                        }
                    }
                }
            }
            // Prune stale icon files for uninstalled apps so disk cache stays lean
            dir.listFiles()?.forEach { file ->
                if (file.name !in validFileNames) {
                    runCatching { file.delete() }
                }
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_META_JSON, arr.toString())
                .remove(KEY_LEGACY_META_JSON)
                .apply()
        }
    }
}

/**
 * Renders an Android [Drawable] (including [android.graphics.drawable.AdaptiveIconDrawable])
 * as a full-bleed square [ImageBitmap] without the system circular/squircle adaptive icon mask,
 * so any of the 19 custom app icon shapes (Star, Hexagon, Diamond, Heart, Shield, etc.)
 * clips the icon cleanly edge-to-edge without a circle border inside the shape.
 */
internal fun renderFullBleedAppIconBitmap(drawable: Drawable, sizePx: Int = 144): ImageBitmap {
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
        drawable is android.graphics.drawable.AdaptiveIconDrawable
    ) {
        val bmp = android.graphics.Bitmap.createBitmap(
            sizePx,
            sizePx,
            android.graphics.Bitmap.Config.ARGB_8888
        )
        val canvas = android.graphics.Canvas(bmp)
        val inset = (sizePx * 0.18f).toInt()
        drawable.background?.let { bg ->
            bg.setBounds(-inset, -inset, sizePx + inset, sizePx + inset)
            bg.draw(canvas)
        }
        drawable.foreground?.let { fg ->
            fg.setBounds(-inset, -inset, sizePx + inset, sizePx + inset)
            fg.draw(canvas)
        }
        return bmp.asImageBitmap()
    }
    return drawable.toBitmap(sizePx, sizePx).asImageBitmap()
}

// TvPerformanceMode is now centralized in TvPerformanceMode.kt

/**
 * Hardware D-Pad + Menu Button + Mouse/Touch Press-and-Hold modifier that works reliably
 * even when Android Accessibility Services are active.
 *
 * - Holding OK / Enter / Pointer for [holdDurationMs] fires [onLongClick] immediately while
 *   still holding and suppresses [onClick] when the button is released.
 * - Pressing the Menu / Info / X / Y button on a TV remote or controller immediately triggers [onLongClick].
 */
internal fun Modifier.tvPressAndHoldClickable(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    holdDurationMs: Long = 360L
): Modifier = composed {
    val scope = rememberCoroutineScope()
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    var isKeyDown by remember { mutableStateOf(false) }
    var longPressTriggered by remember { mutableStateOf(false) }
    var holdJob by remember { mutableStateOf<Job?>(null) }

    this
        .onPreviewKeyEvent { keyEvent ->
            val native = keyEvent.nativeKeyEvent
            val isMenuKey = native.keyCode == KeyEvent.KEYCODE_MENU ||
                native.keyCode == KeyEvent.KEYCODE_BUTTON_X ||
                native.keyCode == KeyEvent.KEYCODE_BUTTON_Y ||
                native.keyCode == KeyEvent.KEYCODE_INFO ||
                native.keyCode == KeyEvent.KEYCODE_BOOKMARK
            if (isMenuKey) {
                if (native.action == KeyEvent.ACTION_DOWN) {
                    currentOnLongClick()
                }
                return@onPreviewKeyEvent true
            }

            val isOkKey = native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                native.keyCode == KeyEvent.KEYCODE_ENTER ||
                native.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                native.keyCode == KeyEvent.KEYCODE_BUTTON_A
            if (!isOkKey) {
                false
            } else {
                when (native.action) {
                    KeyEvent.ACTION_DOWN -> {
                        if (!isKeyDown) {
                            isKeyDown = true
                            longPressTriggered = false
                            holdJob?.cancel()
                            holdJob = scope.launch {
                                delay(holdDurationMs)
                                if (isKeyDown && !longPressTriggered) {
                                    longPressTriggered = true
                                    currentOnLongClick()
                                }
                            }
                        } else if (!longPressTriggered && (native.eventTime - native.downTime) >= holdDurationMs) {
                            longPressTriggered = true
                            holdJob?.cancel()
                            currentOnLongClick()
                        }
                        true
                    }
                    KeyEvent.ACTION_UP -> {
                        val wasLong = longPressTriggered
                        isKeyDown = false
                        longPressTriggered = false
                        holdJob?.cancel()
                        if (!wasLong) {
                            currentOnClick()
                        }
                        true
                    }
                    else -> false
                }
            }
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var pointerLongTriggered = false
                val pJob = scope.launch {
                    delay(holdDurationMs)
                    pointerLongTriggered = true
                    currentOnLongClick()
                }
                val up = waitForUpOrCancellation()
                pJob.cancel()
                if (up != null && !pointerLongTriggered) {
                    currentOnClick()
                }
            }
        }
        .focusable()
}

data class UnifiedLauncherApp(
    val uniqueKey: String,
    val title: String,
    val packageName: String,
    val isRnaWebApp: Boolean,
    val rnaApp: RnaApp? = null,
    val customLogoUri: String? = null,
    val nativeIcon: Drawable? = null,
    val cachedBitmap: ImageBitmap? = null,
    val nativeBanner: Drawable? = null,
    val cachedBannerBitmap: ImageBitmap? = null,
    val isFavorite: Boolean = false,
    val favoriteOrder: Int = 100,
    val allAppsOrder: Int = 100,
    val lastUsedTimestamp: Long = 0L
)

/**
 * All 43 user-uploaded 4K wallpapers bundled in APK assets for instant 60fps rendering
 * (includes wp_01 default + the 6 newly added wallpapers wp_38..wp_43 + wp_02..wp_37).
 */
val PRESET_WALLPAPER_ASSET_URIS: List<String> = (
    listOf(1) + (38..43) + (2..37)
).map { index ->
    String.format(Locale.US, "file:///android_asset/wallpapers/wp_%02d.jpg", index)
}

@Composable
fun GoogleTvLauncherScreen(
    rnaApps: List<RnaApp>,
    tvCustomizations: List<TvAppCustomEntity>,
    showRecentAppsRow: Boolean = false,
    onToggleRecentAppsRow: (Boolean) -> Unit = {},
    singleRowHomeApps: Boolean = true,
    onToggleSingleRowHomeApps: (Boolean) -> Unit = {},
    recentAppTimestamps: Map<String, Long> = emptyMap(),
    onRecordAppLaunched: (packageName: String, rnaAppId: String?) -> Unit = { _, _ -> },
    onRemoveRecentApp: (packageName: String) -> Unit = {},
    onClearRecentApps: () -> Unit = {},
    onLaunchRnaApp: (RnaApp) -> Unit,
    onLaunchDirectUrl: (String, String) -> Unit,
    onInstallRnaUri: (Uri) -> Unit = {},
    onUpdateRnaApp: (RnaApp) -> Unit,
    onUninstallRnaApp: (RnaApp) -> Unit = {},
    onExportRnaApp: (RnaApp) -> Unit = {},
    onSaveTvCustomization: (TvAppCustomEntity) -> Unit,
    onOpenRnaStudio: (initialTab: Int) -> Unit,
    onOpenCreateWizard: () -> Unit,
    onConvertWebsiteToRnaApp: (RnaApp) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences(RnaHomeInterceptorService.PREFS_NAME, Context.MODE_PRIVATE) }

    var tvTab by remember { mutableIntStateOf(0) } // 0: Home, 1: Apps, 2: Browser
    var browserTargetUrl by remember { mutableStateOf("https://www.google.com") }
    var isBrowserFullScreen by remember { mutableStateOf(false) }
    var isBrowserTopBarAutoHidden by remember { mutableStateOf(true) }

    // TV Quick Actions Pro-style Remote Button Remapper, Triggers & Macros, and quick overlays
    var showKeyRemapperScreen by remember { mutableStateOf(false) }
    var showTriggersAndMacrosScreen by remember { mutableStateOf(false) }
    var showRecentAppsOverlayInLauncher by remember { mutableStateOf(false) }
    var showQuickAppsTaskbarInLauncher by remember { mutableStateOf(false) }
    var openRnaAtBootEnabled by remember {
        mutableStateOf(prefs.getBoolean(KEY_OPEN_RNA_AT_BOOT, false))
    }
    var showYoutubeSearchBar by remember {
        mutableStateOf(prefs.getBoolean(KEY_YOUTUBE_SEARCH_BAR_ENABLED, false))
    }
    var youtubeSearchQuery by remember { mutableStateOf("") }
    var showYoutubeHomeKeyboard by remember { mutableStateOf(false) }
    var isYoutubeInlineEditing by remember { mutableStateOf(false) }
    val youtubeSearchFocusRequester = remember { FocusRequester() }
    val youtubeSearchSubmitBtnFocusRequester = remember { FocusRequester() }
    val homeKeyboardController = LocalSoftwareKeyboardController.current

    // Control Panel Tab Memory & Back-to-Functions Return Tracking
    var controlPanelTabToOpen by remember { mutableStateOf(ControlPanelTab.HOME_LAYOUT) }
    var controlPanelLastTab by remember { mutableStateOf(ControlPanelTab.HOME_LAYOUT) }
    var returnToControlPanelTabOnClose by remember { mutableStateOf<ControlPanelTab?>(null) }

    // Per-tab isolated FocusRequesters so cross-tab FocusRequester collisions never happen
    val homeTabFocusRequester = remember { FocusRequester() }
    val homeFirstItemFocusRequester = remember { FocusRequester() }
    val appsFirstItemFocusRequester = remember { FocusRequester() }
    val browserFirstToolbarFocusRequester = remember { FocusRequester() }

    val activeDownFocusRequester = when (tvTab) {
        0 -> homeFirstItemFocusRequester
        1 -> appsFirstItemFocusRequester
        else -> browserFirstToolbarFocusRequester
    }

    var currentTime by remember {
        mutableStateOf(SimpleDateFormat("h:mm", Locale.getDefault()).format(Date()))
    }
    var currentDateStr by remember {
        mutableStateOf(SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date()))
    }

    // Multi-User TV Profiles State
    var profiles by remember { mutableStateOf(loadTvProfiles(prefs)) }
    var activeProfileId by remember {
        val askOnBoot = prefs.getBoolean("ask_who_is_watching_on_boot", false)
        val initialId = if (!askOnBoot) {
            val mainProf = profiles.firstOrNull {
                it.id == "default" || it.id == "main" || it.name.equals("Main", ignoreCase = true)
            } ?: profiles.first()
            setActiveTvProfileId(prefs, mainProf.id)
            mainProf.id
        } else {
            getActiveTvProfileId(prefs)
        }
        mutableStateOf(initialId)
    }
    val activeProfile = remember(profiles, activeProfileId) {
        profiles.find { it.id == activeProfileId } ?: profiles.first()
    }
    var showProfileDialog by remember { mutableStateOf(false) }
    var openProfileDialogInCreateMode by remember { mutableStateOf(false) }
    var showDevicesDrawer by remember { mutableStateOf(false) }

    // Active wallpaper URI per profile (defaults to the first uploaded 4K preset wallpaper wp_01.jpg)
    var activeWallpaperUri by remember(activeProfile.id) {
        mutableStateOf(
            activeProfile.wallpaperUri.ifBlank {
                prefs.getString("wallpaper_uri", null) ?: PRESET_WALLPAPER_ASSET_URIS.first()
            }
        )
    }
    var showWallpaperAppliedBanner by remember { mutableStateOf(false) }
    val wallpaperScaleAnim = remember { Animatable(1f) }

    var isAccessibilityEnabled by remember {
        mutableStateOf(RnaHomeInterceptorService.isAccessibilityServiceEnabled(context))
    }
    var showAccessibilityBanner by remember { mutableStateOf(!isAccessibilityEnabled) }

    // Dialog, Context Menu, Move Mode & Custom Input Selector States
    var showSearchUtilityDialog by remember { mutableStateOf(false) }
    var showTvPowerHubDialog by remember { mutableStateOf(false) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var showAddFavoritesDialog by remember { mutableStateOf(false) }
    var showAmbientScreensaver by remember { mutableStateOf(false) }
    var showHdmiInputSelectorDialog by remember { mutableStateOf(false) }
    var showUpdatesDrawer by remember { mutableStateOf(false) }
    var showVoiceAssistantOverlay by remember { mutableStateOf(false) }
    var initialWakeWordCommand by remember { mutableStateOf<String?>(null) }

    // RNAAI Full-Screen App & Control Panel Toggle State
    var rnaAiAppEnabled by remember {
        mutableStateOf(prefs.getBoolean(KEY_RNAAI_ENABLED_IN_CONTROL_PANEL, true))
    }
    var showRnaAiFullScreenApp by remember { mutableStateOf(false) }
    var rnaAiInitialSection by remember { mutableIntStateOf(0) }

    // EdVanced 1.1 Pro Voice Assistant & Performance Mode Settings ("Replace Google Assistant" & "Performance Mode" disabled by default)
    var replaceGoogleAssistantEnabled by remember {
        mutableStateOf(prefs.getBoolean(RnaHomeInterceptorService.KEY_REPLACE_GOOGLE_ASSISTANT, false))
    }
    var performanceModeEnabled by remember {
        mutableStateOf(
            prefs.getBoolean(TvPerformanceMode.KEY_PERFORMANCE_MODE, false) ||
                prefs.getBoolean(TvPerformanceMode.KEY_CONTROL_PERFORMANCE_MODE, false)
        ).also {
            TvPerformanceMode.isEnabled = it.value
        }
    }
    var ultraModeEnabled by remember {
        mutableStateOf(
            prefs.getBoolean(TvPerformanceMode.KEY_ULTRA_MODE, false)
        ).also {
            TvPerformanceMode.isUltraMode = it.value
        }
    }
    var browserFastPerformanceMode by remember {
        mutableStateOf(prefs.getBoolean("browser_fast_performance_mode", true))
    }
    var browserAsStandaloneApp by remember {
        mutableStateOf(prefs.getBoolean(KEY_BROWSER_AS_STANDALONE_APP, false))
    }
    var helpAppEnabled by remember {
        mutableStateOf(prefs.getBoolean(KEY_HELP_APP_ENABLED, true))
    }
    var adbAppEnabled by remember {
        mutableStateOf(prefs.getBoolean(KEY_ADB_APP_ENABLED, true))
    }

    // v3.9 Optional Feature Toggles (ALL OFF by default so default Home stays clean)
    var showScreenTimeAsApp by remember {
        mutableStateOf(prefs.getBoolean(KEY_SHOW_SCREEN_TIME_AS_APP, false))
    }
    var showNowPlayingWidget by remember {
        mutableStateOf(prefs.getBoolean(KEY_SHOW_NOW_PLAYING_WIDGET, false))
    }
    var homeWidgetsEnabled by remember {
        mutableStateOf(prefs.getBoolean(KEY_HOME_WIDGETS_ENABLED, false))
    }

    // v3.9 Dialog & Modal States
    var showParentsAppDialog by remember { mutableStateOf(false) }
    var showBackupRestoreDialog by remember { mutableStateOf(false) }
    var showScreenTimeDialog by remember { mutableStateOf(false) }
    var showCustomDisplayDialog by remember { mutableStateOf(false) }
    var showSlideshowManagerDialog by remember { mutableStateOf(false) }
    var pendingParentalPinTitle by remember { mutableStateOf("") }
    var pendingParentalPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // v3.9 Live Custom DPI (160-320) & Ambient/Home Photo Slideshow state
    val customDisplayDpi by TvCustomDisplayPrefs.customDpi.collectAsState()
    val slideshowConfig by TvSlideshowManager.configFlow.collectAsState()
    val slideshowPhotos = remember(slideshowConfig) {
        TvSlideshowManager.resolveActivePhotoUris(slideshowConfig)
    }
    var slideshowIndex by remember(slideshowPhotos) { mutableIntStateOf(0) }

    LaunchedEffect(slideshowConfig, slideshowPhotos, showAmbientScreensaver) {
        if (slideshowPhotos.size > 1 && (slideshowConfig.useAsHomeWallpaper || (slideshowConfig.useInAmbientScreensaver && showAmbientScreensaver))) {
            while (true) {
                delay(slideshowConfig.intervalSeconds.coerceIn(5, 300) * 1000L)
                slideshowIndex = (slideshowIndex + 1) % slideshowPhotos.size
            }
        }
    }

    // Periodic check for Scheduled Automation Triggers (runs even if AccessibilityService is off)
    LaunchedEffect(Unit) {
        while (true) {
            delay(25_000L)
            runCatching { RnaTriggersExecutor.checkAndRunScheduledTriggers(context) }
        }
    }

    fun requireParentPinIfChildRestricted(
        checkRestricted: (TvParentalControlsConfig) -> Boolean,
        title: String,
        action: () -> Unit
    ) {
        if (activeProfile.isChildProfile && !activeProfile.isParentProfile && TvParentalControlsEngine.hasAnyParentProfile(profiles)) {
            val cfg = TvParentalControlsEngine.loadConfig(context)
            if (checkRestricted(cfg) && cfg.parentPinHash.isNotBlank()) {
                pendingParentalPinTitle = title
                pendingParentalPinAction = action
                return
            }
        }
        action()
    }
    var showHelpAppScreen by remember { mutableStateOf(false) }
    var showAdbAppScreen by remember { mutableStateOf(false) }
    var autoKillBackgroundApps by remember {
        mutableStateOf(TvResourceOptimizer.isAutoKillBackgroundEnabled(context))
    }
    var updateRemindersEnabled by remember {
        mutableStateOf(RnaUpdateManager.isUpdateRemindersEnabled(context))
    }
    var pendingUpdateReminder by remember { mutableStateOf<RnaParsedUpdateInfo?>(null) }
    var updatesDrawerAutoStartDownload by remember { mutableStateOf(false) }
    var splashScreenEnabled by remember {
        mutableStateOf(
            prefs.getBoolean(KEY_SPLASH_SCREEN_ENABLED, true) &&
                prefs.getBoolean("splash_screen_enabled", true)
        )
    }
    var aiTtsEnabled by remember {
        mutableStateOf(prefs.getBoolean("ai_tts_enabled", true))
    }

    // New Wallpaper (Static & Live Video), 19 App Icon Shapes, Idle Timer, Key Links & File Explorer States
    var wallpaperModeType by remember(activeProfile.id) {
        mutableStateOf(
            activeProfile.wallpaperModeType.ifBlank {
                prefs.getString("wallpaper_mode_type", "STATIC") ?: "STATIC"
            }
        )
    }
    var activeLiveWallpaperUri by remember(activeProfile.id) {
        mutableStateOf(
            if (activeProfile.wallpaperModeType.equals("LIVE", ignoreCase = true) && activeProfile.liveWallpaperUri.isNotBlank()) {
                activeProfile.liveWallpaperUri
            } else {
                prefs.getString("active_live_wallpaper_uri", BUNDLED_LIVE_WALLPAPERS.first().uri)
                    ?: BUNDLED_LIVE_WALLPAPERS.first().uri
            }
        )
    }
    var liveWallpaperResolution by remember {
        mutableStateOf(
            LiveWallpaperResolution.fromId(prefs.getString("control_live_wallpaper_res", "720p"))
        )
    }
    var liveWallpaperPreviewEnabled by remember {
        mutableStateOf(
            prefs.getBoolean(
                KEY_LIVE_WALLPAPER_PREVIEW_ENABLED,
                prefs.getBoolean("control_live_wallpaper_preview_enabled", false)
            )
        )
    }
    var selectedAppIconShape by remember(activeProfile.id) {
        mutableStateOf(
            TvAppIconShape.fromId(
                activeProfile.appIconShape.ifBlank {
                    prefs.getString("control_app_icon_shape", TvAppIconShape.CIRCLE.id)
                }
            )
        )
    }
    var ambientIdleMinutes by remember(activeProfile.id) {
        mutableIntStateOf(
            if (prefs.contains("control_ambient_idle_minutes")) {
                activeProfile.ambientIdleMinutes
            } else {
                5
            }
        )
    }
    var usbBootAutoBackEnabled by remember {
        mutableStateOf(prefs.getBoolean("control_usb_boot_auto_back", false))
    }
    var askWhoIsWatchingOnBoot by remember {
        mutableStateOf(prefs.getBoolean("ask_who_is_watching_on_boot", false))
    }
    var showWhoIsWatchingBootOverlay by remember {
        mutableStateOf(prefs.getBoolean("ask_who_is_watching_on_boot", false))
    }
    var showFirstRunSetupWizard by remember {
        mutableStateOf(!prefs.getBoolean("tv_first_run_setup_completed_v1", false))
    }
    var showKeyLinksEditor by remember { mutableStateOf(false) }
    var fileExplorerPickerMode by remember { mutableStateOf<FileExplorerPickerMode?>(null) }
    var lastUserInteractionRealtimeMs by remember {
        mutableStateOf(android.os.SystemClock.elapsedRealtime())
    }

    // Track whether the RNA Home Launcher Activity is actively resumed in the foreground
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    var isLauncherActivityResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    isLauncherActivityResumed = true
                    lastUserInteractionRealtimeMs = android.os.SystemClock.elapsedRealtime()
                }
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE,
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                    isLauncherActivityResumed = false
                    showAmbientScreensaver = false
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var selectedTvInputSource by remember {
        mutableStateOf(prefs.getString("selected_tv_input_source", "HDMI 1") ?: "HDMI 1")
    }

    var contextMenuApp by remember { mutableStateOf<UnifiedLauncherApp?>(null) }
    var appDetailsTarget by remember { mutableStateOf<UnifiedLauncherApp?>(null) }
    var customizingApp by remember { mutableStateOf<UnifiedLauncherApp?>(null) }
    var movingAppKey by remember { mutableStateOf<String?>(null) }

    var nightWarmthIntensity by remember {
        mutableFloatStateOf(prefs.getFloat("night_warmth_intensity", 0f))
    }
    var sleepTimerRemainingSeconds by remember { mutableIntStateOf(0) }

    fun updateActiveProfileFields(transform: (TvUserProfile) -> TvUserProfile) {
        val updated = profiles.map { if (it.id == activeProfile.id) transform(it) else it }
        profiles = updated
        saveTvProfiles(prefs, updated)
    }

    fun switchActiveUserProfile(chosen: TvUserProfile) {
        activeProfileId = chosen.id
        setActiveTvProfileId(prefs, chosen.id)
        if (chosen.wallpaperModeType.equals("LIVE", ignoreCase = true) && chosen.liveWallpaperUri.isNotBlank()) {
            wallpaperModeType = "LIVE"
            activeLiveWallpaperUri = chosen.liveWallpaperUri
            prefs.edit()
                .putString("wallpaper_mode_type", "LIVE")
                .putString("active_live_wallpaper_uri", chosen.liveWallpaperUri)
                .commit()
        } else {
            wallpaperModeType = "STATIC"
            val staticWp = chosen.wallpaperUri.ifBlank { PRESET_WALLPAPER_ASSET_URIS.first() }
            activeWallpaperUri = staticWp
            prefs.edit()
                .putString("wallpaper_mode_type", "STATIC")
                .putString("wallpaper_uri", staticWp)
                .putString("selected_tv_wallpaper", staticWp)
                .commit()
        }
        selectedAppIconShape = TvAppIconShape.fromId(chosen.appIconShape)
        ambientIdleMinutes = chosen.ambientIdleMinutes
        onToggleSingleRowHomeApps(chosen.singleRowHomeApps)
        onToggleRecentAppsRow(chosen.showRecentAppsRow)
        prefs.edit()
            .putString("control_app_icon_shape", selectedAppIconShape.id)
            .putInt("control_ambient_idle_minutes", ambientIdleMinutes)
            .commit()
    }

    fun applyWallpaperWithAnimation(newUri: String, targetProfileName: String? = null) {
        val lowerUri = newUri.lowercase(Locale.ROOT)
        val isLive = lowerUri.endsWith(".mp4") ||
            lowerUri.endsWith(".mkv") ||
            lowerUri.endsWith(".mov") ||
            lowerUri.endsWith(".webm") ||
            lowerUri.endsWith(".m4v") ||
            lowerUri.endsWith(".3gp") ||
            lowerUri.endsWith(".ts") ||
            lowerUri.endsWith(".avi") ||
            newUri.startsWith("asset:///live_wallpapers/", ignoreCase = true) ||
            newUri.startsWith("live_wp_", ignoreCase = true)
        val rawNormalized = when {
            isLive && !newUri.contains("://") && !newUri.startsWith("/") -> "asset:///live_wallpapers/$newUri"
            !isLive && !newUri.contains("://") && !newUri.startsWith("/") -> "file:///android_asset/wallpapers/$newUri"
            newUri.startsWith("/") -> "file://$newUri"
            else -> newUri
        }
        val normalizedUri: String = rawNormalized
        if (isLive) {
            activeLiveWallpaperUri = normalizedUri
            wallpaperModeType = "LIVE"
            prefs.edit()
                .putString("active_live_wallpaper_uri", normalizedUri)
                .putString("wallpaper_mode_type", "LIVE")
                .commit()
        } else {
            activeWallpaperUri = normalizedUri
            wallpaperModeType = "STATIC"
            prefs.edit()
                .putString("wallpaper_uri", normalizedUri)
                .putString("selected_tv_wallpaper", normalizedUri)
                .putString("wallpaper_mode_type", "STATIC")
                .commit()
        }
        val targetProfId = if (!targetProfileName.isNullOrBlank()) {
            profiles.firstOrNull { it.name.equals(targetProfileName, ignoreCase = true) }?.id ?: activeProfile.id
        } else {
            activeProfile.id
        }
        val updatedProfiles = profiles.map { prof ->
            if (prof.id == targetProfId) {
                if (isLive) {
                    prof.copy(
                        wallpaperModeType = "LIVE",
                        liveWallpaperUri = normalizedUri
                    )
                } else {
                    prof.copy(
                        wallpaperUri = normalizedUri,
                        wallpaperModeType = "STATIC"
                    )
                }
            } else {
                prof
            }
        }
        profiles = updatedProfiles
        saveTvProfiles(prefs, updatedProfiles)
        scope.launch {
            if (isLive &&
                !rawNormalized.startsWith("asset:///") &&
                !BUNDLED_LIVE_WALLPAPER_FILES.any { rawNormalized.endsWith(it, ignoreCase = true) }
            ) {
                val copiedFile = copyUserLiveWallpaperToInternalDir(context, rawNormalized)
                if (copiedFile != null) {
                    val persistedUri = "file://${copiedFile.absolutePath}"
                    activeLiveWallpaperUri = persistedUri
                    prefs.edit().putString("active_live_wallpaper_uri", persistedUri).commit()
                    val persistedProfiles = profiles.map { prof ->
                        if (prof.id == targetProfId) prof.copy(liveWallpaperUri = persistedUri) else prof
                    }
                    profiles = persistedProfiles
                    saveTvProfiles(prefs, persistedProfiles)
                }
            }
            showWallpaperAppliedBanner = true
            if (TvPerformanceMode.animationsDisabled || isLive) {
                wallpaperScaleAnim.snapTo(1.0f)
            } else {
                wallpaperScaleAnim.snapTo(1.05f)
                wallpaperScaleAnim.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
            }
            delay(1600L)
            showWallpaperAppliedBanner = false
        }
    }

    val isAgentActive by RnaAutonomousAgentController.isAgentModeActive.collectAsState()
    val isAnyModalOrSubScreenActive = showSearchUtilityDialog ||
        showTvPowerHubDialog ||
        showWallpaperDialog ||
        showAddFavoritesDialog ||
        showHdmiInputSelectorDialog ||
        showUpdatesDrawer ||
        showDevicesDrawer ||
        showVoiceAssistantOverlay ||
        showRnaAiFullScreenApp ||
        showHelpAppScreen ||
        showAdbAppScreen ||
        pendingUpdateReminder != null ||
        showKeyRemapperScreen ||
        showTriggersAndMacrosScreen ||
        showKeyLinksEditor ||
        showProfileDialog ||
        showFirstRunSetupWizard ||
        showWhoIsWatchingBootOverlay ||
        fileExplorerPickerMode != null ||
        contextMenuApp != null ||
        appDetailsTarget != null ||
        customizingApp != null

    // 4K Ambient Mode Auto-Idle Timer (default 5 minutes; only counts when RNA Home/Apps tab is actively open and resumed)
    LaunchedEffect(
        ambientIdleMinutes,
        showAmbientScreensaver,
        isLauncherActivityResumed,
        tvTab,
        isAnyModalOrSubScreenActive,
        isAgentActive
    ) {
        if (ambientIdleMinutes <= 0 ||
            showAmbientScreensaver ||
            !isLauncherActivityResumed ||
            (tvTab != 0 && tvTab != 1) ||
            isAnyModalOrSubScreenActive ||
            isAgentActive
        ) {
            return@LaunchedEffect
        }
        lastUserInteractionRealtimeMs = android.os.SystemClock.elapsedRealtime()
        while (ambientIdleMinutes > 0 &&
            !showAmbientScreensaver &&
            isLauncherActivityResumed &&
            (tvTab == 0 || tvTab == 1) &&
            !isAnyModalOrSubScreenActive &&
            !isAgentActive
        ) {
            delay(3_000L)
            val idleElapsedMs = android.os.SystemClock.elapsedRealtime() - lastUserInteractionRealtimeMs
            if (idleElapsedMs >= ambientIdleMinutes * 60_000L) {
                showAmbientScreensaver = true
            }
        }
    }

    fun reopenControlPanelIfNeeded() {
        val tabToReturn = returnToControlPanelTabOnClose
        if (tabToReturn != null) {
            returnToControlPanelTabOnClose = null
            controlPanelTabToOpen = tabToReturn
            showTvPowerHubDialog = true
        }
    }

    fun submitHomeYoutubeSearch(rawQuery: String = youtubeSearchQuery) {
        val cleaned = rawQuery.trim()
        showYoutubeHomeKeyboard = false
        isYoutubeInlineEditing = false
        homeKeyboardController?.hide()
        launchYoutubeSearch(
            context = context,
            rawQuery = cleaned,
            onFallbackOpenInBrowser = { ytUrl ->
                browserTargetUrl = ytUrl
                isBrowserTopBarAutoHidden = true
                tvTab = 2
            }
        )
        if (cleaned.isNotEmpty()) {
            youtubeSearchQuery = ""
        }
    }

    // Never let Back button exit to the stock Android TV home screen!
    BackHandler(enabled = true) {
        lastUserInteractionRealtimeMs = android.os.SystemClock.elapsedRealtime()
        when {
            showYoutubeHomeKeyboard || isYoutubeInlineEditing -> {
                showYoutubeHomeKeyboard = false
                isYoutubeInlineEditing = false
                homeKeyboardController?.hide()
                youtubeSearchFocusRequester.safeRequestFocus()
            }
            fileExplorerPickerMode != null -> fileExplorerPickerMode = null
            showKeyLinksEditor -> {
                showKeyLinksEditor = false
                reopenControlPanelIfNeeded()
            }
            showTriggersAndMacrosScreen -> {
                showTriggersAndMacrosScreen = false
                reopenControlPanelIfNeeded()
            }
            showKeyRemapperScreen -> {
                showKeyRemapperScreen = false
                reopenControlPanelIfNeeded()
            }
            showRecentAppsOverlayInLauncher -> showRecentAppsOverlayInLauncher = false
            showQuickAppsTaskbarInLauncher -> showQuickAppsTaskbarInLauncher = false
            showRnaAiFullScreenApp -> {
                showRnaAiFullScreenApp = false
                reopenControlPanelIfNeeded()
            }
            showHelpAppScreen -> {
                showHelpAppScreen = false
            }
            showAdbAppScreen -> {
                showAdbAppScreen = false
            }
            pendingUpdateReminder != null -> {
                val info = pendingUpdateReminder
                if (info != null) {
                    RnaUpdateManager.recordRemindMeLater(context, info.remoteVersionNormalized)
                }
                pendingUpdateReminder = null
            }
            showDevicesDrawer -> {
                showDevicesDrawer = false
                reopenControlPanelIfNeeded()
            }
            showUpdatesDrawer -> {
                showUpdatesDrawer = false
                updatesDrawerAutoStartDownload = false
                reopenControlPanelIfNeeded()
            }
            movingAppKey != null -> {
                movingAppKey = null
                Toast.makeText(context, "App position saved", Toast.LENGTH_SHORT).show()
            }
            showAmbientScreensaver -> {
                showAmbientScreensaver = false
                reopenControlPanelIfNeeded()
            }
            tvTab != 0 -> {
                isBrowserFullScreen = false
                isBrowserTopBarAutoHidden = false
                tvTab = 0
            }
            // When already on Home (tvTab == 0), consume Back so it stays on RNA. TV!
        }
    }

    // Low-frequency clock updater (updates every 15s so the launcher does NOT recompose every 1 second)
    LaunchedEffect(Unit) {
        if (ControlPanelReturnState.returnToFunctionsFromStudio) {
            ControlPanelReturnState.returnToFunctionsFromStudio = false
            controlPanelTabToOpen = ControlPanelTab.FUNCTIONS
            controlPanelLastTab = ControlPanelTab.FUNCTIONS
            showTvPowerHubDialog = true
        }
        RnaAutonomousAgentController.applyCustomizationSettings(loadRnaAiSettings(prefs))
        val pendingBrowserUrl = prefs.getString("pending_external_browser_url", null)
        if (!pendingBrowserUrl.isNullOrBlank()) {
            prefs.edit().remove("pending_external_browser_url").apply()
            browserTargetUrl = pendingBrowserUrl
            isBrowserTopBarAutoHidden = true
            tvTab = 2
        }
        val timeFormat = SimpleDateFormat("h:mm", Locale.getDefault())
        val dateFormat = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
        while (true) {
            val now = Date()
            val nextTime = timeFormat.format(now)
            val nextDate = dateFormat.format(now)
            if (nextTime != currentTime) currentTime = nextTime
            if (nextDate != currentDateStr) currentDateStr = nextDate
            isAccessibilityEnabled = RnaHomeInterceptorService.isAccessibilityServiceEnabled(context)
            val extUrl = prefs.getString("pending_external_browser_url", null)
            if (!extUrl.isNullOrBlank()) {
                prefs.edit().remove("pending_external_browser_url").apply()
                browserTargetUrl = extUrl
                isBrowserTopBarAutoHidden = true
                tvTab = 2
            }
            delay(15_000L)
        }
    }

    // Sleep Timer Countdown Engine
    LaunchedEffect(sleepTimerRemainingSeconds > 0) {
        while (sleepTimerRemainingSeconds > 0) {
            delay(1_000L)
            sleepTimerRemainingSeconds--
            if (sleepTimerRemainingSeconds == 0) {
                nightWarmthIntensity = 0.72f
                showAmbientScreensaver = true
                try {
                    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))
                    audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE))
                } catch (_: Exception) {
                }
                Toast.makeText(context, "RNA. TV Sleep Timer completed — Media paused & screen dimmed", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Pre-warm singleton TTS and Google STT engines at launcher startup (skipped in Ultra mode to save TV RAM)
    LaunchedEffect(ultraModeEnabled) {
        if (!ultraModeEnabled) {
            RnaTtsController.preWarm(context)
            RnaGoogleSttController.preWarm(context)
        }
    }

    // Real ADB RAM Guard & Stock Launcher Killer when RNA. TV resumes
    LaunchedEffect(isLauncherActivityResumed, tvTab, autoKillBackgroundApps) {
        if (isLauncherActivityResumed && tvTab == 0 && RnaAdbEngine.isConnected) {
            delay(900L)
            if (autoKillBackgroundApps) {
                TvResourceOptimizer.runAutoSweepIfEligible(context, activeForegroundPackage = null)
            } else {
                val interceptHome = context.getSharedPreferences(
                    com.frostysys.RnaHomeInterceptorService.PREFS_NAME,
                    Context.MODE_PRIVATE
                ).getBoolean(com.frostysys.RnaHomeInterceptorService.KEY_INTERCEPT_HOME, true)
                if (interceptHome) {
                    RnaAdbEngine.killStockLaunchersViaAdb(context)
                }
            }
        }
    }

    // Non-intrusive startup update version check with exponential-backoff reminder (1 -> 2 -> 4 -> 8 days)
    LaunchedEffect(updateRemindersEnabled) {
        if (!BuildConfig.IS_FDROID && updateRemindersEnabled) {
            delay(2_500L)
            val latest = RnaUpdateManager.fetchLatestUpdateInfo(context)
            if (latest != null && RnaUpdateManager.shouldShowUpdateReminder(context, latest)) {
                pendingUpdateReminder = latest
            }
        }
    }

    // Initialize nativeApps synchronously from RAM or Disk Cache so ALL apps render on Frame 1
    var nativeApps by remember {
        mutableStateOf(
            TvAppRamCache.loadedNativeApps.ifEmpty {
                FavoriteAppsDiskCache.hydrateSynchronously(context)
            }
        )
    }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val usageMap = try {
                val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                val now = System.currentTimeMillis()
                usm?.queryAndAggregateUsageStats(now - 7L * 24 * 3600 * 1000L, now)
                    ?.mapValues { it.value.lastTimeUsed }
                    ?: emptyMap()
            } catch (_: Exception) {
                emptyMap()
            }

            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val leanbackIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
            }
            val resolved = (pm.queryIntentActivities(mainIntent, 0) + pm.queryIntentActivities(leanbackIntent, 0))
                .distinctBy { it.activityInfo.packageName }
                .filter {
                    it.activityInfo.packageName != context.packageName
                }

            val iconDecodeSize = if (TvPerformanceMode.isUltraMode && TvPerformanceMode.isUltraLowMemBitmaps) 96 else 144
            val loaded = resolved.mapNotNull { info ->
                try {
                    val pkg = info.activityInfo.packageName
                    val label = info.loadLabel(pm).toString()
                    val icon = info.loadIcon(pm)
                    val cachedBmp = TvAppRamCache.iconBitmaps[pkg] ?: try {
                        renderFullBleedAppIconBitmap(icon, iconDecodeSize).also { decoded ->
                            TvAppRamCache.iconBitmaps[pkg] = decoded
                        }
                    } catch (_: Exception) {
                        null
                    }
                    val bannerDrawable = runCatching {
                        info.activityInfo?.loadBanner(pm)
                            ?: info.activityInfo?.applicationInfo?.loadBanner(pm)
                    }.getOrNull()
                    val cachedBannerBmp = if (bannerDrawable != null) {
                        TvAppRamCache.bannerBitmaps[pkg] ?: runCatching {
                            bannerDrawable.toBitmap(320, 180).asImageBitmap().also { decoded ->
                                TvAppRamCache.bannerBitmaps[pkg] = decoded
                            }
                        }.getOrNull()
                    } else {
                        null
                    }
                    val lastUsed = usageMap[pkg] ?: 0L
                    LoadedNativeApp(pkg, label, icon, cachedBmp, lastUsed, bannerDrawable, cachedBannerBmp)
                } catch (_: Exception) {
                    null
                }
            }
            TvAppRamCache.loadedNativeApps = loaded
            nativeApps = loaded

            val favPkgs = tvCustomizations.filter { it.isFavorite }.map { it.packageName }.toSet()
            FavoriteAppsDiskCache.persistFavoritesSnapshot(context, loaded, favPkgs)
        }
    }

    // Keep disk cache synced whenever user adds/removes Favorite Apps
    LaunchedEffect(tvCustomizations, nativeApps.size) {
        if (nativeApps.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                val favPkgs = tvCustomizations.filter { it.isFavorite }.map { it.packageName }.toSet()
                FavoriteAppsDiskCache.persistFavoritesSnapshot(context, nativeApps, favPkgs)
            }
        }
    }

    // Pre-cache RNA custom/base64 logos in TvAppRamCache as well
    LaunchedEffect(rnaApps, tvCustomizations) {
        withContext(Dispatchers.Default) {
            rnaApps.forEach { rna ->
                val uri = rna.bannerBase64 ?: rna.iconBase64
                if (!uri.isNullOrBlank() && !TvAppRamCache.iconBitmaps.containsKey(uri)) {
                    decodeDataUriToImageBitmap(uri)?.let { bmp ->
                        TvAppRamCache.iconBitmaps[uri] = bmp
                    }
                }
            }
            tvCustomizations.forEach { custom ->
                val uri = custom.customLogoUri
                if (!uri.isNullOrBlank() && !TvAppRamCache.iconBitmaps.containsKey(uri)) {
                    decodeDataUriToImageBitmap(uri)?.let { bmp ->
                        TvAppRamCache.iconBitmaps[uri] = bmp
                    }
                }
            }
        }
    }

    // Merge RNAAI + File Explorer + Standalone Browser + Help + RNA apps + Native installed apps
    val unifiedApps = remember(
        rnaApps,
        nativeApps,
        tvCustomizations,
        recentAppTimestamps,
        rnaAiAppEnabled,
        browserAsStandaloneApp,
        helpAppEnabled,
        adbAppEnabled
    ) {
        val customMap = tvCustomizations.associateBy { it.packageName }
        val list = mutableListOf<UnifiedLauncherApp>()

        if (rnaAiAppEnabled) {
            val customRnaAi = customMap[RNAAI_PACKAGE_NAME]
            val recordedRnaAiTs = recentAppTimestamps[RNAAI_PACKAGE_NAME] ?: 0L
            val customRnaAiLogo = customRnaAi?.customLogoUri
            val rawCustomTitle = customRnaAi?.customTitle?.takeIf { it.isNotBlank() }
            val resolvedRnaAiTitle = if (rawCustomTitle == null || rawCustomTitle == "RNAAI") "RNA AI" else rawCustomTitle
            list.add(
                UnifiedLauncherApp(
                    uniqueKey = RNAAI_UNIQUE_KEY,
                    title = resolvedRnaAiTitle,
                    packageName = RNAAI_PACKAGE_NAME,
                    isRnaWebApp = false,
                    rnaApp = null,
                    customLogoUri = customRnaAiLogo,
                    nativeIcon = null,
                    cachedBitmap = customRnaAiLogo?.let { TvAppRamCache.iconBitmaps[it] },
                    isFavorite = customRnaAi?.isFavorite ?: true,
                    favoriteOrder = customRnaAi?.favoriteOrder ?: -100,
                    allAppsOrder = customRnaAi?.allAppsOrder ?: -100,
                    lastUsedTimestamp = recordedRnaAiTs
                )
            )
        }

        // Built-in standalone Dark-Mode File Explorer app (accessible in RNA Launcher and system app drawer)
        val customFileExp = customMap[RNA_FILE_EXPLORER_PACKAGE_NAME]
        val recordedFileExpTs = recentAppTimestamps[RNA_FILE_EXPLORER_PACKAGE_NAME] ?: 0L
        val customFileExpLogo = customFileExp?.customLogoUri
        list.add(
            UnifiedLauncherApp(
                uniqueKey = RNA_FILE_EXPLORER_UNIQUE_KEY,
                title = customFileExp?.customTitle?.takeIf { it.isNotBlank() && it != "RNA File Explorer" } ?: "File Explorer",
                packageName = RNA_FILE_EXPLORER_PACKAGE_NAME,
                isRnaWebApp = false,
                rnaApp = null,
                customLogoUri = customFileExpLogo,
                nativeIcon = null,
                cachedBitmap = customFileExpLogo?.let { TvAppRamCache.iconBitmaps[it] },
                isFavorite = customFileExp?.isFavorite ?: true,
                favoriteOrder = customFileExp?.favoriteOrder ?: -90,
                allAppsOrder = customFileExp?.allAppsOrder ?: -90,
                lastUsedTimestamp = recordedFileExpTs
            )
        )

        // Optional standalone RNA Browser app (replaces top-bar Browser tab when enabled in Control Panel)
        if (browserAsStandaloneApp) {
            val customBrowser = customMap[RNA_BROWSER_APP_PACKAGE_NAME]
            val recordedBrowserTs = recentAppTimestamps[RNA_BROWSER_APP_PACKAGE_NAME] ?: 0L
            val customBrowserLogo = customBrowser?.customLogoUri
            list.add(
                UnifiedLauncherApp(
                    uniqueKey = RNA_BROWSER_APP_UNIQUE_KEY,
                    title = customBrowser?.customTitle?.takeIf { it.isNotBlank() } ?: "Browser",
                    packageName = RNA_BROWSER_APP_PACKAGE_NAME,
                    isRnaWebApp = false,
                    rnaApp = null,
                    customLogoUri = customBrowserLogo,
                    nativeIcon = null,
                    cachedBitmap = customBrowserLogo?.let { TvAppRamCache.iconBitmaps[it] },
                    isFavorite = customBrowser?.isFavorite ?: true,
                    favoriteOrder = customBrowser?.favoriteOrder ?: -85,
                    allAppsOrder = customBrowser?.allAppsOrder ?: -85,
                    lastUsedTimestamp = recordedBrowserTs
                )
            )
        }

        // Built-in interactive Help app (NOT added to Favorites by default; disableable in Control Panel or via long-press)
        if (helpAppEnabled) {
            val customHelp = customMap[RNA_HELP_PACKAGE_NAME]
            val recordedHelpTs = recentAppTimestamps[RNA_HELP_PACKAGE_NAME] ?: 0L
            val customHelpLogo = customHelp?.customLogoUri
            list.add(
                UnifiedLauncherApp(
                    uniqueKey = RNA_HELP_UNIQUE_KEY,
                    title = customHelp?.customTitle?.takeIf { it.isNotBlank() } ?: "Help",
                    packageName = RNA_HELP_PACKAGE_NAME,
                    isRnaWebApp = false,
                    rnaApp = null,
                    customLogoUri = customHelpLogo,
                    nativeIcon = null,
                    cachedBitmap = customHelpLogo?.let { TvAppRamCache.iconBitmaps[it] },
                    isFavorite = customHelp?.isFavorite ?: false,
                    favoriteOrder = customHelp?.favoriteOrder ?: 999,
                    allAppsOrder = customHelp?.allAppsOrder ?: -80,
                    lastUsedTimestamp = recordedHelpTs
                )
            )
        }

        // Built-in optional RNA ADB app (NOT added to Favorites by default; toggleable in Control Panel)
        if (adbAppEnabled) {
            val customAdb = customMap[RNA_ADB_PACKAGE_NAME]
            val recordedAdbTs = recentAppTimestamps[RNA_ADB_PACKAGE_NAME] ?: 0L
            val customAdbLogo = customAdb?.customLogoUri
            list.add(
                UnifiedLauncherApp(
                    uniqueKey = RNA_ADB_UNIQUE_KEY,
                    title = customAdb?.customTitle?.takeIf { it.isNotBlank() } ?: "ADB Tools",
                    packageName = RNA_ADB_PACKAGE_NAME,
                    isRnaWebApp = false,
                    rnaApp = null,
                    customLogoUri = customAdbLogo,
                    nativeIcon = null,
                    cachedBitmap = customAdbLogo?.let { TvAppRamCache.iconBitmaps[it] },
                    isFavorite = customAdb?.isFavorite ?: false,
                    favoriteOrder = customAdb?.favoriteOrder ?: 999,
                    allAppsOrder = customAdb?.allAppsOrder ?: -75,
                    lastUsedTimestamp = recordedAdbTs
                )
            )
        }

        rnaApps.filter { it.isInstalled }.forEachIndexed { idx, rna ->
            val custom = customMap[rna.packageName]
            val recordedTs = recentAppTimestamps[rna.packageName] ?: rna.lastLaunchedAt
            val logoUri = custom?.customLogoUri ?: rna.bannerBase64 ?: rna.iconBase64
            list.add(
                UnifiedLauncherApp(
                    uniqueKey = "rna_${rna.id}",
                    title = custom?.customTitle ?: rna.title,
                    packageName = rna.packageName,
                    isRnaWebApp = true,
                    rnaApp = rna,
                    customLogoUri = logoUri,
                    nativeIcon = null,
                    cachedBitmap = logoUri?.let { TvAppRamCache.iconBitmaps[it] },
                    isFavorite = custom?.isFavorite ?: rna.isTvFavorite,
                    favoriteOrder = custom?.favoriteOrder ?: rna.favoriteOrder.takeIf { it > 0 } ?: (1 + idx),
                    allAppsOrder = custom?.allAppsOrder ?: rna.allAppsOrder.takeIf { it > 0 } ?: (1 + idx),
                    lastUsedTimestamp = recordedTs
                )
            )
        }

        nativeApps.forEachIndexed { index, item ->
            val custom = customMap[item.packageName]
            val recordedTs = recentAppTimestamps[item.packageName] ?: item.systemLastTimeUsed
            val customUri = custom?.customLogoUri
            list.add(
                UnifiedLauncherApp(
                    uniqueKey = "pkg_${item.packageName}",
                    title = custom?.customTitle ?: item.label,
                    packageName = item.packageName,
                    isRnaWebApp = false,
                    rnaApp = null,
                    customLogoUri = customUri,
                    nativeIcon = item.drawable,
                    cachedBitmap = (customUri?.let { TvAppRamCache.iconBitmaps[it] })
                        ?: item.bitmap
                        ?: TvAppRamCache.iconBitmaps[item.packageName],
                    nativeBanner = item.bannerDrawable,
                    cachedBannerBitmap = item.bannerBitmap ?: TvAppRamCache.bannerBitmaps[item.packageName],
                    isFavorite = custom?.isFavorite ?: (index < 8),
                    favoriteOrder = custom?.favoriteOrder ?: (50 + index),
                    allAppsOrder = custom?.allAppsOrder ?: (50 + index),
                    lastUsedTimestamp = recordedTs
                )
            )
        }

        // Built-in Parents app (ONLY visible in Parent Profiles; off by default)
        if (activeProfile.isParentProfile) {
            val customParents = customMap[RNA_PARENTS_PACKAGE_NAME]
            list.add(
                UnifiedLauncherApp(
                    uniqueKey = "builtin_rna_parents",
                    title = customParents?.customTitle?.takeIf { it.isNotBlank() } ?: "Parents",
                    packageName = RNA_PARENTS_PACKAGE_NAME,
                    isRnaWebApp = false,
                    rnaApp = null,
                    customLogoUri = customParents?.customLogoUri,
                    nativeIcon = null,
                    cachedBitmap = null,
                    isFavorite = customParents?.isFavorite ?: false,
                    favoriteOrder = customParents?.favoriteOrder ?: 995,
                    allAppsOrder = customParents?.allAppsOrder ?: -80,
                    lastUsedTimestamp = recentAppTimestamps[RNA_PARENTS_PACKAGE_NAME] ?: 0L
                )
            )
        }

        // Built-in optional Screen Time app tile (OFF by default; accessible in Control Panel -> Functions)
        if (showScreenTimeAsApp) {
            val customSt = customMap[RNA_SCREEN_TIME_PACKAGE_NAME]
            list.add(
                UnifiedLauncherApp(
                    uniqueKey = "builtin_rna_screen_time",
                    title = customSt?.customTitle?.takeIf { it.isNotBlank() } ?: "Screen Time",
                    packageName = RNA_SCREEN_TIME_PACKAGE_NAME,
                    isRnaWebApp = false,
                    rnaApp = null,
                    customLogoUri = customSt?.customLogoUri,
                    nativeIcon = null,
                    cachedBitmap = null,
                    isFavorite = customSt?.isFavorite ?: false,
                    favoriteOrder = customSt?.favoriteOrder ?: 996,
                    allAppsOrder = customSt?.allAppsOrder ?: -70,
                    lastUsedTimestamp = recentAppTimestamps[RNA_SCREEN_TIME_PACKAGE_NAME] ?: 0L
                )
            )
        }

        // Filter out apps hidden from Child profiles when Parental Controls are configured
        if (activeProfile.isChildProfile && !activeProfile.isParentProfile && TvParentalControlsEngine.hasAnyParentProfile(profiles)) {
            list.filterNot { TvParentalControlsEngine.isPackageHiddenForProfile(context, activeProfile, it.packageName) }
        } else {
            list
        }
    }

    val favoriteApps = remember(unifiedApps) {
        unifiedApps.filter { it.isFavorite }.sortedBy { it.favoriteOrder }
    }

    val allAppsSorted = remember(unifiedApps) {
        unifiedApps.sortedBy { it.allAppsOrder }
    }

    // Recent Apps list: combines recently launched RNA web apps and normal apps, sorted by most recent usage
    val recentApps = remember(unifiedApps, recentAppTimestamps) {
        val explicitlyUsed = unifiedApps
            .filter { it.lastUsedTimestamp > 0L }
            .sortedByDescending { it.lastUsedTimestamp }
        if (explicitlyUsed.isNotEmpty()) {
            explicitlyUsed.take(10)
        } else {
            unifiedApps.take(5)
        }
    }

    // Helper to move an app within either favoriteApps (Home tab) or allAppsSorted (Apps tab)
    fun moveAppInList(appKey: String, delta: Int, inFavoritesList: Boolean) {
        val currentList = if (inFavoritesList) favoriteApps else allAppsSorted
        val currentIndex = currentList.indexOfFirst { it.uniqueKey == appKey }
        if (currentIndex < 0) return
        val targetIndex = (currentIndex + delta).coerceIn(0, currentList.size - 1)
        if (targetIndex == currentIndex) return

        val reordered = currentList.toMutableList()
        val movedItem = reordered.removeAt(currentIndex)
        reordered.add(targetIndex, movedItem)

        reordered.forEachIndexed { index, item ->
            saveAppOrdering(
                item = item,
                newFavOrder = if (inFavoritesList) index else item.favoriteOrder,
                newAllOrder = if (!inFavoritesList) index else item.allAppsOrder,
                onUpdateRnaApp = onUpdateRnaApp,
                onSaveTvCustomization = onSaveTvCustomization
            )
        }
    }

    // Helper to toggle Favorite status for any app
    fun toggleAppFavoriteStatus(app: UnifiedLauncherApp, makeFavorite: Boolean) {
        val nextFavOrder = if (makeFavorite) {
            (favoriteApps.maxOfOrNull { it.favoriteOrder } ?: 0) + 1
        } else {
            app.favoriteOrder
        }
        if (app.isRnaWebApp && app.rnaApp != null) {
            onUpdateRnaApp(
                app.rnaApp.copy(
                    isTvFavorite = makeFavorite,
                    favoriteOrder = nextFavOrder
                )
            )
        }
        onSaveTvCustomization(
            TvAppCustomEntity(
                packageName = app.packageName,
                customTitle = app.title,
                customLogoUri = app.customLogoUri,
                isFavorite = makeFavorite,
                favoriteOrder = nextFavOrder,
                allAppsOrder = app.allAppsOrder
            )
        )
    }

    // Helper to uninstall an RNA web app or launch the Android package uninstaller for a native app
    fun uninstallUnifiedApp(app: UnifiedLauncherApp) {
        if (app.isRnaWebApp && app.rnaApp != null) {
            onUninstallRnaApp(app.rnaApp)
            Toast.makeText(context, "Uninstalled ${app.title}", Toast.LENGTH_SHORT).show()
        } else {
            try {
                val deleteIntent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(deleteIntent)
            } catch (_: Exception) {
                try {
                    val detailsIntent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${app.packageName}")
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(detailsIntent)
                } catch (_: Exception) {
                    Toast.makeText(context, "Cannot uninstall system package ${app.title}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Zero-permission Android Photo Picker for custom user photos (copied to permanent internal storage)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { pickedUri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    pickedUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            val durableUri = TvProfilePersistenceStore.persistCustomProfileMediaUri(
                context = context,
                sourceUri = pickedUri,
                prefix = "wallpaper"
            )
            applyWallpaperWithAnimation(durableUri)
        }
    }

    fun handleLaunchUnifiedApp(app: UnifiedLauncherApp) {
        if (app.packageName == RNAAI_PACKAGE_NAME) {
            onRecordAppLaunched(app.packageName, null)
            try {
                val intent = Intent(context, com.frostysys.RnaAiActivity::class.java).apply {
                    putExtra(com.frostysys.RnaAiActivity.EXTRA_INITIAL_TAB, 0)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                rnaAiInitialSection = 0
                showRnaAiFullScreenApp = true
            }
            return
        }
        if (app.packageName == RNA_FILE_EXPLORER_PACKAGE_NAME) {
            onRecordAppLaunched(app.packageName, null)
            try {
                val intent = Intent(context, RnaFileExplorerActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                fileExplorerPickerMode = FileExplorerPickerMode.STANDALONE_FULL
            }
            return
        }
        if (app.packageName == RNA_BROWSER_APP_PACKAGE_NAME) {
            onRecordAppLaunched(app.packageName, null)
            isBrowserFullScreen = false
            isBrowserTopBarAutoHidden = true
            tvTab = 2
            return
        }
        if (app.packageName == RNA_HELP_PACKAGE_NAME) {
            onRecordAppLaunched(app.packageName, null)
            showHelpAppScreen = true
            return
        }
        if (app.packageName == RNA_ADB_PACKAGE_NAME) {
            onRecordAppLaunched(app.packageName, null)
            try {
                val intent = Intent(context, com.frostysys.RnaAdbToolsActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                showAdbAppScreen = true
            }
            return
        }
        if (app.packageName == RNA_PARENTS_PACKAGE_NAME) {
            showParentsAppDialog = true
            return
        }
        if (app.packageName == RNA_SCREEN_TIME_PACKAGE_NAME) {
            showScreenTimeDialog = true
            return
        }
        if (TvParentalControlsEngine.isPackagePinLockedForProfile(context, activeProfile, app.packageName)) {
            val cfg = TvParentalControlsEngine.loadConfig(context)
            if (cfg.parentPinHash.isNotBlank()) {
                pendingParentalPinTitle = "Unlock ${app.title}"
                pendingParentalPinAction = {
                    TvParentalControlsEngine.grantTemporaryUnlock(app.packageName)
                    if (TvParentalControlsEngine.isInBedtimeWindow(cfg)) {
                        TvParentalControlsEngine.grantBedtimeBypass()
                    }
                    onRecordAppLaunched(app.packageName, app.rnaApp?.id)
                    launchUnifiedApp(context, app, onLaunchRnaApp)
                }
                return
            }
        }
        onRecordAppLaunched(app.packageName, app.rnaApp?.id)
        launchUnifiedApp(context, app, onLaunchRnaApp)
    }

    // Wire Scheduled Trigger Ambient Mode callback
    DisposableEffect(Unit) {
        RnaTriggersExecutor.onStartAmbientModeInMainActivity = {
            showAmbientScreensaver = true
        }
        onDispose {
            RnaTriggersExecutor.onStartAmbientModeInMainActivity = null
        }
    }

    // Wire KeyRemapperBridge so pressing the remapped RNA Home button (or hardware Home key)
    // while inside RNA (e.g. on Apps tab, Browser tab, or any dialog) immediately returns to the Home tab.
    DisposableEffect(Unit) {
        val callback: () -> Unit = {
            isBrowserFullScreen = false
            isBrowserTopBarAutoHidden = false
            tvTab = 0
            returnToControlPanelTabOnClose = null
            showYoutubeHomeKeyboard = false
            isYoutubeInlineEditing = false
            homeKeyboardController?.hide()
            showTvPowerHubDialog = false
            showKeyRemapperScreen = false
            showTriggersAndMacrosScreen = false
            showKeyLinksEditor = false
            fileExplorerPickerMode = null
            showWallpaperDialog = false
            showDevicesDrawer = false
            showAddFavoritesDialog = false
            showSearchUtilityDialog = false
            showHdmiInputSelectorDialog = false
            showProfileDialog = false
            showUpdatesDrawer = false
            showVoiceAssistantOverlay = false
            showRnaAiFullScreenApp = false
            showHelpAppScreen = false
            showAdbAppScreen = false
            showParentsAppDialog = false
            showBackupRestoreDialog = false
            showScreenTimeDialog = false
            showCustomDisplayDialog = false
            showSlideshowManagerDialog = false
            pendingParentalPinAction = null
            pendingUpdateReminder = null
            showRecentAppsOverlayInLauncher = false
            showQuickAppsTaskbarInLauncher = false
            contextMenuApp = null
            appDetailsTarget = null
            customizingApp = null
            movingAppKey = null
            try {
                homeTabFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
        KeyRemapperBridge.onNavigateToHomeTabInMainActivity = callback
        onDispose {
            if (KeyRemapperBridge.onNavigateToHomeTabInMainActivity === callback) {
                KeyRemapperBridge.onNavigateToHomeTabInMainActivity = null
            }
        }
    }

    // Strict playback gating: Live video ONLY plays on Home tab (0), Apps tab (1), or 4K Ambient Mode
    // when no dialogs, drawers, AI overlays, settings, search, or file explorer are open!
    val isAnyDialogOrOverlayOpen = showTvPowerHubDialog ||
        showWallpaperDialog ||
        showSearchUtilityDialog ||
        showYoutubeHomeKeyboard ||
        isYoutubeInlineEditing ||
        showVoiceAssistantOverlay ||
        showRnaAiFullScreenApp ||
        showHelpAppScreen ||
        showAdbAppScreen ||
        pendingUpdateReminder != null ||
        showKeyRemapperScreen ||
        showTriggersAndMacrosScreen ||
        showKeyLinksEditor ||
        fileExplorerPickerMode != null ||
        showProfileDialog ||
        showAddFavoritesDialog ||
        showDevicesDrawer ||
        showUpdatesDrawer ||
        showHdmiInputSelectorDialog ||
        showRecentAppsOverlayInLauncher ||
        showQuickAppsTaskbarInLauncher ||
        contextMenuApp != null ||
        customizingApp != null ||
        appDetailsTarget != null

    val shouldPlayLiveWallpaperOnLauncher = wallpaperModeType == "LIVE" &&
        activeLiveWallpaperUri.isNotBlank() &&
        !showAmbientScreensaver &&
        (tvTab == 0 || tvTab == 1) &&
        !isAnyDialogOrOverlayOpen

    val effectiveHomeWallpaperUri = remember(activeWallpaperUri, slideshowConfig, slideshowPhotos, slideshowIndex) {
        if (slideshowConfig.useAsHomeWallpaper && slideshowPhotos.isNotEmpty()) {
            slideshowPhotos[slideshowIndex % slideshowPhotos.size]
        } else {
            activeWallpaperUri
        }
    }

    val baseDensity = LocalDensity.current
    val effectiveDensity = remember(baseDensity, customDisplayDpi) {
        if (customDisplayDpi in TvCustomDisplayPrefs.MIN_DPI..TvCustomDisplayPrefs.MAX_DPI) {
            Density(density = customDisplayDpi / 160f, fontScale = baseDensity.fontScale)
        } else {
            baseDensity
        }
    }

    CompositionLocalProvider(LocalDensity provides effectiveDensity) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1017))
            .onPreviewKeyEvent {
                lastUserInteractionRealtimeMs = android.os.SystemClock.elapsedRealtime()
                false
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    lastUserInteractionRealtimeMs = android.os.SystemClock.elapsedRealtime()
                }
            }
            .testTag("google_tv_launcher_root")
    ) {
        // 1. Full-Screen Static, Slideshow, OR Live Video Wallpaper Backdrop
        if (ultraModeEnabled) {
            UltraLiteWallpaperBackdrop(activeWallpaperUri = effectiveHomeWallpaperUri)
        } else if (slideshowConfig.useAsHomeWallpaper && slideshowPhotos.isNotEmpty()) {
            PerfAnimatedContent(
                targetState = effectiveHomeWallpaperUri,
                transitionSpec = {
                    fadeIn(animationSpec = tween(550, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(animationSpec = tween(400, easing = FastOutSlowInEasing))
                },
                label = "RnaTvSlideshowHomeCrossfade"
            ) { targetUri ->
                val wallpaperRequest = remember(targetUri) {
                    ImageRequest.Builder(context)
                        .data(targetUri)
                        .size(1920, 1080)
                        .crossfade(false)
                        .build()
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = wallpaperRequest,
                        contentDescription = "RNA. TV Slideshow Wallpaper",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0x880B0C12),
                                    0.18f to Color(0x180B0C12),
                                    0.46f to Color(0x300B0C12),
                                    0.68f to Color(0xBE0E1018),
                                    1.0f to Color(0xF50E1018)
                                )
                            )
                    )
                }
            }
        } else if (wallpaperModeType == "LIVE" && activeLiveWallpaperUri.isNotBlank()) {
            Box(modifier = Modifier.fillMaxSize()) {
                TvLiveWallpaperBackground(
                    videoUri = activeLiveWallpaperUri,
                    shouldPlay = shouldPlayLiveWallpaperOnLauncher,
                    preferredResolution = liveWallpaperResolution,
                    performanceMode = TvPerformanceMode.animationsDisabled,
                    onAutoResolutionStepDown = { steppedRes ->
                        liveWallpaperResolution = steppedRes
                        prefs.edit().putString("control_live_wallpaper_res", steppedRes.id).apply()
                    },
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x880B0C12),
                                0.18f to Color(0x180B0C12),
                                0.46f to Color(0x300B0C12),
                                0.68f to Color(0xBE0E1018),
                                1.0f to Color(0xF50E1018)
                            )
                        )
                )
            }
        } else {
            PerfAnimatedContent(
                targetState = effectiveHomeWallpaperUri,
                transitionSpec = {
                    fadeIn(animationSpec = tween(420, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(animationSpec = tween(300, easing = FastOutSlowInEasing))
                },
                label = "RnaTvWallpaperCrossfade"
            ) { targetUri ->
                val wallpaperRequest = remember(targetUri) {
                    ImageRequest.Builder(context)
                        .data(targetUri)
                        .size(1920, 1080)
                        .crossfade(false)
                        .build()
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = wallpaperRequest,
                        contentDescription = "RNA. TV Wallpaper",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (TvPerformanceMode.animationsDisabled) Modifier
                                else Modifier.graphicsLayer {
                                    scaleX = wallpaperScaleAnim.value
                                    scaleY = wallpaperScaleAnim.value
                                }
                            )
                    )

                    // Subtle top scrim for top navigation bar legibility & smooth bottom gradient under the apps area
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0x880B0C12),
                                    0.18f to Color(0x180B0C12),
                                    0.46f to Color(0x300B0C12),
                                    0.68f to Color(0xBE0E1018),
                                    1.0f to Color(0xF50E1018)
                                )
                            )
                    )
                }
            }
        }

        // 2. Main Foreground Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top Bar (Visible on Home & Apps; in Browser tab it shows for 5 seconds and auto-hides, reappearing when moving Up)
            val isTopBarVisible = !(tvTab == 2 && (isBrowserFullScreen || isBrowserTopBarAutoHidden))
            PerfAnimatedVisibility(
                visible = isTopBarVisible,
                enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(animationSpec = tween(240)) + fadeOut(animationSpec = tween(180))
            ) {
                if (ultraModeEnabled) {
                    UltraLiteTopBar(
                        activeProfile = activeProfile,
                        onProfileClick = { showProfileDialog = true },
                        selectedTab = tvTab,
                        showBrowserTab = !browserAsStandaloneApp,
                        onSelectTab = { nextTab ->
                            movingAppKey = null
                            isBrowserFullScreen = false
                            isBrowserTopBarAutoHidden = (nextTab == 2)
                            tvTab = nextTab
                        },
                        homeTabFocusRequester = homeTabFocusRequester,
                        downContentFocusRequester = activeDownFocusRequester,
                        currentTime = currentTime,
                        sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
                        onSearchClick = { showSearchUtilityDialog = true },
                        onAiAssistantClick = {
                            returnToControlPanelTabOnClose = null
                            initialWakeWordCommand = null
                            showVoiceAssistantOverlay = true
                        },
                        onDevicesClick = {
                            returnToControlPanelTabOnClose = null
                            showDevicesDrawer = true
                        },
                        onPowerHubClick = {
                            requireParentPinIfChildRestricted(
                                checkRestricted = { it.restrictControlPanelForKids },
                                title = "Unlock Control Panel"
                            ) {
                                returnToControlPanelTabOnClose = null
                                controlPanelTabToOpen = ControlPanelTab.HOME_LAYOUT
                                controlPanelLastTab = ControlPanelTab.HOME_LAYOUT
                                showTvPowerHubDialog = true
                            }
                        },
                        onHdmiClick = { showHdmiInputSelectorDialog = true },
                        onWallpaperClick = {
                            returnToControlPanelTabOnClose = null
                            showWallpaperDialog = true
                        },
                        onSettingsClick = {
                            requireParentPinIfChildRestricted(
                                checkRestricted = { it.restrictSettingsForKids },
                                title = "Unlock Settings"
                            ) {
                                launchNormalAndroidSettings(context)
                            }
                        }
                    )
                } else {
                    GoogleTvTopBar(
                        activeProfile = activeProfile,
                        onProfileClick = { showProfileDialog = true },
                        selectedTab = tvTab,
                        showBrowserTab = !browserAsStandaloneApp,
                        onSelectTab = { nextTab ->
                            movingAppKey = null
                            isBrowserFullScreen = false
                            isBrowserTopBarAutoHidden = (nextTab == 2)
                            tvTab = nextTab
                        },
                        homeTabFocusRequester = homeTabFocusRequester,
                        downContentFocusRequester = activeDownFocusRequester,
                        currentTime = currentTime,
                        sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
                        onSearchClick = {
                            showSearchUtilityDialog = true
                        },
                        onAiAssistantClick = {
                            returnToControlPanelTabOnClose = null
                            initialWakeWordCommand = null
                            showVoiceAssistantOverlay = true
                        },
                        onUpdatesClick = {
                            returnToControlPanelTabOnClose = null
                            showUpdatesDrawer = true
                        },
                        onDevicesClick = {
                            returnToControlPanelTabOnClose = null
                            showDevicesDrawer = true
                        },
                        onPowerHubClick = {
                            requireParentPinIfChildRestricted(
                                checkRestricted = { it.restrictControlPanelForKids },
                                title = "Unlock Control Panel"
                            ) {
                                returnToControlPanelTabOnClose = null
                                controlPanelTabToOpen = ControlPanelTab.HOME_LAYOUT
                                controlPanelLastTab = ControlPanelTab.HOME_LAYOUT
                                showTvPowerHubDialog = true
                            }
                        },
                        onHdmiClick = {
                            showHdmiInputSelectorDialog = true
                        },
                        onWallpaperClick = {
                            returnToControlPanelTabOnClose = null
                            showWallpaperDialog = true
                        },
                        onSettingsClick = {
                            requireParentPinIfChildRestricted(
                                checkRestricted = { it.restrictSettingsForKids },
                                title = "Unlock Settings"
                            ) {
                                launchNormalAndroidSettings(context)
                            }
                        }
                    )
                }
            }

            // Optional Home Widgets Strip & Optional Now Playing Mini-Player (both OFF by default)
            if (tvTab == 0 && (homeWidgetsEnabled || showNowPlayingWidget)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 38.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (homeWidgetsEnabled) {
                        TvHomeWidgetsStrip(
                            showClock = prefs.getBoolean(KEY_HOME_WIDGET_CLOCK, true),
                            showWeather = prefs.getBoolean(KEY_HOME_WIDGET_WEATHER, true),
                            showNetwork = prefs.getBoolean(KEY_HOME_WIDGET_NETWORK, true),
                            showStorage = prefs.getBoolean(KEY_HOME_WIDGET_STORAGE, true)
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    if (showNowPlayingWidget) {
                        TvNowPlayingMiniPlayer()
                    }
                }
            }

            // Interactive Android TV "Move" Mode Banner when an app is selected for live D-Pad moving
            PerfAnimatedVisibility(
                visible = movingAppKey != null,
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
            ) {
                val movingAppTitle = unifiedApps.find { it.uniqueKey == movingAppKey }?.title ?: "App"
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xEE181C2C),
                    border = BorderStroke(1.5.dp, AmberAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 38.dp, vertical = 4.dp)
                        .testTag("tv_move_mode_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenWith,
                                contentDescription = null,
                                tint = AmberAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Moving \"$movingAppTitle\" — Use D-Pad ◀ ▶ ▲ ▼ to move, press OK or Back to lock position",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                        Button(
                            onClick = { movingAppKey = null },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberAccent,
                                contentColor = Color(0xFF12131A)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Done", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Optional Accessibility Service Prompt Banner for TV Home Button Interception (Full D-Pad Navigable + Step-by-Step TV Instructions)
            var showAccessibilityInstructionsDialog by remember { mutableStateOf(false) }
            if (showAccessibilityBanner && !isAccessibilityEnabled && !(tvTab == 2 && isBrowserFullScreen)) {
                var enableBtnFocused by remember { mutableStateOf(false) }
                var dismissBtnFocused by remember { mutableStateOf(false) }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xEE141929),
                    border = BorderStroke(
                        width = if (enableBtnFocused || dismissBtnFocused) 2.dp else 1.2.dp,
                        color = if (enableBtnFocused || dismissBtnFocused) CyanPrimary else CyanPrimary.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 36.dp, vertical = 4.dp)
                        .testTag("tv_accessibility_notification_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CyanPrimary.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = CyanPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Enable RNA. TV Accessibility Service (Default Launcher & Home Key)",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "Settings → Device Preferences → Accessibility → RNA. TV → Enable (keeps Home & stock launcher locked to RNA. TV)",
                                    color = Color(0xFFB8C4E0),
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (dismissBtnFocused) Color.White else Color(0xFF20273D),
                                border = BorderStroke(
                                    width = if (dismissBtnFocused) 2.dp else 1.dp,
                                    color = if (dismissBtnFocused) CyanPrimary else Color(0x44FFFFFF)
                                ),
                                modifier = Modifier
                                    .onFocusChanged { dismissBtnFocused = it.isFocused }
                                    .focusable()
                                    .onKeyEvent { ev ->
                                        if (ev.type == KeyEventType.KeyDown &&
                                            (ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter)
                                        ) {
                                            showAccessibilityBanner = false
                                            true
                                        } else false
                                    }
                                    .clickable { showAccessibilityBanner = false }
                                    .testTag("tv_accessibility_banner_dismiss_btn")
                            ) {
                                Text(
                                    text = "Dismiss",
                                    color = if (dismissBtnFocused) Color(0xFF0A0E17) else Color(0xFFD6DEFF),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (enableBtnFocused) Color.White else CyanPrimary,
                                border = BorderStroke(
                                    width = if (enableBtnFocused) 2.5.dp else 1.dp,
                                    color = if (enableBtnFocused) EmeraldSuccess else CyanPrimary
                                ),
                                modifier = Modifier
                                    .onFocusChanged { enableBtnFocused = it.isFocused }
                                    .focusable()
                                    .onKeyEvent { ev ->
                                        if (ev.type == KeyEventType.KeyDown &&
                                            (ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter)
                                        ) {
                                            showAccessibilityInstructionsDialog = true
                                            true
                                        } else false
                                    }
                                    .clickable { showAccessibilityInstructionsDialog = true }
                                    .testTag("tv_accessibility_banner_enable_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = null,
                                        tint = Color(0xFF0A0E17),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "How to Enable",
                                        color = Color(0xFF0A0E17),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showAccessibilityInstructionsDialog) {
                val openSettingsFocusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    delay(60L)
                    runCatching { openSettingsFocusRequester.requestFocus() }
                }
                Dialog(onDismissRequest = { showAccessibilityInstructionsDialog = false }) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xFF121728),
                        border = BorderStroke(2.dp, CyanPrimary),
                        modifier = Modifier.width(580.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(26.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CyanPrimary.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, CyanPrimary),
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Security, contentDescription = null, tint = CyanPrimary)
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Enable RNA. TV Accessibility Service",
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 19.sp
                                    )
                                    Text(
                                        text = "Follow these quick steps on your Android TV remote:",
                                        color = CyanPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            val steps = listOf(
                                "1. Click 'Open TV Settings' below (or press the Settings gear button on your remote).",
                                "2. Navigate to Device Preferences (or System) → Accessibility.",
                                "3. Scroll down to Downloaded / Installed Services and select RNA. TV.",
                                "4. Turn Enable ON and select OK to confirm."
                            )
                            steps.forEach { stepText ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF192138),
                                    border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stepText,
                                        color = Color(0xFFE5ECFF),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                var closeFocused by remember { mutableStateOf(false) }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (closeFocused) Color.White else Color(0xFF20273D),
                                    border = BorderStroke(1.5.dp, if (closeFocused) CyanPrimary else Color(0x44FFFFFF)),
                                    modifier = Modifier
                                        .onFocusChanged { closeFocused = it.isFocused }
                                        .focusable()
                                        .onKeyEvent { ev ->
                                            if (ev.type == KeyEventType.KeyDown &&
                                                (ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter)
                                            ) {
                                                showAccessibilityInstructionsDialog = false
                                                true
                                            } else false
                                        }
                                        .clickable { showAccessibilityInstructionsDialog = false }
                                ) {
                                    Text(
                                        text = "Later",
                                        color = if (closeFocused) Color(0xFF0A0E17) else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                var openFocused by remember { mutableStateOf(false) }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (openFocused) Color.White else CyanPrimary,
                                    border = BorderStroke(2.dp, if (openFocused) EmeraldSuccess else CyanPrimary),
                                    modifier = Modifier
                                        .focusRequester(openSettingsFocusRequester)
                                        .onFocusChanged { openFocused = it.isFocused }
                                        .focusable()
                                        .onKeyEvent { ev ->
                                            if (ev.type == KeyEventType.KeyDown &&
                                                (ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter)
                                            ) {
                                                showAccessibilityInstructionsDialog = false
                                                try {
                                                    context.startActivity(
                                                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                    )
                                                } catch (_: Exception) {
                                                    runCatching {
                                                        context.startActivity(
                                                            Intent(Settings.ACTION_SETTINGS).apply {
                                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                            }
                                                        )
                                                    }
                                                }
                                                true
                                            } else false
                                        }
                                        .clickable {
                                            showAccessibilityInstructionsDialog = false
                                            try {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                )
                                            } catch (_: Exception) {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Settings.ACTION_SETTINGS).apply {
                                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                ) {
                                    Text(
                                        text = "Open TV Settings Now",
                                        color = Color(0xFF0A0E17),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Main Tab Body (0: Home, 1: Apps, 2: Browser) — Direct composition without cross-tab FocusRequester collisions
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (tvTab) {
                    0 -> if (ultraModeEnabled) {
                        UltraLiteHomeTab(
                            showRecentAppsRow = showRecentAppsRow,
                            singleRowHomeApps = singleRowHomeApps,
                            showYoutubeSearchBar = showYoutubeSearchBar,
                            youtubeSearchQuery = youtubeSearchQuery,
                            onYoutubeSearchQueryChange = { youtubeSearchQuery = it },
                            isYoutubeKeyboardOpen = showYoutubeHomeKeyboard || isYoutubeInlineEditing,
                            isYoutubeInlineEditing = isYoutubeInlineEditing,
                            onYoutubeInlineEditingChange = { editing -> isYoutubeInlineEditing = editing },
                            onOpenYoutubeRnaKeyboard = { showYoutubeHomeKeyboard = true },
                            onSubmitYoutubeSearch = { submitHomeYoutubeSearch(it) },
                            youtubeSearchFocusRequester = youtubeSearchFocusRequester,
                            youtubeSearchSubmitBtnFocusRequester = youtubeSearchSubmitBtnFocusRequester,
                            appIconShape = selectedAppIconShape,
                            recentApps = recentApps,
                            favoriteApps = favoriteApps,
                            topBarFocusRequester = homeTabFocusRequester,
                            firstContentFocusRequester = homeFirstItemFocusRequester,
                            movingAppKey = movingAppKey,
                            onMoveApp = { appKey, delta ->
                                moveAppInList(appKey = appKey, delta = delta, inFavoritesList = true)
                            },
                            onFinishMovingApp = {
                                movingAppKey = null
                                Toast.makeText(context, "App position saved", Toast.LENGTH_SHORT).show()
                            },
                            onLaunchApp = { app -> handleLaunchUnifiedApp(app) },
                            onLongPressRecentApp = { app -> contextMenuApp = app },
                            onLongPressApp = { app -> contextMenuApp = app },
                            onAddExistingAppsClick = { showAddFavoritesDialog = true },
                            onCreateRnaAppClick = { onOpenCreateWizard() }
                        )
                    } else {
                        GoogleTvHomeTab(
                            showRecentAppsRow = showRecentAppsRow,
                            singleRowHomeApps = singleRowHomeApps,
                            showYoutubeSearchBar = showYoutubeSearchBar,
                            youtubeSearchQuery = youtubeSearchQuery,
                            onYoutubeSearchQueryChange = { youtubeSearchQuery = it },
                            isYoutubeKeyboardOpen = showYoutubeHomeKeyboard || isYoutubeInlineEditing,
                            isYoutubeInlineEditing = isYoutubeInlineEditing,
                            onYoutubeInlineEditingChange = { editing -> isYoutubeInlineEditing = editing },
                            onOpenYoutubeRnaKeyboard = { showYoutubeHomeKeyboard = true },
                            onSubmitYoutubeSearch = { submitHomeYoutubeSearch(it) },
                            youtubeSearchFocusRequester = youtubeSearchFocusRequester,
                            youtubeSearchSubmitBtnFocusRequester = youtubeSearchSubmitBtnFocusRequester,
                            appIconShape = selectedAppIconShape,
                            recentApps = recentApps,
                            favoriteApps = favoriteApps,
                            topBarFocusRequester = homeTabFocusRequester,
                            firstContentFocusRequester = homeFirstItemFocusRequester,
                            movingAppKey = movingAppKey,
                            onMoveApp = { appKey, delta ->
                                moveAppInList(appKey = appKey, delta = delta, inFavoritesList = true)
                            },
                            onFinishMovingApp = {
                                movingAppKey = null
                                Toast.makeText(context, "App position saved", Toast.LENGTH_SHORT).show()
                            },
                            onLaunchApp = { app ->
                                handleLaunchUnifiedApp(app)
                            },
                            onLongPressRecentApp = { app ->
                                contextMenuApp = app
                            },
                            onLongPressApp = { app ->
                                contextMenuApp = app
                            },
                            onAddExistingAppsClick = { showAddFavoritesDialog = true },
                            onCreateRnaAppClick = { onOpenCreateWizard() },
                            onOpenRnaManagerClick = { onOpenRnaStudio(0) }
                        )
                    }
                    1 -> if (ultraModeEnabled) {
                        UltraLiteAppsTab(
                            allApps = allAppsSorted,
                            appIconShape = selectedAppIconShape,
                            topBarFocusRequester = homeTabFocusRequester,
                            firstContentFocusRequester = appsFirstItemFocusRequester,
                            movingAppKey = movingAppKey,
                            onMoveApp = { appKey, delta ->
                                moveAppInList(appKey = appKey, delta = delta, inFavoritesList = false)
                            },
                            onFinishMovingApp = {
                                movingAppKey = null
                                Toast.makeText(context, "App position saved", Toast.LENGTH_SHORT).show()
                            },
                            onLaunchApp = { app -> handleLaunchUnifiedApp(app) },
                            onLongPressApp = { app -> contextMenuApp = app },
                            onAddExistingAppsClick = { showAddFavoritesDialog = true },
                            onCreateRnaAppClick = { onOpenCreateWizard() }
                        )
                    } else {
                        GoogleTvAppsTab(
                            allApps = allAppsSorted,
                            appIconShape = selectedAppIconShape,
                            topBarFocusRequester = homeTabFocusRequester,
                            firstContentFocusRequester = appsFirstItemFocusRequester,
                            movingAppKey = movingAppKey,
                            onMoveApp = { appKey, delta ->
                                moveAppInList(appKey = appKey, delta = delta, inFavoritesList = false)
                            },
                            onFinishMovingApp = {
                                movingAppKey = null
                                Toast.makeText(context, "App position saved", Toast.LENGTH_SHORT).show()
                            },
                            onLaunchApp = { app ->
                                handleLaunchUnifiedApp(app)
                            },
                            onLongPressApp = { app ->
                                contextMenuApp = app
                            },
                            onAddExistingAppsClick = { showAddFavoritesDialog = true },
                            onCreateRnaAppClick = { onOpenCreateWizard() },
                            onOpenRnaManagerClick = { onOpenRnaStudio(0) }
                        )
                    }
                    else -> if (ultraModeEnabled) {
                        UltraLiteBrowserTab(
                            initialUrl = browserTargetUrl,
                            activeProfileId = activeProfile.id,
                            isolateProfileWebData = activeProfile.isolateBrowserData,
                            isFullScreen = isBrowserFullScreen,
                            onToggleFullScreen = { isBrowserFullScreen = it },
                            launcherTopBarFocusRequester = homeTabFocusRequester,
                            firstToolbarFocusRequester = browserFirstToolbarFocusRequester,
                            onExitToHomeTab = {
                                isBrowserFullScreen = false
                                isBrowserTopBarAutoHidden = false
                                tvTab = 0
                            }
                        )
                    } else {
                        TvBrowserTab(
                            initialUrl = browserTargetUrl,
                            activeProfileId = activeProfile.id,
                            isolateProfileWebData = activeProfile.isolateBrowserData,
                            isFullScreen = isBrowserFullScreen,
                            onToggleFullScreen = { isBrowserFullScreen = it },
                            isTopBarAutoHidden = isBrowserTopBarAutoHidden,
                            onTopBarAutoHideChange = { hidden -> isBrowserTopBarAutoHidden = hidden },
                            launcherTopBarFocusRequester = homeTabFocusRequester,
                            firstToolbarFocusRequester = browserFirstToolbarFocusRequester,
                            onExitToHomeTab = {
                                isBrowserFullScreen = false
                                isBrowserTopBarAutoHidden = false
                                tvTab = 0
                            },
                            onConvertWebsiteToRnaApp = { convertedApp ->
                                onConvertWebsiteToRnaApp(convertedApp)
                            }
                        )
                    }
                }
            }
        }

        // Aesthetic Floating Confirmation Pill when Wallpaper is Set
        PerfAnimatedVisibility(
            visible = showWallpaperAppliedBanner,
            enter = fadeIn(tween(260)) + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut(tween(320)) + slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 84.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xEE181B26),
                border = BorderStroke(1.5.dp, CyanPrimary),
                shadowElevation = 18.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CyanPrimary,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color(0xFF12131A),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = "RNA. TV Wallpaper Applied",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // 3. Night Eye-Care / Blue-Light Warmth Filter Overlay
        if (nightWarmthIntensity > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFF8C2B).copy(alpha = (nightWarmthIntensity * 0.42f).coerceIn(0f, 0.45f)))
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (nightWarmthIntensity * 0.45f).coerceIn(0f, 0.50f)))
            )
        }

        // 4. Ambient Screensaver Mode Overlay (Supports Photo Slideshow, Static, and Live Video Wallpapers)
        if (showAmbientScreensaver) {
            val ambientUri = if (slideshowConfig.useInAmbientScreensaver && slideshowPhotos.isNotEmpty()) {
                slideshowPhotos[slideshowIndex % slideshowPhotos.size]
            } else {
                activeWallpaperUri
            }
            val ambientModeType = if (slideshowConfig.useInAmbientScreensaver && slideshowPhotos.isNotEmpty()) {
                "STATIC"
            } else {
                wallpaperModeType
            }
            AmbientScreensaverOverlay(
                activeWallpaperUri = ambientUri,
                wallpaperModeType = ambientModeType,
                activeLiveWallpaperUri = activeLiveWallpaperUri,
                liveWallpaperResolution = liveWallpaperResolution,
                performanceMode = performanceModeEnabled,
                currentTime = currentTime,
                currentDate = currentDateStr,
                onExit = {
                    lastUserInteractionRealtimeMs = android.os.SystemClock.elapsedRealtime()
                    showAmbientScreensaver = false
                    reopenControlPanelIfNeeded()
                }
            )
        }

        // ── Modals & Dialogs ──

        // A. Local + Files + Web Search Utility Dialog (Routes web links directly into the integrated TV Browser Tab!)
        if (showSearchUtilityDialog) {
            TvSearchUtilityDialog(
                allApps = allAppsSorted,
                onLaunchApp = { app ->
                    handleLaunchUnifiedApp(app)
                },
                onInstallRnaFile = { uri ->
                    onInstallRnaUri(uri)
                },
                onOpenWebUrlInBrowser = { url, _ ->
                    showSearchUtilityDialog = false
                    browserTargetUrl = url
                    isBrowserTopBarAutoHidden = true
                    tvTab = 2
                },
                onDismiss = { showSearchUtilityDialog = false }
            )
        }

        // A1. Custom RNA. TV Input Selector Dialog (HDMI 1, HDMI 2, HDMI 3, AV, TV)
        if (showHdmiInputSelectorDialog) {
            RnaTvInputSelectorDialog(
                selectedInput = selectedTvInputSource,
                onSelectInput = { chosenInput ->
                    selectedTvInputSource = chosenInput
                    prefs.edit().putString("selected_tv_input_source", chosenInput).apply()
                    showHdmiInputSelectorDialog = false
                    launchTvHardwareInput(context, chosenInput)
                },
                onDismiss = { showHdmiInputSelectorDialog = false }
            )
        }

        // A2. Multi-User Profile Switcher & Editor Dialog
        if (showProfileDialog) {
            TvProfileSwitcherDialog(
                profiles = profiles,
                activeProfile = activeProfile,
                initialCreateNew = openProfileDialogInCreateMode,
                onSelectProfile = { chosen ->
                    openProfileDialogInCreateMode = false
                    switchActiveUserProfile(chosen)
                    Toast.makeText(context, "Switched to ${chosen.name}", Toast.LENGTH_SHORT).show()
                },
                onSaveProfile = { savedProfile, isNew ->
                    openProfileDialogInCreateMode = false
                    val enrichedProfile = if (isNew) {
                        savedProfile.copy(
                            wallpaperModeType = "STATIC",
                            liveWallpaperUri = "",
                            appIconShape = TvAppIconShape.CIRCLE.id,
                            singleRowHomeApps = false,
                            showRecentAppsRow = true,
                            ambientIdleMinutes = 5
                        )
                    } else {
                        savedProfile
                    }
                    val updatedList = if (isNew) {
                        profiles + enrichedProfile
                    } else {
                        profiles.map { if (it.id == enrichedProfile.id) enrichedProfile else it }
                    }
                    profiles = updatedList
                    saveTvProfiles(prefs, updatedList)
                    switchActiveUserProfile(enrichedProfile)
                },
                onDeleteProfile = { toDelete ->
                    if (profiles.size > 1) {
                        val remaining = profiles.filterNot { it.id == toDelete.id }
                        profiles = remaining
                        saveTvProfiles(prefs, remaining)
                        if (activeProfileId == toDelete.id) {
                            switchActiveUserProfile(remaining.first())
                        }
                    }
                },
                onUpdateProfilesList = { updatedList ->
                    profiles = updatedList
                    saveTvProfiles(prefs, updatedList)
                },
                onDismiss = {
                    openProfileDialogInCreateMode = false
                    showProfileDialog = false
                }
            )
        }

        // B. Control Panel Dialog (Switches to dedicated UltraLiteControlPanelDialog when Ultra Mode is ON)
        if (showTvPowerHubDialog) {
            val handleToggleRecentApps: (Boolean) -> Unit = { enabled ->
                onToggleRecentAppsRow(enabled)
                updateActiveProfileFields { it.copy(showRecentAppsRow = enabled) }
            }
            val handleToggleSingleRow: (Boolean) -> Unit = { enabled ->
                onToggleSingleRowHomeApps(enabled)
                updateActiveProfileFields { it.copy(singleRowHomeApps = enabled) }
            }
            val handleToggleYoutubeBar: (Boolean) -> Unit = { enabled ->
                showYoutubeSearchBar = enabled
                if (!enabled) {
                    showYoutubeHomeKeyboard = false
                    isYoutubeInlineEditing = false
                }
                prefs.edit().putBoolean(KEY_YOUTUBE_SEARCH_BAR_ENABLED, enabled).commit()
            }
            val handleSelectIconShape: (TvAppIconShape) -> Unit = { nextShape ->
                selectedAppIconShape = nextShape
                prefs.edit().putString("control_app_icon_shape", nextShape.id).commit()
                updateActiveProfileFields { it.copy(appIconShape = nextShape.id) }
            }
            val handleSelectLiveRes: (LiveWallpaperResolution) -> Unit = { nextRes ->
                liveWallpaperResolution = nextRes
                prefs.edit().putString("control_live_wallpaper_res", nextRes.id).commit()
            }
            val handleToggleLivePreview: (Boolean) -> Unit = { enabled ->
                liveWallpaperPreviewEnabled = enabled
                prefs.edit()
                    .putBoolean(KEY_LIVE_WALLPAPER_PREVIEW_ENABLED, enabled)
                    .putBoolean("control_live_wallpaper_preview_enabled", enabled)
                    .commit()
            }
            val handleSelectAmbient: (Int) -> Unit = { mins ->
                ambientIdleMinutes = mins
                lastUserInteractionRealtimeMs = android.os.SystemClock.elapsedRealtime()
                prefs.edit().putInt("control_ambient_idle_minutes", mins).commit()
                updateActiveProfileFields { it.copy(ambientIdleMinutes = mins) }
            }
            val handleToggleAskWho: (Boolean) -> Unit = { enabled ->
                askWhoIsWatchingOnBoot = enabled
                prefs.edit().putBoolean("ask_who_is_watching_on_boot", enabled).commit()
            }
            val handleToggleUsbAutoBack: (Boolean) -> Unit = { enabled ->
                usbBootAutoBackEnabled = enabled
                prefs.edit().putBoolean("control_usb_boot_auto_back", enabled).commit()
            }
            val handleToggleOpenAtBoot: (Boolean) -> Unit = { enabled ->
                openRnaAtBootEnabled = enabled
                prefs.edit().putBoolean(KEY_OPEN_RNA_AT_BOOT, enabled).commit()
            }
            val handleTogglePerfMode: (Boolean) -> Unit = { enabled ->
                performanceModeEnabled = enabled
                TvPerformanceMode.setPerformanceMode(context, enabled)
            }
            val handleToggleUltraMode: (Boolean) -> Unit = { enabled ->
                ultraModeEnabled = enabled
                TvPerformanceMode.setUltraMode(context, enabled)
            }
            val handleToggleBrowserFast: (Boolean) -> Unit = { enabled ->
                browserFastPerformanceMode = enabled
                prefs.edit().putBoolean("browser_fast_performance_mode", enabled).commit()
                context.getSharedPreferences(com.frostysys.WebContainerActivity.PREFS_WEB_CONTROLS, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean("browser_fast_performance_mode", enabled)
                    .commit()
            }
            val handleToggleBrowserStandalone: (Boolean) -> Unit = { enabled ->
                browserAsStandaloneApp = enabled
                prefs.edit().putBoolean(KEY_BROWSER_AS_STANDALONE_APP, enabled).commit()
                if (enabled && tvTab == 2) {
                    tvTab = 0
                    isBrowserTopBarAutoHidden = false
                }
            }
            val handleToggleHelpApp: (Boolean) -> Unit = { enabled ->
                helpAppEnabled = enabled
                prefs.edit().putBoolean(KEY_HELP_APP_ENABLED, enabled).commit()
            }
            val handleToggleAdbApp: (Boolean) -> Unit = { enabled ->
                adbAppEnabled = enabled
                prefs.edit().putBoolean(KEY_ADB_APP_ENABLED, enabled).commit()
            }
            val handleOpenAdbTools: () -> Unit = {
                val returnTab = controlPanelLastTab
                try {
                    val intent = Intent(context, com.frostysys.RnaAdbToolsActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    controlPanelTabToOpen = returnTab
                    context.startActivity(intent)
                } catch (_: Exception) {
                    returnToControlPanelTabOnClose = returnTab
                    showTvPowerHubDialog = false
                    showAdbAppScreen = true
                }
            }
            val handleToggleAutoKillBg: (Boolean) -> Unit = { enabled ->
                autoKillBackgroundApps = enabled
                TvResourceOptimizer.setAutoKillBackgroundEnabled(context, enabled)
            }
            val handleToggleUpdateReminders: (Boolean) -> Unit = { enabled ->
                updateRemindersEnabled = enabled
                RnaUpdateManager.setUpdateRemindersEnabled(context, enabled)
            }
            val handleToggleSplash: (Boolean) -> Unit = { enabled ->
                splashScreenEnabled = enabled
                prefs.edit()
                    .putBoolean(KEY_SPLASH_SCREEN_ENABLED, enabled)
                    .putBoolean("splash_screen_enabled", enabled)
                    .commit()
            }
            val handleToggleReplaceAssistant: (Boolean) -> Unit = { enabled ->
                replaceGoogleAssistantEnabled = enabled
                prefs.edit().putBoolean(RnaHomeInterceptorService.KEY_REPLACE_GOOGLE_ASSISTANT, enabled).commit()
            }
            val handleToggleAiTts: (Boolean) -> Unit = { enabled ->
                aiTtsEnabled = enabled
                prefs.edit().putBoolean("ai_tts_enabled", enabled).commit()
            }
            val handleToggleRnaAiApp: (Boolean) -> Unit = { enabled ->
                rnaAiAppEnabled = enabled
                prefs.edit().putBoolean(KEY_RNAAI_ENABLED_IN_CONTROL_PANEL, enabled).commit()
            }
            val handleOpenRnaAiSettings: () -> Unit = {
                val returnTab = controlPanelLastTab
                try {
                    val intent = Intent(context, com.frostysys.RnaAiActivity::class.java).apply {
                        putExtra(com.frostysys.RnaAiActivity.EXTRA_INITIAL_TAB, 2)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    controlPanelTabToOpen = returnTab
                    context.startActivity(intent)
                } catch (_: Exception) {
                    returnToControlPanelTabOnClose = returnTab
                    showTvPowerHubDialog = false
                    rnaAiInitialSection = 2
                    showRnaAiFullScreenApp = true
                }
            }
            val handleOpenSetupWizard: () -> Unit = {
                returnToControlPanelTabOnClose = null
                showTvPowerHubDialog = false
                showFirstRunSetupWizard = true
            }

            LauncherControlPanelSwitch(
                ultraModeEnabled = ultraModeEnabled,
                context = context,
                initialTab = controlPanelTabToOpen,
                onTabChanged = { tab -> controlPanelLastTab = tab },
                showRecentAppsRow = showRecentAppsRow,
                onToggleRecentAppsRow = handleToggleRecentApps,
                singleRowHomeApps = singleRowHomeApps,
                onToggleSingleRowHomeApps = handleToggleSingleRow,
                showYoutubeSearchBar = showYoutubeSearchBar,
                onToggleYoutubeSearchBar = handleToggleYoutubeBar,
                onClearRecentApps = onClearRecentApps,
                performanceModeEnabled = performanceModeEnabled,
                onTogglePerformanceMode = handleTogglePerfMode,
                onToggleUltraMode = handleToggleUltraMode,
                browserFastPerformanceMode = browserFastPerformanceMode,
                onToggleBrowserFastPerformanceMode = handleToggleBrowserFast,
                browserAsStandaloneApp = browserAsStandaloneApp,
                onToggleBrowserAsStandaloneApp = handleToggleBrowserStandalone,
                helpAppEnabled = helpAppEnabled,
                onToggleHelpAppEnabled = handleToggleHelpApp,
                adbAppEnabled = adbAppEnabled,
                onToggleAdbAppEnabled = handleToggleAdbApp,
                onOpenAdbTools = handleOpenAdbTools,
                autoKillBackgroundApps = autoKillBackgroundApps,
                onToggleAutoKillBackgroundApps = handleToggleAutoKillBg,
                updateRemindersEnabled = updateRemindersEnabled,
                onToggleUpdateReminders = handleToggleUpdateReminders,
                splashScreenEnabled = splashScreenEnabled,
                onToggleSplashScreen = handleToggleSplash,
                selectedAppIconShape = selectedAppIconShape,
                onSelectAppIconShape = handleSelectIconShape,
                liveWallpaperResolution = liveWallpaperResolution,
                onSelectLiveWallpaperResolution = handleSelectLiveRes,
                liveWallpaperPreviewEnabled = liveWallpaperPreviewEnabled,
                onToggleLiveWallpaperPreview = handleToggleLivePreview,
                ambientIdleMinutes = ambientIdleMinutes,
                onSelectAmbientIdleMinutes = handleSelectAmbient,
                askWhoIsWatchingOnBoot = askWhoIsWatchingOnBoot,
                onToggleAskWhoIsWatchingOnBoot = handleToggleAskWho,
                usbBootAutoBackEnabled = usbBootAutoBackEnabled,
                onToggleUsbBootAutoBack = handleToggleUsbAutoBack,
                openRnaAtBootEnabled = openRnaAtBootEnabled,
                onToggleOpenRnaAtBoot = handleToggleOpenAtBoot,
                replaceGoogleAssistantEnabled = replaceGoogleAssistantEnabled,
                onToggleReplaceGoogleAssistant = handleToggleReplaceAssistant,
                aiTtsEnabled = aiTtsEnabled,
                onToggleAiTts = handleToggleAiTts,
                rnaAiAppEnabled = rnaAiAppEnabled,
                onToggleRnaAiAppEnabled = handleToggleRnaAiApp,
                onOpenRnaAiSettings = handleOpenRnaAiSettings,
                onOpenKeyRemapper = {
                    returnToControlPanelTabOnClose = controlPanelLastTab
                    showTvPowerHubDialog = false
                    showKeyRemapperScreen = true
                },
                onOpenTriggersAndMacros = {
                    returnToControlPanelTabOnClose = controlPanelLastTab
                    showTvPowerHubDialog = false
                    showTriggersAndMacrosScreen = true
                },
                onOpenKeyLinksEditor = {
                    returnToControlPanelTabOnClose = controlPanelLastTab
                    showTvPowerHubDialog = false
                    showKeyLinksEditor = true
                },
                onOpenVoiceAssistant = {
                    returnToControlPanelTabOnClose = controlPanelLastTab
                    showTvPowerHubDialog = false
                    initialWakeWordCommand = null
                    showVoiceAssistantOverlay = true
                },
                onOpenUpdatesDrawer = {
                    returnToControlPanelTabOnClose = controlPanelLastTab
                    showTvPowerHubDialog = false
                    showUpdatesDrawer = true
                },
                onOpenWallpapers = {
                    returnToControlPanelTabOnClose = controlPanelLastTab
                    showTvPowerHubDialog = false
                    showWallpaperDialog = true
                },
                onOpenDevices = {
                    returnToControlPanelTabOnClose = controlPanelLastTab
                    showTvPowerHubDialog = false
                    showDevicesDrawer = true
                },
                onOpenRnaStudioSettings = {
                    ControlPanelReturnState.returnToFunctionsFromStudio = true
                    showTvPowerHubDialog = false
                    onOpenRnaStudio(3)
                },
                onOpenSetupWizard = handleOpenSetupWizard,
                sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
                onSetSleepTimerMinutes = { minutes -> sleepTimerRemainingSeconds = minutes * 60 },
                nightWarmthIntensity = nightWarmthIntensity,
                onChangeNightWarmth = { value ->
                    nightWarmthIntensity = value
                    prefs.edit().putFloat("night_warmth_intensity", value).apply()
                },
                onLaunchAmbientMode = {
                    returnToControlPanelTabOnClose = controlPanelLastTab
                    showTvPowerHubDialog = false
                    showAmbientScreensaver = true
                },
                showScreenTimeAsApp = showScreenTimeAsApp,
                onToggleScreenTimeAsApp = { enabled ->
                    showScreenTimeAsApp = enabled
                    prefs.edit().putBoolean(KEY_SHOW_SCREEN_TIME_AS_APP, enabled).apply()
                },
                showNowPlayingWidget = showNowPlayingWidget,
                onToggleNowPlayingWidget = { enabled ->
                    showNowPlayingWidget = enabled
                    prefs.edit().putBoolean(KEY_SHOW_NOW_PLAYING_WIDGET, enabled).apply()
                },
                homeWidgetsEnabled = homeWidgetsEnabled,
                onToggleHomeWidgets = { enabled ->
                    homeWidgetsEnabled = enabled
                    prefs.edit().putBoolean(KEY_HOME_WIDGETS_ENABLED, enabled).apply()
                },
                isParentProfile = activeProfile.isParentProfile,
                onOpenParentsApp = {
                    returnToControlPanelTabOnClose = controlPanelLastTab
                    showTvPowerHubDialog = false
                    showParentsAppDialog = true
                },
                onOpenBackupRestore = {
                    returnToControlPanelTabOnClose = controlPanelLastTab
                    showTvPowerHubDialog = false
                    showBackupRestoreDialog = true
                },
                onOpenScreenTime = {
                    returnToControlPanelTabOnClose = controlPanelLastTab
                    showTvPowerHubDialog = false
                    showScreenTimeDialog = true
                },
                onOpenCustomDisplay = {
                    returnToControlPanelTabOnClose = controlPanelLastTab
                    showTvPowerHubDialog = false
                    showCustomDisplayDialog = true
                },
                onOpenSlideshowManager = {
                    returnToControlPanelTabOnClose = controlPanelLastTab
                    showTvPowerHubDialog = false
                    showSlideshowManagerDialog = true
                },
                onDismiss = {
                    returnToControlPanelTabOnClose = null
                    showTvPowerHubDialog = false
                }
            )
        }

        // v3.9 Feature Modals
        if (showParentsAppDialog) {
            TvParentsAppDialog(
                profiles = profiles,
                activeProfile = activeProfile,
                onUpdateProfiles = { updatedList ->
                    profiles = updatedList
                    saveTvProfiles(prefs, updatedList)
                },
                onDismiss = {
                    showParentsAppDialog = false
                    reopenControlPanelIfNeeded()
                }
            )
        }

        if (showBackupRestoreDialog) {
            TvBackupRestoreDialog(
                onRestoreCompleted = {
                    profiles = loadTvProfiles(prefs)
                    activeProfileId = getActiveTvProfileId(prefs)
                    TvSlideshowManager.init(context)
                    TvCustomDisplayPrefs.init(context)
                    showScreenTimeAsApp = prefs.getBoolean(KEY_SHOW_SCREEN_TIME_AS_APP, false)
                    showNowPlayingWidget = prefs.getBoolean(KEY_SHOW_NOW_PLAYING_WIDGET, false)
                    homeWidgetsEnabled = prefs.getBoolean(KEY_HOME_WIDGETS_ENABLED, false)
                    showBackupRestoreDialog = false
                },
                onDismiss = {
                    showBackupRestoreDialog = false
                    reopenControlPanelIfNeeded()
                }
            )
        }

        if (showScreenTimeDialog) {
            TvScreenTimeDashboardDialog(
                onDismiss = {
                    showScreenTimeDialog = false
                    reopenControlPanelIfNeeded()
                }
            )
        }

        if (showCustomDisplayDialog) {
            TvCustomDisplayDialog(
                onDismiss = {
                    showCustomDisplayDialog = false
                    reopenControlPanelIfNeeded()
                }
            )
        }

        if (showSlideshowManagerDialog) {
            TvSlideshowManagerDialog(
                onStartScreensaverNow = {
                    showAmbientScreensaver = true
                },
                onDismiss = {
                    showSlideshowManagerDialog = false
                    reopenControlPanelIfNeeded()
                }
            )
        }

        pendingParentalPinAction?.let { unlockedAction ->
            val cfg = TvParentalControlsEngine.loadConfig(context)
            TvPinPadDialog(
                title = pendingParentalPinTitle.ifBlank { "Enter Parent PIN" },
                isSettingNewPin = false,
                expectedPinHash = cfg.parentPinHash,
                onPinVerified = {
                    pendingParentalPinAction = null
                    unlockedAction()
                },
                onDismiss = { pendingParentalPinAction = null }
            )
        }

        // C1. App Context Menu Dialog (Triggered by Long-Press or Menu Button on an App Icon)
        contextMenuApp?.let { targetApp ->
            AppContextMenuDialog(
                app = targetApp,
                onDismiss = { contextMenuApp = null },
                onStartMoveMode = {
                    contextMenuApp = null
                    movingAppKey = targetApp.uniqueKey
                },
                onToggleFavorite = {
                    val nextFav = !targetApp.isFavorite
                    toggleAppFavoriteStatus(targetApp, nextFav)
                    contextMenuApp = null
                    Toast.makeText(
                        context,
                        if (nextFav) "Added ${targetApp.title} to Favorites" else "Removed ${targetApp.title} from Favorites",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onViewAppDetails = {
                    contextMenuApp = null
                    appDetailsTarget = targetApp
                },
                onExportApp = {
                    contextMenuApp = null
                    if (targetApp.isRnaWebApp && targetApp.rnaApp != null) {
                        onExportRnaApp(targetApp.rnaApp)
                    }
                },
                onUninstallApp = {
                    contextMenuApp = null
                    // Open App Info instead of directly launching the package uninstaller dialog!
                    when {
                        targetApp.packageName == RNAAI_PACKAGE_NAME ||
                            targetApp.packageName == RNA_FILE_EXPLORER_PACKAGE_NAME ||
                            targetApp.packageName == RNA_BROWSER_APP_PACKAGE_NAME ||
                            targetApp.packageName == RNA_HELP_PACKAGE_NAME ||
                            targetApp.packageName == RNA_ADB_PACKAGE_NAME -> {
                            appDetailsTarget = targetApp
                        }
                        targetApp.isRnaWebApp -> {
                            appDetailsTarget = targetApp
                        }
                        else -> {
                            try {
                                val detailsIntent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:${targetApp.packageName}")
                                ).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(detailsIntent)
                            } catch (_: Exception) {
                                appDetailsTarget = targetApp
                            }
                        }
                    }
                },
                onDisableHelpApp = if (targetApp.packageName == RNA_HELP_PACKAGE_NAME) {
                    {
                        contextMenuApp = null
                        helpAppEnabled = false
                        prefs.edit().putBoolean(KEY_HELP_APP_ENABLED, false).commit()
                        Toast.makeText(
                            context,
                            "Help app disabled. Re-enable anytime in Control Panel → Performance & AI.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    null
                },
                onCustomizeApp = {
                    contextMenuApp = null
                    customizingApp = targetApp
                }
            )
        }

        // C2. View App Details Dialog
        appDetailsTarget?.let { targetApp ->
            AppDetailsDialog(
                app = targetApp,
                onDismiss = { appDetailsTarget = null },
                onLaunchApp = {
                    appDetailsTarget = null
                    handleLaunchUnifiedApp(targetApp)
                },
                onExportApp = {
                    if (targetApp.isRnaWebApp && targetApp.rnaApp != null) {
                        onExportRnaApp(targetApp.rnaApp)
                    }
                },
                onUninstallApp = {
                    appDetailsTarget = null
                    uninstallUnifiedApp(targetApp)
                },
                onOpenSystemAppInfo = {
                    appDetailsTarget = null
                    try {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${targetApp.packageName}")
                        ).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        launchNormalAndroidSettings(context)
                    }
                }
            )
        }

        // C3. Customize App Logo / Name Modal (Includes "Revert to Original Logo")
        customizingApp?.let { targetApp ->
            val currentList = if (tvTab == 0) favoriteApps else allAppsSorted
            val currentIndex = currentList.indexOfFirst { it.uniqueKey == targetApp.uniqueKey }

            CustomizeAndRearrangeAppDialog(
                app = targetApp,
                canMoveLeft = currentIndex > 0,
                canMoveRight = currentIndex >= 0 && currentIndex < currentList.size - 1,
                onDismiss = { customizingApp = null },
                onMoveDirection = { delta ->
                    moveAppInList(
                        appKey = targetApp.uniqueKey,
                        delta = delta,
                        inFavoritesList = (tvTab == 0)
                    )
                },
                onRevertToOriginalLogo = {
                    if (targetApp.isRnaWebApp && targetApp.rnaApp != null) {
                        val defaultFavicon = if (targetApp.rnaApp.sourceType == "URL") {
                            com.frostysys.ui.wizard.buildFaviconUrlForWebsite(targetApp.rnaApp.sourceUriOrContent)
                        } else null
                        onUpdateRnaApp(
                            targetApp.rnaApp.copy(
                                iconBase64 = defaultFavicon,
                                bannerBase64 = defaultFavicon
                            )
                        )
                    }
                    onSaveTvCustomization(
                        TvAppCustomEntity(
                            packageName = targetApp.packageName,
                            customTitle = targetApp.title,
                            customLogoUri = null,
                            isFavorite = targetApp.isFavorite,
                            favoriteOrder = targetApp.favoriteOrder,
                            allAppsOrder = targetApp.allAppsOrder
                        )
                    )
                    Toast.makeText(context, "Reverted ${targetApp.title} to original logo", Toast.LENGTH_SHORT).show()
                    customizingApp = null
                },
                onSaveCustomNameAndLogo = { newTitle, newLogoUri, isFav ->
                    if (!newLogoUri.isNullOrBlank()) {
                        decodeDataUriToImageBitmap(newLogoUri)?.let { bmp ->
                            TvAppRamCache.iconBitmaps[newLogoUri] = bmp
                        }
                    }
                    if (targetApp.isRnaWebApp && targetApp.rnaApp != null) {
                        onUpdateRnaApp(
                            targetApp.rnaApp.copy(
                                title = newTitle,
                                iconBase64 = newLogoUri,
                                bannerBase64 = newLogoUri,
                                isTvFavorite = isFav
                            )
                        )
                    }
                    onSaveTvCustomization(
                        TvAppCustomEntity(
                            packageName = targetApp.packageName,
                            customTitle = newTitle,
                            customLogoUri = newLogoUri,
                            isFavorite = isFav,
                            favoriteOrder = targetApp.favoriteOrder,
                            allAppsOrder = targetApp.allAppsOrder
                        )
                    )
                    customizingApp = null
                },
                onOpenInRnaStudio = {
                    customizingApp = null
                    onOpenRnaStudio(2)
                }
            )
        }

        // D. Add Existing Apps to Home Favorites Dialog (with real App Icons & sequential ordering)
        if (showAddFavoritesDialog) {
            AddExistingAppsToHomeDialog(
                allApps = allAppsSorted,
                onToggleFavorite = { app, isFav ->
                    toggleAppFavoriteStatus(app, isFav)
                },
                onCreateNewRnaApp = {
                    showAddFavoritesDialog = false
                    onOpenCreateWizard()
                },
                onOpenRnaStudio = {
                    showAddFavoritesDialog = false
                    onOpenRnaStudio(0)
                },
                onDismiss = { showAddFavoritesDialog = false }
            )
        }

        // E. Wallpapers Dialog ("Wallpapers" with Static & Live Pill Buttons, optional 360p Live Previews, File Explorer Picker & Browser Search)
        if (showWallpaperDialog) {
            WallpaperCustomizerDialog(
                activeWallpaperUri = activeWallpaperUri,
                activeLiveWallpaperUri = activeLiveWallpaperUri,
                wallpaperModeType = wallpaperModeType,
                liveWallpaperPreviewEnabled = liveWallpaperPreviewEnabled,
                onSelectWallpaper = { selectedUri ->
                    returnToControlPanelTabOnClose = null
                    applyWallpaperWithAnimation(selectedUri)
                    showWallpaperDialog = false
                },
                onSelectLiveWallpaper = { selectedLiveUri ->
                    returnToControlPanelTabOnClose = null
                    applyWallpaperWithAnimation(selectedLiveUri)
                    showWallpaperDialog = false
                },
                onOpenFileExplorerForStatic = {
                    showWallpaperDialog = false
                    fileExplorerPickerMode = FileExplorerPickerMode.IMAGES_FOR_WALLPAPER
                },
                onOpenFileExplorerForLive = {
                    showWallpaperDialog = false
                    fileExplorerPickerMode = FileExplorerPickerMode.VIDEOS_FOR_LIVE_WALLPAPER
                },
                onSearchStaticWallpapersInBrowser = {
                    returnToControlPanelTabOnClose = null
                    showWallpaperDialog = false
                    browserTargetUrl = "https://www.google.com/search?tbm=isch&q=uhd+tv+wallpapers"
                    isBrowserTopBarAutoHidden = true
                    tvTab = 2
                },
                onDownloadLiveWallpapersInBrowser = {
                    returnToControlPanelTabOnClose = null
                    showWallpaperDialog = false
                    browserTargetUrl = "https://www.google.com/search?q=free+live+wallpaper+loop+mp4+download"
                    isBrowserTopBarAutoHidden = true
                    tvTab = 2
                },
                onDismiss = {
                    showWallpaperDialog = false
                    reopenControlPanelIfNeeded()
                }
            )
        }

        // E2. Full-Screen Focus-Trapping RNA File Explorer Dialog (Custom Static Image Wallpaper, Live Video Wallpaper, or Standalone)
        fileExplorerPickerMode?.let { mode ->
            Dialog(
                onDismissRequest = { fileExplorerPickerMode = null },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                RnaFileExplorerScreen(
                    pickerMode = mode,
                    onSelectWallpaperImage = { chosenImgUri ->
                        returnToControlPanelTabOnClose = null
                        fileExplorerPickerMode = null
                        applyWallpaperWithAnimation(chosenImgUri)
                    },
                    onSelectLiveWallpaperVideo = { chosenVidUri ->
                        returnToControlPanelTabOnClose = null
                        fileExplorerPickerMode = null
                        applyWallpaperWithAnimation(chosenVidUri)
                    },
                    onClose = { fileExplorerPickerMode = null }
                )
            }
        }

        // E3. Full-Screen Key Links Editor Overlay (BUTTON_1..BUTTON_16 + Xbox Keycodes + Custom Keycode Editor)
        if (showKeyLinksEditor) {
            TvKeyLinksEditorOverlay(
                visible = true,
                onDismiss = {
                    showKeyLinksEditor = false
                    reopenControlPanelIfNeeded()
                }
            )
        }

        // F. Wire Autonomous Agent Controller & RnaAiToolsEngine to current Launcher Activity, Apps, Browser & Home navigation
        LaunchedEffect(allAppsSorted, unifiedApps) {
            RnaAiToolsEngine.onApplyWallpaperCallback = { wpNameOrUri, targetProfName ->
                applyWallpaperWithAnimation(wpNameOrUri, targetProfName)
            }
            RnaAiToolsEngine.onSwitchProfileByNameCallback = { profName ->
                val matchedProf = profiles.firstOrNull { it.name.equals(profName, ignoreCase = true) }
                if (matchedProf != null) {
                    switchActiveUserProfile(matchedProf)
                    Toast.makeText(context, "Switched to profile ${matchedProf.name}", Toast.LENGTH_SHORT).show()
                }
            }
            RnaAiToolsEngine.onApplyControlPanelSettingCallback = { key, value ->
                val boolVal = value.lowercase(Locale.US) in setOf("true", "on", "1", "yes", "enabled", "enable")
                when (key) {
                    "icon_shape", "app_icon_shape" -> {
                        val shape = TvAppIconShape.fromId(value)
                        selectedAppIconShape = shape
                        updateActiveProfileFields { it.copy(appIconShape = shape.id) }
                    }
                    "ambient_idle", "ambient_idle_minutes" -> {
                        val mins = value.filter { it.isDigit() }.toIntOrNull() ?: 5
                        ambientIdleMinutes = mins
                        lastUserInteractionRealtimeMs = android.os.SystemClock.elapsedRealtime()
                        updateActiveProfileFields { it.copy(ambientIdleMinutes = mins) }
                    }
                    "live_res", "live_wallpaper_res" -> {
                        val norm = if (value.endsWith("p", ignoreCase = true)) value else "${value}p"
                        liveWallpaperResolution = LiveWallpaperResolution.fromId(norm)
                    }
                    "live_wallpaper_preview", "live_preview" -> {
                        liveWallpaperPreviewEnabled = boolVal
                        prefs.edit().putBoolean(KEY_LIVE_WALLPAPER_PREVIEW_ENABLED, boolVal).commit()
                    }
                    "performance_mode", "perf_mode" -> {
                        performanceModeEnabled = boolVal
                        TvPerformanceMode.setPerformanceMode(context, boolVal)
                    }
                    "ultra_mode", "lite_mode" -> {
                        ultraModeEnabled = boolVal
                        TvPerformanceMode.setUltraMode(context, boolVal)
                    }
                    "splash_screen", "splash" -> {
                        splashScreenEnabled = boolVal
                    }
                    "usb_boot_auto_back" -> {
                        usbBootAutoBackEnabled = boolVal
                    }
                    "rna_ai", "rna_ai_enabled" -> {
                        rnaAiAppEnabled = boolVal
                    }
                }
            }
            RnaAiToolsEngine.onLaunchAppCallback = { targetPkgOrName ->
                val matched = unifiedApps.firstOrNull {
                    it.packageName.equals(targetPkgOrName, ignoreCase = true) ||
                        it.title.equals(targetPkgOrName, ignoreCase = true)
                }
                if (matched != null) {
                    handleLaunchUnifiedApp(matched)
                } else {
                    val pm = context.packageManager
                    val intent = pm.getLeanbackLaunchIntentForPackage(targetPkgOrName)
                        ?: pm.getLaunchIntentForPackage(targetPkgOrName)
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                    }
                }
            }

            RnaAutonomousAgentController.activeActivityRef = java.lang.ref.WeakReference(context as? android.app.Activity)
            RnaAutonomousAgentController.installedAppsSnapshot = allAppsSorted
            RnaAutonomousAgentController.onNavigateHomeCallback = {
                showRnaAiFullScreenApp = false
                isBrowserFullScreen = false
                isBrowserTopBarAutoHidden = false
                tvTab = 0
                runCatching {
                    val homeIntent = Intent(context, com.frostysys.MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        putExtra(com.frostysys.MainActivity.EXTRA_OPEN_TV_LAUNCHER, true)
                    }
                    context.startActivity(homeIntent)
                }
            }
            RnaAutonomousAgentController.onOpenUrlInBrowserCallback = { targetUrl ->
                showRnaAiFullScreenApp = false
                browserTargetUrl = targetUrl
                isBrowserTopBarAutoHidden = true
                tvTab = 2
                prefs.edit().putString("pending_external_browser_url", targetUrl).apply()
                runCatching {
                    val browserIntent = Intent(context, com.frostysys.MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        putExtra(com.frostysys.MainActivity.EXTRA_OPEN_TV_LAUNCHER, true)
                        putExtra(com.frostysys.MainActivity.EXTRA_OPEN_TV_BROWSER_URL, targetUrl)
                    }
                    context.startActivity(browserIntent)
                }
            }
            RnaAutonomousAgentController.onLaunchAppCallback = { targetPkgOrName ->
                val trimmedTarget = targetPkgOrName.trim()
                if (RnaAutonomousAgentController.isExternalBrowserNameOrPackage(trimmedTarget)) {
                    showRnaAiFullScreenApp = false
                    browserTargetUrl = "https://www.google.com"
                    isBrowserTopBarAutoHidden = true
                    tvTab = 2
                } else if (trimmedTarget.equals("rnaai", ignoreCase = true) || trimmedTarget.equals("rna ai", ignoreCase = true) || trimmedTarget.equals(RNAAI_PACKAGE_NAME, ignoreCase = true)) {
                    try {
                        val intent = Intent(context, com.frostysys.RnaAiActivity::class.java).apply {
                            putExtra(com.frostysys.RnaAiActivity.EXTRA_INITIAL_TAB, 0)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        rnaAiInitialSection = 0
                        showRnaAiFullScreenApp = true
                    }
                } else {
                    val matchedApp = unifiedApps.firstOrNull {
                        it.packageName.equals(trimmedTarget, ignoreCase = true)
                    } ?: unifiedApps.firstOrNull {
                        it.title.equals(trimmedTarget, ignoreCase = true) ||
                            it.title.contains(trimmedTarget, ignoreCase = true) ||
                            trimmedTarget.contains(it.title, ignoreCase = true)
                    }
                    if (matchedApp != null && RnaAutonomousAgentController.isExternalBrowserNameOrPackage(matchedApp.packageName)) {
                        showRnaAiFullScreenApp = false
                        browserTargetUrl = "https://www.google.com"
                        isBrowserTopBarAutoHidden = true
                        tvTab = 2
                    } else if (matchedApp != null) {
                        showRnaAiFullScreenApp = false
                        handleLaunchUnifiedApp(matchedApp)
                    } else {
                        val pm = context.packageManager
                        val launchIntent = pm.getLeanbackLaunchIntentForPackage(trimmedTarget)
                            ?: pm.getLaunchIntentForPackage(trimmedTarget)
                        if (launchIntent != null) {
                            showRnaAiFullScreenApp = false
                            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(launchIntent)
                            // Keep the Agent glow & HUD visible on top of external apps!
                            RnaAutonomousAgentController.onSyncSystemOverlayCallback?.invoke()
                            if (RnaAutonomousAgentController.isAgentModeActive.value &&
                                !RnaHomeInterceptorService.isAccessibilityServiceEnabled(context)
                            ) {
                                scope.launch {
                                    delay(400L)
                                    val overlayIntent = Intent(context, com.frostysys.RnaAssistantOverlayActivity::class.java).apply {
                                        addFlags(
                                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                                Intent.FLAG_ACTIVITY_NO_ANIMATION
                                        )
                                    }
                                    runCatching { context.startActivity(overlayIntent) }
                                }
                            }
                        } else {
                            showRnaAiFullScreenApp = false
                            browserTargetUrl = "https://www.google.com/search?q=${Uri.encode(trimmedTarget)}"
                            isBrowserTopBarAutoHidden = true
                            tvTab = 2
                        }
                    }
                }
            }

            // Wire RNA Controller Network Bridge (Phone Remote + Dual Xbox Wireless Controller Server)
            RnaControllerNetworkBridge.ensureTvControllerServerStarted(context)
            RnaControllerNetworkBridge.updateExportedTvAppsFromUnifiedList(allAppsSorted)
            RnaControllerNetworkBridge.onRemoteNavigateHome = {
                showRnaAiFullScreenApp = false
                showDevicesDrawer = false
                showUpdatesDrawer = false
                isBrowserFullScreen = false
                isBrowserTopBarAutoHidden = false
                tvTab = 0
            }
            RnaControllerNetworkBridge.onRemoteOpenRecentApps = {
                showRecentAppsOverlayInLauncher = !showRecentAppsOverlayInLauncher
            }
            RnaControllerNetworkBridge.onRemoteOpenTaskbar = {
                showQuickAppsTaskbarInLauncher = !showQuickAppsTaskbarInLauncher
            }
            RnaControllerNetworkBridge.onRemoteOpenAiBar = {
                initialWakeWordCommand = null
                showVoiceAssistantOverlay = true
            }
            RnaControllerNetworkBridge.onRemoteLaunchAppByPackage = { targetPkg ->
                val matched = unifiedApps.firstOrNull {
                    it.packageName.equals(targetPkg, ignoreCase = true)
                }
                if (matched != null) {
                    handleLaunchUnifiedApp(matched)
                } else {
                    val pm = context.packageManager
                    val launchIntent = pm.getLeanbackLaunchIntentForPackage(targetPkg)
                        ?: pm.getLaunchIntentForPackage(targetPkg)
                    if (launchIntent != null) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(launchIntent)
                    }
                }
            }
        }

        // F2. Full-Screen RNA AI TV Application (fallback in-process overlay if Activity launch fails)
        if (showRnaAiFullScreenApp) {
            RnaAiTvAppScreen(
                prefs = prefs,
                allApps = allAppsSorted,
                initialTab = rnaAiInitialSection,
                onLaunchAppByPackageOrName = { targetPkgOrName ->
                    resolveAndLaunchAppTarget(
                        context = context,
                        targetPkgOrName = targetPkgOrName,
                        unifiedApps = unifiedApps,
                        allowRnaAiActivity = false,
                        showMissingToast = false,
                        onOpenBrowserUrl = { url ->
                            showRnaAiFullScreenApp = false
                            browserTargetUrl = url
                            isBrowserTopBarAutoHidden = true
                            tvTab = 2
                        },
                        onOpenRnaAiFallback = {},
                        onLaunchUnified = { app ->
                            showRnaAiFullScreenApp = false
                            handleLaunchUnifiedApp(app)
                        },
                        onExternalLaunched = {
                            showRnaAiFullScreenApp = false
                        }
                    )
                },
                onOpenUrlInRnaBrowser = { targetUrl ->
                    showRnaAiFullScreenApp = false
                    browserTargetUrl = targetUrl
                    isBrowserTopBarAutoHidden = true
                    tvTab = 2
                },
                onLaunchLiveVoiceAssistant = {
                    initialWakeWordCommand = null
                    showVoiceAssistantOverlay = true
                },
                onStartAutonomousAgentWithGoal = { taskQuery ->
                    showRnaAiFullScreenApp = false
                    RnaAutonomousAgentController.enterAgentMode()
                    RnaAutonomousAgentController.submitUserInstruction(taskQuery)
                },
                onExitApp = {
                    showRnaAiFullScreenApp = false
                    reopenControlPanelIfNeeded()
                }
            )
        }

        // F3. Full-Screen TV Remote Button Remapper (TV Quick Actions Pro style)
        if (showKeyRemapperScreen) {
            TvKeyRemapperScreen(
                prefs = prefs,
                allApps = allAppsSorted,
                onTestExecuteAction = { binding ->
                    returnToControlPanelTabOnClose = null
                    when (binding.actionType) {
                        RemappedKeyActionType.RNA_HOME -> {
                            showKeyRemapperScreen = false
                            tvTab = 0
                        }
                        RemappedKeyActionType.RECENT_APPS_DRAWER -> {
                            showKeyRemapperScreen = false
                            showRecentAppsOverlayInLauncher = true
                        }
                        RemappedKeyActionType.QUICK_APPS_TASKBAR -> {
                            showKeyRemapperScreen = false
                            showQuickAppsTaskbarInLauncher = true
                        }
                        RemappedKeyActionType.OPEN_APP -> {
                            val found = unifiedApps.firstOrNull { it.packageName == binding.targetPackage }
                            if (found != null) {
                                showKeyRemapperScreen = false
                                handleLaunchUnifiedApp(found)
                            }
                        }
                        RemappedKeyActionType.LIVE_VOICE_AI -> {
                            showKeyRemapperScreen = false
                            showVoiceAssistantOverlay = true
                        }
                        RemappedKeyActionType.AUTONOMOUS_AGENT -> {
                            showKeyRemapperScreen = false
                            RnaAutonomousAgentController.enterAgentMode()
                        }
                        RemappedKeyActionType.RNA_AI_APP -> {
                            showKeyRemapperScreen = false
                            try {
                                val intent = Intent(context, com.frostysys.RnaAiActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                showRnaAiFullScreenApp = true
                            }
                        }
                        RemappedKeyActionType.RNA_BROWSER -> {
                            showKeyRemapperScreen = false
                            isBrowserTopBarAutoHidden = true
                            tvTab = 2
                        }
                        else -> {
                            Toast.makeText(context, "Tested action: ${binding.actionType.title}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onDismiss = {
                    showKeyRemapperScreen = false
                    reopenControlPanelIfNeeded()
                }
            )
        }

        // F3b. Full-Screen Triggers & Macros Automation Studio
        if (showTriggersAndMacrosScreen) {
            TvTriggersAndMacrosScreen(
                prefs = prefs,
                allApps = allAppsSorted,
                onDismiss = {
                    showTriggersAndMacrosScreen = false
                    reopenControlPanelIfNeeded()
                }
            )
        }

        // F4. Recent Apps Drawer Overlay (when triggered from within Launcher)
        if (showRecentAppsOverlayInLauncher) {
            TvRecentAppsDrawerOverlay(
                allApps = allAppsSorted,
                onLaunchApp = { app ->
                    showRecentAppsOverlayInLauncher = false
                    handleLaunchUnifiedApp(app)
                },
                onDismiss = { showRecentAppsOverlayInLauncher = false }
            )
        }

        // F5. Small All-Apps Dark Taskbar Overlay (when triggered from within Launcher)
        if (showQuickAppsTaskbarInLauncher) {
            TvQuickAppsTaskbarOverlay(
                allApps = allAppsSorted,
                onLaunchApp = { app ->
                    showQuickAppsTaskbarInLauncher = false
                    handleLaunchUnifiedApp(app)
                },
                onDismiss = { showQuickAppsTaskbarInLauncher = false }
            )
        }

        // G. EdVanced 1.1 Pro Voice Assistant Overlay (Opened via top-bar AI button or replacing Google Assistant)
        TvVoiceAssistantOverlay(
            visible = showVoiceAssistantOverlay,
            initialWakeQuery = initialWakeWordCommand,
            allApps = allAppsSorted,
            ttsEnabled = aiTtsEnabled,
            onToggleTts = { enabled ->
                aiTtsEnabled = enabled
                prefs.edit().putBoolean("ai_tts_enabled", enabled).apply()
            },
            onLaunchAppByPackageOrName = { targetPkgOrName ->
                resolveAndLaunchAppTarget(
                    context = context,
                    targetPkgOrName = targetPkgOrName,
                    unifiedApps = unifiedApps,
                    allowRnaAiActivity = true,
                    showMissingToast = true,
                    onOpenBrowserUrl = { url ->
                        showRnaAiFullScreenApp = false
                        browserTargetUrl = url
                        isBrowserTopBarAutoHidden = true
                        tvTab = 2
                    },
                    onOpenRnaAiFallback = {
                        rnaAiInitialSection = 0
                        showRnaAiFullScreenApp = true
                    },
                    onLaunchUnified = { app -> handleLaunchUnifiedApp(app) },
                    onExternalLaunched = {}
                )
            },
            onOpenUrlInBrowser = { targetUrl ->
                showRnaAiFullScreenApp = false
                browserTargetUrl = targetUrl
                isBrowserTopBarAutoHidden = true
                tvTab = 2
            },
            onDismiss = {
                showVoiceAssistantOverlay = false
                initialWakeWordCommand = null
                reopenControlPanelIfNeeded()
            },
            onEnterAgentMode = {
                returnToControlPanelTabOnClose = null
                showVoiceAssistantOverlay = false
                initialWakeWordCommand = null
            }
        )

        // H. Android TV Left-Side Updates & More Apps Drawer
        TvUpdatesSideDrawer(
            visible = showUpdatesDrawer,
            autoStartDownload = updatesDrawerAutoStartDownload,
            onDismiss = {
                showUpdatesDrawer = false
                updatesDrawerAutoStartDownload = false
                reopenControlPanelIfNeeded()
            }
        )

        // H0. Built-in Interactive Help TV App (Non-Techy Feature Guide + Live Quick Buttons)
        if (showHelpAppScreen) {
            RnaHelpTvAppScreen(
                performanceModeEnabled = performanceModeEnabled,
                onTogglePerformanceMode = { next ->
                    performanceModeEnabled = next
                    TvPerformanceMode.setPerformanceMode(context, next)
                },
                ultraModeEnabled = ultraModeEnabled,
                onToggleUltraMode = { next ->
                    ultraModeEnabled = next
                    TvPerformanceMode.setUltraMode(context, next)
                },
                browserAsStandaloneApp = browserAsStandaloneApp,
                onToggleBrowserAsStandaloneApp = { next ->
                    browserAsStandaloneApp = next
                    prefs.edit().putBoolean(KEY_BROWSER_AS_STANDALONE_APP, next).commit()
                    if (next && tvTab == 2) {
                        tvTab = 0
                        isBrowserTopBarAutoHidden = false
                    }
                },
                autoKillBackgroundApps = autoKillBackgroundApps,
                onToggleAutoKillBackgroundApps = { next ->
                    autoKillBackgroundApps = next
                    TvResourceOptimizer.setAutoKillBackgroundEnabled(context, next)
                },
                updateRemindersEnabled = updateRemindersEnabled,
                onToggleUpdateReminders = { next ->
                    updateRemindersEnabled = next
                    RnaUpdateManager.setUpdateRemindersEnabled(context, next)
                },
                showRecentAppsRow = showRecentAppsRow,
                onToggleRecentAppsRow = { next ->
                    onToggleRecentAppsRow(next)
                    updateActiveProfileFields { it.copy(showRecentAppsRow = next) }
                },
                singleRowHomeApps = singleRowHomeApps,
                onToggleSingleRowHomeApps = { next ->
                    onToggleSingleRowHomeApps(next)
                    updateActiveProfileFields { it.copy(singleRowHomeApps = next) }
                },
                showYoutubeSearchBar = showYoutubeSearchBar,
                onToggleYoutubeSearchBar = { next ->
                    showYoutubeSearchBar = next
                    prefs.edit().putBoolean("show_home_youtube_search_bar", next).commit()
                },
                aiTtsEnabled = aiTtsEnabled,
                onToggleAiTts = { next ->
                    aiTtsEnabled = next
                    prefs.edit().putBoolean("ai_tts_enabled", next).commit()
                },
                replaceGoogleAssistantEnabled = replaceGoogleAssistantEnabled,
                onToggleReplaceGoogleAssistant = { next ->
                    replaceGoogleAssistantEnabled = next
                    prefs.edit().putBoolean(RnaHomeInterceptorService.KEY_REPLACE_GOOGLE_ASSISTANT, next).commit()
                },
                rnaAiAppEnabled = rnaAiAppEnabled,
                onToggleRnaAiAppEnabled = { next ->
                    rnaAiAppEnabled = next
                    prefs.edit().putBoolean(KEY_RNAAI_ENABLED_IN_CONTROL_PANEL, next).commit()
                },
                onOpenControlPanel = {
                    showHelpAppScreen = false
                    controlPanelTabToOpen = ControlPanelTab.HOME_LAYOUT
                    showTvPowerHubDialog = true
                },
                onOpenTriggersAndMacros = {
                    showHelpAppScreen = false
                    showTriggersAndMacrosScreen = true
                },
                onOpenKeyRemapper = {
                    showHelpAppScreen = false
                    showKeyRemapperScreen = true
                },
                onOpenKeyLinksEditor = {
                    showHelpAppScreen = false
                    showKeyLinksEditor = true
                },
                onOpenVoiceAssistant = {
                    showHelpAppScreen = false
                    initialWakeWordCommand = null
                    showVoiceAssistantOverlay = true
                },
                onOpenRnaAiApp = {
                    showHelpAppScreen = false
                    try {
                        val intent = Intent(context, com.frostysys.RnaAiActivity::class.java).apply {
                            putExtra(com.frostysys.RnaAiActivity.EXTRA_INITIAL_TAB, 0)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        rnaAiInitialSection = 0
                        showRnaAiFullScreenApp = true
                    }
                },
                onOpenBrowser = {
                    showHelpAppScreen = false
                    isBrowserTopBarAutoHidden = true
                    tvTab = 2
                },
                onOpenFileExplorer = {
                    showHelpAppScreen = false
                    try {
                        context.startActivity(
                            Intent(context, RnaFileExplorerActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                    } catch (_: Exception) {
                        fileExplorerPickerMode = FileExplorerPickerMode.STANDALONE_FULL
                    }
                },
                onOpenWallpapers = {
                    showHelpAppScreen = false
                    showWallpaperDialog = true
                },
                onOpenAmbientMode = {
                    showHelpAppScreen = false
                    showAmbientScreensaver = true
                },
                onOpenDevices = {
                    showHelpAppScreen = false
                    showDevicesDrawer = true
                },
                onOpenHdmiSelector = {
                    showHelpAppScreen = false
                    showHdmiInputSelectorDialog = true
                },
                onOpenUpdates = {
                    showHelpAppScreen = false
                    showUpdatesDrawer = true
                },
                onOpenRnaStudio = {
                    showHelpAppScreen = false
                    onOpenRnaStudio(3)
                },
                onOpenSetupWizard = {
                    showHelpAppScreen = false
                    showFirstRunSetupWizard = true
                },
                onOpenAndroidSettings = {
                    launchNormalAndroidSettings(context)
                },
                onDisableHelpApp = {
                    showHelpAppScreen = false
                    helpAppEnabled = false
                    prefs.edit().putBoolean(KEY_HELP_APP_ENABLED, false).commit()
                    Toast.makeText(
                        context,
                        "Help app disabled. Re-enable anytime in Control Panel → Performance & AI.",
                        Toast.LENGTH_LONG
                    ).show()
                },
                onClose = { showHelpAppScreen = false }
            )
        }

        // H0.5 Built-in Optional RNA ADB App (Wireless Debugging, App Manager & APK Editor, Shell + ADB AI)
        if (showAdbAppScreen) {
            RnaAdbTvAppScreen(
                onClose = { showAdbAppScreen = false }
            )
        }

        // H1. Smart Update Reminder Dialog (Semantic Version Cross-Check + 1 -> 2 -> 4 -> 8 Days Backoff)
        pendingUpdateReminder?.let { updateInfo ->
            if (!showFirstRunSetupWizard && !showWhoIsWatchingBootOverlay) {
                RnaUpdateReminderDialog(
                    isTv = true,
                    isDarkTheme = true,
                    updateInfo = updateInfo,
                    onUpdateNow = {
                        pendingUpdateReminder = null
                        updatesDrawerAutoStartDownload = true
                        showUpdatesDrawer = true
                    },
                    onRemindLater = { nextDays ->
                        pendingUpdateReminder = null
                        Toast.makeText(
                            context,
                            "We'll remind you again in $nextDays ${if (nextDays == 1) "day" else "days"}",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    context = context
                )
            }
        }

        // H2. Android TV Left-Side Devices & RNA Controller Drawer (Wi-Fi, Bluetooth, 4-Digit Phone Remote & Dual Xbox Gamepad)
        TvDevicesSideDrawer(
            visible = showDevicesDrawer,
            onDismiss = {
                showDevicesDrawer = false
                reopenControlPanelIfNeeded()
            }
        )

        // H3. In-Home YouTube Search Bar RNA TV Keyboard Overlay (types directly into the Home screen YouTube search bar)
        if (tvTab == 0 && showYoutubeSearchBar && showYoutubeHomeKeyboard) {
            RnaTvKeyboardOverlay(
                visible = true,
                currentText = youtubeSearchQuery,
                fieldHint = "Search YouTube...",
                showTextPreviewBar = true,
                onTextChange = { updated -> youtubeSearchQuery = updated },
                onCommitText = { chunk -> youtubeSearchQuery += chunk },
                onBackspace = {
                    if (youtubeSearchQuery.isNotEmpty()) {
                        youtubeSearchQuery = youtubeSearchQuery.dropLast(1)
                    }
                },
                onSubmit = {
                    submitHomeYoutubeSearch(youtubeSearchQuery)
                },
                onDismiss = {
                    showYoutubeHomeKeyboard = false
                    if (youtubeSearchQuery.isNotBlank()) {
                        youtubeSearchSubmitBtnFocusRequester.safeRequestFocus()
                    } else {
                        youtubeSearchFocusRequester.safeRequestFocus()
                    }
                }
            )
        }

        // I. Persistent Autonomous Agent Glow & Bottom-Center [X] [Pause] [Mic] [Keyboard] HUD Overlay
        RnaAgentGlowAndHudOverlay(
            performanceMode = performanceModeEnabled
        )

        // J. "Who is watching?" Startup / Boot Profile Selector Overlay (Uses the unified Who is Watching UI with small Edit button underneath)
        if (!showFirstRunSetupWizard && showWhoIsWatchingBootOverlay) {
            TvProfileSwitcherDialog(
                profiles = profiles,
                activeProfile = activeProfile,
                initialCreateNew = false,
                onSelectProfile = { chosen ->
                    switchActiveUserProfile(chosen)
                    showWhoIsWatchingBootOverlay = false
                },
                onSaveProfile = { savedProfile, isNew ->
                    val enrichedProfile = if (isNew) {
                        savedProfile.copy(
                            wallpaperModeType = "STATIC",
                            liveWallpaperUri = "",
                            appIconShape = TvAppIconShape.CIRCLE.id,
                            singleRowHomeApps = false,
                            showRecentAppsRow = true,
                            ambientIdleMinutes = 5
                        )
                    } else {
                        savedProfile
                    }
                    val updatedList = if (isNew) {
                        profiles + enrichedProfile
                    } else {
                        profiles.map { if (it.id == enrichedProfile.id) enrichedProfile else it }
                    }
                    profiles = updatedList
                    saveTvProfiles(prefs, updatedList)
                    switchActiveUserProfile(enrichedProfile)
                    showWhoIsWatchingBootOverlay = false
                },
                onDeleteProfile = { toDelete ->
                    if (profiles.size > 1) {
                        val remaining = profiles.filterNot { it.id == toDelete.id }
                        profiles = remaining
                        saveTvProfiles(prefs, remaining)
                        if (activeProfileId == toDelete.id) {
                            switchActiveUserProfile(remaining.first())
                        }
                    }
                },
                onDismiss = {
                    showWhoIsWatchingBootOverlay = false
                }
            )
        }

        // K. First-Install Onboarding & Setup Wizard
        if (showFirstRunSetupWizard) {
            TvFirstRunSetupWizardOverlay(
                initialProfile = activeProfile,
                selectedAppIconShape = selectedAppIconShape,
                singleRowHomeApps = singleRowHomeApps,
                showRecentAppsRow = showRecentAppsRow,
                splashScreenEnabled = splashScreenEnabled,
                ambientIdleMinutes = ambientIdleMinutes,
                initialReplaceGoogleAssistant = replaceGoogleAssistantEnabled,
                onCompleteSetup = { updatedProfile, chosenShape, singleRow, showRecent, splashOn, ambientMins, askWhoIsWatching, replaceAssistant ->
                    val updatedList = profiles.map { if (it.id == updatedProfile.id) updatedProfile else it }
                    profiles = updatedList
                    saveTvProfiles(prefs, updatedList)
                    switchActiveUserProfile(updatedProfile)
                    activeWallpaperUri = updatedProfile.wallpaperUri
                    wallpaperModeType = updatedProfile.wallpaperModeType
                    if (updatedProfile.liveWallpaperUri.isNotBlank()) {
                        activeLiveWallpaperUri = updatedProfile.liveWallpaperUri
                    }
                    selectedAppIconShape = chosenShape
                    onToggleSingleRowHomeApps(singleRow)
                    onToggleRecentAppsRow(showRecent)
                    splashScreenEnabled = splashOn
                    ambientIdleMinutes = ambientMins
                    askWhoIsWatchingOnBoot = askWhoIsWatching
                    replaceGoogleAssistantEnabled = replaceAssistant
                    isAccessibilityEnabled = RnaHomeInterceptorService.isAccessibilityServiceEnabled(context)
                    showAccessibilityBanner = !isAccessibilityEnabled
                    prefs.edit()
                        .putBoolean("tv_first_run_setup_completed_v1", true)
                        .putString("wallpaper_uri", updatedProfile.wallpaperUri)
                        .putString("wallpaper_mode_type", updatedProfile.wallpaperModeType)
                        .putString("active_live_wallpaper_uri", updatedProfile.liveWallpaperUri)
                        .putString("control_app_icon_shape", chosenShape.id)
                        .putBoolean(KEY_SPLASH_SCREEN_ENABLED, splashOn)
                        .putBoolean("splash_screen_enabled", splashOn)
                        .putInt("control_ambient_idle_minutes", ambientMins)
                        .putBoolean("ask_who_is_watching_on_boot", askWhoIsWatching)
                        .putBoolean(RnaHomeInterceptorService.KEY_REPLACE_GOOGLE_ASSISTANT, replaceAssistant)
                        .commit()
                    showFirstRunSetupWizard = false
                }
            )
        }
    }
    }
}

private fun resolveAndLaunchAppTarget(
    context: Context,
    targetPkgOrName: String,
    unifiedApps: List<UnifiedLauncherApp>,
    allowRnaAiActivity: Boolean,
    showMissingToast: Boolean,
    onOpenBrowserUrl: (String) -> Unit,
    onOpenRnaAiFallback: () -> Unit,
    onLaunchUnified: (UnifiedLauncherApp) -> Unit,
    onExternalLaunched: () -> Unit
) {
    val trimmedTarget = targetPkgOrName.trim()
    if (RnaAutonomousAgentController.isExternalBrowserNameOrPackage(trimmedTarget)) {
        onOpenBrowserUrl("https://www.google.com")
        return
    }
    if (allowRnaAiActivity &&
        (trimmedTarget.equals("rnaai", ignoreCase = true) ||
            trimmedTarget.equals("rna ai", ignoreCase = true) ||
            trimmedTarget.equals(RNAAI_PACKAGE_NAME, ignoreCase = true))
    ) {
        try {
            val intent = Intent(context, com.frostysys.RnaAiActivity::class.java).apply {
                putExtra(com.frostysys.RnaAiActivity.EXTRA_INITIAL_TAB, 0)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            onOpenRnaAiFallback()
        }
        return
    }
    val matchedApp = unifiedApps.firstOrNull {
        it.packageName.equals(trimmedTarget, ignoreCase = true)
    } ?: unifiedApps.firstOrNull {
        it.title.equals(trimmedTarget, ignoreCase = true) ||
            it.title.contains(trimmedTarget, ignoreCase = true) ||
            trimmedTarget.contains(it.title, ignoreCase = true)
    }
    if (matchedApp != null && RnaAutonomousAgentController.isExternalBrowserNameOrPackage(matchedApp.packageName)) {
        onOpenBrowserUrl("https://www.google.com")
    } else if (matchedApp != null) {
        onLaunchUnified(matchedApp)
    } else {
        val pm = context.packageManager
        val launchIntent = pm.getLeanbackLaunchIntentForPackage(trimmedTarget)
            ?: pm.getLaunchIntentForPackage(trimmedTarget)
        if (launchIntent != null) {
            onExternalLaunched()
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
        } else {
            if (showMissingToast) {
                Toast.makeText(
                    context,
                    "App \"$trimmedTarget\" is not installed — opening in RNA Browser",
                    Toast.LENGTH_SHORT
                ).show()
            }
            onOpenBrowserUrl("https://www.google.com/search?q=${Uri.encode(trimmedTarget)}")
        }
    }
}

@Composable
private fun LauncherControlPanelSwitch(
    ultraModeEnabled: Boolean,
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
    onToggleUltraMode: (Boolean) -> Unit,
    browserFastPerformanceMode: Boolean,
    onToggleBrowserFastPerformanceMode: (Boolean) -> Unit,
    browserAsStandaloneApp: Boolean,
    onToggleBrowserAsStandaloneApp: (Boolean) -> Unit,
    helpAppEnabled: Boolean,
    onToggleHelpAppEnabled: (Boolean) -> Unit,
    adbAppEnabled: Boolean,
    onToggleAdbAppEnabled: (Boolean) -> Unit,
    onOpenAdbTools: () -> Unit,
    autoKillBackgroundApps: Boolean,
    onToggleAutoKillBackgroundApps: (Boolean) -> Unit,
    updateRemindersEnabled: Boolean,
    onToggleUpdateReminders: (Boolean) -> Unit,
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
    isParentProfile: Boolean = false,
    onOpenParentsApp: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onOpenScreenTime: () -> Unit = {},
    onOpenCustomDisplay: () -> Unit = {},
    onOpenSlideshowManager: () -> Unit = {},
    onDismiss: () -> Unit
) {
    if (ultraModeEnabled) {
        UltraLiteControlPanelDialog(
            context = context,
            initialTab = initialTab,
            onTabChanged = onTabChanged,
            showRecentAppsRow = showRecentAppsRow,
            onToggleRecentAppsRow = onToggleRecentAppsRow,
            singleRowHomeApps = singleRowHomeApps,
            onToggleSingleRowHomeApps = onToggleSingleRowHomeApps,
            showYoutubeSearchBar = showYoutubeSearchBar,
            onToggleYoutubeSearchBar = onToggleYoutubeSearchBar,
            onClearRecentApps = onClearRecentApps,
            performanceModeEnabled = performanceModeEnabled,
            onTogglePerformanceMode = onTogglePerformanceMode,
            ultraModeEnabled = ultraModeEnabled,
            onToggleUltraMode = onToggleUltraMode,
            browserFastPerformanceMode = browserFastPerformanceMode,
            onToggleBrowserFastPerformanceMode = onToggleBrowserFastPerformanceMode,
            browserAsStandaloneApp = browserAsStandaloneApp,
            onToggleBrowserAsStandaloneApp = onToggleBrowserAsStandaloneApp,
            helpAppEnabled = helpAppEnabled,
            onToggleHelpAppEnabled = onToggleHelpAppEnabled,
            adbAppEnabled = adbAppEnabled,
            onToggleAdbAppEnabled = onToggleAdbAppEnabled,
            onOpenAdbTools = onOpenAdbTools,
            autoKillBackgroundApps = autoKillBackgroundApps,
            onToggleAutoKillBackgroundApps = onToggleAutoKillBackgroundApps,
            updateRemindersEnabled = updateRemindersEnabled,
            onToggleUpdateReminders = onToggleUpdateReminders,
            splashScreenEnabled = splashScreenEnabled,
            onToggleSplashScreen = onToggleSplashScreen,
            selectedAppIconShape = selectedAppIconShape,
            onSelectAppIconShape = onSelectAppIconShape,
            liveWallpaperResolution = liveWallpaperResolution,
            onSelectLiveWallpaperResolution = onSelectLiveWallpaperResolution,
            liveWallpaperPreviewEnabled = liveWallpaperPreviewEnabled,
            onToggleLiveWallpaperPreview = onToggleLiveWallpaperPreview,
            ambientIdleMinutes = ambientIdleMinutes,
            onSelectAmbientIdleMinutes = onSelectAmbientIdleMinutes,
            askWhoIsWatchingOnBoot = askWhoIsWatchingOnBoot,
            onToggleAskWhoIsWatchingOnBoot = onToggleAskWhoIsWatchingOnBoot,
            usbBootAutoBackEnabled = usbBootAutoBackEnabled,
            onToggleUsbBootAutoBack = onToggleUsbBootAutoBack,
            openRnaAtBootEnabled = openRnaAtBootEnabled,
            onToggleOpenRnaAtBoot = onToggleOpenRnaAtBoot,
            replaceGoogleAssistantEnabled = replaceGoogleAssistantEnabled,
            onToggleReplaceGoogleAssistant = onToggleReplaceGoogleAssistant,
            aiTtsEnabled = aiTtsEnabled,
            onToggleAiTts = onToggleAiTts,
            rnaAiAppEnabled = rnaAiAppEnabled,
            onToggleRnaAiAppEnabled = onToggleRnaAiAppEnabled,
            onOpenRnaAiSettings = onOpenRnaAiSettings,
            onOpenKeyRemapper = onOpenKeyRemapper,
            onOpenTriggersAndMacros = onOpenTriggersAndMacros,
            onOpenKeyLinksEditor = onOpenKeyLinksEditor,
            onOpenVoiceAssistant = onOpenVoiceAssistant,
            onOpenUpdatesDrawer = onOpenUpdatesDrawer,
            onOpenWallpapers = onOpenWallpapers,
            onOpenDevices = onOpenDevices,
            onOpenRnaStudioSettings = onOpenRnaStudioSettings,
            onOpenSetupWizard = onOpenSetupWizard,
            sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
            onSetSleepTimerMinutes = onSetSleepTimerMinutes,
            nightWarmthIntensity = nightWarmthIntensity,
            onChangeNightWarmth = onChangeNightWarmth,
            onLaunchAmbientMode = onLaunchAmbientMode,
            showScreenTimeAsApp = showScreenTimeAsApp,
            onToggleScreenTimeAsApp = onToggleScreenTimeAsApp,
            showNowPlayingWidget = showNowPlayingWidget,
            onToggleNowPlayingWidget = onToggleNowPlayingWidget,
            homeWidgetsEnabled = homeWidgetsEnabled,
            onToggleHomeWidgets = onToggleHomeWidgets,
            onOpenBackupRestore = onOpenBackupRestore,
            onOpenScreenTime = onOpenScreenTime,
            onOpenCustomDisplay = onOpenCustomDisplay,
            onOpenSlideshowManager = onOpenSlideshowManager,
            isParentProfile = isParentProfile,
            onOpenParentsApp = onOpenParentsApp,
            onDismiss = onDismiss
        )
    } else {
        TvPowerHubDialog(
            context = context,
            initialTab = initialTab,
            onTabChanged = onTabChanged,
            showRecentAppsRow = showRecentAppsRow,
            onToggleRecentAppsRow = onToggleRecentAppsRow,
            singleRowHomeApps = singleRowHomeApps,
            onToggleSingleRowHomeApps = onToggleSingleRowHomeApps,
            showYoutubeSearchBar = showYoutubeSearchBar,
            onToggleYoutubeSearchBar = onToggleYoutubeSearchBar,
            onClearRecentApps = onClearRecentApps,
            selectedAppIconShape = selectedAppIconShape,
            onSelectAppIconShape = onSelectAppIconShape,
            liveWallpaperResolution = liveWallpaperResolution,
            onSelectLiveWallpaperResolution = onSelectLiveWallpaperResolution,
            liveWallpaperPreviewEnabled = liveWallpaperPreviewEnabled,
            onToggleLiveWallpaperPreview = onToggleLiveWallpaperPreview,
            ambientIdleMinutes = ambientIdleMinutes,
            onSelectAmbientIdleMinutes = onSelectAmbientIdleMinutes,
            askWhoIsWatchingOnBoot = askWhoIsWatchingOnBoot,
            onToggleAskWhoIsWatchingOnBoot = onToggleAskWhoIsWatchingOnBoot,
            usbBootAutoBackEnabled = usbBootAutoBackEnabled,
            onToggleUsbBootAutoBack = onToggleUsbBootAutoBack,
            openRnaAtBootEnabled = openRnaAtBootEnabled,
            onToggleOpenRnaAtBoot = onToggleOpenRnaAtBoot,
            performanceModeEnabled = performanceModeEnabled,
            onTogglePerformanceMode = onTogglePerformanceMode,
            ultraModeEnabled = ultraModeEnabled,
            onToggleUltraMode = onToggleUltraMode,
            browserFastPerformanceMode = browserFastPerformanceMode,
            onToggleBrowserFastPerformanceMode = onToggleBrowserFastPerformanceMode,
            browserAsStandaloneApp = browserAsStandaloneApp,
            onToggleBrowserAsStandaloneApp = onToggleBrowserAsStandaloneApp,
            helpAppEnabled = helpAppEnabled,
            onToggleHelpAppEnabled = onToggleHelpAppEnabled,
            adbAppEnabled = adbAppEnabled,
            onToggleAdbAppEnabled = onToggleAdbAppEnabled,
            onOpenAdbTools = onOpenAdbTools,
            autoKillBackgroundApps = autoKillBackgroundApps,
            onToggleAutoKillBackgroundApps = onToggleAutoKillBackgroundApps,
            updateRemindersEnabled = updateRemindersEnabled,
            onToggleUpdateReminders = onToggleUpdateReminders,
            splashScreenEnabled = splashScreenEnabled,
            onToggleSplashScreen = onToggleSplashScreen,
            replaceGoogleAssistantEnabled = replaceGoogleAssistantEnabled,
            onToggleReplaceGoogleAssistant = onToggleReplaceGoogleAssistant,
            aiTtsEnabled = aiTtsEnabled,
            onToggleAiTts = onToggleAiTts,
            rnaAiAppEnabled = rnaAiAppEnabled,
            onToggleRnaAiAppEnabled = onToggleRnaAiAppEnabled,
            onOpenRnaAiSettings = onOpenRnaAiSettings,
            onOpenKeyRemapper = onOpenKeyRemapper,
            onOpenTriggersAndMacros = onOpenTriggersAndMacros,
            onOpenKeyLinksEditor = onOpenKeyLinksEditor,
            onOpenVoiceAssistant = onOpenVoiceAssistant,
            onOpenUpdatesDrawer = onOpenUpdatesDrawer,
            onOpenWallpapers = onOpenWallpapers,
            onOpenDevices = onOpenDevices,
            onOpenRnaStudioSettings = onOpenRnaStudioSettings,
            onOpenSetupWizard = onOpenSetupWizard,
            sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
            onSetSleepTimerMinutes = onSetSleepTimerMinutes,
            nightWarmthIntensity = nightWarmthIntensity,
            onChangeNightWarmth = onChangeNightWarmth,
            onLaunchAmbientMode = onLaunchAmbientMode,
            showScreenTimeAsApp = showScreenTimeAsApp,
            onToggleScreenTimeAsApp = onToggleScreenTimeAsApp,
            showNowPlayingWidget = showNowPlayingWidget,
            onToggleNowPlayingWidget = onToggleNowPlayingWidget,
            homeWidgetsEnabled = homeWidgetsEnabled,
            onToggleHomeWidgets = onToggleHomeWidgets,
            isParentProfile = isParentProfile,
            onOpenParentsApp = onOpenParentsApp,
            onOpenBackupRestore = onOpenBackupRestore,
            onOpenScreenTime = onOpenScreenTime,
            onOpenCustomDisplay = onOpenCustomDisplay,
            onOpenSlideshowManager = onOpenSlideshowManager,
            onDismiss = onDismiss
        )
    }
}

/**
 * Directly opens the normal Android system settings app when the top-bar Settings gear icon is pressed.
 */
internal fun launchNormalAndroidSettings(context: Context) {
    val candidateIntents = listOf(
        Intent(Settings.ACTION_SETTINGS),
        Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)
    )
    for (candidate in candidateIntents) {
        try {
            candidate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(candidate)
            return
        } catch (_: Exception) {
        }
    }
    Toast.makeText(context, "Opening Android System Settings", Toast.LENGTH_SHORT).show()
}

private fun saveAppOrdering(
    item: UnifiedLauncherApp,
    newFavOrder: Int,
    newAllOrder: Int,
    onUpdateRnaApp: (RnaApp) -> Unit,
    onSaveTvCustomization: (TvAppCustomEntity) -> Unit
) {
    if (item.isRnaWebApp && item.rnaApp != null) {
        onUpdateRnaApp(
            item.rnaApp.copy(
                favoriteOrder = newFavOrder,
                allAppsOrder = newAllOrder
            )
        )
    }
    onSaveTvCustomization(
        TvAppCustomEntity(
            packageName = item.packageName,
            customTitle = item.title,
            customLogoUri = item.customLogoUri,
            isFavorite = item.isFavorite,
            favoriteOrder = newFavOrder,
            allAppsOrder = newAllOrder
        )
    )
}

private fun launchUnifiedApp(
    context: Context,
    app: UnifiedLauncherApp,
    onLaunchRnaApp: (RnaApp) -> Unit
) {
    if (app.isRnaWebApp && app.rnaApp != null) {
        onLaunchRnaApp(app.rnaApp)
    } else {
        val pm = context.packageManager
        val intent = pm.getLaunchIntentForPackage(app.packageName)
            ?: pm.getLeanbackLaunchIntentForPackage(app.packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } else {
            Toast.makeText(context, "Cannot launch ${app.title}", Toast.LENGTH_SHORT).show()
        }
    }
}

internal fun formatRelativeUsageTime(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return "Ready to resume"
    val diffSec = ((System.currentTimeMillis() - timestampMillis) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        else -> "${diffSec / 86400L}d ago"
    }
}

@Composable
private fun GoogleTvTopBar(
    activeProfile: TvUserProfile,
    onProfileClick: () -> Unit,
    selectedTab: Int,
    showBrowserTab: Boolean = true,
    onSelectTab: (Int) -> Unit,
    homeTabFocusRequester: FocusRequester,
    downContentFocusRequester: FocusRequester,
    currentTime: String,
    sleepTimerRemainingSeconds: Int,
    onSearchClick: () -> Unit,
    onAiAssistantClick: () -> Unit,
    onUpdatesClick: () -> Unit,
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

    fun Modifier.topBarSafeDownRedirect(): Modifier = this.onPreviewKeyEvent { event ->
        if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_DOWN
        ) {
            downContentFocusRequester.safeRequestFocus()
        } else {
            false
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Google TV Multi-User Profile Pill (100% offline-capable avatar)
            var profileFocused by remember { mutableStateOf(false) }
            val profileScale by animateFloatPerf(
                targetValue = if (profileFocused && !TvPerformanceMode.animationsDisabled) 1.08f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "ProfileBtnScale"
            )
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = if (profileFocused) Color.White else Color(0x88181B26),
                border = BorderStroke(1.5.dp, if (profileFocused) CyanPrimary else Color(0x44FFFFFF)),
                modifier = Modifier
                    .scale(profileScale)
                    .focusRequester(profileFocus)
                    .focusProperties {
                        right = searchFocus
                    }
                    .topBarSafeDownRedirect()
                    .onFocusChanged { profileFocused = it.isFocused }
                    .clickable { onProfileClick() }
                    .testTag("tv_profile_switcher_button")
            ) {
                Row(
                    modifier = Modifier.padding(start = 5.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvProfileAvatarImage(
                        avatarUri = activeProfile.avatarUri,
                        contentDescription = activeProfile.name,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                    )
                    Text(
                        text = activeProfile.name.take(10),
                        color = if (profileFocused) Color(0xFF12131A) else Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
            }

            // Capsule 1: Search + EdVanced 1.1 Pro AI Voice Assistant + Home + Apps + Browser
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = Color(0x77181B26),
                border = BorderStroke(1.dp, Color(0x33FFFFFF))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    var searchFocused by remember { mutableStateOf(false) }
                    val searchScale by animateFloatPerf(
                        targetValue = if (searchFocused && !TvPerformanceMode.animationsDisabled) 1.1f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "SearchBtnScale"
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (searchFocused) Color(0xFFF2F3FA) else Color.Transparent,
                        modifier = Modifier
                            .size(40.dp)
                            .scale(searchScale)
                            .focusRequester(searchFocus)
                            .focusProperties {
                                left = profileFocus
                                right = aiVoiceFocus
                            }
                            .topBarSafeDownRedirect()
                            .onFocusChanged { searchFocused = it.isFocused }
                            .clickable { onSearchClick() }
                            .testTag("tv_search_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Apps, Files & Web",
                                tint = if (searchFocused) Color(0xFF12131A) else Color(0xFFE4E1E9),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // AI Voice Assistant Button right near Search ("Powered by EdVanced 1.1 Pro")
                    var aiFocused by remember { mutableStateOf(false) }
                    val aiScale by animateFloatPerf(
                        targetValue = if (aiFocused && !TvPerformanceMode.animationsDisabled) 1.12f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "AiVoiceBtnScale"
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (aiFocused) Color(0xFFF2F3FA) else CyanPrimary.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, if (aiFocused) Color.White else CyanPrimary.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .size(40.dp)
                            .scale(aiScale)
                            .focusRequester(aiVoiceFocus)
                            .focusProperties {
                                left = searchFocus
                                right = homeTabFocusRequester
                            }
                            .topBarSafeDownRedirect()
                            .onFocusChanged { aiFocused = it.isFocused }
                            .clickable { onAiAssistantClick() }
                            .testTag("tv_ai_assistant_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "RNA Voice Assistant",
                                tint = if (aiFocused) Color(0xFF12131A) else CyanPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    TvTopTabPill(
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
                            .topBarSafeDownRedirect()
                    )

                    TvTopTabPill(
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
                            .topBarSafeDownRedirect()
                    )

                    if (showBrowserTab) {
                        TvTopTabPill(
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
                                .topBarSafeDownRedirect()
                        )
                    }
                }
            }

            // Capsule 2: Devices (Wi-Fi, Bluetooth, RNA Controller), RNA. Settings Controls, Custom TV Input Selector, Wallpapers, Android System Settings
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = Color(0x77181B26),
                border = BorderStroke(1.dp, Color(0x33FFFFFF))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TvTopIconButton(
                        icon = Icons.Default.Devices,
                        contentDescription = "Devices (Wi-Fi, Bluetooth & RNA Controller)",
                        onClick = onDevicesClick,
                        testTag = "tv_devices_top_button",
                        modifier = Modifier
                            .focusRequester(devicesFocus)
                            .focusProperties {
                                left = if (showBrowserTab) browserTabFocus else appsTabFocus
                                right = controlsFocus
                            }
                            .topBarSafeDownRedirect()
                    )
                    TvTopIconButton(
                        icon = Icons.Default.Tune,
                        contentDescription = "RNA. Settings & Control Center",
                        onClick = onPowerHubClick,
                        testTag = "tv_power_hub_button",
                        modifier = Modifier
                            .focusRequester(controlsFocus)
                            .focusProperties {
                                left = devicesFocus
                                right = hdmiFocus
                            }
                            .topBarSafeDownRedirect()
                    )
                    TvTopIconButton(
                        icon = Icons.Default.SettingsInputHdmi,
                        contentDescription = "TV Input Source Selector (HDMI 1-3, AV, TV)",
                        onClick = onHdmiClick,
                        testTag = "tv_hdmi_button",
                        modifier = Modifier
                            .focusRequester(hdmiFocus)
                            .focusProperties {
                                left = controlsFocus
                                right = wallpaperFocus
                            }
                            .topBarSafeDownRedirect()
                    )
                    TvTopIconButton(
                        icon = Icons.Default.Wallpaper,
                        contentDescription = "Preset & Custom Wallpapers",
                        onClick = onWallpaperClick,
                        testTag = "tv_wallpaper_button",
                        modifier = Modifier
                            .focusRequester(wallpaperFocus)
                            .focusProperties {
                                left = hdmiFocus
                                right = settingsFocus
                            }
                            .topBarSafeDownRedirect()
                    )
                    TvTopIconButton(
                        icon = Icons.Default.Settings,
                        contentDescription = "Android System Settings",
                        onClick = onSettingsClick,
                        testTag = "tv_settings_button",
                        modifier = Modifier
                            .focusRequester(settingsFocus)
                            .focusProperties {
                                left = wallpaperFocus
                            }
                            .topBarSafeDownRedirect()
                    )
                }
            }
        }

        // Right: Active Sleep Timer Pill + "9:02  |  RNA. TV"
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (sleepTimerRemainingSeconds > 0) {
                val mins = sleepTimerRemainingSeconds / 60
                val secs = sleepTimerRemainingSeconds % 60
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF282A37),
                    border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = "Sleep Timer",
                            tint = CyanPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", mins, secs),
                            color = CyanPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0x66141620),
                border = BorderStroke(1.dp, Color(0x22FFFFFF))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("tv_brand_header")
                ) {
                    Text(
                        text = currentTime.ifBlank { "9:02" },
                        color = Color(0xFFD6D5E2),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun TvTopTabPill(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatPerf(
        targetValue = if (isFocused && !TvPerformanceMode.animationsDisabled) 1.06f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "TabScale"
    )
    val isHighlighted = selected || isFocused
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = when {
            isFocused -> Color.White
            selected -> Color(0xFFE8EAFA)
            else -> Color.Transparent
        },
        modifier = modifier
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Text(
            text = title,
            color = if (isHighlighted) Color(0xFF12131A) else Color(0xFFE4E1E9),
            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
            fontSize = 15.sp,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun TvTopIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatPerf(
        targetValue = if (isFocused && !TvPerformanceMode.animationsDisabled) 1.12f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "TopIconScale"
    )
    Surface(
        shape = CircleShape,
        color = if (isFocused) Color(0xFFF2F3FA) else Color.Transparent,
        modifier = modifier
            .size(38.dp)
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isFocused) Color(0xFF12131A) else Color(0xFFE4E1E9),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

/**
 * Clean, High-Performance RNA. TV Home Tab:
 * - Upper/middle screen showcases the user's selected 4K static or live wallpaper cleanly.
 * - Optional 'Recent Apps' row (disabled by default; toggled ON/OFF from Control Panel) with smooth D-Pad Up navigation back to the Top Bar.
 * - "Favorites" dock supporting Single-Row layout (default) and 2-Row Grid layout, plus all 19 App Icon Shapes (including Wide 16:9 TV Banners).
 * - Supports live Android TV "Move" Mode with smooth spring item placement animations.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GoogleTvHomeTab(
    showRecentAppsRow: Boolean,
    singleRowHomeApps: Boolean,
    showYoutubeSearchBar: Boolean = false,
    youtubeSearchQuery: String = "",
    onYoutubeSearchQueryChange: (String) -> Unit = {},
    isYoutubeKeyboardOpen: Boolean = false,
    isYoutubeInlineEditing: Boolean = false,
    onYoutubeInlineEditingChange: (Boolean) -> Unit = {},
    onOpenYoutubeRnaKeyboard: () -> Unit = {},
    onSubmitYoutubeSearch: (String) -> Unit = {},
    youtubeSearchFocusRequester: FocusRequester = remember { FocusRequester() },
    youtubeSearchSubmitBtnFocusRequester: FocusRequester = remember { FocusRequester() },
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
    onCreateRnaAppClick: () -> Unit,
    onOpenRnaManagerClick: () -> Unit
) {
    val recentVisible = showRecentAppsRow && recentApps.isNotEmpty()
    val firstRecentItemFocusRequester = remember { FocusRequester() }
    val firstFavAppFocusRequester = remember { FocusRequester() }
    val homeListState = rememberLazyListState()
    val singleRowListState = rememberLazyListState()
    val twoRowGridState = rememberLazyGridState()
    val isWideBanner = appIconShape.isWideBanner
    val youtubeKbActive = showYoutubeSearchBar && isYoutubeKeyboardOpen
    val animatedBottomPadding by animateDpPerf(
        targetValue = if (youtubeKbActive) 256.dp else 22.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "home_youtube_kb_lift"
    )

    LaunchedEffect(youtubeKbActive) {
        if (youtubeKbActive) {
            if (TvPerformanceMode.animationsDisabled) {
                runCatching { homeListState.scrollToItem(0) }
            } else {
                runCatching { homeListState.animateScrollToItem(0) }
            }
        }
    }

    var hadInitialScrollAnchor by remember { mutableStateOf(favoriteApps.isNotEmpty()) }
    LaunchedEffect(favoriteApps.size) {
        if (favoriteApps.isNotEmpty() && !hadInitialScrollAnchor) {
            hadInitialScrollAnchor = true
            runCatching { singleRowListState.scrollToItem(0) }
            runCatching { twoRowGridState.scrollToItem(0) }
        }
    }

    LazyColumn(
        state = homeListState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("tv_home_list"),
        contentPadding = PaddingValues(
            top = if (showYoutubeSearchBar) 14.dp else 96.dp,
            bottom = animatedBottomPadding
        ),
        verticalArrangement = if (youtubeKbActive) Arrangement.Top else Arrangement.Bottom
    ) {
        // 0. Optional YouTube Search Bar Above Apps (Toggleable in Control Panel -> Home & Layout)
        if (showYoutubeSearchBar) {
            item(key = "section_youtube_search_bar") {
                val downFromYoutubeBar = if (recentVisible) {
                    firstRecentItemFocusRequester
                } else {
                    firstFavAppFocusRequester
                }
                HomeYoutubeSearchBar(
                    query = youtubeSearchQuery,
                    onQueryChange = onYoutubeSearchQueryChange,
                    isKeyboardOpen = isYoutubeKeyboardOpen,
                    isInlineEditing = isYoutubeInlineEditing,
                    onInlineEditingChange = onYoutubeInlineEditingChange,
                    onOpenRnaKeyboard = onOpenYoutubeRnaKeyboard,
                    onSubmitSearch = onSubmitYoutubeSearch,
                    searchFocusRequester = youtubeSearchFocusRequester,
                    firstContentFocusRequester = firstContentFocusRequester,
                    submitBtnFocusRequester = youtubeSearchSubmitBtnFocusRequester,
                    upFocusRequester = topBarFocusRequester,
                    downFocusRequester = downFromYoutubeBar
                )
            }
        }

        // 1. 'Recent Apps' Row (Disabled by default; can be turned ON or OFF from Control Panel)
        if (recentVisible) {
            item(key = "section_recent_apps") {
                val upTargetFromRecent = if (showYoutubeSearchBar) {
                    youtubeSearchFocusRequester
                } else {
                    topBarFocusRequester
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 38.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = CyanPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Recent Apps",
                                color = Color(0xFFF2F3FA),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 38.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tv_recent_apps_row")
                    ) {
                        itemsIndexed(
                            items = recentApps,
                            key = { _, app -> "recent_${app.uniqueKey}" }
                        ) { index, app ->
                            val itemMod = Modifier
                                .then(
                                    if (index == 0) {
                                        if (!showYoutubeSearchBar) {
                                            Modifier
                                                .focusRequester(firstContentFocusRequester)
                                                .focusRequester(firstRecentItemFocusRequester)
                                        } else {
                                            Modifier.focusRequester(firstRecentItemFocusRequester)
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .onPreviewKeyEvent { event ->
                                    if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                                        when (event.nativeKeyEvent.keyCode) {
                                            KeyEvent.KEYCODE_DPAD_UP -> upTargetFromRecent.safeRequestFocus()
                                            KeyEvent.KEYCODE_DPAD_DOWN -> firstFavAppFocusRequester.safeRequestFocus()
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                }
                            Box(modifier = if (TvPerformanceMode.animationsDisabled) Modifier else Modifier.animateItem()) {
                                RecentLauncherAppCard(
                                    app = app,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onLongPressRecentApp(app) },
                                    modifier = itemMod
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. "Favorites" Section Header
        item(key = "section_your_apps") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 38.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "Favorites",
                    color = Color(0xFFF2F3FA),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val upTargetFromTopAppsRow = when {
                recentVisible -> firstRecentItemFocusRequester
                showYoutubeSearchBar -> youtubeSearchFocusRequester
                else -> topBarFocusRequester
            }

            // 3. Single-Row (default) or 2-Row Horizontal Apps Dock
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                if (singleRowHomeApps) {
                    LazyRow(
                        state = singleRowListState,
                        contentPadding = PaddingValues(horizontal = 38.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isWideBanner) 18.dp else 22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isWideBanner) 120.dp else 114.dp)
                            .testTag("tv_favorites_row")
                    ) {
                        itemsIndexed(
                            items = favoriteApps,
                            key = { _, app -> app.uniqueKey }
                        ) { index, app ->
                            val isMovingThis = movingAppKey == app.uniqueKey
                            val iconModifier = Modifier
                                .then(
                                    if (index == 0) {
                                        if (!recentVisible && !showYoutubeSearchBar) {
                                            Modifier
                                                .focusRequester(firstContentFocusRequester)
                                                .focusRequester(firstFavAppFocusRequester)
                                        } else {
                                            Modifier.focusRequester(firstFavAppFocusRequester)
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .onPreviewKeyEvent { event ->
                                    if (!isMovingThis &&
                                        event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                                        event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                                    ) {
                                        upTargetFromTopAppsRow.safeRequestFocus()
                                    } else {
                                        false
                                    }
                                }
                            Box(modifier = if (TvPerformanceMode.animationsDisabled) Modifier else Modifier.animateItem()) {
                                CircularGoogleTvAppIcon(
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
                                    modifier = iconModifier
                                )
                            }
                        }

                        item(key = "action_add_apps") {
                            val attachFirstFocus = favoriteApps.isEmpty() && !recentVisible && !showYoutubeSearchBar
                            Box(modifier = if (TvPerformanceMode.animationsDisabled) Modifier else Modifier.animateItem()) {
                                CircularActionIcon(
                                    title = "Add Apps",
                                    icon = Icons.Default.Add,
                                    accentColor = CyanPrimary,
                                    appIconShape = appIconShape,
                                    onClick = onAddExistingAppsClick,
                                    testTag = "tv_home_end_add_apps",
                                    modifier = Modifier
                                        .then(
                                            when {
                                                attachFirstFocus -> Modifier
                                                    .focusRequester(firstContentFocusRequester)
                                                    .focusRequester(firstFavAppFocusRequester)
                                                favoriteApps.isEmpty() -> Modifier.focusRequester(firstFavAppFocusRequester)
                                                else -> Modifier
                                            }
                                        )
                                        .onPreviewKeyEvent { event ->
                                            if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                                                event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                                            ) {
                                                upTargetFromTopAppsRow.safeRequestFocus()
                                            } else {
                                                false
                                            }
                                        }
                                )
                            }
                        }

                        item(key = "action_create_rna") {
                            Box(modifier = if (TvPerformanceMode.animationsDisabled) Modifier else Modifier.animateItem()) {
                                CircularActionIcon(
                                    title = "Create App",
                                    icon = Icons.Default.Widgets,
                                    accentColor = VioletSecondary,
                                    appIconShape = appIconShape,
                                    onClick = onCreateRnaAppClick,
                                    testTag = "tv_home_end_create_rna",
                                    modifier = Modifier.onPreviewKeyEvent { event ->
                                        if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                                            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                                        ) {
                                            upTargetFromTopAppsRow.safeRequestFocus()
                                        } else {
                                            false
                                        }
                                    }
                                )
                            }
                        }
                    }
                } else {
                    LazyHorizontalGrid(
                        state = twoRowGridState,
                        rows = GridCells.Fixed(2),
                        contentPadding = PaddingValues(horizontal = 38.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isWideBanner) 18.dp else 22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isWideBanner) 236.dp else 222.dp)
                            .testTag("tv_favorites_row")
                    ) {
                        itemsIndexed(
                            items = favoriteApps,
                            key = { _, app -> app.uniqueKey }
                        ) { index, app ->
                            val isTopRowInGrid = (index % 2 == 0)
                            val isMovingThis = movingAppKey == app.uniqueKey
                            val iconModifier = Modifier
                                .then(
                                    if (index == 0) {
                                        if (!recentVisible && !showYoutubeSearchBar) {
                                            Modifier
                                                .focusRequester(firstContentFocusRequester)
                                                .focusRequester(firstFavAppFocusRequester)
                                        } else {
                                            Modifier.focusRequester(firstFavAppFocusRequester)
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .then(
                                    if (isTopRowInGrid) {
                                        Modifier.onPreviewKeyEvent { event ->
                                            if (!isMovingThis &&
                                                event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                                                event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                                            ) {
                                                upTargetFromTopAppsRow.safeRequestFocus()
                                            } else {
                                                false
                                            }
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                            Box(modifier = if (TvPerformanceMode.animationsDisabled) Modifier else Modifier.animateItem()) {
                                CircularGoogleTvAppIcon(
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
                                    modifier = iconModifier
                                )
                            }
                        }

                        // Action items at the end of the 2-row favorites grid
                        item(key = "action_add_apps") {
                            val attachFirstFocus = favoriteApps.isEmpty() && !recentVisible && !showYoutubeSearchBar
                            val isTopRowAddApps = (favoriteApps.size % 2 == 0)
                            Box(modifier = if (TvPerformanceMode.animationsDisabled) Modifier else Modifier.animateItem()) {
                                CircularActionIcon(
                                    title = "Add Apps",
                                    icon = Icons.Default.Add,
                                    accentColor = CyanPrimary,
                                    appIconShape = appIconShape,
                                    onClick = onAddExistingAppsClick,
                                    testTag = "tv_home_end_add_apps",
                                    modifier = Modifier
                                        .then(
                                            when {
                                                attachFirstFocus -> Modifier
                                                    .focusRequester(firstContentFocusRequester)
                                                    .focusRequester(firstFavAppFocusRequester)
                                                favoriteApps.isEmpty() -> Modifier.focusRequester(firstFavAppFocusRequester)
                                                else -> Modifier
                                            }
                                        )
                                        .then(
                                            if (isTopRowAddApps) {
                                                Modifier.onPreviewKeyEvent { event ->
                                                    if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                                                        event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                                                    ) {
                                                        upTargetFromTopAppsRow.safeRequestFocus()
                                                    } else {
                                                        false
                                                    }
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                )
                            }
                        }

                        item(key = "action_create_rna") {
                            Box(modifier = if (TvPerformanceMode.animationsDisabled) Modifier else Modifier.animateItem()) {
                                CircularActionIcon(
                                    title = "Create App",
                                    icon = Icons.Default.Widgets,
                                    accentColor = VioletSecondary,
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
    }
}

/**
 * Sleek glassmorphic YouTube Search Bar rendered directly above apps on the Home screen.
 * Move D-Pad UP from apps -> highlight bar -> press OK to open the keyboard right in Home ->
 * press Enter/Search or click the Search icon on the bar to search directly in the YouTube app.
 */
@Composable
private fun HomeYoutubeSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    isKeyboardOpen: Boolean,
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
    val context = LocalContext.current
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val inlineFieldFocusRequester = remember { FocusRequester() }
    val clearBtnFocusRequester = remember { FocusRequester() }
    val micBtnFocusRequester = remember { FocusRequester() }

    var barFocused by remember { mutableStateOf(false) }
    var searchBtnFocused by remember { mutableStateOf(false) }
    var clearBtnFocused by remember { mutableStateOf(false) }
    var micBtnFocused by remember { mutableStateOf(false) }

    var isVoiceListening by remember { mutableStateOf(false) }
    var voicePartialText by remember { mutableStateOf("") }
    var speechRecognizerRef by remember { mutableStateOf<SpeechRecognizer?>(null) }

    val latestOnQueryChange by rememberUpdatedState(onQueryChange)
    val latestOnSubmitSearch by rememberUpdatedState(onSubmitSearch)

    val anyFocused = barFocused || searchBtnFocused || clearBtnFocused || micBtnFocused || isKeyboardOpen || isVoiceListening
    val ytRed = Color(0xFFFF1F1F)
    val ytDeepRed = Color(0xFFD90429)

    val barScale by animateFloatPerf(
        targetValue = if (anyFocused && !TvPerformanceMode.animationsDisabled) 1.01f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "home_youtube_bar_scale"
    )

    fun stopYoutubeVoiceCapture() {
        isVoiceListening = false
        voicePartialText = ""
        runCatching {
            speechRecognizerRef?.stopListening()
            speechRecognizerRef?.cancel()
            speechRecognizerRef?.destroy()
        }
        speechRecognizerRef = null
    }

    val fallbackVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isVoiceListening = false
        voicePartialText = ""
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.trim()
        if (!spoken.isNullOrBlank()) {
            latestOnQueryChange(spoken)
            latestOnSubmitSearch(spoken)
        }
    }

    fun startYoutubeVoiceCapture() {
        if (isVoiceListening) {
            stopYoutubeVoiceCapture()
            return
        }
        onInlineEditingChange(false)
        keyboardController?.hide()

        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            try {
                stopYoutubeVoiceCapture()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                speechRecognizerRef = recognizer
                isVoiceListening = true
                voicePartialText = ""

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isVoiceListening = true
                    }
                    override fun onBeginningOfSpeech() {
                        isVoiceListening = true
                    }
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        isVoiceListening = false
                    }
                    override fun onError(error: Int) {
                        val fallbackText = voicePartialText.trim()
                        stopYoutubeVoiceCapture()
                        if (fallbackText.isNotBlank()) {
                            latestOnQueryChange(fallbackText)
                            latestOnSubmitSearch(fallbackText)
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val part = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (part.isNotBlank()) {
                            voicePartialText = part
                            latestOnQueryChange(part)
                        }
                    }
                    override fun onResults(results: Bundle?) {
                        val spoken = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }
                            ?: voicePartialText.trim()
                        stopYoutubeVoiceCapture()
                        if (spoken.isNotBlank()) {
                            latestOnQueryChange(spoken)
                            latestOnSubmitSearch(spoken)
                        }
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                recognizer.startListening(intent)
                return
            } catch (_: Exception) {
                stopYoutubeVoiceCapture()
            }
        }

        try {
            val fallbackIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Search YouTube")
            }
            isVoiceListening = true
            fallbackVoiceLauncher.launch(fallbackIntent)
        } catch (_: Exception) {
            isVoiceListening = false
            Toast.makeText(context, "Voice search unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startYoutubeVoiceCapture()
        } else {
            Toast.makeText(context, "Microphone permission required", Toast.LENGTH_SHORT).show()
        }
    }

    fun triggerYoutubeVoiceSearch() {
        val hasAudioPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasAudioPerm) {
            startYoutubeVoiceCapture()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopYoutubeVoiceCapture()
        }
    }

    LaunchedEffect(isInlineEditing) {
        if (isInlineEditing) {
            stopYoutubeVoiceCapture()
            delay(50L)
            openDeviceDefaultKeyboard(
                context = context,
                view = view,
                focusRequester = inlineFieldFocusRequester,
                keyboardController = keyboardController
            )
        }
    }

    fun activateKeyboardInHome() {
        stopYoutubeVoiceCapture()
        if (isRnaKeyboardDefaultIme(context)) {
            onInlineEditingChange(false)
            onOpenRnaKeyboard()
        } else {
            onInlineEditingChange(true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 38.dp, end = 38.dp, bottom = 14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.Transparent,
            border = BorderStroke(
                width = if (anyFocused) 2.dp else 1.2.dp,
                brush = if (isVoiceListening) {
                    Brush.horizontalGradient(listOf(Color(0xFF38BDF8), ytRed, Color.White))
                } else if (anyFocused) {
                    Brush.horizontalGradient(listOf(ytRed, Color(0xFFFF7A7A), Color.White))
                } else {
                    Brush.horizontalGradient(listOf(ytRed.copy(alpha = 0.55f), Color(0x38FFFFFF)))
                }
            ),
            shadowElevation = if (anyFocused) 18.dp else 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .height(52.dp)
                .graphicsLayer {
                    scaleX = barScale
                    scaleY = barScale
                }
                .testTag("home_youtube_search_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = if (anyFocused) {
                                listOf(
                                    Color(0xF224131E),
                                    Color(0xF0171A2B),
                                    Color(0xF0141827)
                                )
                            } else {
                                listOf(
                                    Color(0xD919131C),
                                    Color(0xD6121623),
                                    Color(0xD4101420)
                                )
                            }
                        )
                    )
                    .padding(start = 9.dp, end = 7.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Iconic YouTube Crimson Play Pill Badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Transparent,
                    shadowElevation = if (anyFocused) 6.dp else 2.dp,
                    modifier = Modifier.size(width = 38.dp, height = 27.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(listOf(ytRed, ytDeepRed))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "YouTube",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Interactive Query Input Area (Click/OK activates keyboard directly on Home screen)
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
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            cursorBrush = SolidColor(ytRed),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    onInlineEditingChange(false)
                                    keyboardController?.hide()
                                    com.frostysys.RnaTvInputMethodService.instance?.forceHideKeyboard()
                                    onSubmitSearch(query)
                                },
                                onDone = {
                                    onInlineEditingChange(false)
                                    keyboardController?.hide()
                                    com.frostysys.RnaTvInputMethodService.instance?.forceHideKeyboard()
                                    onSubmitSearch(query)
                                },
                                onGo = {
                                    onInlineEditingChange(false)
                                    keyboardController?.hide()
                                    com.frostysys.RnaTvInputMethodService.instance?.forceHideKeyboard()
                                    onSubmitSearch(query)
                                },
                                onSend = {
                                    onInlineEditingChange(false)
                                    keyboardController?.hide()
                                    com.frostysys.RnaTvInputMethodService.instance?.forceHideKeyboard()
                                    onSubmitSearch(query)
                                }
                            ),
                            decorationBox = { innerTextField ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (query.isEmpty()) {
                                        Text(
                                            text = "Search YouTube...",
                                            color = Color(0x99CBD5E1),
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(inlineFieldFocusRequester)
                                .onFocusChanged { barFocused = it.isFocused }
                                .onPreviewKeyEvent { ev ->
                                    val native = ev.nativeKeyEvent
                                    when (native.keyCode) {
                                        KeyEvent.KEYCODE_BACK,
                                        KeyEvent.KEYCODE_ESCAPE -> {
                                            if (native.action == KeyEvent.ACTION_UP) {
                                                onInlineEditingChange(false)
                                                keyboardController?.hide()
                                                com.frostysys.RnaTvInputMethodService.instance?.forceHideKeyboard()
                                                searchFocusRequester.safeRequestFocus()
                                            }
                                            true
                                        }
                                        KeyEvent.KEYCODE_DPAD_UP -> {
                                            if (native.action == KeyEvent.ACTION_DOWN) {
                                                onInlineEditingChange(false)
                                                keyboardController?.hide()
                                                com.frostysys.RnaTvInputMethodService.instance?.forceHideKeyboard()
                                                upFocusRequester.safeRequestFocus()
                                            }
                                            true
                                        }
                                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                                            if (native.action == KeyEvent.ACTION_DOWN) {
                                                onInlineEditingChange(false)
                                                keyboardController?.hide()
                                                com.frostysys.RnaTvInputMethodService.instance?.forceHideKeyboard()
                                                downFocusRequester.safeRequestFocus()
                                            }
                                            true
                                        }
                                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                            if (query.isBlank()) {
                                                if (native.action == KeyEvent.ACTION_DOWN) {
                                                    onInlineEditingChange(false)
                                                    keyboardController?.hide()
                                                    com.frostysys.RnaTvInputMethodService.instance?.forceHideKeyboard()
                                                    submitBtnFocusRequester.safeRequestFocus()
                                                }
                                                true
                                            } else false
                                        }
                                        KeyEvent.KEYCODE_ENTER,
                                        KeyEvent.KEYCODE_NUMPAD_ENTER,
                                        KeyEvent.KEYCODE_SEARCH -> {
                                            if (native.action == KeyEvent.ACTION_DOWN && native.repeatCount == 0) {
                                                onInlineEditingChange(false)
                                                keyboardController?.hide()
                                                com.frostysys.RnaTvInputMethodService.instance?.forceHideKeyboard()
                                                if (query.isNotBlank()) {
                                                    onSubmitSearch(query)
                                                } else {
                                                    submitBtnFocusRequester.safeRequestFocus()
                                                }
                                            }
                                            true
                                        }
                                        else -> false
                                    }
                                }
                                .testTag("home_youtube_search_inline_field")
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp))
                                .focusRequester(firstContentFocusRequester)
                                .focusRequester(searchFocusRequester)
                                .onFocusChanged { barFocused = it.isFocused }
                                .onPreviewKeyEvent { ev ->
                                    val native = ev.nativeKeyEvent
                                    val isOk = native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                                        native.keyCode == KeyEvent.KEYCODE_ENTER ||
                                        native.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                                        native.keyCode == KeyEvent.KEYCODE_BUTTON_A
                                    if (isOk) {
                                        if (native.action == KeyEvent.ACTION_UP) {
                                            activateKeyboardInHome()
                                        }
                                        true
                                    } else if (native.action == KeyEvent.ACTION_DOWN) {
                                        when (native.keyCode) {
                                            KeyEvent.KEYCODE_DPAD_UP -> upFocusRequester.safeRequestFocus()
                                            KeyEvent.KEYCODE_DPAD_DOWN -> downFocusRequester.safeRequestFocus()
                                            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                                if (query.isNotEmpty()) {
                                                    clearBtnFocusRequester.safeRequestFocus()
                                                } else {
                                                    micBtnFocusRequester.safeRequestFocus()
                                                }
                                            }
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                }
                                .clickable { activateKeyboardInHome() }
                                .padding(horizontal = 4.dp)
                                .testTag("home_youtube_search_input_trigger"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            val displayLabel = when {
                                isVoiceListening && voicePartialText.isNotBlank() -> voicePartialText
                                isVoiceListening -> "Listening..."
                                query.isNotBlank() -> query
                                else -> "Search YouTube..."
                            }
                            Text(
                                text = displayLabel,
                                color = when {
                                    isVoiceListening -> Color(0xFF38BDF8)
                                    query.isNotBlank() -> Color.White
                                    barFocused -> Color(0xFFE2E8F0)
                                    else -> Color(0xA6C6D0E4)
                                },
                                fontSize = 15.sp,
                                fontWeight = if (query.isBlank() && !isVoiceListening) FontWeight.Medium else FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Clear Button when text is entered
                if (query.isNotEmpty()) {
                    Surface(
                        shape = CircleShape,
                        color = if (clearBtnFocused) Color.White else Color(0x28FFFFFF),
                        border = BorderStroke(
                            width = if (clearBtnFocused) 2.dp else 1.dp,
                            color = if (clearBtnFocused) ytRed else Color(0x33FFFFFF)
                        ),
                        modifier = Modifier
                            .size(34.dp)
                            .focusRequester(clearBtnFocusRequester)
                            .onFocusChanged { clearBtnFocused = it.isFocused }
                            .onPreviewKeyEvent { ev ->
                                if (ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                                    when (ev.nativeKeyEvent.keyCode) {
                                        KeyEvent.KEYCODE_DPAD_UP -> upFocusRequester.safeRequestFocus()
                                        KeyEvent.KEYCODE_DPAD_DOWN -> downFocusRequester.safeRequestFocus()
                                        KeyEvent.KEYCODE_DPAD_LEFT -> searchFocusRequester.safeRequestFocus()
                                        KeyEvent.KEYCODE_DPAD_RIGHT -> micBtnFocusRequester.safeRequestFocus()
                                        else -> false
                                    }
                                } else false
                            }
                            .clickable {
                                stopYoutubeVoiceCapture()
                                onQueryChange("")
                                searchFocusRequester.safeRequestFocus()
                            }
                            .testTag("home_youtube_search_clear_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear YouTube search",
                                tint = if (clearBtnFocused) Color(0xFF0B0E17) else Color(0xFFE2E8F0),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Voice Search Mic Button (Speaks directly into YouTube search)
                Surface(
                    shape = CircleShape,
                    color = when {
                        micBtnFocused -> Color.White
                        isVoiceListening -> Color(0xFF38BDF8)
                        else -> Color(0x2AFFFFFF)
                    },
                    border = BorderStroke(
                        width = if (micBtnFocused || isVoiceListening) 2.dp else 1.dp,
                        color = when {
                            micBtnFocused -> ytRed
                            isVoiceListening -> Color.White
                            else -> Color(0x33FFFFFF)
                        }
                    ),
                    modifier = Modifier
                        .size(38.dp)
                        .focusRequester(micBtnFocusRequester)
                        .onFocusChanged { micBtnFocused = it.isFocused }
                        .onPreviewKeyEvent { ev ->
                            if (ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                                when (ev.nativeKeyEvent.keyCode) {
                                    KeyEvent.KEYCODE_DPAD_UP -> upFocusRequester.safeRequestFocus()
                                    KeyEvent.KEYCODE_DPAD_DOWN -> downFocusRequester.safeRequestFocus()
                                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                                        if (query.isNotEmpty()) {
                                            clearBtnFocusRequester.safeRequestFocus()
                                        } else {
                                            searchFocusRequester.safeRequestFocus()
                                        }
                                    }
                                    KeyEvent.KEYCODE_DPAD_RIGHT -> submitBtnFocusRequester.safeRequestFocus()
                                    else -> false
                                }
                            } else false
                        }
                        .clickable { triggerYoutubeVoiceSearch() }
                        .testTag("home_youtube_search_voice_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isVoiceListening) Icons.Default.GraphicEq else Icons.Default.Mic,
                            contentDescription = "Voice search YouTube",
                            tint = when {
                                micBtnFocused -> ytDeepRed
                                isVoiceListening -> Color(0xFF0B0E17)
                                else -> Color.White
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Trailing Circular Search Action Button (Searches directly in YouTube App)
                Surface(
                    shape = CircleShape,
                    color = when {
                        searchBtnFocused -> Color.White
                        query.isNotBlank() || anyFocused -> ytRed
                        else -> Color(0x2AFFFFFF)
                    },
                    border = BorderStroke(
                        width = if (searchBtnFocused) 2.dp else 1.dp,
                        color = when {
                            searchBtnFocused -> ytRed
                            query.isNotBlank() || anyFocused -> Color(0x88FFFFFF)
                            else -> Color(0x33FFFFFF)
                        }
                    ),
                    modifier = Modifier
                        .size(38.dp)
                        .focusRequester(submitBtnFocusRequester)
                        .onFocusChanged { searchBtnFocused = it.isFocused }
                        .onPreviewKeyEvent { ev ->
                            if (ev.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                                when (ev.nativeKeyEvent.keyCode) {
                                    KeyEvent.KEYCODE_DPAD_UP -> upFocusRequester.safeRequestFocus()
                                    KeyEvent.KEYCODE_DPAD_DOWN -> downFocusRequester.safeRequestFocus()
                                    KeyEvent.KEYCODE_DPAD_LEFT -> micBtnFocusRequester.safeRequestFocus()
                                    else -> false
                                }
                            } else false
                        }
                        .clickable {
                            stopYoutubeVoiceCapture()
                            onSubmitSearch(query)
                        }
                        .testTag("home_youtube_search_submit_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search in YouTube",
                            tint = if (searchBtnFocused) ytDeepRed else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun launchYoutubeSearch(
    context: Context,
    rawQuery: String,
    onFallbackOpenInBrowser: (String) -> Unit
) {
    val query = rawQuery.trim()
    val encoded = Uri.encode(query)
    val ytUrl = if (query.isEmpty()) {
        "https://www.youtube.com"
    } else {
        "https://www.youtube.com/results?search_query=$encoded"
    }
    val pm = context.packageManager
    val ytPackages = listOf(
        "com.google.android.youtube.tv",
        "com.google.android.youtube",
        "com.liskovsoft.smarttubetv.beta",
        "com.teamsmart.videomanager.tv"
    )

    if (query.isEmpty()) {
        for (pkg in ytPackages) {
            val launch = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(launch) }.isSuccess) return
            }
        }
        onFallbackOpenInBrowser(ytUrl)
        return
    }

    for (pkg in ytPackages) {
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(ytUrl)).apply {
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(viewIntent) }.isSuccess) return

        val searchIntent = Intent(Intent.ACTION_SEARCH).apply {
            setPackage(pkg)
            putExtra(android.app.SearchManager.QUERY, query)
            putExtra("query", query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(searchIntent) }.isSuccess) return
    }

    Toast.makeText(context, "YouTube app not found — opening in RNA. Browser", Toast.LENGTH_SHORT).show()
    onFallbackOpenInBrowser(ytUrl)
}

/**
 * Compact Quick-Resume Card for the 'Recent Apps' row on the main launcher screen.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentLauncherAppCard(
    app: UnifiedLauncherApp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatPerf(
        targetValue = if (isFocused && !TvPerformanceMode.animationsDisabled) 1.07f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "RecentAppCardScale"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isFocused) Color(0xEE262B40) else Color(0xCC181B26),
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = if (isFocused) Color.White else Color(0x38FFFFFF)
        ),
        shadowElevation = if (isFocused) 14.dp else 6.dp,
        modifier = modifier
            .width(214.dp)
            .height(64.dp)
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .tvPressAndHoldClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("recent_app_card_${app.uniqueKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF222534),
                border = BorderStroke(1.dp, if (app.isRnaWebApp) CyanPrimary else Color(0x44FFFFFF)),
                modifier = Modifier.size(44.dp)
            ) {
                AppAvatarContent(app = app)
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = app.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (app.isRnaWebApp) "RNA. Web" else "App",
                        color = if (app.isRnaWebApp) CyanPrimary else VioletSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• ${formatRelativeUsageTime(app.lastUsedTimestamp)}",
                        color = Color(0xFFB5B6C6),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = if (isFocused) CyanPrimary else Color(0x33FFFFFF),
                modifier = Modifier.size(26.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Resume ${app.title}",
                        tint = if (isFocused) Color(0xFF12131A) else Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GoogleTvAppsTab(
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
    onCreateRnaAppClick: () -> Unit,
    onOpenRnaManagerClick: () -> Unit
) {
    // 5 wide 16:9 TV banners per row when Rectangle shape is selected; 7 apps per row for standard shapes
    val columnsPerRow = if (appIconShape.isWideBanner) 5 else 7
    val rows = remember(allApps, columnsPerRow) { allApps.chunked(columnsPerRow) }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("tv_all_apps_list"),
            contentPadding = PaddingValues(horizontal = 38.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                Text(
                    text = "All Apps",
                    color = Color(0xFFF2F3FA),
                    fontSize = 22.sp,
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
                                    } else {
                                        Modifier
                                    }
                                )
                                .then(
                                    if (rowIndex == 0) {
                                        Modifier.onPreviewKeyEvent { event ->
                                            if (!isMovingThis &&
                                                event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                                                event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                                            ) {
                                                topBarFocusRequester.safeRequestFocus()
                                            } else {
                                                false
                                            }
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                            CircularGoogleTvAppIcon(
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
                            Spacer(modifier = Modifier.width(if (appIconShape.isWideBanner) 156.dp else 88.dp))
                        }
                    }
                }
            }

            item {
                val attachFirstFocus = allApps.isEmpty()
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color(0x28FFFFFF))
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "App Management & RNA. Container Builder",
                    color = CyanPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Button(
                        onClick = onAddExistingAppsClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF282A37),
                            contentColor = Color(0xFFE4E1E9)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .then(if (attachFirstFocus) Modifier.focusRequester(firstContentFocusRequester) else Modifier)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = CyanPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Existing Apps to Home", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }

                    Button(
                        onClick = onCreateRnaAppClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanPrimary,
                            contentColor = Color(0xFF1B2654)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.Widgets, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create New RNA. App", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CircularGoogleTvAppIcon(
    app: UnifiedLauncherApp,
    appIconShape: TvAppIconShape = TvAppIconShape.CIRCLE,
    isMoving: Boolean = false,
    onMoveLeft: () -> Unit = {},
    onMoveRight: () -> Unit = {},
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    onFinishMove: () -> Unit = {},
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val itemFocusRequester = remember { FocusRequester() }
    val isWideBanner = appIconShape.isWideBanner
    val resolvedShape = remember(appIconShape) { resolveComposeShapeForAppIcon(appIconShape) }

    // Keep focus locked onto the app while it is being moved across positions!
    LaunchedEffect(isMoving) {
        if (isMoving) {
            itemFocusRequester.safeRequestFocus()
        }
    }

    val scale by animateFloatPerf(
        targetValue = when {
            TvPerformanceMode.animationsDisabled -> 1.0f
            isMoving -> 1.15f
            isFocused -> if (isWideBanner) 1.08f else 1.13f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "CircularIconScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(if (isWideBanner) 156.dp else 88.dp)
            .focusRequester(itemFocusRequester)
            .onFocusChanged { focusState ->
                isFocused = focusState.isFocused
            }
            .scale(scale)
            .onPreviewKeyEvent { event ->
                if (!isMoving) {
                    false
                } else {
                    val native = event.nativeKeyEvent
                    if (native.action == KeyEvent.ACTION_DOWN) {
                        when (native.keyCode) {
                            KeyEvent.KEYCODE_DPAD_LEFT -> {
                                onMoveLeft()
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                onMoveRight()
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_UP -> {
                                onMoveUp()
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_DOWN -> {
                                onMoveDown()
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_CENTER,
                            KeyEvent.KEYCODE_ENTER,
                            KeyEvent.KEYCODE_NUMPAD_ENTER,
                            KeyEvent.KEYCODE_BUTTON_A,
                            KeyEvent.KEYCODE_BACK,
                            KeyEvent.KEYCODE_ESCAPE -> {
                                onFinishMove()
                                true
                            }
                            else -> true
                        }
                    } else {
                        true
                    }
                }
            }
            .tvPressAndHoldClickable(
                onClick = {
                    if (isMoving) onFinishMove() else onClick()
                },
                onLongClick = {
                    if (isMoving) onFinishMove() else onLongClick()
                }
            )
            .testTag("circular_app_icon_${app.uniqueKey}")
    ) {
        Box(contentAlignment = Alignment.Center) {
            androidx.compose.runtime.key(appIconShape.id) {
                Surface(
                    shape = resolvedShape,
                    color = Color(0xFF222534),
                    border = BorderStroke(
                        width = when {
                            isMoving -> 3.5.dp
                            isFocused -> 3.dp
                            else -> 1.dp
                        },
                        color = when {
                            isMoving -> AmberAccent
                            isFocused -> Color.White
                            else -> Color(0x38FFFFFF)
                        }
                    ),
                    shadowElevation = when {
                        TvPerformanceMode.animationsDisabled -> 0.dp
                        isMoving -> 22.dp
                        isFocused -> 18.dp
                        else -> 6.dp
                    },
                    modifier = if (isWideBanner) {
                        Modifier.size(width = 148.dp, height = 83.dp)
                    } else {
                        Modifier.size(72.dp)
                    }
                ) {
                    AppAvatarContent(
                        app = app,
                        appIconShape = appIconShape
                    )
                }
            }

            // Directional Move Overlay Pill when in Android TV Move Mode
            if (isMoving) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AmberAccent,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                ) {
                    Text(
                        text = "◀ MOVE ▶",
                        color = Color(0xFF12131A),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isMoving) "◀ ${app.title} ▶" else app.title,
            color = when {
                isMoving -> AmberAccent
                isFocused -> Color.White
                else -> Color(0xFFE2E2EC)
            },
            fontSize = 11.5.sp,
            fontWeight = if (isFocused || isMoving) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AppAvatarContent(
    app: UnifiedLauncherApp,
    appIconShape: TvAppIconShape = TvAppIconShape.CIRCLE
) {
    val clipShape = remember(appIconShape) { resolveComposeShapeForAppIcon(appIconShape) }
    val isWideBanner = appIconShape.isWideBanner

    // If Wide 16:9 TV Banner (Rectangle shape) is active and no custom logo override is set,
    // render the app's native Android TV Banner (`loadBanner(pm)`) first!
    if (isWideBanner && app.customLogoUri.isNullOrBlank()) {
        val bannerBitmap = remember(app.packageName, app.cachedBannerBitmap) {
            app.cachedBannerBitmap
                ?: TvAppRamCache.bannerBitmaps[app.packageName]
                ?: app.nativeBanner?.let { bannerDrawable ->
                    try {
                        bannerDrawable.toBitmap(320, 180).asImageBitmap().also { decoded ->
                            TvAppRamCache.bannerBitmaps[app.packageName] = decoded
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
        }
        if (bannerBitmap != null) {
            Image(
                bitmap = bannerBitmap,
                contentDescription = app.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(clipShape)
            )
            return
        }

        // Styled 16:9 Android TV Banner layout for apps without a dedicated TV banner drawable
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(clipShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF141929), Color(0xFF232B45))
                    )
                )
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    AppSquareOrCircleIconContent(app = app, clipShape = RoundedCornerShape(12.dp))
                }
                Text(
                    text = app.title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
        return
    }

    AppSquareOrCircleIconContent(
        app = app,
        clipShape = clipShape,
        usePlayStoreCustomIcon = !isWideBanner
    )
}

@Composable
private fun AppSquareOrCircleIconContent(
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
    // 1. Check in-memory RAM cache first for zero-latency Frame 1 rendering
    val ramCachedBitmap = remember(app.uniqueKey, app.customLogoUri, app.cachedBitmap) {
        app.cachedBitmap
            ?: app.customLogoUri?.let { TvAppRamCache.iconBitmaps[it] }
            ?: TvAppRamCache.iconBitmaps[app.packageName]
            ?: app.customLogoUri?.let { uri ->
                decodeDataUriToImageBitmap(uri)?.also { decoded ->
                    TvAppRamCache.iconBitmaps[uri] = decoded
                }
            }
    }

    when {
        ramCachedBitmap != null -> {
            Image(
                bitmap = ramCachedBitmap,
                contentDescription = app.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(clipShape)
            )
        }
        !app.customLogoUri.isNullOrBlank() -> {
            AsyncImage(
                model = app.customLogoUri,
                contentDescription = app.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(clipShape)
            )
        }
        app.packageName == RNA_FILE_EXPLORER_PACKAGE_NAME -> {
            Image(
                painter = painterResource(id = R.drawable.ic_file_explorer_logo),
                contentDescription = "RNA File Explorer",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(clipShape)
            )
        }
        app.packageName == RNA_BROWSER_APP_PACKAGE_NAME -> {
            Image(
                painter = painterResource(id = R.drawable.ic_rna_browser_logo),
                contentDescription = "RNA Browser",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(clipShape)
            )
        }
        app.packageName == RNA_HELP_PACKAGE_NAME -> {
            Image(
                painter = painterResource(id = R.drawable.ic_rna_help_logo),
                contentDescription = "RNA Help",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(clipShape)
            )
        }
        app.packageName == RNA_ADB_PACKAGE_NAME -> {
            Image(
                painter = painterResource(id = R.drawable.ic_rna_adb_tools_logo),
                contentDescription = "ADB Tools",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(clipShape)
            )
        }
        app.packageName == RNA_PARENTS_PACKAGE_NAME -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(clipShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF0E2942), Color(0xFF1A4B7A))))
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "Parents",
                    tint = CyanPrimary,
                    modifier = Modifier.fillMaxSize(0.55f)
                )
            }
        }
        app.packageName == RNA_SCREEN_TIME_PACKAGE_NAME -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(clipShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF1A1E3E), Color(0xFF3A2C70))))
            ) {
                Icon(
                    imageVector = Icons.Default.BarChart,
                    contentDescription = "Screen Time",
                    tint = EmeraldSuccess,
                    modifier = Modifier.fillMaxSize(0.55f)
                )
            }
        }
        app.packageName == RNAAI_PACKAGE_NAME -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0D1322), Color(0xFF172542))
                        )
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground_img),
                    contentDescription = "RNA AI",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(clipShape)
                )
            }
        }
        app.nativeIcon != null -> {
            val bmp = remember(app.packageName) {
                TvAppRamCache.iconBitmaps[app.packageName] ?: try {
                    renderFullBleedAppIconBitmap(app.nativeIcon, 144).also { decoded ->
                        TvAppRamCache.iconBitmaps[app.packageName] = decoded
                    }
                } catch (_: Exception) {
                    null
                }
            }
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = app.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(clipShape)
                )
            }
        }
        else -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF282D46), Color(0xFF362B48))
                        )
                    )
            ) {
                Text(
                    text = app.title.take(2).uppercase(),
                    color = CyanPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp
                )
            }
        }
    }
}

@Composable
private fun CircularActionIcon(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    appIconShape: TvAppIconShape = TvAppIconShape.CIRCLE,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val isWideBanner = appIconShape.isWideBanner
    val resolvedShape = remember(appIconShape) { resolveComposeShapeForAppIcon(appIconShape) }

    val scale by animateFloatPerf(
        targetValue = when {
            TvPerformanceMode.animationsDisabled -> 1.0f
            isFocused -> if (isWideBanner) 1.08f else 1.13f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "ActionIconScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(if (isWideBanner) 156.dp else 88.dp)
            .onFocusChanged { focusState ->
                isFocused = focusState.isFocused
            }
            .scale(scale)
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Surface(
            shape = resolvedShape,
            color = if (isFocused) accentColor else Color(0xCC222534),
            border = BorderStroke(
                width = if (isFocused) 2.5.dp else 1.5.dp,
                color = if (isFocused) Color.White else accentColor.copy(alpha = 0.6f)
            ),
            shadowElevation = if (TvPerformanceMode.animationsDisabled) 0.dp else if (isFocused) 14.dp else 4.dp,
            modifier = if (isWideBanner) {
                Modifier.size(width = 148.dp, height = 83.dp)
            } else {
                Modifier.size(72.dp)
            }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isFocused) Color(0xFF12131A) else accentColor,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            color = if (isFocused) Color.White else Color(0xFFE2E2EC),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * Wallpapers Gallery Dialog with Static & Live Pill Buttons:
 * - Header is simply "Wallpapers" with no subtext underneath.
 * - Under "Wallpapers", two small pill-shaped buttons switch between "Static" and "Live".
 * - Static: 3-per-row 4K static wallpapers + "Choose Custom Image" (opens RNA File Explorer in Images category) + "Search More Wallpapers" (opens TV Browser) + "Load More Wallpapers (+5)".
 * - Live: 3-per-row 360p live video preview cards (no subtext under live wallpapers) + user-uploaded videos + "Upload / Pick Video" (opens RNA File Explorer in Video category) + "Download Live Wallpapers" (opens TV Browser; no server load-more button).
 */
@Composable
private fun WallpaperCustomizerDialog(
    activeWallpaperUri: String,
    activeLiveWallpaperUri: String,
    wallpaperModeType: String,
    liveWallpaperPreviewEnabled: Boolean = false,
    onSelectWallpaper: (String) -> Unit,
    onSelectLiveWallpaper: (String) -> Unit,
    onOpenFileExplorerForStatic: () -> Unit,
    onOpenFileExplorerForLive: () -> Unit,
    onSearchStaticWallpapersInBrowser: () -> Unit,
    onDownloadLiveWallpapersInBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences(RnaHomeInterceptorService.PREFS_NAME, Context.MODE_PRIVATE) }
    var animatingSelectionUri by remember { mutableStateOf<String?>(null) }
    var selectedTabMode by remember {
        mutableStateOf(if (wallpaperModeType.equals("LIVE", ignoreCase = true)) "LIVE" else "STATIC")
    }

    val downloadedDir = remember {
        File(context.filesDir, "downloaded_wallpapers").apply { mkdirs() }
    }
    val userLiveWallpapersDir = remember {
        File(context.filesDir, "live_wallpapers").apply { mkdirs() }
    }

    var downloadedFiles by remember {
        mutableStateOf(
            downloadedDir.listFiles()
                ?.filter { it.isFile && it.length() > 512L }
                ?.sortedBy { it.name }
                ?: emptyList()
        )
    }

    var userLiveVideoFiles by remember {
        mutableStateOf(
            userLiveWallpapersDir.listFiles()
                ?.filter { it.isFile && it.length() > 512L && it.name !in BUNDLED_LIVE_WALLPAPER_FILES }
                ?.sortedBy { it.name }
                ?: emptyList()
        )
    }

    var nextWallpaperBatchStart by remember {
        mutableIntStateOf(prefs.getInt("next_wallpaper_batch_start", 1))
    }
    var isDownloadingBatch by remember { mutableStateOf(false) }
    var loadMoreStatusMessage by remember { mutableStateOf<String?>(null) }
    var noMoreAvailable by remember { mutableStateOf(false) }

    val allStaticWallpapers = remember(downloadedFiles) {
        val dlUris = downloadedFiles.map { "file://${it.absolutePath}" }
        PRESET_WALLPAPER_ASSET_URIS + dlUris
    }

    val allLiveWallpapers = remember(userLiveVideoFiles) {
        val userItems = userLiveVideoFiles.mapIndexed { idx, file ->
            LiveWallpaperItem(
                id = "user_live_${idx}_${file.name}",
                uri = "file://${file.absolutePath}",
                isBundled = false
            )
        }
        BUNDLED_LIVE_WALLPAPERS + userItems
    }

    fun deleteDownloadedWallpaper(uri: String) {
        val path = uri.removePrefix("file://")
        val targetFile = File(path)
        if (targetFile.exists()) {
            targetFile.delete()
        }
        downloadedFiles = downloadedDir.listFiles()
            ?.filter { it.isFile && it.length() > 512L }
            ?.sortedBy { it.name }
            ?: emptyList()
        Toast.makeText(context, "Deleted downloaded wallpaper", Toast.LENGTH_SHORT).show()
    }

    fun deleteUserLiveWallpaper(uri: String) {
        val path = uri.removePrefix("file://")
        val targetFile = File(path)
        if (targetFile.exists()) {
            targetFile.delete()
        }
        userLiveVideoFiles = userLiveWallpapersDir.listFiles()
            ?.filter { it.isFile && it.length() > 512L && it.name !in BUNDLED_LIVE_WALLPAPER_FILES }
            ?.sortedBy { it.name }
            ?: emptyList()
        Toast.makeText(context, "Deleted live wallpaper video", Toast.LENGTH_SHORT).show()
    }

    fun loadMoreOnlineWallpapers() {
        if (isDownloadingBatch) return
        isDownloadingBatch = true
        loadMoreStatusMessage = null
        val startIdx = nextWallpaperBatchStart
        val endIdx = startIdx + 4

        scope.launch {
            var downloadedInThisBatch = 0
            withContext(Dispatchers.IO) {
                for (i in startIdx..endIdx) {
                    val destFile = File(downloadedDir, String.format(Locale.US, "wp_online_%03d.png", i))
                    if (destFile.exists() && destFile.length() > 1024L) {
                        downloadedInThisBatch++
                        continue
                    }
                    val candidateUrls = listOf(
                        "https://edvanced.ct.ws/wallpapers/$i.png",
                        "https://EdVanced.ct.ws/wallpapers/$i.png",
                        "https://edvanced.ct.ws/wallpapers/$i.jpg"
                    )
                    var saved = false
                    for (urlStr in candidateUrls) {
                        if (saved) break
                        try {
                            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                                requestMethod = "GET"
                                instanceFollowRedirects = true
                                connectTimeout = 10_000
                                readTimeout = 20_000
                                setRequestProperty("User-Agent", "RNA-TV-Wallpaper-Loader/2.5")
                            }
                            val code = conn.responseCode
                            val cType = (conn.contentType ?: "").lowercase()
                            if (code in 200..299 && !cType.contains("text/html")) {
                                val tempFile = File(downloadedDir, "tmp_$i.png")
                                conn.inputStream.use { input ->
                                    FileOutputStream(tempFile).use { output ->
                                        input.copyTo(output)
                                    }
                                }
                                if (tempFile.length() > 1024L) {
                                    tempFile.renameTo(destFile)
                                    saved = true
                                    downloadedInThisBatch++
                                } else {
                                    tempFile.delete()
                                }
                            }
                            conn.disconnect()
                        } catch (_: Exception) {
                        }
                    }
                }
            }

            downloadedFiles = downloadedDir.listFiles()
                ?.filter { it.isFile && it.length() > 512L }
                ?.sortedBy { it.name }
                ?: emptyList()

            isDownloadingBatch = false
            if (downloadedInThisBatch > 0) {
                nextWallpaperBatchStart = endIdx + 1
                prefs.edit().putInt("next_wallpaper_batch_start", nextWallpaperBatchStart).apply()
                noMoreAvailable = false
                loadMoreStatusMessage = "Downloaded $downloadedInThisBatch new wallpaper(s)"
            } else {
                noMoreAvailable = true
                loadMoreStatusMessage = "No more available"
            }
        }
    }

    val staticPillFocus = remember { FocusRequester() }
    val livePillFocus = remember { FocusRequester() }
    val firstStaticCardFocus = remember { FocusRequester() }
    val firstLiveCardFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(80L)
        if (selectedTabMode == "LIVE") {
            if (!firstLiveCardFocus.safeRequestFocus()) {
                livePillFocus.safeRequestFocus()
            }
        } else {
            if (!firstStaticCardFocus.safeRequestFocus()) {
                staticPillFocus.safeRequestFocus()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xF2141620)),
            border = BorderStroke(1.dp, Color(0x33FFFFFF)),
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .fillMaxHeight(0.88f)
                .testTag("wallpaper_customizer_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp, vertical = 22.dp)
            ) {
                // Header Row: "Wallpapers" (no subtext) + Small Pill Buttons "Static" and "Live" underneath
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = CyanPrimary.copy(alpha = 0.18f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Wallpaper,
                                        contentDescription = null,
                                        tint = CyanPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Wallpapers",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        // Two small pill-shaped buttons: Static and Live (with explicit D-Pad Down into grid)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            var staticPillFocused by remember { mutableStateOf(false) }
                            val isStaticActive = selectedTabMode == "STATIC"
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = when {
                                    staticPillFocused -> Color.White
                                    isStaticActive -> CyanPrimary
                                    else -> Color(0xFF222534)
                                },
                                border = BorderStroke(
                                    width = if (staticPillFocused) 2.5.dp else 1.dp,
                                    color = if (staticPillFocused || isStaticActive) Color.White else Color(0x38FFFFFF)
                                ),
                                modifier = Modifier
                                    .focusRequester(staticPillFocus)
                                    .onFocusChanged { staticPillFocused = it.isFocused }
                                    .onPreviewKeyEvent { ev ->
                                        if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown) {
                                            if (selectedTabMode == "LIVE") firstLiveCardFocus.safeRequestFocus()
                                            else firstStaticCardFocus.safeRequestFocus()
                                        } else false
                                    }
                                    .clickable {
                                        selectedTabMode = "STATIC"
                                        scope.launch {
                                            delay(60L)
                                            firstStaticCardFocus.safeRequestFocus()
                                        }
                                    }
                                    .testTag("wallpapers_static_pill_btn")
                            ) {
                                Text(
                                    text = "Static",
                                    color = if (staticPillFocused || isStaticActive) Color(0xFF12131A) else Color(0xFFE4E1E9),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                                )
                            }

                            var livePillFocused by remember { mutableStateOf(false) }
                            val isLiveActive = selectedTabMode == "LIVE"
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = when {
                                    livePillFocused -> Color.White
                                    isLiveActive -> CyanPrimary
                                    else -> Color(0xFF222534)
                                },
                                border = BorderStroke(
                                    width = if (livePillFocused) 2.5.dp else 1.dp,
                                    color = if (livePillFocused || isLiveActive) Color.White else Color(0x38FFFFFF)
                                ),
                                modifier = Modifier
                                    .focusRequester(livePillFocus)
                                    .onFocusChanged { livePillFocused = it.isFocused }
                                    .onPreviewKeyEvent { ev ->
                                        if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown) {
                                            if (selectedTabMode == "LIVE") firstLiveCardFocus.safeRequestFocus()
                                            else firstStaticCardFocus.safeRequestFocus()
                                        } else false
                                    }
                                    .clickable {
                                        selectedTabMode = "LIVE"
                                        scope.launch {
                                            delay(80L)
                                            firstLiveCardFocus.safeRequestFocus()
                                        }
                                    }
                                    .testTag("wallpapers_live_pill_btn")
                            ) {
                                Text(
                                    text = "Live",
                                    color = if (livePillFocused || isLiveActive) Color(0xFF12131A) else Color(0xFFE4E1E9),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (selectedTabMode == "STATIC") {
                            var searchStaticFocused by remember { mutableStateOf(false) }
                            OutlinedButton(
                                onClick = onSearchStaticWallpapersInBrowser,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (searchStaticFocused) Color.White else Color.Transparent,
                                    contentColor = if (searchStaticFocused) Color(0xFF12131A) else Color.White
                                ),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(if (searchStaticFocused) 2.5.dp else 1.dp, if (searchStaticFocused) Color.White else CyanPrimary),
                                modifier = Modifier
                                    .onFocusChanged { searchStaticFocused = it.isFocused }
                                    .testTag("search_more_static_wallpapers_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = null,
                                    tint = if (searchStaticFocused) Color(0xFF12131A) else CyanPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Search More Wallpapers",
                                    color = if (searchStaticFocused) Color(0xFF12131A) else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }

                            var pickPhotoFocused by remember { mutableStateOf(false) }
                            Button(
                                onClick = onOpenFileExplorerForStatic,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (pickPhotoFocused) Color.White else CyanPrimary,
                                    contentColor = Color(0xFF12131A)
                                ),
                                border = if (pickPhotoFocused) BorderStroke(2.5.dp, CyanPrimary) else null,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .onFocusChanged { pickPhotoFocused = it.isFocused }
                                    .testTag("pick_custom_wallpaper_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Choose Custom Photo", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        } else {
                            var dlHeaderFocused by remember { mutableStateOf(false) }
                            OutlinedButton(
                                onClick = onDownloadLiveWallpapersInBrowser,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (dlHeaderFocused) Color.White else Color.Transparent,
                                    contentColor = if (dlHeaderFocused) Color(0xFF12131A) else Color.White
                                ),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(if (dlHeaderFocused) 2.5.dp else 1.dp, if (dlHeaderFocused) Color.White else CyanPrimary),
                                modifier = Modifier
                                    .onFocusChanged { dlHeaderFocused = it.isFocused }
                                    .testTag("download_live_wallpapers_browser_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    tint = if (dlHeaderFocused) Color(0xFF12131A) else CyanPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Download Live Wallpapers",
                                    color = if (dlHeaderFocused) Color(0xFF12131A) else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }

                            var uploadLiveHeaderFocused by remember { mutableStateOf(false) }
                            Button(
                                onClick = onOpenFileExplorerForLive,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (uploadLiveHeaderFocused) Color.White else CyanPrimary,
                                    contentColor = Color(0xFF12131A)
                                ),
                                border = if (uploadLiveHeaderFocused) BorderStroke(2.5.dp, CyanPrimary) else null,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .onFocusChanged { uploadLiveHeaderFocused = it.isFocused }
                                    .testTag("upload_custom_live_wallpaper_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VideoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Upload / Pick Video", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        var closeWpFocused by remember { mutableStateOf(false) }
                        Surface(
                            shape = CircleShape,
                            color = if (closeWpFocused) Color.White else Color(0xFF23273A),
                            border = BorderStroke(if (closeWpFocused) 2.dp else 1.dp, if (closeWpFocused) CyanPrimary else Color(0x33FFFFFF)),
                            modifier = Modifier
                                .size(38.dp)
                                .onFocusChanged { closeWpFocused = it.isFocused }
                                .clickable(onClick = onDismiss)
                                .testTag("close_wallpapers_dialog_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Wallpapers",
                                    tint = if (closeWpFocused) Color(0xFF12131A) else Color(0xFFE4E1E9),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (selectedTabMode == "STATIC") {
                    // 3 Static Wallpapers Per Row Vertical Grid
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("preset_wallpapers_grid"),
                        contentPadding = PaddingValues(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(
                            items = allStaticWallpapers,
                            key = { _, uri -> uri }
                        ) { index, wallpaperUri ->
                            val isSelected = wallpaperModeType != "LIVE" && activeWallpaperUri == wallpaperUri
                            val isTriggered = animatingSelectionUri == wallpaperUri
                            val isDownloadedWallpaper = !wallpaperUri.startsWith("file:///android_asset/")
                            var isFocused by remember { mutableStateOf(false) }

                            val scale by animateFloatPerf(
                                targetValue = when {
                                    TvPerformanceMode.animationsDisabled -> 1.0f
                                    isTriggered -> 0.94f
                                    isFocused -> 1.05f
                                    else -> 1.0f
                                },
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "WallpaperItemScale"
                            )

                            val thumbRequest = remember(wallpaperUri) {
                                ImageRequest.Builder(context)
                                    .data(wallpaperUri)
                                    .size(640, 360)
                                    .crossfade(false)
                                    .build()
                            }

                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E202B)),
                                elevation = CardDefaults.cardElevation(
                                    defaultElevation = if (isFocused || isSelected) 16.dp else 4.dp
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .then(
                                        if (index == 0) Modifier.focusRequester(firstStaticCardFocus)
                                        else Modifier
                                    )
                                    .scale(scale)
                                    .onFocusChanged { isFocused = it.isFocused }
                                    .border(
                                        width = when {
                                            isFocused -> 3.dp
                                            isSelected -> 2.5.dp
                                            else -> 1.dp
                                        },
                                        color = when {
                                            isFocused -> Color.White
                                            isSelected -> CyanPrimary
                                            else -> Color(0x26FFFFFF)
                                        },
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable {
                                        animatingSelectionUri = wallpaperUri
                                        scope.launch {
                                            delay(120L)
                                            onSelectWallpaper(wallpaperUri)
                                        }
                                    }
                                    .testTag("preset_wallpaper_card_$index")
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    AsyncImage(
                                        model = thumbRequest,
                                        contentDescription = "Wallpaper ${index + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    if (isDownloadedWallpaper) {
                                        var deleteFocused by remember { mutableStateOf(false) }
                                        Surface(
                                            shape = CircleShape,
                                            color = if (deleteFocused) CoralAccent else Color(0xCC181B26),
                                            border = BorderStroke(1.dp, if (deleteFocused) Color.White else CoralAccent.copy(alpha = 0.7f)),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(10.dp)
                                                .size(32.dp)
                                                .onFocusChanged { deleteFocused = it.isFocused }
                                                .clickable {
                                                    deleteDownloadedWallpaper(wallpaperUri)
                                                }
                                                .testTag("delete_downloaded_wallpaper_$index")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Delete Downloaded Wallpaper",
                                                    tint = if (deleteFocused) Color(0xFF12131A) else CoralAccent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = isSelected || isTriggered,
                                        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                                        exit = scaleOut() + fadeOut(),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = CyanPrimary,
                                            shadowElevation = 8.dp,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected Wallpaper",
                                                    tint = Color(0xFF12131A),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Full-Width Footer Row for Static Wallpapers: Load More (+5) + Search More Wallpapers in Browser
                        item(span = { GridItemSpan(3) }) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    var loadMoreFocused by remember { mutableStateOf(false) }
                                    Button(
                                        onClick = { loadMoreOnlineWallpapers() },
                                        enabled = !isDownloadingBatch,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (loadMoreFocused) Color.White else Color(0xFF25293C),
                                            contentColor = if (loadMoreFocused) Color(0xFF12131A) else CyanPrimary
                                        ),
                                        border = BorderStroke(
                                            width = if (loadMoreFocused) 2.dp else 1.5.dp,
                                            color = if (loadMoreFocused) Color.White else CyanPrimary
                                        ),
                                        shape = RoundedCornerShape(22.dp),
                                        modifier = Modifier
                                            .height(50.dp)
                                            .onFocusChanged { loadMoreFocused = it.isFocused }
                                            .testTag("wallpapers_load_more_button")
                                    ) {
                                        if (isDownloadingBatch) {
                                            CircularProgressIndicator(
                                                color = CyanPrimary,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = "Downloading Wallpapers $nextWallpaperBatchStart–${nextWallpaperBatchStart + 4}...",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.CloudDownload,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (noMoreAvailable) "No more available" else "Load More Wallpapers (+5)",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }

                                    var searchWebFocused by remember { mutableStateOf(false) }
                                    OutlinedButton(
                                        onClick = onSearchStaticWallpapersInBrowser,
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (searchWebFocused) Color.White else Color(0xFF1D2130),
                                            contentColor = if (searchWebFocused) Color(0xFF12131A) else Color.White
                                        ),
                                        border = BorderStroke(1.5.dp, if (searchWebFocused) Color.White else VioletSecondary),
                                        shape = RoundedCornerShape(22.dp),
                                        modifier = Modifier
                                            .height(50.dp)
                                            .onFocusChanged { searchWebFocused = it.isFocused }
                                    ) {
                                        Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Search More Wallpapers in Browser",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }

                                if (!loadMoreStatusMessage.isNullOrBlank()) {
                                    Text(
                                        text = loadMoreStatusMessage ?: "",
                                        color = if (noMoreAvailable) AmberAccent else EmeraldSuccess,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.testTag("wallpapers_load_more_status")
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // 3 Live Wallpapers Per Row Vertical Grid (Previews OFF by default unless enabled in Control Panel)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("live_wallpapers_grid"),
                        contentPadding = PaddingValues(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(
                            items = allLiveWallpapers,
                            key = { _, item -> item.id }
                        ) { index, liveItem ->
                            val isSelected = wallpaperModeType == "LIVE" && activeLiveWallpaperUri == liveItem.uri
                            Box(modifier = Modifier.fillMaxWidth()) {
                                TvLiveWallpaperPreviewCard(
                                    item = liveItem,
                                    isSelected = isSelected,
                                    playPreview = liveWallpaperPreviewEnabled,
                                    onSelect = {
                                        onSelectLiveWallpaper(liveItem.uri)
                                    },
                                    modifier = Modifier
                                        .then(
                                            if (index == 0) Modifier.focusRequester(firstLiveCardFocus)
                                            else Modifier
                                        )
                                        .testTag("live_wallpaper_card_$index")
                                )

                                if (!liveItem.isBundled) {
                                    var delFocused by remember { mutableStateOf(false) }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (delFocused) CoralAccent else Color(0xCC181B26),
                                        border = BorderStroke(1.5.dp, if (delFocused) Color.White else CoralAccent),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(10.dp)
                                            .size(32.dp)
                                            .onFocusChanged { delFocused = it.isFocused }
                                            .clickable { deleteUserLiveWallpaper(liveItem.uri) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete Live Video",
                                                tint = if (delFocused) Color(0xFF12131A) else CoralAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Footer Row in Live Tab: Upload / Pick Video from File Explorer + Download Live Wallpapers in Browser
                        item(span = { GridItemSpan(3) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp, bottom = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                var pickVideoFocused by remember { mutableStateOf(false) }
                                Button(
                                    onClick = onOpenFileExplorerForLive,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (pickVideoFocused) Color.White else CyanPrimary,
                                        contentColor = Color(0xFF12131A)
                                    ),
                                    border = if (pickVideoFocused) BorderStroke(2.5.dp, CyanPrimary) else null,
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .onFocusChanged { pickVideoFocused = it.isFocused }
                                ) {
                                    Icon(imageVector = Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Upload / Pick Video from Storage", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }

                                var dlLiveFocused by remember { mutableStateOf(false) }
                                OutlinedButton(
                                    onClick = onDownloadLiveWallpapersInBrowser,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (dlLiveFocused) Color.White else Color(0xFF1D2130),
                                        contentColor = if (dlLiveFocused) Color(0xFF12131A) else Color.White
                                    ),
                                    border = BorderStroke(if (dlLiveFocused) 2.5.dp else 1.5.dp, if (dlLiveFocused) Color.White else CyanPrimary),
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .onFocusChanged { dlLiveFocused = it.isFocused }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudDownload,
                                        contentDescription = null,
                                        tint = if (dlLiveFocused) Color(0xFF12131A) else CyanPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Download Live Wallpapers in Browser",
                                        color = if (dlLiveFocused) Color(0xFF12131A) else Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Expanded, Full-Featured RNA. TV Control Panel Dialog:
 * - Includes:
 *   1. Single-Row vs 2-Row Home Apps toggle + 'Recent Apps' Row ON/OFF toggle + Startup Wallpaper Splash Screen toggle
 *   2. 19 App Icon Shapes Selector (including Wide 16:9 TV Banners for Rectangle)
 *   3. Live Wallpaper Playback Resolution Selector (360p, 480p, 720p Default, 1080p)
 *   4. Auto 4K Ambient Mode Idle Timer (Off, 1, 3, 5, 10, 15, 20, 25, 30 min)
 *   5. Remapper, Key Links Editor (BUTTON_1..16 + Xbox Keycodes), and RNA TV Keyboard IME setup
 *   6. Optional Device Admin Access & Optional Auto-Back on USB Boot Detection (< 1 min)
 *   7. Night Eye-Care Warmth Filter, Sleep Timer, and Live 4K Network Speed Test.
 */
internal enum class ControlPanelTab(
    val title: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color
) {
    HOME_LAYOUT("Home & Layout", "Grid & Boot", Icons.Default.GridView, CyanPrimary),
    ICON_SHAPES("Icon Shapes", "19 TV Masks", Icons.Default.Category, VioletSecondary),
    WALLPAPERS_AMBIENT("Wallpapers & Ambient", "Live & Static", Icons.Default.Wallpaper, EmeraldSuccess),
    AI_SYSTEM("System & AI", "Performance & AI", Icons.Default.AutoAwesome, AmberAccent),
    FUNCTIONS("Functions", "Menus & Tools", Icons.Default.Apps, CoralAccent)
}

@Composable
private fun TvPowerHubDialog(
    context: Context,
    initialTab: ControlPanelTab = ControlPanelTab.HOME_LAYOUT,
    onTabChanged: (ControlPanelTab) -> Unit = {},
    showRecentAppsRow: Boolean,
    onToggleRecentAppsRow: (Boolean) -> Unit,
    singleRowHomeApps: Boolean,
    onToggleSingleRowHomeApps: (Boolean) -> Unit,
    showYoutubeSearchBar: Boolean = false,
    onToggleYoutubeSearchBar: (Boolean) -> Unit = {},
    onClearRecentApps: () -> Unit,
    performanceModeEnabled: Boolean,
    onTogglePerformanceMode: (Boolean) -> Unit,
    ultraModeEnabled: Boolean = false,
    onToggleUltraMode: (Boolean) -> Unit = {},
    browserFastPerformanceMode: Boolean = true,
    onToggleBrowserFastPerformanceMode: (Boolean) -> Unit = {},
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
    liveWallpaperPreviewEnabled: Boolean = false,
    onToggleLiveWallpaperPreview: (Boolean) -> Unit = {},
    ambientIdleMinutes: Int,
    onSelectAmbientIdleMinutes: (Int) -> Unit,
    askWhoIsWatchingOnBoot: Boolean = false,
    onToggleAskWhoIsWatchingOnBoot: (Boolean) -> Unit = {},
    usbBootAutoBackEnabled: Boolean,
    onToggleUsbBootAutoBack: (Boolean) -> Unit,
    openRnaAtBootEnabled: Boolean = false,
    onToggleOpenRnaAtBoot: (Boolean) -> Unit = {},
    replaceGoogleAssistantEnabled: Boolean,
    onToggleReplaceGoogleAssistant: (Boolean) -> Unit,
    aiTtsEnabled: Boolean,
    onToggleAiTts: (Boolean) -> Unit,
    rnaAiAppEnabled: Boolean,
    onToggleRnaAiAppEnabled: (Boolean) -> Unit,
    onOpenRnaAiSettings: () -> Unit,
    onOpenKeyRemapper: () -> Unit,
    onOpenTriggersAndMacros: () -> Unit = {},
    onOpenKeyLinksEditor: () -> Unit,
    onOpenVoiceAssistant: () -> Unit,
    onOpenUpdatesDrawer: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenDevices: () -> Unit,
    onOpenRnaStudioSettings: () -> Unit,
    onOpenSetupWizard: () -> Unit = {},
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
    isParentProfile: Boolean = false,
    onOpenParentsApp: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onOpenScreenTime: () -> Unit = {},
    onOpenCustomDisplay: () -> Unit = {},
    onOpenSlideshowManager: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var imeControllerBridgeEnabled by remember {
        mutableStateOf(RnaKeyLinksRegistry.isControllerOverKeyboardImeEnabled(context))
    }

    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    val initialTabFocusRequester = remember { FocusRequester() }
    LaunchedEffect(initialTab) {
        onTabChanged(initialTab)
        if (initialTab != ControlPanelTab.HOME_LAYOUT) {
            delay(70L)
            runCatching { initialTabFocusRequester.requestFocus() }
        }
    }
    var isTestingNetwork by remember { mutableStateOf(false) }
    var showFontPickerDialog by remember { mutableStateOf(false) }
    var downloadMbps by remember { mutableStateOf<Double?>(null) }
    var latencyMs by remember { mutableStateOf<Long?>(null) }
    var localIpAddress by remember { mutableStateOf("Detecting...") }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            localIpAddress = getDeviceLocalIpAddress()
        }
    }

    fun runRealSpeedTest() {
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
                    val pingElapsedMs = ((System.nanoTime() - pingStart) / 1_000_000L).coerceAtLeast(1L)
                    latencyMs = pingElapsedMs

                    val dlUrl = URL("https://images.unsplash.com/photo-1534447677768-be436bb09401?w=2400&q=90")
                    val dlStart = System.nanoTime()
                    val dlConn = (dlUrl.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 6000
                        readTimeout = 6000
                        useCaches = false
                    }
                    var totalBytes = 0L
                    dlConn.inputStream.use { input ->
                        val buffer = ByteArray(16 * 1024)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            totalBytes += read
                        }
                    }
                    dlConn.disconnect()
                    val elapsedSec = ((System.nanoTime() - dlStart) / 1_000_000_000.0).coerceAtLeast(0.05)
                    val bits = totalBytes * 8.0
                    downloadMbps = (bits / elapsedSec) / 1_000_000.0
                } catch (_: Exception) {
                    latencyMs = -1L
                } finally {
                    isTestingNetwork = false
                }
            }
        }
    }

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
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xF2141620),
                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.88f)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // LEFT NAVIGATION RAIL (M3 Tonal Surface matching Wallpaper Picker)
                    Column(
                        modifier = Modifier
                            .width(252.dp)
                            .fillMaxHeight()
                            .background(Color(0xFF1A1D2B))
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            // Header with M3 Circular SVG Icon Badge + Close Button
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = CyanPrimary.copy(alpha = 0.18f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Tune,
                                                contentDescription = null,
                                                tint = CyanPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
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
                                Surface(
                                    shape = CircleShape,
                                    color = if (closeFocused) Color.White else Color(0xFF222534),
                                    border = BorderStroke(
                                        width = if (closeFocused) 2.dp else 1.dp,
                                        color = if (closeFocused) Color.White else Color(0x38FFFFFF)
                                    ),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .onFocusChanged { closeFocused = it.isFocused }
                                        .clickable { onDismiss() }
                                        .testTag("power_hub_close_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Close Control Panel",
                                            tint = if (closeFocused) Color(0xFF12131A) else Color(0xFFE4E1E9),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = Color(0x22FFFFFF))

                            // M3 Tonal Pill Navigation Tabs
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ControlPanelTab.entries.forEach { tab ->
                                    var tabFocused by remember { mutableStateOf(false) }
                                    val isSelected = selectedTab == tab
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = when {
                                            tabFocused -> Color.White
                                            isSelected -> tab.accent.copy(alpha = 0.16f)
                                            else -> Color.Transparent
                                        },
                                        border = when {
                                            tabFocused -> BorderStroke(2.dp, Color.White)
                                            isSelected -> BorderStroke(1.dp, tab.accent.copy(alpha = 0.45f))
                                            else -> null
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .then(
                                                if (tab == initialTab) Modifier.focusRequester(initialTabFocusRequester)
                                                else Modifier
                                            )
                                            .onFocusChanged { tabFocused = it.isFocused }
                                            .clickable {
                                                selectedTab = tab
                                                onTabChanged(tab)
                                            }
                                            .testTag("control_panel_tab_${tab.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = when {
                                                    tabFocused -> Color(0xFF12131A).copy(alpha = 0.10f)
                                                    isSelected -> tab.accent.copy(alpha = 0.22f)
                                                    else -> Color(0xFF222534)
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = tab.icon,
                                                        contentDescription = null,
                                                        tint = when {
                                                            tabFocused -> Color(0xFF12131A)
                                                            isSelected -> tab.accent
                                                            else -> Color(0xFFA0A5BA)
                                                        },
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = tab.title,
                                                color = when {
                                                    tabFocused -> Color(0xFF12131A)
                                                    isSelected -> Color.White
                                                    else -> Color(0xFFB4B9CE)
                                                },
                                                fontFamily = BodyFontFamily,
                                                fontWeight = if (isSelected || tabFocused) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Quiet Footer Version Stamp
                        Text(
                            text = "RNA. TV  v${com.frostysys.BuildConfig.VERSION_NAME}",
                            color = Color(0xFF7B829C),
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }

                    // Hairline Vertical Divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(Color(0x22FFFFFF))
                    )

                    // RIGHT CONTENT PANE (Unified M3 Surface Aesthetic)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 28.dp, vertical = 22.dp)
                    ) {
                        // Section Title Header with Proper M3 Circular SVG Icon Badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = selectedTab.accent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, selectedTab.accent.copy(alpha = 0.40f)),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = selectedTab.icon,
                                        contentDescription = null,
                                        tint = selectedTab.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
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
                        HorizontalDivider(color = Color(0x20FFFFFF))
                        Spacer(modifier = Modifier.height(16.dp))

                        // Animated Tab Body
                        PerfAnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(120))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            label = "control_panel_tab_transition"
                        ) { activeTab ->
                            when (activeTab) {
                                ControlPanelTab.HOME_LAYOUT -> {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(bottom = 16.dp)
                                    ) {
                                        item {
                                            val currentFont = AppFontManager.selectedOption
                                            val currentFontFamily = remember(currentFont.id) {
                                                AppFontManager.getPreviewFontFamily(currentFont)
                                            }
                                            var fontTileFocused by remember { mutableStateOf(false) }
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (fontTileFocused) Color.White else Color(0xFF121726),
                                                border = BorderStroke(
                                                    width = if (fontTileFocused) 2.dp else 1.dp,
                                                    color = if (fontTileFocused) Color.White else Color.White.copy(alpha = 0.07f)
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(62.dp)
                                                    .onFocusChanged { fontTileFocused = it.isFocused }
                                                    .clickable { showFontPickerDialog = true }
                                                    .testTag("tv_home_settings_font_btn")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 18.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.TextFields,
                                                            contentDescription = null,
                                                            tint = if (fontTileFocused) Color(0xFF080B13) else CyanPrimary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Text(
                                                            text = "Font",
                                                            color = if (fontTileFocused) Color(0xFF080B13) else Color.White,
                                                            fontFamily = BodyFontFamily,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 14.5.sp,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = currentFont.displayName,
                                                            color = if (fontTileFocused) Color(0xFF080B13) else CyanPrimary,
                                                            fontFamily = currentFontFamily,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 14.sp,
                                                            maxLines = 1
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Default.ChevronRight,
                                                            contentDescription = null,
                                                            tint = if (fontTileFocused) Color(0xFF080B13) else Color(0xFF64748B),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                ExpressiveToggleTile(
                                                    title = "Single Row Apps",
                                                    badge = if (singleRowHomeApps) "1 Row" else "2 Rows",
                                                    icon = Icons.Default.ViewCarousel,
                                                    checked = singleRowHomeApps,
                                                    accentColor = CyanPrimary,
                                                    onCheckedChange = onToggleSingleRowHomeApps,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_single_row_home_apps")
                                                )
                                                ExpressiveToggleTile(
                                                    title = "Recent Apps Row",
                                                    badge = "",
                                                    icon = Icons.Default.History,
                                                    checked = showRecentAppsRow,
                                                    accentColor = VioletSecondary,
                                                    onCheckedChange = onToggleRecentAppsRow,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_recent_apps_row")
                                                )
                                            }
                                        }

                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                ExpressiveToggleTile(
                                                    title = "Ask Profile on Boot",
                                                    badge = "",
                                                    icon = Icons.Default.AccountCircle,
                                                    checked = askWhoIsWatchingOnBoot,
                                                    accentColor = CyanPrimary,
                                                    onCheckedChange = onToggleAskWhoIsWatchingOnBoot,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_who_is_watching_boot")
                                                )
                                                ExpressiveToggleTile(
                                                    title = "Startup Splash",
                                                    badge = "",
                                                    icon = Icons.Default.AutoAwesomeMotion,
                                                    checked = splashScreenEnabled,
                                                    accentColor = AmberAccent,
                                                    onCheckedChange = onToggleSplashScreen,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_splash_screen")
                                                )
                                            }
                                        }

                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                ExpressiveToggleTile(
                                                    title = "YouTube Search Bar",
                                                    badge = "",
                                                    icon = Icons.Default.PlayCircleOutline,
                                                    checked = showYoutubeSearchBar,
                                                    accentColor = Color(0xFFFF3B3B),
                                                    onCheckedChange = onToggleYoutubeSearchBar,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_youtube_search_bar")
                                                )
                                                ExpressiveToggleTile(
                                                    title = "Open at Boot",
                                                    badge = "",
                                                    icon = Icons.Default.Launch,
                                                    checked = openRnaAtBootEnabled,
                                                    accentColor = AmberAccent,
                                                    onCheckedChange = onToggleOpenRnaAtBoot,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_open_rna_at_boot")
                                                )
                                            }
                                        }

                                        // v3.9 Optional Home Widgets, Now Playing, and Screen Time App Toggles (all OFF by default)
                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                ExpressiveToggleTile(
                                                    title = "Home Widgets",
                                                    badge = "",
                                                    icon = Icons.Default.Widgets,
                                                    checked = homeWidgetsEnabled,
                                                    accentColor = CyanPrimary,
                                                    onCheckedChange = onToggleHomeWidgets,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_home_widgets")
                                                )
                                                ExpressiveToggleTile(
                                                    title = "Now Playing",
                                                    badge = "",
                                                    icon = Icons.Default.MusicNote,
                                                    checked = showNowPlayingWidget,
                                                    accentColor = VioletSecondary,
                                                    onCheckedChange = onToggleNowPlayingWidget,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_now_playing_widget")
                                                )
                                            }
                                        }

                                        item {
                                            ExpressiveToggleTile(
                                                title = "Add Screen Time as App",
                                                badge = "",
                                                icon = Icons.Default.BarChart,
                                                checked = showScreenTimeAsApp,
                                                accentColor = EmeraldSuccess,
                                                onCheckedChange = onToggleScreenTimeAsApp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("toggle_screen_time_as_app")
                                            )
                                        }

                                        item {
                                            var isDefaultLauncherActive by remember {
                                                val p = context.getSharedPreferences(
                                                    com.frostysys.RnaHomeInterceptorService.PREFS_NAME,
                                                    Context.MODE_PRIVATE
                                                )
                                                mutableStateOf(
                                                    p.getBoolean(
                                                        com.frostysys.RnaHomeInterceptorService.KEY_INTERCEPT_HOME,
                                                        true
                                                    )
                                                )
                                            }
                                            ExpressiveToggleTile(
                                                title = "Set RNA. TV as Default Launcher",
                                                badge = "",
                                                icon = Icons.Default.Tv,
                                                checked = isDefaultLauncherActive,
                                                accentColor = CyanPrimary,
                                                onCheckedChange = { next ->
                                                    isDefaultLauncherActive = next
                                                    context.getSharedPreferences(
                                                        com.frostysys.RnaHomeInterceptorService.PREFS_NAME,
                                                        Context.MODE_PRIVATE
                                                    ).edit()
                                                        .putBoolean(
                                                            com.frostysys.RnaHomeInterceptorService.KEY_INTERCEPT_HOME,
                                                            next
                                                        )
                                                        .apply()
                                                    if (next && !com.frostysys.RnaHomeInterceptorService.isAccessibilityServiceEnabled(context)) {
                                                        Toast.makeText(
                                                            context,
                                                            "Enable RNA. TV in Accessibility so it intercepts the stock launcher",
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                    } else if (next && RnaAdbEngine.isConnected) {
                                                        scope.launch { RnaAdbEngine.killStockLaunchersViaAdb(context) }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("toggle_set_rna_default_launcher")
                                            )
                                        }

                                        item {
                                            val adbConnState by RnaAdbEngine.connectionState.collectAsState()
                                            val adbReady = adbConnState.status == AdbConnectionStatus.CONNECTED
                                            var forceReplaceLauncher by remember {
                                                mutableStateOf(RnaAdbEngine.isForceReplaceLauncherEnabled(context))
                                            }
                                            var isApplyingLauncherAdb by remember { mutableStateOf(false) }
                                            ExpressiveToggleTile(
                                                title = "Force Replace Stock Launcher (ADB)",
                                                badge = when {
                                                    isApplyingLauncherAdb -> "Applying..."
                                                    !adbReady -> "ADB Off"
                                                    else -> ""
                                                },
                                                icon = Icons.Default.Android,
                                                checked = forceReplaceLauncher,
                                                accentColor = EmeraldSuccess,
                                                onCheckedChange = { next ->
                                                    if (isApplyingLauncherAdb) return@ExpressiveToggleTile
                                                    if (!adbReady) {
                                                        Toast.makeText(context, "Connect ADB Tools first", Toast.LENGTH_SHORT).show()
                                                        return@ExpressiveToggleTile
                                                    }
                                                    isApplyingLauncherAdb = true
                                                    scope.launch {
                                                        val res = if (next) {
                                                            RnaAdbEngine.forceReplaceStockLauncher(context)
                                                        } else {
                                                            RnaAdbEngine.restoreStockTvHome(context)
                                                        }
                                                        isApplyingLauncherAdb = false
                                                        if (res.success) {
                                                            forceReplaceLauncher = next
                                                            Toast.makeText(
                                                                context,
                                                                if (next) "Stock launcher disabled via ADB" else "Stock launcher restored",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        } else {
                                                            Toast.makeText(context, res.error.ifBlank { "ADB launcher update failed" }, Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("toggle_adb_force_replace_launcher")
                                            )
                                        }

                                        item {
                                            ExpressiveToggleTile(
                                                title = "Auto-Back on USB Boot Popup",
                                                badge = "",
                                                icon = Icons.Default.Usb,
                                                checked = usbBootAutoBackEnabled,
                                                accentColor = EmeraldSuccess,
                                                onCheckedChange = onToggleUsbBootAutoBack,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("toggle_usb_boot_auto_back")
                                            )
                                        }
                                    }
                                }

                                ControlPanelTab.ICON_SHAPES -> {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        // Clean Compact Active Shape Bar
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = Color(0xFF121726),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                                ) {
                                                    val activeShapePreview = remember(selectedAppIconShape) {
                                                        resolveComposeShapeForAppIcon(selectedAppIconShape)
                                                    }
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.size(width = 58.dp, height = 40.dp)
                                                    ) {
                                                        Surface(
                                                            shape = activeShapePreview,
                                                            color = VioletSecondary.copy(alpha = 0.22f),
                                                            border = BorderStroke(1.5.dp, CyanPrimary),
                                                            modifier = if (selectedAppIconShape.isWideBanner) {
                                                                Modifier.size(width = 56.dp, height = 34.dp)
                                                            } else {
                                                                Modifier.size(38.dp)
                                                            }
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Apps,
                                                                    contentDescription = null,
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Text(
                                                        text = selectedAppIconShape.label,
                                                        color = Color.White,
                                                        fontFamily = DisplayFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 16.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = VioletSecondary.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = "${TvAppIconShape.entries.size} Shapes",
                                                        color = VioletSecondary,
                                                        fontFamily = MonoFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                        }

                                        // 4-Column Minimal Visual Shape Grid
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(4),
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                                .testTag("tv_settings_app_icon_shapes_row"),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            contentPadding = PaddingValues(bottom = 12.dp)
                                        ) {
                                            itemsIndexed(
                                                items = TvAppIconShape.entries,
                                                key = { _, shapeOpt -> shapeOpt.id }
                                            ) { _, shapeOpt ->
                                                val isSel = selectedAppIconShape == shapeOpt
                                                var shapeFocused by remember { mutableStateOf(false) }
                                                val tileScale by animateFloatPerf(
                                                    targetValue = if (shapeFocused && !TvPerformanceMode.animationsDisabled) 1.03f else 1f,
                                                    label = "shape_tile_scale_${shapeOpt.id}"
                                                )
                                                val previewShape = remember(shapeOpt) {
                                                    resolveComposeShapeForAppIcon(shapeOpt)
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = when {
                                                        shapeFocused -> Color.White
                                                        isSel -> VioletSecondary.copy(alpha = 0.16f)
                                                        else -> Color(0xFF121726)
                                                    },
                                                    border = BorderStroke(
                                                        width = if (shapeFocused) 2.dp else 1.dp,
                                                        color = when {
                                                            shapeFocused -> Color.White
                                                            isSel -> VioletSecondary.copy(alpha = 0.7f)
                                                            else -> Color.White.copy(alpha = 0.07f)
                                                        }
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(102.dp)
                                                        .graphicsLayer {
                                                            scaleX = tileScale
                                                            scaleY = tileScale
                                                        }
                                                        .onFocusChanged { shapeFocused = it.isFocused }
                                                        .focusable()
                                                        .onKeyEvent { event ->
                                                            if (event.type == KeyEventType.KeyDown &&
                                                                (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                                                            ) {
                                                                onSelectAppIconShape(shapeOpt)
                                                                true
                                                            } else false
                                                        }
                                                        .clickable { onSelectAppIconShape(shapeOpt) }
                                                        .testTag("icon_shape_chip_${shapeOpt.id}")
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(10.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center
                                                    ) {
                                                        Surface(
                                                            shape = previewShape,
                                                            color = when {
                                                                shapeFocused -> Color(0xFF0E1424)
                                                                isSel -> VioletSecondary.copy(alpha = 0.30f)
                                                                else -> Color(0xFF1E2538)
                                                            },
                                                            border = BorderStroke(
                                                                1.5.dp,
                                                                when {
                                                                    shapeFocused -> Color(0xFF0E1424)
                                                                    isSel -> VioletSecondary
                                                                    else -> Color.White.copy(alpha = 0.18f)
                                                                }
                                                            ),
                                                            modifier = if (shapeOpt.isWideBanner) {
                                                                Modifier.size(width = 62.dp, height = 34.dp)
                                                            } else {
                                                                Modifier.size(40.dp)
                                                            }
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                if (isSel) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Check,
                                                                        contentDescription = null,
                                                                        tint = Color.White,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        Spacer(modifier = Modifier.height(8.dp))
                                                        Text(
                                                            text = shapeOpt.label,
                                                            color = if (shapeFocused) Color(0xFF080B13) else Color.White,
                                                            fontFamily = BodyFontFamily,
                                                            fontWeight = if (isSel || shapeFocused) FontWeight.Bold else FontWeight.Medium,
                                                            fontSize = 12.sp,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                ControlPanelTab.WALLPAPERS_AMBIENT -> {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(bottom = 16.dp)
                                    ) {
                                        item {
                                            ExpressiveToggleTile(
                                                title = "Live Wallpaper Previews in Picker",
                                                badge = "",
                                                icon = Icons.Default.PlayCircleOutline,
                                                checked = liveWallpaperPreviewEnabled,
                                                accentColor = EmeraldSuccess,
                                                onCheckedChange = onToggleLiveWallpaperPreview,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("toggle_live_wallpaper_preview")
                                            )
                                        }

                                        item {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = Color(0xFF121726),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(16.dp),
                                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.HighQuality,
                                                                contentDescription = null,
                                                                tint = EmeraldSuccess,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                            Text(
                                                                text = "Live Wallpaper Resolution",
                                                                color = Color.White,
                                                                fontFamily = BodyFontFamily,
                                                                fontWeight = FontWeight.SemiBold,
                                                                fontSize = 14.5.sp
                                                            )
                                                        }
                                                        Text(
                                                            text = liveWallpaperResolution.label,
                                                            color = EmeraldSuccess,
                                                            fontFamily = MonoFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.sp
                                                        )
                                                    }

                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        LiveWallpaperResolution.entries.forEach { resOpt ->
                                                            val isResSel = liveWallpaperResolution == resOpt
                                                            var resFocused by remember { mutableStateOf(false) }
                                                            Surface(
                                                                shape = RoundedCornerShape(12.dp),
                                                                color = when {
                                                                    resFocused -> Color.White
                                                                    isResSel -> EmeraldSuccess.copy(alpha = 0.18f)
                                                                    else -> Color(0xFF1A2133)
                                                                },
                                                                border = BorderStroke(
                                                                    width = if (resFocused) 2.dp else 1.dp,
                                                                    color = when {
                                                                        resFocused -> Color.White
                                                                        isResSel -> EmeraldSuccess.copy(alpha = 0.65f)
                                                                        else -> Color.White.copy(alpha = 0.06f)
                                                                    }
                                                                ),
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .height(42.dp)
                                                                    .onFocusChanged { resFocused = it.isFocused }
                                                                    .focusable()
                                                                    .onKeyEvent { event ->
                                                                        if (event.type == KeyEventType.KeyDown &&
                                                                            (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                                                                        ) {
                                                                            onSelectLiveWallpaperResolution(resOpt)
                                                                            true
                                                                        } else false
                                                                    }
                                                                    .clickable { onSelectLiveWallpaperResolution(resOpt) }
                                                                    .testTag("live_res_chip_${resOpt.id}")
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Text(
                                                                        text = resOpt.label,
                                                                        color = if (resFocused) Color(0xFF080B13) else if (isResSel) EmeraldSuccess else Color(0xFFCBD5E1),
                                                                        fontFamily = BodyFontFamily,
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 12.sp
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        item {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = Color(0xFF121726),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(16.dp),
                                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Tv,
                                                                contentDescription = null,
                                                                tint = CyanPrimary,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                            Text(
                                                                text = "Ambient Idle Timer",
                                                                color = Color.White,
                                                                fontFamily = BodyFontFamily,
                                                                fontWeight = FontWeight.SemiBold,
                                                                fontSize = 14.5.sp
                                                            )
                                                        }
                                                        Text(
                                                            text = if (ambientIdleMinutes == 0) "Off" else "${ambientIdleMinutes}m",
                                                            color = CyanPrimary,
                                                            fontFamily = MonoFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.sp
                                                        )
                                                    }

                                                    val idleOptions = listOf(0, 1, 3, 5, 10, 15, 20, 25, 30)
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .horizontalScroll(rememberScrollState()),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        idleOptions.forEach { mins ->
                                                            val isSel = ambientIdleMinutes == mins
                                                            var chipFocused by remember { mutableStateOf(false) }
                                                            Surface(
                                                                shape = RoundedCornerShape(11.dp),
                                                                color = when {
                                                                    chipFocused -> Color.White
                                                                    isSel -> CyanPrimary.copy(alpha = 0.18f)
                                                                    else -> Color(0xFF1A2133)
                                                                },
                                                                border = BorderStroke(
                                                                    width = if (chipFocused) 2.dp else 1.dp,
                                                                    color = when {
                                                                        chipFocused -> Color.White
                                                                        isSel -> CyanPrimary.copy(alpha = 0.65f)
                                                                        else -> Color.White.copy(alpha = 0.06f)
                                                                    }
                                                                ),
                                                                modifier = Modifier
                                                                    .height(38.dp)
                                                                    .onFocusChanged { chipFocused = it.isFocused }
                                                                    .focusable()
                                                                    .onKeyEvent { event ->
                                                                        if (event.type == KeyEventType.KeyDown &&
                                                                            (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                                                                        ) {
                                                                            onSelectAmbientIdleMinutes(mins)
                                                                            true
                                                                        } else false
                                                                    }
                                                                    .clickable { onSelectAmbientIdleMinutes(mins) }
                                                                    .testTag("ambient_idle_chip_$mins")
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier.padding(horizontal = 14.dp),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Text(
                                                                        text = if (mins == 0) "Off" else "${mins}m",
                                                                        color = if (chipFocused) Color(0xFF080B13) else if (isSel) CyanPrimary else Color(0xFFCBD5E1),
                                                                        fontFamily = BodyFontFamily,
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 12.sp
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = Color(0xFF121726),
                                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(16.dp),
                                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = "Night Warmth",
                                                                color = Color.White,
                                                                fontFamily = BodyFontFamily,
                                                                fontWeight = FontWeight.SemiBold,
                                                                fontSize = 14.sp
                                                            )
                                                            Text(
                                                                text = if (nightWarmthIntensity <= 0.01f) "Off" else "${(nightWarmthIntensity * 100).toInt()}%",
                                                                color = AmberAccent,
                                                                fontFamily = MonoFontFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 12.sp
                                                            )
                                                        }
                                                        val warmthPresets = listOf(0f to "Off", 0.25f to "25%", 0.5f to "50%", 0.75f to "75%")
                                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            warmthPresets.forEach { (level, label) ->
                                                                val isSel = kotlin.math.abs(nightWarmthIntensity - level) < 0.08f
                                                                var wFocused by remember { mutableStateOf(false) }
                                                                Surface(
                                                                    shape = RoundedCornerShape(10.dp),
                                                                    color = when {
                                                                        wFocused -> Color.White
                                                                        isSel -> AmberAccent.copy(alpha = 0.18f)
                                                                        else -> Color(0xFF1A2133)
                                                                    },
                                                                    border = BorderStroke(
                                                                        1.dp,
                                                                        when {
                                                                            wFocused -> Color.White
                                                                            isSel -> AmberAccent.copy(alpha = 0.65f)
                                                                            else -> Color.White.copy(alpha = 0.06f)
                                                                        }
                                                                    ),
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .height(36.dp)
                                                                        .onFocusChanged { wFocused = it.isFocused }
                                                                        .focusable()
                                                                        .onKeyEvent { event ->
                                                                            if (event.type == KeyEventType.KeyDown &&
                                                                                (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                                                                            ) {
                                                                                onChangeNightWarmth(level)
                                                                                true
                                                                            } else false
                                                                        }
                                                                        .clickable { onChangeNightWarmth(level) }
                                                                ) {
                                                                    Box(contentAlignment = Alignment.Center) {
                                                                        Text(
                                                                            text = label,
                                                                            color = if (wFocused) Color(0xFF080B13) else if (isSel) AmberAccent else Color(0xFFCBD5E1),
                                                                            fontWeight = FontWeight.Bold,
                                                                            fontSize = 11.sp
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = Color(0xFF121726),
                                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(16.dp),
                                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = "Sleep Timer",
                                                                color = Color.White,
                                                                fontFamily = BodyFontFamily,
                                                                fontWeight = FontWeight.SemiBold,
                                                                fontSize = 14.sp
                                                            )
                                                            Text(
                                                                text = if (sleepTimerRemainingSeconds > 0) "${sleepTimerRemainingSeconds / 60}m" else "Off",
                                                                color = VioletSecondary,
                                                                fontFamily = MonoFontFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 12.sp
                                                            )
                                                        }
                                                        val sleepPresets = listOf(0 to "Off", 15 to "15m", 30 to "30m", 60 to "60m")
                                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            sleepPresets.forEach { (mins, label) ->
                                                                val activeMins = sleepTimerRemainingSeconds / 60
                                                                val isSel = (mins == 0 && sleepTimerRemainingSeconds == 0) ||
                                                                    (mins > 0 && activeMins in (mins - 5)..mins)
                                                                var sFocused by remember { mutableStateOf(false) }
                                                                Surface(
                                                                    shape = RoundedCornerShape(10.dp),
                                                                    color = when {
                                                                        sFocused -> Color.White
                                                                        isSel -> VioletSecondary.copy(alpha = 0.18f)
                                                                        else -> Color(0xFF1A2133)
                                                                    },
                                                                    border = BorderStroke(
                                                                        1.dp,
                                                                        when {
                                                                            sFocused -> Color.White
                                                                            isSel -> VioletSecondary.copy(alpha = 0.65f)
                                                                            else -> Color.White.copy(alpha = 0.06f)
                                                                        }
                                                                    ),
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .height(36.dp)
                                                                        .onFocusChanged { sFocused = it.isFocused }
                                                                        .focusable()
                                                                        .onKeyEvent { event ->
                                                                            if (event.type == KeyEventType.KeyDown &&
                                                                                (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                                                                            ) {
                                                                                onSetSleepTimerMinutes(mins)
                                                                                true
                                                                            } else false
                                                                        }
                                                                        .clickable { onSetSleepTimerMinutes(mins) }
                                                                ) {
                                                                    Box(contentAlignment = Alignment.Center) {
                                                                        Text(
                                                                            text = label,
                                                                            color = if (sFocused) Color(0xFF080B13) else if (isSel) VioletSecondary else Color(0xFFCBD5E1),
                                                                            fontWeight = FontWeight.Bold,
                                                                            fontSize = 11.sp
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                ControlPanelTab.AI_SYSTEM -> {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(bottom = 16.dp)
                                    ) {
                                        item {
                                            Text(
                                                text = "SYSTEM",
                                                color = Color(0xFF64748B),
                                                fontFamily = MonoFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.sp
                                            )
                                        }

                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                ExpressiveToggleTile(
                                                    title = "Performance Mode",
                                                    badge = "",
                                                    icon = Icons.Default.Speed,
                                                    checked = performanceModeEnabled,
                                                    accentColor = CyanPrimary,
                                                    onCheckedChange = onTogglePerformanceMode,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_performance_mode")
                                                )
                                                ExpressiveToggleTile(
                                                    title = "Ultra Performance",
                                                    badge = "",
                                                    icon = Icons.Default.Bolt,
                                                    checked = ultraModeEnabled,
                                                    accentColor = EmeraldSuccess,
                                                    onCheckedChange = onToggleUltraMode,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_ultra_mode")
                                                )
                                            }
                                        }

                                        item {
                                            var showUltraSettings by remember { mutableStateOf(false) }
                                            var ultraAnims by remember { mutableStateOf(TvPerformanceMode.isUltraAnimationsEnabled) }
                                            var ultraSolidBg by remember { mutableStateOf(TvPerformanceMode.isUltraSolidBackdrop) }
                                            var ultraLowMem by remember { mutableStateOf(TvPerformanceMode.isUltraLowMemBitmaps) }

                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = Color(0xFF121726),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    var ultraHeaderFocused by remember { mutableStateOf(false) }
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(if (ultraHeaderFocused) Color.White else Color(0xFF181F32))
                                                            .onFocusChanged { ultraHeaderFocused = it.isFocused }
                                                            .clickable { showUltraSettings = !showUltraSettings }
                                                            .padding(horizontal = 14.dp, vertical = 11.dp)
                                                            .testTag("control_panel_ultra_settings_btn"),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Tune,
                                                                contentDescription = "Ultra Settings",
                                                                tint = if (ultraHeaderFocused) Color(0xFF080B13) else EmeraldSuccess,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                            Text(
                                                                text = "Ultra Settings",
                                                                color = if (ultraHeaderFocused) Color(0xFF080B13) else Color.White,
                                                                fontFamily = BodyFontFamily,
                                                                fontWeight = FontWeight.SemiBold,
                                                                fontSize = 14.sp
                                                            )
                                                        }
                                                        Text(
                                                            text = if (showUltraSettings) "Hide" else "Configure",
                                                            color = if (ultraHeaderFocused) Color(0xFF080B13) else EmeraldSuccess,
                                                            fontFamily = BodyFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.sp
                                                        )
                                                    }

                                                    if (showUltraSettings) {
                                                        ExpressiveToggleTile(
                                                            title = "Ultra Optimized Animations",
                                                            badge = "",
                                                            icon = Icons.Default.AutoAwesome,
                                                            checked = ultraAnims,
                                                            accentColor = EmeraldSuccess,
                                                            onCheckedChange = { next ->
                                                                ultraAnims = next
                                                                TvPerformanceMode.setUltraAnimationsEnabled(context, next)
                                                            },
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("toggle_ultra_optimized_animations")
                                                        )
                                                        ExpressiveToggleTile(
                                                            title = "Pure Solid Backdrop",
                                                            badge = "",
                                                            icon = Icons.Default.Wallpaper,
                                                            checked = ultraSolidBg,
                                                            accentColor = CyanPrimary,
                                                            onCheckedChange = { next ->
                                                                ultraSolidBg = next
                                                                TvPerformanceMode.setUltraSolidBackdrop(context, next)
                                                            },
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("toggle_ultra_solid_backdrop")
                                                        )
                                                        ExpressiveToggleTile(
                                                            title = "Low-RAM Bitmaps",
                                                            badge = "",
                                                            icon = Icons.Default.Memory,
                                                            checked = ultraLowMem,
                                                            accentColor = AmberAccent,
                                                            onCheckedChange = { next ->
                                                                ultraLowMem = next
                                                                TvPerformanceMode.setUltraLowMemBitmaps(context, next)
                                                            },
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("toggle_ultra_low_mem_bitmaps")
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                ExpressiveToggleTile(
                                                    title = "Browser Fast Mode",
                                                    badge = "",
                                                    icon = Icons.Default.FlashOn,
                                                    checked = browserFastPerformanceMode,
                                                    accentColor = CyanPrimary,
                                                    onCheckedChange = onToggleBrowserFastPerformanceMode,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_browser_fast_mode")
                                                )
                                                ExpressiveToggleTile(
                                                    title = "Standalone Browser",
                                                    badge = "",
                                                    icon = Icons.Default.Language,
                                                    checked = browserAsStandaloneApp,
                                                    accentColor = CyanPrimary,
                                                    onCheckedChange = onToggleBrowserAsStandaloneApp,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_browser_standalone_app")
                                                )
                                            }
                                        }

                                        item {
                                            val adbConnState by RnaAdbEngine.connectionState.collectAsState()
                                            val adbReady = adbConnState.status == AdbConnectionStatus.CONNECTED
                                            var isFreeingRam by remember { mutableStateOf(false) }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                ExpressiveToggleTile(
                                                    title = "Auto-Kill Closed Apps",
                                                    badge = if (autoKillBackgroundApps && !adbReady) "ADB Off" else "",
                                                    icon = Icons.Default.CleaningServices,
                                                    checked = autoKillBackgroundApps,
                                                    accentColor = EmeraldSuccess,
                                                    onCheckedChange = { next ->
                                                        onToggleAutoKillBackgroundApps(next)
                                                        if (next && adbReady) {
                                                            scope.launch {
                                                                TvResourceOptimizer.killUnusedAppsViaAdb(context, activeForegroundPackage = null, trimCaches = false)
                                                            }
                                                        } else if (next) {
                                                            Toast.makeText(context, "Connect ADB Tools first", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_auto_kill_bg_apps")
                                                )
                                                var ramFocused by remember { mutableStateOf(false) }
                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = if (ramFocused) Color.White else Color(0xFF121726),
                                                    border = BorderStroke(
                                                        width = if (ramFocused) 2.dp else 1.dp,
                                                        color = if (ramFocused) Color.White else Color.White.copy(alpha = 0.07f)
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(62.dp)
                                                        .onFocusChanged { ramFocused = it.isFocused }
                                                        .clickable {
                                                            if (!isFreeingRam) {
                                                                isFreeingRam = true
                                                                scope.launch {
                                                                    val report = TvResourceOptimizer.killUnusedAppsViaAdb(
                                                                        context = context,
                                                                        activeForegroundPackage = null,
                                                                        trimCaches = true
                                                                    )
                                                                    isFreeingRam = false
                                                                    val msg = if (!report.adbConnected) {
                                                                        "Connect ADB Tools first"
                                                                    } else {
                                                                        val stockTxt = if (report.stockLauncherKilled) " + stock launcher" else ""
                                                                        "Stopped ${report.killedPackageCount} apps$stockTxt • ${report.availableRamMb} MB free"
                                                                    }
                                                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                                                }
                                                            }
                                                        }
                                                        .testTag("action_free_tv_ram_now")
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(horizontal = 16.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Memory,
                                                                contentDescription = null,
                                                                tint = if (ramFocused) Color(0xFF080B13) else EmeraldSuccess,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                            Text(
                                                                text = if (isFreeingRam) "Stopping Apps..." else "Kill Unused Apps (ADB)",
                                                                color = if (ramFocused) Color(0xFF080B13) else Color.White,
                                                                fontFamily = BodyFontFamily,
                                                                fontWeight = FontWeight.SemiBold,
                                                                fontSize = 14.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        Icon(
                                                            imageVector = Icons.Default.ChevronRight,
                                                            contentDescription = null,
                                                            tint = if (ramFocused) Color(0xFF080B13) else Color(0xFF64748B),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                ExpressiveToggleTile(
                                                    title = "ADB Tools in Apps",
                                                    badge = "",
                                                    icon = Icons.Default.Terminal,
                                                    checked = adbAppEnabled,
                                                    accentColor = EmeraldSuccess,
                                                    onCheckedChange = onToggleAdbAppEnabled,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_adb_app_enabled")
                                                )
                                                ExpressiveToggleTile(
                                                    title = "Help App in Apps",
                                                    badge = "",
                                                    icon = Icons.Default.HelpOutline,
                                                    checked = helpAppEnabled,
                                                    accentColor = EmeraldSuccess,
                                                    onCheckedChange = onToggleHelpAppEnabled,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_help_app_enabled")
                                                )
                                            }
                                        }

                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                ExpressiveToggleTile(
                                                    title = "Update Reminders",
                                                    badge = "",
                                                    icon = Icons.Default.NotificationsActive,
                                                    checked = updateRemindersEnabled,
                                                    accentColor = AmberAccent,
                                                    onCheckedChange = onToggleUpdateReminders,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_tv_update_reminders")
                                                )
                                                ExpressiveToggleTile(
                                                    title = "Keyboard IME Bridge",
                                                    badge = "",
                                                    icon = Icons.Default.Keyboard,
                                                    checked = imeControllerBridgeEnabled,
                                                    accentColor = CyanPrimary,
                                                    onCheckedChange = { next ->
                                                        imeControllerBridgeEnabled = next
                                                        RnaKeyLinksRegistry.setControllerOverKeyboardImeEnabled(context, next)
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("tv_settings_ime_controller_bridge_row")
                                                )
                                            }
                                        }

                                        // Clean Network Speed Test Row
                                        item {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = Color(0xFF121726),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Text(
                                                            text = when {
                                                                isTestingNetwork -> "Testing connection..."
                                                                downloadMbps != null -> String.format(
                                                                    Locale.US,
                                                                    "%.1f Mbps  •  %d ms",
                                                                    downloadMbps,
                                                                    latencyMs ?: 0L
                                                                )
                                                                else -> "Network Speed"
                                                            },
                                                            color = Color.White,
                                                            fontFamily = BodyFontFamily,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 14.5.sp
                                                        )
                                                        Text(
                                                            text = "IP: $localIpAddress",
                                                            color = Color(0xFF64748B),
                                                            fontFamily = MonoFontFamily,
                                                            fontSize = 11.5.sp,
                                                            modifier = Modifier.testTag("control_panel_local_ip_row")
                                                        )
                                                    }

                                                    var speedFocused by remember { mutableStateOf(false) }
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = if (speedFocused) Color.White else CyanPrimary.copy(alpha = 0.16f),
                                                        border = BorderStroke(
                                                            1.dp,
                                                            if (speedFocused) Color.White else CyanPrimary.copy(alpha = 0.5f)
                                                        ),
                                                        modifier = Modifier
                                                            .height(40.dp)
                                                            .onFocusChanged { speedFocused = it.isFocused }
                                                            .clickable { runRealSpeedTest() }
                                                            .testTag("control_panel_run_speed_test_btn")
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.padding(horizontal = 16.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = if (isTestingNetwork) "Testing..." else "Speed Test",
                                                                color = if (speedFocused) Color(0xFF080B13) else CyanPrimary,
                                                                fontFamily = BodyFontFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 12.5.sp
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        item {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "AI",
                                                color = Color(0xFF64748B),
                                                fontFamily = MonoFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.sp
                                            )
                                        }

                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                ExpressiveToggleTile(
                                                    title = "RNA. AI App",
                                                    badge = "",
                                                    icon = Icons.Default.AutoAwesome,
                                                    checked = rnaAiAppEnabled,
                                                    accentColor = CyanPrimary,
                                                    onCheckedChange = onToggleRnaAiAppEnabled,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_rna_ai_app")
                                                )
                                                ExpressiveToggleTile(
                                                    title = "AI Voice Readout",
                                                    badge = "",
                                                    icon = Icons.Default.RecordVoiceOver,
                                                    checked = aiTtsEnabled,
                                                    accentColor = VioletSecondary,
                                                    onCheckedChange = onToggleAiTts,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("toggle_ai_tts")
                                                )
                                            }
                                        }

                                        item {
                                            ExpressiveToggleTile(
                                                title = "Use RNA AI instead of Google Assistant",
                                                badge = "",
                                                icon = Icons.Default.Mic,
                                                checked = replaceGoogleAssistantEnabled,
                                                accentColor = AmberAccent,
                                                onCheckedChange = { nextState ->
                                                    onToggleReplaceGoogleAssistant(nextState)
                                                    if (nextState && !RnaHomeInterceptorService.isAccessibilityServiceEnabled(context)) {
                                                        Toast.makeText(
                                                            context,
                                                            "Enable RNA. TV Accessibility Service so Google Assistant can be replaced over any app",
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("toggle_replace_google_assistant")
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
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(bottom = 16.dp)
                                    ) {
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "ADB Tools",
                                                badge = "",
                                                icon = Icons.Default.Terminal,
                                                accentColor = EmeraldSuccess,
                                                onClick = onOpenAdbTools,
                                                modifier = Modifier.testTag("btn_open_adb_tools_from_hub")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "Backup & Restore",
                                                badge = "",
                                                icon = Icons.Default.Backup,
                                                accentColor = CyanPrimary,
                                                onClick = onOpenBackupRestore,
                                                modifier = Modifier.testTag("btn_open_backup_restore_from_hub")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "Screen Time",
                                                badge = "",
                                                icon = Icons.Default.BarChart,
                                                accentColor = VioletSecondary,
                                                onClick = onOpenScreenTime,
                                                modifier = Modifier.testTag("btn_open_screen_time_from_hub")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "Slideshow",
                                                badge = "",
                                                icon = Icons.Default.PhotoLibrary,
                                                accentColor = AmberAccent,
                                                onClick = onOpenSlideshowManager,
                                                modifier = Modifier.testTag("btn_open_slideshow_from_hub")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "Resolution & DPI",
                                                badge = "",
                                                icon = Icons.Default.DisplaySettings,
                                                accentColor = CyanPrimary,
                                                onClick = onOpenCustomDisplay,
                                                modifier = Modifier.testTag("btn_open_custom_display_from_hub")
                                            )
                                        }
                                        if (isParentProfile) {
                                            item {
                                                ExpressiveFunctionCard(
                                                    title = "Parents",
                                                    badge = "",
                                                    icon = Icons.Default.Shield,
                                                    accentColor = EmeraldSuccess,
                                                    onClick = onOpenParentsApp,
                                                    modifier = Modifier.testTag("btn_open_parents_from_hub")
                                                )
                                            }
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "Triggers & Macros",
                                                badge = "",
                                                icon = Icons.Default.FlashOn,
                                                accentColor = AmberAccent,
                                                onClick = onOpenTriggersAndMacros,
                                                modifier = Modifier.testTag("btn_open_triggers_macros_from_hub")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = if (com.frostysys.BuildConfig.IS_FDROID) "Updates" else "Updates & Apps",
                                                badge = "",
                                                icon = Icons.Default.SystemUpdateAlt,
                                                accentColor = EmeraldSuccess,
                                                onClick = onOpenUpdatesDrawer,
                                                modifier = Modifier.testTag("power_hub_updates_button")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "Button Remapper",
                                                badge = "",
                                                icon = Icons.Default.SettingsRemote,
                                                accentColor = CyanPrimary,
                                                onClick = onOpenKeyRemapper,
                                                modifier = Modifier.testTag("btn_open_remapper_from_hub")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "Key Link Editor",
                                                badge = "",
                                                icon = Icons.Default.SportsEsports,
                                                accentColor = VioletSecondary,
                                                onClick = onOpenKeyLinksEditor,
                                                modifier = Modifier.testTag("btn_open_key_links_from_hub")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "RNA TV Keyboard",
                                                badge = "",
                                                icon = Icons.Default.Keyboard,
                                                accentColor = AmberAccent,
                                                onClick = {
                                                    com.frostysys.RnaTvKeyboardBridge.openStandaloneSettings(context)
                                                },
                                                modifier = Modifier.testTag("btn_select_rna_ime")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "Wallpapers",
                                                badge = "",
                                                icon = Icons.Default.Wallpaper,
                                                accentColor = CyanPrimary,
                                                onClick = onOpenWallpapers,
                                                modifier = Modifier.testTag("power_hub_wallpapers_button")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "Ambient Mode",
                                                badge = "",
                                                icon = Icons.Default.Tv,
                                                accentColor = VioletSecondary,
                                                onClick = onLaunchAmbientMode,
                                                modifier = Modifier.testTag("power_hub_ambient_button")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "Devices & Remote",
                                                badge = "",
                                                icon = Icons.Default.Devices,
                                                accentColor = EmeraldSuccess,
                                                onClick = onOpenDevices,
                                                modifier = Modifier.testTag("power_hub_devices_button")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "RNA Voice AI",
                                                badge = "",
                                                icon = Icons.Default.GraphicEq,
                                                accentColor = AmberAccent,
                                                onClick = onOpenVoiceAssistant,
                                                modifier = Modifier.testTag("btn_open_voice_ai_from_hub")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "RNA AI Settings",
                                                badge = "",
                                                icon = Icons.Default.AutoAwesome,
                                                accentColor = CyanPrimary,
                                                onClick = onOpenRnaAiSettings,
                                                modifier = Modifier.testTag("btn_open_rna_ai_settings_from_hub")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "RNA. Studio",
                                                badge = "",
                                                icon = Icons.Default.Edit,
                                                accentColor = VioletSecondary,
                                                onClick = onOpenRnaStudioSettings,
                                                modifier = Modifier.testTag("power_hub_studio_button")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "Android Settings",
                                                badge = "",
                                                icon = Icons.Default.Settings,
                                                accentColor = Color(0xFF94A3B8),
                                                onClick = { launchNormalAndroidSettings(context) },
                                                modifier = Modifier.testTag("power_hub_android_settings_button")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "Setup Wizard",
                                                badge = "",
                                                icon = Icons.Default.RestartAlt,
                                                accentColor = EmeraldSuccess,
                                                onClick = onOpenSetupWizard,
                                                modifier = Modifier.testTag("power_hub_setup_wizard_button")
                                            )
                                        }
                                        item {
                                            ExpressiveFunctionCard(
                                                title = "Clear Recent Apps",
                                                badge = "",
                                                icon = Icons.Default.DeleteSweep,
                                                accentColor = CoralAccent,
                                                onClick = onClearRecentApps,
                                                modifier = Modifier.testTag("btn_clear_recent_apps")
                                            )
                                        }
                                    }
                                }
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
private fun ExpressiveToggleTile(
    title: String,
    badge: String,
    icon: ImageVector,
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatPerf(
        targetValue = if (focused && !TvPerformanceMode.animationsDisabled) 1.015f else 1f,
        label = "expressive_toggle_scale"
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (focused) Color.White else Color(0xFF1E2130),
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = when {
                focused -> Color.White
                checked -> accentColor.copy(alpha = 0.35f)
                else -> Color(0x28FFFFFF)
            }
        ),
        modifier = modifier
            .height(64.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { focused = it.isFocused }
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = when {
                        focused -> Color(0xFF12131A).copy(alpha = 0.10f)
                        checked -> accentColor.copy(alpha = 0.18f)
                        else -> Color(0xFF282C3E)
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = when {
                                focused -> Color(0xFF12131A)
                                checked -> accentColor
                                else -> Color(0xFF9EA4BA)
                            },
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    color = if (focused) Color(0xFF12131A) else Color.White,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (badge.isNotBlank()) {
                    Text(
                        text = badge,
                        color = if (focused) Color(0xFF334155) else accentColor,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
                Switch(
                    checked = checked,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = if (focused) Color(0xFF12131A) else accentColor,
                        uncheckedThumbColor = Color(0xFF9EA4BA),
                        uncheckedTrackColor = if (focused) Color(0xFFE2E8F0) else Color(0xFF2A2E40),
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }
        }
    }
}

@Composable
private fun ExpressiveFunctionCard(
    title: String,
    badge: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatPerf(
        targetValue = if (focused && !TvPerformanceMode.animationsDisabled) 1.025f else 1f,
        label = "expressive_fn_scale"
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (focused) Color.White else Color(0xFF1E2130),
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = if (focused) Color.White else Color(0x28FFFFFF)
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (focused) Color(0xFF12131A).copy(alpha = 0.10f) else accentColor.copy(alpha = 0.18f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (focused) Color(0xFF12131A) else accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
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
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = if (focused) Color(0xFF12131A) else Color(0xFF7B829C),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

internal fun getDeviceLocalIpAddress(): String {
    return try {
        val interfaces = NetworkInterface.getNetworkInterfaces()
        while (interfaces.hasMoreElements()) {
            val intf = interfaces.nextElement()
            val addrs = intf.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (!addr.isLoopbackAddress && addr is Inet4Address) {
                    return addr.hostAddress ?: "192.168.1.100"
                }
            }
        }
        "Connected"
    } catch (_: Exception) {
        "Connected"
    }
}

@Composable
private fun AmbientScreensaverOverlay(
    activeWallpaperUri: String,
    wallpaperModeType: String = "STATIC",
    activeLiveWallpaperUri: String = "",
    liveWallpaperResolution: LiveWallpaperResolution = LiveWallpaperResolution.RES_720P,
    performanceMode: Boolean = false,
    currentTime: String,
    currentDate: String,
    onExit: () -> Unit
) {
    val chosenWallpaper = remember(activeWallpaperUri) {
        activeWallpaperUri.ifBlank { PRESET_WALLPAPER_ASSET_URIS.first() }
    }
    val openedAtMs = remember { android.os.SystemClock.elapsedRealtime() }
    val ambientFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(60L)
        ambientFocusRequester.safeRequestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(ambientFocusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                val elapsed = android.os.SystemClock.elapsedRealtime() - openedAtMs
                if (elapsed < 450L) {
                    true
                } else if (ev.type == KeyEventType.KeyDown) {
                    onExit()
                    true
                } else {
                    true
                }
            }
            .clickable {
                if (android.os.SystemClock.elapsedRealtime() - openedAtMs >= 450L) {
                    onExit()
                }
            }
    ) {
        if (wallpaperModeType == "LIVE" && activeLiveWallpaperUri.isNotBlank()) {
            TvLiveWallpaperBackground(
                videoUri = activeLiveWallpaperUri,
                shouldPlay = true,
                preferredResolution = liveWallpaperResolution,
                performanceMode = performanceMode,
                onAutoResolutionStepDown = {},
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = chosenWallpaper,
                contentDescription = "Ambient Backdrop",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x28000000), Color(0xCC0A0B10))
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(56.dp)
        ) {
            Text(
                text = currentTime.ifBlank { "9:02" },
                color = Color.White,
                fontSize = 76.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-1.5).sp
            )
            Text(
                text = "$currentDate  •  RNA. TV Ambient Mode",
                color = Color(0xFFD6D5E2),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Current Active Wallpaper  •  Press any button or tap anywhere to resume RNA. TV",
                color = Color(0xFF90909E),
                fontSize = 12.sp
            )
        }
    }
}

private fun launchTvHardwareInput(context: Context, chosenInput: String) {
    TvInputSourceManager.launchTvHardwareInput(
        context = context,
        chosenInput = chosenInput,
        recordAsLast = true,
        showFallbackToast = true
    )
}

@Composable
private fun RnaTvInputSelectorDialog(
    selectedInput: String,
    onSelectInput: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val inputOptions = remember {
        listOf(
            "HDMI 1" to Icons.Default.Tv,
            "HDMI 2" to Icons.Default.Tv,
            "HDMI 3" to Icons.Default.Tv,
            "AV" to Icons.Default.Settings,
            "TV" to Icons.Default.Tv
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1C26)),
            border = BorderStroke(1.5.dp, Color(0x38FFFFFF)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("rna_input_selector_dialog")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TV Inputs",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF282B3A),
                        border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = selectedInput,
                            color = CyanPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                inputOptions.forEach { (inputName, icon) ->
                    var isFocused by remember { mutableStateOf(false) }
                    val isSelected = selectedInput == inputName
                    val scale by animateFloatPerf(
                        targetValue = if (isFocused && !TvPerformanceMode.animationsDisabled) 1.03f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "InputOptionScale"
                    )

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = when {
                            isFocused -> Color(0xFFE8EAED)
                            isSelected -> Color(0xFF293048)
                            else -> Color(0xFF222532)
                        },
                        border = BorderStroke(
                            width = if (isFocused) 2.5.dp else 1.dp,
                            color = when {
                                isFocused -> CyanPrimary
                                isSelected -> CyanPrimary.copy(alpha = 0.7f)
                                else -> Color(0x26FFFFFF)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(scale)
                            .onFocusChanged { isFocused = it.isFocused }
                            .clickable { onSelectInput(inputName) }
                            .focusable()
                            .testTag("input_option_${inputName.lowercase().replace(" ", "_")}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isFocused) Color(0xFF1A1C26) else Color(0xFF2E3244),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = inputName,
                                            tint = if (isFocused) CyanPrimary else Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = inputName,
                                    color = if (isFocused) Color(0xFF111318) else Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (isSelected) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isFocused) Color(0xFF111318) else CyanPrimary.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "ACTIVE",
                                        color = CyanPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("input_selector_close_btn")
                    ) {
                        Text("Close", color = Color(0xFFD6D5E2))
                    }
                }
            }
        }
    }
}

@Composable
private fun AppContextMenuDialog(
    app: UnifiedLauncherApp,
    onDismiss: () -> Unit,
    onStartMoveMode: () -> Unit,
    onToggleFavorite: () -> Unit,
    onViewAppDetails: () -> Unit,
    onExportApp: () -> Unit,
    onUninstallApp: () -> Unit,
    onDisableHelpApp: (() -> Unit)? = null,
    onCustomizeApp: () -> Unit
) {
    var ignoredFirstOk by remember { mutableStateOf(false) }
    val firstActionFocusRequester = remember { FocusRequester() }
    val menuScrollState = rememberScrollState()

    fun guardFirstOk(action: () -> Unit) {
        if (!ignoredFirstOk) {
            ignoredFirstOk = true
            return
        }
        action()
    }

    LaunchedEffect(Unit) {
        delay(60L)
        runCatching { firstActionFocusRequester.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1C26)),
            border = BorderStroke(1.5.dp, Color(0x38FFFFFF)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .onPreviewKeyEvent { event ->
                    val native = event.nativeKeyEvent
                    val isOkKey = native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                        native.keyCode == KeyEvent.KEYCODE_ENTER ||
                        native.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                        native.keyCode == KeyEvent.KEYCODE_BUTTON_A
                    if (isOkKey && !ignoredFirstOk) {
                        if (native.action == KeyEvent.ACTION_UP) {
                            ignoredFirstOk = true
                        }
                        true
                    } else {
                        false
                    }
                }
                .testTag("app_context_menu_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(bottom = 2.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF252836),
                        border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        AppAvatarContent(app = app)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.title,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (app.isRnaWebApp) "RNA. Web Container" else app.packageName,
                            color = Color(0xFF9E9FAE),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(menuScrollState),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.focusRequester(firstActionFocusRequester)) {
                        ContextMenuActionRow(
                            title = "Move",
                            subtitle = "Slide app across the dock with D-Pad",
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            accentColor = Color(0xFFFFD54F),
                            testTag = "context_action_move",
                            onClick = { guardFirstOk(onStartMoveMode) }
                        )
                    }

                    ContextMenuActionRow(
                        title = if (app.isFavorite) "Remove from Favorites" else "Add to Favorites",
                        subtitle = if (app.isFavorite) "Unpin from Home screen" else "Pin to Home screen",
                        icon = if (app.isFavorite) Icons.Default.Check else Icons.Default.Add,
                        accentColor = CyanPrimary,
                        testTag = "context_action_favorite",
                        onClick = { guardFirstOk(onToggleFavorite) }
                    )

                    ContextMenuActionRow(
                        title = "View App Details",
                        subtitle = "Package info & permissions",
                        icon = Icons.Default.Info,
                        accentColor = Color(0xFF80DEEA),
                        testTag = "context_action_details",
                        onClick = { guardFirstOk(onViewAppDetails) }
                    )

                    if (app.isRnaWebApp) {
                        ContextMenuActionRow(
                            title = "Export .rna Package",
                            subtitle = "Save .rna bundle to Downloads",
                            icon = Icons.Default.IosShare,
                            accentColor = EmeraldSuccess,
                            testTag = "context_action_export",
                            onClick = { guardFirstOk(onExportApp) }
                        )
                    }

                    if (app.packageName == RNA_HELP_PACKAGE_NAME && onDisableHelpApp != null) {
                        ContextMenuActionRow(
                            title = "Disable Help App",
                            subtitle = "Hide from launcher (re-enable in Control Panel)",
                            icon = Icons.Default.VisibilityOff,
                            accentColor = Color(0xFFFF8A80),
                            testTag = "context_action_disable_help",
                            onClick = { guardFirstOk(onDisableHelpApp) }
                        )
                    } else if (app.packageName != RNA_BROWSER_APP_PACKAGE_NAME &&
                        app.packageName != RNA_HELP_PACKAGE_NAME &&
                        app.packageName != RNA_ADB_PACKAGE_NAME
                    ) {
                        ContextMenuActionRow(
                            title = "Uninstall",
                            subtitle = if (app.isRnaWebApp) "Remove container" else "Uninstall Android package",
                            icon = Icons.Default.Close,
                            accentColor = Color(0xFFFF8A80),
                            testTag = "context_action_uninstall",
                            onClick = { guardFirstOk(onUninstallApp) }
                        )
                    }

                    ContextMenuActionRow(
                        title = "Customize Logo & Name",
                        subtitle = "Change icon artwork or custom label",
                        icon = Icons.Default.Edit,
                        accentColor = VioletSecondary,
                        testTag = "context_action_customize",
                        onClick = { guardFirstOk(onCustomizeApp) }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("context_menu_cancel_button")
                    ) {
                        Text("Close", color = Color(0xFFD6D5E2))
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextMenuActionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatPerf(
        targetValue = if (isFocused && !TvPerformanceMode.animationsDisabled) 1.03f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ContextMenuActionScale"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isFocused) Color(0xFFE8EAED) else Color(0xFF232634),
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = if (isFocused) accentColor else Color(0x24FFFFFF)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable { onClick() }
            .focusable()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isFocused) Color(0xFF1A1C26) else accentColor.copy(alpha = 0.16f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (isFocused) Color(0xFF111318) else Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = if (isFocused) Color(0xFF454754) else Color(0xFF9E9FAE),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AppDetailsDialog(
    app: UnifiedLauncherApp,
    onDismiss: () -> Unit,
    onLaunchApp: () -> Unit,
    onExportApp: () -> Unit = {},
    onUninstallApp: () -> Unit,
    onOpenSystemAppInfo: () -> Unit
) {
    val context = LocalContext.current
    val versionInfo = remember(app) {
        if (app.isRnaWebApp) {
            val srcType = app.rnaApp?.sourceType ?: "WEB"
            val tvMode = if (app.rnaApp?.isTvEnabled == true) "D-Pad + Virtual Mouse Enabled" else "Standard Controls"
            "RNA. Container ($srcType) • $tvMode"
        } else {
            runCatching {
                val pInfo = context.packageManager.getPackageInfo(app.packageName, 0)
                "Version ${pInfo.versionName ?: "1.0"}"
            }.getOrDefault("Native Android Package")
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1C26)),
            border = BorderStroke(1.5.dp, Color(0x38FFFFFF)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_details_dialog")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF252836),
                        border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                        modifier = Modifier.size(60.dp)
                    ) {
                        AppAvatarContent(app = app)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.title,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = versionInfo,
                            color = CyanPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF232634),
                    border = BorderStroke(1.dp, Color(0x22FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Package / Identifier: ${app.packageName}",
                            color = Color(0xFFE4E1E9),
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Application Type: ${if (app.isRnaWebApp) "RNA. Hybrid Web Application" else "Installed Android TV / System App"}",
                            color = Color(0xFFB5B6C6),
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Home Screen Status: ${if (app.isFavorite) "Pinned to Favorites" else "In All Apps Drawer"}",
                            color = Color(0xFFB5B6C6),
                            fontSize = 12.sp
                        )
                        if (app.isRnaWebApp && app.rnaApp != null) {
                            Text(
                                text = "Source: ${app.rnaApp.sourceUriOrContent.take(80)}",
                                color = Color(0xFF9E9FAE),
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onLaunchApp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanPrimary,
                            contentColor = Color(0xFF111318)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("details_open_app_button")
                    ) {
                        Text("Open App", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onUninstallApp,
                        border = BorderStroke(1.dp, Color(0xFFFF8A80)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("details_uninstall_button")
                    ) {
                        Text("Uninstall", color = Color(0xFFFF8A80), fontWeight = FontWeight.Bold)
                    }
                }

                if (app.isRnaWebApp) {
                    OutlinedButton(
                        onClick = onExportApp,
                        border = BorderStroke(1.dp, EmeraldSuccess),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("details_export_button")
                    ) {
                        Icon(imageVector = Icons.Default.IosShare, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export .rna Package to Downloads", color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                    }
                }

                if (!app.isRnaWebApp) {
                    OutlinedButton(
                        onClick = onOpenSystemAppInfo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("details_system_info_button")
                    ) {
                        Text("Open Android System App Settings", color = Color(0xFFD6D5E2), fontSize = 12.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Close", color = Color(0xFFD6D5E2))
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomizeAndRearrangeAppDialog(
    app: UnifiedLauncherApp,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onDismiss: () -> Unit,
    onMoveDirection: (Int) -> Unit,
    onSaveCustomNameAndLogo: (String, String?, Boolean) -> Unit,
    onRevertToOriginalLogo: () -> Unit = {},
    onOpenInRnaStudio: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val customNameFieldFocus = remember { FocusRequester() }
    var customName by remember(app) { mutableStateOf(app.title) }
    var customLogo by remember(app) { mutableStateOf(app.customLogoUri) }
    var isFav by remember(app) { mutableStateOf(app.isFavorite) }
    var showNameKeyboard by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { customLogo = it.toString() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableSystemKeyboardInDialog()
        val dialogView = LocalView.current
        val dialogKeyboardController = LocalSoftwareKeyboardController.current

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E202B)),
                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .heightIn(max = 560.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Customize & Rearrange App",
                        color = Color(0xFFF2F3FA),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // D-Pad Focusable Custom App Name Row + Keyboard Trigger
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            singleLine = true,
                            label = { Text("Custom App Name") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyanPrimary,
                                unfocusedBorderColor = Color(0xFF454652),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedContainerColor = Color(0xFF2B3044),
                                unfocusedContainerColor = Color(0xFF141620)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(customNameFieldFocus)
                                .tvKeyboardFieldTrigger(
                                    context = context,
                                    view = dialogView,
                                    focusRequester = customNameFieldFocus,
                                    keyboardController = dialogKeyboardController,
                                    onOpenRnaKeyboard = { showNameKeyboard = true }
                                )
                                .testTag("custom_app_name_dpad_button")
                        )

                        OutlinedButton(
                            onClick = {
                                customLogo = null
                                onRevertToOriginalLogo()
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AmberAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("revert_original_app_logo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = null,
                                tint = AmberAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Revert to Original Logo",
                                color = AmberAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        com.frostysys.ui.wizard.RnaLogoSelectorCard(
                            headerTitle = "Custom App Logo",
                            headerSubtitle = "Preset Vectors, Monogram, Favicon, or Custom Photo",
                            currentLogoUri = customLogo,
                            websiteUrlForFavicon = app.rnaApp?.takeIf { it.sourceType == "URL" }?.sourceUriOrContent,
                            defaultTitleForAlphabet = customName.take(2).uppercase(),
                            onSelectLogoUri = { customLogo = it },
                            onPickFromGallery = {
                                logoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onMoveDirection(-1) },
                                enabled = canMoveLeft,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = Color.White)
                                Text("Move Earlier", color = Color.White, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onMoveDirection(1) },
                                enabled = canMoveRight,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Move Later", color = Color.White, fontSize = 12.sp)
                                Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White)
                            }
                        }

                        var favFocused by remember { mutableStateOf(false) }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (favFocused) Color(0xFF2B3044) else Color(0xFF141620),
                            border = BorderStroke(1.dp, if (favFocused) CyanPrimary else Color(0x28FFFFFF)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { favFocused = it.isFocused }
                                .clickable { isFav = !isFav }
                                .focusable()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Show on Home 'Favorites' Dock", color = Color(0xFFE4E1E9), fontSize = 13.sp)
                                Checkbox(
                                    checked = isFav,
                                    onCheckedChange = null,
                                    colors = CheckboxDefaults.colors(checkedColor = CyanPrimary)
                                )
                            }
                        }

                        if (app.isRnaWebApp) {
                            OutlinedButton(
                                onClick = onOpenInRnaStudio,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Edit Container in RNA. Studio", color = VioletSecondary, fontSize = 12.sp)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("customize_app_cancel_button")
                        ) {
                            Text("Cancel", color = Color(0xFFC6C5D0))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { onSaveCustomNameAndLogo(customName.ifBlank { app.title }, customLogo, isFav) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanPrimary,
                                contentColor = Color(0xFF1B2654)
                            ),
                            modifier = Modifier.testTag("customize_app_save_button")
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (showNameKeyboard && isRnaKeyboardDefaultIme(context)) {
                RnaTvKeyboardOverlay(
                    visible = true,
                    currentText = customName,
                    onTextChange = { customName = it },
                    onCommitText = { customName += it },
                    onBackspace = {
                        if (customName.isNotEmpty()) customName = customName.dropLast(1)
                    },
                    onSubmit = { showNameKeyboard = false },
                    onDismiss = { showNameKeyboard = false }
                )
            }
        }
    }
}

@Composable
private fun AddExistingAppsToHomeDialog(
    allApps: List<UnifiedLauncherApp>,
    onToggleFavorite: (UnifiedLauncherApp, Boolean) -> Unit,
    onCreateNewRnaApp: () -> Unit,
    onOpenRnaStudio: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E202B)),
            border = BorderStroke(1.dp, Color(0x33FFFFFF)),
            modifier = Modifier
                .fillMaxWidth()
                .height(500.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Manage Home Favorites",
                    color = Color(0xFFF2F3FA),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Select which installed apps or RNA. web apps appear on your Home screen.",
                    color = Color(0xFF90909E),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCreateNewRnaApp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanPrimary,
                            contentColor = Color(0xFF1B2654)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+ Create RNA. App", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenRnaStudio,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Open RNA. Studio", color = Color(0xFFE4E1E9), fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(allApps, key = { it.uniqueKey }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (app.isFavorite) Color(0xFF2A2E42) else Color(0xFF252734))
                                .clickable { onToggleFavorite(app, !app.isFavorite) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF1E202B),
                                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    AppAvatarContent(app = app)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = app.title,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (app.isRnaWebApp) "RNA. Web App • ${app.packageName}" else app.packageName,
                                        color = Color(0xFF90909E),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Checkbox(
                                checked = app.isFavorite,
                                onCheckedChange = { onToggleFavorite(app, it) },
                                colors = CheckboxDefaults.colors(checkedColor = CyanPrimary)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanPrimary,
                        contentColor = Color(0xFF1B2654)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TvWhoIsWatchingBootOverlay(
    profiles: List<TvUserProfile>,
    activeProfile: TvUserProfile,
    onSelectProfile: (TvUserProfile) -> Unit,
    onAddProfile: () -> Unit
) {
    val firstProfileFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80L)
        firstProfileFocus.safeRequestFocus()
    }

    Dialog(
        onDismissRequest = { onSelectProfile(activeProfile) },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF151B2E), Color(0xFF070910))
                    )
                )
                .testTag("tv_who_is_watching_boot_overlay")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(36.dp)
            ) {
                Text(
                    text = "Who is watching?",
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(36.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    contentPadding = PaddingValues(horizontal = 32.dp)
                ) {
                    itemsIndexed(profiles, key = { _, p -> p.id }) { index, prof ->
                        var isFocused by remember { mutableStateOf(false) }
                        val scale by animateFloatPerf(
                            targetValue = if (isFocused && !TvPerformanceMode.animationsDisabled) 1.12f else 1.0f,
                            label = "BootProfileScale"
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .then(if (index == 0) Modifier.focusRequester(firstProfileFocus) else Modifier)
                                .scale(scale)
                                .onFocusChanged { isFocused = it.isFocused }
                                .clickable { onSelectProfile(prof) }
                                .testTag("boot_profile_${prof.id}")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF1E2235),
                                border = BorderStroke(
                                    width = if (isFocused) 4.dp else 2.dp,
                                    color = if (isFocused) Color.White else Color(0x44FFFFFF)
                                ),
                                shadowElevation = if (isFocused) 20.dp else 6.dp,
                                modifier = Modifier.size(112.dp)
                            ) {
                                TvProfileAvatarImage(
                                    avatarUri = prof.avatarUri,
                                    contentDescription = prof.name,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = prof.name,
                                color = if (isFocused) Color.White else Color(0xFFC6C7D4),
                                fontSize = 18.sp,
                                fontWeight = if (isFocused) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }

                    item {
                        var addFocused by remember { mutableStateOf(false) }
                        val scale by animateFloatPerf(
                            targetValue = if (addFocused && !TvPerformanceMode.animationsDisabled) 1.12f else 1.0f,
                            label = "BootAddProfileScale"
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .scale(scale)
                                .onFocusChanged { addFocused = it.isFocused }
                                .clickable { onAddProfile() }
                                .testTag("boot_add_profile_btn")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF1E2235),
                                border = BorderStroke(
                                    width = if (addFocused) 4.dp else 2.dp,
                                    color = if (addFocused) CyanPrimary else Color(0x44FFFFFF)
                                ),
                                modifier = Modifier.size(112.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add Profile",
                                        tint = if (addFocused) CyanPrimary else Color.White,
                                        modifier = Modifier.size(42.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Add Profile",
                                color = if (addFocused) CyanPrimary else Color(0xFFC6C7D4),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

