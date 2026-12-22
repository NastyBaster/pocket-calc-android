package com.nastybaster.pocketcalc

/**
 * When the trampoline is allowed to finish itself.
 *
 * The trampoline used to finish inside `onCreate`, one line after asking for the
 * calculator. That leaves the task with no activities for as long as it takes the new
 * record to land, and Android removes a task with no activities from the app switcher.
 * On a cold first launch that window is at its widest, which is the shape of the bug he
 * reported: the app vanishing from the list of apps, once, soon after an install.
 *
 * So the finish waits for two things, in this order: the calculator has been asked for,
 * and this activity has actually stopped - which happens once the calculator is on
 * screen and the trampoline is behind it. And it happens once: a second `onStop` must
 * not finish an activity that has already gone.
 *
 * It is a class rather than two flags in the activity so the rule can be tested without
 * an Android runtime; `TrampolineStateTest` walks it through every order of events.
 */
internal class TrampolineState {

    private var started = false
    private var done = false

    /** The calculator has been asked for. Called the moment `startActivity` returns. */
    fun calculatorStarted() {
        started = true
    }

    /**
     * Whether to finish now.
     *
     * @param stopped whether the activity has been stopped.
     * @return true the first time it is called after both conditions hold, false every
     *   other time.
     */
    fun shouldFinish(stopped: Boolean): Boolean {
        if (!started || !stopped || done) return false
        done = true
        return true
    }
}
