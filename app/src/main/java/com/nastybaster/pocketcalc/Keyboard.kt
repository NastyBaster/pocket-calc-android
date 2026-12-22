package com.nastybaster.pocketcalc

import android.view.KeyEvent

/**
 * Turns a hardware keyboard press into a calculator action.
 *
 * Android reports most keys as a Unicode character, so one `when` over the
 * character covers the number row, the numpad and the symbols. Keys that have
 * no character (Enter, Backspace, Escape) are matched by their key code.
 *
 * Returns null for anything we do not handle, so the system can keep it.
 */
fun actionFor(event: KeyEvent): CalcAction? {
    // Leave shortcuts like Ctrl+C alone.
    if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) return null

    val typed = event.unicodeChar.toChar()
    when (typed) {
        in '0'..'9' -> return CalcAction.Digit(typed)
        '.', ',' -> return CalcAction.Decimal
        '+' -> return CalcAction.Op(Operator.ADD)
        '-' -> return CalcAction.Op(Operator.SUBTRACT)
        '*', 'x', 'X' -> return CalcAction.Op(Operator.MULTIPLY)
        '/' -> return CalcAction.Op(Operator.DIVIDE)
        '=' -> return CalcAction.Equals
        '%' -> return CalcAction.Percent
        'c', 'C' -> return CalcAction.Clear
        'n', 'N' -> return CalcAction.ToggleSign
    }

    return when (event.keyCode) {
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_EQUALS -> CalcAction.Equals
        KeyEvent.KEYCODE_DEL -> CalcAction.Backspace
        KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_FORWARD_DEL -> CalcAction.Clear
        else -> null
    }
}
