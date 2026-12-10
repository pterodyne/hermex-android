package com.hermex.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.hermex.android.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermex.android.core.storage.HeaderLogoColor
import com.hermex.android.core.storage.HermexThemeMode
import com.hermex.android.core.storage.HermexThemeStyle

object HermexColors {
    val HermesGold = Color(0xFFFFD700)
    val AccentBlueDark = Color(0xFF0A84FF)
    val AccentBlueLight = Color(0xFF007AFF)
    val SuccessDark = Color(0xFF30D158)
    val SuccessLight = Color(0xFF34C759)
    val WarningDark = Color(0xFFFF9F0A)
    val WarningLight = Color(0xFFFF9500)
    val ErrorDark = Color(0xFFFF453A)
    val ErrorLight = Color(0xFFFF3B30)
    val DarkBackground = Color(0xFF000000)
    val DarkSecondaryBackground = Color(0xFF1C1C1E)
    val DarkSurfaceLow = Color(0xFF141416)
    val DarkSurfaceHigh = Color(0xFF242426)
    val DarkSurfaceHighest = Color(0xFF2C2C2E)
    val DarkLabel = Color(0xFFFFFFFF)
    val DarkSecondaryLabel = Color(0xFF98989F)
    val DarkTertiaryLabel = Color(0xFF636366)
    val LightTertiaryLabel = Color(0xFFC4C4C6)
    val DarkSeparator = Color(0xFF38383A)
    val UserBubbleDark = Color(0xFF48484A)
}

/** Mirrors the design system's `tokens/typography.css` scale (itself mirrored from the iOS app's
 * Dynamic Type-inspired `Type.kt`) -- sizes/weights/line-heights only, no custom font family, so
 * this still resolves to the platform system font (Roboto) exactly like the Material3 default it
 * replaces. Only the 11 slots the token file actually defines are overridden; `displayLarge/
 * Medium/Small` (unused by this dense, mobile-first UI) keep Material3's stock defaults. */
private val HermexTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 37.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 13.sp),
)

object HermexRadii {
    val Accessory = 10.dp
    val Tool = 9.dp
    val Cell = 12.dp
    val SettingsCard = 18.dp
    val Dialog = 20.dp
    val Bubble = 20.dp
    val Composer = 22.dp
    val Code = 24.dp
}

/** Common spacing scale for new/restyled layouts. Existing screens keep their inline dp values
 * until they're touched by a restyle pass; this isn't meant to force a retrofit. */
object HermexSpacing {
    val XS = 4.dp
    val SM = 8.dp
    val MD = 12.dp
    val LG = 16.dp
    val XL = 24.dp
    val XXL = 32.dp
}

// Kept for the legacy Settings header-color option. It is not the primary action/accent color.
internal val HermexRed = Color(0xFFE0473C)

private val HeaderLogoBlue = Color(0xFF4A90D9)
private val HeaderLogoPurple = Color(0xFF9B59B6)
private val HeaderLogoGreen = Color(0xFF4CAF50)
private val HeaderLogoOrange = Color(0xFFFF9800)
private val HeaderLogoPink = Color(0xFFE91E8C)
private val HeaderLogoMono = Color(0xFF9E9E9E)

/** Resolves a [HeaderLogoColor] to an actual paintable [Color]. [HeaderLogoColor.DEFAULT] must
 * stay a `@Composable` read of the current title color (not a fixed constant) so it exactly
 * preserves today's appearance in both light and dark mode, rather than hardcoding one of them. */
@Composable
fun HeaderLogoColor.toComposeColor(): Color {
    val color = when (this) {
        HeaderLogoColor.DEFAULT -> MaterialTheme.colorScheme.onSurface
        HeaderLogoColor.BLUE -> HeaderLogoBlue
        HeaderLogoColor.PURPLE -> HeaderLogoPurple
        HeaderLogoColor.GREEN -> HeaderLogoGreen
        HeaderLogoColor.ORANGE -> HeaderLogoOrange
        HeaderLogoColor.RED -> HermexRed
        HeaderLogoColor.PINK -> HeaderLogoPink
        HeaderLogoColor.MONO -> HeaderLogoMono
    }
    return if (this != HeaderLogoColor.DEFAULT && LocalHermexDarkTheme.current) {
        lerp(color, Color.White, 0.28f)
    } else color
}

