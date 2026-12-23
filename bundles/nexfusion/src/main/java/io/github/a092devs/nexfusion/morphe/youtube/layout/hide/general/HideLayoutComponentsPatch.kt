@file:Suppress("LocalVariableName")

package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.general

import android.graphics.drawable.Drawable
import android.net.Uri
import android.view.View
import android.widget.ImageView
import app.morphe.extension.shared.ResourceUtils.getDimenIdentifier
import app.morphe.extension.shared.ResourceUtils.getIdIdentifier
import app.morphe.extension.shared.ResourceUtils.getLayoutIdentifier
import app.morphe.extension.shared.settings.preference.AiSListAttributionPreference
import app.morphe.extension.shared.settings.preference.BulletPointPreference
import app.morphe.extension.youtube.patches.components.AiSListFilter
import app.morphe.extension.youtube.patches.components.CommentsFilter
import app.morphe.extension.youtube.patches.components.CustomFilter
import app.morphe.extension.youtube.patches.components.DescriptionComponentsFilter
import app.morphe.extension.youtube.patches.components.ExploreMenuFilter
import app.morphe.extension.youtube.patches.components.FeedTitlePatch
import app.morphe.extension.youtube.patches.components.HorizontalShelvesFilter
import app.morphe.extension.youtube.patches.components.KeywordContentFilter
import app.morphe.extension.youtube.patches.components.LayoutComponentsFilter
import app.morphe.extension.youtube.settings.preference.AiSListStatsPreferenceCategory
import app.morphe.extension.youtube.settings.preference.HTMLPreference
import app.morphe.extension.youtube.settings.preference.KeywordContentStatsPreferenceCategory
import app.morphe.extension.youtube.patches.components.ViewCountFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.emptyComponentClass
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.node.hookTreeNodeResult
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
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableStringOverride
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.textComponentPatch
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.navigation.NavigationBar
import io.github.a092devs.nexfusion.morphe.youtube.misc.engagement.EngagementPanelHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.node.TreeNodeElementHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.observer.LayoutReloadObserver
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.NavigationBarHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_26_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_31_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.proto.elementProtoParserHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.new
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

val HideHorizontalShelves = patch {
    dependsOn(
        LithoFilter,
        PlayerTypeHook,
        NavigationBar,
        EngagementPanelHook,
        LayoutReloadObserver
    )

    addLithoFilter(HorizontalShelvesFilter())
}

