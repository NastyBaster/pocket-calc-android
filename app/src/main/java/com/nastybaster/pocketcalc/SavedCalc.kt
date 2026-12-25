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
    computed.toString()
)

/** The state [save] wrote, or null when there is none or it is not one of ours. */
fun restoreCalc(saved: Array<String?>?): CalcState? {
    if (saved == null || saved.size != 10) return null
    return CalcState(
        entry = saved[0],
        acc = saved[1]?.toDoubleOrNull(),
        op = operatorFor(saved[2]),
        lastOp = operatorFor(saved[3]),
        lastOperand = saved[4]?.toDoubleOrNull(),
        settled = saved[5].toBoolean(),
        fresh = saved[6].toBoolean(),
        error = saved[7],
        current = saved[8]?.toDoubleOrNull() ?: return null,
        computed = saved[9].toBoolean()
    )
}

private fun operatorFor(symbol: String?): Operator? =
    Operator.entries.firstOrNull { it.symbol == symbol }
