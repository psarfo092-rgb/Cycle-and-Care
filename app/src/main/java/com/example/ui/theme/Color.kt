package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Brand Palette: Rose Pink, Plum Lavender, Soft Pearl White, Botanical Sage Green
// Explicitly NO orange used anywhere for menstrual-cycle phases or indicators.

val RosePrimary = Color(0xFFA6346E)
val RoseOnPrimary = Color(0xFFFFFFFF)
val RoseContainer = Color(0xFFFCE4EE)
val RoseOnContainer = Color(0xFF420926)

val LavenderSecondary = Color(0xFF6548AE)
val LavenderOnSecondary = Color(0xFFFFFFFF)
val LavenderContainer = Color(0xFFEDE6FC)
val LavenderOnContainer = Color(0xFF23104E)

val SageTertiary = Color(0xFF2A7A62)
val SageOnTertiary = Color(0xFFFFFFFF)
val SageContainer = Color(0xFFDDF2EB)
val SageOnContainer = Color(0xFF0A3225)

val PearlBackground = Color(0xFFFDF8FB)
val PearlSurface = Color(0xFFFFFFFF)
val PearlSurfaceLow = Color(0xFFF9F2F7)
val PearlSurfaceHigh = Color(0xFFF3EAF5)
val PearlSurfaceHighest = Color(0xFFECE0F0)
val PlumOnSurface = Color(0xFF231626)
val PlumOnSurfaceVariant = Color(0xFF625066)
val PlumOutline = Color(0xFF837088)
val PlumOutlineVariant = Color(0xFFDCD0E0)

val DeepBerryError = Color(0xFF9F1D3A)
val DeepBerryErrorContainer = Color(0xFFFCDDE4)
val DeepBerryOnErrorContainer = Color(0xFF420413)

// Dark Theme Palette
val RosePrimaryDark = Color(0xFFF29FC6)
val RoseOnPrimaryDark = Color(0xFF541032)
val RoseContainerDark = Color(0xFF7B214D)
val RoseOnContainerDark = Color(0xFFFFD8E9)

val LavenderSecondaryDark = Color(0xFFCBB6FF)
val LavenderOnSecondaryDark = Color(0xFF331C72)
val LavenderContainerDark = Color(0xFF4B3090)
val LavenderOnContainerDark = Color(0xFFEDE6FC)

val SageTertiaryDark = Color(0xFF8AD3BA)
val SageOnTertiaryDark = Color(0xFF063829)
val SageContainerDark = Color(0xFF175542)
val SageOnContainerDark = Color(0xFFC9F2E3)

val MidnightPlumBackground = Color(0xFF161019)
val MidnightPlumSurface = Color(0xFF1E1622)
val MidnightPlumSurfaceLow = Color(0xFF241B29)
val MidnightPlumSurfaceHigh = Color(0xFF2E2335)
val MidnightPlumSurfaceHighest = Color(0xFF392B41)
val MidnightOnSurface = Color(0xFFF2E6F5)
val MidnightOnSurfaceVariant = Color(0xFFCBB9D0)
val MidnightOutline = Color(0xFF95829A)
val MidnightOutlineVariant = Color(0xFF483A4E)

// Semantic Cycle Phase Colors (Strict Zero-Orange Guarantee)
object CycleColors {
    val RecordedPeriodFill = Color(0xFFC23876)
    val RecordedPeriodSoft = Color(0xFFFBE0EC)
    val EstimatedPeriodFill = Color(0xFFE7DAF8)
    val EstimatedPeriodBorder = Color(0xFF7C56C4)
    val CheckInDot = Color(0xFF2A7A62)
    val FertileWindowTint = Color(0xFFE0F3EC)
    val FertileWindowBorder = Color(0xFF3E9478)
    val TodayRing = Color(0xFF54399A)
    val StatusPendingBg = Color(0xFFEEE6FB)
    val StatusPendingText = Color(0xFF53369A)
    val StatusReviewedBg = Color(0xFFDCF2EA)
    val StatusReviewedText = Color(0xFF1F624D)
    val EmergencyCrimson = Color(0xFFA61C3C)
    val EmergencyTint = Color(0xFFFDE8ED)
}