val HideLayoutComponents = patch(
    name = "Hide layout components",
    description = "Adds options to hide general layout components.",
    use = false,
) {
    dependsOn(
        LithoFilter,
        EngagementPanelHook,
        NavigationBarHook,
        VersionCheck,
        HideHorizontalShelves,
        elementProtoParserHookPatch,
        TreeNodeElementHook,
        textComponentPatch,
    )

    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_hide_description_components_screen",
            preferences = setOf(
                SwitchPreference("morphe_hide_ai_generated_video_summary_section"),
                SwitchPreference("morphe_hide_ask_section"),
                SwitchPreference("morphe_hide_attributes_section", summary = true),
                SwitchPreference("morphe_hide_channel_links_section"),
                SwitchPreference("morphe_hide_chapters_section"),
                SwitchPreference("morphe_hide_corrections_section"),
                SwitchPreference("morphe_hide_course_progress_section"),
                SwitchPreference("morphe_hide_explore_section", summary = true),
                SwitchPreference("morphe_hide_explore_course_section"),
                SwitchPreference("morphe_hide_explore_podcast_section"),
                SwitchPreference("morphe_hide_featured_channels_section"),
                SwitchPreference("morphe_hide_featured_links_section"),
                SwitchPreference("morphe_hide_featured_playlists_section"),
                SwitchPreference("morphe_hide_featured_videos_section"),
                SwitchPreference("morphe_hide_hashtag_section"),
                SwitchPreference("morphe_hide_how_this_was_made_section"),
                SwitchPreference("morphe_hide_hype_points"),
                SwitchPreference("morphe_hide_info_cards_section"),
                SwitchPreference("morphe_hide_key_concepts_section"),
                SwitchPreference("morphe_hide_quizzes_section"),
                SwitchPreference("morphe_hide_search_inside_this_video_section"),
                SwitchPreference("morphe_hide_subscribe_button"),
                SwitchPreference("morphe_hide_transcript_section"),
                SwitchPreference("morphe_hide_video_details_section")
            ),
        ),
        PreferenceScreenPreference(
            "morphe_comments_screen",
            preferences = setOf(
//                noTitleUnsortedPreferenceCategory(
//                    SwitchPreference(
//                        "morphe_hide_comments_carousel",
//                        summary = true,
//                        tag = BulletPointSwitchPreference::class.java
//                    ),
//                    TextPreference(
//                        "morphe_hide_comments_carousel_filter_strings",
//                        inputType = InputType.TEXT_MULTI_LINE
//                    )
//                ),
                SwitchPreference("morphe_disable_comment_replies_collapse", summary = true),
                SwitchPreference("morphe_hide_comments_channel_guidelines"),
                SwitchPreference("morphe_hide_comments_by_members_header"),
                SwitchPreference("morphe_hide_comments_section"),
                SwitchPreference("morphe_hide_comments_section_in_home_feed"),
                SwitchPreference("morphe_hide_comments_community_guidelines"),
                SwitchPreference("morphe_hide_comments_contexts"),
                SwitchPreference("morphe_hide_comments_create_a_short_button"),
                SwitchPreference("morphe_hide_comments_dislike_button", titleKey = "morphe_hide_dislike_button_title"),
                SwitchPreference("morphe_hide_comments_emoji_button"),
                SwitchPreference("morphe_hide_comments_filter_bar_options", summary = true),
                SwitchPreference("morphe_hide_comments_info_button"),
                SwitchPreference("morphe_hide_comments_menu_button", summary = true),
//                SwitchPreference("morphe_hide_comments_preview_comment", summary = true),
                SwitchPreference("morphe_hide_comments_preview_comment_cards", summary = true),
                SwitchPreference("morphe_hide_comments_thanks_button", titleKey = "morphe_hide_thanks_button_title"),
                SwitchPreference("morphe_hide_comments_timestamp_button"),
                SwitchPreference("morphe_hide_comments_translate_button", titleKey = "morphe_hide_translate_button_title"),
                PreferenceScreenPreference(
                    "morphe_live_chat_screen",
                    preferences = setOf(
                        SwitchPreference("morphe_hide_live_chat_ai_chat_summary"),
                        SwitchPreference("morphe_hide_live_chat_donators_bar"),
                        SwitchPreference("morphe_hide_live_chat_emoji_button", titleKey = "morphe_hide_comments_emoji_button_title"),
                        SwitchPreference("morphe_hide_live_chat_gift_animation_and_cards"),
                        SwitchPreference("morphe_hide_live_chat_gift_button"),
                        SwitchPreference("morphe_hide_live_chat_scroll_to_bottom_button"),
                        SwitchPreference("morphe_hide_live_chat_shop_button", titleKey = "morphe_hide_shop_button_title"),
                        SwitchPreference("morphe_hide_live_chat_thanks_button", titleKey = "morphe_hide_thanks_button_title"),
                        SwitchPreference("morphe_hide_live_chat_timed_reactions", summary = true),
                        SwitchPreference("morphe_hide_live_chat_tooltips", summary = true),
                        SwitchPreference("morphe_hide_live_chat_top_fans_button"),
                        SwitchPreference("morphe_show_live_chat_all_messages", summary = true)
                    )
                ),
//                SwitchPreference("morphe_sanitize_comments_highlighted_search_links", summary = true)
            ),
            sorting = Sorting.UNSORTED
        ),
        SwitchPreference("morphe_hide_ask_gemini_button", summary = true),
        SwitchPreference("morphe_hide_channel_bar"),
        SwitchPreference("morphe_hide_channel_watermark"),
        SwitchPreference("morphe_hide_chapters_button"),
        SwitchPreference("morphe_hide_crowdfunding_box"),
        SwitchPreference("morphe_hide_emergency_box"),
        SwitchPreference("morphe_hide_in_this_video_button"),
        SwitchPreference("morphe_hide_info_panels", summary = true),
        SwitchPreference("morphe_hide_join_membership_button", titleKey = "morphe_hide_join_button_title"),
        SwitchPreference("morphe_hide_live_chat_replay_button", summary = true),
        SwitchPreference("morphe_hide_medical_panels"),
        SwitchPreference("morphe_hide_player_gesture_hints", summary = true),
//        SwitchPreference("morphe_hide_snackbar"),
        SwitchPreference("morphe_hide_subscribers_community_guidelines"),
        SwitchPreference("morphe_hide_sync_button"),
        SwitchPreference("morphe_hide_video_title", summary = true),
        SwitchPreference("morphe_show_full_feed_titles", summary = true),
