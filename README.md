# Pocket Calculator, native Android version

A small calculator written in Kotlin with Jetpack Compose. It is the same
calculator as the web version at https://nastybaster.github.io/pocket-calc/,
rebuilt as a real Android app: same buttons, same behaviour, five colour themes,
and a home screen icon that changes with the theme.

It works offline, the only thing it asks the phone for is vibration, and it is small on purpose. The code
is meant to be read.

## What is new in 8.39

- The calculator menu responds to finger and S Pen taps when the pointer moves
  slightly. The menu also scrolls on smaller screens.

## What is new in 8.38

Fixes from the check before the Play release.

- The menu is readable at the largest text size. A phone held upright was given the two
  landscape columns, each one or two letters wide. It keeps one column now and scrolls,
  and the theme names wrap onto more rows instead of being cut.
- The number on the display survives a change between light and dark mode, a change of
  text size, and Android reclaiming the app in the background.
- Enter on a hardware keyboard calculates. It used to open the menu. After Tab or an arrow key it still presses the focused key.
- A percent result of 1e15 or more is shown with an exponent. It used to be written out
  in full and run off the display.
- New store screenshots and feature graphic, and store texts that match the app.

## What is new in 8.24

The pending operation above the number is readable now.

- It was a fixed 14.4 sp, which on a phone is a line you have to look for. It takes a
  real share of the display box now - about three times its old size - and the number
  pays for that out of its own height, which is the trade he asked for.
- The two lines are sized as a pair rather than separately. The number stays at least
  1.7 times the line above it at every length: when a long value is squeezed by the
  width, the small line drops to keep the order instead of the label becoming the
  biggest thing on the display.
- Neither line is cut off. Both are measured inside the width they are drawn in and
  asked whether they had to overflow it, which is a stricter question than comparing an
  unconstrained width: a string that measured a hair too wide used to be clipped at the
  edge instead of being shrunk.

## What is new in 8.23

The number fills the display and the glyphs fill the keys.

- The result is never cut off. It used to be drawn at one of five fixed sizes chosen by
  counting characters, with an ellipsis for the cases the count got wrong: dividing down
  past 0.0000001 showed `0.0000` and an ellipsis until the number was small enough for
  the exponent form. The string is measured now, and the size is the largest one that
  fits the display, so there is no length at which anything is hidden.
- The exponent form starts at 1e-6 instead of 1e-9. Below that the plain form needs
  seven zeros after the point before the first digit that means anything, so the
  exponent is both shorter and easier to read. The large end is unchanged at 1e15.
- The number is the biggest thing on the screen. The display panel is the same height it
  was; the number now uses it instead of sitting small in the middle of it. A short
  number is drawn at the full height of the panel, and a long one shrinks only as far as
  it must to fit.
- The digits and operators fill their keys. They were drawn at fixed letter sizes inside
  keys that grow with the screen, so the bigger the key the more air it had in it. Each
  key now reports its own short side and every glyph is a share of it - the same
  relationship in the portrait pad, the landscape rails and on a tablet.

## What is new in 8.22

The menu works on a phone held sideways, a held delete key clears the screen, and the
launch gets to the animation sooner.

- The menu is two columns in landscape now: THEME and SOUND on the left, SCREEN and ABOUT
  on the right. It was one tall column, so on his 360 dp window only THEME and the top of
  SOUND fitted and the rest was below the fold. In portrait nothing changed.
- The menu keeps clear of the system bars on every edge, not just the bottom. A phone on
  its side puts the navigation bar down one side, and which side depends on which way it
  is turned: turning it one way cut the close mark in half, the other way cut the crest
  and the section labels. The page's content is inset by the bar's width on both edges,
  and the background still runs to the edges of the window.
- Holding the delete key clears the screen, the same end state as AC. A short press still
  deletes one character, and a held key does not also fire the single delete underneath
  it. The key click and the pulse are the ones every other key has.
- The launch spends less time between the tap and the animation: the two sound preloads
  moved off the trampoline's path to the splash, the app-switcher icon is drawn one frame
  after the first frame instead of before it, and the animation waits at most 150 ms for
  its clip instead of 400.

## What is new in 8.20

The menu takes the theme, the page stops typing behind it, and the app stops vanishing
from the app switcher.

- The menu is drawn from the active theme's own palette now, not from one fixed dark
  one: the page's paper is its surface, the page's ink its text, the page's dim its
  secondary text, the page's accent its switch and its selected marks. Paper gets a
  cream menu with dark text; the four dark themes stay dark. The crest is a white
  drawing, so it is tinted with the theme's ink.
- A tap anywhere on the menu - the gaps between the rows, the space around the crest,
  the body below the last row - stops at the menu. It used to fall through to the
  keypad behind it and type a number. Two locks: the page consumes every touch at its
  own surface, and the keys are not clickable while the menu is open.
- The launcher icon is no longer written on the launch path. Switching an
  activity-alias off is known to take a window down on ColorOS, and doing it in the
  half second where our task is being created is the best explanation for the app
  disappearing from the app switcher once, soon after an install. The write still
  happens, one screen later, in MainActivity on the way out.
- The trampoline no longer finishes inside onCreate. It finishes in onStop, once the
  calculator is on screen, so the task is never momentarily empty - which is the other
  way an app leaves the app switcher. TrampolineState is the rule, and it is tested.

## What is new in 8.19

The menu keeps clear of the navigation bar, and the bar is a bar again.

