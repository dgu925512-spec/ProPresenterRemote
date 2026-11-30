package com.propresenter.remote.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ProPresenterDarkScheme = darkColorScheme(
    primary = LiveSelectionBlueBright,
    onPrimary = Color.White,
    primaryContainer = LiveSelectionBlue,
    onPrimaryContainer = Color.White,
    secondary = AudienceActiveGreen,
    onSecondary = Color.Black,
    tertiary = StageActiveAmber,
    onTertiary = Color.Black,
    background = StudioBackgroundDark,
    onBackground = Color(0xFFE6EDF3),
    surface = StudioSurfaceDark,
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = StudioSurfaceVariantDark,
    onSurfaceVariant = Color(0xFF9EA7B3),
    outline = StudioBorderDark,
    error = ClearDangerRed,
    onError = Color.White
)

@Composable
fun ProPresenterRemoteTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ProPresenterDarkScheme,
        typography = StudioTypography,
        content = content
    )
}