//        SwitchPreference("morphe_sanitize_video_subtitle", summary = true)
    )

    if (is_20_31_or_greater) {
        PreferenceScreen.FEED.addPreferences(
            PreferenceScreenPreference(
                key = "morphe_explore_menu_screen",
                sorting = Sorting.UNSORTED,
                preferences = setOf(
                    SwitchPreference("morphe_hide_explore_button"),
                    SwitchPreference("morphe_hide_shopping_menu"),
                    SwitchPreference("morphe_hide_music_menu"),
                    SwitchPreference("morphe_hide_movies_menu"),
                    SwitchPreference("morphe_hide_hype_menu"),
                    SwitchPreference("morphe_hide_live_menu"),
                    SwitchPreference("morphe_hide_gaming_menu"),
                    SwitchPreference("morphe_hide_news_menu"),
                    SwitchPreference("morphe_hide_sports_menu"),
                    SwitchPreference("morphe_hide_courses_menu"),
                    SwitchPreference("morphe_hide_learning_menu"),
                    SwitchPreference("morphe_hide_fashion_menu"),
                    SwitchPreference("morphe_hide_podcasts_menu"),
                    SwitchPreference("morphe_hide_playables_menu"),
                    SwitchPreference("morphe_hide_memberships_menu"),
                    SwitchPreference("morphe_hide_youtube_premium_menu"),
                    SwitchPreference("morphe_hide_youtube_studio_menu"),
                    SwitchPreference("morphe_hide_youtube_music_menu"),
                    SwitchPreference("morphe_hide_youtube_kids_menu"),
                    SwitchPreference("morphe_hide_youtube_create_menu"),
                    SwitchPreference("morphe_hide_youtube_works_menu"),
                    SwitchPreference("morphe_hide_privacy_tos_footer")
                )
            )
        )
    }

    PreferenceScreen.FEED.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_hide_keyword_content_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_hide_keyword_content_comments"),
                SwitchPreference("morphe_hide_keyword_content_posts"),
                SwitchPreference("morphe_hide_keyword_content_home"),
                SwitchPreference("morphe_hide_keyword_content_search"),
                SwitchPreference("morphe_hide_keyword_content_subscriptions"),
                TextPreference(
                    "morphe_hide_keyword_content_phrases",
                    inputType = InputType.TEXT_MULTI_LINE
                ),
                PreferenceCategory(
                    key = "morphe_hide_keyword_content_stats_category",
                    titleKey = "morphe_hide_stats_category_title",
                    sorting = Sorting.UNSORTED,
                    preferences = emptySet(),
                    tag = KeywordContentStatsPreferenceCategory::class.java
                ),
                screenInfoPreferenceCategory(
                    key = "morphe_hide_keyword_content_about_category",
                    preferences = setOf(
                        NonInteractivePreference(
                            key = "morphe_hide_keyword_content_about",
                            titleKey = null,
                            tag = BulletPointPreference::class.java
                        ),
                        NonInteractivePreference(
                            key = "morphe_hide_keyword_content_about_whole_words",
                            tag = HTMLPreference::class.java
                        )
                    )
                )
            )
        ),
        PreferenceScreenPreference(
            key = "morphe_hide_aislist_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                PreferenceCategory(
                    key = "morphe_hide_aislist_blocklist_category",
                    sorting = Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference(
                            key = "morphe_hide_aislist_blocklist_home",
                            titleKey = "morphe_hide_aislist_hide_home_title"
                        ),
                        SwitchPreference(
                            key = "morphe_hide_aislist_blocklist_search",
                            titleKey = "morphe_hide_aislist_hide_search_title"
                        )

                    )
                ),
                PreferenceCategory(
                    key = "morphe_hide_aislist_warnlist_category",
                    sorting = Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference(
                            key = "morphe_hide_aislist_warnlist_home",
                            titleKey = "morphe_hide_aislist_hide_home_title"
                        ),
                        SwitchPreference(
                            key = "morphe_hide_aislist_warnlist_search",
                            titleKey = "morphe_hide_aislist_hide_search_title"
                        )
                    )
                ),