- 8.18 moved the menu into the window's own box so its header could sit up in the
  notch. The top came right and the bottom went wrong: the page's last row - the
  privacy button and the version label - ran into the band the navigation buttons
  live in, and the bar itself had no background of its own, so it took on whatever
  the app drew behind it. The page's content now keeps the navigation bar's height
  clear of the bottom, and the bar is painted opaquely with the colour of whatever
  sits above it: the menu's background while the menu is open, the page's paper
  otherwise. Measured in the render, the lowest thing the page draws ends 9 dp above
  the bar.
- The navigation bar's icons follow the same rule as the status bar's, worked out from
  what is behind the bar rather than from the accent colour, and checked for all five
  themes in both states.
- Back while the menu is closing no longer reaches the activity. The handler used to
  switch itself off for the half second the page takes to leave, so a second press
  went through to the app behind it.

## What is new in 8.18

The menu covers the whole window, and the two marks measure the same.

- The menu was being drawn inside the page's inset padding, which had two consequences he
  found on the device: its header sat lower than the calculator's by the height of that
  padding, and a strip at the top of the window showed the calculator underneath instead
  of the menu. It is drawn in the window's own box now, outside the padding, and given
  the header's geometry so its control still lands where the header button was.
- The close mark was a little over half the size it should have been: a bar rotated 45
  degrees spans its length divided by root two, so the diagonals now take a length of
  their own, and the menu header row is top aligned so the taller crest cannot push the
  control down. Measured in the render, the menu button's centre sits at y 77.5 and the
  close mark's at y 78, in a 562 pixel wide render at 420 dpi.

## What is new in 8.17

The close mark is drawn from the menu mark's own measurements.

- 8.16 drew it with its own numbers - shorter arms and, at 45 degrees, a stroke that read
  as twice the bars' weight - so the two marks looked like two different icon sets.
- The diagonals now take the bars' length, the bars' stroke and the bars' hairline skip
  from the same three constants, and each skip sits well out along an arm at a different
  place on each diagonal, so the gaps read as pen skips in a line instead of a hole
  punched through the middle where the lines cross.
- `MenuGlyphCompareTest` renders both marks side by side at device density with no
  downscaling, which is the picture that would have caught the first version.

## What is new in 8.16

One control, and the notch earns its height back.

- The menu button and the close button are the same control in the same place now. The
  menu page's header is laid out with the calculator header's own margins and top
  offset, so the button does not move between the two states; it folds: the pen-skip
  bars draw in towards the centre and fade while two pen-skip diagonals grow out, over
  180 ms, and the same happens in reverse when the page leaves.
- The page no longer pads itself down by the whole height of the front camera, and it
  does not run up level with it either: with the status bar hidden it keeps 16 dp of air
  above the title and gives the rest of the notch's height to the display. A camera in a
  corner still gets its full height as padding, because there it would sit over the
  title; the test is the cutout's own bounding rectangles, and a centred notch is the one
  that can be reclaimed.
- What the page gains that way goes to the display box, not to the keys. The keys are the
  size he likes and stay that size; the display was the emptiest thing on the screen.

## What is new in 8.15

A menu, and the whole screen.

- The header is now the title and one button. The theme chip, the sound control and the
  info button moved into a full-screen menu that holds all five themes, all three sound
  modes, the full screen toggle and the about text, every one of them visible at once.
  Nothing in the menu opens a second page.
- The menu arrives with the launch's glitch and leaves with the same thing in reverse:
  the same 500 ms, the same settle at 330 ms, the same slices shifting at their own
  rates, the same tear lines and interference. It does not replay the thirty pre-rendered
  frames of the mark - those are a picture of the logo - it applies the same ingredients
  to the page. On a tall window the sections spread over the whole height; on a short one
  the page scrolls instead of stacking at the top.
- Full screen hides the status bar and only the status bar. The navigation buttons stay:
  his phone uses the three-button bar, and hiding it turns leaving the app into a swipe.
  The setting lives in the menu, persists, and defaults to on.
- **The insets.** The top padding is no longer `safeDrawingPadding`: it is the larger of
  the status bar and the display cutout, animated over 220 ms. So when the bar hides the
  header slides up by exactly the bar's height instead of jumping, and the notch is still
  honoured when the bar is gone. The sides and the bottom still come from the safe area,
  because the navigation bar is never hidden. The bar is hidden before the first frame is
  drawn on a cold start, so it never appears and slides away.
- The menu button ships as three bars with the pen-skip break the letters have, a break in
  a different place on each bar. The other candidate, a glyph that tears every three
  seconds, is in `MenuButton.kt` behind `MenuGlyphKind.TEAR`, ready to swap in.

## What is new in 8.14

The vibration works on the Oppo. The constant was wrong.

- 8.13 shipped a probe that fired one haptic type per long press. He ran it and
  reported which entries he could feel: VIRTUAL_KEY, LONG_PRESS, and the raw motor at
  60 ms. KEYBOARD_TAP, the constant 8.10 to 8.12 shipped, was accepted and produced
  nothing on ColorOS.
- Production now uses `HapticFeedbackConstants.VIRTUAL_KEY` for the keys and the
  launch. Everything else stays: the view road first, the Vibrator API as the
  fallback, the version-aware ordering, the three modes and the mode gate.
- The twelve-entry sweep is gone from the long press. It fires the production haptic
  once and prints one line: the mode, what the view answered, and what the phone says
  about its motor. A silent phone can still be diagnosed in one gesture without a
  test harness in a production build. The sweep itself is in git, commit de94186, if
  it is ever needed again.
