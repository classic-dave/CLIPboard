package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

val DmSansFamily = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold)
)

val MarkerFamily = FontFamily(
    Font(R.font.sriracha, FontWeight.Normal)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

@Immutable
data class ClipboardPalette(
    val isDark: Boolean,
    val bg: Color,
    val boardA: Color,
    val boardB: Color,
    val boardEdge: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val surfaceRecessed: Color,
    val surfaceRecessedDeep: Color,
    val surfaceStrong: Color,
    val text: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val border: Color,
    val borderStrong: Color,
    val borderRecessed: Color,
    val accent: Color,
    val accentFg: Color,
    val highlight: Color,
    val highlightSoft: Color,
    val markerInk: Color,
    val danger: Color,
    val dangerSoft: Color,
    val ok: Color,
    val okSoft: Color,
    val clipHi: Color,
    val clipMid: Color,
    val clipLo: Color,
    val clipEdge: Color,
    val activeClipText: Color,
    val tabInactiveText: Color,
    val tabTrackShadow: Color,
    val paperCurlHi: Color,
    val paperCurlMid: Color,
    val paperCurlBack: Color,
    val paperCurlEdge: Color,
    val paperCurlShadow: Color
)

val LightClipboardPalette = ClipboardPalette(
    isDark = false,
    bg = Color(0xFF000000),
    boardA = Color(0xFF9F7549),
    boardB = Color(0xFF7B5531),
    boardEdge = Color(0xFF5D3F22),
    surface = Color(0xFFFCF7E5),
    surfaceSubtle = Color(0xFFF2EAD0),
    surfaceRecessed = Color(0xFFF2E8CA),
    surfaceRecessedDeep = Color(0xFFE9DDB8),
    surfaceStrong = Color(0xFF2C241C),
    text = Color(0xFF241E18),
    textMuted = Color(0xFF5C4E41),
    textSubtle = Color(0xFF7B6C5B),
    border = Color(0xFFDDD2B4),
    borderStrong = Color(0xFFC2B38C),
    borderRecessed = Color(0xFFD2C49E),
    accent = Color(0xFF332A21),
    accentFg = Color(0xFFFCF7E5),
    highlight = Color(0xFF9A5E14),
    highlightSoft = Color(0xFFF5E5BD),
    markerInk = Color(0xFF18427A),
    danger = Color(0xFFB42318),
    dangerSoft = Color(0xFFFBE5E3),
    ok = Color(0xFF157A4C),
    okSoft = Color(0xFFE0F2E7),
    clipHi = Color(0xFFF5F7FA),
    clipMid = Color(0xFFCBD1DA),
    clipLo = Color(0xFF8D95A1),
    clipEdge = Color(0xFF68707C),
    activeClipText = Color(0xFF181C22),
    tabInactiveText = Color(0xFF7D7060),
    tabTrackShadow = Color(0x2E3B2E20),
    paperCurlHi = Color(0xFFFFFCF0),
    paperCurlMid = Color(0xFFF0E6C8),
    paperCurlBack = Color(0xFFDFD1AC),
    paperCurlEdge = Color(0xFFBEB08C),
    paperCurlShadow = Color(0x521C1208)
)

val DarkClipboardPalette = ClipboardPalette(
    isDark = true,
    bg = Color(0xFF000000),
    boardA = Color(0xFF9F7549),
    boardB = Color(0xFF7B5531),
    boardEdge = Color(0xFF5D3F22),
    surface = Color(0xFF241F1A),
    surfaceSubtle = Color(0xFF332C24),
    surfaceRecessed = Color(0xFF1B1713),
    surfaceRecessedDeep = Color(0xFF15120F),
    surfaceStrong = Color(0xFFFAF5EA),
    text = Color(0xFFFAF5EA),
    textMuted = Color(0xFFDED4C3),
    textSubtle = Color(0xFFB8AB96),
    border = Color(0xFF6B5C4D),
    borderStrong = Color(0xFF9E8A73),
    borderRecessed = Color(0xFF524536),
    accent = Color(0xFFF2E6CA),
    accentFg = Color(0xFF14110E),
    highlight = Color(0xFFF5BC42),
    highlightSoft = Color(0xFF423416),
    markerInk = Color(0xFFF5BE6F),
    danger = Color(0xFFFB8080),
    dangerSoft = Color(0xFF442026),
    ok = Color(0xFF3CD69D),
    okSoft = Color(0xFF153B2C),
    clipHi = Color(0xFF5A606B),
    clipMid = Color(0xFF383C44),
    clipLo = Color(0xFF23262C),
    clipEdge = Color(0xFF14161A),
    activeClipText = Color(0xFF181C22),
    tabInactiveText = Color(0xFF8A7E6F),
    tabTrackShadow = Color(0x6E0B0907),
    paperCurlHi = Color(0xFF4E453A),
    paperCurlMid = Color(0xFF3A332B),
    paperCurlBack = Color(0xFF26211B),
    paperCurlEdge = Color(0xFF5E5446),
    paperCurlShadow = Color(0x99050403)
)

val LocalClipboardPalette = staticCompositionLocalOf { LightClipboardPalette }

val ClipboardTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = DmSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DmSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = DmSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = DmSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = DmSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    titleSmall = TextStyle(
        fontFamily = DmSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = DmSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = DmSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = DmSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = DmSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = DmSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = DmSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum, lnum"
    )
)

val ClipboardShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

object ClipboardTheme {
    val palette: ClipboardPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalClipboardPalette.current
}

@Composable
fun ClipboardTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkClipboardPalette else LightClipboardPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.accentFg,
            secondary = palette.highlight,
            onSecondary = palette.accentFg,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceSubtle,
            onSurfaceVariant = palette.textMuted,
            outline = palette.borderStrong,
            outlineVariant = palette.border,
            error = palette.danger,
            onError = Color.White,
            errorContainer = palette.dangerSoft,
            onErrorContainer = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.accentFg,
            secondary = palette.highlight,
            onSecondary = palette.accentFg,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceSubtle,
            onSurfaceVariant = palette.textMuted,
            outline = palette.borderStrong,
            outlineVariant = palette.border,
            error = palette.danger,
            onError = Color.White,
            errorContainer = palette.dangerSoft,
            onErrorContainer = palette.danger
        )
    }

    CompositionLocalProvider(LocalClipboardPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ClipboardTypography,
            shapes = ClipboardShapes,
            content = content
        )
    }
}