//                PreferenceCategory(
//                    key = "morphe_aislist_submit_category",
//                    sorting = Sorting.UNSORTED,
//                    preferences = setOf(
//                        SwitchPreference("morphe_aislist_submit_flyout_menu", summary = true),
//                        TextPreference(
//                            key = "morphe_aislist_submit_username",
//                            inputType = InputType.TEXT
//                        )
//                    )
//                ),
                PreferenceCategory(
                    key = "morphe_hide_aislist_stats_category",
                    titleKey = "morphe_hide_stats_category_title",
                    sorting = Sorting.UNSORTED,
                    preferences = emptySet(),
                    tag = AiSListStatsPreferenceCategory::class.java
                ),
                screenInfoPreferenceCategory(
                    key = "morphe_hide_aislist_about_category",
                    preferences = setOf(
                        NonInteractivePreference(
                            key = "morphe_hide_aislist_about",
                            titleKey = null,
                            tag = BulletPointPreference::class.java
                        ),
                        NonInteractivePreference(
                            key = "morphe_hide_aislist_attribution",
                            titleKey = null,
                            tag = AiSListAttributionPreference::class.java,
                            selectable = true
                        )
                    )
                )
            )
        ),
        PreferenceScreenPreference(
            key = "morphe_hide_videos_by_views_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_hide_videos_by_views_home"),
                SwitchPreference("morphe_hide_videos_by_views_search"),
                SwitchPreference("morphe_hide_videos_by_views_subscriptions"),
                TextPreference("morphe_hide_videos_by_views_minimum", inputType = InputType.NUMBER),
                TextPreference("morphe_hide_videos_by_views_maximum", inputType = InputType.NUMBER),
                screenInfoPreferenceCategory(
                    key = "morphe_hide_videos_by_views_about_category",
                    preferences = setOf(
                        NonInteractivePreference(
                            key = "morphe_hide_videos_by_views_about",
                            titleKey = null,
                            tag = BulletPointPreference::class.java
                        )
                    )
                )
            )
        ),
        PreferenceScreenPreference(
            key = "morphe_unwatched_videos_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                NonInteractivePreference(
                    key = "morphe_watched_video_percentage",
                    tag = app.morphe.extension.shared.settings.preference.SeekBarPreference::class.java,
                    selectable = true,
                ),
                SwitchPreference("morphe_unwatched_videos_button", summary = true),
                PreferenceCategory(
                    key = "morphe_unwatched_videos_screens",
                    sorting = Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_unwatched_videos_home"),
                        SwitchPreference("morphe_unwatched_videos_subscriptions"),
                        SwitchPreference("morphe_unwatched_videos_search"),
                        SwitchPreference("morphe_unwatched_videos_channels"),
                    ),
                ),
                screenInfoPreferenceCategory(
                    key = "morphe_unwatched_videos_about_category",
                    preferences = setOf(
                        NonInteractivePreference(
                            key = "morphe_unwatched_videos_about",
                            titleKey = null,
                            tag = BulletPointPreference::class.java,
                        ),
                    ),
                ),
            ),
        ),
        PreferenceScreenPreference(
            key = "morphe_hide_filter_bar_screen",
            preferences = setOf(
                SwitchPreference("morphe_hide_filter_bar_in_channel_page", titleKey = "morphe_hide_in_channel_page_title"),
                SwitchPreference("morphe_hide_filter_bar_in_comments"),
                SwitchPreference("morphe_hide_filter_bar_in_feed"),
                SwitchPreference("morphe_hide_filter_bar_in_related_videos"),
                SwitchPreference("morphe_hide_filter_bar_in_search", titleKey = "morphe_hide_in_search_results_title"),
                SwitchPreference("morphe_hide_filter_bar_in_history", titleKey = "morphe_hide_in_watch_history_title")
            ),
        ),
        PreferenceScreenPreference(
            key = "morphe_channel_screen",
            preferences = setOf(
//                noTitleUnsortedPreferenceCategory(
//                    SwitchPreference("morphe_hide_channel_tab"),
//                    TextPreference(
//                        "morphe_hide_channel_tab_filter_strings",
//                        inputType = InputType.TEXT_MULTI_LINE
//                    )
//                ),
                SwitchPreference("morphe_hide_community_button"),
                SwitchPreference("morphe_hide_join_button"),
                SwitchPreference("morphe_hide_links_preview", summary = true),
                SwitchPreference("morphe_hide_members_shelf", summary = true),
                SwitchPreference("morphe_hide_posts_shelf"),
                SwitchPreference("morphe_hide_store_button"),
//                SwitchPreference("morphe_hide_subscribe_button_in_channel_page")
            ),
        ),
        SwitchPreference("morphe_hide_album_cards", summary = true),
        SwitchPreference("morphe_hide_artist_cards", summary = true),
        SwitchPreference("morphe_hide_channel_buttons", summary = true),
        PreferenceScreenPreference(
            key = "morphe_hide_community_posts_screen",
            titleKey = "morphe_hide_community_posts_title",
            preferences = setOf(
                SwitchPreference("morphe_hide_community_posts_channel", titleKey = "morphe_hide_in_channel_page_title"),
                SwitchPreference("morphe_hide_community_posts_home", titleKey = "morphe_hide_shorts_home_title"),
                SwitchPreference("morphe_hide_community_posts_subscriptions", titleKey = "morphe_hide_shorts_subscriptions_title")
            )
        ),
        PreferenceScreenPreference(
            key = "morphe_post_buttons_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                ListPreference("morphe_post_buttons_layout"),
                SwitchPreference("morphe_hide_post_like_dislike_buttons", titleKey = "morphe_hide_like_dislike_buttons_title"),
                SwitchPreference("morphe_hide_post_dislike_button", titleKey = "morphe_hide_dislike_button_title", summary = true),
                SwitchPreference("morphe_hide_post_comment_button"),
                SwitchPreference("morphe_hide_post_share_button", titleKey = "morphe_hide_share_button_title", summary = true),
                SwitchPreference("morphe_hide_post_comments_preview", summary = true)
            )
        ),
        SwitchPreference("morphe_hide_compact_banner", summary = true),
        ListPreference("morphe_hide_expandable_card"),