- Honest state: he has not yet said whether entry 1, KEYBOARD_TAP, also vibrated. If
  it did, something other than the constant changed tonight, and that is worth
  knowing before this is called proven.

## What is new in 8.13

A measurement instead of another guess.

- 8.12 took the view road and the Oppo A91 still did not move, while ColorOS logged
  the request it accepted as `Prebaked{mEffectId=0}`: accepted, routed, and plausibly
  mapped to no effect.
- The haptic constants are a list of effect ids, and the vendor decides what each one
  plays. So the long press on the sound control now fires one entry per press and
  says which one it just fired: KEYBOARD_TAP, VIRTUAL_KEY, CLOCK_TICK, CONTEXT_CLICK,
  LONG_PRESS, TEXT_HANDLE_MOVE, CONFIRM, GESTURE_END where the API has it, then the
  system's own predefined effects (CLICK, HEAVY_CLICK, POP), then the raw motor for
  60 ms as the comparison. The line includes the sound mode, so every screenshot also
  proves the app was not in Silence.
- The production behaviour is unchanged in this build: this is a measuring instrument.
  The name that moves the phone becomes the one the keys use.
- One state drives both the icon and the gate: MainActivity holds the mode, the icon
  reads it, the keys read it through a composition local, and the launch reads it as
  a parameter. There is no second copy that could disagree.

## What is new in 8.12

The vibration takes the road the phone allows, and the sound button has its own icons.

- Below Android 13, vibration asks the view first.
  `performHapticFeedback(KEYBOARD_TAP)` goes through the window manager, which is the
  same road the system keyboard takes for vibrate-on-touch, and it is the road a
  phone that blocks direct motor access still allows: the Oppo A91 vibrates on touch
  but ignored the Vibrator API entirely. If that call returns false the Vibrator API
  is the fallback, so a device gets exactly one vibration and each phone takes
  whichever road works for it.
- `FLAG_IGNORE_GLOBAL_SETTING` is passed on those versions, and only there: it asks
  the window manager to ignore the user's touch-vibration setting, so an explicit
  Vibrate choice is not quietly undone. From Android 13 (API 33) the platform ignores
  that flag for ordinary apps - only privileged apps may override the user's
  touch-feedback setting - so an app cannot promise that. On API 33 and later the
  Vibrator API is therefore the primary road and the view is the fallback: it is the
  only road that can honour an explicit Vibrate choice when touch vibration is off.
- The long-press diagnostic now reports which road was taken - view accepted, or
  view refused and the motor fallback - along with what the phone says about its own
  motor. One screenshot settles which road a phone blocks.
- New icons for the three modes, drawn in the app's own language instead of borrowed
  from an icon set: three rising bars for Sound, the same bars with a rule through
  them for Silence, and a single bar with an arc either side for Vibrate. A slash
  across the bars was tried first and read as a scribble at header size.

## What is new in 8.11

The vibration reaches a phone, not only a tablet.

- 8.10 pulsed for 14 ms. On a linear actuator that is a crisp tap; on a rotary
  motor, which needs about 20 to 30 ms to come up to speed, it is over before the
  weight has moved. That is why the tablet buzzed and the phone did not. Keys now
  pulse for 24 ms and the launch for 30 ms.
- The pulse is built for the motor the device actually has. With amplitude control
  it is a five-step waveform that ramps up, so the motor is never asked for full
  power from a standstill; without amplitude control it is a plain `vibrate(ms)`
  call, because an effect carrying amplitudes a device cannot honour is the kind of
  thing some OEM builds drop on the floor.
- The long-press diagnostic now reports what the phone says about its own motor:
  present or missing, amplitude control, motor id, manufacturer and model, API
  level, and whether the call went through. It buzzes for 60 ms, long enough to be
  unmistakable. If it says the motor is there and the call went through and the
  phone still does not move, the app is not the problem.

## What is new in 8.10

The keys click, and sound has three modes.

**Three modes, one control.** The speaker in the header now cycles Sound, Silence,
Vibrate, and the icon says which one is on without a label: a speaker with waves,
the same speaker with a slash, and a phone with waves either side. A tap moves to
the next mode; a long press still runs the diagnostic and now reports the mode it
ran in.

- Sound: the launch sound and the key clicks, and a short pulse on both.
- Silence: no sound, no vibration.
- Vibrate: the pulses, no sound.
- A phone on silent turns Sound into Vibrate rather than making noise. That is the
  one case where the app overrides the chosen mode, and it overrides it in the
  quiet direction.
- The old on/off preference migrates: on becomes Sound, off becomes Silence.
  Nobody who had it off is moved into a mode that makes noise.

**Vibration.** The Vibrator API, not `HapticFeedbackConstants.KEYBOARD_TAP`: the
system can suppress the latter when touch vibration is off, and this is an explicit
choice by the user rather than decoration. Keys get 14 ms, the launch gets one
18 ms pulse on the same tick as frame zero, because a pattern at app open reads as
a notification. The manifest needs `android.permission.VIBRATE`, a normal
permission: install-time, no prompt, not listed on the app's permissions screen.

