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

/** The action for a key of the number pad: the point is not a digit, and only one is allowed. */
fun keypadAction(key: Char): CalcAction =
    if (key == '.') CalcAction.Decimal else CalcAction.Digit(key)

/**
 * One piece of the expression written on the upper line.
 *
 * The line is a list of these rather than a string, so a number keeps the text it was
 * typed or calculated as - the digits he pressed, or a result already rounded the way
 * every other result is - while the arithmetic keeps the double it needs.
 */
sealed interface ExprPart {
    /** A number: [text] is what the line shows, [value] is what the arithmetic uses. */
    data class Number(val text: String, val value: Double) : ExprPart

    /** An operator between two numbers. */
    data class Symbol(val operator: Operator) : ExprPart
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
    val current: Double = 0.0,
    /**
     * True when [entry] was written by the engine (a percent result), not by a finger.
     *
     * The display reformats a computed value - a tiny one has to show as 1e-9 rather
     * than a run of zeros - and must never touch a string the user is typing: the
     * digits they pressed stay exactly as pressed until the calculation is finished.
     */
    val computed: Boolean = false,
    /**
     * The expression written on the upper line: every finished operand and the
     * operator after it, oldest first.
     *
     * It is kept beside [acc] and [op] rather than instead of them: the arithmetic still
     * runs on the running total the way it always did, and this is the record of what
     * was typed to get there. That is what makes four numbers readable at once - the
     * running total alone could never say which four.
     *
     * The number being typed is not in here. It joins the line when the operator after
     * it is pressed, which is also the moment the line itself appears.
     */
    val parts: List<ExprPart> = emptyList(),
    /** The first operand has moved up and the second has yet to be entered. */
    val awaitingSecondOperand: Boolean = false
)

/** How many digits a single number may have. */
private const val MAX_DIGITS = 15

/**
 * How many significant digits a computed result keeps.
 *
 * Fifteen is what a double holds exactly, so nothing a user can enter is lost by a
 * calculation on it, and it is still short enough to cut the sixteen and seventeen
 * digit binary tails that a sum like 0.1 + 0.2 leaves behind.
 */
private const val SIGNIFICANT_DIGITS = 15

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
    return s.copy(entry = next, computed = false, awaitingSecondOperand = false)
}

private fun CalcState.decimal(): CalcState {
    var s = if (error != null) CalcState() else this
    if (s.settled) s = CalcState()
    if (s.fresh) s = s.copy(entry = null, fresh = false)

    val entry = s.entry ?: "0"
    if (entry.contains(".")) return s
    return s.copy(entry = "$entry.", computed = false, awaitingSecondOperand = false)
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
        val outcome = commit(acc, value, this.op)
        val next = outcome.value ?: return failed(this.op, outcome.tooSmall)
        acc = next
        runningTotal = next
    } else if (this.op != null && acc != null) {
        // Another operator before the second number: only the operator changes. The first
        // number is already in acc; current still holds whatever was there before it.
    } else {
        acc = if (settled) current else value
    }

    return copy(
        acc = acc,
        current = runningTotal,
        entry = null,
        settled = false,
        op = op,
        parts = expressionAfterOperator(op),
        awaitingSecondOperand = this.op == null || awaitingSecondOperand
    )
}

/**
 * The expression with the operator just pressed added to it.
 *
 * The operand that has just been finished joins the line as it is drawn, so the upper
 * line always holds every number typed and every operator between them. Pressing an
 * operator twice replaces it instead of writing a second one, and pressing one after
 * "=" keeps the expression it has just finished, so the number on the lower line is
 * visibly the total of what is written above it rather than a fresh start nobody asked
 * for.
 */
private fun CalcState.expressionAfterOperator(op: Operator): List<ExprPart> {
    // The line above is a finished sum: it ends here. Its result becomes the first number
    // of the next expression, and the line starts again from that number.
    if (settled) {
        return listOf(ExprPart.Number(Display.number(current), current), ExprPart.Symbol(op))
    }
    val parts = parts.toMutableList()
    val typed = entry
    when {
        typed != null -> {
            parts += ExprPart.Number(Display.operandText(typed, computed), typed.toDoubleOrNull() ?: 0.0)
            parts += ExprPart.Symbol(op)
        }
        parts.lastOrNull() is ExprPart.Symbol -> parts[parts.lastIndex] = ExprPart.Symbol(op)
        parts.isNotEmpty() -> parts += ExprPart.Symbol(op)
        else -> {
            // Nothing typed and nothing on the line: a percent result, or a value left
            // there by an earlier "=". It is still an operand, so it is written down.
            val start = if (settled) current else currentValue()
            parts += ExprPart.Number(Display.number(start), start)
            parts += ExprPart.Symbol(op)
        }
    }
    return parts
}

