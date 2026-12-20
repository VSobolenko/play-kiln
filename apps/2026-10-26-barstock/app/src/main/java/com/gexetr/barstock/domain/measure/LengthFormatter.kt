package com.gexetr.barstock.domain.measure

import java.math.BigInteger

/**
 * The one place a stored [Nm] becomes human text (annex A §A.3).
 *
 * Nothing else formats a length: the plan screen, the cut ticket, the diagram labels, the PDF and
 * the reports all call this, so a kerf cannot be drawn one way in the plan and another way on
 * paper. The unit suffix is part of the returned [FormattedLength.text] so that a caller cannot
 * accidentally print `59 5/8` without saying of what.
 *
 * ## The `isExact` contract
 *
 * A stored value that has no exact representation at the requested [DisplayPrecision] is **never**
 * rounded to a different physical length. It is drawn as an exact decimal and [FormattedLength.isExact]
 * is `false`, which is what the UI turns into the `not exact at 1/16"` marker.
 */
object LengthFormatter {

    /** How many decimals the fallback rendering may use before it stops claiming exactness. */
    private const val MAX_DECIMALS = 9

    private val TEN_POW = Array(MAX_DECIMALS + 1) { BigInteger.TEN.pow(it) }

    private val NM_PER_INCH_BI: BigInteger = BigInteger.valueOf(Nm.NM_PER_INCH)

    /**
     * A rendered length.
     *
     * @property text the number together with its unit, e.g. `59 5/8 in`, `950 mm`, `37.375 in`.
     * @property isExact `false` when the stored value is not representable at the requested
     *   precision, in which case [text] is the exact decimal and the UI must show the marker.
     * @property unitLabel the unit on its own, for a field suffix that is drawn separately.
     */
    data class FormattedLength(
        val text: String,
        val isExact: Boolean,
        val unitLabel: String,
    )

    fun format(
        value: Nm,
        unit: LengthUnit = LengthUnit.INCH,
        precision: DisplayPrecision = DisplayPrecision.DEFAULT,
    ): FormattedLength = when {
        unit == LengthUnit.MILLIMETRE -> formatDecimal(value, Nm.NM_PER_MM, "mm")
        precision.fractionDenominator != null -> formatFractional(value, precision.fractionDenominator!!)
        else -> formatDecimal(value, Nm.NM_PER_INCH, "in")
    }

    /**
     * Renders a value as a fractional inch — `37 3/8 in` — or falls back to the exact decimal.
     */
    private fun formatFractional(value: Nm, denominator: Int): FormattedLength {
        val denom = BigInteger.valueOf(denominator.toLong())
        val scaled = BigInteger.valueOf(value.raw).multiply(denom)
        val division = scaled.divideAndRemainder(NM_PER_INCH_BI)

        if (division[1].signum() != 0) {
            // Not representable at this precision: show the exact decimal instead of rounding.
            val decimal = formatDecimal(value, Nm.NM_PER_INCH, "in")
            return decimal.copy(isExact = false)
        }

        val totalTicks = division[0]
        val sign = if (totalTicks.signum() < 0) "-" else ""
        val magnitude = totalTicks.abs()
        val whole = magnitude.divide(denom)
        val remainder = magnitude.remainder(denom).toInt()

        val number = if (remainder == 0) {
            whole.toString()
        } else {
            val divisor = gcd(remainder, denominator)
            val numerator = remainder / divisor
            val reducedDenominator = denominator / divisor
            if (whole.signum() == 0) {
                "$numerator/$reducedDenominator"
            } else {
                "$whole $numerator/$reducedDenominator"
            }
        }
        return FormattedLength(text = "$sign$number in", isExact = true, unitLabel = "in")
    }

    /**
     * Renders a value in a decimal unit at up to [MAX_DECIMALS] places, reporting whether the
     * result is exact.
     *
     * The displayed number is trimmed of trailing zeros so `37.375 in` does not print as
     * `37.375000 in`, and an integral value prints without a separator at all.
     */
    private fun formatDecimal(value: Nm, perUnit: Long, unitLabel: String): FormattedLength {
        val perUnitBi = BigInteger.valueOf(perUnit)
        val sign = if (value.raw < 0L) "-" else ""
        val magnitude = BigInteger.valueOf(value.raw).abs()

        var chosen: BigInteger? = null
        var chosenDecimals = 0
        var exact = false
        for (decimals in 0..MAX_DECIMALS) {
            val scaled = magnitude.multiply(TEN_POW[decimals])
            val division = scaled.divideAndRemainder(perUnitBi)
            if (division[1].signum() == 0) {
                chosen = division[0]
                chosenDecimals = decimals
                exact = true
                break
            }
            if (decimals == MAX_DECIMALS) {
                // Round half-up only for the last-resort rendering, and say it is not exact.
                // BigInteger.TWO is Java 9 / Android API 31+, and this app supports API 26.
                val half = perUnitBi.divide(BigInteger.valueOf(2))
                chosen = scaled.add(half).divide(perUnitBi)
                chosenDecimals = MAX_DECIMALS
            }
        }

        val digits = requireNotNull(chosen).toString().padStart(chosenDecimals + 1, '0')
        val whole = digits.dropLast(chosenDecimals)
        val fraction = if (chosenDecimals == 0) "" else digits.takeLast(chosenDecimals).trimEnd('0')
        val number = if (fraction.isEmpty()) whole else "$whole.$fraction"
        return FormattedLength(text = "$sign$number $unitLabel", isExact = exact, unitLabel = unitLabel)
    }

    private fun gcd(a: Int, b: Int): Int {
        var x = a
        var y = b
        while (y != 0) {
            val t = x % y
            x = y
            y = t
        }
        return x
    }

    /**
     * The `not exact at 1/16"` marker (annex A §A.3). The caller passes it through a resource, so
     * this function returns the denominator that must appear in the localised text.
     */
    fun notExactDenominator(precision: DisplayPrecision): Int? = precision.fractionDenominator
}