**The key click.** Press-down, not release: the click is fired the moment the key
goes down, from the same interaction source that drives the press animation.
Decoded before the first press, in the trampoline and again when the screen is
created, so a press never waits for a decoder. Eight streams, so a fast run of
digits overlaps the 32 ms tails instead of cutting the previous click off. Each
press plays at a rate between 0.94 and 1.06, picked at random: one sample ten times
sounds like a machine, ten near-identical pitches sound like a keyboard. The theme
key and the theme pill get no click, because they are not arithmetic.

**The clip.** He sent 32 ms at 44.1 kHz stereo, and it has no leading silence at
all: the first sample is already off zero and the attack peaks at 10 ms. Nothing
was trimmed, and it ships as 16-bit PCM WAV at 5.7 KB rather than Ogg, because for
a clip this short the codec's own delay and padding are a bigger risk than 4 KB of
APK.

## What is new in 8.9

The launch sound actually plays.

- 8.8 was silent on both of his devices. Two defects, both real:
  1. `play` was called a few milliseconds after `SoundPool.load`, and SoundPool
     plays nothing - returns 0, throws nothing - until the clip has finished
     loading.
  2. The "loaded" flag was a plain Boolean written from SoundPool's callback
     thread and read on the main thread. With no synchronisation the main thread
     is allowed to keep seeing `false` forever, so the sound could stay silent even
     after a successful load.
- Now a CountDownLatch carries the signal, the flag is volatile, and the launch
  waits for the clip - off the main thread, 400 ms ceiling - before starting the
  animation, so the picture and the sound begin on the same tick. If the clip never
  arrives, the animation starts without it: the splash can never hang.
- The play call's return value is logged, along with the load status and the ringer
  decision, so a silent launch can be diagnosed from a logcat instead of guessed at.
- A launch that stays silent can be three different things - the clip not decoding,
  `play` returning 0, or a phone that is muted or at zero media volume - and telling
  them apart used to need a cable and a logcat. **Hold the speaker switch** in the
  header: it plays the clip on the spot and says which one it was, on the screen.

## What is new in 8.8

The launch has a sound.

- The glitch clip the user supplied, shipped as Ogg Vorbis (19 KB instead of the
  190 KB PCM WAV) in `res/raw/splash_glitch.ogg`, played through a SoundPool that
  is decoded in the trampoline before the calculator draws, so the first play has
  no decoder to start.
- It starts at the same moment as frame 0, which is the moment the window
  background is replaced by the animation. Media volume, sonification content
  type, and no audio focus request: it mixes over music instead of ducking it.
- On silent it does not play. On vibrate it does.
- A speaker switch in the header, next to the privacy button, turns it off and on
  and remembers the choice. On by default.
- Cold start only, on the same gate as the animation: never on a return from the
  background, never on a rotation.

## What is new in 8.7

The still mark is the clean one, by his call.

- 8.6 showed the glitch's first frame as the static mark, which is already torn.
  He looked at it and asked for the clean mark instead: the logo first, then the
  effect.
- The window background is now the animation's settled frame - the clean mark,
  482 by 330 inside its 864 frame - drawn in the same 466.03 dp box as every
  animated frame, so the mark is the same 260 dp wide. The step from the clean mark
  into the glitch is deliberate and is not smoothed.
- Everything else is unchanged: the animation still starts at its own frame 0 and
  settles in one second, and the window still shows it from the first millisecond.

## What is new in 8.6

The static mark is the first frame of the animation, breaks and all.

- 8.4 put the mark in the window background as a VectorDrawable, and that vector
  had no pen-skip breaks in it: Android's vector format has no stroke-dasharray, and
  the breaks in the artwork are carried by a dash pattern. So the static mark was a
  different drawing from the one he approved. 8.5 took the mark out of the window
  background rather than ship that.
- Now the window background is frame 0 of the glitch itself, as a PNG, drawn at the
  same 466.03 dp the animation draws its frame at. Same source, same scale, same
  position: the static picture and the first animated frame are identical, so the
  handover is invisible and the breaks are where they belong.
- The size rule is one constant pair in `SplashFrames.kt`: the mark is 260 dp wide,
  the pack draws it at 482/864 of its frame, so the frame is 466.03 dp.

## What is new in 8.5

One size rule for the mark, and no jump at the handover.

- The mark is now **260 dp wide on every screen**. A splash mark is a brand element
  rather than a layout, which is why Android's own splash icon is a fixed size on a
  phone and a tablet alike. Before this the animation sized the mark as a share of
  the window, so it was 219 dp on his phone and 446 dp on his tablet while the
  static mark sat at 260 dp: three different sizes, and a visible jump at the start.
- The frame is scaled from the pack's own geometry: the mark occupies 482 of the
  864 px frame (measured from the alpha bounds of the settled frame), so the frame
  is drawn at 260 dp / 0.5579 and the mark inside it lands at exactly 260 dp.
- The window background now carries the colour only. A window background is
  inflated by the window manager before any of our code runs, so it cannot measure
  the window and cannot be given the same rule; and the platform's own splash icon
  on Android 12+ is sized by the system. Rather than have three copies of the mark
  at three sizes, the mark is drawn once, by the animation, at its one size. The
  static mark is therefore gone entirely, which is what the user asked for, and the
  surface before frame 0 is the same `#111114` the animation starts on.

## What is new in 8.4

The cold start stops showing a blank screen.

- The launcher entry opened a transparent window with the preview switched off. On
  a cold start that means nothing is drawn from the tap until Compose has laid out
  its first frame, which is the longest part of the launch. That was the wait
  before the first glitch frame.
