package com.gexetr.barstock.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Spacing and sizing tokens, so no screen invents its own rhythm.
 *
 * The scale is 4 dp based with a 16 dp gutter and a 24 dp section gap: dense enough for a list of
 * parts on a 360 dp phone, generous enough that the three shop-mode actions stay 64 dp tall. Every
 * interactive target is at least [MinTarget]; the three at the saw are [ShopTarget].
 */
object Dimens {
    val XXS = 2.dp
    val XS = 4.dp
    val S = 8.dp
    val M = 12.dp
    val L = 16.dp
    val XL = 20.dp
    val XXL = 24.dp
    val XXXL = 32.dp
    val Huge = 48.dp

    /** The one horizontal gutter every screen uses. */
    val Gutter = 16.dp

    /** The gap between two content groups on one screen. */
    val SectionGap = 24.dp

    /** Minimum interactive target, per the accessibility contract. */
    val MinTarget = 48.dp

    /** The three shop-mode actions on the cut ticket. */
    val ShopTarget = 64.dp

    /** A form or reading column at expanded width: text never runs the full width of a tablet. */
    val MaxMeasure = 640.dp

    /** The width of a navigation rail destination. */
    val RailWidth = 80.dp

    /** Corner radius of a panel. */
    val PanelCorner = 10.dp

    /** Thickness of the rule that separates groups. */
    val Rule = 1.dp
}
