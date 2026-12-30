package io.github.a092devs.nexfusion.morphe.youtube.interaction.seekbar

import app.morphe.extension.youtube.patches.HideSeekbarPatch
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_28_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_36_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.shared.seekbarOnDrawFingerprint
import io.github.a092devs.nexfusion.patch

val hideSeekbarPatch = patch(
    name = "Hide seekbar",
    description = "Adds an option to hide the seekbar.",
    use = false,
) {
    dependsOn(VersionCheck)

    PreferenceScreen.SEEKBAR.addPreferences(
        SwitchPreference("morphe_hide_seekbar"),
        SwitchPreference("morphe_hide_seekbar_thumbnail", summary = true),
    )

    if (is_20_28_or_greater && !is_21_36_or_greater) {
        PreferenceScreen.SEEKBAR.addPreferences(
            SwitchPreference("morphe_fullscreen_large_seekbar"),
        )
        insertLiteralOverride(45691569L, HideSeekbarPatch::useFullscreenLargeSeekbar)
    }

    ::seekbarOnDrawFingerprint.hookMethod {
        before { param ->
            if (HideSeekbarPatch.hideSeekbar()) {
                param.result = null
            }
        }
    }
}
