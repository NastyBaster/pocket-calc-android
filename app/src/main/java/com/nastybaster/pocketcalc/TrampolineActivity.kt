package com.nastybaster.pocketcalc

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/**
 * What the five launcher entries actually run.
 *
 * ## Why this exists
 *
 * The icon on the home screen is an `activity-alias`: a manifest entry that can
 * carry its own icon and label and can be switched on and off while the app is
 * installed. Switching the theme means switching which alias is on.
 *
 * That used to be done from inside the screen itself, because the screen *was*
 * the alias's target. On ColorOS (Oppo, OnePlus, Realme) switching off the alias
 * that launched the app removes the window that alias opened. The process stays
 * alive and the log shows `Window went away: com.nastybaster.pocketcalc/
 * .MainActivityAmber`, and `DONT_KILL_APP` does not prevent it. The app closed
 * itself on the first theme change after a fresh install.
 *
 * So the screen is now a plain activity that no launcher entry points at
 * (`MainActivity`), and every alias points here instead. This activity has no
 * content and no window worth keeping: it starts the calculator, finishes, and
 * is gone. The activity that stays on screen is never a component that gets
 * switched off, so switching the theme cannot take the window with it.
 *
 * The cost is one activity launch on the way in. It is a few milliseconds and
 * nothing is drawn: the theme below is transparent, and the transition is
 * suppressed, so the calculator appears as if it had been started directly.
 */
class TrampolineActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // The icon is NOT switched here any more.
        //
        // It used to be, as the safety net for a saved theme and an enabled alias
        // that had drifted apart. But this is the half second in which a task of ours
        // is being created, and switching an alias off is the one thing known to take
        // a window - and, on ColorOS, the task with it - down. The net is still there,
        // one screen later: MainActivity writes the icon on the way out, in
        // onUserLeaveHint and in onStop when it is finishing. The cost of moving it is
        // that a fresh install shows the default icon until the app is first left,
        // which is a picture, not a lost task.

        // CLEAR_TOP|SINGLE_TOP: if the calculator is already in this task (the app
        // was left in the background and the icon was tapped again), reuse that
        // instance instead of stacking a second, empty one on top of it. Without
        // it, coming back from the launcher would wipe the number being typed.
        // NEW_TASK, with CLEAR_TOP or SINGLE_TOP: the calculator becomes the root of
        // its own task, and that task's base intent is the explicit intent below - a
        // plain activity that no theme ever switches off. It used to be the launcher
        // intent of the alias, which meant switching the alias disabled the component
        // the live task's base intent named, at the exact moment the app switcher was
        // drawing our card. The trampoline has its own task affinity, so this task and
        // the calculator's are separate, and this one is excluded from the switcher.
        // CLEAR_TOP|SINGLE_TOP still reuse the calculator if it is already there, so
        // the number he was typing survives a tap on the icon.
        // Decode the launch sound now rather than when it is played. This window is
        // up for a few hundred milliseconds before the calculator draws, which is
        // exactly the head start a SoundPool needs to have the clip ready.
        //
        // Left before startActivity on purpose. Moving it after the handover would take
        // a few milliseconds off the splash and put them on the one thing that cannot
        // recover from being late: a launch sound that plays on a cold start only if its
        // clip is decoded by the time the animation begins.
        SplashSound.preload(this)
        // The same head start for the key click, which is even less tolerant of a
        // decoder starting up on first use.
        KeySound.preload(this)

        val intent = Intent(this, MainActivity::class.java)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        // The one line this activity exists for. 8.22 lost it in an edit and the app
        // stopped opening: the trampoline stayed resumed with nothing behind it, showing
        // its own window - the same mark on the same background as the splash, which is
        // why it read as a frozen splash. Started before the state machine is told the
        // calculator is on its way, so the trampoline can never think it is finished
        // before there is something to hand over to.
        startActivity(intent)
        state.calculatorStarted()

        // Not finished here. Finishing inside onCreate leaves the task with no
        // activities for as long as it takes the new record to land, and a task with
        // no activities is removed from the app switcher. On a cold first launch that
        // window is at its widest, which is when he saw the app disappear from the
        // list. The trampoline finishes in onStop instead, once the calculator is on
        // screen and this window is behind it.

        // Nothing to animate: this activity is invisible, and the calculator
        // should appear the way it always has, not sliding in over a blank frame.
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    /**
     * The trampoline leaves once the calculator has taken over, and only once.
     *
     * onStop is the first moment the calculator is really on screen: the new activity
     * has been resumed and this one is behind it. [TrampolineState] is the rule rather
     * than two bare flags because a second onStop must not finish an activity that has
     * already gone.
     */
    override fun onStop() {
        super.onStop()
        if (!state.shouldFinish(stopped = true)) return
        finish()
    }

    private val state = TrampolineState()
}
