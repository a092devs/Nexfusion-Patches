@file:Suppress("LocalVariableName")

package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.general

import android.graphics.drawable.Drawable
import android.net.Uri
import android.view.View
import android.widget.ImageView
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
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
                SwitchPreference("morphe_hide_account_menu_your_videos"),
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
        ListPreference("morphe_subscribed_channels_bar"),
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
                app.morphe.extension.shared.patches.components.LithoFilterPatch.removeFilteredElementListItem(
                    io.github.a092devs.nexfusion.morphe.shared.misc.litho.context.ConversionContext(it.args[1])
                )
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

    runCatching {
        HatsSurveyDisplayFingerprint.hookMethod {
            before { param ->
                if (LayoutComponentsFilter.hideHatsSurvey()) {
                    param.result = null
                }
            }
        }
    }

    runCatching {
        ::AddTimelineMarkersMethod.hookMethod {
            before { param ->
                val key = param.args.firstOrNull() as? String ?: return@before
                if (LayoutComponentsFilter.hideAutoGeneratedChapters(key)) {
                    param.result = null
                }
            }
        }
    }

    hookElement(LayoutComponentsFilter::hideMembersOnlyVideo)
    hookElement(LayoutComponentsFilter::hidePlaylistCards)
    hookElement(LayoutComponentsFilter::hideVideoLabels)
    hookElement(LayoutComponentsFilter::hideChannelCardButtons)
    hookElement(LayoutComponentsFilter::hidePageHeaderButtons)
    hookElement(LayoutComponentsFilter::hideSubscriptionsHeaderButtons)
    hookElement(LayoutComponentsFilter::hideMembersOnlyChip)
    hookElement(LayoutComponentsFilter::hideVideoExpandableCard)
    hookElement(LayoutComponentsFilter::hideCardMetadataParts)
    hookElement(LayoutComponentsFilter::hideWatchPageViewCount)

    runCatching {
        val menuAddMethod = android.view.Menu::class.java.getMethod(
            "add",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            CharSequence::class.java,
        )
        ActionBarMenuBuilderFingerprint.hookMethod(
            io.github.a092devs.nexfusion.scopedHook(menuAddMethod) {
                before { param ->
                    val itemId = param.args.getOrNull(1) as? Int ?: return@before
                    LayoutComponentsFilter.onToolbarMenuItemAdded(itemId)
                }
            }
        )
        ActionBarMenuBuilderFingerprint.hookMethod {
            after { param ->
                val menu = param.args.firstOrNull { it is android.view.Menu } as? android.view.Menu ?: return@after
                LayoutComponentsFilter.hideToolbarMenuItems(menu)
            }
        }
    }

    runCatching {
        ::ShowControlsOnRelatedPanelDragMethod.hookMethod {
            before { param ->
                if (LayoutComponentsFilter.hideTapAndHoldGradient()) {
                    param.result = null
                }
            }
        }
    }

    runCatching {
        ::EngagementPanelHeaderButtonMethod.hookMethod {
            after { param ->
                val imageView = param.args.getOrNull(0) as? ImageView ?: return@after
                val model = param.args.getOrNull(1) ?: return@after
                var clazz: Class<*>? = model.javaClass
                while (clazz != null && clazz != Any::class.java) {
                    for (field in clazz.declaredFields) {
                        if (field.type.isEnum) {
                            field.isAccessible = true
                            val enumVal = field.get(model) as? Enum<*> ?: continue
                            CommentsFilter.hideLiveChatShopButton(imageView, enumVal)
                        }
                    }
                    clazz = clazz.superclass
                }
            }
        }
    }

    runCatching {
        val isEmptyMethod = android.text.TextUtils::class.java.getMethod(
            "isEmpty",
            CharSequence::class.java,
        )
        val viewCountHook = io.github.a092devs.nexfusion.scopedHook(isEmptyMethod) {
            before { param ->
                val cs = param.args.getOrNull(0) as? CharSequence ?: return@before
                val filtered = LayoutComponentsFilter.hideCompactVideoViewCount(cs)
                if (filtered !== cs && android.text.TextUtils.isEmpty(filtered)) {
                    param.result = true
                }
            }
        }
        CompactVideoViewCountFingerprint.hookMethod(viewCountHook)
        HistoryVideoViewCountFingerprint.hookMethod(viewCountHook)

        val concatMethod = android.text.TextUtils::class.java.getMethod(
            "concat",
            Array<CharSequence>::class.java,
        )
        HistoryVideoViewCountFingerprint.hookMethod(
            io.github.a092devs.nexfusion.scopedHook(concatMethod) {
                before { param ->
                    @Suppress("UNCHECKED_CAST")
                    val texts = param.args.getOrNull(0) as? Array<CharSequence> ?: return@before
                    param.result = LayoutComponentsFilter.concatHistoryVideoText(texts)
                }
            }
        )
    }

    runCatching {
        val parentViewMethod = ::HideShowMoreButtonGetParentViewMethod.method.apply { isAccessible = true }
        val textViewField = ::HideShowMoreButtonTextViewField.field.apply { isAccessible = true }
        val buttonContainerField = ::HideShowMoreButtonContainerField.field.apply { isAccessible = true }
        ::HideShowMoreButtonMethod.hookMethod {
            after { param ->
                val inst = param.thisObject ?: return@after
                val parent = parentViewMethod.invoke(inst) as? View ?: return@after
                val container = buttonContainerField.get(inst) as? View ?: return@after
                val tv = textViewField.get(inst) as? android.widget.TextView ?: return@after
                LayoutComponentsFilter.hideShowMoreButton(parent, container, tv)
            }
        }
    }

    runCatching {
        val addAllMethod = ::MenuItemListAddAllMethod.method
        MenuItemListBuilderFingerprint.hookMethod(
            io.github.a092devs.nexfusion.scopedHook(addAllMethod) {
                before { param ->
                    val items = param.args.getOrNull(0) as? Iterable<*> ?: return@before
                    param.args[0] = LayoutComponentsFilter.hideFlyoutMenuItems(items)
                }
            }
        )
    }

    runCatching {
        val collectionStreamMethod = Class.forName(
            "j\$.util.Collection\$-EL",
            false,
            LayoutComponentsFilter::class.java.classLoader,
        ).getMethod("stream", java.util.Collection::class.java)
        ConditionalMenuItemResolvedFingerprint.hookMethod(
            io.github.a092devs.nexfusion.scopedHook(collectionStreamMethod) {
                before { param ->
                    val items = param.args.getOrNull(0) as? Iterable<*> ?: return@before
                    val filtered = LayoutComponentsFilter.hideFlyoutMenuItems(items) as? java.util.Collection<*>
                        ?: return@before
                    param.args[0] = filtered
                }
            }
        )
    }

    runCatching {
        val suggestionsField = ::SearchSuggestionCollectionField.field.apply { isAccessible = true }
        val typedStringField = ::SearchTypedStringField.field.apply { isAccessible = true }
        val endpointField = ::SearchSuggestionEndpointField.field.apply { isAccessible = true }
        val endpointClass = endpointField.declaringClass
        SearchBoxTypingStringFingerprint.hookMethod {
            before { param ->
                val state = param.args.getOrNull(0) ?: return@before
                val typed = typedStringField.get(state) as? String
                if (!LayoutComponentsFilter.hideYouMayLikeSection(typed)) return@before
                val suggestions = suggestionsField.get(state) as? Collection<*> ?: return@before
                val filtered = ArrayList<Any?>()
                for (item in suggestions) {
                    if (endpointClass.isInstance(item)) {
                        val endpoint = endpointField.get(item) as? String
                        if (LayoutComponentsFilter.isSearchHistory(item, endpoint)) {
                            filtered.add(item)
                        }
                    } else {
                        filtered.add(item)
                    }
                }
                suggestionsField.set(state, filtered)
            }
        }
    }

    runCatching {
        val boxClass = classLoader.loadClass(
            "com.google.android.apps.youtube.app.player.overlay.fullscreenengagement.layout.MetadataHighlightsColumnLinearLayout"
        )
        val setMeasuredDimension = View::class.java.getDeclaredMethod(
            "setMeasuredDimension",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
        ).apply { isAccessible = true }
        boxClass.getDeclaredMethod(
            "onMeasure",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
        ).hookMethod {
            after { param ->
                val box = param.thisObject as? android.view.ViewGroup ?: return@after
                if (LayoutComponentsFilter.isEngagementPanelBoxEmpty(box)) {
                    setMeasuredDimension.invoke(box, 0, 0)
                }
            }
        }
    }

    runCatching {
        val subheaderId = getIdIdentifier("panel_subheader")
        PanelSubheaderHideFingerprint.hookMethod {
            after { param ->
                val root = param.args.firstOrNull { it is View } as? View ?: return@after
                val subheader = if (subheaderId != 0) root.findViewById<View>(subheaderId) else null
                if (subheader != null) {
                    CommentsFilter.hideInComments(subheader)
                }
            }
        }
    }

    runCatching {
        TapAndHoldSpeedHideFingerprint.hookMethod {
            before { LayoutComponentsFilter.onTapAndHoldStart() }
        }
        ::TapAndHoldSpeedEndHideMethod.hookMethod {
            before { LayoutComponentsFilter.onTapAndHoldEnd() }
        }
    }

    runCatching {
        io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride(
            45858211L,
            CommentsFilter::useLiveChatGiftButtonOverlay,
        )
    }

    runCatching {
        TimeBarEntryPointVisibilityFingerprint.hookMethod {
            before { param ->
                val show = param.args.getOrNull(0) as? Boolean ?: return@before
                param.args[0] = LayoutComponentsFilter.showTimeBarEntryPoint(show, false)
            }
        }
    }

    runCatching {
        ChannelTabsBuilderFingerprint.hookMethod {
            before { param ->
                val list = param.args.getOrNull(0) as? MutableList<*> ?: return@before
                LayoutComponentsFilter.setChannelTabs(list, list)
                LayoutComponentsFilter.getChannelTabSelectedIndex(0)
            }
        }
    }

    runCatching {
        ChannelTabTitleHideFingerprint.hookMethod {
            after { param ->
                val title = param.result as? String ?: return@after
                if (LayoutComponentsFilter.hideChannelTab(title)) {
                    param.result = ""
                }
            }
        }
    }

    runCatching {
        FeedSubtitleSpanFingerprint.hookMethod {
            after { param ->
                val span = param.result as? android.text.SpannableString ?: return@after
                param.result = LayoutComponentsFilter.modifyFeedSubtitleSpan(span, 0f)
            }
        }
    }

    runCatching {
        PlaylistVideoMetadataTextFingerprint.hookMethod {
            before { param ->
                val text = param.args.getOrNull(0) as? CharSequence ?: return@before
                param.args[0] = LayoutComponentsFilter.modifyPlaylistVideoMetadata(text)
            }
        }
    }

    runCatching {
        LiveChatLogFingerprint.hookMethod {
            before { param ->
                CommentsFilter.logLiveChat("live_chat", 0, false, param.thisObject)
            }
        }
    }
}

private object TimeBarEntryPointVisibilityFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Z"),
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.string("time_bar_chapter_title"),
    ),
)

private object ChannelTabsBuilderFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Ljava/util/List;"),
    filters = listOf(
        methodCall(smali = "Ljava/util/List;->addAll(Ljava/util/Collection;)Z"),
    ),
)

private object ChannelTabTitleHideFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/String;",
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.string("channel_tab_title"),
    ),
)

private object FeedSubtitleSpanFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Landroid/text/SpannableString;",
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.string("feed_subtitle"),
    ),
)

private object PlaylistVideoMetadataTextFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Ljava/lang/CharSequence;"),
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.string("playlist_video_metadata"),
    ),
)

private object LiveChatLogFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.string("live_chat_message"),
    ),
)

private object PanelSubheaderHideFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "V",
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.resourceLiteral(
            io.github.a092devs.nexfusion.morphe.ResourceType.ID,
            "panel_header",
        ),
        io.github.a092devs.nexfusion.morphe.resourceLiteral(
            io.github.a092devs.nexfusion.morphe.ResourceType.ID,
            "close_button",
        ),
        io.github.a092devs.nexfusion.morphe.resourceLiteral(
            io.github.a092devs.nexfusion.morphe.ResourceType.ID,
            "panel_subheader",
        ),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, name = "removeAllViews"),
    ),
)