- The window now carries the splash itself: the mark on `#111114`, drawn by the
  window manager while the app is still starting. The animation takes over from
  it, so the sequence is mark, glitch, calculator, with no empty screen in it.
- On Android 12 and later the system splash screen is set to the same mark on the
  same colour, so the platform's own splash no longer puts the calculator icon in
  the middle of the sequence.
- Decoding was measured, not assumed: a frame costs about 2 ms and the first one
  about 4.5 ms in the JVM harness, so decoding was never the delay.

## What is new in 8.3

The launcher icon goes back to what it was.

- 8.2 briefly replaced the app icon with the RSN 007 mark. That was wrong: the mark
  is the brand, and the app icon is the five theme icons and the switching that
  comes with them. Every launcher resource is restored to the 8.1 state: the five
  adaptive-icon XMLs, the five v33 variants and the twenty-five density PNGs.
  Nothing RSN-shaped is left anywhere in the launcher path.
- The splash is unchanged from 8.2: the pack's glitch, thirty frames, one second,
  on a cold start only.
- `store/icon-512.png` is the old icon again, so the listing matches the app.

## What is new in 8.2

The brand pack, in the app, where it belongs.

- The launch animation is now the pack's glitch, frame for frame: thirty frames,
  864 px, one second at 30 fps, shipped as WebP (367 KB for all thirty) and played
  over the calculator on a cold start. Still once per process, never on a return
  from the background, never on a rotation.
- The mark is the pack's fine cut (12 units) with its pen-skip breaks, which is the
  cut for anything large. The launcher's heavy cut is in the pack for his other
  apps; this app does not use it.
- `store/upload-key.md` is new: the steps to make the upload key in Android Studio
  and what to store where, for Play App Signing.

## What is new in 8.1

The launch animation, and the mark it lands on.

- On a cold start the app plays half a second of glitch: the RSN 007 mark cut into
  horizontal slices, the colour channels pulled apart, grain over the whole frame,
  and everything settling to a clean mark at 330 ms and holding until 500.
- It plays **once per process, on a cold start only**. Coming back from the
  background opens straight onto the calculator, and so does turning the tablet:
  the animation is gated on the first creation of the screen, not on every
  appearance.
- It costs its own 500 ms and nothing else. It is drawn over the calculator in the
  same frame rather than in front of it, so the screen underneath is already laid
  out and drawn while the animation plays.
- It is skipped entirely when the phone's animations are switched off in
  accessibility settings.
- The mark itself is the artwork the user approved, as a vector drawable
  (`res/drawable/ic_rsn007.xml`), so it is sharp at any size and needs no font.
- `store/upload-key.md` is new: the exact steps to make the upload key in Android
  Studio and what to store where, for the Play App Signing route.

## What is new in 8.0

Landscape has its own layout now, the one Anton drew.

Any wide window on its side gets it, not only a short one. The old test asked
for a window wider than it is tall *and* shorter than 600dp, which is a phone
and nothing else: a 1280 by 800 tablet stayed in the portrait layout and had its
four columns stretched across the whole screen. Width and orientation decide now,
so a tablet held sideways gets the rails too, with the keys and the rails grown
to the size of the screen and a margin measured from the short side rather than a
phone's padding spread thin over 1280dp.

The screen is split into three zones. Down the left edge, a rail holds the keys
you press once in a while: AC, the sign, the percent, backspace and the theme
key. Down the right edge, a rail holds the operators: divide, multiply,
subtract, add and equals. The middle is the display across the top, then the
digits, with the decimal point and a tall zero to their right.

The point is the shape of the keys. In a landscape window the old layout
stretched four keys across the whole width, which made them long thin bars; the
rails take the rare keys out of the number grid, so the digits come out at about
150 by 85 dp instead of 215 by 55. Nothing is under Android's 48 dp minimum.

The theme key at the bottom of the left rail is the theme button in its new
home: the theme's own dot, its name underneath. Tap it and the colours change
at once, and the launcher icon follows when you leave the app, exactly as it
does in portrait.

Portrait is untouched. The rails only appear when the window is wider than it
is tall and shorter than 600 dp, which is a phone on its side; a tablet in
landscape keeps the layout it had.

## What is new in 7.0

- **The icon changes sooner.** It is now written from `onUserLeaveHint`, which
  fires when you press home, open the app switcher or press back, rather than
  from `onStop` after the window is gone. That is the exit animation's worth of
  time earlier, which is usually enough for the launcher to draw the new icon as
  the home screen appears. A launcher that redraws late can still show the old
  icon for a moment; that part is not under the app's control.
- **One atomic package update on Android 13 and later.** A theme switch is two
  component changes (one alias on, one off). On API 33+ they go in a single
  `setComponentEnabledSettings` call, so the launcher is never told about a state
  in between. Below 13 the same writes are made one at a time, in the safe order.
  This is what the app now does about the task occasionally vanishing from the
  app switcher.
- **The screen turning off is no longer treated as leaving.** Only the leave hint
  and a finishing activity write the icon. Screen off, another app taking over
  and a rotation wait for the next launch, where the trampoline's safety net puts
  the icon right.
- **The app switcher entry has the app's icon and name.** The activity carries
  `android:icon` and `android:label`, and `setTaskDescription` keeps the icon in
  step with the theme, so the recents card no longer shows the plain Android
  robot.
- The maths, the layout, the five themes and the five icons are unchanged.

## What was new in 6.0

