package com.fade.client.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.fade.client.R

/** Inter (SIL OFL 1.1, see assets/licenses/Inter-OFL.txt). */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_bold, FontWeight.ExtraBold)
)

private val Base = TextStyle(fontFamily = Inter, letterSpacing = (-0.005).em)

private val FadeTypography = Typography(
    displaySmall = Base.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.02).em),
    headlineMedium = Base.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.02).em),
    headlineSmall = Base.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.015).em),
    titleLarge = Base.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = Base.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = Base.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
    bodyLarge = Base.copy(fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = Base.copy(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = Base.copy(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = Base.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelMedium = Base.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = Base.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.04.em)
)

private val FadeColors = darkColorScheme(
    primary = FadeAccent,
    onPrimary = FadeBg,
    primaryContainer = FadePanel2,
    onPrimaryContainer = FadeAccent,
    secondary = FadeDim,
    onSecondary = FadeBg,
    secondaryContainer = FadePanel2,
    onSecondaryContainer = Color.White,
    tertiary = FadeBrand,
    background = FadeBg,
    onBackground = Color.White,
    surface = FadePanel,
    onSurface = Color.White,
    surfaceVariant = FadePanel2,
    onSurfaceVariant = FadeDim,
    surfaceContainerHighest = FadePanel2,
    surfaceContainerHigh = FadePanel,
    surfaceContainer = FadePanel,
    outline = FadeBorder,
    outlineVariant = FadeBorder,
    error = FadeRed
)

@Composable
fun FadeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = FadeColors, typography = FadeTypography) {
        CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
    }
}
