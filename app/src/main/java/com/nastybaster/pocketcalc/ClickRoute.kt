package com.nastybaster.pocketcalc

/**
 * Which road a key click takes to the speaker.
 *
 * Two are possible and only one of them is always audible:
 *
 *  - [PLATFORM] is `View.playSoundEffect(CLICK)`: the platform's own key click,
 *    played from a track the system already has open, which is the shortest and
 *    lowest latency route there is. It is also the one the platform is free to
 *    silence - the touch-sound setting switches that track off wholesale, and then
 *    the click simply does not happen.
 *  - [APP_CLIP] is our own preloaded SoundPool clip on USAGE_ASSISTANCE_SONIFICATION.
 *    It costs a little more latency, and it is ours: no system toggle can silence it,
 *    only our own Sound mode and the ringer.
 *
 * The rule is therefore: take the fast road when the phone will play it, and the
 * road we control when it will not. Kept as a pure function so the choice can be
 * tested without a device, a Robolectric runtime or an audio stack.
 */
internal enum class ClickRoute { PLATFORM, APP_CLIP }

internal fun clickRoute(soundEffectsEnabled: Boolean): ClickRoute =
    if (soundEffectsEnabled) ClickRoute.PLATFORM else ClickRoute.APP_CLIP
