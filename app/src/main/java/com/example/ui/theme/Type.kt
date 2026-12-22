package com.example.ui.theme

import android.content.Context
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AssetDatabaseHelper

// Bundled static Arabic Quranic & UI font families
val AmiriQuranFont = FontFamily(Font(R.font.amiri_quran, FontWeight.Normal))
val AmiriFont = FontFamily(Font(R.font.amiri, FontWeight.Normal))
val ScheherazadeFont = FontFamily(Font(R.font.scheherazade_new, FontWeight.Normal))
val CairoFont = FontFamily(Font(R.font.cairo, FontWeight.Normal))
val NotoNaskhFont = FontFamily(Font(R.font.noto_naskh_arabic, FontWeight.Normal))

@Volatile
private var cachedDigitalKhattFont: FontFamily? = null

/**
 * Loads the official Madinah 1421 AH Mushaf font (DigitalKhattQuranicV1.otf)
 * directly from app/src/main/assets/, falling back safely only if asset loading fails
 * in a non-asset test harness.
 */
fun rememberDigitalKhattFont(context: Context): FontFamily {
    cachedDigitalKhattFont?.let { return it }
    val loaded = runCatching {
        val assetExists = context.assets.list("")?.contains(AssetDatabaseHelper.FONT_ASSET_NAME) == true
        if (assetExists) {
            FontFamily(
                Font(
                    path = AssetDatabaseHelper.FONT_ASSET_NAME,
                    assetManager = context.assets,
                    weight = FontWeight.Normal
                )
            )
        } else {
            AmiriQuranFont
        }
    }.getOrElse { AmiriQuranFont }
    cachedDigitalKhattFont = loaded
    return loaded
}

val WahyTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = AmiriFont,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 46.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = CairoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = CairoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = CairoFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = NotoNaskhFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 28.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = CairoFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    labelLarge = TextStyle(
        fontFamily = CairoFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = CairoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = CairoFont,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)
