package io.github.a092devs.nexfusion.morphe.music.layout.lyrics

import app.morphe.extension.music.patches.components.LyricsPanelFilter
import app.morphe.extension.music.patches.lyrics.LyricsButtonPatch
import app.morphe.extension.music.shared.CommandResolvers
import app.morphe.extension.music.patches.lyrics.session.LockScreenLyrics
import app.morphe.extension.music.patches.lyrics.session.MiniplayerLyrics
import app.morphe.extension.music.settings.preference.LyricsAiPromptPreference
import app.morphe.extension.music.settings.preference.LyricsBackgroundPhotoPreference
import app.morphe.extension.music.settings.preference.LyricsBackgroundStylePreference
import app.morphe.extension.music.settings.preference.LyricsClearCachePreference
import app.morphe.extension.music.settings.preference.LyricsColorPreference
import app.morphe.extension.music.settings.preference.LyricsCoverStyleParamsPreference
import app.morphe.extension.music.settings.preference.LyricsCustomFontPreference
import app.morphe.extension.music.settings.preference.LyricsEmbeddingFilterPreference
import app.morphe.extension.music.settings.preference.LyricsEncapsulationPreference
import app.morphe.extension.music.settings.preference.LyricsLineLimitsPreference
import app.morphe.extension.music.settings.preference.LyricsOrderedListPreference
import app.morphe.extension.music.settings.preference.LyricsPreviewPreference
import app.morphe.extension.music.settings.preference.LyricsSeparateSwitchPreference
import app.morphe.extension.music.settings.preference.LyricsTargetLanguagePreference
import app.morphe.extension.music.settings.preference.LyricsTrackFormatPreference
import app.morphe.extension.music.settings.preference.LyricsWordCloudProperNounsPreference
import app.morphe.extension.music.settings.preference.LyricsWordCloudStopwordsPreference
import app.morphe.extension.music.settings.preference.LyricsWordHighlightPreference
import app.morphe.extension.shared.settings.preference.SeekBarPreference
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.anyInstruction
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.parseWithHostRegistry
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.music.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.music.misc.mediasession.MediaSessionHook
import io.github.a092devs.nexfusion.morphe.music.misc.mediasession.setMetadataHooks
import io.github.a092devs.nexfusion.morphe.music.misc.mediasession.setMetadataWithSessionHooks
import io.github.a092devs.nexfusion.morphe.music.misc.mediasession.setPlaybackStateHooks
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.music.video.information.MusicVideoInformation
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.createElementProtoParserHookPatch
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.screenInfoPreferenceCategory
import io.github.a092devs.nexfusion.patch

internal val musicElementProtoParserHook = createElementProtoParserHookPatch()