private val DarkColors = darkColorScheme(
    // Primary/accent actions use the brand gold, black content for contrast.
    primary = HermexColors.HermesGold,
    onPrimary = Color.Black,
    primaryContainer = HermexColors.UserBubbleDark,
    onPrimaryContainer = HermexColors.DarkLabel,
    secondary = HermexColors.AccentBlueDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF0A2E52),
    onSecondaryContainer = Color(0xFFB8D8FF),
    background = HermexColors.DarkBackground,
    onBackground = HermexColors.DarkLabel,
    surface = HermexColors.DarkSecondaryBackground,
    onSurface = HermexColors.DarkLabel,
    surfaceVariant = HermexColors.DarkSurfaceHighest,
    onSurfaceVariant = HermexColors.DarkSecondaryLabel,
    surfaceContainerLowest = HermexColors.DarkBackground,
    surfaceContainerLow = HermexColors.DarkSurfaceLow,
    surfaceContainer = HermexColors.DarkSecondaryBackground,
    surfaceContainerHigh = HermexColors.DarkSurfaceHigh,
    surfaceContainerHighest = HermexColors.DarkSurfaceHighest,
    outline = HermexColors.DarkSeparator,
    outlineVariant = Color(0xFF2C2C2E),
    error = HermexColors.ErrorDark,
    errorContainer = Color(0xFF3A1210),
    onErrorContainer = Color(0xFFFFB3AD),
)

private val LightColors = lightColorScheme(
    primary = HermexColors.HermesGold,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFFF2F2F7),
    onPrimaryContainer = Color.Black,
    secondary = HermexColors.AccentBlueLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0EEFF),
    onSecondaryContainer = Color(0xFF00325C),
    background = Color.White,
    onBackground = Color.Black,
    surface = Color(0xFFF2F2F7),
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFE5E5EA),
    onSurfaceVariant = Color(0xFF8A8A8E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F7FA),
    surfaceContainer = Color(0xFFF2F2F7),
    surfaceContainerHigh = Color(0xFFECECF1),
    surfaceContainerHighest = Color(0xFFE5E5EA),
    outline = Color(0xFFC6C6C8),
    outlineVariant = Color(0xFFE5E5EA),
    error = HermexColors.ErrorLight,
    errorContainer = Color(0xFFFFE9E7),
    onErrorContainer = Color(0xFF7F1D16),
)

// --- Theme registry ---------------------------------------------------------------
//
// Each entry pairs a light and a dark scheme for one visual identity. [DarkColors] and
// [LightColors] above are the CLASSIC identity (kept as top-level vals because other code,
// e.g. header-color resolution, references them directly). TERMINAL reuses no classic slots:
// phosphor green on near-black in dark mode, dark green on mint paper in light mode.

private val TerminalPhosphor = Color(0xFF3DFF78)
private val TerminalText = Color(0xFF00FF00)
private val TerminalSurface = Color(0xFF0A120C)
private val TerminalSurfaceHigh = Color(0xFF142018)
private val TerminalSurfaceHighest = Color(0xFF1B2B20)
private val TerminalOutline = Color(0xFF22442C)

private val TerminalDarkColors = darkColorScheme(
    primary = TerminalPhosphor,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF0E3B1E),
    onPrimaryContainer = TerminalText,
    secondary = Color(0xFF66FFAA),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF123B26),
    onSecondaryContainer = Color(0xFFC2FFDC),
    tertiary = Color(0xFF9CFFB2),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF1B4028),
    onTertiaryContainer = Color(0xFFD2FFE2),
    background = Color(0xFF000000),
    onBackground = TerminalText,
    surface = TerminalSurface,
    onSurface = TerminalText,
    surfaceVariant = TerminalSurfaceHighest,
    onSurfaceVariant = TerminalText,
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF050B06),
    surfaceContainer = TerminalSurface,
    surfaceContainerHigh = TerminalSurfaceHigh,
    surfaceContainerHighest = TerminalSurfaceHighest,
    outline = TerminalOutline,
    outlineVariant = Color(0xFF12281A),
    error = Color(0xFFFF6B5E),
    errorContainer = Color(0xFF3A1210),
    onErrorContainer = Color(0xFFFFB3AD),
)

