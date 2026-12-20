package com.gexetr.barstock.domain.measure

import java.math.BigInteger

/**
 * The **closed** v1 length grammar (annex A §A.3, brief §6.2).
 *
 * Accepted forms —
 *
 * | Input | Reading |
 * |---|---|
 * | `37.375` | 37.375 of the active unit |
 * | `37 3/8` | 37 + 3/8 of the active unit |
 * | `37-3/8` | the same |
 * | `3/8` | 3/8 of the active unit |
 * | `3' 1-1/2"` | 3 ft 1.5 in |
 * | `3ft 1.5in` | the same |
 * | `950 mm` | 950 mm |
 * | `95 cm` | 950 mm |
 * | `9.5 m` | 9500 mm |
 *
 * Anything else is a rejection with the raw text preserved — the parser never guesses, never
 * coerces and never rounds. Notation outside this table is an error, not an interpretation: that
 * is the safe failure the spec's honest limits name.
 *
 * ## The decimal separator is always a period, in every locale
 *
 * A comma is **rejected**, including in `ru-RU` where a comma is the conventional decimal mark.
 * The reason is arithmetic rather than taste: `1,000` typed by a metric user means one thousand
 * millimetres, and a comma-as-decimal grammar reads it as `1.000 mm` — an exact integer that
 * parses cleanly, passes the range check and cuts a part a thousand times too short. The unit
 * label is localised; the numeric grammar is not.
 *
 * ## The unit is determined, or the input is refused
 *
 * A metric suffix combined with an imperial marker in the same entry (`3ft 950mm`) cannot be
 * resolved without guessing, so it returns [ParseError.AMBIGUOUS_UNIT] together with the accepted
 * examples rather than picking one reading.
 */
object LengthParser {

    /** Why a field was refused. One reason per entry, never a compound. */
    enum class ParseError {
        /** Nothing but whitespace was entered. */
        EMPTY,

        /** Outside the grammar above — including a comma decimal mark and a zero denominator. */
        UNPARSABLE,

        /** A value at or below zero. */
        ZERO_OR_NEGATIVE,

        /** Above the 60 ft maximum. */
        EXCEEDS_MAX,

        /** Imperial and metric markers in one entry, so the unit cannot be determined. */
        AMBIGUOUS_UNIT,
    }

    /**
     * The outcome of one parse.
     *
     * [Rejected.rawText] is the caller's input **unchanged**, so the field can keep showing exactly
     * what the user typed (brief §6.2).
     */
    sealed interface Result {

        data class Accepted(
            /** The exact stored value. */
            val value: Nm,
            /** The same value rendered in the active unit — offered for acceptance, not imposed. */
            val normalisedText: String,
        ) : Result

        data class Rejected(
            val rawText: String,
            val error: ParseError,
            /** The exact forms this grammar accepts, for the field's helper text. */
            val acceptedExamples: List<String> = ACCEPTED_EXAMPLES,
        ) : Result
    }

    val ACCEPTED_EXAMPLES: List<String> = listOf(
        "37.375", "37 3/8", "37-3/8", "3/8", "3' 1-1/2\"", "3ft 1.5in", "950 mm", "95 cm", "9.5 m",
    )

    private val NM_PER_INCH_BI = BigInteger.valueOf(Nm.NM_PER_INCH)
    private val NM_PER_FOOT_BI = BigInteger.valueOf(Nm.NM_PER_FOOT)
    private val NM_PER_MM_BI = BigInteger.valueOf(Nm.NM_PER_MM)
    private val NM_PER_CM_BI = BigInteger.valueOf(Nm.NM_PER_CM)
    private val NM_PER_M_BI = BigInteger.valueOf(Nm.NM_PER_M)

    /** `12`, `12.5`, `.5` is deliberately not accepted — a leading zero is required. */
    private const val DECIMAL = """\d+(?:\.\d+)?"""
    private const val FRACTION = """\d+\s*/\s*\d+"""
    /** `37 3/8`, `37-3/8`, `37 3 / 8`. */
    private const val MIXED = """\d+\s*[-\s]\s*\d+\s*/\s*\d+"""

