package com.shadowstudiolabs.valentinecountdown.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shadowstudiolabs.valentinecountdown.domain.FactRepository
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineColors
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineTypography

/**
 * Compact translucent "Did You Know?" card showing one fact at a time.
 * Fact rotates once per calendar day so it changes naturally as time passes.
 */
@Composable
fun DidYouKnowCard(
    modifier: Modifier = Modifier
) {
    val fact = FactRepository.selectForDay()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        ValentineColors.SurfaceCardSolid.copy(alpha = 0.88f),
                        ValentineColors.surfaceTint.copy(alpha = 0.68f)
                    )
                )
            )
            .border(1.dp, ValentineColors.Outline, RoundedCornerShape(16.dp))
            .padding(3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ValentineColors.OutlineSoft, RoundedCornerShape(13.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .background(
                            ValentineColors.accent.copy(alpha = 0.18f),
                            RoundedCornerShape(14.dp)
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = ValentineColors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "DID YOU KNOW?",
                    style = ValentineTypography.LabelSmall,
                    color = ValentineColors.accent,
                    letterSpacing = 1.8.sp
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = fact,
                style = ValentineTypography.BodyRegular,
                color = ValentineColors.typeSecondary,
                textAlign = TextAlign.Justify
            )
        }
    }
}
