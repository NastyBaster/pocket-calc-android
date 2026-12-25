package com.nastybaster.pocketcalc

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.nastybaster.pocketcalc.ui.CalcScreen
import com.nastybaster.pocketcalc.ui.CalcTheme
import com.nastybaster.pocketcalc.ui.darkSystemBarIcons
import com.nastybaster.pocketcalc.ui.FullScreenStore
import com.nastybaster.pocketcalc.ui.LocalSoundMode
import com.nastybaster.pocketcalc.ui.PocketCalcTheme
import com.nastybaster.pocketcalc.ui.SoundStore
import com.nastybaster.pocketcalc.ui.ThemeStore
import com.nastybaster.pocketcalc.ui.launch.LaunchSplash
import com.nastybaster.pocketcalc.ui.launch.LaunchSplashOverlay

/**
 * The only screen in the app.
 *
 * The activity owns two pieces of state: the calculator and the theme. Compose
 * redraws whenever either changes, and the hardware keyboard is handled here
 * too, which keeps the screen composable free of key plumbing.
 *
 * This activity has no launcher entry. The home screen starts one of the theme
 * aliases, the alias runs [TrampolineActivity], and that starts this. Nothing
 * that stays on screen belongs to a component the app can switch off, which is
 * what keeps the window alive on ColorOS when the theme changes (see
 * [TrampolineActivity] for the whole story).
 *
 * ## When the icon changes
 *
 * Tapping the theme button changes the colours and remembers the choice, but it
 * does not touch the launcher aliases. The write happens on the way out:
 * [onUserLeaveHint] when the user goes elsewhere by their own action, and
 * [onStop] only when the activity is finishing. The moment the app stops being
 * the thing on screen is the one moment when the write cannot be seen.
 *
 * ## What the app switcher shows
 *
 * The task description is the label and icon Android draws for this app in the
 * list of recent apps. Left alone, it is the activity's own icon, and this
 * activity has none, so the list shows the plain Android robot. [applyTaskDescription]
 * sets it to the icon of the current theme, so the entry matches the home screen.
 */
class MainActivity : ComponentActivity() {

    private val state = mutableStateOf(CalcState())
    private val theme = mutableStateOf(CalcTheme.AMBER)
    private val soundMode = mutableStateOf(SoundMode.SOUND)

    /** Whether the menu is over the calculator. */
    private val menuOpen = mutableStateOf(false)

    /** Whether the status bar is hidden. On by default: he wants the whole screen. */
    private val fullScreen = mutableStateOf(true)

    private val enterKey = EnterKey()

    private lateinit var themeStore: ThemeStore
    private lateinit var soundStore: SoundStore
    private lateinit var fullScreenStore: FullScreenStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        restoreCalc(savedInstanceState?.getStringArray(SAVED_CALC))?.let { state.value = it }

        // Draw behind the status bar and the navigation bar, so the calculator
        // really is the whole screen. CalcScreen pads its own content clear of them.
        enableEdgeToEdge()

        themeStore = ThemeStore(this)
        theme.value = themeStore.load()
        soundStore = SoundStore(this)
        soundMode.value = soundStore.load()
        // Decoded here as well as in the trampoline: the keys are the one thing in
        // the app that must never wait for a decoder on first use.
        KeySound.preload(this)

        // Decided and applied before the first frame is drawn, so a launch in full
        // screen never shows the status bar sliding away.
        fullScreenStore = FullScreenStore(this)
        fullScreen.value = fullScreenStore.load()
        applyFullScreen(fullScreen.value)
        // The switcher entry, drawn before the first frame as it always was.
        //
        // 8.22 moved this one frame later to take it off the launch path, and the app
        // then stopped opening: it froze on the launch mark. Back where it was, because
        // a millisecond of launch is not worth a phone that does not start.
        applyTaskDescription(theme.value)

        // Decided here, before anything is drawn: the launch animation plays on
        // the first creation of this screen in this process and never again, so
        // coming back from the background or turning the tablet opens straight
        // onto the calculator.
        val playSplash = LaunchSplash.shouldPlay(savedInstanceState != null) &&
            LaunchSplash.animationsAllowed(this)