private object TapAndHoldSpeedHideFingerprint : Fingerprint(
    name = "run",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Landroid/os/Handler;"),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            smali = "Landroid/os/Handler;->removeCallbacks(Ljava/lang/Runnable;)V",
        ),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = listOf(), returnType = "Z"),
        io.github.a092devs.nexfusion.morphe.opcode(Opcode.IF_EQZ),
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, type = "Z"),
        io.github.a092devs.nexfusion.morphe.opcode(Opcode.IF_NEZ),
        io.github.a092devs.nexfusion.morphe.opcode(Opcode.IGET_OBJECT),
    ),
)

private val TapAndHoldSpeedEndHideMethod = findMethodDirect {
    val typeDesc = TapAndHoldSpeedHideFingerprint.instructionMatches[6].instruction.fieldRef!!.type.descriptor
    Fingerprint(
        definingClass = typeDesc,
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf(),
    )()
}

private object ActionBarMenuBuilderFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "V",
    filters = listOf(
        methodCall(definingClass = "Landroid/util/SparseArray;", name = "size"),
        methodCall(definingClass = "Landroid/view/MenuInflater;", name = "inflate"),
        methodCall(definingClass = "Landroid/view/Menu;", name = "add"),
        methodCall(definingClass = "Landroid/view/Menu;", name = "getItem"),
        io.github.a092devs.nexfusion.morphe.opcode(Opcode.RETURN_VOID),
    ),
)

