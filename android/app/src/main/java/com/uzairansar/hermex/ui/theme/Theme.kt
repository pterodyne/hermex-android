package com.uzairansar.hermex.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uzairansar.hermex.data.preferences.AppThemeMode
import dev.chrisbanes.haze.rememberHazeState
import androidx.core.view.WindowCompat
import com.uzairansar.hermex.data.preferences.SquarePalette
import com.uzairansar.hermex.data.preferences.CrtEffects
import com.uzairansar.hermex.data.preferences.SquareTypography
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.uzairansar.hermex.data.preferences.ThemeColors
import com.uzairansar.hermex.data.preferences.normalizeThemeHex
import com.uzairansar.hermex.ui.chat.readableMarkdownForeground

private const val HermexRootBackdropKey = "hermex-root-backdrop"
internal val LocalPhosphorGlow = staticCompositionLocalOf<Shadow?> { null }
internal val LocalTerminalPalette = staticCompositionLocalOf { false }

internal fun themeColorFromHex(hex: String?): Color? = normalizeThemeHex(hex)?.let {
    Color(0xFF000000 or it.drop(1).toLong(16))
}

private fun Modifier.crtScanlines(tint: Color, pitchDp: Float, customTint: Color?): Modifier = drawWithCache {
    val step = pitchDp.dp.toPx().coerceAtLeast(2f)
    val thickness = (step / 3f).coerceAtLeast(1f)
    val stripe = (customTint ?: lerp(Color.Black, tint, 0.5f)).copy(alpha = 0.26f)
    onDrawWithContent {
        drawContent()
        var y = 0f
        while (y + thickness <= size.height) {
            drawRect(stripe, Offset(0f, y), Size(size.width, thickness))
            y += step
        }
    }
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF6D6D72),
    tertiary = Color(0xFF34C759),
    background = Color(0xF5F4F7FA),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFF8FAFC),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFF2F2F7),
    onSurfaceVariant = Color(0xFF3C3C43),
    outline = Color(0x4A3C3C43),
    outlineVariant = Color(0x333C3C43),
    error = Color(0xFFFF3B30),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF98989D),
    tertiary = Color(0xFF30D158),
    background = Color.Black,
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF111214),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFFE5E5EA),
    outline = Color(0x5CEBEBF5),
    outlineVariant = Color(0x3DEBEBF5),
    error = Color(0xFFFF453A),
)

internal fun squareColorScheme(palette: SquarePalette, dark: Boolean, colors: ThemeColors = ThemeColors()): androidx.compose.material3.ColorScheme {
    val preset = presetColorScheme(palette, dark)
    val foreground = themeColorFromHex(colors.foreground)
    val background = themeColorFromHex(colors.background)
    if (foreground == null && background == null) return preset
    val bg = background ?: preset.background.copy(alpha = 1f)
    val preferred = foreground ?: preset.onSurface
    val text = readableThemeTint(preferred, bg)
    val raised = lerp(bg, text, 0.07f)
    val high = lerp(bg, text, 0.12f)
    val surfaceText = readableThemeTint(preferred, high)
    val ink = readableMarkdownForeground(bg, text)
    return preset.copy(
        background = bg, onBackground = text, surface = raised, onSurface = surfaceText,
        surfaceVariant = high, onSurfaceVariant = surfaceText,
        surfaceContainerLowest = bg, surfaceContainerLow = raised, surfaceContainer = raised,
        surfaceContainerHigh = high, surfaceContainerHighest = high, surfaceDim = bg, surfaceBright = high,
        primary = text, onPrimary = ink, secondary = text, onSecondary = ink,
        primaryContainer = high, onPrimaryContainer = surfaceText,
        secondaryContainer = high, onSecondaryContainer = surfaceText,
        surfaceTint = text, outline = surfaceText.copy(alpha = 0.60f),
        outlineVariant = surfaceText.copy(alpha = 0.28f),
        inverseSurface = text, inverseOnSurface = ink, inversePrimary = ink,
    )
}

private fun readableThemeTint(preferred: Color, background: Color): Color {
    val endpoint = readableMarkdownForeground(preferred, background)
    if (endpoint == preferred) return preferred
    // Move only as far toward the contrast endpoint as needed, preserving the tint.
    var low = 0f
    var high = 1f
    val bg = background.luminance()
    repeat(12) {
        val mid = (low + high) / 2f
        val fg = lerp(preferred, endpoint, mid).luminance()
        if ((maxOf(bg, fg) + .05f) / (minOf(bg, fg) + .05f) >= 4.5f) high = mid else low = mid
    }
    return lerp(preferred, endpoint, high)
}

