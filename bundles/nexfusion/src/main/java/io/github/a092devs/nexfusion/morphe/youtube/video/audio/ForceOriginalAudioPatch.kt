package io.github.a092devs.nexfusion.morphe.youtube.video.audio

import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.shared.misc.audio.tracks.forceOriginalAudioPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_26_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_45_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.shared.YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE
import io.github.a092devs.nexfusion.morphe.youtube.shared.YouTubeActivityOnCreateFingerprint

private object MainActivityOnStopFingerprint : Fingerprint(
    definingClass = YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE,
    name = "onStop",
    returnType = "V",
    parameters = listOf(),
)

val ForceOriginalAudio = forceOriginalAudioPatch(
    block =  {
        dependsOn(
            VersionCheck
        )
    },
    // Localized audio track flag was removed in 21.26+
    fixUseLocalizedAudioTrackFlag = { !is_21_26_or_greater },
    fixVideoFormatsMaxFrameRateFlag = { !is_21_45_or_greater },
    forcedServerAdaptiveStreaming = { is_21_26_or_greater },
    shortsQualityMenuController = true,
    mainActivityOnCreateFingerprint = YouTubeActivityOnCreateFingerprint,
    subclassExtensionClassDescriptor = "Lapp/morphe/extension/youtube/patches/ForceOriginalAudioPatch;",
    preferenceScreen = PreferenceScreen.VIDEO,
    executeBlock = {
        if (!is_21_45_or_greater) {
            runCatching {
                MainActivityOnStopFingerprint.hookMethod {
                    before {
                        app.morphe.extension.youtube.patches.ForceOriginalAudioPatch.onAppBackgrounded()
                    }
                }
            }
        }
    },
)
