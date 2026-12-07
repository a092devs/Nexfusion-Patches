package io.github.a092devs.nexfusion.morphe.youtube.video.livestream

import app.morphe.extension.youtube.patches.playback.livestream.RememberLiveStreamPositionPatch
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.noTitleUnsortedPreferenceCategory
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.morphe.youtube.video.information.onCreateHook
import io.github.a092devs.nexfusion.morphe.youtube.video.information.videoTimeHooks
import io.github.a092devs.nexfusion.patch

val RememberLiveStreamPosition = patch(
    name = "Remember live stream playback position",
    description = "Adds an option to remember the playback position of an ongoing live stream " +
        "and resume from there when reopening that live stream.",
    use = false,
) {
    dependsOn(VideoInformationPatch)

    PreferenceScreen.VIDEO.addPreferences(
        noTitleUnsortedPreferenceCategory(
            SwitchPreference("morphe_remember_live_stream_position", summary = true)
        )
    )

    onCreateHook.add(RememberLiveStreamPositionPatch::newVideoStarted)
    videoTimeHooks.add(RememberLiveStreamPositionPatch::videoTimeChanged)
}