private fun presetColorScheme(palette: SquarePalette, dark: Boolean): androidx.compose.material3.ColorScheme {
    val base = if (dark || palette.terminal) DarkColors else LightColors
    val accent = when (palette) {
        SquarePalette.AURORA -> if (dark) Color(0xFFB9A6FF) else Color(0xFF523490)
        SquarePalette.EMBER -> if (dark) Color(0xFFFFAF91) else Color(0xFF8F381C)
        SquarePalette.GLACIER -> if (dark) Color(0xFF8DDAEE) else Color(0xFF005667)
        SquarePalette.CLASSIC -> return base
        SquarePalette.TERMINAL -> Color(0xFF00FF00)
        SquarePalette.TERMINAL_AMBER -> Color(0xFFFFC266)
        SquarePalette.TERMINAL_WHITE -> Color(0xFFF1F5FA)
    }
    if (!palette.terminal) return base.copy(primary = accent, onPrimary = if (dark) Color.Black else Color.White)
    val raised = Color(0xFF101310)
    val high = Color(0xFF191D19)
    return base.copy(
        primary = accent, onPrimary = Color.Black, primaryContainer = high, onPrimaryContainer = accent,
        secondary = accent, onSecondary = Color.Black, secondaryContainer = high, onSecondaryContainer = accent,
        tertiary = accent, onTertiary = Color.Black, tertiaryContainer = high, onTertiaryContainer = accent,
        background = Color.Black, onBackground = accent, surface = raised, onSurface = accent,
        surfaceVariant = high, onSurfaceVariant = accent, surfaceTint = accent,
        surfaceDim = Color.Black, surfaceBright = high, surfaceContainerLowest = Color.Black,
        surfaceContainerLow = raised, surfaceContainer = raised, surfaceContainerHigh = high,
        surfaceContainerHighest = high, inverseSurface = accent, inverseOnSurface = Color.Black,
        inversePrimary = Color.Black, outline = accent.copy(alpha = 0.60f),
        outlineVariant = accent.copy(alpha = 0.28f),
    )
}

private val HermexTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.sp,
    ),
)

private val HermexShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
)

@Composable
fun HermexDarkContent(content: @Composable () -> Unit) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }
    MaterialTheme(
        colorScheme = DarkColors,
        typography = HermexTypography,
        shapes = HermexShapes,
    ) {
        CompositionLocalProvider(
            LocalHermexSurfaceTokens provides DarkHermexSurfaceTokens,
            content = content,
        )
    }
}

@Composable
fun HermexTheme(
    themeMode: AppThemeMode = AppThemeMode.System,
    palette: SquarePalette = SquarePalette.AURORA,
    crtEffects: CrtEffects = CrtEffects(),
    fontSettings: SquareTypography = SquareTypography(),
    colors: ThemeColors = ThemeColors(),
    content: @Composable () -> Unit,
) {
    val darkTheme = palette.terminal || when (themeMode) {
        AppThemeMode.System -> isSystemInDarkTheme()
        AppThemeMode.Light -> false
        AppThemeMode.Dark -> true
    }
    // Haze's legacy RenderScript path can lag on scrolling screens; Android 12+ uses RenderEffect.
    val hazeState = rememberHazeState(blurEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
    val scheme = squareColorScheme(palette, darkTheme, colors)
    val customSurface = colors.foreground != null || colors.background != null
    val darkSurface = scheme.background.luminance() < 0.179f
    val baseTokens = if (darkSurface) DarkHermexSurfaceTokens else LightHermexSurfaceTokens
    val surfaceTokens = if (customSurface) baseTokens.copy(
        background = scheme.background, base = scheme.surface, raised = scheme.surfaceContainerHigh,
        floating = scheme.surfaceContainerHighest, glassTint = scheme.surface.copy(alpha = 0.40f),
    ) else baseTokens
    val view = LocalView.current

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.Transparent.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = Color.Transparent.toArgb()
        }
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkSurface
            isAppearanceLightNavigationBars = !darkSurface
        }
    }

    val glowRadius = with(LocalDensity.current) { crtEffects.glowRadiusDp.dp.toPx() }
    val glow = if (glowRadius > 0f) {
        Shadow(scheme.onSurface.copy(alpha = crtEffects.glowOpacity), blurRadius = glowRadius)
    } else null
    val font = fontSettings.font.resolve(palette.terminal)
    val scale = fontSettings.size.factor
    val typography = remember(font, scale, glow) {
        val family = font.composeFamily()

        fun TextStyle.adapt() = copy(
            fontFamily = family,
            fontSize = if (fontSize.isSp) (fontSize.value * scale).sp else fontSize,
            lineHeight = if (lineHeight.isSp) (lineHeight.value * scale).sp else lineHeight,
            shadow = glow,
        )
        HermexTypography.copy(
            displayLarge = HermexTypography.displayLarge.adapt(), displayMedium = HermexTypography.displayMedium.adapt(),
            displaySmall = HermexTypography.displaySmall.adapt(), headlineLarge = HermexTypography.headlineLarge.adapt(),
            headlineMedium = HermexTypography.headlineMedium.adapt(), headlineSmall = HermexTypography.headlineSmall.adapt(),
            titleLarge = HermexTypography.titleLarge.adapt(), titleMedium = HermexTypography.titleMedium.adapt(),
            titleSmall = HermexTypography.titleSmall.adapt(), labelLarge = HermexTypography.labelLarge.adapt(),
            labelMedium = HermexTypography.labelMedium.adapt(), labelSmall = HermexTypography.labelSmall.adapt(),
            bodyLarge = HermexTypography.bodyLarge.adapt(), bodyMedium = HermexTypography.bodyMedium.adapt(),
            bodySmall = HermexTypography.bodySmall.adapt(),
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
        shapes = HermexShapes,
    ) {
        CompositionLocalProvider(
            LocalHermexHazeState provides hazeState,
            LocalHermexSurfaceTokens provides surfaceTokens,
            LocalPhosphorGlow provides glow,
            LocalTerminalPalette provides palette.terminal,
            LocalSquareFont provides font,
            LocalSquareFontScale provides scale,
        ) {
            Box(modifier = Modifier.fillMaxSize().then(
                if (crtEffects.scanlineScale > 0) {
                    Modifier.crtScanlines(scheme.onSurface, crtEffects.scanlinePitchDp, themeColorFromHex(colors.interlace))
                } else Modifier,
            )) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hermexHazeSource(key = HermexRootBackdropKey)
                        .background(hermexBackgroundColor()),
                )
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    content = content,
                )
            }
        }
    }
}