    private val FEET_MARKERS = Regex("""^($DECIMAL)\s*(?:'|′|ft\.?|foot|feet)\s*(.*)$""", RegexOption.IGNORE_CASE)
    private val METRIC = Regex(
        """^($DECIMAL)\s*(mm|cm|m|millimet(?:er|re)s?|centimet(?:er|re)s?|met(?:er|re)s?)$""",
        RegexOption.IGNORE_CASE,
    )
    private val IMPERIAL_SUFFIX = Regex("""^($MIXED|$DECIMAL|$FRACTION)\s*(?:"|″|in\.?|inch(?:es)?)$""", RegexOption.IGNORE_CASE)
    private val BARE_MIXED = Regex("""^($MIXED)$""")
    private val BARE_FRACTION = Regex("""^($FRACTION)$""")
    private val BARE_DECIMAL = Regex("""^($DECIMAL)$""")

    /**
     * Parses [raw] in the field's active [unit].
     *
     * A leading `-` is read as a negative quantity rather than as the mixed-number separator, so
     * `-5` is [ParseError.ZERO_OR_NEGATIVE] while `37-3/8` is thirty-seven and three eighths.
     */
    fun parse(raw: String, unit: LengthUnit = LengthUnit.INCH): Result {
        val text = raw.trim()
        if (text.isEmpty()) return reject(raw, ParseError.EMPTY)

        // The comma policy: refused before any arithmetic, so a misread can never become a value.
        if (text.contains(',')) return reject(raw, ParseError.UNPARSABLE)

        val negative = text.startsWith("-")
        val body = if (negative) text.drop(1).trim() else text
        if (body.isEmpty()) return reject(raw, ParseError.UNPARSABLE)

        val normalisedBody = normaliseTypographicMarks(body)

        val parsed = parsePositive(normalisedBody, unit)
            ?: return reject(raw, if (hasConflictingUnits(normalisedBody)) ParseError.AMBIGUOUS_UNIT else ParseError.UNPARSABLE)

        return when (parsed) {
            is PositiveResult.Ambiguous -> reject(raw, ParseError.AMBIGUOUS_UNIT)
            is PositiveResult.Amount -> {
                val value = parsed.nm
                when {
                    negative || value.raw <= 0L -> reject(raw, ParseError.ZERO_OR_NEGATIVE)
                    value.raw > Nm.MAX_RAW -> reject(raw, ParseError.EXCEEDS_MAX)
                    else -> Result.Accepted(
                        value = value,
                        normalisedText = LengthFormatter.format(
                            value = value,
                            unit = unit,
                            precision = DisplayPrecision.forUnit(unit),
                        ).text,
                    )
                }
            }
        }
    }

    /**
     * Convenience for callers that want the value or nothing; the rejection is dropped, which is
     * only correct where the raw text is already on screen and the field owns the message.
     */
    fun parseOrNull(raw: String, unit: LengthUnit = LengthUnit.INCH): Nm? =
        (parse(raw, unit) as? Result.Accepted)?.value

    private sealed interface PositiveResult {
        data class Amount(val nm: Nm) : PositiveResult
        data object Ambiguous : PositiveResult
    }

