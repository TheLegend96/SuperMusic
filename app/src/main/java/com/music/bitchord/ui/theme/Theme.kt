package com.music.bitchord.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppFont
import com.music.bitchord.data.settings.FontTrackingMode
import com.music.bitchord.data.settings.HeaderFont
import com.music.bitchord.data.settings.HeaderWeightMode

// Replay's rank highlight red kept for dedicated chart accents.
val AccentRed = Color(0xFFFA2D48)

private val DarkColors = darkColorScheme(
    primary = VibeTokens.NeonViolet,
    onPrimary = VibeTokens.OnNeonViolet,
    background = VibeTokens.ObsidianVoid,
    onBackground = Color.White,
    surface = VibeTokens.ObsidianSurface,
    onSurface = Color.White,
    surfaceVariant = VibeTokens.ObsidianSurfaceVariant,
    onSurfaceVariant = VibeTokens.ObsidianMutedText,
    outline = VibeTokens.ObsidianOutline,
)

private val LightColors = lightColorScheme(
    primary = VibeTokens.DeepViolet,
    onPrimary = Color.White,
    background = VibeTokens.StudioBackground,
    onBackground = Color(0xFF0E0A1A),
    surface = VibeTokens.StudioSurface,
    onSurface = Color(0xFF0E0A1A),
    surfaceVariant = VibeTokens.StudioSurfaceVariant,
    onSurfaceVariant = VibeTokens.StudioMutedText,
    outline = VibeTokens.StudioOutline,
)

/**
 * SF Pro Display balanced cut: shifts each logical weight one step lighter to match
 * Apple Music's clean typographic hierarchy across weights.
 */
val SFProDisplay = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.W400),
    Font(R.font.sf_pro_display_regular, FontWeight.W500),
    Font(R.font.sf_pro_display_medium, FontWeight.W600),
    Font(R.font.sf_pro_display_semibold, FontWeight.W700),
    Font(R.font.sf_pro_display_bold, FontWeight.W800),
)

/** SF Pro Display legacy tight cut with full weight steps including Heavy. */
val SFProDisplayLegacy = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.W400),
    Font(R.font.sf_pro_display_medium, FontWeight.W500),
    Font(R.font.sf_pro_display_semibold, FontWeight.W600),
    Font(R.font.sf_pro_display_bold, FontWeight.W700),
    Font(R.font.sf_pro_display_heavy, FontWeight.W800),
)

/** Geist Sans: geometric neo-grotesque with crisp tabular figures. */
val GeistFontFamily = FontFamily(
    Font(R.font.geist_regular, FontWeight.W400),
    Font(R.font.geist_medium, FontWeight.W500),
    Font(R.font.geist_semibold, FontWeight.W600),
    Font(R.font.geist_bold, FontWeight.W700),
    Font(R.font.geist_black, FontWeight.W800),
    Font(R.font.geist_black, FontWeight.W900),
)

/** Satoshi: clean modernist geometric sans. */
val SatoshiFontFamily = FontFamily(
    Font(R.font.satoshi_regular, FontWeight.W400),
    Font(R.font.satoshi_medium, FontWeight.W500),
    Font(R.font.satoshi_bold, FontWeight.W600),
    Font(R.font.satoshi_bold, FontWeight.W700),
    Font(R.font.satoshi_black, FontWeight.W800),
    Font(R.font.satoshi_black, FontWeight.W900),
)

@OptIn(ExperimentalTextApi::class)
val AnekLatinFontFamily = FontFamily(
    Font(
        resId = R.font.anek_latin,
        weight = FontWeight.W400,
        variationSettings = FontVariation.Settings(FontVariation.weight(400), FontVariation.Setting("wdth", 100f)),
    ),
    Font(
        resId = R.font.anek_latin,
        weight = FontWeight.W500,
        variationSettings = FontVariation.Settings(FontVariation.weight(500), FontVariation.Setting("wdth", 100f)),
    ),
    Font(
        resId = R.font.anek_latin,
        weight = FontWeight.W600,
        variationSettings = FontVariation.Settings(FontVariation.weight(600), FontVariation.Setting("wdth", 102f)),
    ),
    Font(
        resId = R.font.anek_latin,
        weight = FontWeight.W700,
        variationSettings = FontVariation.Settings(FontVariation.weight(700), FontVariation.Setting("wdth", 104f)),
    ),
    Font(
        resId = R.font.anek_latin,
        weight = FontWeight.W800,
        variationSettings = FontVariation.Settings(FontVariation.weight(800), FontVariation.Setting("wdth", 106f)),
    ),
)