- **The icon changes when you leave the app, not when you tap the theme.** The
  theme button now only changes the colours and remembers the choice. The
  launcher alias is switched in `onStop`, the moment the app stops being visible,
  so the write can never happen while a window of ours is on screen. Rotations
  are skipped: they stop the activity without leaving the app.
- **The startup repair moved into the trampoline.** If the process dies before
  the icon could be written, the next launch puts it right before the calculator
  is even started, while the trampoline's transparent window is on its way out.
- The maths, the layout, the five themes and the five icons are unchanged.

## What was new in 5.0

- **Changing the theme no longer closes the app.** On ColorOS (Oppo, OnePlus,
  Realme) the first theme change after a fresh install closed the calculator
  window. The app switched off the activity-alias it had been launched through,
  and ColorOS removes a window whose component goes away, even with
  `DONT_KILL_APP` set. The process survived; the window did not.
- **The screen is no longer a launcher entry.** `MainActivity` is now a plain
  activity with no intent filter, and each of the five aliases runs a new
  `TrampolineActivity` instead: a transparent activity that starts the calculator
  and finishes immediately. The activity on screen is never a component that gets
  switched off, so switching themes cannot take it with it.
- The maths, the layout, the five themes and the five icons are unchanged.

## What was new in 4.0

- **The icon switch asks for the new icon before it gives up the old one.** In
  3.0 the app disabled the old alias first, which left a moment where the package
  had no launcher entry at all. Now the new alias is switched on first and the old
  one second, so the app is never without one. Same five icons, same five themes.
- **Fewer overrides stored.** When the state the app wants is the one the manifest
  already declares, it writes "default" instead of "enabled" or "disabled", so
  Android is not left holding a decision from an older install.
- **The switch is only written when it changes something.** Opening the app in the
  theme you already had does not touch the package at all.
- **The layout knows what a tablet is.** On anything wider than 600dp the
  calculator uses the width it is given instead of keeping a phone's side margins,
  the keys and letters grow with it, and the display panel stops growing at a
  fifth of the height so the extra room goes to the keypad rather than to empty
  space above the number. Phones look exactly as they did.
- Nothing the eye can see changed: the maths, the screens and the five icons are
  exactly the ones from 3.0.

### Whether this keeps the icon on the home screen

Honestly: it depends on the launcher, and no app can promise it.

The home screen item is pinned to a *component name*, and each theme has its own
component. Switching themes therefore always asks the launcher to remove one
component and add another. A launcher that treats a removed component as "delete
the item" deletes it, however careful the app is about the order. What the order
does fix is the other failure: a moment with no launcher entry at all, which is
what produces the "two icons, then none" behaviour some phones show.

So: try it. If the icon still leaves the home screen on your phone, the honest
options are to keep a single icon and let the themes change only inside the app,
or to accept dragging the icon back after each switch. See "Limits, honestly".

## What is new in 3.0

- **The app icon follows the theme.** Pick Matrix and the icon on the home screen
  turns phosphor green. Pick Paper and it turns cream with a burnt orange screen.
  Five themes, five icons, all drawn from the same palettes the app uses.
- **The hint line at the bottom is gone.** The keypad takes that space back, so
  the keys are a little taller. The hardware keyboard still works exactly as
  before: digits, Enter for equals, Esc to clear.
- The maths did not change. Not one line of `CalcEngine.kt` is different.

## What was new in 2.0

- **It fills the screen.** No card, no border, no margin. The display takes the
  space above the keypad and the keys stretch to fill the rest, on any screen.
- **Five themes**, chosen with one button in the top right corner. Each tap moves
  to the next theme and the phone remembers your choice.

The five themes, in the order the button visits them:

| Theme | What it is |
| --- | --- |
| **Amber** | The original dark look, the one from the web page. This is where you start. |
| **Matrix** | Near-black with phosphor green, in a monospace font. |
| **Grayscale** | No colour at all. The numbers are the only thing that stands out. |
| **Ocean** | Deep navy with a cyan accent. |
| **Paper** | The light one: warm paper, charcoal ink, burnt orange for the operators. |

## The Play build

Version 8.0 is the first build aimed at Google Play as well as at a phone.

- `compileSdk` and `targetSdk` are 36 (Android 16), which is what Play requires
  for new apps from 31 August 2026. The plugins that make that possible are
  Android Gradle Plugin 8.13.2, Kotlin 2.2.20 and Gradle 8.13.
- `./gradlew bundleRelease` produces the `.aab` Play wants. The `.apk` is still
  built, for installing by hand.
- The app carries its own privacy policy link: the small i-in-a-circle next to
  the theme pill (portrait) or at the top left of the display (landscape). It
  opens <https://nastybaster.github.io/pocket-calc-android/privacy/>, which is
  the page in `docs/privacy/index.html` in this repository.