private object HatsSurveyDisplayFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        methodCall(
            definingClass = "Lcom/google/android/apps/youtube/app/common/ui/bottomui/BottomUiContainer;",
            parameters = listOf(),
            returnType = "Lcom/google/android/apps/youtube/app/common/ui/bottomui/HatsContainer;"
        ),
        methodCall(
            definingClass = "Lcom/google/android/apps/youtube/app/common/ui/bottomui/BottomUiContainer;",
            parameters = listOf("L", "L", "L"),
            returnType = "V"
        )
    )
)

private object TimelineMarkerTypeFingerprint : Fingerprint(
    name = "<clinit>",
    strings = listOf("AD_MARKER", "LIVE_AD_MARKER", "HEATMAP_MARKER")
)

private val AddTimelineMarkersMethod = findMethodDirect {
    val typeDesc = "L${TimelineMarkerTypeFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf("Ljava/lang/String;", "L", "L"),
        filters = listOf(
            methodCall(definingClass = "Ljava/util/Map;", name = "containsKey"),
            methodCall(definingClass = "Lj$/util/DesugarCollections;", name = "synchronizedMap"),
            fieldAccess(
                opcode = Opcode.SGET_OBJECT,
                definingClass = typeDesc,
                type = typeDesc
            )
        )
    )()
}

private object CreatePlayerOverviewFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.resourceLiteral(
            io.github.a092devs.nexfusion.morphe.ResourceType.ID,
            "scrim_overlay",
        ),
        io.github.a092devs.nexfusion.morphe.checkCast(
            "Landroid/widget/ImageView;",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(10),
        ),
    ),
)

