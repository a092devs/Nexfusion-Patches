package io.github.a092devs.nexfusion.morphe.music.layout.hide.general

import app.morphe.extension.music.patches.components.CommentsFilter
import app.morphe.extension.music.patches.components.CustomFilter
import app.morphe.extension.music.patches.components.LayoutComponentsFilter
import io.github.a092devs.nexfusion.morphe.music.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.patch

val HideLayoutComponents = patch(
    name = "Hide layout components",
    description = "Adds options to hide general layout components.",
    use = false,
) {
    dependsOn(LithoFilter)

    PreferenceScreen.FEED.addPreferences(
        SwitchPreference("morphe_music_hide_ask_for_music_shelf"),
        SwitchPreference("morphe_music_hide_floating_play_button", summary = true),
        SwitchPreference(
            "morphe_music_hide_podcast_episode_download_button",
            titleKey = "morphe_music_hide_download_button_title",
            summary = true
        ),
        SwitchPreference("morphe_music_hide_new_button", summary = true),
    )

    PreferenceScreen.GENERAL.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_music_custom_filter_screen",
            titleKey = "morphe_custom_filter_screen_title",
            summaryKey = "morphe_custom_filter_screen_summary",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference(
                    key = "morphe_music_custom_filter",
                    titleKey = "morphe_custom_filter_title"
                ),
                TextPreference(
                    key = "morphe_music_custom_filter_strings",
                    titleKey = "morphe_custom_filter_screen_title",
                    summaryKey = "morphe_custom_filter_strings_summary",
                    inputType = InputType.TEXT_MULTI_LINE
                )
            )
        )
    )

    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_music_comments_screen",
            titleKey = "morphe_comments_screen_title",
            summaryKey = "morphe_comments_screen_summary",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_music_hide_comments_community_guidelines", titleKey = "morphe_hide_comments_community_guidelines_title"),
                SwitchPreference("morphe_music_hide_comments_context"),
                SwitchPreference("morphe_music_hide_comments_emoji_button", titleKey = "morphe_hide_comments_emoji_button_title"),
                SwitchPreference("morphe_music_hide_comments_gif_button", titleKey = "morphe_hide_comments_gif_button_title"),
                SwitchPreference(
                    "morphe_music_hide_comments_gifs_and_images",
                    titleKey = "morphe_hide_comments_gifs_and_images_title",
                    summaryKey = "morphe_hide_comments_gifs_and_images_summary"
                ),
                SwitchPreference("morphe_music_hide_comments_info_button", titleKey = "morphe_hide_comments_info_button_title"),
                SwitchPreference("morphe_music_hide_comments_timestamp_button", titleKey = "morphe_hide_comments_timestamp_button_title")
            )
        ),
        SwitchPreference("morphe_music_hide_audio_video_toggle"),
        PreferenceCategory(
            titleKey = "morphe_music_hide_lyrics_panel_category_title",
            preferences = setOf(
                SwitchPreference(
                    "morphe_music_hide_lyrics_share_button",
                    titleKey = "morphe_music_hide_share_button_title"
                ),
                SwitchPreference("morphe_music_hide_lyrics_translate_button", titleKey = "morphe_hide_translate_button_title")
            )
        ),
        SwitchPreference("morphe_music_hide_repeat_button"),
        SwitchPreference("morphe_music_hide_shuffle_button"),
    )

    addLithoFilter(LayoutComponentsFilter())
    addLithoFilter(CustomFilter())
    addLithoFilter(CommentsFilter())

    // Hide the floating Play button in playlists.
    runCatching {
        val fabId = app.morphe.extension.shared.ResourceUtils.getIdIdentifier("extended_floating_action_button")
        if (fabId != 0) {
            io.github.a092devs.nexfusion.morphe.Fingerprint(
                name = "onCreateView",
                filters = listOf(
                    io.github.a092devs.nexfusion.morphe.resourceLiteral(
                        io.github.a092devs.nexfusion.morphe.ResourceType.ID,
                        "extended_floating_action_button"
                    ),
                )
            ).hookMethod(
                io.github.a092devs.nexfusion.scopedHook(
                    android.view.View::class.java.getDeclaredMethod("findViewById", Int::class.javaPrimitiveType)
                ) {
                    after { param ->
                        if ((param.args[0] as? Int) == fabId) {
                            LayoutComponentsFilter.hideFloatingPlayButton(param.result as? android.view.View)
                        }
                    }
                }
            )
        }
    }
}
