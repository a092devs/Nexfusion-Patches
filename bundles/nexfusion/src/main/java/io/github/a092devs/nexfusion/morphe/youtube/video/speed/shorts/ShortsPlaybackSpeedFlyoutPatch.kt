package io.github.a092devs.nexfusion.morphe.youtube.video.speed.shorts

import app.morphe.extension.youtube.patches.playback.speed.ShortsPlaybackSpeedFlyoutPatch
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.morphe.youtube.video.speed.custom.CustomPlaybackSpeed
import io.github.a092devs.nexfusion.patch

internal val ShortsPlaybackSpeedFlyout = patch(
    description = "Adds a playback speed item to the flyout menu of the Shorts player.",
) {
    dependsOn(
        VideoInformationPatch,
        CustomPlaybackSpeed,
    )

    PreferenceScreen.SHORTS.addPreferences(
        SwitchPreference("morphe_shorts_playback_speed_flyout_button", summary = true)
    )

    setExtensionIsPatchIncluded(ShortsPlaybackSpeedFlyoutPatch::class.java)
}
