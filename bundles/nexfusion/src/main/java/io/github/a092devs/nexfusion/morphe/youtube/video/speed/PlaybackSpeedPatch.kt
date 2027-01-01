package io.github.a092devs.nexfusion.morphe.youtube.video.speed

import app.morphe.extension.shared.settings.preference.NoTitlePreferenceCategory
import app.morphe.extension.youtube.patches.VideoInformation
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.BasePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.speed.button.PlaybackSpeedButton
import io.github.a092devs.nexfusion.morphe.youtube.video.speed.custom.CustomPlaybackSpeed
import io.github.a092devs.nexfusion.morphe.youtube.video.speed.remember.RememberPlaybackSpeed
import io.github.a092devs.nexfusion.morphe.youtube.video.speed.shorts.ShortsPlaybackSpeedFlyout
import io.github.a092devs.nexfusion.morphe.youtube.video.speed.shorts.ShortsSpeedLock
import io.github.a092devs.nexfusion.patch

/**
 * Speed menu settings.  Used to organize all speed related settings together.
 */
internal val settingsMenuVideoSpeedGroup = mutableSetOf<BasePreference>()

@Suppress("unused")
val PlaybackSpeed = patch(
    name = "Playback speed",
    description = "Adds options to customize available playback speeds, set a default playback speed, " +
            "and show a speed dialog button in the video player.",
    use = false,
) {
    dependsOn(
        CustomPlaybackSpeed,
        RememberPlaybackSpeed,
        PlaybackSpeedButton,
        ShortsPlaybackSpeedFlyout,
        ShortsSpeedLock,
    )

    setExtensionIsPatchIncluded(VideoInformation::class.java)

    PreferenceScreen.VIDEO.addPreferences(
        PreferenceCategory(
            key = "morphe_zz_video_key", // Dummy key to force the speed settings last.
            titleKey = null,
            sorting = Sorting.UNSORTED,
            tag = NoTitlePreferenceCategory::class.java,
            preferences = settingsMenuVideoSpeedGroup.apply {
                add(io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference("morphe_show_remaining_time", summary = true))
            }
        )
    )
}

