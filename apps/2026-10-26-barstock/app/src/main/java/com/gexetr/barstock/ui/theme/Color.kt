package com.gexetr.barstock.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The slot's palette — one source of truth for the app *and* the store pack.
 *
 * `store/studio.json` declares the same hex values under the roles the studio draws the icon, the
 * feature graphic and the store compositions with, and `scripts/core/palette.mjs` measures the two
 * against each other on every `verify.mjs --slot` run. Editing a colour here without editing
 * `store/studio.json` is a drift the gate reports; the two files are one decision in two places
 * because one is Kotlin and one is data, and neither may be derived from the other at build time.
 *
 * The identity is a workshop bench: warm paper stock for the field, graphite ink for text, one
 * industrial blue-teal for the saw and the live action, muted workshop green for work that has been
 * validated or completed, amber for assumptions and shortfalls, oxide red for errors. The fields are
 * deliberately near-neutral (HCT chroma <= C12) so the accent is the only saturated surface on the
 * screen, which is what makes a plan, a bar and a cut notch legible at a glance across a shop.
 */

// ---- Light scheme ----------------------------------------------------------------------------

internal val LightPrimary = Color(0xFF0E5A6B)
internal val LightOnPrimary = Color(0xFFFFFFFF)
internal val LightPrimaryContainer = Color(0xFFB3DFE8)
internal val LightOnPrimaryContainer = Color(0xFF00363F)

internal val LightSecondary = Color(0xFF4A5C63)
internal val LightOnSecondary = Color(0xFFFFFFFF)
internal val LightSecondaryContainer = Color(0xFFD3E4EB)
internal val LightOnSecondaryContainer = Color(0xFF173B43)

internal val LightTertiary = Color(0xFF4C6B45)
internal val LightOnTertiary = Color(0xFFFFFFFF)
internal val LightTertiaryContainer = Color(0xFFCCEBC2)
internal val LightOnTertiaryContainer = Color(0xFF0E2B08)

internal val LightError = Color(0xFFA83A2B)
internal val LightOnError = Color(0xFFFFFFFF)
internal val LightErrorContainer = Color(0xFFFFDAD3)
internal val LightOnErrorContainer = Color(0xFF410E06)

internal val LightBackground = Color(0xFFF4F1EA)
internal val LightOnBackground = Color(0xFF1B1D1F)
internal val LightSurface = Color(0xFFF4F1EA)
internal val LightOnSurface = Color(0xFF1B1D1F)
internal val LightSurfaceVariant = Color(0xFFE9E5DC)
internal val LightOnSurfaceVariant = Color(0xFF4A4741)

internal val LightSurfaceDim = Color(0xFFE2DED4)
internal val LightSurfaceBright = Color(0xFFF4F1EA)
internal val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
internal val LightSurfaceContainerLow = Color(0xFFEFEBE2)
internal val LightSurfaceContainer = Color(0xFFE9E5DC)
internal val LightSurfaceContainerHigh = Color(0xFFE2DED4)
internal val LightSurfaceContainerHighest = Color(0xFFDBD6CB)

internal val LightOutline = Color(0xFF7C776C)
internal val LightOutlineVariant = Color(0xFFCAC5BA)
internal val LightInverseSurface = Color(0xFF30312F)
internal val LightInverseOnSurface = Color(0xFFF2F0E9)
internal val LightInversePrimary = Color(0xFF86D2E2)
internal val LightScrim = Color(0xFF000000)

// Meaning roles M3 has no slot for. Amber is an *assumption* or a shortfall the plan is making —
// never an error, never decoration — and it is the slot's own token, carried through the theme.
internal val LightWarning = Color(0xFF7A5300)
internal val LightOnWarning = Color(0xFFFFFFFF)
internal val LightWarningContainer = Color(0xFFFDE68A)
internal val LightOnWarningContainer = Color(0xFF3A2A00)

// ---- Dark scheme -----------------------------------------------------------------------------

internal val DarkPrimary = Color(0xFF86D2E2)
internal val DarkOnPrimary = Color(0xFF003640)
internal val DarkPrimaryContainer = Color(0xFF004E5C)
internal val DarkOnPrimaryContainer = Color(0xFFB3DFE8)

internal val DarkSecondary = Color(0xFF9FBFC7)
internal val DarkOnSecondary = Color(0xFF0B2F36)
internal val DarkSecondaryContainer = Color(0xFF2E3F45)
internal val DarkOnSecondaryContainer = Color(0xFFD3E4EB)

internal val DarkTertiary = Color(0xFFA5D68C)
internal val DarkOnTertiary = Color(0xFF0B390E)
internal val DarkTertiaryContainer = Color(0xFF22431C)
internal val DarkOnTertiaryContainer = Color(0xFFC0F0A8)

internal val DarkError = Color(0xFFFFB4A6)
internal val DarkOnError = Color(0xFF690005)
internal val DarkErrorContainer = Color(0xFF8C1D18)
internal val DarkOnErrorContainer = Color(0xFFFFDAD3)

internal val DarkBackground = Color(0xFF121416)
internal val DarkOnBackground = Color(0xFFE5E1D8)
internal val DarkSurface = Color(0xFF121416)
internal val DarkOnSurface = Color(0xFFE5E1D8)
internal val DarkSurfaceVariant = Color(0xFF383D3F)
internal val DarkOnSurfaceVariant = Color(0xFFB4B0A6)

internal val DarkSurfaceDim = Color(0xFF121416)
internal val DarkSurfaceBright = Color(0xFF383A3C)
internal val DarkSurfaceContainerLowest = Color(0xFF0C0E0F)
internal val DarkSurfaceContainerLow = Color(0xFF1A1C1E)
internal val DarkSurfaceContainer = Color(0xFF1E2022)
internal val DarkSurfaceContainerHigh = Color(0xFF282A2C)
internal val DarkSurfaceContainerHighest = Color(0xFF333537)

internal val DarkOutline = Color(0xFF8A8F91)
internal val DarkOutlineVariant = Color(0xFF3F4446)
internal val DarkInverseSurface = Color(0xFFE5E1D8)
internal val DarkInverseOnSurface = Color(0xFF2E3132)
internal val DarkInversePrimary = Color(0xFF0E5A6B)
internal val DarkScrim = Color(0xFF000000)

internal val DarkWarning = Color(0xFFEFC167)
internal val DarkOnWarning = Color(0xFF3A2A00)
internal val DarkWarningContainer = Color(0xFF5A3E00)
internal val DarkOnWarningContainer = Color(0xFFFDE68A)

/**
 * The plan-diagram inks. A bar, its parts, its kerf and its trim are drawn, not tinted: the diagram
 * keeps the same four readings in both schemes so a printed ticket and an on-screen ticket describe
 * the same bar. They are declared here rather than inside a composable so the drawing code cannot
 * invent a fifth colour.
 */
internal val DiagramBarLight = Color(0xFF4A5C63)
internal val DiagramPartLight = Color(0xFF0E5A6B)
internal val DiagramKerfLight = Color(0xFFA83A2B)
internal val DiagramTrimLight = Color(0xFF7A5300)
internal val DiagramBarDark = Color(0xFF9FBFC7)
internal val DiagramPartDark = Color(0xFF86D2E2)
internal val DiagramKerfDark = Color(0xFFFFB4A6)
internal val DiagramTrimDark = Color(0xFFEFC167)
