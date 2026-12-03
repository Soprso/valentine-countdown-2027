package com.shadowstudiolabs.valentinecountdown.ui.screen

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.shadowstudiolabs.valentinecountdown.AppContainer
import com.shadowstudiolabs.valentinecountdown.ads.RewardedAdStatus
import com.shadowstudiolabs.valentinecountdown.domain.CardRarity
import com.shadowstudiolabs.valentinecountdown.domain.CardUnlockPolicy
import com.shadowstudiolabs.valentinecountdown.domain.CollectibleCard
import com.shadowstudiolabs.valentinecountdown.domain.CollectibleCardRepository
import com.shadowstudiolabs.valentinecountdown.domain.DailyRewardPolicy
import com.shadowstudiolabs.valentinecountdown.domain.DailyRewardState
import com.shadowstudiolabs.valentinecountdown.ui.components.CollectibleCard
import com.shadowstudiolabs.valentinecountdown.ui.components.PremiumActionButton
import com.shadowstudiolabs.valentinecountdown.ui.components.PremiumCrownBadge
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
import java.time.LocalDate

@Composable
fun CollectionScreen(container: AppContainer) {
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
    val claimingDaily by viewModel.claimingDaily.collectAsStateWithLifecycle()
    val revealedCardId by viewModel.revealedCardId.collectAsStateWithLifecycle()

    var cards by remember { mutableStateOf<List<CollectibleCard>>(emptyList()) }
    var selectedCard by remember { mutableStateOf<CollectibleCard?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var pendingDownload by remember { mutableStateOf<CollectibleCard?>(null) }

    LaunchedEffect(context) {
        cards = withContext(Dispatchers.IO) {
            CollectibleCardRepository.discover(context.assets)
        }
    }

    LaunchedEffect(notice) {
        val message = notice ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        delay(2_800)
        viewModel.clearNotice()
    }

    val today = rememberLocalDate()
    val standardCards = remember(cards) {
        cards.filter { it.rarity == CardRarity.STANDARD }
    }
    val unlockedCount = remember(cards, settings.unlockedCardIds) {
        cards.count { it.id in settings.unlockedCardIds }
    }
    val dailyState = remember(
        standardCards,
        settings.unlockedCardIds,
        settings.lastStandardClaimDate,
        today
    ) {
        DailyRewardPolicy.evaluate(
            standardCardIds = standardCards.map { it.id },
            unlockedCardIds = settings.unlockedCardIds,
            lastClaimDate = settings.lastStandardClaimDate,
            today = today
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val card = pendingDownload
        if (granted && card != null) {
            downloading = true
            scope.launch {
                performDownload(context, card) { success ->
                    downloading = false
                    Toast.makeText(
                        context,
                        if (success) "Artwork saved to your gallery" else "Unable to save artwork",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        } else {
            pendingDownload = null
            Toast.makeText(context, "Gallery permission was not granted", Toast.LENGTH_SHORT).show()
        }
    }

    fun download(card: CollectibleCard) {
        if (downloading) return
        pendingDownload = card
        val needsPermission = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            downloading = true
            scope.launch {
                performDownload(context, card) { success ->
                    downloading = false
                    Toast.makeText(
                        context,
                        if (success) "Card saved to your gallery" else "Unable to save artwork",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    fun share(card: CollectibleCard) {
        if (sharing) return
        sharing = true
        scope.launch {
            val uri = withContext(Dispatchers.IO) {
                runCatching { writeShareableCard(context, card) }.getOrNull()
            }
            sharing = false
            if (uri == null) {
                Toast.makeText(
                    context,
                    "Unable to prepare this card for sharing",
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Spread some love! ❤️ Check out this beautiful Valentine's card!"
                )
                putExtra(Intent.EXTRA_SUBJECT, "A Valentine's card for you")
                clipData = ClipData.newUri(context.contentResolver, "Valentine's card", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching {
                context.startActivity(Intent.createChooser(sendIntent, "Share card"))
            }.onFailure {
                Toast.makeText(
                    context,
                    "No app is available to share this card",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Text(
            text = "My Collection",
            style = ValentineTypography.DisplayLarge,
            color = ValentineColors.typePrimary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp, start = 20.dp, end = 20.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = "$unlockedCount of ${cards.size} collected",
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
            LinearProgressIndicator(
                progress = {
                    if (cards.isEmpty()) 0f else unlockedCount.toFloat() / cards.size
                },
                color = ValentineColors.accent,
                trackColor = ValentineColors.typePrimary.copy(alpha = 0.18f),
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(3.dp)
            )
        }

        if (cards.isEmpty()) {
            EmptyCollection()
        } else {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 14.dp,
                        bottom = 12.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(
                        span = { GridItemSpan(maxLineSpan) },
                        key = "daily_reward"
                    ) {
                        DailyRewardSection(
                            state = dailyState,
                            standardCards = standardCards,
                            unlockedCardIds = settings.unlockedCardIds,
                            claiming = claimingDaily,
                            onClaim = { viewModel.claimDailyStandard(standardCards) }
                        )
                    }

                    items(
                        items = cards,
                        key = { it.assetPath }
                    ) { card ->
                        val unlocked = card.id in settings.unlockedCardIds
                        val required = CardUnlockPolicy.requiredAds(card.rarity)
                        CardTile(
                            card = card,
                            unlocked = unlocked,
                            progress = settings.cardAdProgress(card.id),
                            required = required,
                            onOpen = { selectedCard = card },
                            onLockedClick = {
                                viewModel.clearNotice()
                                selectedCard = card
                            }
                        )
                    }
                }
            }
        }
    }

    selectedCard?.let { card ->
        val unlocked = card.id in settings.unlockedCardIds
        val required = CardUnlockPolicy.requiredAds(card.rarity)
        CardDetailViewer(
            card = card,
            unlocked = unlocked,
            progress = settings.cardAdProgress(card.id),
            required = required,
            busy = busyTarget == card.id,
            adError = (adStatus as? RewardedAdStatus.Error)?.message,
            notice = notice,
            downloading = downloading,
            sharing = sharing,
            onBack = { selectedCard = null },
            onDownload = { download(card) },
            onShare = { share(card) },
            onUnlock = {
                activity?.let { viewModel.unlockCard(it, card.id, required) }
            },
            onRetry = {
                activity?.let { viewModel.retryAds(it) }
            }
        )
    }

    val revealedCard = cards.firstOrNull { it.id == revealedCardId }
    if (revealedCard != null) {
        DailyCardRevealDialog(
            card = revealedCard,
            onDismiss = viewModel::consumeReveal
        )
    }
}

@Composable
private fun DailyRewardSection(
    state: DailyRewardState,
    standardCards: List<CollectibleCard>,
    unlockedCardIds: Set<String>,
    claiming: Boolean,
    onClaim: () -> Unit
) {
    val total = standardCards.size
    val claimed = standardCards.count { it.id in unlockedCardIds }
    val shape = RoundedCornerShape(18.dp)
    val accent = ValentineColors.accent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp)
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.52f),
                        ValentineColors.secondary.copy(alpha = 0.30f),
                        ValentineColors.OutlineSoft
                    )
                ),
                shape
            )
            .padding(1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ValentineColors.SurfaceCardSolid, RoundedCornerShape(17.dp))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Brush.linearGradient(goldActionGradient()), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CardGiftcard,
                        contentDescription = null,
                        tint = Color(0xFF3A2400),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DAILY REWARD",
                        style = ValentineTypography.SectionHeading.copy(
                            fontSize = 13.sp,
                            letterSpacing = 1.6.sp
                        ),
                        color = accent
                    )
                    Text(
                        text = if (state.collectionComplete) {
                            "Standard collection complete"
                        } else {
                            "One Standard card each day"
                        },
                        style = ValentineTypography.LabelSmall.copy(
                            fontSize = 9.sp,
                            letterSpacing = 0.7.sp
                        ),
                        color = ValentineColors.typeSecondary.copy(alpha = 0.76f),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Text(
                    text = "$claimed/$total",
                    style = ValentineTypography.SectionHeading.copy(fontSize = 14.sp),
                    color = ValentineColors.typeSecondary
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(top = 10.dp)
            ) {
                repeat(total) { index ->
                    Icon(
                        imageVector = if (index < claimed) {
                            Icons.Filled.Favorite
                        } else {
                            Icons.Filled.FavoriteBorder
                        },
                        contentDescription = null,
                        tint = if (index < claimed) {
                            accent
                        } else {
                            ValentineColors.typeSecondary.copy(alpha = 0.28f)
                        },
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Text(
                text = when {
                    state.collectionComplete ->
                        "Every Standard card is safely in your collection. Beautifully done."
                    state.claimedToday ->
                        "Today's card is safely in your collection. Come back tomorrow."
                    else ->
                        "A new Standard card is waiting for you today."
                },
                style = ValentineTypography.BodyRegular.copy(fontSize = 11.sp),
                color = ValentineColors.typeSecondary.copy(alpha = 0.82f),
                modifier = Modifier.padding(top = 8.dp)
            )

            PremiumActionButton(
                label = when {
                    state.collectionComplete -> "COLLECTION COMPLETE"
                    state.claimedToday -> "CLAIMED TODAY"
                    else -> "CLAIM TODAY'S CARD"
                },
                icon = if (state.canClaim) {
                    Icons.Filled.CardGiftcard
                } else {
                    Icons.Filled.CheckCircle
                },
                gradient = if (state.canClaim) {
                    goldActionGradient()
                } else {
                    mutedActionGradient()
                },
                contentColor = if (state.canClaim) Color(0xFF3A2400) else Color.White,
                glow = accent,
                enabled = state.canClaim && !claiming,
                loading = claiming,
                onClick = onClaim,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
        }
    }
}

@Composable
private fun CardTile(
    card: CollectibleCard,
    unlocked: Boolean,
    progress: Int,
    required: Int,
    onOpen: () -> Unit,
    onLockedClick: () -> Unit
) {
    val premium = card.rarity != CardRarity.STANDARD
    val shake = rememberLockShakeState()

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
        ) {
            CollectibleCard(
                card = card,
                onClick = {
                    if (unlocked) onOpen() else shake.trigger(onLockedClick)
                },
                modifier = Modifier.fillMaxSize()
            )

            if (!unlocked) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.56f))
                        .clickable { shake.trigger(onLockedClick) }
                ) {
                    if (premium) {
                        PremiumCrownBadge(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked card",
                            tint = Color.White.copy(alpha = 0.94f),
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(shake.rotation.value)
                        )
                        Text(
                            text = if (premium) {
                                CardUnlockPolicy.progressLabel(progress, required)
                            } else {
                                "DAILY"
                            },
                            color = Color.White,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    if (premium) {
                        Text(
                            text = "WATCH AD",
                            color = ValentineColors.accent,
                            fontSize = 6.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 6.dp)
                        )
                    }
                }
            }
        }
        Text(
            text = card.displayName,
            style = ValentineTypography.LabelSmall.copy(fontSize = 8.sp),
            color = ValentineColors.typeSecondary.copy(alpha = 0.92f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .padding(top = 5.dp)
        )
    }
}

@Composable
private fun EmptyCollection() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "The collection awaits",
                style = ValentineTypography.SectionHeading,
                color = ValentineColors.typePrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Add artwork to assets/images/cards/\ninside a rarity folder to reveal it here.",
                style = ValentineTypography.BodyRegular,
                color = ValentineColors.typePrimary.copy(alpha = 0.84f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

@Composable
private fun CardDetailViewer(
    card: CollectibleCard,
    unlocked: Boolean,
    progress: Int,
    required: Int,
    busy: Boolean,
    adError: String?,
    notice: String?,
    downloading: Boolean,
    sharing: Boolean,
    onBack: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onUnlock: () -> Unit,
    onRetry: () -> Unit
) {
    BackHandler(onBack = onBack)
    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ValentineColors.surfaceTint.copy(alpha = 0.90f))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val compact = maxHeight < 700.dp
            val availableHeight = maxHeight
            val premium = card.rarity != CardRarity.STANDARD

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
                        .heightIn(min = availableHeight)
                        .padding(start = 22.dp, end = 22.dp, top = 66.dp, bottom = 22.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (compact) 0.70f else 0.78f)
                            .aspectRatio(2f / 3f)
                    ) {
                        CollectibleCard(
                            card = card,
                            onClick = {},
                            preview = true,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (!unlocked) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color.Black.copy(alpha = 0.58f))
                            ) {
                                if (premium) {
                                    PremiumCrownBadge(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(10.dp),
                                        size = 30.dp
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.align(Alignment.Center)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Locked card",
                                        tint = Color.White.copy(alpha = 0.94f),
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = if (premium) {
                                            CardUnlockPolicy.progressLabel(progress, required)
                                        } else {
                                            "DAILY REWARD"
                                        },
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp,
                                        modifier = Modifier.padding(top = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = card.displayName,
                        style = ValentineTypography.SectionHeading,
                        color = ValentineColors.typeSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 18.dp)
                    )
                    Text(
                        text = card.rarity.displayName.uppercase(),
                        style = ValentineTypography.LabelSmall.copy(letterSpacing = 1.4.sp),
                        color = rarityAccent(card.rarity),
                        modifier = Modifier.padding(top = 6.dp)
                    )

                    if (unlocked) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 22.dp)
                        ) {
                            PremiumActionButton(
                                label = "DOWNLOAD",
                                icon = Icons.Default.Download,
                                gradient = listOf(
                                    Color(0xFFFFF3C9),
                                    Color(0xFFF4CB63),
                                    Color(0xFFD99A26),
                                    Color(0xFFB9791A)
                                ),
                                contentColor = Color(0xFF3A2400),
                                glow = Color(0xFFFFC84A),
                                enabled = !downloading,
                                loading = downloading,
                                onClick = onDownload,
                                modifier = Modifier.weight(1f)
                            )
                            PremiumActionButton(
                                label = "SHARE",
                                icon = Icons.Default.Share,
                                gradient = listOf(
                                    Color(0xFFFFC5D4),
                                    Color(0xFFFF87A6),
                                    Color(0xFFE84A73),
                                    Color(0xFFB81E45)
                                ),
                                contentColor = Color.White,
                                glow = Color(0xFFFF5C8A),
                                enabled = !sharing,
                                loading = sharing,
                                onClick = onShare,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Text(
                            text = if (premium) {
                                if (required == 1) {
                                    "Watch 1 rewarded ad to unlock this card permanently."
                                } else {
                                    "Watch $required rewarded ads to unlock this card permanently."
                                }
                            } else {
                                "This Standard card is earned from the daily check-in."
                            },
                            style = ValentineTypography.BodyRegular,
                            color = ValentineColors.typeSecondary.copy(alpha = 0.84f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 14.dp)
                        )
                        if (premium) {
                            Text(
                                text = "Progress: ${CardUnlockPolicy.progressLabel(progress, required)}",
                                style = ValentineTypography.LabelSmall,
                                color = ValentineColors.accent,
                                modifier = Modifier.padding(top = 7.dp)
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
                                gradient = goldActionGradient(),
                                contentColor = Color(0xFF3A2400),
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
                            Text(
                                text = "Claim one Standard card per local calendar day in the " +
                                    "Daily Reward section above. Missed days are never granted " +
                                    "retroactively.",
                                style = ValentineTypography.BodyRegular.copy(fontSize = 12.sp),
                                color = ValentineColors.typeSupporting,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                            PremiumActionButton(
                                label = "GOT IT",
                                icon = Icons.Filled.CheckCircle,
                                gradient = goldActionGradient(),
                                contentColor = Color(0xFF3A2400),
                                glow = ValentineColors.accent,
                                enabled = true,
                                loading = false,
                                onClick = onBack,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp)
                            )
                        }
                    }
                }
            }

            // Placed above the scrollable content so the arrow always wins the
            // tap instead of the full-screen scroll container underneath it.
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

@Composable
private fun DailyCardRevealDialog(
    card: CollectibleCard,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ValentineColors.surfaceTint.copy(alpha = 0.96f))
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            val visibleState = remember {
                MutableTransitionState(false).apply { targetState = true }
            }
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(450)) + scaleIn(
                    animationSpec = tween(450),
                    initialScale = 0.82f
                )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = ValentineColors.accent,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = "DAILY REWARD",
                        style = ValentineTypography.SectionHeading.copy(
                            letterSpacing = 2.2.sp
                        ),
                        color = ValentineColors.accent,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Text(
                        text = "A new Standard card!",
                        style = ValentineTypography.SectionHeading.copy(fontSize = 20.sp),
                        color = ValentineColors.typeSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 18.dp)
                            .fillMaxWidth(0.62f)
                            .aspectRatio(2f / 3f)
                    ) {
                        CollectibleCard(
                            card = card,
                            onClick = {},
                            preview = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text(
                        text = card.displayName,
                        style = ValentineTypography.SectionHeading,
                        color = ValentineColors.typeSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    Text(
                        text = "Added permanently to your collection.",
                        style = ValentineTypography.BodyRegular,
                        color = ValentineColors.typeSecondary.copy(alpha = 0.84f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    PremiumActionButton(
                        label = "LOVELY",
                        icon = Icons.Filled.CheckCircle,
                        gradient = goldActionGradient(),
                        contentColor = Color(0xFF3A2400),
                        glow = ValentineColors.accent,
                        enabled = true,
                        loading = false,
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberLocalDate(): String {
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            val current = LocalDate.now().toString()
            if (current != date) date = current
        }
    }
    return date
}

private fun rarityAccent(rarity: CardRarity): Color = when (rarity) {
    CardRarity.STANDARD -> Color(0xFFE99CAF)
    CardRarity.RARE -> Color(0xFF73B9FF)
    CardRarity.EPIC -> Color(0xFFC37BFF)
    CardRarity.LEGENDARY -> Color(0xFFFFC84A)
    CardRarity.MYTHIC -> Color(0xFFFF80D8)
}

private fun goldActionGradient(): List<Color> = listOf(
    Color(0xFFFFF3C9),
    Color(0xFFF4CB63),
    Color(0xFFD99A26),
    Color(0xFFB9791A)
)

private fun mutedActionGradient(): List<Color> = listOf(
    Color(0xFF8A7C85),
    Color(0xFF655A62),
    Color(0xFF4B4149),
    Color(0xFF352D33)
)

private fun safeCardFileName(card: CollectibleCard): String =
    card.displayName
        .replace(Regex("[^A-Za-z0-9._ -]"), "")
        .replace(Regex("\\s+"), "_")
        .ifBlank { card.id }

/**
 * Writes the full-resolution artwork+frame composite to the app cache and
 * exposes it through FileProvider so the Sharesheet receives a content:// URI
 * with temporary read permission instead of a private file path.
 */
private fun writeShareableCard(context: Context, card: CollectibleCard): Uri {
    val directory = File(context.cacheDir, "shared_cards").apply { mkdirs() }
    val fileName = "${card.rarity.folder}-${safeCardFileName(card)}.png"
    val file = File(directory, fileName)
    val composite = composeCardBitmap(context, card)
    try {
        FileOutputStream(file).use { output ->
            check(composite.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                "Share export failed"
            }
        }
    } catch (error: Throwable) {
        file.delete()
        throw error
    } finally {
        composite.recycle()
    }
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
}

private suspend fun performDownload(
    context: Context,
    card: CollectibleCard,
    onComplete: (Boolean) -> Unit
) {
    val result = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = safeCardFileName(card)
            val values = ContentValues().apply {
                // The exported file is a flattened, lossless artwork+frame PNG.
                put(MediaStore.Images.Media.DISPLAY_NAME, "$safeName.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/Valentine's Countdown"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                } else {
                    val directory = Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_PICTURES
                    ).apply { mkdirs() }
                    put(
                        MediaStore.Images.Media.DATA,
                        "$directory/$safeName.png"
                    )
                }
            }
            val resolver = context.contentResolver
            val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val uri: Uri = resolver.insert(collection, values)
                ?: error("MediaStore insert failed")
            try {
                val composite = composeCardBitmap(context, card)
                try {
                    resolver.openOutputStream(uri).use { output ->
                        requireNotNull(output) { "Gallery output unavailable" }
                        check(composite.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                            "Bitmap export failed"
                        }
                    }
                } finally {
                    composite.recycle()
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
                throw error
            }
        }.getOrDefault(false)
    }
    onComplete(result)
}

/**
 * Builds the same two-layer composition used by the viewer, at the supplied
 * frame's native resolution. Center-cropping preserves artwork proportions
 * while keeping the frame perfectly aligned and exporting no UI pixels.
 */
private fun composeCardBitmap(
    context: Context,
    card: CollectibleCard
): Bitmap {
    val artwork = context.assets.open(card.assetPath).use(BitmapFactory::decodeStream)
        ?: error("Artwork could not be decoded")
    val frame = context.assets.open(card.rarity.frameAssetPath)
        .use(BitmapFactory::decodeStream)
        ?: error("Frame could not be decoded")
    val output = Bitmap.createBitmap(frame.width, frame.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val destination = Rect(0, 0, frame.width, frame.height)
    // Match the viewer exactly: full-canvas artwork followed by the
    // transparent frame, with no crop and no uncovered strips.
    canvas.drawBitmap(artwork, null, destination, paint)
    canvas.drawBitmap(frame, 0f, 0f, paint)
    artwork.recycle()
    frame.recycle()
    return output
}
