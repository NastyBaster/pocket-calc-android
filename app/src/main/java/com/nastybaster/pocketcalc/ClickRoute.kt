package com.nastybaster.pocketcalc

/**
 * Which road a key click takes to the speaker.
 *
 * Two are possible and neither is always audible on its own:
 *
 *  - [PLATFORM] is `View.playSoundEffect(CLICK)`: the platform's own key click,
 *    played from a track the system already has open, which is the shortest and
 *    lowest latency route there is. It is also the one two switches can silence:
 *    the system-wide sound-effects setting, and the view's own
 *    `isSoundEffectsEnabled` flag. Either one off and the call returns without a
 *    sound.
 *  - [APP_CLIP] is our own preloaded SoundPool clip on USAGE_ASSISTANCE_SONIFICATION.
 *    It costs a little more latency, and it is ours: no system or view switch can
 *    silence it, only our own Sound mode and the ringer.
 *
 * So the rule is: take the fast road when the phone will play it, our own road when
 * it will not, and the fast road again in the one case where our road is not ready
 * yet - a press that lands before the clip has finished decoding should be an early
 * click, not a silent one.
 *
 * Kept as a pure function so the whole table can be tested without a device, a
 * Robolectric runtime or an audio stack.
 */
internal enum class ClickRoute { PLATFORM, APP_CLIP }

internal fun clickRoute(
    soundEffectsEnabled: Boolean,
    viewSoundEffectsEnabled: Boolean,
    clipReady: Boolean
): ClickRoute = when {
    soundEffectsEnabled && viewSoundEffectsEnabled -> ClickRoute.PLATFORM
    clipReady -> ClickRoute.APP_CLIP
    else -> ClickRoute.PLATFORM
}