- The app still has no network access and still collects nothing. The manifest
  carries `android.permission.VIBRATE`, for the Vibrate sound mode, and
  `com.nastybaster.pocketcalc.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, a marker
  the Android support library adds for itself. Neither grants access to anything
  and neither is shown to the user: VIBRATE is a normal permission, granted at
  install with no prompt, and it is not listed on the app's permissions screen.

## Install it on a phone

1. Copy `PocketCalculator-7.0.apk` to the phone (USB cable, Google Drive,
   Telegram to yourself, anything works).
2. Tap the file. Android asks whether to allow installs from that app; allow it.
3. Tap Install. The app appears in the launcher as **Pocket Calculator**.

Version 8.0 is signed with the same key as 7.0 and the versions before it, so it
installs straight over the app you already have, as an update. Nothing is lost,
including the theme you picked.

This update does not move the launcher entry again, so the icon should stay where
it is. (3.0 did move it, which is why that version asked for the icon to be
dragged back out of the app drawer once.)

If Play Protect shows a warning, that is normal for any app that did not come
from Play. Tap "Install anyway".

## Open it in Android Studio

1. Android Studio, **File > Open**, pick this folder (the one with
   `settings.gradle.kts` in it). Open the folder, not a file inside it.
2. Wait for the first sync. Studio downloads the Android plugin and Compose.
3. Press Run. Studio asks for a device or starts an emulator.

Android Studio creates `local.properties` itself. If you build from the command
line instead, that file must point at your Android SDK:

```
sdk.dir=/home/you/Android/Sdk
```

## Build from the command line

You need JDK 21 and the Android SDK (platform 36 and build-tools 36.0.0).

JDK 21 and not 17 because of the screenshot tests: Paparazzi, the plugin that
renders the screens inside the unit-test JVM, needs 21 to run. The app itself
still compiles to Java 17 bytecode, so nothing about it changes for the phone.
Android Studio's own bundled JDK is 21, so opening the project in Studio needs
no setup.

```
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease     # app/build/outputs/apk/release/app-release.apk
./gradlew bundleRelease       # app/build/outputs/bundle/release/app-release.aab  (this is the Play upload file)
./gradlew test                # 50 tests: the calculator, the themes, the icon, two screen renders
./gradlew recordPaparazziDebug --tests '*StoreShot*'   # re-draws the store screenshots
./gradlew installRelease      # installs straight to a connected phone
```

`bundleRelease` needs `keystore.properties` and the key it names; without them
the bundle still builds but comes out unsigned, and Play will not take an
unsigned bundle.

## The files, one line each

```
settings.gradle.kts            which modules exist, where plugins come from
build.gradle.kts               the plugins, with their versions
gradle.properties              memory settings and AndroidX switches
gradlew, gradlew.bat           the Gradle wrapper: builds without installing Gradle
keystore.properties            the signing password, kept out of the build script
pocketcalc-release.jks         the key that signs the APK

app/build.gradle.kts           app id, version, SDK levels, dependencies, signing
app/src/main/AndroidManifest.xml   tells Android the app exists and has one screen

app/src/main/java/com/nastybaster/pocketcalc/
    CalcEngine.kt              all the arithmetic and the display formatting
    Keyboard.kt                turns a hardware key press into a calculator action
    LauncherIcon.kt            switches the home screen icon to match the theme
    TrampolineActivity.kt      what the launcher entries run: starts the screen, exits
    MainActivity.kt            creates the screen, holds the state, remembers the theme
    ui/CalcTheme.kt            the five palettes, the theme list, the theme wrapper
    ui/ThemeStore.kt           saves the chosen theme on the phone
    ui/CalcScreen.kt           the layout: header, display, keypad, keys
    ui/BackspaceIcon.kt        the delete icon, drawn as a vector

app/src/test/java/.../CalcEngineTest.kt    19 tests for the arithmetic
app/src/test/java/.../CalcThemeTest.kt     6 tests for the theme list
app/src/test/java/.../LauncherIconTest.kt  9 tests: the five aliases exist, and the
                                            switch turns the new one on before the old one off
app/src/test/java/.../LauncherStructureTest.kt  4 tests: the screen is not a launcher
                                            entry, and every alias runs the trampoline
app/src/test/java/.../IconTimingTest.kt    9 tests: when the icon may be written, the
                                            batched write on 13+, the switcher icons

app/src/main/res/
    values/strings.xml         text used by the app
    values/colors.xml          the two colours Android itself needs
    values/themes.xml          a dark window with no title bar
    drawable/ic_launcher_*_bg.xml     one background per theme: the glow, fading down
    drawable/ic_launcher_*_fg.xml     one glyph per theme: the screen bar and six keys
    mipmap-anydpi-v26/ic_launcher_*.xml   adaptive icons, Android 8 and newer
    mipmap-anydpi-v33/ic_launcher_*.xml   the same, plus Android 13's themed icons
    mipmap-*/ic_launcher_*.png        flat icons for Android 7, which cannot use those
