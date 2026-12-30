package com.example.dailynotes.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// Material components ask for a color by its role. "onX" is the color of text and icons on top of X.
private val DarkColors = darkColorScheme(
    background = NearBlack,
    onBackground = BrightGrey,

    // Cards, small windows, dialogs and the tab bar
    surface = DarkGrey,
    surfaceContainer = DarkGrey,
    surfaceContainerHigh = DarkGrey,
    onSurface = BrightGrey,

    // Text fields and the Paused bar
    surfaceContainerHighest = MediumGrey,
    surfaceVariant = MediumGrey,
    onSurfaceVariant = SoftGrey,

    // Buttons, ticked boxes, the cursor
    primary = BrightGrey,
    onPrimary = NearBlack,

    // The selected tab
    secondary = BrightGrey,
    secondaryContainer = MediumGrey,
    onSecondaryContainer = BrightGrey,

    outline = DimGrey
)

/** The app is always dark, also when the phone uses light mode. */
@Composable
fun DailyNotesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = Typography,
        content = content
    )
}