//        noTitleUnsortedPreferenceCategory(
//            SwitchPreference("morphe_hide_feed_flyout_menu"),
//            TextPreference(
//                "morphe_hide_feed_flyout_menu_filter_strings",
//                inputType = InputType.TEXT_MULTI_LINE
//            )
//        ),
        PreferenceScreenPreference(
            key = "morphe_hide_account_menu_screen",
            titleKey = "morphe_hide_account_menu_filter_strings_title",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_hide_account_menu"),
                TextPreference(
                    "morphe_hide_account_menu_filter_strings",
                    inputType = InputType.TEXT_MULTI_LINE
                ),
                SwitchPreference("morphe_hide_account_menu_badges"),
                SwitchPreference("morphe_hide_account_menu_downloads"),
                SwitchPreference("morphe_hide_account_menu_liked_videos"),
                SwitchPreference("morphe_hide_account_menu_watch_later"),
                SwitchPreference("morphe_hide_account_menu_privacy_tos_footer"),
            )
        ),
        SwitchPreference("morphe_hide_floating_microphone_button", summary = true),
        SwitchPreference("morphe_hide_get_premium_button"),
        SwitchPreference("morphe_hide_history_shelf"),
        SwitchPreference("morphe_hide_horizontal_shelves", summary = true),
        SwitchPreference("morphe_hide_image_shelf", summary = true),
        SwitchPreference("morphe_hide_handle", summary = true),
        SwitchPreference("morphe_hide_help_feedback_menu", titleKey = "morphe_hide_player_flyout_help_title", summary = true),
        SwitchPreference("morphe_hide_invite_to_message_card", summary = true),
        SwitchPreference("morphe_hide_latest_videos_button", summary = true),
        SwitchPreference("morphe_hide_live_streams", summary = true),
        SwitchPreference("morphe_hide_members_only_videos", summary = true),
        SwitchPreference("morphe_hide_course_cards"),
        SwitchPreference("morphe_hide_mix_playlists"),
        SwitchPreference("morphe_hide_movies_section"),
        SwitchPreference("morphe_hide_notifications_menu_header", summary = true),
        SwitchPreference("morphe_hide_notify_me_button", summary = true),
        SwitchPreference("morphe_hide_playables", summary = true),
        SwitchPreference("morphe_hide_playlist_cards"),
        SwitchPreference("morphe_hide_podcast_cards"),
//        SwitchPreference("morphe_hide_search_term_thumbnails", summary = true),
//        SwitchPreference("morphe_hide_show_more_button", summary = true),
        SwitchPreference("morphe_hide_subscribed_channels_bar"),
        SwitchPreference("morphe_hide_subscribed_channels_bar_names", summary = true),
        SwitchPreference("morphe_hide_surveys", summary = true),
        SwitchPreference("morphe_hide_ticket_shelf"),
//        SwitchPreference(
//            "morphe_hide_upload_time",
//            summary = true,
//            tag = app.morphe.extension.shared.settings.preference.BulletPointSwitchPreference::class.java,
//        ),
        SwitchPreference("morphe_hide_video_thumbnail"),
        SwitchPreference("morphe_hide_video_labels", summary = true),
        SwitchPreference("morphe_hide_view_channel_button"),
        SwitchPreference("morphe_hide_visit_channel_button"),
        SwitchPreference("morphe_hide_visit_community_button"),
//        SwitchPreference(
//            "morphe_hide_view_count",
//            summary = true,
//            tag = app.morphe.extension.shared.settings.preference.BulletPointSwitchPreference::class.java,
//        ),
        SwitchPreference("morphe_hide_web_search_results", summary = true),
//        SwitchPreference("morphe_hide_youtube_doodles", summary = true),
    )

//    PreferenceScreen.FEED.addPreferences(
//        SwitchPreference("morphe_hide_you_may_like_section")
//    )

    PreferenceScreen.GENERAL.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_custom_filter_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_custom_filter"),
                TextPreference(
                    "morphe_custom_filter_strings",
                    titleKey = "morphe_custom_filter_screen_title",
                    inputType = InputType.TEXT_MULTI_LINE
                ),
            ),
        ),
    )

    addLithoFilter(LayoutComponentsFilter())
    addLithoFilter(DescriptionComponentsFilter())
    if (is_20_31_or_greater) {
        addLithoFilter(ExploreMenuFilter())
    }
    addLithoFilter(CommentsFilter())
    addLithoFilter(KeywordContentFilter())
    addLithoFilter(ViewCountFilter())
    addLithoFilter(AiSListFilter())
    addLithoFilter(CustomFilter())
