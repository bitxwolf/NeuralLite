package com.neurallite.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ── Obsidian Monochrome + Soft Emerald tokens (MASTER.md) ──────────────────────

private val Canvas = Color(0xFF09090B)
private val SurfaceLevel1 = Color(0xFF121216)
private val SurfaceLevel2 = Color(0xFF1A1A20)
private val SurfaceLevel3 = Color(0xFF22222B)
private val CodeSurface = Color(0xFF0D0D11)

private val BorderHairline = Color(0xFF272730)
private val BorderStrong = Color(0xFF383846)

private val TextPrimary = Color(0xFFF4F4F5)
private val TextSecondary = Color(0xFFA1A1AA)
private val TextMuted = Color(0xFF8E8E98)

private val Primary = Color(0xFFFAFAFA)
private val OnPrimary = Color(0xFF09090B)

private val EmeraldStatus = Color(0xFF34D399)
private val EmeraldContainer = Color(0xFF0E291F)
private val EmeraldBorder = Color(0xFF1B4D38)

private val AmberWarning = Color(0xFFFBBF24)
private val AmberContainer = Color(0xFF2B210B)
private val AmberBorder = Color(0xFF4D3B12)

private val RoseError = Color(0xFFF87171)
private val RoseContainer = Color(0xFF2C1215)
private val RoseBorder = Color(0xFF522126)

private val NeuralliteDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = SurfaceLevel3,
    onPrimaryContainer = TextPrimary,
    secondary = EmeraldStatus,
    onSecondary = Canvas,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldStatus,
    tertiary = AmberWarning,
    onTertiary = Canvas,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberWarning,
    error = RoseError,
    onError = Canvas,
    errorContainer = RoseContainer,
    onErrorContainer = RoseError,
    background = Canvas,
    onBackground = TextPrimary,
    surface = SurfaceLevel1,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceLevel2,
    onSurfaceVariant = TextSecondary,
    outline = BorderStrong,
    outlineVariant = BorderHairline,
    inverseSurface = Primary,
    inverseOnSurface = Canvas,
    inversePrimary = SurfaceLevel3,
    scrim = Color(0xFF000000),
    surfaceTint = Color.Transparent,
    surfaceBright = SurfaceLevel3,
    surfaceDim = Canvas,
    surfaceContainer = SurfaceLevel1,
    surfaceContainerHigh = SurfaceLevel2,
    surfaceContainerHighest = SurfaceLevel3,
    surfaceContainerLow = CodeSurface,
    surfaceContainerLowest = Canvas,
)

private val NeuralliteTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

private val NeuralliteShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

object NeuralliteColors {
    val canvas: Color = Canvas
    val surfaceLevel1: Color = SurfaceLevel1
    val surfaceLevel2: Color = SurfaceLevel2
    val surfaceLevel3: Color = SurfaceLevel3
    val codeSurface: Color = CodeSurface

    val borderHairline: Color = BorderHairline
    val borderStrong: Color = BorderStrong

    val textPrimary: Color = TextPrimary
    val textSecondary: Color = TextSecondary
    val textMuted: Color = TextMuted

    val primary: Color = Primary
    val onPrimary: Color = OnPrimary

    val emerald: Color = EmeraldStatus
    val emeraldContainer: Color = EmeraldContainer
    val emeraldBorder: Color = EmeraldBorder

    val amber: Color = AmberWarning
    val amberContainer: Color = AmberContainer
    val amberBorder: Color = AmberBorder

    val rose: Color = RoseError
    val roseContainer: Color = RoseContainer
    val roseBorder: Color = RoseBorder

    // Semantic aliases
    val background: Color = Canvas
    val surface: Color = SurfaceLevel1
    val surfaceVariant: Color = SurfaceLevel2
    val outline: Color = BorderStrong
    val outlineVariant: Color = BorderHairline
    val onBackground: Color = TextPrimary
    val onSurface: Color = TextPrimary
    val success: Color = EmeraldStatus
    val warning: Color = AmberWarning
    val error: Color = RoseError
}

object NeuralliteMono {
    val monoLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    )
    val monoMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )
    val monoSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
    )
    val monoLabel = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    )
}

object NeuralliteSpace {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
}

object NeuralliteMotion {
    const val FAST_MS = 150
    const val STANDARD_MS = 200
}

@Composable
fun NeuralliteTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NeuralliteDarkColorScheme,
        typography = NeuralliteTypography,
        shapes = NeuralliteShapes,
        content = content,
    )
}