    private fun parsePositive(text: String, unit: LengthUnit): PositiveResult? {
        FEET_MARKERS.matchEntire(text)?.let { match ->
            val feet = decimalToRational(match.groupValues[1]) ?: return null
            val rest = match.groupValues[2].trim()

            val feetNm = exactNm(feet, NM_PER_FOOT_BI) ?: return null
            if (rest.isEmpty()) return PositiveResult.Amount(Nm(feetNm))

            // A metric suffix after a feet marker is exactly the undecidable entry.
            if (METRIC.matchEntire(rest) != null) return PositiveResult.Ambiguous
            if (hasConflictingUnits(rest)) return PositiveResult.Ambiguous

            // After a feet marker a bare number is inches by definition, whatever the active unit
            // is — `3' 1.5` is 3 ft 1.5 in, never 3 ft 1.5 mm.
            val inches = parseInches(rest, LengthUnit.INCH) ?: return null
            val total = feetNm + inches.raw
            if (total < 0L) return null
            return PositiveResult.Amount(Nm(total))
        }

        METRIC.matchEntire(text)?.let { match ->
            val amount = decimalToRational(match.groupValues[1]) ?: return null
            val perUnit = when (metricSuffixOf(match.groupValues[2])) {
                MetricUnit.MILLIMETRE -> NM_PER_MM_BI
                MetricUnit.CENTIMETRE -> NM_PER_CM_BI
                MetricUnit.METRE -> NM_PER_M_BI
                null -> return null
            }
            val nm = exactNm(amount, perUnit) ?: return null
            return PositiveResult.Amount(Nm(nm))
        }

        // A bare metric word already matched above, so an imperial marker with metric text is
        // caught here before the inches path can silently read it.
        if (hasConflictingUnits(text)) return PositiveResult.Ambiguous

        val inches = parseInches(text, unit) ?: return null
        return PositiveResult.Amount(inches)
    }

    /**
     * Parses an inch-side component with or without its marker: `1-1/2"`, `1-1/2`, `1 1/2`,
     * `1.5in`, `3/8`, `3/8"`.
     */
    private fun parseInches(text: String, unit: LengthUnit): Nm? {
        if (text.isEmpty()) return null

        IMPERIAL_SUFFIX.matchEntire(text)?.let { match ->
            return amountInInches(match.groupValues[1]) ?: return null
        }
        BARE_MIXED.matchEntire(text)?.let { match ->
            return amountInInches(match.groupValues[1]) ?: return null
        }
        BARE_FRACTION.matchEntire(text)?.let { match ->
            return amountInInches(match.groupValues[1]) ?: return null
        }
        BARE_DECIMAL.matchEntire(text)?.let { match ->
            val amount = decimalToRational(match.groupValues[1]) ?: return null
            val perUnit = if (unit == LengthUnit.INCH) NM_PER_INCH_BI else NM_PER_MM_BI
            val nm = exactNm(amount, perUnit) ?: return null
            return Nm(nm)
        }
        return null
    }

    /** `37 3/8` / `37-3/8` / `3/8` / `37.375`, all read as inches. */
    private fun amountInInches(token: String): Nm? {
        val rational = mixedToRational(token) ?: decimalToRational(token) ?: return null
        val nm = exactNm(rational, NM_PER_INCH_BI) ?: return null
        return Nm(nm)
    }

    private enum class MetricUnit { MILLIMETRE, CENTIMETRE, METRE }

    private fun metricSuffixOf(suffix: String): MetricUnit? = when (suffix.lowercase()) {
        "mm", "millimeter", "millimeters", "millimetre", "millimetres" -> MetricUnit.MILLIMETRE
        "cm", "centimeter", "centimeters", "centimetre", "centimetres" -> MetricUnit.CENTIMETRE
        "m", "meter", "meters", "metre", "metres" -> MetricUnit.METRE
        else -> null
    }

    /**
     * True when both an imperial marker and a metric suffix appear, which no rule in this grammar
     * can resolve. Checked before arithmetic so an entry can never be read as whichever unit the
     * code happened to try first.
     */
    private fun hasConflictingUnits(text: String): Boolean {
        val hasImperial = Regex("""['"′″]|\bin\b|\binch|\bft\b|\bfoot|\bfeet""", RegexOption.IGNORE_CASE)
            .containsMatchIn(text)
        val hasMetric = Regex("""\b(?:mm|cm|m|meter|meters|metre|metres|millimeter|millimetre)\b""", RegexOption.IGNORE_CASE)
            .containsMatchIn(text)
        return hasImperial && hasMetric
    }

