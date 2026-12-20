package com.gexetr.eavehomemaintenance.ui.theme

import androidx.compose.ui.graphics.Color

// Eave: Home Maintenance — slot-owned palette.
// Cold slate-blue dusk (ink family), limewash paper (light field), verdigris accent (`Amber` role
// name kept for studio.json agreement; the colour itself is verdigris #3BB3A0) and copper oxide
// (`AccentDeep` #7A452A). Ember tones are reserved for due/overdue work and error states.
// Every role in store/studio.json appears here verbatim as Color(0xFF...).

// --- Studio palette roles (must match store/studio.json hex for hex) ---
internal val Ink = Color(0xFF10171F)
internal val InkSoft = Color(0xFF1E272F)
internal val InkLift = Color(0xFF333C46)
internal val Amber = Color(0xFF3BB3A0)
internal val AmberDeep = Color(0xFF14574E)
internal val AmberPale = Color(0xFFCDE7DF)
internal val AccentDeep = Color(0xFF7A452A)
internal val Paper = Color(0xFFF2EFE4)
internal val Muted = Color(0xFF767D85)
internal val Bezel = Color(0xFF000000)
internal val BezelRim = Color(0xFF89929A)

// --- Supporting scheme tones (all fields neutral, C <= 12) ---
internal val PaperBright = Color(0xFFFAF8F0)
internal val PaperShade = Color(0xFFE7E5DC)
internal val PaperDim = Color(0xFFDDDCD2)
internal val SurfaceHighDark = Color(0xFF3E4751)
internal val TextDarkVariant = Color(0xFFD3DDE3)
internal val OnVerdigris = Color(0xFF061D1B)
internal val CopperLight = Color(0xFFD9A27C)
internal val CopperPale = Color(0xFFF3DAC7)

// --- Ember / alert roles: overdue, due-soon, and errors ---
internal val EmberDeep = Color(0xFF6E2A14)
internal val EmberDark = Color(0xFF9C341D)
internal val EmberLight = Color(0xFFFFB59A)
internal val EmberPale = Color(0xFFFFDAD0)
internal val ErrorLight = Color(0xFFA8321E)
internal val ErrorPaleLight = Color(0xFFFFDAD2)
internal val ErrorInkLight = Color(0xFF3B0902)
internal val ErrorDark = Color(0xFFFFB4A4)
internal val ErrorPaleDark = Color(0xFF7A2212)
internal val ErrorInkDark = Color(0xFFFFDAD2)