        setContent {
            val current = theme.value
            val view = LocalView.current

            // The system bar icons have to contrast with what is behind them, which
            // is the menu's dark background while the menu is open and the theme's
            // own paper otherwise. The window colour behind Compose is set too, so
            // there is no flash of the wrong colour while the app starts.
            LaunchedEffect(fullScreen.value) { applyFullScreen(fullScreen.value) }


            LaunchedEffect(current, menuOpen.value) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = darkSystemBarIcons(current)
                controller.isAppearanceLightNavigationBars = darkSystemBarIcons(current)
                window.setBackgroundDrawable(ColorDrawable(current.palette.paper.toArgb()))
                // The navigation bar keeps an opaque background of its own, the same
                // colour as the page it sits under. Left transparent it took on
                // whatever the app drew behind it, which on the device read as the bar
                // having lost its background - and the navigation buttons, drawn
                // against that, were the colour of the app rather than of a bar.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = true
                }
                // The bar is painted the colour of the surface above it. Since the menu
                // is drawn from the theme too, that is the page's paper in every case.
                if (Build.VERSION.SDK_INT < 35) {
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = current.palette.paper.toArgb()
                }
            }

            // The launch animation is drawn over the calculator, in the same
            // frame, rather than in front of it: the screen underneath is laid
            // out and drawn while the animation plays, so the animation costs
            // its own length and nothing more.
            var splashDone by remember { mutableStateOf(!playSplash) }

            // One switch for all of the app's sound for now. Anything that draws a
            // key reads the flag from here, so a new key never has to be handed it.
            CompositionLocalProvider(LocalSoundMode provides soundMode.value) {
                PocketCalcTheme(current) {
                    Box(Modifier.fillMaxSize()) {
                        CalcScreen(
                            state = state.value,
                            theme = current,
                            onAction = { action -> state.value = state.value.reduce(action) },
                            onOpenMenu = { menuOpen.value = true },
                            soundMode = soundMode.value,
                            menuOpen = menuOpen.value,
                            fullScreen = fullScreen.value,
                            onPickTheme = { picked ->
                                theme.value = picked
                                themeStore.save(picked)
                                // The switcher entry follows the theme straight away;
                                // it is a drawing of the app, not a component of the
                                // package.
                                applyTaskDescription(picked)
                                // The home screen icon is not touched here. The saved
                                // theme is the record of what it should become, and it
                                // is written on the way out.
                            },
                            onPickSound = { picked ->
                                soundMode.value = picked
                                soundStore.save(picked)
                            },
                            onToggleFullScreen = {
                                val next = !fullScreen.value
                                fullScreen.value = next
                                fullScreenStore.save(next)
                            },
                            onCloseMenu = { menuOpen.value = false }
                        )

                        if (!splashDone) {
                            LaunchSplashOverlay(
                                onFinished = { splashDone = true },
                                mode = soundMode.value
                            )
                        }

                    }
                }
            }
        }
    }

    /**
     * Show or hide the status bar.
     *
     * Only the status bar. The navigation bar stays where it is: his phone uses the
     * three buttons, and hiding those turns leaving the app into a swipe up from the
     * edge, which a calculator he opens all day should not cost him.
     *
     * WindowInsetsController is the modern API - it is what WindowCompat resolves to
     * on API 30 and above, and on older versions the same compat call falls back to
     * the legacy window flags. BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE means a swipe
     * from the top edge brings the bar back for a moment, which is the behaviour
     * people expect and the reason the app is not a trap.
     */
    private fun applyFullScreen(enabled: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (enabled) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }

    /**
     * The user is leaving by their own action: home, the app switcher, the back
     * key. This runs before the window goes away, which is early enough for the
     * launcher to draw the new icon as the home screen appears rather than after
     * it.
     */
    override fun onUserLeaveHint() {
        // Deliberately no icon work here. This callback fires the instant he presses
        // recents, which is exactly when the system is drawing our card; the alias
        // switch waits for onStop, one moment later, once the card is built.
        super.onUserLeaveHint()
    }

    /**
     * The catch-all for leaving without the hint above: the activity finishing
     * (the back key, if the hint did not fire first). Screen off, another app
     * taking over and a rotation are not the user going anywhere, so they are
     * left to the trampoline's safety net at the next launch.
     */
    override fun onResume() {
        super.onResume()
        // Coming back from the switcher or a transient swipe can leave the bar
        // showing; the setting is the truth, so it is re-applied here.
        applyFullScreen(fullScreen.value)
    }

    override fun onStop() {
        super.onStop()
        if (!LauncherIcon.shouldApplyOnStop(isChangingConfigurations, isFinishing)) return
        LauncherIcon.apply(this, theme.value)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArray(SAVED_CALC, state.value.save())
    }

    /**
     * Enter is taken here, before the focused button can have it. See [EnterKey].
     * Both halves of the press are taken, because a button fires on the way up.
     */
    // Overriding this is allowed; lint reads the AndroidX super call as a library internal.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val isEnter = event.keyCode == KeyEvent.KEYCODE_ENTER ||
            event.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
        val equals = if (isEnter || event.action == KeyEvent.ACTION_DOWN) {
            enterKey.isEquals(event.keyCode)
        } else {
            false
        }
        if (!equals || menuOpen.value) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_DOWN) {
            state.value = state.value.reduce(CalcAction.Equals)
        }
        return true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val action = actionFor(event) ?: return super.onKeyDown(keyCode, event)
        state.value = state.value.reduce(action)
        return true
    }

    /**
     * What the app switcher draws for this app: the name and the icon of the
     * theme that is on screen.
     *
     * The icon is drawn into a bitmap because the task description wants one.
     * [TASK_ICON_PX] is generous on purpose: the switcher scales it down, and a
     * small bitmap would look soft on a high density screen.
     */
    private fun applyTaskDescription(theme: CalcTheme) {
        val drawable = ContextCompat.getDrawable(this, LauncherIcon.iconResId(theme)) ?: return
        val bitmap = Bitmap.createBitmap(TASK_ICON_PX, TASK_ICON_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, TASK_ICON_PX, TASK_ICON_PX)
        drawable.draw(canvas)
        @Suppress("DEPRECATION")
        setTaskDescription(ActivityManager.TaskDescription(getString(R.string.app_name), bitmap))
    }

    private companion object {
        /** Where the calculator is kept in the saved instance state. */
        const val SAVED_CALC = "calc"

        /** Side of the bitmap handed to the task description, in pixels. */
        const val TASK_ICON_PX = 256
    }
}
