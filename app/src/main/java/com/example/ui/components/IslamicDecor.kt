package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TajweedRule
import com.example.data.toEasternArabicDigits
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.WahyThemeExtras

/**
 * Illuminated ornamental Mushaf page border inspired by classical Madinah Mushaf.
 */
@Composable
fun MushafOrnamentFrame(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val frameColor = WahyThemeExtras.tajweed.ornamentFrame
    val subtleFill = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(subtleFill)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokeOuter = 2.dp.toPx()
            val strokeInner = 1.dp.toPx()
            val pad = 5.dp.toPx()

            drawRoundRect(
                color = frameColor.copy(alpha = 0.72f),
                topLeft = Offset(strokeOuter / 2, strokeOuter / 2),
                size = Size(size.width - strokeOuter, size.height - strokeOuter),
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(width = strokeOuter)
            )
            drawRoundRect(
                color = frameColor.copy(alpha = 0.42f),
                topLeft = Offset(pad, pad),
                size = Size(size.width - pad * 2, size.height - pad * 2),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = strokeInner)
            )

            // Decorative corner diamond medallions
            val corners = listOf(
                Offset(pad + 6.dp.toPx(), pad + 6.dp.toPx()),
                Offset(size.width - pad - 6.dp.toPx(), pad + 6.dp.toPx()),
                Offset(pad + 6.dp.toPx(), size.height - pad - 6.dp.toPx()),
                Offset(size.width - pad - 6.dp.toPx(), size.height - pad - 6.dp.toPx())
            )
            val r = 4.dp.toPx()
            corners.forEach { c ->
                val diamond = Path().apply {
                    moveTo(c.x, c.y - r)
                    lineTo(c.x + r, c.y)
                    lineTo(c.x, c.y + r)
                    lineTo(c.x - r, c.y)
                    close()
                }
                drawPath(diamond, color = frameColor.copy(alpha = 0.75f))
            }
        }
        Box(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}

/**
 * Classic ornamental Surah header banner cartouche.
 */
@Composable
fun SurahHeaderBanner(
    surahName: String,
    revelationType: String,
    ayahCount: Int,
    modifier: Modifier = Modifier
) {
    val frameColor = WahyThemeExtras.tajweed.ornamentFrame
    val goldBg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(goldBg)
            .border(1.5.dp, frameColor.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = revelationType,
                style = MaterialTheme.typography.labelMedium,
                color = WahyThemeExtras.tajweed.goldText,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Start
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(2f)
            ) {
                Text(
                    text = "سُورَةُ $surahName",
                    fontFamily = AmiriFont,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
            }
            Text(
                text = "${ayahCount.toEasternArabicDigits()} آية",
                style = MaterialTheme.typography.labelMedium,
                color = WahyThemeExtras.tajweed.goldText,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.End
            )
        }
    }
}

/**
 * Centered independent Bismillah header.
 */
@Composable
fun BismillahHeader(modifier: Modifier = Modifier) {
    Text(
        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
        fontFamily = AmiriQuranFont,
        fontSize = 24.sp,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    )
}

/**
 * Decorative circular Ayah number rosette badge.
 */
@Composable
fun AyahNumberBadge(number: Int, modifier: Modifier = Modifier) {
    val badgeColor = WahyThemeExtras.tajweed.ayahBadge
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(badgeColor.copy(alpha = 0.14f))
            .border(1.2.dp, badgeColor.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toEasternArabicDigits(),
            fontFamily = AmiriFont,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = WahyThemeExtras.tajweed.goldText
        )
    }
}

/**
 * Compact Tajweed color legend shown at bottom of Mushaf page when Tajweed coloring is active.
 */
@Composable
fun TajweedLegendBar(modifier: Modifier = Modifier) {
    val colors = WahyThemeExtras.tajweed
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TajweedDotLabel("المدود", colors.madd)
        TajweedDotLabel("الغنة والإخفاء", colors.ghunnah)
        TajweedDotLabel("القلقلة", colors.qalqalah)
        TajweedDotLabel("لا يُنطق", colors.silent)
    }
}

@Composable
private fun TajweedDotLabel(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun tajweedColorFor(rule: TajweedRule, enabled: Boolean): Color {
    if (!enabled) return MaterialTheme.colorScheme.onBackground
    val palette = WahyThemeExtras.tajweed
    return when (rule) {
        TajweedRule.MADD -> palette.madd
        TajweedRule.GHUNNAH -> palette.ghunnah
        TajweedRule.QALQALAH -> palette.qalqalah
        TajweedRule.SILENT -> palette.silent
        TajweedRule.NORMAL -> MaterialTheme.colorScheme.onBackground
    }
}