private val ShowControlsOnRelatedPanelDragMethod = findMethodDirect {
    val declaringDesc = "L${CreatePlayerOverviewFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        definingClass = declaringDesc,
        accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf("F"),
        filters = listOf(
            io.github.a092devs.nexfusion.morphe.opcode(Opcode.IF_GEZ),
            methodCall(
                opcode = Opcode.INVOKE_VIRTUAL,
                definingClass = declaringDesc,
                parameters = listOf(),
                returnType = "V",
            ),
            io.github.a092devs.nexfusion.morphe.opcode(
                Opcode.RETURN_VOID,
                io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
            ),
        ),
    )()
}

private object InformationButtonFingerprint : Fingerprint(
    parameters = listOf("Landroid/content/Context;"),
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.resourceLiteral(
            io.github.a092devs.nexfusion.morphe.ResourceType.ID,
            "information_button",
        ),
        io.github.a092devs.nexfusion.morphe.opcode(Opcode.CHECK_CAST),
    ),
)

private val EngagementPanelHeaderButtonMethod = findMethodDirect {
    val declaringDesc = "L${InformationButtonFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        definingClass = declaringDesc,
        returnType = "V",
        parameters = listOf("Landroid/widget/ImageView;", "L"),
        filters = listOf(
            methodCall(smali = "Landroid/widget/ImageView;->setOnClickListener(Landroid/view/View\$OnClickListener;)V"),
            methodCall(returnType = "I", parameters = listOf("L")),
            methodCall(
                smali = "Landroid/widget/ImageView;->setImageResource(I)V",
                location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(5),
            ),
        ),
    )()
}

private object CompactVideoViewCountFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.string("fixed_width"),
        methodCall(smali = "Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z"),
        io.github.a092devs.nexfusion.morphe.string(
            " \u00b7 ",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(5),
        ),
        methodCall(smali = "Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z"),
    ),
)

private object HistoryVideoViewCountFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        methodCall(smali = "Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z"),
        io.github.a092devs.nexfusion.morphe.string(
            " \u00b7 ",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(6),
        ),
        io.github.a092devs.nexfusion.morphe.opcode(
            Opcode.APUT_OBJECT,
            io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
        io.github.a092devs.nexfusion.morphe.opcode(
            Opcode.APUT_OBJECT,
            io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
        methodCall(
            smali = "Landroid/text/TextUtils;->concat([Ljava/lang/CharSequence;)Ljava/lang/CharSequence;",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
    ),
)

private object HideShowMoreButtonSetViewFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.resourceLiteral(
            io.github.a092devs.nexfusion.morphe.ResourceType.ID,
            "link_text_start",
        ),
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this",
            type = "Landroid/widget/TextView;",
        ),
        io.github.a092devs.nexfusion.morphe.resourceLiteral(
            io.github.a092devs.nexfusion.morphe.ResourceType.ID,
            "expand_button_container",
        ),
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this",
            type = "Landroid/view/View;",
        ),
    ),
)

private val HideShowMoreButtonTextViewField = io.github.a092devs.nexfusion.morphe.findFieldDirect {
    HideShowMoreButtonSetViewFingerprint.instructionMatches[1].instruction.fieldRef!!
}

private val HideShowMoreButtonContainerField = io.github.a092devs.nexfusion.morphe.findFieldDirect {
    HideShowMoreButtonSetViewFingerprint.instructionMatches[3].instruction.fieldRef!!
}

private val HideShowMoreButtonGetParentViewMethod = findMethodDirect {
    val declaringDesc = "L${HideShowMoreButtonSetViewFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        definingClass = declaringDesc,
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "Landroid/view/View;",
        parameters = listOf(),
    )()
}

