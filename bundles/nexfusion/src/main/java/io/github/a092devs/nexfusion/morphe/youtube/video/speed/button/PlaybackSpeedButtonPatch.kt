package io.github.a092devs.nexfusion.morphe.youtube.video.speed.button

import app.morphe.extension.youtube.videoplayer.PlaybackSpeedDialogButton
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.noTitleUnsortedPreferenceCategory
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay.addPlayerOverlayPreferences
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.buttons.addPlayerBottomButton
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.buttons.playerOverlayButtonsHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols.LegacyPlayerControls
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.morphe.youtube.video.information.userSelectedPlaybackSpeedHook
import io.github.a092devs.nexfusion.morphe.youtube.video.information.videoSpeedChangedHook
import io.github.a092devs.nexfusion.morphe.youtube.video.speed.custom.CustomPlaybackSpeed
import io.github.a092devs.nexfusion.patch

val PlaybackSpeedButton = patch(
    description = "Adds the option to display playback speed dialog button in the video player.",
) {
    dependsOn(
        CustomPlaybackSpeed,
        LegacyPlayerControls,
        playerOverlayButtonsHook,
        VideoInformationPatch,
    )

    addPlayerOverlayPreferences(
        noTitleUnsortedPreferenceCategory(
            ListPreference(
                key = "morphe_playback_speed_button",
                titleKey = "morphe_playback_speed_dialog_button_title"
            ),
            NonInteractivePreference(
                "morphe_playback_speed_button_cycle_speeds",
                summaryKey = null,
                tag = app.morphe.extension.youtube.settings.preference.PlaybackSpeedCyclePreference::class.java,
                selectable = true,
            ),
        )
    )

    addPlayerBottomButton(PlaybackSpeedDialogButton::initializeButton)

    videoSpeedChangedHook.add { PlaybackSpeedDialogButton.videoSpeedChanged(it) }
    userSelectedPlaybackSpeedHook.add { PlaybackSpeedDialogButton.videoSpeedChanged(it) }
}