```

## How it works, in four ideas

**One state object.** `CalcState` is a data class holding everything: the digits
being typed, the number waiting for an operation, the pending operator, an error
message. It is immutable. Nothing in the app ever changes it.

**One function.** `reduce(action)` takes the current state and one action and
returns a new state. Every key press is the same sentence: "here is the state,
here is what the user pressed, give me the next state". That function is in
`CalcEngine.kt` and it has no Android code in it, which is why the tests can run
on a laptop without a phone.

**The screen only draws.** `CalcScreen` reads the state and paints it. It does no
arithmetic. When you press a key it reports the action upward, the activity
reduces it, the state changes, and Compose redraws the parts that changed.

**A theme is a list of colours.** `CalcPalette` in `ui/CalcTheme.kt` holds every
colour the app uses, and there are five of them. `CalcTheme` is the list, and its
`next()` function is the whole theme button: take the next one in the list. The
screen reads the colours from `LocalCalcPalette`, which means no composable has
to be handed a palette by hand. `ThemeStore` writes the name of the chosen theme
into SharedPreferences, a small file Android keeps for the app, and reads it back
when the app starts.

That split is the whole lesson. Logic on one side, pixels on the other, and
colours kept away from both.

## How the icon follows the theme

Android has no call that says "change this app's icon". What it has instead is
`activity-alias`: an extra manifest entry that points at an activity that already
exists and can carry its own icon and label. The app declares five of them, one
per theme, and `MainActivity` itself has no launcher entry any more. The home
screen lists whichever aliases are enabled, so the whole trick is to keep exactly
one of them on.

Since 5.0 the aliases point at `TrampolineActivity`, not at the screen. It is a
transparent activity with no content: it starts `MainActivity` and finishes
immediately, in the same task. The reason is in the 5.0 notes above: on ColorOS,
switching off the alias an app was started through closes the window that alias
opened. With the screen sitting behind a trampoline, the component being switched
off is never the component on screen.

`LauncherIcon.kt` does that in about a hundred lines. `apply(context, theme)`
asks `plan(...)` what to write, and `plan` is a plain function with no Android in
it, which is why the order can be tested: the enable of the new alias always
comes first, and the disables of the old ones after it. Writing them the other
way round leaves a moment in which the package has no launcher entry at all, and
a launcher that looks during that moment has nothing to draw.

Every write goes through `PackageManager.setComponentEnabledSetting` with
`DONT_KILL_APP`, so the app is not killed in the middle of a tap. Nothing is
written when the state is already right: opening the app in the theme you already
had does not touch the package. And where the manifest already declares the state
the app wants, it writes `COMPONENT_ENABLED_STATE_DEFAULT` instead of an explicit
enabled or disabled, which keeps stored overrides to the minimum.

`apply` does not run when the theme button is tapped. It runs on the way out:
`onUserLeaveHint` for home, the app switcher and the back key, and `onStop` when
the activity is finishing. A rotation, a screen-off or another app taking over
does not write anything; the trampoline's safety net at the next launch catches
those. Nothing is written while the screen is in use, which is the rule this whole
design exists to keep.

There is a safety net for the case where the write never happened (force stop, a
crash, a reboot in the middle): `TrampolineActivity` puts the icon right on the
way in, before the calculator is started, while its own window is transparent and
about to disappear. On the normal path that costs nothing, because `plan()`
returns no writes when the icon already matches.

The alias name is built from the theme name (`MainActivity` + `Amber`), so the
Kotlin and the manifest cannot drift apart in silence, and one test opens
`AndroidManifest.xml` to check the five aliases are really there.

What the launcher does when the alias changes is up to the launcher, and this is
where the feature is fragile. The home screen item belongs to one component; a
new theme is a different component. Launchers built on AOSP's Launcher3 remove an
item whose component has gone away, and put the new component in the app drawer,
not on the home screen. Others duplicate the icon instead of moving it. A few
redraw in place and everything just works.

The reordering in 4.0 removes the worst of it (the moment with no launcher entry,
which is what produces "two icons, then none"), but it cannot make a launcher keep
an item it has decided to delete. Nothing is lost when the icon goes: the app, its
settings and the chosen theme are untouched, and the icon comes back by dragging
it out of the app drawer.

## Things worth trying next

- Add a sixth theme. Copy one palette in `ui/CalcTheme.kt`, change the colours,
  add it to `CalcTheme`, then draw a sixth icon and add a sixth alias. The button
  picks it up on its own.
- Make the theme button open a small list of themes instead of cycling, so you
  can jump to one. The state for that is "which theme" plus "is the list open".
- Animate the colour change with `animateColorAsState`, so the screen fades from
  one theme into the next instead of switching.
- Add a history line: keep the last ten results in the state and show them.
- Add a memory key (M+, MR) and see how much of `CalcEngine.kt` has to change.
- Rotate the phone. It survives, because the state is rebuilt from scratch; now
  make it keep the number too (`rememberSaveable`).
- Write a test for something that feels wrong when you use it, then fix it.

## Limits, honestly

- The web version uses the Inter font. This app uses the system font, because
  bundling a font file adds weight and a licence to carry. The Matrix theme uses
  the phone's monospace font instead, which is the point of that theme.
- The icon switch depends on the launcher. Some keep the icon in place, some move
  it to the app drawer and some duplicate it. 4.0 makes the switch as safe as an
  app can make it, but no app can stop a launcher from deleting an item whose
  component changed. If your phone is one of the ones that drops it, the
  alternative is a single fixed icon with the themes changing only inside the app:
  remove the four extra aliases, put the MAIN/LAUNCHER filter back on
  `MainActivity`, and delete `LauncherIcon.apply` calls. That is a smaller app and
  a duller feature, which is the trade.
- The theme button only goes forward. Five taps is a full circle, which is fine
  for five themes and would not be fine for fifteen.
- It is English only. The few lines of text are in `strings.xml`.
- It keeps no history and no memory keys. The web version does not either.
- The signing key is not in this repository. `.gitignore` keeps out
  `pocketcalc-release.jks`, any other `*.jks` and `keystore.properties`, because
  a key and its password in a public repository are a key anyone can sign with.
  Keep your own copy of both somewhere private; the app builds unsigned without
  them. For Play, use a fresh upload key with Play App Signing turned on, not
  the old sideloading key: a new signature means any phone with the old build
  has to uninstall it before installing the Play version.
- The old `pocketcalc-release.jks` in the 8.0 zip is a personal key for
  installing on your own phone. Its password is written in the zip's
  `keystore.properties`, so treat it as public and never as a store key.