/** Expressive expanded display variant of Anek Latin suited for screen titles and headings. */
@OptIn(ExperimentalTextApi::class)
val AnekLatinWideFontFamily = FontFamily(
    Font(
        resId = R.font.anek_latin,
        weight = FontWeight.W400,
        variationSettings = FontVariation.Settings(FontVariation.weight(450), FontVariation.Setting("wdth", 114f)),
    ),
    Font(
        resId = R.font.anek_latin,
        weight = FontWeight.W500,
        variationSettings = FontVariation.Settings(FontVariation.weight(520), FontVariation.Setting("wdth", 114f)),
    ),
    Font(
        resId = R.font.anek_latin,
        weight = FontWeight.W600,
        variationSettings = FontVariation.Settings(FontVariation.weight(620), FontVariation.Setting("wdth", 116f)),
    ),
    Font(
        resId = R.font.anek_latin,
        weight = FontWeight.W700,
        variationSettings = FontVariation.Settings(FontVariation.weight(720), FontVariation.Setting("wdth", 118f)),
    ),
    Font(
        resId = R.font.anek_latin,
        weight = FontWeight.W800,
        variationSettings = FontVariation.Settings(FontVariation.weight(800), FontVariation.Setting("wdth", 120f)),
    ),
)

private val BaseBalancedTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 34.sp, letterSpacing = (-0.5).sp),
    displayMedium = TextStyle(fontWeight = FontWeight.W800, fontSize = 28.sp, letterSpacing = (-0.4).sp),
    displaySmall = TextStyle(fontWeight = FontWeight.W700, fontSize = 24.sp, letterSpacing = (-0.3).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 30.sp, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 22.sp, letterSpacing = (-0.25).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.W700, fontSize = 20.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 20.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 16.sp, letterSpacing = 0.05.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 14.sp, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.W400, fontSize = 16.sp, letterSpacing = 0.2.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.W400, fontSize = 14.sp, letterSpacing = 0.3.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.W400, fontSize = 12.sp, letterSpacing = 0.3.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.W600, fontSize = 14.sp, letterSpacing = 0.15.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 12.sp, letterSpacing = 0.25.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 11.sp, letterSpacing = 0.3.sp),
)

private val BaseLegacyTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 34.sp, letterSpacing = (-0.8).sp),
    displayMedium = TextStyle(fontWeight = FontWeight.W800, fontSize = 28.sp, letterSpacing = (-0.6).sp),
    displaySmall = TextStyle(fontWeight = FontWeight.W700, fontSize = 24.sp, letterSpacing = (-0.45).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 30.sp, letterSpacing = (-0.7).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 22.sp, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.W700, fontSize = 20.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.W700, fontSize = 20.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 16.sp, letterSpacing = (-0.2).sp),
    titleSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 14.sp, letterSpacing = (-0.1).sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.W400, fontSize = 16.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.W400, fontSize = 14.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.W400, fontSize = 12.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.W600, fontSize = 14.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 12.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 11.sp),
)

fun resolveBodyFontFamily(
    font: AppFont,
    customDeviceFamily: FontFamily? = null,
): FontFamily = when (font) {
    AppFont.DEFAULT -> SFProDisplay
    AppFont.LEGACY -> SFProDisplayLegacy
    AppFont.GEIST -> GeistFontFamily
    AppFont.SATOSHI -> SatoshiFontFamily
    AppFont.ANEK_LATIN -> AnekLatinFontFamily
    AppFont.SYSTEM_DEFAULT -> FontFamily.Default
    AppFont.SYSTEM_SERIF -> FontFamily.Serif
    AppFont.SYSTEM_MONO -> FontFamily.Monospace
    AppFont.DEVICE -> customDeviceFamily ?: FontFamily.Default
}

fun resolveHeaderFontFamily(
    headerFont: HeaderFont,
    bodyFamily: FontFamily,
    customHeaderDeviceFamily: FontFamily? = null,
): FontFamily = when (headerFont) {
    HeaderFont.MATCH_BODY -> bodyFamily
    HeaderFont.ANEK_LATIN -> AnekLatinFontFamily
    HeaderFont.ANEK_LATIN_WIDE -> AnekLatinWideFontFamily
    HeaderFont.GEIST -> GeistFontFamily
    HeaderFont.SATOSHI -> SatoshiFontFamily
    HeaderFont.SF_PRO -> SFProDisplay
    HeaderFont.SYSTEM_DEFAULT -> FontFamily.Default
    HeaderFont.SYSTEM_SERIF -> FontFamily.Serif
    HeaderFont.SYSTEM_MONO -> FontFamily.Monospace
    HeaderFont.DEVICE -> customHeaderDeviceFamily ?: bodyFamily
}