    private fun normaliseTypographicMarks(text: String): String =
        text.replace('\u2032', '\'') // prime
            .replace('\u2033', '"') // double prime
            .replace('\u2019', '\'') // right single quote
            .replace('\u201D', '"') // right double quote
            .replace('\u201C', '"')
            .replace('\u00A0', ' ') // non-breaking space
            .replace('\u2009', ' ') // thin space

    /** `37.375` → 37375 / 1000. */
    private fun decimalToRational(token: String): Rational? {
        val trimmed = token.trim()
        if (trimmed.isEmpty()) return null
        val dot = trimmed.indexOf('.')
        return if (dot < 0) {
            val value = trimmed.toBigIntegerOrNull() ?: return null
            Rational(value, BigInteger.ONE)
        } else {
            val whole = trimmed.substring(0, dot).ifEmpty { "0" }.toBigIntegerOrNull() ?: return null
            val fractionDigits = trimmed.substring(dot + 1)
            if (fractionDigits.isEmpty() || !fractionDigits.all(Char::isDigit)) return null
            val denominator = BigInteger.TEN.pow(fractionDigits.length)
            Rational(whole.multiply(denominator).add(fractionDigits.toBigInteger()), denominator)
        }
    }

    /** `37-3/8` → 37 + 3/8, `3/8` → 3/8. Returns `null` for a zero denominator. */
    private fun mixedToRational(token: String): Rational? {
        val trimmed = token.trim()
        val slash = trimmed.indexOf('/')
        if (slash < 0) return null
        val numeratorText = trimmed.substring(0, slash).trim()
        val denominatorText = trimmed.substring(slash + 1).trim()
        if (denominatorText.isEmpty() || !denominatorText.all(Char::isDigit)) return null
        val denominator = denominatorText.toBigIntegerOrNull() ?: return null
        if (denominator.signum() == 0) return null

        val (wholeText, numeratorOnly) = splitWhole(numeratorText) ?: return null
        val numerator = numeratorOnly.toBigIntegerOrNull() ?: return null
        if (wholeText == null) return Rational(numerator, denominator)

        val whole = wholeText.toBigIntegerOrNull() ?: return null
        return Rational(whole.multiply(denominator).add(numerator), denominator)
    }

    /**
     * Splits `37 3` / `37-3` into (`"37"`, `"3"`); a bare `3` into (`null`, `"3"`).
     *
     * A hyphen is only treated as a separator when digits follow it, which is why `-5` was already
     * stripped as a sign by [parse] and never reaches this function.
     */
    private fun splitWhole(numeratorText: String): Pair<String?, String>? {
        val match = Regex("""^(\d+)\s*[-\s]\s*(\d+)$""").matchEntire(numeratorText)
        if (match != null) return match.groupValues[1] to match.groupValues[2]
        return if (numeratorText.all(Char::isDigit)) null to numeratorText else null
    }

    /**
     * Converts an exact rational count of [perUnit]-sized units into nanometres.
     *
     * Returns `null` when the result is not a whole number of nanometres, which is how `1/3 in`
     * is refused instead of being rounded into a length that does not exist.
     */
    private fun exactNm(rational: Rational, perUnit: BigInteger): Long? {
        val scaled = rational.numerator.multiply(perUnit)
        val division = scaled.divideAndRemainder(rational.denominator)
        if (division[1].signum() != 0) return null
        val whole = division[0]
        // A length that does not fit `Long` is not a length this app has: refuse rather than wrap.
        if (whole < BigInteger.valueOf(Long.MIN_VALUE) || whole > BigInteger.valueOf(Long.MAX_VALUE)) {
            return null
        }
        return whole.toLong()
    }

    private fun reject(raw: String, error: ParseError): Result.Rejected =
        Result.Rejected(rawText = raw, error = error)

    private data class Rational(val numerator: BigInteger, val denominator: BigInteger)

    private fun String.toBigIntegerOrNull(): BigInteger? =
        try {
            BigInteger(this)
        } catch (_: NumberFormatException) {
            null
        }
}
