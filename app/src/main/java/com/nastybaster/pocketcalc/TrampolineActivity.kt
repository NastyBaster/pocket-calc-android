package com.nastybaster.pocketcalc

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.nastybaster.pocketcalc.ui.ThemeStore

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

        // The safety net for the icon. Normally the theme button's change was
        // written when the user last left the app. If the process died before
        // that could happen (force stop, a crash, the phone rebooting mid-switch),
        // the saved theme and the enabled alias disagree, and this is the one
        // moment where it can be put right with nothing of ours on screen: this
        // window is transparent and finishes in the next few lines.
        //
        // On the normal path this writes nothing at all: LauncherIcon.plan()
        // returns an empty list when the icon already matches.
        LauncherIcon.apply(this, ThemeStore(this).load())

        // Decode the launch sound now rather than when it is played. This window is
        // up for a few hundred milliseconds before the calculator draws, which is
        // exactly the head start a SoundPool needs to have the clip ready.
        SplashSound.preload(this)
        // The same head start for the key click, which is even less tolerant of a
        // decoder starting up on first use.
        KeySound.preload(this)

        // CLEAR_TOP|SINGLE_TOP: if the calculator is already in this task (the app
        // was left in the background and the icon was tapped again), reuse that
        // instance instead of stacking a second, empty one on top of it. Without
        // it, coming back from the launcher would wipe the number being typed.
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)

        finish()

        // Nothing to animate: this activity is invisible, and the calculator
        // should appear the way it always has, not sliding in over a blank frame.
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
