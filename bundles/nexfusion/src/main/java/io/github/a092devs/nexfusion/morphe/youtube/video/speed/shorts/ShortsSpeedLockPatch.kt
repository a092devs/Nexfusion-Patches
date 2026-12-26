/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/6811
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package io.github.a092devs.nexfusion.morphe.youtube.video.speed.shorts

import android.app.Activity
import app.morphe.extension.shared.Logger
import app.morphe.extension.youtube.patches.playback.speed.ShortsSpeedLockPatch as ExtShortsSpeedLock
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.shared.YouTubeActivityOnCreateFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.morphe.youtube.video.speed.custom.CustomPlaybackSpeed
import io.github.a092devs.nexfusion.patch

internal val ShortsSpeedLock = patch(
    description = "Adds an option to hold the side of a Short to play faster, and slide down to keep that speed.",
) {
    dependsOn(
        VideoInformationPatch,
        CustomPlaybackSpeed,
    )

    PreferenceScreen.SHORTS.addPreferences(
        SwitchPreference("morphe_shorts_speed_lock", summary = true)
    )

    runCatching {
        YouTubeActivityOnCreateFingerprint.hookMethod {
            before { param ->
                val activity = param.thisObject as? Activity ?: return@before
                ExtShortsSpeedLock.initialize(activity)
            }
        }
    }.onFailure {
        Logger.printException({ "ShortsSpeedLock: YouTubeActivityOnCreate hook failed" }, it)
    }
}