private val TerminalLightColors = lightColorScheme(
    primary = Color(0xFF0A7A2F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD4F5DC),
    onPrimaryContainer = Color(0xFF00210B),
    secondary = Color(0xFF2E7D4F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8F3E0),
    onSecondaryContainer = Color(0xFF06210F),
    tertiary = Color(0xFF3E8055),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDFF5E5),
    onTertiaryContainer = Color(0xFF0C2113),
    background = Color(0xFFF4FFF2),
    onBackground = Color(0xFF10301A),
    surface = Color(0xFFEAF7E8),
    onSurface = Color(0xFF10301A),
    surfaceVariant = Color(0xFFDCEBDD),
    onSurfaceVariant = Color(0xFF4A6B54),
    surfaceContainerLowest = Color(0xFFF9FFF6),
    surfaceContainerLow = Color(0xFFF4FFF2),
    surfaceContainer = Color(0xFFEAF7E8),
    surfaceContainerHigh = Color(0xFFE4F1E1),
    surfaceContainerHighest = Color(0xFFDCEBDD),
    outline = Color(0xFFB9D6BF),
    outlineVariant = Color(0xFFD6EBD9),
    error = Color(0xFFBA1A10),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

/** One visual identity: a display name plus its light/dark schemes and (optionally) a
 * monospace typography override. New themes are added here and to [HermexThemeStyle]. */
data class HermexThemeDef(
    val displayName: String,
    val light: ColorScheme,
    val dark: ColorScheme,
    val typography: Typography = HermexTypography,
)

private val TerminalFont = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
)

