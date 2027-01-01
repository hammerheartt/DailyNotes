package com.example.dailynotes.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// Material components ask for a color by its role. "onX" is the color of text and icons on top of X.
private val DarkColors = darkColorScheme(
    background = NearBlack,
    onBackground = BrightGrey,

    // Cards, panels and small windows
    surface = DarkGrey,
    surfaceContainer = DarkGrey,
    surfaceContainerHigh = DarkGrey,
    onSurface = BrightGrey,

    // Text fields
    surfaceContainerHighest = MediumGrey,
    surfaceVariant = MediumGrey,
    onSurfaceVariant = SoftGrey,

    // Buttons, ticked boxes, the cursor
    primary = BrightGrey,
    onPrimary = NearBlack,

    // The sort menu, a task that is being dragged
    secondary = BrightGrey,
    secondaryContainer = ActiveGrey,
    onSecondaryContainer = BrightGrey,

    // Saturday and Sunday
    tertiary = PaleGrey,

    outline = DimGrey,
    outlineVariant = LineGrey, // HorizontalDivider

    // The message bar at the bottom ("Task deleted") and its button
    inverseSurface = ActiveGrey,
    inverseOnSurface = BrightGrey,
    inversePrimary = BrightGrey,

    error = SoftRed
)

/** The app is always dark, also when the phone uses light mode. */
@Composable
fun DailyNotesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
