package com.shadowstudiolabs.valentinecountdown.ui.screen

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.shadowstudiolabs.valentinecountdown.AppContainer
import com.shadowstudiolabs.valentinecountdown.ads.RewardedAdStatus
import com.shadowstudiolabs.valentinecountdown.domain.Wallpaper
import com.shadowstudiolabs.valentinecountdown.domain.WallpaperPolicy
import com.shadowstudiolabs.valentinecountdown.domain.WallpaperRepository
import com.shadowstudiolabs.valentinecountdown.ui.components.PremiumActionButton
import com.shadowstudiolabs.valentinecountdown.ui.components.PremiumCrownBadge
import com.shadowstudiolabs.valentinecountdown.ui.components.PremiumLabel
import com.shadowstudiolabs.valentinecountdown.ui.components.rememberLockShakeState
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineColors
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineTypography
import com.shadowstudiolabs.valentinecountdown.ui.viewmodel.AppViewModelFactory
import com.shadowstudiolabs.valentinecountdown.ui.viewmodel.RewardsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun WallpapersScreen(container: AppContainer) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val viewModel: RewardsViewModel = viewModel(
        factory = AppViewModelFactory(container)
    )
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val adStatus by viewModel.adStatus.collectAsStateWithLifecycle()
    val busyTarget by viewModel.busyTarget.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()

    var wallpapers by remember { mutableStateOf(emptyList<Wallpaper>()) }
    var loading by remember { mutableStateOf(true) }
    var selectedWallpaper by remember { mutableStateOf<Wallpaper?>(null) }
    var unlockTarget by remember { mutableStateOf<Wallpaper?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var pendingDownload by remember { mutableStateOf<Wallpaper?>(null) }

    LaunchedEffect(context) {
        wallpapers = withContext(Dispatchers.IO) {
            WallpaperRepository.discover(context.assets)
        }
        loading = false
    }

    LaunchedEffect(wallpapers) {
        if (wallpapers.isNotEmpty()) {
            viewModel.ensureFreeWallpapers(wallpapers)
        }
    }

    LaunchedEffect(notice) {
        val message = notice ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        delay(2_800)
        viewModel.clearNotice()
    }

    val freeIds = remember(wallpapers, settings.freeWallpaperIds) {
        if (settings.freeWallpaperIds.isNotEmpty()) {
            settings.freeWallpaperIds
        } else {
            WallpaperPolicy.selectFreeIds(wallpapers.map { it.id }).toSet()
        }
    }
    fun startDownload(wallpaper: Wallpaper) {
        if (downloading) return
        downloading = true
        scope.launch {
            val success = withContext(Dispatchers.IO) {
                runCatching { exportWallpaperToGallery(context, wallpaper) }.getOrDefault(false)
            }
            downloading = false
            Toast.makeText(
                context,
                if (success) "Wallpaper saved to your gallery" else "Unable to save wallpaper",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val wallpaper = pendingDownload
        if (granted && wallpaper != null) {
            startDownload(wallpaper)
        } else {
            pendingDownload = null
            Toast.makeText(
                context,
                "Gallery permission was not granted",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun download(wallpaper: Wallpaper) {
        if (downloading) return
        pendingDownload = wallpaper
        val needsPermission = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            startDownload(wallpaper)
        }
    }

    fun share(wallpaper: Wallpaper) {
        if (sharing) return
        sharing = true
        scope.launch {
            val uri = withContext(Dispatchers.IO) {
                runCatching { writeShareableWallpaper(context, wallpaper) }.getOrNull()
            }
            sharing = false
            if (uri == null) {
                Toast.makeText(
                    context,
                    "Unable to prepare this wallpaper for sharing",
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = wallpaper.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Spread some love! ❤️ Enjoy this Valentine's wallpaper!"
                )
                putExtra(Intent.EXTRA_SUBJECT, wallpaper.displayName)
                clipData = ClipData.newUri(
                    context.contentResolver,
                    wallpaper.displayName,
                    uri
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching {
                context.startActivity(Intent.createChooser(sendIntent, "Share wallpaper"))
            }.onFailure {
                Toast.makeText(
                    context,
                    "No app is available to share this wallpaper",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Wallpapers",
            style = ValentineTypography.DisplayLarge,
            color = ValentineColors.typePrimary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp, start = 20.dp, end = 20.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = when {
                loading -> "Gathering your wallpapers…"
                wallpapers.isEmpty() -> "No wallpapers available"
                else -> "${wallpapers.size} wallpapers  ·  ${freeIds.size} free  ·  Tap to preview"
            },
            style = ValentineTypography.Subtitle,
            color = ValentineColors.typePrimary.copy(alpha = 0.88f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 5.dp),
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(3.dp)
                    .background(
                        ValentineColors.accent,
                        RoundedCornerShape(2.dp)
                    )
            )
        }

        when {
            loading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = ValentineColors.accent,
                    strokeWidth = 2.dp
                )
            }

            wallpapers.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No wallpapers found",
                        style = ValentineTypography.SectionHeading,
                        color = ValentineColors.typePrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Add JPG, JPEG or WebP images to\nassets/images/wallpapers/ to see them here.",
                        style = ValentineTypography.BodyRegular,
                        color = ValentineColors.typePrimary.copy(alpha = 0.84f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 14.dp,
                    bottom = 12.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(
                    items = wallpapers,
                    key = { it.assetPath }
                ) { wallpaper ->
                    val premium = wallpaper.id !in freeIds
                    val locked = wallpaper.id !in freeIds &&
                        wallpaper.id !in settings.unlockedWallpaperIds
                    WallpaperTile(
                        wallpaper = wallpaper,
                        premium = premium,
                        locked = locked,
                        onOpen = { selectedWallpaper = wallpaper },
                        onLockedClick = {
                            viewModel.clearNotice()
                            unlockTarget = wallpaper
                        }
                    )
                }
            }
        }
    }

    selectedWallpaper?.let { wallpaper ->
        WallpaperDetailViewer(
            wallpaper = wallpaper,
            premium = wallpaper.id !in freeIds,
            downloading = downloading,
            sharing = sharing,
            onBack = { selectedWallpaper = null },
            onDownload = { download(wallpaper) },
            onShare = { share(wallpaper) }
        )
    }

    unlockTarget?.let { wallpaper ->
        val unlocked = settings.isWallpaperUnlocked(wallpaper.id)
        WallpaperUnlockDialog(
            wallpaper = wallpaper,
            unlocked = unlocked,
            busy = busyTarget == wallpaper.id,
            adError = (adStatus as? RewardedAdStatus.Error)?.message,
            notice = notice,
            onUnlock = {
                activity?.let { viewModel.unlockWallpaper(it, wallpaper.id) }
            },
            onView = {
                selectedWallpaper = wallpaper
                unlockTarget = null
            },
            onRetry = {
                activity?.let { viewModel.retryAds(it) }
            },
            onDismiss = {
                unlockTarget = null
                viewModel.clearNotice()
            }
        )
    }
}

@Composable
private fun WallpaperTile(
    wallpaper: Wallpaper,
    premium: Boolean,
    locked: Boolean,
    onOpen: () -> Unit,
    onLockedClick: () -> Unit
) {
    val context = LocalContext.current
    val shake = rememberLockShakeState()
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 16f)
            .clip(shape)
            .background(ValentineColors.SurfaceCard)
            .clickable {
                if (locked) shake.trigger(onLockedClick) else onOpen()
            }
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data("file:///android_asset/${wallpaper.assetPath}")
                .build(),
            contentDescription = wallpaper.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (locked) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.56f))
            )
        }

        if (premium) {
            PremiumCrownBadge(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            )
        }

        if (locked) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Locked wallpaper",
                    tint = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(shake.rotation.value)
                )
                Text(
                    text = if (premium) "PREMIUM" else "LOCKED",
                    color = Color.White,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.0.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Text(
                text = "TAP TO UNLOCK",
                color = ValentineColors.accent,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            )
        } else if (premium) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        1.dp,
                        ValentineColors.accent.copy(alpha = 0.62f),
                        shape
                    )
            )
        }
    }
}