//    TODO InclusiveSpanPatch TextComponentPatch
//    addSpanFilter(SanitizeVideoSubtitleFilter())
//    addSpanFilter(SearchLinksFilter())
    hookTreeNodeResult(CommentsFilter::hideCommentsFilterBarOptions)
    hookElement(KeywordContentFilter::onElementLoaded)
    hookElement(ViewCountFilter::onElementLoaded)
    hookElement(FeedTitlePatch::onElementLoaded)
    hookSpannableStringOverride { ctx, text -> FeedTitlePatch.onLithoTextLoaded(ctx, text) ?: text }

    runCatching {
        val currentText = ThreadLocal<CharSequence?>()
        val obtainMethod = android.text.StaticLayout.Builder::class.java.getDeclaredMethod(
            "obtain",
            CharSequence::class.java,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            android.text.TextPaint::class.java,
            Int::class.javaPrimitiveType,
        )
        val setMaxLinesMethod = android.text.StaticLayout.Builder::class.java.getDeclaredMethod(
            "setMaxLines",
            Int::class.javaPrimitiveType,
        )
        LithoTextLayoutFingerprint.hookMethod(
            scopedHook(
                obtainMethod to {
                    before { param ->
                        currentText.set(param.args[0] as? CharSequence)
                    }
                },
                setMaxLinesMethod to {
                    before { param ->
                        val maxLines = param.args[0] as Int
                        param.args[0] = FeedTitlePatch.getMaxLines(currentText.get(), maxLines)
                    }
                },
            )
        )
    }.onFailure { io.github.a092devs.nexfusion.PatcherLog.error(it) { "LithoTextLayout hook failed" } }

    if (io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_15_or_greater) {
        runCatching {
            ::renderNextParagraphMethods.dexMethodList.forEach { method ->
                method.hookMethod {
                    before { param ->
                        val text = param.args[0] as? CharSequence
                        param.args[7] = FeedTitlePatch.getEllipsize(
                            text,
                            param.args[7] as? android.text.TextUtils.TruncateAt,
                        )
                        param.args[8] = FeedTitlePatch.getMaxLines(text, param.args[8] as Int)
                    }
                }
            }
        }.onFailure { io.github.a092devs.nexfusion.PatcherLog.error(it) { "RenderNextParagraphLayout hook failed" } }
    }

    // region hide mix playlists

    ParseElementFromBufferFingerprint.hookMethod({
        val emptyComponent = ::emptyComponentClass.clazz.new()
        after {
            val bytes = it.args[2] as ByteArray
            if (LayoutComponentsFilter.filterMixPlaylists(bytes)) {
                it.result = emptyComponent
            }
        }
    })

    // endregion

    // region hide watermark (legacy code for old versions of YouTube)

    ShowWatermarkFingerprint.hookMethod(scopedHook(::showWatermarkSubFingerprint.member) {
        before { it.args[1] = LayoutComponentsFilter.showWatermark() }
    })

    // endregion

    // TODO hide show more button

    // hide subscribed channels bar
    //  Tablet: id.parent_container
    //  Phone (landscape mode): dimen.parent_view_width_in_wide_mode

    // hide album cards
    // layout.album_card

    // TODO hide comment preview

    // hide page header buttons
    hookElement(LayoutComponentsFilter::hidePageHeaderButtons)

    hookElement(LayoutComponentsFilter::hidePlaylistCards)

    // post buttons
    hookElement(LayoutComponentsFilter::setPostButtons)

    // hide view count and upload time of the newer feed cards
    hookElement(LayoutComponentsFilter::hideCardMetadataParts)

    // hide 'Members only' chip
    hookElement(LayoutComponentsFilter::hideMembersOnlyChip)

    // hide Subscriptions section header buttons
    hookElement(LayoutComponentsFilter::hideSubscriptionsHeaderButtons)

    // The labels of the elements that RenderNext draws are not parts of their own.
    hookElement(LayoutComponentsFilter::hideChannelCardButtons)

    // hide comments carousel
    hookElement(CommentsFilter::onCommentsLoaded)

    // fix description like and view counts showing older count
    hookElement(app.morphe.extension.youtube.patches.FixDescriptionCountsPatch::onElementLoaded)

    // The view count below the title of the watch page and at the top of the description.
    hookElement(LayoutComponentsFilter::hideWatchPageViewCount)

    // hide comments info button
    // id.information_button

    // hide crowdfunding box
    // layout.donation_companion

    // hide live chat donators bar
    // layout.live_chat_ticker_item

    // Hide floating microphone button.
    runCatching {
        ::showFloatingMicrophoneButtonMethods.dexMethodList.forEach { method ->
            method.hookMethod {
                before { param ->
                    if (LayoutComponentsFilter.hideFloatingMicrophoneButton(false)) {
                        (param.args[1] as? View)?.visibility = View.GONE
                        val root = param.args[0] as? View
                        if (root != null) {
                            val fabId = root.resources.getIdentifier("fab", "id", root.context.packageName)
                            if (fabId != 0) root.findViewById<View>(fabId)?.visibility = View.GONE
                        }
                        param.result = null
                    }
                }
            }
        }
    }

    // hide latest videos button
    // layout.content_pill
    // layout.bar

    // Hide YouTube Doodles.
    runCatching {
        val inDoodleHook = ThreadLocal<Boolean>()
        YouTubeDoodlesImageViewFingerprint.hookMethod(
            scopedHook(
                org.luckypray.dexkit.wrap.DexMethod(
                    "Landroid/widget/ImageView;->setImageDrawable(Landroid/graphics/drawable/Drawable;)V"
                ).toMember()
            ) {
                before { param ->
                    if (inDoodleHook.get() == true) return@before
                    val imageView = param.thisObject as? ImageView ?: return@before
                    inDoodleHook.set(true)
                    try {
                        LayoutComponentsFilter.setDoodleDrawable(imageView, param.args[0] as? Drawable)
                    } finally {
                        inDoodleHook.remove()
                    }
                    param.result = null
                }
            }
        )
    }

    // Hide view count on channel pages.
    hookSpannableStringOverride { _, text ->
        LayoutComponentsFilter.modifyVideoMetadataText(null, text)
    }

    // region hide filter bar
    // dimen.filter_bar_height
    // dimen.bar_container_height

    // id.related_chip_cloud


    // fix: related video overlay is broken due to patch.
    insertLiteralOverride(45614162L, LayoutComponentsFilter::hideInRelatedVideos)
    insertLiteralOverride(45661108L, LayoutComponentsFilter::hideInRelatedVideos)

    // TODO PanelSubheaderFingerprint

    // endregion

    // TODO hide you may like section

    // region TODO hide flyout menu