private val HideShowMoreButtonMethod = findMethodDirect {
    val declaringDesc = "L${HideShowMoreButtonSetViewFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        definingClass = declaringDesc,
        returnType = "V",
        parameters = listOf("L", "Ljava/lang/Object;"),
        filters = listOf(
            methodCall(
                opcode = Opcode.INVOKE_VIRTUAL,
                smali = "Landroid/view/View;->setContentDescription(Ljava/lang/CharSequence;)V",
            ),
        ),
    )()
}

private object MenuItemListBuilderFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "L",
    parameters = listOf("L", "Ljava/lang/Object;", "L", "L"),
    filters = listOf(
        methodCall(smali = "Ljava/util/List;->iterator()Ljava/util/Iterator;"),
        methodCall(smali = "Ljava/util/Iterator;->hasNext()Z"),
        methodCall(smali = "Ljava/util/Iterator;->next()Ljava/lang/Object;"),
        io.github.a092devs.nexfusion.morphe.opcode(
            Opcode.MOVE_RESULT_OBJECT,
            io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
        io.github.a092devs.nexfusion.morphe.opcode(
            Opcode.CHECK_CAST,
            io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            parameters = listOf("L", "Ljava/lang/Object;", "L", "L"),
            returnType = "L",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
        io.github.a092devs.nexfusion.morphe.opcode(
            Opcode.MOVE_RESULT_OBJECT,
            io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
        methodCall(
            parameters = listOf("Ljava/lang/Iterable;"),
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
    ),
)

private val MenuItemListAddAllMethod = findMethodDirect {
    MenuItemListBuilderFingerprint.instructionMatches.last().instruction.methodRef!!
}

private object ConditionalMenuItemResolvedFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(
        methodCall(smali = "Lj\$/util/Collection\$-EL;->stream(Ljava/util/Collection;)Lj\$/util/stream/Stream;"),
        methodCall(
            definingClass = "Lj\$/util/stream/Stream;",
            name = "filter",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(15),
        ),
        methodCall(
            definingClass = "Lj\$/util/stream/Stream;",
            name = "collect",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(15),
        ),
        methodCall(name = "remove", parameters = listOf("I"), returnType = "Ljava/lang/Object;"),
        methodCall(
            name = "addAll",
            parameters = listOf("I", "Ljava/util/Collection;"),
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
    ),
)

private object SearchBoxTypingStringFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Ljava/util/Collection;"),
        methodCall(
            smali = "Ljava/util/ArrayList;-><init>(Ljava/util/Collection;)V",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(5),
        ),
        fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Ljava/lang/String;"),
        methodCall(
            smali = "Ljava/lang/String;->isEmpty()Z",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(5),
        ),
        io.github.a092devs.nexfusion.morphe.resourceLiteral(
            io.github.a092devs.nexfusion.morphe.ResourceType.DIMEN,
            "suggestion_category_divider_height",
        ),
    ),
)

private val SearchSuggestionCollectionField = io.github.a092devs.nexfusion.morphe.findFieldDirect {
    SearchBoxTypingStringFingerprint.instructionMatches.first().instruction.fieldRef!!
}

private val SearchTypedStringField = io.github.a092devs.nexfusion.morphe.findFieldDirect {
    SearchBoxTypingStringFingerprint.instructionMatches[2].instruction.fieldRef!!
}

private object SearchSuggestionEndpointConstructorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    returnType = "V",
    filters = listOf(io.github.a092devs.nexfusion.morphe.string("\u2026 ")),
)

private val SearchSuggestionEndpointField = io.github.a092devs.nexfusion.morphe.findFieldDirect {
    val declaringDesc = "L${SearchSuggestionEndpointConstructorFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        definingClass = declaringDesc,
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "Z",
        parameters = listOf(),
        filters = listOf(
            fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Ljava/lang/String;"),
            methodCall(
                opcode = Opcode.INVOKE_STATIC,
                smali = "Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z",
            ),
        ),
    ).instructionMatches.first().instruction.fieldRef!!
}