/** Builds a complete Material 3 [Typography] combining independent header/body families, scale, tracking, and header weight. */
fun buildVibeTypography(
    bodyFontFamily: FontFamily,
    headerFontFamily: FontFamily = bodyFontFamily,
    legacyTightScale: Boolean = false,
    fontScale: Float = 1.0f,
    trackingMode: FontTrackingMode = FontTrackingMode.BALANCED,
    headerWeightMode: HeaderWeightMode = HeaderWeightMode.BALANCED,
): Typography {
    val base = if (legacyTightScale) BaseLegacyTypography else BaseBalancedTypography
    val safeScale = fontScale.coerceIn(0.85f, 1.15f)
    val baseDelta = trackingMode.spDeltaAt16sp

    fun TextStyle.tuned(family: FontFamily, isHeader: Boolean): TextStyle {
        val currentSizeSp = if (fontSize != TextUnit.Unspecified) fontSize.value else 14f
        val newSize = (currentSizeSp * safeScale).sp
        val baseTrackingSp = if (letterSpacing != TextUnit.Unspecified) letterSpacing.value else 0f
        val proportionalDelta = baseDelta * (currentSizeSp / 16f)
        val baseWeight = fontWeight?.weight ?: if (isHeader) 700 else 400
        val adjustedWeight = if (isHeader) {
            FontWeight((baseWeight + headerWeightMode.weightDelta).coerceIn(300, 900))
        } else {
            FontWeight(baseWeight)
        }
        return copy(
            fontFamily = family,
            fontSize = newSize,
            fontWeight = adjustedWeight,
            letterSpacing = (baseTrackingSp + proportionalDelta).sp,
        )
    }

    return Typography(
        displayLarge = base.displayLarge.tuned(headerFontFamily, isHeader = true),
        displayMedium = base.displayMedium.tuned(headerFontFamily, isHeader = true),
        displaySmall = base.displaySmall.tuned(headerFontFamily, isHeader = true),
        headlineLarge = base.headlineLarge.tuned(headerFontFamily, isHeader = true),
        headlineMedium = base.headlineMedium.tuned(headerFontFamily, isHeader = true),
        headlineSmall = base.headlineSmall.tuned(headerFontFamily, isHeader = true),
        titleLarge = base.titleLarge.tuned(headerFontFamily, isHeader = true),
        titleMedium = base.titleMedium.tuned(bodyFontFamily, isHeader = false),
        titleSmall = base.titleSmall.tuned(bodyFontFamily, isHeader = false),
        bodyLarge = base.bodyLarge.tuned(bodyFontFamily, isHeader = false),
        bodyMedium = base.bodyMedium.tuned(bodyFontFamily, isHeader = false),
        bodySmall = base.bodySmall.tuned(bodyFontFamily, isHeader = false),
        labelLarge = base.labelLarge.tuned(bodyFontFamily, isHeader = false),
        labelMedium = base.labelMedium.tuned(bodyFontFamily, isHeader = false),
        labelSmall = base.labelSmall.tuned(bodyFontFamily, isHeader = false),
    )
}

@Composable
fun BitChordTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    font: AppFont = AppFont.DEFAULT,
    customFontPath: String? = null,
    headerFont: HeaderFont = HeaderFont.MATCH_BODY,
    customHeaderFontPath: String? = null,
    fontScale: Float = 1.0f,
    trackingMode: FontTrackingMode = FontTrackingMode.BALANCED,
    headerWeightMode: HeaderWeightMode = HeaderWeightMode.BALANCED,
    content: @Composable () -> Unit,
) {
    val catalogVersion by DeviceSystemFonts.catalogVersion.collectAsStateWithLifecycle()
    LaunchedEffect(font, headerFont) {
        if ((font == AppFont.DEVICE || headerFont == HeaderFont.DEVICE) && DeviceSystemFonts.cachedSnapshot() == null) {
            DeviceSystemFonts.discover()
        }
    }
    val bodyDeviceFamily = remember(font, customFontPath, catalogVersion) {
        if (font == AppFont.DEVICE && !customFontPath.isNullOrBlank()) {
            DeviceSystemFonts.resolveForPath(customFontPath)
        } else {
            null
        }
    }
    val headerDeviceFamily = remember(headerFont, customHeaderFontPath, catalogVersion) {
        if (headerFont == HeaderFont.DEVICE && !customHeaderFontPath.isNullOrBlank()) {
            DeviceSystemFonts.resolveForPath(customHeaderFontPath)
        } else {
            null
        }
    }
    val typography = remember(
        font,
        bodyDeviceFamily,
        headerFont,
        headerDeviceFamily,
        fontScale,
        trackingMode,
        headerWeightMode,
    ) {
        val bodyFamily = resolveBodyFontFamily(font, bodyDeviceFamily)
        val headerFamily = resolveHeaderFontFamily(headerFont, bodyFamily, headerDeviceFamily)
        buildVibeTypography(
            bodyFontFamily = bodyFamily,
            headerFontFamily = headerFamily,
            legacyTightScale = font == AppFont.LEGACY,
            fontScale = fontScale,
            trackingMode = trackingMode,
            headerWeightMode = headerWeightMode,
        )
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = typography,
        content = content,
    )
}

/**
 * Draws the status and navigation bar glyphs dark or light.
 * Passes an explicit [dark] flag so in-app theme overrides always stay legible.
 */
@Composable
fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = findWindow(view) ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }
}
