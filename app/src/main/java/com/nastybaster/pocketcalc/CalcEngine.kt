package com.nastybaster.pocketcalc

import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale
import kotlin.math.abs

/**
 * The whole calculator, with no Android code in it.
 *
 * The state is an immutable data class: every button press returns a brand new
 * CalcState instead of changing the old one. That makes the logic easy to test,
 * easy to follow, and easy for Compose to notice when it changes.
 *
 * This is a direct port of the JavaScript in the web version (index.html), so
 * both versions behave the same way on the same sequence of key presses.
 */

/** The four operations. `symbol` is what the display shows. */
enum class Operator(val symbol: String) {
    ADD("+"),
    SUBTRACT("\u2212"), // the real minus sign, not a hyphen
    MULTIPLY("\u00d7"),
    DIVIDE("\u00f7")
}

/** Everything the user can ask the calculator to do. */
sealed interface CalcAction {
    data class Digit(val digit: Char) : CalcAction
    data object Decimal : CalcAction
    data class Op(val operator: Operator) : CalcAction
    data object Equals : CalcAction
    data object Percent : CalcAction
    data object ToggleSign : CalcAction
    data object Backspace : CalcAction
    data object Clear : CalcAction
}

/**
 * One snapshot of the calculator.
 *
 * entry     the digits being typed right now, as text ("12.5"), or null
 * acc       the number waiting for the pending operation
 * op        the pending operation
 * lastOp    the operation to repeat when "=" is pressed twice
 * lastOperand  the second number of that repeated operation
 * settled   true right after "=", so the next digit starts a new number
 * fresh     true when the next digit replaces the value (used after "%")
 * error     the message to show instead of a number
 * current   the number on screen when nothing is being typed
 */
data class CalcState(
    val entry: String? = null,
    val acc: Double? = null,
    val op: Operator? = null,
    val lastOp: Operator? = null,
    val lastOperand: Double? = null,
    val settled: Boolean = false,
    val fresh: Boolean = false,
    val error: String? = null,
    val current: Double = 0.0
)

/** How many digits a single number may have. */
private const val MAX_DIGITS = 15

/** Apply one action and return the next state. */
fun CalcState.reduce(action: CalcAction): CalcState = when (action) {
    is CalcAction.Digit -> digit(action.digit)
    CalcAction.Decimal -> decimal()
    is CalcAction.Op -> chooseOperator(action.operator)
    CalcAction.Equals -> equals()
    CalcAction.Percent -> percent()
    CalcAction.ToggleSign -> toggleSign()
    CalcAction.Backspace -> backspace()
    CalcAction.Clear -> CalcState()
}

// ---------------------------------------------------------------- typing

private fun CalcState.digit(d: Char): CalcState {
    // Any digit after an error starts a clean slate.
    var s = if (error != null) CalcState() else this
    if (s.settled) s = CalcState()
    // A percent result is a finished number, not something being typed.
    if (s.fresh) s = s.copy(entry = null, fresh = false)

    val entry = s.entry ?: ""
    val digitsOnly = entry.replace("-", "").replace(".", "")
    if (digitsOnly.replace(Regex("^0+(?=\\d)"), "").length >= MAX_DIGITS) return s

    val next = when (entry) {
        "0" -> d.toString()
        "-0" -> "-$d"
        else -> entry + d
    }
    return s.copy(entry = next)
}

private fun CalcState.decimal(): CalcState {
    var s = if (error != null) CalcState() else this
    if (s.settled) s = CalcState()
    if (s.fresh) s = s.copy(entry = null, fresh = false)

    val entry = s.entry ?: "0"
    if (entry.contains(".")) return s
    return s.copy(entry = "$entry.")
}

// ---------------------------------------------------------------- operators

private fun CalcState.currentValue(): Double {
    val e = entry ?: return current
    return e.toDoubleOrNull() ?: 0.0
}

