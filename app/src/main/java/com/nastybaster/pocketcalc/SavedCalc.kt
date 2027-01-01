package com.nastybaster.pocketcalc

/**
 * The calculator as a list of strings, so it can go into an activity's saved state.
 *
 * Android rebuilds the screen when the phone changes between light and dark mode, when
 * the text size changes, or when it reclaims the app in the background. Without this
 * the number on the display went back to 0 every time.
 *
 * Strings and not a serialised object: a saved state can outlive an app update, and an
 * old list that no longer fits is simply ignored by [restoreCalc].
 */
fun CalcState.save(): Array<String?> = arrayOf(
    entry,
    acc?.toString(),
    op?.symbol,
    lastOp?.symbol,
    lastOperand?.toString(),
    settled.toString(),
    fresh.toString(),
    error,
    current.toString(),
    computed.toString(),
    // The expression on the upper line, as one string: the numbers and the operators
    // separated by a unit separator, each number tagged with its own text and value so
    // it comes back written exactly as it was ("n" for a number, "o" for an operator).
    parts.joinToString(PART_SEPARATOR.toString()) { part ->
        when (part) {
            is ExprPart.Number -> "n" + FIELD_SEPARATOR + part.text + FIELD_SEPARATOR + part.value
            is ExprPart.Symbol -> "o" + FIELD_SEPARATOR + part.operator.symbol
        }
    },
    awaitingSecondOperand.toString()
)

/** The state [save] wrote, or null when there is none or it is not one of ours. */
fun restoreCalc(saved: Array<String?>?): CalcState? {
    if (saved == null || saved.size !in 11..12) return null
    val op = operatorFor(saved[2])
    val settled = saved[5].toBoolean()
    val parts = partsFrom(saved[10])
    return CalcState(
        entry = saved[0],
        acc = saved[1]?.toDoubleOrNull(),
        op = op,
        lastOp = operatorFor(saved[3]),
        lastOperand = saved[4]?.toDoubleOrNull(),
        settled = settled,
        fresh = saved[6].toBoolean(),
        error = saved[7],
        current = saved[8]?.toDoubleOrNull() ?: return null,
        computed = saved[9].toBoolean(),
        parts = parts,
        awaitingSecondOperand = saved.getOrNull(11)?.toBoolean()
            ?: (op != null && !settled && saved[0] == null && parts.size == 2)
    )
}

/**
 * The expression [save] wrote.
 *
 * A part that cannot be read is dropped rather than failing the whole restore: the
 * numbers on the display are worth more than the line above them, and a line with a
 * hole in it still says more than an empty one.
 */
private fun partsFrom(text: String?): List<ExprPart> {
    if (text.isNullOrEmpty()) return emptyList()
    return text.split(PART_SEPARATOR).mapNotNull { part ->
        val fields = part.split(FIELD_SEPARATOR)
        when {
            fields.size == 3 && fields[0] == "n" -> {
                val value = fields[2].toDoubleOrNull() ?: return@mapNotNull null
                ExprPart.Number(fields[1], value)
            }
            fields.size == 2 && fields[0] == "o" -> operatorFor(fields[1])?.let { ExprPart.Symbol(it) }
            else -> null
        }
    }
}

/** Between the parts of the expression. Neither character can appear in a number. */
private const val PART_SEPARATOR = '\u001e'

/** Between the fields of one part. */
private const val FIELD_SEPARATOR = '\u001f'

private fun operatorFor(symbol: String?): Operator? =
    Operator.entries.firstOrNull { it.symbol == symbol }
