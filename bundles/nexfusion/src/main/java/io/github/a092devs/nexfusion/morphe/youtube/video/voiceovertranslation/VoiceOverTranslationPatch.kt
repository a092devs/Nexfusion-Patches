package io.github.a092devs.nexfusion.morphe.youtube.video.voiceovertranslation

import app.morphe.extension.shared.settings.preference.SeekBarPreference
import app.morphe.extension.youtube.patches.voiceovertranslation.VoiceOverTranslationPatch
import app.morphe.extension.youtube.settings.preference.VoiceOverTranslationModelPreference
import app.morphe.extension.youtube.settings.preference.VoiceOverTranslationMyMemoryInfoPreference
import app.morphe.extension.youtube.settings.preference.VoiceOverTranslationOpenRouterInfoPreference
import app.morphe.extension.youtube.settings.preference.VoiceOverTranslationVoicePreference
import app.morphe.extension.youtube.settings.preference.VoiceOverTranslationYandexAccountPreference
import app.morphe.extension.youtube.videoplayer.VoiceOverTranslationButton
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.buttons.addPlayerBottomButton
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.buttons.playerOverlayButtonsHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.videoTimeHooks
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.videoIdHooks
import io.github.a092devs.nexfusion.patch

val VoiceOverTranslation = patch(
    name = "Voice over translation",
    description = "Adds additional voice over languages using text-to-speech synchronized to the video playback.",
    use = false,
) {
    dependsOn(
        playerOverlayButtonsHook,
        PlayerTypeHook,
    )

    PreferenceScreen.VIDEO.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_vot_screen",
            sorting = PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_vot_enabled", titleKey = "morphe_vot_screen_title", summary = true),
                ListPreference("morphe_vot_caption_language"),
                NonInteractivePreference(
                    key = "morphe_vot_yandex_voice",
                    titleKey = "morphe_vot_tts_voice_type",
                    summaryKey = null,
                    tag = VoiceOverTranslationVoicePreference::class.java,
                    selectable = true,
                ),
                NonInteractivePreference(
                    key = "morphe_vot_max_speech_rate",
                    tag = SeekBarPreference::class.java,
                    selectable = true,
                ),
                ListPreference("morphe_vot_translation_service"),
                NonInteractivePreference(
                    key = "morphe_vot_openrouter_info",
                    titleKey = "morphe_vot_service_openrouter",
                    tag = VoiceOverTranslationOpenRouterInfoPreference::class.java,
                    selectable = true,
                ),
                TextPreference("morphe_vot_openrouter_api_key"),
                TextPreference(
                    key = "morphe_vot_openrouter_model",
                    summaryKey = null,
                    tag = VoiceOverTranslationModelPreference::class.java,
                ),
                NonInteractivePreference(
                    key = "morphe_vot_mymemory_info",
                    titleKey = "morphe_vot_service_mymemory",
                    tag = VoiceOverTranslationMyMemoryInfoPreference::class.java,
                    selectable = true,
                ),
                TextPreference("morphe_vot_mymemory_email"),
                PreferenceCategory(
                    key = "morphe_vot_yandex_category",
                    titleKey = "morphe_vot_yandex_voice_regular",
                    sorting = PreferenceScreenPreference.Sorting.UNSORTED,
                    preferences = setOf(
                        ListPreference("morphe_vot_yandex_source_language"),
                        SwitchPreference("morphe_vot_yandex_fallback", summary = true),
                        ListPreference("morphe_vot_yandex_server"),
                        TextPreference("morphe_vot_yandex_custom_server"),
                        NonInteractivePreference(
                            key = "morphe_vot_yandex_account",
                            summaryKey = null,
                            tag = VoiceOverTranslationYandexAccountPreference::class.java,
                            selectable = true,
                        ),
                    ),
                ),
            ),
        ),
    )

    videoIdHooks.add { videoId -> VoiceOverTranslationPatch.newVideoLoaded(videoId) }
    videoTimeHooks.add { time -> VoiceOverTranslationPatch.videoTimeChanged(time) }
    addPlayerBottomButton(VoiceOverTranslationButton::initializeButton)
}