private fun CalcState.chooseOperator(op: Operator): CalcState {
    if (error != null) return this
    val value = currentValue()

    var acc = this.acc
    var runningTotal = current
    if (this.op != null && entry != null && acc != null) {
        // Two operands and an operator: work out the running total first,
        // the way a real calculator does when you press 2 + 3 + ...
        val next = commit(acc, value, this.op) ?: return failed(this.op)
        acc = next
        runningTotal = next
    } else {
        acc = if (settled) current else value
    }

    return copy(
        acc = acc,
        current = runningTotal,
        entry = null,
        settled = false,
        op = op
    )
}

private fun CalcState.equals(): CalcState {
    if (error != null) return this

    // Operator pressed but no second number typed: just settle on the total.
    if (op != null && acc != null && entry == null) {
        return copy(current = acc, acc = null, op = null, settled = true)
    }

    if (op != null && acc != null) {
        val value = currentValue()
        val result = commit(acc, value, op) ?: return failed(op)
        return copy(
            lastOp = op,
            lastOperand = value,
            current = result,
            acc = null,
            op = null,
            entry = null,
            settled = true
        )
    }

    // Pressing "=" again repeats the last operation.
    val last = lastOp
    if (last != null) {
        val base = if (entry != null) currentValue() else current
        val again = commit(base, lastOperand ?: 0.0, last) ?: return failed(last)
        return copy(current = again, entry = null, settled = true)
    }

    return copy(current = currentValue(), entry = null, settled = true)
}

/**
 * Percent, the way a phone calculator does it: after + or − it means that
 * share of the first number (200 + 10% = 220), on its own or after × or ÷ it
 * means the number over one hundred.
 */
private fun CalcState.percent(): CalcState {
    if (error != null) return this
    val value = currentValue()
    val pending = acc != null && op != null
    val share = pending && (op == Operator.ADD || op == Operator.SUBTRACT)
    // Divide before multiplying: (acc * value) can overflow to Infinity for two
    // perfectly finite numbers, and the old order handed that Infinity straight to
    // BigDecimal, which throws NumberFormatException rather than returning a number.
    // The finite check comes before the rounding for the same reason.
    val raw = if (share) (acc ?: 0.0) / 100.0 * value else value / 100.0
    if (!raw.isFinite()) return failed(op)
    val result = roundToDigits(raw)
    if (!result.isFinite()) return failed(op)

    return if (pending) {
        copy(current = result, entry = numberToEntry(result), settled = false, fresh = true)
    } else {
        copy(current = result, entry = null, settled = true, fresh = false)
    }
}

private fun CalcState.toggleSign(): CalcState {
    val s = if (error != null) CalcState() else this
    val e = s.entry
    return if (e != null) {
        s.copy(entry = if (e.startsWith("-")) e.substring(1) else "-$e")
    } else {
        s.copy(current = roundToDigits(s.current * -1.0))
    }
}

private fun CalcState.backspace(): CalcState {
    if (error != null) return CalcState()
    if (settled) return copy(entry = null, settled = false, current = 0.0)

    val e = entry ?: return this
    val cut = e.dropLast(1)
    return copy(entry = if (cut.isEmpty() || cut == "-") null else cut)
}

// ---------------------------------------------------------------- maths

/** Returns null when the result cannot be shown. */
private fun commit(a: Double, b: Double, op: Operator): Double? {
    val result = when (op) {
        Operator.ADD -> a + b
        Operator.SUBTRACT -> a - b
        Operator.MULTIPLY -> a * b
        Operator.DIVIDE -> if (b == 0.0) Double.NaN else a / b
    }
    if (!result.isFinite()) return null
    return roundToDigits(result)
}

private fun failed(op: Operator?): CalcState = CalcState(
    error = if (op == Operator.DIVIDE) "Can\u2019t divide by zero" else "Result is too large"
)

/**
 * Round away the tiny errors binary floating point leaves behind:
 * 0.1 + 0.2 should read 0.3, not 0.30000000000000004.
 */
internal fun roundToDigits(n: Double): Double {
    // Total on purpose: BigDecimal throws on Infinity and NaN, so a rounding helper
    // must never be the place a calculation dies.
    if (!n.isFinite()) return n
    val rounded = BigDecimal(n).round(MathContext(12)).toDouble()
    return if (rounded == 0.0) 0.0 else rounded // also turns -0.0 into 0.0
}

