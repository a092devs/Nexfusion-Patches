package io.github.a092devs.nexfusion.morphe.youtube.video.speed.replay

import app.morphe.extension.shared.settings.preference.SeekBarPreference
import app.morphe.extension.youtube.videoplayer.ReplayVideoButton
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.noTitleUnsortedPreferenceCategory
import io.github.a092devs.nexfusion.morphe.youtube.interaction.swipecontrols.SwipeControls
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay.PlayerOverlayButtonsSettings
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay.addPlayerOverlayPreferences
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.buttons.addPlayerBottomButton
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.buttons.playerOverlayButtonsHook
import io.github.a092devs.nexfusion.morphe.youtube.video.information.SeekFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.video.information.SeekRelativeFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.morphe.youtube.video.information.onCreateHook
import io.github.a092devs.nexfusion.patch

val ReplaySlower = patch(
    name = "Replay slower button",
    description = "Adds options to rewind and play part of the video at a slower speed, with a player button or by swiping left on the video.",
    use = false,
) {
    dependsOn(
        VideoInformationPatch,
        PlayerOverlayButtonsSettings,
        playerOverlayButtonsHook,
        SwipeControls,
    )

    setExtensionIsPatchIncluded(ReplayVideoButton::class.java)

    addPlayerOverlayPreferences(
        noTitleUnsortedPreferenceCategory(
            SwitchPreference("morphe_replay_video_button", summary = true),
            SwitchPreference("morphe_replay_video_swipe", summary = true),
            NonInteractivePreference(
                "morphe_replay_video_seconds",
                tag = SeekBarPreference::class.java,
                selectable = true,
            ),
            NonInteractivePreference(
                "morphe_replay_video_slow_seconds",
                tag = SeekBarPreference::class.java,
                selectable = true,
            ),
            TextPreference("morphe_replay_video_speed", inputType = InputType.NUMBER_DECIMAL),
        ),
    )

    addPlayerBottomButton(ReplayVideoButton::initializeButton)

    runCatching {
        SeekFingerprint.hookMethod {
            before { ReplayVideoButton.onSeek() }
        }
        SeekRelativeFingerprint.hookMethod {
            before { ReplayVideoButton.onSeek() }
        }
    }.onFailure {
        PatcherLog.info(it) { "ReplaySlower: seek hooks skipped" }
    }

    onCreateHook.add { ReplayVideoButton.newVideoStarted(it) }
}
