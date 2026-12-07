/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3291
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package io.github.a092devs.nexfusion.morphe.music.layout.orientation

import android.app.Activity
import app.morphe.extension.music.patches.ForcePortraitOrientationPatch
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.music.shared.MusicActivityOnCreateFingerprint
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.patch

val ForcePortraitOrientation = patch(
    name = "Force portrait orientation",
    description = "Adds an option to keep the app in portrait orientation when the device is rotated.",
    use = false,
) {
    dependsOn(SettingsHook)

    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_music_force_portrait_orientation", summary = true)
    )

    MusicActivityOnCreateFingerprint.hookMethod {
        before { param ->
            val activity = param.thisObject as? Activity ?: return@before
            ForcePortraitOrientationPatch.setRequestedOrientation(activity)
        }
    }
}