/*

    BottomSheetMenuItemBuilderFingerprint.hookMethod(scopedHook(::bottomSheetMenuItemTextFingerprint.member) {
        after {
            it.result = LayoutComponentsFilter.hideFlyoutMenu(it.result as CharSequence?)
        }
    })

    ContextualMenuItemBuilderFingerprint.hookMethod(scopedHook(::contextualMenuItemTextFingerprint.member) {
        val textViewField = ::contextualMenuItemTextViewField.field
        after {
            val textView = textViewField.get(outerParam.thisObject) as TextView?
            val text = it.result as CharSequence?
            it.result = LayoutComponentsFilter.hideFlyoutMenu(textView, text)
        }
    })
*/

    // endregion

    // TODO hide channel tab

    // Hide search term thumbnails.
    runCatching {
        ::searchTermThumbnailLoaderMethods.dexMethodList.forEach { loaderMethod ->
            CreateSearchSuggestionsFingerprint.hookMethod(scopedHook(loaderMethod.toMember()) {
                before { param ->
                    val imageView = param.args.getOrNull(0) as? View ?: return@before
                    val uri = param.args.getOrNull(1) as? Uri
                    param.args[1] = LayoutComponentsFilter.hideSearchTermThumbnails(imageView, uri)
                }
            })
        }
    }


    // region hide live chat tooltips

    // layout.tooltip_content_view

    // endregion

    // region hide live chat emoji button

    // id.thumbnail_and_emoji_picker_container

    // endregion

    // region hide live chat thanks button

    // id.inline_extra_buttons_container

    // endregion

    // Hide account menu.
    runCatching {
        AccountListFingerprint.hookMethod(scopedHook(::accountListSetTextMethod.member) {
            after { param ->
                LayoutComponentsFilter.hideAccountTopItem(
                    param.thisObject as? View,
                    param.args.getOrNull(0) as? CharSequence
                )
            }
        })
    }
    runCatching {
        AccountMenuFingerprint.hookMethod(scopedHook(::accountMenuSetTextMethod.member) {
            after { param ->
                LayoutComponentsFilter.hideAccountBottomItemModern(
                    param.args.getOrNull(0) as? View,
                    param.args.getOrNull(1) as? CharSequence
                )
            }
        })
    }
    runCatching {
        AccountMenuLegacyFingerprint.hookMethod(scopedHook(::accountMenuLegacySetTextMethod.member) {
            after { param ->
                LayoutComponentsFilter.hideAccountBottomItemLegacy(
                    param.args.getOrNull(0) as? View,
                    param.args.getOrNull(1) as? CharSequence
                )
            }
        })
    }

    // TODO hide snackbar

    // region hide sync button

    // layout.sync_button

    // endregion

    // region hide live chat gift button

    // id.jewels_button_container

    // endregion

    // region hide player chapters & timeline button

    // id.time_bar_chapter_title
    // id.time_bar_entry_point_tap_container

    // endregion

    // region hide help & feedback in menus

    ListMenuItemViewOnMeasureFingerprint.hookMethod {
        before {
            it.args[1] = LayoutComponentsFilter.hideHelpFeedbackMenuRow(
                it.thisObject as View, it.args[1] as Int
            )
        }
    }

    // endregion

    // id hook
    DexMethod("Landroid/view/View;->findViewById(I)Landroid/view/View;").hookMethod {
        val parent_container = getIdIdentifier("parent_container")
        val information_button = getIdIdentifier("information_button")
        val related_chip_cloud = getIdIdentifier("related_chip_cloud")
        val thumbnail_and_emoji_picker_container =
            getIdIdentifier("thumbnail_and_emoji_picker_container")
        val inline_extra_buttons_container = getIdIdentifier("inline_extra_buttons_container")
        val jewels_button_container = getIdIdentifier("jewels_button_container")
        val lwe_heart_button_container = getIdIdentifier("lwe_heart_button_container")
        val time_bar_chapter_title = getIdIdentifier("time_bar_chapter_title")
        val time_bar_entry_point_tap_container =
            getIdIdentifier("time_bar_entry_point_tap_container")
        after {
            val id = it.args[0] as Int
            val view = it.result as? View ?: return@after
            when (id) {
                parent_container -> LayoutComponentsFilter.hideSubscribedChannelsBar(view)
                information_button -> CommentsFilter.hideCommentsInfoButton(view)
                related_chip_cloud -> LayoutComponentsFilter.hideInRelatedVideos(view)
                thumbnail_and_emoji_picker_container -> CommentsFilter.hideLiveChatEmojiButton(view)
                inline_extra_buttons_container -> CommentsFilter.hideLiveChatThanksButton(view)
                jewels_button_container -> CommentsFilter.hideLiveChatGiftButton(view)
                lwe_heart_button_container -> CommentsFilter.hideLiveChatTimedReactionsButton(view)
                time_bar_chapter_title -> LayoutComponentsFilter.hideChapterTitle(view)
                time_bar_entry_point_tap_container -> LayoutComponentsFilter.hideChaptersTimelineButton(
                    view
                )
            }
        }
    }

    // Live chat scroll to bottom button (upstream commit 19569880c): wrap the views that the
    // more-comments-icon finder methods return so the extension setting applies.
    ::moreCommentsIconMethods.dexMethodList.forEach { method ->
        method.hookMethod {
            after { param ->
                val view = param.result as? View ?: return@after
                CommentsFilter.hideLiveChatScrollToBottomButton(view)
            }
        }
    }

    // region show all live chat messages

    runCatching {
        val continuationDataClassName = ::liveChatContinuationDataField.field.type.name
        val continuationDataClass = classLoader.loadClass(continuationDataClassName)
        val stringField = continuationDataClass.declaredFields.single { it.type == String::class.java }
            .apply { isAccessible = true }
        LiveChatControllerStartFingerprint.hookMethod(
            scopedHook(::liveChatCreateContinuationMethod.member) {
                before { param ->
                    val data = param.args.getOrNull(0) ?: return@before
                    if (continuationDataClass.isInstance(data)) {
                        val current = stringField.get(data) as? String
                        val updated = CommentsFilter.setLiveChatInitialFilter(current)
                        if (updated != current) {
                            stringField.set(data, updated)
                        }
                    }
                }
            },
        )
    }

    // endregion

    // layout hook
    DexMethod("Landroid/view/LayoutInflater;->inflate(ILandroid/view/ViewGroup;)Landroid/view/View;").hookMethod {
        val live_chat_ticker_item = getLayoutIdentifier("live_chat_ticker_item")
        val donation_companion = getLayoutIdentifier("donation_companion")
        val album_card = getLayoutIdentifier("album_card")
        val content_pill = getLayoutIdentifier("content_pill")
        val bar = getLayoutIdentifier("bar")
        val sync_button = getLayoutIdentifier("sync_button")
        val tooltip_content_view = getLayoutIdentifier("tooltip_content_view")
        after {
            val view = it.result as View
            when (it.args[0] as Int) {
                live_chat_ticker_item -> CommentsFilter.hideLiveChatDonatorsBar(view)
                donation_companion -> LayoutComponentsFilter.hideCrowdfundingBox(view)
                album_card -> LayoutComponentsFilter.hideAlbumCard(view)
                content_pill, bar -> LayoutComponentsFilter.hideLatestVideosButton(view)
                sync_button -> LayoutComponentsFilter.hideSyncButton(view)
                tooltip_content_view -> CommentsFilter.hideLiveChatTooltip(view)
            }
        }
    }

    // getDimensionPixelSize hook
    DexMethod("Landroid/content/res/Resources;->getDimensionPixelSize(I)I").hookMethod {
        val filter_bar_height = getDimenIdentifier("filter_bar_height")
        val bar_container_height = getDimenIdentifier("bar_container_height")
        val parent_view_width_in_wide_mode = getDimenIdentifier("parent_view_width_in_wide_mode")
        after {
            val id = it.result as Int
            if (id == 0) return@after
            it.result = when (it.args[0]) {
                filter_bar_height -> LayoutComponentsFilter.hideInFeed(id)
                bar_container_height -> LayoutComponentsFilter.hideInSearch(id)
                parent_view_width_in_wide_mode -> LayoutComponentsFilter.hideSubscribedChannelsBar(
                    id
                )

                else -> return@after
            }
        }
    }


}
