package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val StudyFlowLightColors = lightColorScheme(
    primary = ForestInk,
    onPrimary = Color.White,
    primaryContainer = ForestInkContainer,
    onPrimaryContainer = OnForestInkContainer,
    secondary = Terracotta,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = MutedSage,
    onTertiary = Color.White,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = OnSageContainer,
    background = ParchmentBg,
    onBackground = EspressoText,
    surface = CrispSurface,
    onSurface = EspressoText,
    surfaceVariant = SoftPaper,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = CrispSurface,
    surfaceContainerLow = Color(0xFFFAF8F3),
    surfaceContainer = SoftPaper,
    surfaceContainerHigh = Color(0xFFEBE4D8),
    surfaceContainerHighest = Color(0xFFE3DBD0),
    outline = WarmDivider,
    outlineVariant = Color(0xFFECE5DA),
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410E0B),
)

private val StudyFlowDarkColors = darkColorScheme(
    primary = LuminousSage,
    onPrimary = OnLuminousSage,
    primaryContainer = DeepForestContainer,
    onPrimaryContainer = OnDeepForestContainer,
    secondary = WarmAmber,
    onSecondary = OnWarmAmber,
    secondaryContainer = BurntAmberContainer,
    onSecondaryContainer = OnBurntAmberContainer,
    tertiary = DuskSage,
    onTertiary = Color(0xFF152922),
    tertiaryContainer = Color(0xFF283D35),
    onTertiaryContainer = Color(0xFFD1E8DE),
    background = LibrarySlateBg,
    onBackground = CreamInk,
    surface = LibraryCardSurface,
    onSurface = CreamInk,
    surfaceVariant = LibrarySurfaceHigh,
    onSurfaceVariant = AshMuted,
    surfaceContainerLowest = Color(0xFF0C1210),
    surfaceContainerLow = Color(0xFF141C19),
    surfaceContainer = LibraryCardSurface,
    surfaceContainerHigh = LibrarySurfaceHigh,
    surfaceContainerHighest = Color(0xFF2A3833),
    outline = LibraryOutline,
    outlineVariant = Color(0xFF24302C),
    error = ErrorSoft,
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
)

val StudyFlowShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun StudyFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) StudyFlowDarkColors else StudyFlowLightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StudyFlowTypography,
        shapes = StudyFlowShapes,
        content = content,
    )
}
