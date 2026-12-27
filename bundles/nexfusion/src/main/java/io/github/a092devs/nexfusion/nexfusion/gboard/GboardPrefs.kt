// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.content.Context
import android.content.SharedPreferences

/**
 * Isolated preferences store for Gboard NexFusion settings.
 * Stored in `nexfusion_gboard_prefs` so it never interferes with Gboard's
 * native preferences or Google Translate.
 */
object GboardPrefs {
    private const val PREFS_NAME = "nexfusion_gboard_prefs"

    data class ToggleSpec(
        val key: String,
        val category: String,
        val title: String,
        val summary: String,
        val default: Boolean,
        val flags: Map<String, Any> = emptyMap(),
    )

    val TOGGLES = listOf(
        // Productivity & Tools
        ToggleSpec(
            key = "simple_calculator",
            category = "PRODUCTIVITY & TOOLS",
            title = "Calculator",
            summary = "Show basic & scientific answers (e.g. 2(3+4)=, sin(30)=) as a suggestion chip",
            default = true,
        ),
        ToggleSpec(
            key = "text_shortcuts",
            category = "PRODUCTIVITY & TOOLS",
            title = "Text Shortcuts",
            summary = "Expand case-sensitive shortcuts followed by space (e.g. omw, brb, tyvm)",
            default = true,
        ),
        ToggleSpec(
            key = "typing_stats",
            category = "PRODUCTIVITY & TOOLS",
            title = "Typing Statistics",
            summary = "Track words and characters typed locally on device",
            default = true,
        ),

        // Visual Effects & Sound
        ToggleSpec(
            key = "key_press_visual_effects",
            category = "VISUAL EFFECTS & SOUND",
            title = "Key Press Visual Effects",
            summary = "Show subtle ripple glow pulses on every keypress",
            default = false,
        ),
        ToggleSpec(
            key = "custom_keypress_sounds",
            category = "VISUAL EFFECTS & SOUND",
            title = "Custom Key Press Sounds",
            summary = "Play crisp synthesized mechanical click sounds on keypress",
            default = false,
        ),
        ToggleSpec(
            key = "smooth_suggestion_animations",
            category = "VISUAL EFFECTS & SOUND",
            title = "Smooth Suggestion Animations",
            summary = "Animate candidate suggestion chips smoothly as they appear",
            default = true,
        ),
        ToggleSpec(
            key = "custom_theme_import",
            category = "VISUAL EFFECTS & SOUND",
            title = "Custom Theme Color",
            summary = "Apply a custom dark/midnight background tint preset",
            default = false,
        ),

        // AI & Voice
        ToggleSpec(
            key = "ai_writing_tools",
            category = "AI & VOICE",
            title = "AI Writing Tools",
            summary = "Enable Writing Tools V2, proofread, tone rewrite, and voice commands",
            default = true,
            flags = mapOf(
                "enable_llm_pc" to true,
                "enable_llm_pc_flow_mode" to true,
                "writing_tools" to true,
                "writing_helper" to true,
                "config_proofread" to true,
                "writing_helper_on_selected_text" to true,
                "writing_helper_enable_text_stylization_internal" to true,
                "enable_writing_tools_cooperative_mode" to true,
                "enable_writing_tools_for_minors" to true,
                "enable_writing_tools_voice_commands" to true,
                "writing_tools_enable_stable_entrance" to true,
                "writing_tools_context_opt_in" to true,
                "enable_writing_tools_replace_button" to true,
                "writing_tools_replace_button" to true,
                "writing_tools_enable_streaming_ui" to true,
                "writing_helper_chip_in_spellchecker" to true,
                "enable_super_icon_in_dynamic_writing_tools" to true,
                "writing_tools_4c" to true,
                "writing_tools_enable_hybrid" to false,
                "enable_writing_tools_v2" to true,
                "enable_writing_tools_v2_on_toolbar" to true,
                "writing_tools_v2" to true,
                "writing_tools_v2_backend_type" to 1L,
                "enable_on_device_proofread" to false,
                "enable_nga_lab_modeless_smartedit" to true,
                "nga_lab_modeless_smartedit_regex_version" to "v3",
                "writing_tools_voice_commands_i18n_languages" to "*",
                "writing_helper_supported_language_tags" to "*",
                "llm_pc_supported_language_tags" to "*",
                "writing_helper_app_allowlist" to "*",
                "writing_tools_p13n_app_allowlist" to "*",
                "proofread_supported_apps" to "*",
            ),
        ),
        ToggleSpec(
            key = "rambler_voice_typing",
            category = "AI & VOICE",
            title = "Advanced & Natural Voice Typing",
            summary = "Enable consolidated speech stack, auto-punctuation, and voice corrections",
            default = true,
            flags = mapOf(
                "enable_nga" to true,
                "enable_advanced_features_in_consolidated_sd_stack" to true,
                "enable_dictation_feature_split_install" to true,
                "handle_fallback_inside_sd_stack" to true,
                "enable_sticky_mic_background" to true,
                "enable_soda_longform_experiment" to true,
                "show_rambler_dict_settings" to true,
                "show_clear_all_corrected_words_settings" to true,
                "show_personal_dict_biasing_settings_toggle" to true,
                "enable_rambler_voice_correction_list_setting" to true,
                "enable_rambler_voice_correction_list_import_export" to true,
                "ad_activation_type" to 2L,
                "enable_agentic_dictation" to true,
                "config_agentic_dictation" to true,
                "enable_jetson_in_toolbar" to true,
                "rambler_motion_with_gradient_color" to true,
                "agentic_dictation_spot_light2" to true,
                "agentic_dictation_new_gi_motion" to true,
                "enable_pcm_audio_caching_for_offline_fallback" to true,
                "agentic_dictation_enable_seamless_fallback" to true,
                "agentic_dictation_enable_proactive_parallel_asr" to true,
                "immediately_end_dictation_on_keyboard_hidden" to true,
                "rambler_al_in_situ_edu_tooltip" to false,
                "agentic_dictation_enable_promo_banner" to false,
                "agentic_dictation_promo_banner" to false,
                "agentic_dictation_promo_banner_max_show_count" to 0L,
                "voice_donation_promo_banner" to false,
                "dictation_promo_banner" to false,
                "dictation_promo_banner_max_show_count" to 0L,
            ),
        ),
        ToggleSpec(
            key = "bluetooth_mic",
            category = "AI & VOICE",
            title = "Use Bluetooth Microphone",
            summary = "Enable Bluetooth microphone option under Voice typing settings",
            default = true,
            flags = mapOf("enable_use_bluetooth_setting" to true),
        ),
        ToggleSpec(
            key = "scan_text_ocr",
            category = "AI & VOICE",
            title = "Enable OCR / Scan Text",
            summary = "Unlock the camera OCR scan text button in the toolbar",
            default = true,
            flags = mapOf(
                "enable_ocr" to true,
                "config_ocr" to true,
            ),
        ),
        ToggleSpec(
            key = "sign_language_interpretation",
            category = "AI & VOICE",
            title = "Sign Language Interpretation",
            summary = "Enable camera-based sign language detection and text input",
            default = false,
            flags = mapOf(
                "enable_signboard" to true,
                "on_demand_feature_split" to true,
                "auto_show_signboard" to true,
                "signboard_download" to true,
                "signboard_download_dialog" to true,
                "signboard_download_toast" to true,
                "signboard_move_ap_prompt" to true,
                "signboard_prompt_manual_trigger" to true,
                "signboard_auto_show_prompt" to true,
                "use_4c_in_signboard" to true,
            ),
        ),

        // Translation & Clipboard
        ToggleSpec(
            key = "remove_translate_limit",
            category = "TRANSLATE & CLIPBOARD",
            title = "Remove Translate Limit",
            summary = "Remove the 200-character limit in inline Google Translate",
            default = true,
        ),
        ToggleSpec(
            key = "extended_clipboard",
            category = "TRANSLATE & CLIPBOARD",
            title = "Extended Clipboard (30 days)",
            summary = "Keep clipboard items for 30 days and raise clip limit to 20,000 chars",
            default = true,
            flags = mapOf(
                "text_clip_item_char_limit" to 20_000L,
                "enable_extended_clipboard_history" to true,
                "enable_screenshot_in_clipboard" to true,
                "enable_clipboard_image_suggestion" to true,
                "enable_screenshot_chip" to true,
                "enable_clipboard_recent_screenshot" to true,
                "enable_auto_paste_chips" to true,
            ),
        ),
        ToggleSpec(
            key = "clean_clipboard_links",
            category = "TRANSLATE & CLIPBOARD",
            title = "Clean Clipboard Links",
            summary = "Strip tracking parameters (utm_*, fbclid, gclid, si) from copied URLs",
            default = true,
        ),

        // Toolbar & Layout
        ToggleSpec(
            key = "new_toolbar_menu",
            category = "TOOLBAR & LAYOUT",
            title = "Top Toolbar Item Count (6 items)",
            summary = "Enable redesigned access-points menu and 6 toolbar slots",
            default = true,
            flags = mapOf(
                "enable_access_points_menu_redesign" to true,
                "config_max_access_points" to 6L,
                "config_default_access_points_num_on_bar" to 6L,
            ),
        ),
        ToggleSpec(
            key = "close_suggestions_btn",
            category = "TOOLBAR & LAYOUT",
            title = "Close Proactive Suggestions",
            summary = "Show a dismiss button in the proactive suggestions bar",
            default = true,
            flags = mapOf("enable_close_proactive_suggestions_access_point" to true),
        ),
        ToggleSpec(
            key = "edge_to_edge",
            category = "TOOLBAR & LAYOUT",
            title = "Edge-to-Edge Keyboard",
            summary = "Enable automatic edge-to-edge keyboard rendering across apps",
            default = true,
            flags = mapOf(
                "auto_edge_to_edge_keyboard" to true,
                "edge_to_edge_app_list" to "*",
            ),
        ),
        ToggleSpec(
            key = "key_shape_selection",
            category = "TOOLBAR & LAYOUT",
            title = "Key Shape Selection",
            summary = "Enable rounded and pill keycap shapes in Theme details",
            default = true,
            flags = mapOf(
                "more_pill_keys" to true,
                "belka_rounded_keyboard" to true,
                "enable_rounded_keys" to true,
                "enable_rounded_key_by_default" to true,
                "semi_rounded_key_radius_max_dp" to 20L,
            ),
        ),
        ToggleSpec(
            key = "expressive_look",
            category = "TOOLBAR & LAYOUT",
            title = "Material 3 Expressive Look",
            summary = "Enable Google Sans Flex keycap styling and GM3 expressive UI",
            default = true,
            flags = mapOf(
                "google_sans_flex" to true,
                "platform_google_sans_flex" to true,
                "gm3_expressive" to true,
            ),
        ),
        ToggleSpec(
            key = "amoled_dark",
            category = "TOOLBAR & LAYOUT",
            title = "AMOLED Dark Keyboard",
            summary = "Turn dark keyboard background pure black (#000000)",
            default = false,
        ),
        ToggleSpec(
            key = "zero_bottom_inset",
            category = "TOOLBAR & LAYOUT",
            title = "Zero Bottom Inset",
            summary = "Remove extra bottom padding under the keyboard",
            default = false,
        ),
        ToggleSpec(
            key = "split_keyboard",
            category = "TOOLBAR & LAYOUT",
            title = "Enable Split Keyboard",
            summary = "Enable split keyboard layout support",
            default = true,
            flags = mapOf(
                "enable_split_keyboard" to true,
                "split" to true,
            ),
        ),

        // Typing, Gestures & Predictions
        ToggleSpec(
            key = "cursor_trackpad",
            category = "TYPING & GESTURES",
            title = "Cursor Trackpad Mode",
            summary = "Enable Gboard's native long-press spacebar trackpad & cursor lock mode",
            default = false,
            flags = mapOf(
                "free_cursor" to true,
                "free_cursor_lock_mode" to true,
                "free_cursor_trackpadlike" to false,
            ),
        ),
        ToggleSpec(
            key = "grammar_checker",
            category = "TYPING & GESTURES",
            title = "Grammar Checker",
            summary = "Enable Text correction > Grammar check and spell checker chips",
            default = true,
            flags = mapOf(
                "enable_grammar_checker" to true,
                "enable_inline_suggestions_on_client_side" to true,
                "enable_spellchecker_chips_ui" to true,
                "enable_spellchecker_chips_ui_web_view" to true,
                "spellchecker_enable_chips_ui" to true,
            ),
        ),
        ToggleSpec(
            key = "inline_suggestions",
            category = "TYPING & GESTURES",
            title = "Inline Suggestions & Smart Compose",
            summary = "Enable decoder-side inline and multiword predictive suggestions",
            default = true,
            flags = mapOf(
                "enable_smart_compose" to true,
                "enable_inline_suggestions_on_all_fields" to true,
                "enable_inline_completion" to true,
                "enable_delight5_smart_compose" to true,
                "enable_inline_suggestions_on_decoder_side" to true,
                "enable_inline_suggestions_with_ac_from_crank_cifg" to true,
                "enable_multiword_predictions_as_inline_from_crank_cifg" to true,
                "enable_multiword_suggestions_as_inline_from_crank_cifg" to true,
                "smart_compose_status" to 1L,
            ),
        ),
        ToggleSpec(
            key = "smart_auto_correction",
            category = "TYPING & GESTURES",
            title = "Smart Auto-Correction",
            summary = "Revert auto-corrected words on backspace and improve learning",
            default = true,
            flags = mapOf(
                "auto_correct_with_replace_text" to true,
                "enable_revert_auto_correct_on_pk" to true,
                "enable_pk_spatial_model_features" to true,
                "enable_two_stage_decoder" to true,
                "fix_first_auto_correction_commit" to true,
            ),
        ),
        ToggleSpec(
            key = "undo_controls",
            category = "TYPING & GESTURES",
            title = "Undo Action Controls",
            summary = "Proactive 1-tap Undo buttons after replacements and autocorrect",
            default = true,
            flags = mapOf(
                "undo_proactive_post_correction" to true,
                "undo_proactive_auto_correction_cooperative" to true,
                "undo_enable_chunk_fusion" to true,
                "nga_enable_undo_delete" to true,
                "undo_max_chunk" to 100L,
            ),
        ),

        // Emoji, Media & Haptics
        ToggleSpec(
            key = "emoji_kitchen_browse",
            category = "EMOJI & MEDIA",
            title = "Emoji Kitchen Browse",
            summary = "Restore Emoji Kitchen expand browse button and mix animations",
            default = true,
            flags = mapOf(
                "enable_play_emoji_kitchen_mix_animation" to true,
                "enable_transition_between_emoji_and_emoji_kitchen_browse" to true,
                "supported_languages_for_emoji_kitchen_search_in_browse" to "*",
            ),
        ),
        ToggleSpec(
            key = "emoji_palette_v2",
            category = "EMOJI & MEDIA",
            title = "Emoji Palette V2 & Size",
            summary = "Redesigned emoji picker with frequent/recent tabs and scaling",
            default = true,
            flags = mapOf(
                "emoji_palette_v2" to true,
                "enable_frequent_emoji_recent_tab" to true,
                "enable_emoji_frequent_recent_switch_option" to true,
                "emoji_scale_supported" to true,
            ),
        ),
        ToggleSpec(
            key = "magic_emoji",
            category = "EMOJI & MEDIA",
            title = "Quick & Magic Emoji",
            summary = "Enable fast-access emoji bar, Emojify, and Emogen entry points",
            default = true,
            flags = mapOf(
                "enable_fast_access_bar" to true,
                "enable_emojify" to true,
                "enable_emojify_settings_option" to true,
                "enable_emogen" to true,
                "emogen_entry_point" to true,
                "emogen_feature_enabled" to true,
                "emogen_in_access_points" to true,
            ),
        ),
        ToggleSpec(
            key = "disable_gifs_stickers",
            category = "EMOJI & MEDIA",
            title = "Disable GIFs & Stickers",
            summary = "Hide GIF and sticker tabs, trending feeds, and predictions",
            default = false,
            flags = mapOf(
                "add_featured_pack_on_sticker_share" to false,
                "emotion_model_enabled_in_gif_tab" to false,
                "enable_contextual_gif_search_query_suggestion" to false,
                "enable_custom_gif_categories" to false,
                "enable_custom_sticker_tab" to false,
                "enable_proactive_gif_categories_with_icon" to false,
                "enable_sticker_predictions_while_typing" to false,
                "enable_tenor_trending_categories" to false,
                "enable_tenor_trending_gifs" to false,
                "hide_custom_sticker_tab" to true,
            ),
        ),
        ToggleSpec(
            key = "modern_haptics",
            category = "EMOJI & MEDIA",
            title = "Keypress Vibration Intensity Control",
            summary = "Control keypress vibration strength instead of duration on Android 11+",
            default = true,
            flags = mapOf(
                "vibration_effect_min_sdk" to 30L,
                "vibration_strength_supported" to true,
                "enable_vibration_strength_slider" to true,
                "enable_haptic_feedback_level" to true,
            ),
        ),
        ToggleSpec(
            key = "incognito_toggle",
            category = "EMOJI & MEDIA",
            title = "Incognito Mode Toggle",
            summary = "Add a manual Incognito switch button in the toolbar",
            default = true,
            flags = mapOf(
                "enable_incognito_mode_entry_point" to true,
                "allow_incognito_mode_switch" to true,
                "enable_incognito_mode" to true,
                "enable_incognito_mode_switch" to true,
                "show_incognito_mode_toggle" to true,
            ),
        ),
    )

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context, key: String, default: Boolean = true): Boolean =
        runCatching { prefs(context).getBoolean(key, default) }.getOrDefault(default)

    fun setEnabled(context: Context, key: String, value: Boolean) {
        runCatching { prefs(context).edit().putBoolean(key, value).apply() }
    }

    fun activeFlags(context: Context): Map<String, Any> {
        val map = LinkedHashMap<String, Any>()
        for (spec in TOGGLES) {
            if (spec.flags.isNotEmpty() && isEnabled(context, spec.key, spec.default)) {
                map.putAll(spec.flags)
            }
        }
        return map
    }
}
