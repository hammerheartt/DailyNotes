package com.example.dailynotes.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** How round the corners are in the whole app. Something inside a box is less round than the box. */
val Shapes = Shapes(
    // Text fields, buttons, a task that is being dragged
    small = RoundedCornerShape(8.dp),
    // Cards, panels, menus
    medium = RoundedCornerShape(12.dp),
    // Small windows, also the ones of the widget, and the "+"
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(16.dp)
)
