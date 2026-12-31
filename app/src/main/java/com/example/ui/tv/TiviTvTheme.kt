package com.example.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Shapes
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme
import com.example.R

/**
 * Apple Liquid Glass (tvOS / iOS latest HIG) design tokens for Jetpack Compose for TV.
 * Optical neutrality first: translucent graphite-obsidian glass with directional specular rims,
 * reserving vibrant system colors strictly for live status and semantic focus cues.
 */
object TiviColors {
    val BgDark = Color(0xFF06080D)

    // Optical translucent glass layers (neutral cool graphite, never muddy opaque navy)
    val GlassSheetTop = Color(0xC91A202C)
    val GlassSheetBottom = Color(0xB80E121B)
    val GlassChromeTop = Color(0xB0191E29)
    val GlassChromeBottom = Color(0x9E0D1119)
    val GlassModule = Color(0x52FFFFFF).copy(alpha = 0.065f)
    val GlassCard = Color(0x14FFFFFF)
    val GlassCardElevated = Color(0x1FFFFFFF)
    val GlassRecessed = Color(0x3D000000)
    val GlassScrim = Color(0x73020408)

    // Hairline specular rims & dividers
    val GlassStroke = Color(0x2EFFFFFF)
    val GlassStrokeStrong = Color(0x47FFFFFF)
    val GlassStrokeFocused = Color(0xEBFFFFFF)
    val GlassDivider = Color(0x1CFFFFFF)

    // Focus pill (crisp Apple tvOS luminous frosted highlight)
    val FocusSurface = Color(0xF2FFFFFF)
    val TextOnFocus = Color(0xFF0A0D14)

    // Apple System semantic accents
    val AccentBlue = Color(0xFF0A84FF)
    val AccentBlueSoft = Color(0xFF64D2FF)
    val AccentAmber = Color(0xFFFFD60A)
    val AccentEmerald = Color(0xFF30D158)
    val AccentRose = Color(0xFFFF453A)

    // Optical ink hierarchy
    val TextPrimary = Color(0xFFF5F7FA)
    val TextSecondary = Color(0xB8EBF0F8)
    val TextMuted = Color(0x80E2E8F4)

    // Directional specular brushes
    val RimBrush: Brush = Brush.linearGradient(
        colors = listOf(
            Color(0x61FFFFFF),
            Color(0x24FFFFFF),
            Color(0x14FFFFFF),
            Color(0x33FFFFFF)
        )
    )

    val SubtleRimBrush: Brush = Brush.linearGradient(
        colors = listOf(
            Color(0x42FFFFFF),
            Color(0x14FFFFFF),
            Color(0x0DFFFFFF),
            Color(0x21FFFFFF)
        )
    )

    val SheetBackgroundBrush: Brush = Brush.verticalGradient(
        colors = listOf(GlassSheetTop, GlassSheetBottom)
    )

    val ChromeBackgroundBrush: Brush = Brush.verticalGradient(
        colors = listOf(GlassChromeTop, GlassChromeBottom)
    )
}

enum class GlassTier {
    Sheet,
    Chrome,
    Module,
    Card
}

/**
 * Renders an optical Liquid Glass container with translucent gradient tint, subtle top specular
 * sheen (light refraction cue), and directional hairline border.
 */
fun Modifier.liquidGlass(
    shape: Shape,
    tier: GlassTier = GlassTier.Chrome,
    borderWidth: Dp = 0.65.dp,
    accentRim: Color? = null
): Modifier {
    val bgModifier = when (tier) {
        GlassTier.Sheet -> background(TiviColors.SheetBackgroundBrush, shape)
        GlassTier.Chrome -> background(TiviColors.ChromeBackgroundBrush, shape)
        GlassTier.Module -> background(TiviColors.GlassModule, shape)
        GlassTier.Card -> background(TiviColors.GlassCard, shape)
    }
    val borderModifier = if (accentRim != null) {
        border(borderWidth, accentRim, shape)
    } else {
        border(
            width = borderWidth,
            brush = if (tier == GlassTier.Sheet || tier == GlassTier.Chrome) {
                TiviColors.RimBrush
            } else {
                TiviColors.SubtleRimBrush
            },
            shape = shape
        )
    }
    val sheenAlpha = when (tier) {
        GlassTier.Sheet -> 0.085f
        GlassTier.Chrome -> 0.11f
        GlassTier.Module -> 0.05f
        GlassTier.Card -> 0.045f
    }
    return this
        .clip(shape)
        .then(bgModifier)
        .drawWithContent {
            // Subtle caustic top-edge reflection beneath content
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = sheenAlpha),
                        0.28f to Color.White.copy(alpha = sheenAlpha * 0.25f),
                        0.55f to Color.Transparent
                    )
                ),
                topLeft = Offset.Zero,
                size = Size(size.width, size.height * 0.55f)
            )
            drawContent()
        }
        .then(borderModifier)
}

val TiviInterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

const val TABULAR_NUMS = "tnum"

@OptIn(ExperimentalTvMaterial3Api::class)
private val TiviDarkColorScheme = darkColorScheme(
    primary = TiviColors.AccentBlue,
    onPrimary = Color.White,
    primaryContainer = TiviColors.AccentBlue.copy(alpha = 0.22f),
    onPrimaryContainer = TiviColors.AccentBlueSoft,
    secondary = TiviColors.AccentBlueSoft,
    onSecondary = TiviColors.TextOnFocus,
    background = TiviColors.BgDark,
    onBackground = TiviColors.TextPrimary,
    surface = TiviColors.GlassSheetTop,
    onSurface = TiviColors.TextPrimary,
    surfaceVariant = TiviColors.GlassCardElevated,
    onSurfaceVariant = TiviColors.TextSecondary,
    error = TiviColors.AccentRose,
    onError = Color.White,
    border = TiviColors.GlassStroke
)

@OptIn(ExperimentalTvMaterial3Api::class)
private val TiviTvTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = TiviInterFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        letterSpacing = (-0.3).sp,
        color = TiviColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = TiviInterFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        letterSpacing = (-0.2).sp,
        color = TiviColors.TextPrimary
    ),
    titleSmall = TextStyle(
        fontFamily = TiviInterFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        color = TiviColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = TiviInterFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        color = TiviColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = TiviInterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        color = TiviColors.TextSecondary
    ),
    bodySmall = TextStyle(
        fontFamily = TiviInterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        color = TiviColors.TextMuted
    ),
    labelLarge = TextStyle(
        fontFamily = TiviInterFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        color = TiviColors.TextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = TiviInterFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        color = TiviColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = TiviInterFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        color = TiviColors.TextMuted
    )
)

@OptIn(ExperimentalTvMaterial3Api::class)
private val TiviTvShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