/** A number written as a plain entry string, so the parser and display agree. */
private fun numberToEntry(n: Double): String =
    BigDecimal.valueOf(n).stripTrailingZeros().toPlainString()

// ---------------------------------------------------------------- display text

/** Formatting for the two lines of the display. */
object Display {

    /** The big line: what the user is typing, or the current result. */
    fun value(state: CalcState): String {
        state.error?.let { return it }
        val entry = state.entry ?: return number(state.current)
        // A percent result with an operator pending is a finished number written into
        // the entry string, so it would otherwise be typed out as a run of zeros:
        // 1e-9 became "0.000000001", and on a phone's display that reads as zero. It
        // goes through the same formatting as any other finished number instead.
        entry.toDoubleOrNull()?.let { parsed ->
            if (parsed != 0.0 && abs(parsed) < 1e-6) return number(parsed)
        }
        return entryText(entry)
    }

    /** The small line above it: "12 +" while an operation is pending. */
    fun expression(state: CalcState): String {
        if (state.error != null) return ""
        val acc = state.acc ?: return ""
        val op = state.op ?: return ""
        return "${number(acc)} ${op.symbol}"
    }

    /** Which operator key should look pressed. */
    fun armedOperator(state: CalcState): Operator? {
        if (state.error != null) return null
        if (state.op == null || state.entry != null || state.acc == null) return null
        return state.op
    }

    /** Thousands separated by a thin space, minus drawn as a real minus. */
    private fun groupInteger(text: String): String {
        val negative = text.startsWith("-")
        val body = if (negative) text.substring(1) else text
        val parts = body.split(".")
        val whole = Regex("\\B(?=(\\d{3})+(?!\\d))").replace(parts[0], "\u2009")
        val out = whole + if (parts.size > 1) "." + parts[1] else ""
        return (if (negative) "\u2212" else "") + out
    }

    /**
     * A finished number, with thousands grouping and scientific notation at the extremes.
     *
     * The small end used to be 1e-9, which left a gap between about 1e-9 and 1e-5 where
     * the plain form was written out in full: 0.00000002 is ten characters before the
     * grouping, too wide for a phone's display, and the display used to cut it off.
     *
     * Below 1e-6 the plain form needs seven zeros after the point before the first
     * digit that means anything, so the exponent form is both shorter and easier to
     * read, and that is where it starts now. This is a readability rule, not a
     * fit-the-box trick: the display measures the string and sizes it to fit whatever
     * this returns, so no threshold here can produce a truncated number.
     */
    fun number(n: Double): String {
        if (!n.isFinite()) return if (n > 0) "Infinity" else "\u2212Infinity"
        val magnitude = abs(n)
        if (magnitude != 0.0 && (magnitude >= 1e15 || magnitude < 1e-6)) {
            var exp = String.format(Locale.US, "%.6e", n)
            exp = Regex("(\\.\\d*?)0+e").replace(exp, "$1e")
            exp = exp.replace(".e", "e")
            return exp.replace("e+", "e").replace("-", "\u2212")
        }
        val text = BigDecimal.valueOf(roundToDigits(n)).stripTrailingZeros().toPlainString()
        if (text.contains('e') || text.contains('E')) return text
        return groupInteger(text)
    }

    /** The number being typed, grouped, keeping a trailing decimal point visible. */
    private fun entryText(entry: String): String {
        if (entry.isEmpty()) return "0"
        val negative = entry.startsWith("-")
        val body = if (negative) entry.substring(1) else entry
        val parts = body.split(".")
        val whole = if (parts[0].isEmpty()) "0" else parts[0]
        val grouped = Regex("\\B(?=(\\d{3})+(?!\\d))").replace(whole, "\u2009")
        val tail = when {
            parts.size > 1 -> "." + parts[1]
            entry.endsWith(".") -> "."
            else -> ""
        }
        return (if (negative) "\u2212" else "") + grouped + tail
    }
}
