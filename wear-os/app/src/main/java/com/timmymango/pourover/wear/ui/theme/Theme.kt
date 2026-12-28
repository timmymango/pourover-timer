package com.timmymango.pourover.wear.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Typography

val OledBlack = Color(0xFF000000)
val Cream = Color(0xFFF3E9DC)
val Sand = Color(0xFFE0B483)
val Mute = Color(0xFFCDB9A3)
val GoGreen = Color(0xFF8FD18B)
val RestAmber = Color(0xFFF0C36B)
val UrgentRed = Color(0xFFEF8A7A)
val RingTrack = Color(0xFF3D3027)
val CardBrown = Color(0xFF2B211A)
val ChipBrown = Color(0xFF17110D)

private val WearColors = Colors(
    primary = Sand,
    primaryVariant = Color(0xFFC4925E),
    secondary = GoGreen,
    secondaryVariant = Color(0xFF6BB368),
    background = OledBlack,
    surface = CardBrown,
    error = UrgentRed,
    onPrimary = Color(0xFF1D1611),
    onSecondary = Color(0xFF1D1611),
    onBackground = Cream,
    onSurface = Cream,
    onError = Color(0xFF1D1611),
)

private val WearTypography = Typography(
    display1 = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        color = Cream,
    ),
    title1 = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        color = Sand,
    ),
    body1 = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        color = Cream,
    ),
    caption1 = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        color = Mute,
    ),
)

@Composable
fun PourOverWearTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colors = WearColors,
        typography = WearTypography,
        content = content,
    )
}
