package com.shadowstudiolabs.valentinecountdown.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.shadowstudiolabs.valentinecountdown.domain.CollectibleCard
import com.shadowstudiolabs.valentinecountdown.rewards.DailyGiftUiState
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineColors
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineTypography

/**
 * The single daily gift popup used both by the automatic eligibility flow and
 * by the debug-only Settings preview. Claiming is delegated entirely to
 * [onClaim]; this composable never writes persistence itself.
 */
@Composable
fun DailyGiftDialog(
    state: DailyGiftUiState,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    val card = state.card ?: return
    val accent = ValentineColors.accent
    val accentContent = contentColorFor(accent)

    BackHandler(enabled = true) {
        if (!state.claiming) onDismiss()
    }

    Dialog(
        onDismissRequest = { if (!state.claiming) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
            dismissOnBackPress = false
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ValentineColors.surfaceTint.copy(alpha = 0.96f))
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
                        .padding(start = 26.dp, end = 26.dp, top = 68.dp, bottom = 26.dp)
                ) {
                    if (state.testMode) {
                        TestModePill()
                        Spacer(Modifier.height(10.dp))
                    }

                    GiftMedallion(
                        claiming = state.claiming,
                        revealed = state.revealed
                    )

                    Text(
                        text = when {
                            state.revealed && state.testMode -> "Test Gift Opened!"
                            state.revealed -> "Added to Your Collection!"
                            state.claiming -> "Opening Your Gift…"
                            else -> "A Gift Just for You!"
                        },
                        style = ValentineTypography.DisplayLarge.copy(fontSize = 24.sp),
                        color = ValentineColors.typeSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                    Text(
                        text = when {
                            state.revealed && state.testMode ->
                                "This is only a preview. Your real daily reward and " +
                                    "collection are untouched."
                            state.revealed ->
                                "Your Standard card is now permanently unlocked."
                            state.claiming -> "A little love is on its way…"
                            else -> "Your daily Valentine's surprise is ready."
                        },
                        style = ValentineTypography.BodyRegular.copy(fontSize = 12.sp),
                        color = ValentineColors.typeSecondary.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp)
                    )

                    GiftCardPreview(
                        card = card,
                        claiming = state.claiming,
                        revealed = state.revealed
                    )

                    AnimatedVisibility(
                        visible = state.revealed,
                        enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { it / 3 }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (state.testMode) {
                                    "TEST COMPLETE · NO PROGRESS CHANGED"
                                } else {
                                    "SAVED · COME BACK TOMORROW"
                                },
                                style = ValentineTypography.LabelSmall.copy(
                                    fontSize = 8.sp,
                                    letterSpacing = 1.1.sp
                                ),
                                color = accent,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    PremiumActionButton(
                        label = when {
                            state.revealed -> if (state.testMode) "CLOSE PREVIEW" else "LOVELY"
                            state.claiming -> "OPENING YOUR GIFT…"
                            else -> "CLAIM YOUR GIFT"
                        },
                        icon = if (state.revealed) {
                            Icons.Filled.CheckCircle
                        } else {
                            Icons.Filled.CardGiftcard
                        },
                        gradient = if (state.revealed) {
                            accentGradient(ValentineColors.secondary)
                        } else {
                            accentGradient(accent)
                        },
                        contentColor = if (state.revealed) {
                            contentColorFor(ValentineColors.secondary)
                        } else {
                            accentContent
                        },
                        glow = if (state.revealed) ValentineColors.secondary else accent,
                        enabled = !state.claiming,
                        loading = state.claiming,
                        onClick = if (state.revealed) onDismiss else onClaim,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp)
                    )

                    if (!state.revealed) {
                        Text(
                            text = "LATER",
                            style = ValentineTypography.LabelSmall,
                            color = ValentineColors.typeSupporting,
                            modifier = Modifier
                                .padding(top = 10.dp)
                                .clickable(enabled = !state.claiming, onClick = onDismiss)
                                .padding(10.dp)
                        )
                    }
                }
            }

            // Declared after the scroll container so it is drawn above it and
            // receives taps first, exactly like the other full-screen dialogs.
            IconButton(
                onClick = onDismiss,
                enabled = !state.claiming,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .background(ValentineColors.SurfaceCardSolid, CircleShape)
                    .border(1.dp, ValentineColors.OutlineSoft, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close gift",
                    tint = ValentineColors.typeSecondary
                )
            }
        }
    }
}

@Composable
private fun TestModePill() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(Color.Black.copy(alpha = 0.34f), RoundedCornerShape(50))
            .border(
                1.dp,
                ValentineColors.accent.copy(alpha = 0.6f),
                RoundedCornerShape(50)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CardGiftcard,
            contentDescription = null,
            tint = ValentineColors.accent,
            modifier = Modifier.size(10.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = "TEST MODE",
            color = ValentineColors.accent,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp
        )
    }
}

@Composable
private fun GiftMedallion(claiming: Boolean, revealed: Boolean) {
    val transition = rememberInfiniteTransition(label = "giftMedallion")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (claiming) 1.16f else 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (claiming) 240 else 1500,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "giftPulse"
    )
    val wiggle by transition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(130, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "giftWiggle"
    )
    val accent = ValentineColors.accent

    Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.42f),
                            Color.Transparent
                        )
                    ),
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(78.dp)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                    rotationZ = if (claiming) wiggle else 0f
                }
                .background(Brush.linearGradient(accentGradient(accent)), CircleShape)
                .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.CardGiftcard,
                contentDescription = null,
                tint = contentColorFor(accent),
                modifier = Modifier.size(40.dp)
            )
        }
        if (revealed) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(30.dp)
                    .background(ValentineColors.secondary, CircleShape)
                    .border(2.dp, Color.White.copy(alpha = 0.72f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = accent.copy(alpha = 0.72f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 4.dp, top = 10.dp)
                .size(12.dp)
        )
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = accent.copy(alpha = 0.5f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 8.dp, top = 20.dp)
                .size(9.dp)
        )
    }
}

@Composable
private fun GiftCardPreview(
    card: CollectibleCard,
    claiming: Boolean,
    revealed: Boolean
) {
    val scale = remember { Animatable(0.94f) }
    val claimingScale by animateFloatAsState(
        targetValue = if (claiming) 0.90f else 1f,
        animationSpec = tween(280),
        label = "claimCardScale"
    )

    LaunchedEffect(revealed) {
        if (revealed) {
            scale.snapTo(0.72f)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = Spring.StiffnessLow
                )
            )
        } else {
            scale.snapTo(0.94f)
        }
    }

    Box(
        modifier = Modifier
            .padding(top = 18.dp)
            .fillMaxWidth(0.54f)
            .aspectRatio(2f / 3f)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = 1.08f
                    scaleY = 1.08f
                }
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            ValentineColors.accent.copy(
                                alpha = if (revealed) 0.34f else 0.18f
                            ),
                            Color.Transparent
                        )
                    ),
                    RoundedCornerShape(24.dp)
                )
        )
        CollectibleCard(
            card = card,
            onClick = {},
            preview = true,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale.value * claimingScale
                    scaleY = scale.value * claimingScale
                    alpha = when {
                        revealed -> 1f
                        claiming -> 0.72f
                        else -> 0.97f
                    }
                }
        )
    }
}

private fun accentGradient(color: Color): List<Color> = listOf(
    lerp(color, Color.White, 0.55f),
    lerp(color, Color.White, 0.18f),
    color,
    lerp(color, Color.Black, 0.22f)
)

private fun contentColorFor(color: Color): Color =
    if (color.luminance() > 0.38f) Color(0xFF2A1520) else Color.White