val ThirdPartyLyrics = patch(
    name = "Third-party lyrics",
    description = "Adds an option to show synced lyrics with experience enhancement from 20+ providers in the lyrics panel.",
    use = false,
) {
    dependsOn(
        SettingsHook,
        LithoFilter,
        musicElementProtoParserHook,
        MediaSessionHook,
        MusicVideoInformation,
    )

    PreferenceScreen.LYRICS.addPreferences(
        SwitchPreference("morphe_music_lyrics_enabled", summary = true),
        PreferenceCategory(
            key = "morphe_music_lyrics_section_service",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                NonInteractivePreference(
                    key = "morphe_music_lyrics_source",
                    titleKey = null,
                    summaryKey = null,
                    tag = LyricsOrderedListPreference::class.java,
                    selectable = false,
                    dependency = "morphe_music_lyrics_enabled"
                ),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_source_advice",
                    titleKey = null,
                    summaryKey = "morphe_music_lyrics_source_advice_summary",
                    dependency = "morphe_music_lyrics_enabled"
                ),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_translation_provider",
                    summaryKey = null,
                    tag = LyricsOrderedListPreference::class.java,
                    selectable = false,
                    dependency = "morphe_music_lyrics_enabled"
                ),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_translation_language",
                    titleKey = null,
                    summaryKey = null,
                    tag = LyricsTargetLanguagePreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                ),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_romanization_provider",
                    summaryKey = null,
                    tag = LyricsOrderedListPreference::class.java,
                    selectable = false,
                    dependency = "morphe_music_lyrics_enabled"
                ),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_romanize_language",
                    titleKey = null,
                    summaryKey = null,
                    tag = LyricsTargetLanguagePreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                ),
                SwitchPreference("morphe_music_lyrics_allow_transliteration", summary = true),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_clear_cache",
                    summaryKey = "morphe_music_lyrics_cache_loading_summary",
                    tag = LyricsClearCachePreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                )
            )
        ),
        PreferenceCategory(
            key = "morphe_music_lyrics_section_font_animation",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                NonInteractivePreference(
                    key = "morphe_music_lyrics_text_size",
                    summaryKey = "morphe_music_lyrics_text_size_summary",
                    tag = SeekBarPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                ),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_custom_font",
                    titleKey = "morphe_music_lyrics_custom_font_title",
                    summaryKey = "morphe_music_lyrics_custom_font_summary_default",
                    tag = LyricsCustomFontPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                ),
                SwitchPreference("morphe_music_lyrics_word_sync", summary = true),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_word_animation_mode",
                    titleKey = "morphe_music_lyrics_word_animation_mode_title",
                    summaryKey = "morphe_music_lyrics_word_anim_smooth",
                    tag = LyricsWordHighlightPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_word_sync"
                ),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_scroll_animation",
                    summaryKey = "morphe_music_lyrics_scroll_animation_entry_spring",
                    tag = app.morphe.extension.music.settings.preference.LyricsScrollAnimationPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                ),
                SwitchPreference("morphe_music_lyrics_gap_dots", summary = true),
                SwitchPreference("morphe_music_lyrics_focus_spotlight", summary = true),
                SwitchPreference("morphe_music_lyrics_blur_inactive", summary = true),
                SwitchPreference("morphe_music_lyrics_line_scale", summary = true),
                SwitchPreference("morphe_music_lyrics_split_background", summary = true)
            )
        ),
        PreferenceCategory(
            key = "morphe_music_lyrics_section_text_formatting",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_music_lyrics_force_capitalize", summary = true),
                SwitchPreference("morphe_music_lyrics_strip_trailing_punctuation", summary = true),
                SwitchPreference("morphe_music_lyrics_preserve_background_brackets", summary = true),
                SwitchPreference("morphe_music_lyrics_han_form", summary = true),
                SwitchPreference("morphe_music_lyrics_swap_trans_roma", summary = true),
                ListPreference("morphe_music_lyrics_alignment_mode")
            )
        ),
        PreferenceCategory(
            key = "morphe_music_lyrics_section_visibility",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_music_lyrics_show_section", summary = true),
                SwitchPreference(
                    key = "morphe_music_lyrics_use_ai_section",
                    summary = true,
                    tag = LyricsAiPromptPreference::class.java
                ),
                SwitchPreference("morphe_music_lyrics_hide_played", summary = true),
                SwitchPreference("morphe_music_lyrics_hide_unplayed", summary = true),
                SwitchPreference("morphe_music_lyrics_hide_info", summary = true)
            )
        ),
        PreferenceCategory(
            key = "morphe_music_lyrics_section_panel",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_music_lyrics_tap_to_seek", summary = true),
                SwitchPreference("morphe_music_lyrics_long_press_share_mode", summary = true),
                SwitchPreference("morphe_music_lyrics_keep_screen_on", summary = true),
                PreferenceScreenPreference(
                    key = "morphe_music_lyrics_bg_screen",
                    titleKey = "morphe_music_lyrics_panel_bg_title",
                    summaryKey = "morphe_music_lyrics_panel_bg_summary",
                    sorting = Sorting.UNSORTED,
                    preferences = setOf(
                        NonInteractivePreference(
                            key = "morphe_music_lyrics_panel_bg_preview",
                            titleKey = null,
                            summaryKey = null,
                            tag = LyricsPreviewPreference::class.java,
                            dependency = "morphe_music_lyrics_enabled",
                        ),
                        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference(
                            key = "morphe_music_lyrics_panel_bg_mode",
                            titleKey = "morphe_music_lyrics_panel_bg_style_label",
                            tag = LyricsBackgroundStylePreference::class.java,
                            entriesKey = "morphe_music_lyrics_bg_style_entries",
                            entryValuesKey = "morphe_music_lyrics_bg_style_entry_values",
                        ),
                        SwitchPreference(
                            key = "morphe_music_lyrics_dynamic_background_animated",
                            titleKey = "morphe_music_lyrics_dynamic_background_animated_title",
                            summaryKey = "morphe_music_lyrics_dynamic_background_animated_summary",
                        ),
                        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference(
                            key = "morphe_music_lyrics_panel_bg_color_slot",
                            titleKey = "morphe_music_lyrics_panel_bg_color_label",
                            tag = LyricsColorPreference::class.java,
                            entriesKey = "morphe_music_lyrics_bg_color_entries",
                            entryValuesKey = "morphe_music_lyrics_bg_color_entry_values",
                        ),
                        NonInteractivePreference(
                            key = "morphe_music_lyrics_panel_bg_photo",
                            titleKey = "morphe_music_lyrics_panel_bg_photo_label",
                            summaryKey = null,
                            tag = LyricsBackgroundPhotoPreference::class.java,
                            selectable = true,
                            dependency = "morphe_music_lyrics_enabled",
                        ),
                        PreferenceCategory(
                            key = "morphe_music_lyrics_section_fullscreen_bg",
                            sorting = Sorting.UNSORTED,
                            preferences = setOf(
                                NonInteractivePreference(
                                    key = "morphe_music_lyrics_panel_bg_separate",
                                    titleKey = "morphe_music_lyrics_panel_bg_separate_title",
                                    summaryKey = "morphe_music_lyrics_bg_separate_summary",
                                    tag = LyricsSeparateSwitchPreference::class.java,
                                ),
                                NonInteractivePreference(
                                    key = "morphe_music_lyrics_fullscreen_bg_preview",
                                    titleKey = null,
                                    summaryKey = null,
                                    tag = LyricsPreviewPreference::class.java,
                                    dependency = "morphe_music_lyrics_panel_bg_separate",
                                ),
                                io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference(
                                    key = "morphe_music_lyrics_fullscreen_bg_mode",
                                    titleKey = "morphe_music_lyrics_panel_bg_style_label",
                                    tag = LyricsBackgroundStylePreference::class.java,
                                    entriesKey = "morphe_music_lyrics_bg_style_entries",
                                    entryValuesKey = "morphe_music_lyrics_bg_style_entry_values",
                                ),
                                SwitchPreference(
                                    key = "morphe_music_lyrics_fullscreen_dynamic_background_animated",
                                    titleKey = "morphe_music_lyrics_dynamic_background_animated_title",
                                    summaryKey = "morphe_music_lyrics_dynamic_background_animated_summary",
                                ),
                                io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference(
                                    key = "morphe_music_lyrics_fullscreen_bg_color_slot",
                                    titleKey = "morphe_music_lyrics_panel_bg_color_label",
                                    tag = LyricsColorPreference::class.java,
                                    entriesKey = "morphe_music_lyrics_bg_color_entries",
                                    entryValuesKey = "morphe_music_lyrics_bg_color_entry_values",
                                ),
                                NonInteractivePreference(
                                    key = "morphe_music_lyrics_fullscreen_bg_photo",
                                    titleKey = "morphe_music_lyrics_panel_bg_photo_label",
                                    summaryKey = null,
                                    tag = LyricsBackgroundPhotoPreference::class.java,
                                    selectable = true,
                                    dependency = "morphe_music_lyrics_panel_bg_separate",
                                ),
                            ),
                        ),
                    ),
                ),
                PreferenceScreenPreference(
                    key = "morphe_music_lyrics_text_screen",
                    titleKey = "morphe_music_lyrics_text_size_title",
                    summaryKey = "morphe_music_lyrics_text_size_summary",
                    sorting = Sorting.UNSORTED,
                    preferences = setOf(
                        NonInteractivePreference(
                            key = "morphe_music_lyrics_text_preview",
                            titleKey = null,
                            summaryKey = null,
                            tag = LyricsPreviewPreference::class.java,
                        ),
                        NonInteractivePreference(
                            key = "morphe_music_lyrics_text_size",
                            titleKey = "morphe_music_lyrics_text_size_section_label",
                            summaryKey = null,
                            tag = SeekBarPreference::class.java,
                            selectable = true,
                        ),
                        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference(
                            key = "morphe_music_lyrics_text_color_slot",
                            titleKey = "morphe_music_lyrics_text_color_swatch_label",
                            tag = LyricsColorPreference::class.java,
                            entriesKey = "morphe_music_lyrics_text_color_entries",
                            entryValuesKey = "morphe_music_lyrics_text_color_entry_values",
                        ),
                        PreferenceCategory(
                            key = "morphe_music_lyrics_section_fullscreen_text",
                            sorting = Sorting.UNSORTED,
                            preferences = setOf(
                                NonInteractivePreference(
                                    key = "morphe_music_lyrics_text_color_separate",
                                    titleKey = "morphe_music_lyrics_text_color_separate_title",
                                    summaryKey = "morphe_music_lyrics_text_color_separate_summary",
                                    tag = LyricsSeparateSwitchPreference::class.java,
                                ),
                                NonInteractivePreference(
                                    key = "morphe_music_lyrics_fullscreen_text_preview",
                                    titleKey = null,
                                    summaryKey = null,
                                    tag = LyricsPreviewPreference::class.java,
                                    dependency = "morphe_music_lyrics_text_color_separate",
                                ),
                                NonInteractivePreference(
                                    key = "morphe_music_lyrics_fullscreen_text_size",
                                    titleKey = "morphe_music_lyrics_text_size_section_label",
                                    summaryKey = null,
                                    tag = SeekBarPreference::class.java,
                                    selectable = true,
                                ),
                                io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference(
                                    key = "morphe_music_lyrics_fullscreen_text_color_slot",
                                    titleKey = "morphe_music_lyrics_text_color_swatch_label",
                                    tag = LyricsColorPreference::class.java,
                                    entriesKey = "morphe_music_lyrics_text_color_entries",
                                    entryValuesKey = "morphe_music_lyrics_text_color_entry_values",
                                ),
                            ),
                        ),
                    ),
                ),
                SwitchPreference("morphe_music_lyrics_show_copy_button", summary = true),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_save_format",
                    titleKey = "morphe_music_lyrics_save_format_title",
                    summaryKey = null,
                    tag = app.morphe.extension.music.settings.preference.LyricsSaveFormatPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_show_copy_button"
                ),
                SwitchPreference("morphe_music_lyrics_show_refresh_button", summary = true),
                SwitchPreference("morphe_music_lyrics_show_translate_button", summary = true),
                SwitchPreference("morphe_music_lyrics_show_romanize_button", summary = true),
                SwitchPreference("morphe_music_lyrics_show_current_button", summary = true),
                SwitchPreference("morphe_music_lyrics_show_fullscreen_button", summary = true)
            )
        ),
        PreferenceCategory(
            key = "morphe_music_lyrics_section_sync",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                NonInteractivePreference(
                    key = "morphe_music_lyrics_offset_ms",
                    summaryKey = "morphe_music_lyrics_offset_ms_summary",
                    tag = SeekBarPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                ),
                SwitchPreference("morphe_music_lyrics_sb_matching", summary = true),
                SwitchPreference("morphe_music_lyrics_player_live", summary = true),
                SwitchPreference("morphe_music_lyrics_miniplayer", summary = true),
                SwitchPreference("morphe_music_lyrics_mediasession", summary = true),
                SwitchPreference("morphe_music_lyrics_lyricinfo_lockscreen", summary = true),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_mini_track_format",
                    summaryKey = "morphe_music_lyrics_mini_track_format_menu_summary",
                    tag = LyricsTrackFormatPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                ),
                TextPreference(
                    key = "morphe_music_lyrics_mini_encapsulation",
                    tag = LyricsEncapsulationPreference::class.java
                ),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_mini_char_limit",
                    titleKey = "morphe_music_lyrics_mini_line_limits_title",
                    summaryKey = "morphe_music_lyrics_mini_line_limits_summary",
                    tag = LyricsLineLimitsPreference::class.java,
                    selectable = true
                ),
                TextPreference(
                    key = "morphe_music_lyrics_mini_instrumental",
                    inputType = InputType.TEXT_MULTI_LINE
                ),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_mini_next_offset_ms",
                    summaryKey = "morphe_music_lyrics_mini_next_offset_ms_summary",
                    tag = SeekBarPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                )
            )
        ),
        PreferenceCategory(
            key = "morphe_settings_music_lyrics_metadata",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference(
                    key = "morphe_music_lyrics_embedding_filter",
                    summary = true,
                    tag = LyricsEmbeddingFilterPreference::class.java
                ),
                TextPreference(
                    key = "morphe_music_lyrics_custom_regex",
                    inputType = InputType.TEXT_MULTI_LINE
                ),
                TextPreference(
                    key = "morphe_music_lyrics_text_filter",
                    inputType = InputType.TEXT_MULTI_LINE
                ),
                TextPreference(
                    key = "morphe_music_lyrics_credit_line_regex",
                    inputType = InputType.TEXT_MULTI_LINE
                )
            )
        ),
        PreferenceCategory(
            key = "morphe_music_lyrics_section_cards_and_fullscreen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference(
                    key = "morphe_music_lyrics_share_use_ai",
                    summary = true,
                    tag = LyricsAiPromptPreference::class.java
                ),
                SwitchPreference("morphe_music_lyrics_fullscreen_landscape_cover", summary = true),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_word_cloud_stopwords",
                    titleKey = "morphe_music_lyrics_word_cloud_stopwords_title",
                    summaryKey = "morphe_music_lyrics_word_cloud_stopwords_summary",
                    tag = LyricsWordCloudStopwordsPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                ),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_word_cloud_proper_nouns",
                    titleKey = "morphe_music_lyrics_word_cloud_proper_nouns_title",
                    summaryKey = "morphe_music_lyrics_word_cloud_proper_nouns_summary",
                    tag = LyricsWordCloudProperNounsPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                ),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_cover_style_params",
                    titleKey = "morphe_music_lyrics_cover_style_params_title",
                    summaryKey = "morphe_music_lyrics_cover_style_params_summary",
                    tag = LyricsCoverStyleParamsPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                ),
            )
        ),
        screenInfoPreferenceCategory(
            key = "morphe_music_lyrics_section_about",
            preferences = setOf(
                NonInteractivePreference(
                    key = "morphe_music_lyrics_about",
                    titleKey = null,
                    dependency = "morphe_music_lyrics_enabled"
                )
            )
        )
    )

    addLithoFilter(LyricsPanelFilter())
    hookElement(LyricsButtonPatch::enableLyricsButton)

    setMetadataWithSessionHooks.add { session, metadata ->
        MiniplayerLyrics.onMediaSessionSetMetadata(session, metadata)
        LockScreenLyrics.onMediaSessionSetMetadata(session, metadata)
    }
    setPlaybackStateHooks.add {
        LockScreenLyrics.onPlaybackState(it)
    }

    runCatching {
        val resolveMethod = MusicResolveCommandFingerprint.method
        val commandType = resolveMethod.parameterTypes.firstOrNull()
        if (commandType != null) {
            MusicResolveCommandFingerprint.hookMethod {
                before { param ->
                    val receiver = param.thisObject ?: return@before
                    CommandResolvers.setCommandResolver(
                        CommandResolvers.CommandResolver { commandBytes ->
                            val parsed = parseWithHostRegistry(classLoader, commandType, commandBytes)
                                ?: return@CommandResolver
                            resolveMethod.invoke(receiver, parsed, HashMap<Any?, Any?>())
                        }
                    )
                }
            }
        }
    }.onFailure { PatcherLog.error(it) { "YTMusic: Lyrics command resolver hook failed" } }
}

private object MusicResolveCommandFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "Ljava/util/Map;"),
    filters = listOf(
        anyInstruction(
            string("Unknown command not resolved"),
            string("Unknown command not resolved %s"),
        ),
    ),
)