@Composable
private fun WallpaperUnlockDialog(
    wallpaper: Wallpaper,
    unlocked: Boolean,
    busy: Boolean,
    adError: String?,
    notice: String?,
    onUnlock: () -> Unit,
    onView: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ValentineColors.surfaceTint.copy(alpha = 0.95f))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val minimumHeight = maxHeight

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minimumHeight)
                        .padding(start = 24.dp, end = 24.dp, top = 62.dp, bottom = 26.dp)
                ) {
                    PremiumLabel()
                    Text(
                        text = if (unlocked) "Premium Unlocked" else "Premium Wallpaper",
                        style = ValentineTypography.SectionHeading.copy(fontSize = 19.sp),
                        color = ValentineColors.typeSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data("file:///android_asset/${wallpaper.assetPath}")
                            .build(),
                        contentDescription = wallpaper.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .padding(top = 14.dp)
                            .width(152.dp)
                            .aspectRatio(9f / 16f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                ValentineColors.accent.copy(alpha = 0.55f),
                                RoundedCornerShape(16.dp)
                            )
                    )
                    Text(
                        text = wallpaper.displayName,
                        style = ValentineTypography.SectionHeading,
                        color = ValentineColors.typeSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                    Text(
                        text = if (unlocked) {
                            "This wallpaper is now permanently unlocked."
                        } else {
                            "Watch a short rewarded ad to unlock this wallpaper " +
                                "permanently. It stays unlocked across restarts."
                        },
                        style = ValentineTypography.BodyRegular,
                        color = ValentineColors.typeSecondary.copy(alpha = 0.84f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 7.dp)
                    )

                    if (!unlocked) {
                        Text(
                            text = "1 REWARDED AD",
                            style = ValentineTypography.LabelSmall,
                            color = ValentineColors.accent,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                        if (adError != null && !busy) {
                            Text(
                                text = adError,
                                style = ValentineTypography.BodyRegular.copy(fontSize = 12.sp),
                                color = Color(0xFFFFB4B4),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        if (notice != null) {
                            Text(
                                text = notice,
                                style = ValentineTypography.BodyRegular.copy(fontSize = 12.sp),
                                color = ValentineColors.typeSupporting,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        PremiumActionButton(
                            label = "WATCH AD TO UNLOCK",
                            icon = Icons.Filled.PlayArrow,
                            gradient = gradientFor(ValentineColors.accent),
                            contentColor = contentColorFor(ValentineColors.accent),
                            glow = ValentineColors.accent,
                            enabled = !busy,
                            loading = busy,
                            onClick = onUnlock,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                        )
                        if (adError != null && !busy) {
                            Text(
                                text = "TRY AGAIN",
                                style = ValentineTypography.LabelSmall,
                                color = ValentineColors.accent,
                                modifier = Modifier
                                    .padding(top = 10.dp)
                                    .clickable(onClick = onRetry)
                                    .padding(8.dp)
                            )
                        }
                    } else {
                        PremiumActionButton(
                            label = "VIEW WALLPAPER",
                            icon = Icons.Filled.Visibility,
                            gradient = gradientFor(ValentineColors.secondary),
                            contentColor = contentColorFor(ValentineColors.secondary),
                            glow = ValentineColors.secondary,
                            enabled = true,
                            loading = false,
                            onClick = onView,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                        )
                    }

                    Text(
                        text = "NOT NOW",
                        style = ValentineTypography.LabelSmall,
                        color = ValentineColors.typeSupporting,
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .clickable(onClick = onDismiss)
                            .padding(8.dp)
                    )
                }
            }

            // Declared after the full-screen scroll container so it is both
            // drawn above it and first to receive tap events.
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .background(ValentineColors.SurfaceCardSolid, CircleShape)
                    .border(1.dp, ValentineColors.OutlineSoft, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close",
                    tint = ValentineColors.typeSecondary
                )
            }
        }
    }
}

@Composable
private fun WallpaperDetailViewer(
    wallpaper: Wallpaper,
    premium: Boolean,
    downloading: Boolean,
    sharing: Boolean,
    onBack: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ValentineColors.surfaceTint.copy(alpha = 0.94f))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 18.dp, end = 18.dp, top = 66.dp, bottom = 18.dp)
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data("file:///android_asset/${wallpaper.assetPath}")
                        .build(),
                    contentDescription = wallpaper.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                Text(
                    text = wallpaper.displayName,
                    style = ValentineTypography.SectionHeading,
                    color = ValentineColors.typeSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 14.dp)
                )
                if (premium) {
                    PremiumLabel(
                        modifier = Modifier.padding(top = 7.dp)
                    )
                }

                val accent = ValentineColors.accent
                val secondary = ValentineColors.secondary
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                ) {
                    PremiumActionButton(
                        label = "DOWNLOAD",
                        icon = Icons.Default.Download,
                        gradient = gradientFor(accent),
                        contentColor = contentColorFor(accent),
                        glow = accent,
                        enabled = !downloading,
                        loading = downloading,
                        onClick = onDownload,
                        modifier = Modifier.weight(1f)
                    )
                    PremiumActionButton(
                        label = "SHARE",
                        icon = Icons.Default.Share,
                        gradient = gradientFor(secondary),
                        contentColor = contentColorFor(secondary),
                        glow = secondary,
                        enabled = !sharing,
                        loading = sharing,
                        onClick = onShare,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Above the content so the back arrow always receives taps.
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .background(ValentineColors.SurfaceCardSolid, CircleShape)
                    .border(1.dp, ValentineColors.OutlineSoft, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = ValentineColors.typeSecondary
                )
            }
        }
    }
}

