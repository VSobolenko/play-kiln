package com.gexetr.barstock.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Squared-off, workshop-shaped corners: a 4 dp chip, a 10 dp panel, a 16 dp sheet. The app reads as
 * a bench instrument, not a consumer card deck, so nothing is a pill and nothing is a circle except
 * a mark.
 */
internal val BarstockShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)
