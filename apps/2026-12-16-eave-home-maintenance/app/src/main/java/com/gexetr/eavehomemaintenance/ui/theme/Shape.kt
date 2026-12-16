package com.gexetr.eavehomemaintenance.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Eave's shapes stay quiet and architectural: tight ledger corners for fields, softer plates for
// asset cards and sheets. One radius family, so the app reads as one built object.
internal val PlayKilnShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(30.dp),
)