private fun gradientFor(color: Color): List<Color> = listOf(
    lerp(color, Color.White, 0.55f),
    lerp(color, Color.White, 0.18f),
    color,
    lerp(color, Color.Black, 0.22f)
)

private fun contentColorFor(color: Color): Color =
    if (color.luminance() > 0.38f) Color(0xFF2A1520) else Color.White

/**
 * Streams the packaged original into MediaStore, preserving the wallpaper's
 * native resolution, format and quality instead of exporting a grid thumbnail.
 */
private fun exportWallpaperToGallery(
    context: Context,
    wallpaper: Wallpaper
): Boolean {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, wallpaper.fileName)
        put(MediaStore.Images.Media.MIME_TYPE, wallpaper.mimeType)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                Environment.DIRECTORY_PICTURES + "/Valentine's Wallpapers"
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        } else {
            val directory = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "Valentine's Wallpapers"
            ).apply { mkdirs() }
            put(
                MediaStore.Images.Media.DATA,
                File(directory, wallpaper.fileName).absolutePath
            )
        }
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: return false
    return try {
        resolver.openOutputStream(uri).use { output ->
            requireNotNull(output) { "Gallery output unavailable" }
            context.assets.open(wallpaper.assetPath).use { input ->
                input.copyTo(output)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resolver.update(
                uri,
                ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                },
                null,
                null
            )
        }
        true
    } catch (error: Throwable) {
        resolver.delete(uri, null, null)
        false
    }
}

/** Copies the original wallpaper into a FileProvider-backed cache file. */
private fun writeShareableWallpaper(
    context: Context,
    wallpaper: Wallpaper
): Uri {
    val directory = File(context.cacheDir, "shared_wallpapers").apply { mkdirs() }
    val file = File(directory, wallpaper.fileName)
    context.assets.open(wallpaper.assetPath).use { input ->
        FileOutputStream(file).use { output ->
            input.copyTo(output)
        }
    }
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
}