private val TerminalTypography = Typography(
    headlineLarge = TextStyle(fontFamily = TerminalFont, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 35.sp),
    headlineMedium = TextStyle(fontFamily = TerminalFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = TerminalFont, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = TerminalFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp),
    titleSmall = TextStyle(fontFamily = TerminalFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontFamily = TerminalFont, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontFamily = TerminalFont, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    bodySmall = TextStyle(fontFamily = TerminalFont, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = TerminalFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = TerminalFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 15.sp),
    labelSmall = TextStyle(fontFamily = TerminalFont, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 13.sp),
)

private fun themedPalette(base: ColorScheme, background: Long, foreground: Long, accent: Long, onAccent: Long, secondary: Long): ColorScheme {
    val ground = Color(background)
    val ink = Color(foreground)
    val primary = Color(accent)
    val secondaryAccent = Color(secondary)
    fun tint(fraction: Float) = lerp(ground, primary, fraction)
    return base.copy(
        background = ground, onBackground = ink, surface = tint(0.04f), onSurface = ink,
        surfaceVariant = tint(0.12f), onSurfaceVariant = lerp(ink, ground, 0.23f),
        surfaceContainerLowest = ground, surfaceContainerLow = tint(0.03f),
        surfaceContainer = tint(0.06f), surfaceContainerHigh = tint(0.09f), surfaceContainerHighest = tint(0.13f),
        primary = primary, onPrimary = Color(onAccent), primaryContainer = tint(0.17f), onPrimaryContainer = ink,
        secondary = secondaryAccent, onSecondary = Color(onAccent),
        secondaryContainer = lerp(ground, secondaryAccent, 0.15f), onSecondaryContainer = ink,
        tertiary = secondaryAccent, onTertiary = Color(onAccent),
        tertiaryContainer = lerp(ground, secondaryAccent, 0.18f), onTertiaryContainer = ink,
        surfaceTint = primary, outline = lerp(ink, ground, 0.50f), outlineVariant = tint(0.22f),
        inverseSurface = ink, inverseOnSurface = ground,
    )
}

val HermexThemes: Map<HermexThemeStyle, HermexThemeDef> = mapOf(
    HermexThemeStyle.AURORA to HermexThemeDef(
        "Aurora",
        themedPalette(LightColors, 0xFFF5F3FF, 0xFF211839, 0xFF51349D, 0xFFFFFFFF, 0xFF006451),
        themedPalette(DarkColors, 0xFF141021, 0xFFF2EBFF, 0xFFCDB5FF, 0xFF23143D, 0xFF75E4C0),
    ),
    HermexThemeStyle.EMBER to HermexThemeDef(
        "Ember",
        themedPalette(LightColors, 0xFFFFF3E5, 0xFF362014, 0xFF8B3E21, 0xFFFFFFFF, 0xFF805200),
        themedPalette(DarkColors, 0xFF211411, 0xFFFFE9D5, 0xFFFFB288, 0xFF351709, 0xFFF0CF79),
    ),
    HermexThemeStyle.GLACIER to HermexThemeDef(
        "Glacier",
        themedPalette(LightColors, 0xFFEDF7FB, 0xFF112D3A, 0xFF075B7D, 0xFFFFFFFF, 0xFF315998),
        themedPalette(DarkColors, 0xFF101C27, 0xFFE5F5FF, 0xFF8DDCFA, 0xFF0F2938, 0xFFB7C5FF),
    ),
    HermexThemeStyle.CLASSIC to HermexThemeDef(
        displayName = HermexThemeStyle.CLASSIC.displayName,
        light = LightColors,
        dark = DarkColors,
    ),
    HermexThemeStyle.TERMINAL_AMBER to HermexThemeDef(
        "Terminal Amber",
        themedPalette(TerminalLightColors, 0xFFFFF7E7, 0xFF422A0A, 0xFF855000, 0xFFFFFFFF, 0xFF70411A),
        themedPalette(TerminalDarkColors, 0xFF000000, 0xFFFFC266, 0xFFFFB74D, 0xFF231300, 0xFFFFD892),
        TerminalTypography,
    ),
    HermexThemeStyle.TERMINAL_WHITE to HermexThemeDef(
        "Terminal White",
        themedPalette(TerminalLightColors, 0xFFF5F6F8, 0xFF20262B, 0xFF465562, 0xFFFFFFFF, 0xFF445163),
        themedPalette(TerminalDarkColors, 0xFF000000, 0xFFF1F5FA, 0xFFE4EFFA, 0xFF171C22, 0xFFC4D0DC),
        TerminalTypography,
    ),
    HermexThemeStyle.TERMINAL to HermexThemeDef(
        displayName = HermexThemeStyle.TERMINAL.displayName,
        light = TerminalLightColors,
        dark = TerminalDarkColors,
        typography = TerminalTypography,
    ),
)

/** Paint the bands after the app content. A green-tinted band is visible even over pure black. */
private fun Modifier.crtScanlines(darkTheme: Boolean, phosphor: Color): Modifier = drawWithCache {
    val step = 4.dp.roundToPx().coerceAtLeast(2)
    val thickness = 1.dp.roundToPx().coerceIn(1, step - 1)
    val bands = Path().apply {
        var y = 0
        while (y < size.height) {
            addRect(Rect(0f, y.toFloat(), size.width, minOf(y + thickness.toFloat(), size.height)))
            y += step
        }
    }
    val tint = if (darkTheme) phosphor.copy(alpha = 0.19f)
        else phosphor.copy(alpha = 0.14f)
    onDrawWithContent {
        drawContent()
        drawPath(bands, tint)
    }
}

internal val LocalPhosphorShadow = staticCompositionLocalOf<Shadow?> { null }

private fun Typography.withPhosphor(shadow: Shadow): Typography = copy(
    headlineLarge = headlineLarge.copy(shadow = shadow),
    headlineMedium = headlineMedium.copy(shadow = shadow),
    titleLarge = titleLarge.copy(shadow = shadow),
    titleMedium = titleMedium.copy(shadow = shadow),
    titleSmall = titleSmall.copy(shadow = shadow),
    bodyLarge = bodyLarge.copy(shadow = shadow),
    bodyMedium = bodyMedium.copy(shadow = shadow),
    bodySmall = bodySmall.copy(shadow = shadow),
    labelLarge = labelLarge.copy(shadow = shadow),
    labelMedium = labelMedium.copy(shadow = shadow),
    labelSmall = labelSmall.copy(shadow = shadow),
)

val LocalHermexThemeStyle = staticCompositionLocalOf { HermexThemeStyle.AURORA }

val LocalHermexDarkTheme = staticCompositionLocalOf { false }

@Composable
fun HermexTheme(
    style: HermexThemeStyle = HermexThemeStyle.AURORA,
    themeMode: HermexThemeMode = HermexThemeMode.SYSTEM,
    scanlines: Boolean = false,
    phosphorGlow: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        HermexThemeMode.SYSTEM -> isSystemInDarkTheme()
        HermexThemeMode.LIGHT -> false
        HermexThemeMode.DARK -> true
    }
    val def = HermexThemes.getValue(style)
    val scheme = if (darkTheme) def.dark else def.light
    val blur = with(LocalDensity.current) { 2.dp.toPx() }
    val shadow = if (phosphorGlow && style.isTerminal) {
        Shadow(scheme.primary.copy(alpha = if (darkTheme) 0.46f else 0.25f), blurRadius = blur)
    } else null
    val typography = remember(def, shadow) { shadow?.let(def.typography::withPhosphor) ?: def.typography }
    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
    ) {
        CompositionLocalProvider(
            LocalHermexDarkTheme provides darkTheme,
            LocalHermexThemeStyle provides style,
            LocalPhosphorShadow provides shadow,
        ) {
            val overlay = if (scanlines && style.isTerminal) {
                Modifier.crtScanlines(darkTheme, scheme.primary)
            } else Modifier
            Box(modifier = Modifier.fillMaxSize().then(overlay)) { content() }
        }
    }
}
