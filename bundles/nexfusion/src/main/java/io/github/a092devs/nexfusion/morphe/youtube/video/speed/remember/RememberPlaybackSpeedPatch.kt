package io.github.a092devs.nexfusion.morphe.youtube.video.speed.remember

import app.morphe.extension.youtube.patches.playback.speed.CustomPlaybackSpeedPatch as ExtCustomPlaybackSpeed
import app.morphe.extension.youtube.patches.playback.speed.RememberPlaybackSpeedPatch
import app.morphe.extension.youtube.settings.preference.CustomVideoSpeedListPreference
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_11_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.shared.InitializePlaybackSpeedValuesFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.video.information.PlaybackSpeedMenu
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.morphe.youtube.video.information.onCreateHook
import io.github.a092devs.nexfusion.morphe.youtube.video.information.userSelectedPlaybackSpeedHook
import io.github.a092devs.nexfusion.morphe.youtube.video.speed.custom.CustomPlaybackSpeed
import io.github.a092devs.nexfusion.morphe.youtube.video.speed.settingsMenuVideoSpeedGroup
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.VideoId
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.hookPlayerResponseVideoId
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private object SpeedmasterStartFingerprint : Fingerprint(
    filters = listOf(
        literal(307700L),
        literal(2.0f),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = listOf("F"),
            returnType = "V",
        ),
    ),
)

private val speedmasterSetSpeedMethodRef = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    SpeedmasterStartFingerprint.instructionMatches.last().instruction.methodRef!!
}

val RememberPlaybackSpeed = patch {
    dependsOn(
        VideoId,
        VideoInformationPatch,
        CustomPlaybackSpeed,
        VersionCheck,
    )

    settingsMenuVideoSpeedGroup.addAll(
        listOf(
            ListPreference(
                key = "morphe_playback_speed_default",
                // Entries and values are set by the extension code based on the actual speeds available.
                entriesKey = null,
                entryValuesKey = null,
                tag = CustomVideoSpeedListPreference::class.java
            ),
            ListPreference(
                key = "morphe_playback_audio_pitch_default",
                // List is shared with video speeds.
                entriesKey = null,
                entryValuesKey = null,
                tag = CustomVideoSpeedListPreference::class.java
            ),
            SwitchPreference("morphe_remember_playback_speed_last_selected", summary = true),
            SwitchPreference("morphe_remember_playback_speed_last_selected_toast", summary = true),
            SwitchPreference("morphe_disable_playback_speed_music", summary = true),
            SwitchPreference("morphe_shorts_remember_playback_speed", summary = true),
        )
    )

    // The Shorts speed belongs with the other Shorts settings.
    PreferenceScreen.SHORTS.addPreferences(
        ListPreference(
            key = "morphe_shorts_playback_speed_default",
            // Entries and values are set by the extension code based on the actual speeds available.
            entriesKey = null,
            entryValuesKey = null,
            tag = CustomVideoSpeedListPreference::class.java
        )
    )

    onCreateHook.add { RememberPlaybackSpeedPatch.newVideoStarted(it) }

    userSelectedPlaybackSpeedHook.add { RememberPlaybackSpeedPatch.userSelectedPlaybackSpeed(it) }

    hookPlayerResponseVideoId(RememberPlaybackSpeedPatch::preloadMusicVideoFetch)

    /*
     * Hook the code that is called when the playback speeds are initialized, and sets the playback speed
     */
    InitializePlaybackSpeedValuesFingerprint.hookMethod {
        before {
            RememberPlaybackSpeedPatch.setDefaultPlaybackSpeed(PlaybackSpeedMenu(it.thisObject))
        }
    }

    if (is_21_11_or_greater) {
        try {
            val setSpeedMethod = ::speedmasterSetSpeedMethodRef.method
            SpeedmasterStartFingerprint.hookMethod(
                scopedHook(setSpeedMethod) {
                    before { param ->
                        RememberPlaybackSpeedPatch.onSpeedmasterStarted()
                        val speed = param.args.getOrNull(0) as? Float
                        if (speed == 2.0f) {
                            param.args[0] = ExtCustomPlaybackSpeed.getTapAndHoldSpeed()
                        }
                    }
                },
            )
            val resId = app.morphe.extension.shared.ResourceUtils.getStringIdentifier("reel_speedmaster_indicator_text")
            if (resId != 0) {
                val getStringMethod = android.content.Context::class.java.getMethod("getString", Int::class.javaPrimitiveType)
                SpeedmasterStartFingerprint.hookMethod(
                    scopedHook(getStringMethod) {
                        after { param ->
                            if (param.args.getOrNull(0) == resId) {
                                val text = param.result as? String ?: return@after
                                param.result = ExtCustomPlaybackSpeed.getShortsTapAndHoldText(text)
                            }
                        }
                    },
                )
            }
        } catch (t: Throwable) {
            PatcherLog.info(t) { "RememberPlaybackSpeed: Speedmaster hook skipped" }
        }
    }
}
