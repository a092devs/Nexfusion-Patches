package io.github.a092devs.nexfusion.morphe.youtube.layout.captions

import app.morphe.extension.youtube.patches.captions.AutoCaptionsPatch
import app.morphe.extension.youtube.settings.preference.captions.KnownCaptionLanguagesPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_26_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.onCreateHook
import io.github.a092devs.nexfusion.patch

val AutoCaptions = patch(
    name = "Auto captions",
    description = "Adds an option to disable captions from being automatically enabled.",
    use = false,
) {
    dependsOn(VersionCheck)

    PreferenceScreen.PLAYER.addPreferences(
        ListPreference("morphe_auto_captions_style"),
        NonInteractivePreference(
            "morphe_caption_known_audio_languages",
            tag = KnownCaptionLanguagesPreference::class.java,
            selectable = true,
            summaryKey = "morphe_caption_known_audio_languages_summary",
        ),
    )

    // TODO disableAutoCaptions

    onCreateHook.add { AutoCaptionsPatch.newVideoStarted(it) }

    StartVideoInformerFingerprint.hookMethod {
        before { AutoCaptionsPatch.videoInformationLoaded() }
    }

    // Disable mute auto captions feature flag.
    if (is_20_26_or_greater) {
        insertLiteralOverride(45692436L, AutoCaptionsPatch::disableMuteAutoCaptions)
    }
}
