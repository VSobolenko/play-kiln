package com.gexetr.barstock.domain.measure

/**
 * The unit a field is currently working in (annex A §A.3, annex A §A.6 `AppSettings.defaultUnit`).
 *
 * This is the *active unit* shown beside every length field. It never changes a stored value: the
 * canonical representation is [Nm] and switching the unit re-formats, it does not convert.
 */
enum class LengthUnit {
    /** US customary — fractional inches, e.g. `37 3/8`. The default. */
    INCH,

    /** Metric alternate — millimetres with up to three decimals, e.g. `950 mm`. */
    MILLIMETRE,
    ;

    /** The denominator the display precision is measured against, when the unit is fractional. */
    val isFractional: Boolean get() = this == INCH
}

/**
 * How a length is drawn (annex A §A.3).
 *
 * Precision is a **display** property and nothing else: it never changes a stored value and never
 * silently rounds a stored length to a different physical length. When the stored value has no
 * exact representation at the selected precision the UI shows the exact decimal plus a
 * `not exact at 1/16"` marker, which is what [LengthFormatter.FormattedLength.isExact] exists for.
 */
enum class DisplayPrecision {
    SIXTEENTH,
    THIRTY_SECOND,
    SIXTY_FOURTH,
    DECIMAL_3,
    ;

    /** Denominator for a fractional unit, or `null` for the decimal precision. */
    val fractionDenominator: Int?
        get() = when (this) {
            SIXTEENTH -> 16
            THIRTY_SECOND -> 32
            SIXTY_FOURTH -> 64
            DECIMAL_3 -> null
        }

    /** Number of decimal places for [DECIMAL_3] and for any metric unit. */
    val decimalPlaces: Int
        get() = 3

    companion object {
        val DEFAULT: DisplayPrecision = SIXTEENTH

        /** The precision to draw a metric length at: metric is always decimal. */
        fun forUnit(unit: LengthUnit): DisplayPrecision =
            if (unit.isFractional) DEFAULT else DECIMAL_3
    }
}
