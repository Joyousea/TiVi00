package com.example.ui.tv

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Shapes
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme
import com.example.R

/**
 * Apple iOS / macOS 27.3.1 Liquid Glass design tokens tailored for Jetpack Compose for TV.
 */
object TiviColors {
    val BgDark = Color(0xFF050B18)
    val GlassPanel = Color(0xDD0B1324)
    val GlassModule = Color(0xAA162238)
    val GlassCard = Color(0x991C2B46)
    val GlassScrim = Color(0x88030916)
    val GlassStroke = Color(0x38FFFFFF)
    val GlassStrokeFocused = Color(0xE6FFFFFF)

    val AccentBlue = Color(0xFF0A84FF)
    val AccentBlueSoft = Color(0xFF64D2FF)
    val AccentAmber = Color(0xFFFFD60A)
    val AccentEmerald = Color(0xFF30D158)
    val AccentRose = Color(0xFFFF453A)
    val AccentPurple = Color(0xFFBF5AF2)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xC7EBF2FF)
    val TextMuted = Color(0x8CE1EAFA)
    val TextOnFocus = Color(0xFF070C16)
}

val TiviInterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

@OptIn(ExperimentalTvMaterial3Api::class)
private val TiviDarkColorScheme = darkColorScheme(
    primary = TiviColors.AccentBlue,
    onPrimary = Color.White,
    primaryContainer = TiviColors.AccentBlue.copy(alpha = 0.25f),
    onPrimaryContainer = TiviColors.AccentBlueSoft,
    secondary = TiviColors.AccentBlueSoft,
    onSecondary = TiviColors.TextOnFocus,
    background = TiviColors.BgDark,
    onBackground = TiviColors.TextPrimary,
    surface = TiviColors.GlassPanel,
    onSurface = TiviColors.TextPrimary,
    surfaceVariant = TiviColors.GlassModule,
    onSurfaceVariant = TiviColors.TextSecondary,
    error = TiviColors.AccentRose,
    onError = Color.White,
    border = TiviColors.GlassStroke
)

@OptIn(ExperimentalTvMaterial3Api::class)
private val TiviTvTypography = Typography(
    titleLarge = TextStyle(fontFamily = TiviInterFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = TiviColors.TextPrimary),
    titleMedium = TextStyle(fontFamily = TiviInterFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TiviColors.TextPrimary),
    titleSmall = TextStyle(fontFamily = TiviInterFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TiviColors.TextPrimary),
    bodyLarge = TextStyle(fontFamily = TiviInterFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = TiviColors.TextPrimary),
    bodyMedium = TextStyle(fontFamily = TiviInterFamily, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, color = TiviColors.TextSecondary),
    bodySmall = TextStyle(fontFamily = TiviInterFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp, color = TiviColors.TextMuted),
    labelLarge = TextStyle(fontFamily = TiviInterFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TiviColors.TextPrimary),
    labelMedium = TextStyle(fontFamily = TiviInterFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, color = TiviColors.TextSecondary),
    labelSmall = TextStyle(fontFamily = TiviInterFamily, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = TiviColors.TextMuted)
)

@OptIn(ExperimentalTvMaterial3Api::class)
private val TiviTvShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TiviTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TiviDarkColorScheme,
        typography = TiviTvTypography,
        shapes = TiviTvShapes,
        content = content
    )
}