private fun CalcState.equals(): CalcState {
    if (error != null) return this

    // Operator pressed but no second number typed: the expression ends on the total,
    // and that total becomes the first number of the next one.
    if (op != null && acc != null && entry == null) {
        return copy(
            current = acc,
            acc = null,
            op = null,
            settled = true,
            // The dangling operator is not part of a finished sum, so it goes.
            parts = parts.dropLastWhile { it is ExprPart.Symbol },
            awaitingSecondOperand = false
        )
    }

    if (op != null && acc != null) {
        val value = currentValue()
        val typed = entry
        val outcome = commit(acc, value, op)
        val result = outcome.value ?: return failed(op, outcome.tooSmall)
        return copy(
            lastOp = op,
            lastOperand = value,
            current = result,
            acc = null,
            op = null,
            entry = null,
            settled = true,
            // The finished sum stays on the line, with its result below it, until an
            // operator or AC ends it.
            parts = if (typed != null) {
                parts + ExprPart.Number(Display.operandText(typed, computed), value)
            } else {
                parts
            }
        )
    }

    // Pressing "=" again repeats the last operation on the number now on the line.
    val last = lastOp
    if (last != null) {
        val base = if (entry != null) currentValue() else current
        val operand = lastOperand ?: 0.0
        val outcome = commit(base, operand, last)
        val again = outcome.value ?: return failed(last, outcome.tooSmall)
        return copy(
            current = again,
            entry = null,
            settled = true,
            parts = listOf(
                ExprPart.Number(Display.number(base), base),
                ExprPart.Symbol(last),
                ExprPart.Number(Display.number(operand), operand)
            )
        )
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
    // A nonzero number over a hundred can underflow to zero at the bottom of the
    // double range. Saying "0" there is a lie, so it says the answer is too small.
    if (raw == 0.0 && value != 0.0) return failedSmall()
    val result = roundToDigits(raw)
    if (!result.isFinite()) return failed(op)
    if (result == 0.0 && value != 0.0) return failedSmall()

    return if (pending) {
        copy(
            current = result,
            entry = numberToEntry(result),
            settled = false,
            fresh = true,
            computed = true,
            awaitingSecondOperand = false
        )
    } else {
        copy(current = result, entry = null, settled = true, fresh = false)
    }
}

private fun CalcState.toggleSign(): CalcState {
    val s = if (error != null) CalcState() else this
    val e = s.entry
    return if (e != null) {
        // Still the engine's number after a sign change, so [computed] stays as it was.
        s.copy(entry = if (e.startsWith("-")) e.substring(1) else "-$e")
    } else {
        s.copy(current = roundToDigits(s.current * -1.0))
    }
}

private fun CalcState.backspace(): CalcState {
    if (error != null) return CalcState()
    // A finished expression goes as a whole: taking one digit off a result would leave
    // the line above it describing a sum that is no longer the one on the display.
    if (settled) return copy(entry = null, settled = false, current = 0.0, parts = emptyList())

    val e = entry ?: return this
    // Shown as an exponent, so there is no last digit on screen to take off.
    if (computed && needsExponent(currentValue())) {
        return copy(entry = "0", fresh = false, computed = false)
    }
    val cut = e.dropLast(1)
    return copy(entry = if (cut.isEmpty() || cut == "-") null else cut, computed = false)
}

// ---------------------------------------------------------------- maths

/**
 * The outcome of one operation, so a failure can say which failure it was.
 *
 * [value] is null when the result cannot be shown at all; [tooSmall] then says
 * whether it vanished below zero (an underflow) rather than running off the top.
 */
private class Outcome(val value: Double?, val tooSmall: Boolean = false)

private fun commit(a: Double, b: Double, op: Operator): Outcome {
    val result = when (op) {
        Operator.ADD -> a + b
        Operator.SUBTRACT -> a - b
        Operator.MULTIPLY -> a * b
        Operator.DIVIDE -> if (b == 0.0) Double.NaN else a / b
    }
    if (!result.isFinite()) return Outcome(null)
    val rounded = roundToDigits(result)
    // Both operands real and the answer zero: the true value is smaller than a double
    // can hold. That is an underflow, not a zero. Addition and subtraction are exempt
    // because there a zero answer is real (5 - 5).
    val vanished = rounded == 0.0 && a != 0.0 && b != 0.0 &&
        (op == Operator.MULTIPLY || op == Operator.DIVIDE)
    return if (vanished) Outcome(null, tooSmall = true) else Outcome(rounded)
}

/**
 * One operation, as the engine does it, for the live answer on the lower line.
 *
 * Null where [commit] has no answer to give - a division by zero, or a result that ran
 * off the top of a double - so the caller can leave the line empty instead of drawing
 * a number that is not the one "=" will produce.
 */
private fun combine(a: Double, b: Double, op: Operator): Double? = commit(a, b, op).value

private fun failed(op: Operator?, tooSmall: Boolean = false): CalcState = CalcState(
    error = when {
        tooSmall -> "Result is too small"
        op == Operator.DIVIDE -> "Can\u2019t divide by zero"
        else -> "Result is too large"
    }
)

private fun failedSmall(): CalcState = CalcState(error = "Result is too small")

/**
 * Round away the tiny errors binary floating point leaves behind:
 * 0.1 + 0.2 should read 0.3, not 0.30000000000000004.
 */
internal fun roundToDigits(n: Double): Double {
    // Total on purpose: BigDecimal throws on Infinity and NaN, so a rounding helper
    // must never be the place a calculation dies.
    if (!n.isFinite()) return n
    // Fifteen significant digits, not twelve: a double is exact to fifteen, so a real
    // fifteen-digit answer survives whole - 555555555555555 / 5 is 111111111111111 and
    // used to be cut to 111111111111000 - while a binary tail, which runs to sixteen or
    // seventeen digits, is still cut (0.1 + 0.2 is 0.30000000000000004 and rounds to 0.3).
    val rounded = BigDecimal(n).round(MathContext(SIGNIFICANT_DIGITS)).toDouble()
    return if (rounded == 0.0) 0.0 else rounded // also turns -0.0 into 0.0
}

/** A number written as a plain entry string, so the parser and display agree. */
private fun numberToEntry(n: Double): String =
    BigDecimal.valueOf(n).stripTrailingZeros().toPlainString()

// ---------------------------------------------------------------- display text

/** Whether a finished number is written with an exponent instead of in full. */
private fun needsExponent(n: Double): Boolean {
    val magnitude = abs(n)
    return magnitude != 0.0 && (magnitude >= 1e15 || magnitude < 1e-6)
}

/** Formatting for the two lines of the display. */
object Display {

    /** The big line: what the user is typing, or the current result. */
    fun value(state: CalcState): String {
        state.error?.let { return it }
        val entry = state.entry ?: return number(state.current)
        return operandText(entry, state.computed)
    }

    /**
     * A number as the display writes it: the digits he pressed, or, when the engine made
     * it, the same number in the form every other result takes.
     *
     * Only a value the engine computed may be reformatted. A string the user is typing is
     * shown exactly as pressed, digit for digit, for as long as they are pressing:
     * 0.000000123456789 must not turn into an exponent under the finger. A computed
     * percent result that is tiny does go through [number], because "0.000000001" reads
     * as zero on a phone, and so does a huge one, which is hundreds of digits wide
     * written out and runs off the display.
     */
    internal fun operandText(entry: String, computed: Boolean): String {
        if (computed) {
            entry.toDoubleOrNull()?.let { parsed ->
                if (needsExponent(parsed)) return number(parsed)
            }
        }
        return entryText(entry)
    }

    /**
     * The upper line: the whole expression, every operand and every operator.
     *
     * It used to be the pending operation only - "5 +" - which was all the state could
     * say. Four numbers in, that line was still one number and an operator, and the
     * three he had already typed were nowhere on the screen even though the calculator
     * still had them. This writes the expression down as it is built.
     *
     * A number being typed appears here too, once the expression has started, so the
     * line grows under the finger and the answer on the lower line keeps up with it.
     */
    fun expression(state: CalcState): String {
        if (state.error != null) return ""
        val items = ArrayList<String>(state.parts.size + 3)
        for (part in state.parts) {
            items += when (part) {
                is ExprPart.Number -> part.text
                is ExprPart.Symbol -> part.operator.symbol
            }
        }
        if (items.isEmpty()) {
            // A state with no expression of its own: an older save, or one built by
            // hand. It still has an acc and an op, and those are what it can show.
            val acc = state.acc
            val op = state.op
            if (acc == null || op == null) return ""
            items += number(acc)
            items += op.symbol
        }
        state.entry?.let { items += operandText(it, state.computed) }
        return items.joinToString(" ")
    }

    /**
     * The answer so far, for the lower line, while an expression is still being built.
     *
     * It is worked out the same way "=" would work it out - left to right, one operation
     * at a time, on the same rounded numbers - so what he watches while typing is the
     * answer he will get, not an estimate of it. Empty when there is nothing to work out
     * yet, or when the sum cannot be worked out at all (a division by zero still being
     * typed): the line says nothing rather than something wrong, and "=" is what says
     * why.
     */
    fun preview(state: CalcState): String {
        if (state.error != null || state.settled) return ""
        if (state.op == null && state.parts.isEmpty()) return ""
        val total = runningTotal(state) ?: return ""
        return number(total)
    }

    /**
     * The current entry before an expression, then the running total from the
     * second operand onward. After equals, show the final answer.
     */
    fun lower(state: CalcState): String {
        if (state.error != null) return value(state)
        if (state.parts.isEmpty() && state.op == null) return value(state)
        // A finished sum keeps its answer under the expression until an operator or AC.
        if (state.settled) return value(state)
        if (state.awaitingSecondOperand) return ""
        return preview(state)
    }

    /** How [lower] is drawn: as an input, as a live answer, or as the answer. */
    enum class Emphasis {
        /** The number he is typing: the theme's ink. */
        TYPED,

        /** The answer so far, changing as he types: the answer's colour, held back. */
        PREVIEW,

        /** The answer to a finished sum: the answer's colour at full strength. */
        RESULT
    }

    fun emphasis(state: CalcState): Emphasis = when {
        state.error != null -> Emphasis.TYPED
        state.settled -> Emphasis.RESULT
        state.parts.isEmpty() && state.op == null -> Emphasis.TYPED
        else -> Emphasis.PREVIEW
    }

    /**
     * The expression worked out left to right, exactly as "=" would.
     *
     * A number in [CalcState.parts] carries the double it was written from, so this is
     * the same arithmetic on the same values the engine holds - not a second, differently
     * rounded calculation.
     */
    private fun runningTotal(state: CalcState): Double? {
        var total: Double? = null
        var pending: Operator? = null
        for (part in state.parts) {
            when (part) {
                is ExprPart.Number -> {
                    val op = pending
                    total = if (op == null) part.value else combine(total ?: return null, part.value, op) ?: return null
                    pending = null
                }
                is ExprPart.Symbol -> pending = part.operator
            }
        }
        if (total == null) {
            val acc = state.acc ?: return null
            total = acc
            pending = state.op
        }
        val entry = state.entry?.toDoubleOrNull()
        if (entry != null) {
            val op = pending
            total = if (op == null) entry else combine(total ?: return null, entry, op) ?: return null
        }
        return total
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
        if (needsExponent(n)) {
            // Fifteen significant digits, like every other result: %.6e cut 1e30's
            // neighbour 9.99999999999998e29 down to "1e30", which is a different number.
            var exp = String.format(Locale.US, "%.14e", n)
            exp = Regex("(\\.\\d*?)0+e").replace(exp, "$1e")
            exp = exp.replace(".e", "e")
            return exp.replace("e+", "e").replace("-", "\u2212")
        }
        // Not rounded again here. The arithmetic already rounds its own results
        // (roundToDigits, fifteen significant digits, which is what hides 0.30000000000000004);
        // doing it a second time in the formatter is what turned a typed
        // 5555555555555 into 5555555555600 on the pending line. BigDecimal.valueOf
        // gives the shortest decimal that round-trips, so the number shown is the
        // number held.
        val text = BigDecimal.valueOf(n).stripTrailingZeros().toPlainString()
        if (text.contains('e') || text.contains('E')) return text
        return groupInteger(text)
    }

    /** The number being typed, grouped, keeping a trailing decimal point visible. */
    private fun entryText(entry: String): String {
        if (entry.isEmpty()) return "0"
        val signed = entry.startsWith("-")
        val body = if (signed) entry.substring(1) else entry
        // A minus on a zero is kept in the entry - press +/-, then 5, and the 5 should
        // be negative - but it is never drawn: "−0" is a thing a calculator can show
        // and should not.
        val negative = signed && body.toDoubleOrNull() != 0.0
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
