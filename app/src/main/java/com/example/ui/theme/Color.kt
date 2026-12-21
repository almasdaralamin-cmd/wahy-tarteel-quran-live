package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Warm Parchment Day Reading Palette (inspired by Wahy / classical Madinah Mushaf)
val ParchmentBg = Color(0xFFFAF6EE)
val ParchmentSurface = Color(0xFFF3ECE0)
val ParchmentElevated = Color(0xFFFFFDF8)
val ParchmentBorder = Color(0xFFE0D4BF)
val InkDark = Color(0xFF1E2421)
val InkMuted = Color(0xFF5D6560)

val EmeraldPrimary = Color(0xFF1B5E4A)
val EmeraldContainer = Color(0xFFD6EAE2)
val EmeraldOnContainer = Color(0xFF0B3529)
val GoldAccent = Color(0xFFB38B3F)
val GoldSoft = Color(0xFFF4EBD4)
val GoldBorder = Color(0xFFD3B46F)

// Restful Charcoal Night Reading Palette (#121514)
val NightBg = Color(0xFF121514)
val NightSurface = Color(0xFF1A1F1D)
val NightElevated = Color(0xFF212825)
val NightBorder = Color(0xFF2E3833)
val NightInk = Color(0xFFECE6D8)
val NightInkMuted = Color(0xFFA0A8A2)

val NightEmeraldPrimary = Color(0xFF5EC29E)
val NightEmeraldContainer = Color(0xFF193C30)
val NightEmeraldOnContainer = Color(0xFFC2EEDC)
val NightGoldAccent = Color(0xFFD7B66E)
val NightGoldSoft = Color(0xFF2E281B)

// Tajweed Semantic Colors (Day & Night calibrated for low eye-strain)
data class TajweedColors(
    val madd: Color,
    val ghunnah: Color,
    val qalqalah: Color,
    val silent: Color,
    val ayahBadge: Color,
    val ornamentFrame: Color,
    val goldText: Color
)

val DayTajweedColors = TajweedColors(
    madd = Color(0xFFB83227),      // Soft crimson for Madd (المدود)
    ghunnah = Color(0xFF197A50),   // Emerald green for Ghunnah/Idgham/Ikhfa (الغنة والإدغام والإخفاء)
    qalqalah = Color(0xFF1D5FA7),  // Deep royal blue for Qalqalah (القلقلة)
    silent = Color(0xFF8C928E),    // Soft gray for silent letters (حروف لا تُنطق)
    ayahBadge = Color(0xFFB38B3F),
    ornamentFrame = Color(0xFFC5A359),
    goldText = Color(0xFF8A6721)
)

val NightTajweedColors = TajweedColors(
    madd = Color(0xFFF2786B),      // Warm coral-red on dark charcoal
    ghunnah = Color(0xFF5FD3A0),   // Luminous sage-emerald
    qalqalah = Color(0xFF72B4F5),  // Soft sky-blue
    silent = Color(0xFF7A837E),    // Restful slate gray
    ayahBadge = Color(0xFFD7B66E),
    ornamentFrame = Color(0xFF8F7641),
    goldText = Color(0xFFE0C27C)
)

// Feedback / Semantic status colors
val CorrectGreen = Color(0xFF1D7A53)
val MistakeRed = Color(0xFFC0392B)
val HintAmber = Color(0xFFB97D10)
