package io.github.a092devs.nexfusion.nexfusion.gboard

import android.content.Context
import android.text.InputFilter
import android.widget.EditText
import android.widget.TextView
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.patch
import java.util.concurrent.TimeUnit

// Ported from assc0d3r/GLYPHCHEMY (GPL-3.0).

val GboardSettingsMenu = patch(
    name = "NexFusion settings",
    description = "Adds a NexFusion settings screen inside Gboard to manage clipboard, haptics, and feature toggles.",
    use = false,
) {
    GboardSettingsHook.install(classLoader)
}

val GboardRamblerVoiceTyping = patch(
    name = "Rambler & Advanced Voice Typing",
    description = "Enables Gemini Rambler natural voice typing and NGA consolidated speech dictation.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_nga" to FlagOverride.forceTrue(),
        "enable_advanced_features_in_consolidated_sd_stack" to FlagOverride.forceTrue(),
        "enable_dictation_feature_split_install" to FlagOverride.forceTrue(),
        "handle_fallback_inside_sd_stack" to FlagOverride.forceTrue(),
        "enable_sticky_mic_background" to FlagOverride.forceTrue(),
        "immediately_end_dictation_on_keyboard_hidden" to FlagOverride.forceTrue(),
        "enable_soda_longform_experiment" to FlagOverride.forceTrue(),
        "enable_s3_as_fallback_in_smart_dictation" to FlagOverride.forceTrue(),
        "cache_and_coalesce_sbg_availability_checks" to FlagOverride.forceTrue(),
        "show_rambler_dict_settings" to FlagOverride.forceTrue(),
        "ad_activation_type" to FlagOverride.forceLong(2L),
        "agentic_dictation_deactivation_delay_ms" to FlagOverride.forceLong(250L),
        "enable_agentic_dictation" to FlagOverride.forceTrue(),
        "config_agentic_dictation" to FlagOverride.forceTrue(),
        "enable_jetson_in_toolbar" to FlagOverride.forceTrue(),
        "filter_rambler_contributed_input_view_session" to FlagOverride.forceTrue(),
        "enable_rambler_toolbar_at_cursor_position" to FlagOverride.forceFalse(),
        "enable_rambler_al_toolbar" to FlagOverride.forceFalse(),
        "enable_rambler_al_toolbar_overflow_menu" to FlagOverride.forceFalse(),
        "enable_hide_rambler_al_idling_state" to FlagOverride.forceTrue(),
        "enable_rambler_al_show_hide_new_animation" to FlagOverride.forceFalse(),
        "enable_rambler_al_teleporting_animation" to FlagOverride.forceFalse(),
        "rambler_motion_with_gradient_color" to FlagOverride.forceTrue(),
        "agentic_dictation_spot_light2" to FlagOverride.forceTrue(),
        "agentic_dictation_new_gi_motion" to FlagOverride.forceTrue(),
        "enable_jetson_s3_quota_experiment_override" to FlagOverride.forceTrue(),
        "agentic_dictation_disable_pre_session_quota_check" to FlagOverride.forceTrue(),
        "enable_pcm_audio_caching_for_offline_fallback" to FlagOverride.forceTrue(),
        "agentic_dictation_enable_seamless_fallback" to FlagOverride.forceTrue(),
        "agentic_dictation_enable_proactive_parallel_asr" to FlagOverride.forceTrue(),
        "rambler_al_in_situ_edu_tooltip" to FlagOverride.forceFalse(),
        "agentic_dictation_enable_promo_banner" to FlagOverride.forceFalse(),
        "agentic_dictation_promo_banner" to FlagOverride.forceFalse(),
        "agentic_dictation_promo_banner_max_show_count" to FlagOverride.forceLong(0L),
        "pref_key_always_show_agentic_dictation_promo_banner" to FlagOverride.forceFalse(),
        "pref_key_always_show_agentic_dictation_onboarding" to FlagOverride.forceFalse(),
        "agentic_dictation_show_onboarding" to FlagOverride.forceFalse(),
        "agentic_dictation_edits_tooltip" to FlagOverride.forceFalse(),
        "voice_donation_promo_banner" to FlagOverride.forceFalse(),
        "dictation_promo_banner" to FlagOverride.forceFalse(),
        "dictation_promo_banner_max_show_count" to FlagOverride.forceLong(0L),
    )
    enableGboardPreferences(
        booleans = mapOf(
            "enable_jetson" to true,
            "pref_key_auto_punctuation" to true,
            "pref_key_enable_auto_punctuation" to true,
            "pref_key_use_google_voice_typing" to true,
            "pref_advanced_voice_typing_enabled" to true,
            "voice_donation_opt_out" to true,
            "has_shown_voice_donation_promo" to true,
            "pref_key_always_show_agentic_dictation_promo_banner" to false,
        ),
    )
    GboardRamblerHook.install(classLoader)
}

val GboardBluetoothMic = patch(
    name = "Bluetooth mic",
    description = "Enables the Bluetooth microphone setting for voice dictation.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_use_bluetooth_setting" to FlagOverride.forceTrue(),
    )
}

val GboardWritingTools = patch(
    name = "AI Writing Tools & Flow mode",
    description = "Enables AI Writing Tools (proofread, rewrite, tone changes) and smart edit for every language.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_llm_pc" to FlagOverride.forceTrue(),
        "enable_llm_pc_flow_mode" to FlagOverride.forceTrue(),
        "writing_tools" to FlagOverride.forceTrue(),
        "writing_helper" to FlagOverride.forceTrue(),
        "config_proofread" to FlagOverride.forceTrue(),
        "writing_helper_on_selected_text" to FlagOverride.forceTrue(),
        "writing_helper_enable_text_stylization_internal" to FlagOverride.forceTrue(),
        "enable_writing_tools_cooperative_mode" to FlagOverride.forceTrue(),
        "enable_writing_tools_for_minors" to FlagOverride.forceTrue(),
        "enable_nga_lab_modeless_smartedit" to FlagOverride.forceTrue(),
        "enable_writing_tools_voice_commands" to FlagOverride.forceTrue(),
        "writing_tools_enable_stable_entrance" to FlagOverride.forceTrue(),
        "writing_tools_context_opt_in" to FlagOverride.forceTrue(),
        "enable_writing_tools_replace_button" to FlagOverride.forceTrue(),
        "writing_tools_replace_button" to FlagOverride.forceTrue(),
        "writing_tools_enable_streaming_ui" to FlagOverride.forceTrue(),
        "writing_helper_chip_in_spellchecker" to FlagOverride.forceTrue(),
        "enable_super_icon_in_dynamic_writing_tools" to FlagOverride.forceTrue(),
        "writing_tools_4c" to FlagOverride.forceTrue(),
        "writing_tools_enable_hybrid" to FlagOverride.forceFalse(),
        "enable_on_device_proofread" to FlagOverride.forceFalse(),
        "enable_writing_tools_v2" to FlagOverride.forceFalse(),
        "enable_writing_tools_v2_on_toolbar" to FlagOverride.forceFalse(),
        "writing_tools_v2" to FlagOverride.forceFalse(),
        "writing_tools_v2_backend_type" to FlagOverride.forceLong(1L),
        "writing_helper_supported_language_tags" to FlagOverride.forceString("*"),
        "llm_pc_supported_language_tags" to FlagOverride.forceString("*"),
        "writing_helper_app_allowlist" to FlagOverride.forceString("*"),
        "writing_tools_p13n_app_allowlist" to FlagOverride.forceString("*"),
        "proofread_supported_apps" to FlagOverride.forceString("*"),
        "writing_helper_server_target" to FlagOverride.forceString("gboardimagen-pa.googleapis.com"),
        "writing_helper_model_version" to FlagOverride.forceString("202408051448_prod_sd_config"),
        "writing_helper_voice_input_model_version" to FlagOverride.forceString("202408051448_prod_sd_config"),
        "writing_helper_text_stylization_model_version" to FlagOverride.forceString("202504090000_writing_tools_config"),
        "nga_lab_modeless_smartedit_regex_version" to FlagOverride.forceString("v3"),
    )
    enableGboardPreferences(
        booleans = mapOf(
            "pref_key_writing_tools_opt_in" to true,
            "pref_key_writing_tools_screen_context_opt_in" to true,
            "pref_key_writing_tools_screen_context_opt_in_v1" to true,
            "pref_ai_writing_tools_enabled" to true,
            "pref_ai_writing_tools_all_keyboards_enabled" to true,
            "pref_backend_force_server_v2" to true,
            "pref_v2_force_disabled_v1" to true,
            "pref_key_writing_tools_enable_pi_override" to false,
            "setting_writing_tools_pi_override" to false,
            "pref_key_ai_writing_tools_v2_enabled" to false,
            "pref_ai_writing_tools_v2_enabled" to false,
        ),
        strings = mapOf(
            "pref_ai_writing_tools_backend_type" to "GBOARD_SERVER",
        ),
    )
}

val GboardScanTextOcr = patch(
    name = "Scan text (Camera OCR)",
    description = "Unlocks the Camera OCR scan text viewfinder in the Gboard toolbar.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_ocr" to FlagOverride.forceTrue(),
        "config_ocr" to FlagOverride.forceTrue(),
        "ocr_password_allowlist" to FlagOverride.forceTrue(),
        "enabled_ocr_language_tags" to FlagOverride.forceString("*"),
    )
}

val GboardSignToText = patch(
    name = "Sign-to-Text (Signboard ASL)",
    description = "Enables Sign-to-Text camera translation for American Sign Language.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_signboard" to FlagOverride.forceTrue(),
        "signboard_prompt_manual_trigger" to FlagOverride.forceTrue(),
        "on_demand_feature_split" to FlagOverride.forceTrue(),
        "auto_show_signboard" to FlagOverride.forceTrue(),
        "signboard_auto_show_prompt" to FlagOverride.forceTrue(),
        "signboard_download" to FlagOverride.forceTrue(),
        "signboard_download_dialog" to FlagOverride.forceTrue(),
        "signboard_move_ap_prompt" to FlagOverride.forceTrue(),
        "use_4c_in_signboard" to FlagOverride.forceTrue(),
    )
}

val GboardRoundedKeycaps = patch(
    name = "Rounded keycaps & shapes",
    description = "Enables Material 3 Belka rounded pill keycaps and extra theme editor key shapes.",
    use = false,
) {
    enableGboardRoundedKeysPreference()
    gboardFlagOverrides(
        "belka_rounded_keyboard" to FlagOverride.forceTrue(),
        "belka_ui" to FlagOverride.forceTrue(),
        "belka_background" to FlagOverride.forceTrue(),
        "more_pill_keys" to FlagOverride.forceTrue(),
        "enable_rounded_keys" to FlagOverride.forceTrue(),
        "enable_rounded_key_by_default" to FlagOverride.forceTrue(),
        "semi_rounded_key_radius_max_dp" to FlagOverride.forceLong(20L),
        "rounded_key_banner" to FlagOverride.forceTrue(),
        "rounded_key_prompt" to FlagOverride.forceTrue(),
    )
}

val GboardGoogleSansTypography = patch(
    name = "Google Sans Flex typography",
    description = "Enables Google Sans Flex keycap font styling and GM3 expressive design.",
    use = false,
) {
    gboardFlagOverrides(
        "google_sans_flex" to FlagOverride.forceTrue(),
        "platform_google_sans_flex" to FlagOverride.forceTrue(),
        "gm3_expressive" to FlagOverride.forceTrue(),
    )
}

val GboardAccessPointsRedesign = patch(
    name = "Toolbar & access points redesign",
    description = "Enables the redesigned access points toolbar menu and increases top toolbar item count to 8.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_access_points_menu_redesign" to FlagOverride.forceTrue(),
        "config_max_access_points" to FlagOverride.forceLong(8L),
        "config_default_access_points_num_on_bar" to FlagOverride.forceLong(8L),
    )
    runCatching {
        val barCls = classLoader.loadClass("com.google.android.libraries.inputmethod.accesspoint.widget.AccessPointsBar")
        val countMethod = barCls.declaredMethods.firstOrNull {
            it.name == "h" && it.parameterTypes.isEmpty() && it.returnType == java.lang.Integer.TYPE
        }
        if (countMethod != null) {
            XposedBridge.hookMethod(countMethod, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.result = 8
                }
            })
        }
    }
}

val GboardDismissSuggestions = patch(
    name = "Close button on suggestions",
    description = "Adds an X button to dismiss proactive suggestion chips.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_close_proactive_suggestions_access_point" to FlagOverride.forceTrue(),
    )
}

val GboardCursorTrackpad = patch(
    name = "Cursor trackpad",
    description = "Move the text cursor in 2D by sliding on the spacebar.",
    use = false,
) {
    gboardFlagOverrides(
        "free_cursor" to FlagOverride.forceTrue(),
        "free_cursor_lock_mode" to FlagOverride.forceTrue(),
        "free_cursor_trackpadlike" to FlagOverride.forceTrue(),
    )
}

val GboardQuickInsert = patch(
    name = "Quick insert",
    description = "Enables Gboard's super-insert suggestions row with dynamic multi-view.",
    use = false,
) {
    gboardFlagOverrides(
        "super_insert" to FlagOverride.forceTrue(),
        "super_insert_vk" to FlagOverride.forceTrue(),
        "super_insert_enable_dynamic_multi_view" to FlagOverride.forceTrue(),
        "super_insert_contacts" to FlagOverride.forceTrue(),
        "super_insert_clipboard_query_results" to FlagOverride.forceTrue(),
        "super_insert_expression_query_results" to FlagOverride.forceTrue(),
        "super_insert_local_image_results" to FlagOverride.forceTrue(),
        "super_insert_below_cursor" to FlagOverride.forceTrue(),
        "enable_si_shortcut_keys" to FlagOverride.forceTrue(),
        "stop_deferring_access_points_tasks" to FlagOverride.forceTrue(),
    )
}

val GboardEmojiPaletteV2 = patch(
    name = "Emoji Palette V2 & size slider",
    description = "Enables the redesigned emoji drawer layout with frequent/recent tabs and the emoji size slider.",
    use = false,
) {
    gboardFlagOverrides(
        "emoji_palette_v2" to FlagOverride.promote(),
        "enable_frequent_emoji_recent_tab" to FlagOverride.promote(),
        "enable_emoji_frequent_recent_switch_option" to FlagOverride.promote(),
        "emoji_scale_supported" to FlagOverride.promote(),
    )
}

val GboardQuickAndMagicEmoji = patch(
    name = "Quick, Magic & GenAI Emoji",
    description = "Enables the fast-access emoji bar, Magic Emoji (Emojify), and Emogen GenAI emoji maker.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_emogen" to FlagOverride.forceTrue(),
        "emogen_entry_point" to FlagOverride.forceTrue(),
        "emogen_feature_enabled" to FlagOverride.forceTrue(),
        "emogen_in_access_points" to FlagOverride.forceTrue(),
        "gboard_imagen_api_host" to FlagOverride.forceString("staging-gboard-imagen-pa.sandbox.googleapis.com"),
        "enable_fast_access_bar" to FlagOverride.promote(),
        "fast_access_bar_app_whitelist" to FlagOverride.forceString("*"),
        "enable_emojify" to FlagOverride.forceTrue(),
        "enable_emojify_settings_option" to FlagOverride.forceTrue(),
        "enable_emojify_language_tags" to FlagOverride.forceString("*"),
        "emojify_app_allowlist" to FlagOverride.forceString("*"),
        "enable_emojify_shortcut_when_followed_by_emoji" to FlagOverride.forceTrue(),
        "enable_emojify_when_talkback_on" to FlagOverride.forceTrue(),
        "enable_emojify_model" to FlagOverride.forceTrue(),
    )
    enableGboardPreferences(
        booleans = mapOf("enable_emojify" to true),
    )
}

val GboardCandidateEmojiVibrancy = patch(
    name = "Candidate strip emoji vibrancy",
    description = "Renders emoji glyphs in suggestion candidates at full opacity and places suggested emojis in the right slot.",
    use = false,
) {
    runCatching {
        val autoCenterClass = classLoader.loadClass("com.google.android.libraries.inputmethod.widgets.text.AutoCenterScaleTextView")
        XposedBridge.hookAllMethods(
            autoCenterClass,
            "onTextChanged",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val tv = param.thisObject as? TextView ?: return
                    GboardCandidateEmojiRuntime.adjustCandidatePaint(tv)
                }
            },
        )
    }
    runCatching {
        val holderClass = runCatching {
            classLoader.loadClass("com.google.android.apps.inputmethod.latin.keyboard.widget.LatinFixedCountCandidatesHolderView")
        }.getOrNull()
        if (holderClass != null) {
            for (m in holderClass.declaredMethods) {
                val pts = m.parameterTypes
                if (pts.isNotEmpty() && List::class.java.isAssignableFrom(pts[0])) {
                    XposedBridge.hookMethod(m, object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            val list = param.args[0] as? List<*> ?: return
                            val reordered = GboardCandidateEmojiRuntime.reorderCandidatesForStrip(param.thisObject, list)
                            if (reordered != null) {
                                param.args[0] = reordered
                            }
                        }
                    })
                }
            }
        }
    }
    Unit
}

val GboardSmartCompose = patch(
    name = "Smart Compose autocompletion",
    description = "Enables inline predictive text completion, ghost text, and client-side inline suggestions.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_smart_compose" to FlagOverride.promote(),
        "enable_inline_suggestions_on_all_fields" to FlagOverride.promote(),
        "enable_inline_completion" to FlagOverride.promote(),
        "enable_delight5_smart_compose" to FlagOverride.promote(),
        "smart_compose_status" to FlagOverride.forceLong(1L),
        "enable_inline_suggestions_on_client_side" to FlagOverride.promote(),
    )
}

val GboardSpellCheckerChips = patch(
    name = "Grammar & spell checker chips",
    description = "Enables on-device grammar checker and inline spell checker suggestion chips.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_grammar_checker" to FlagOverride.forceTrue(),
        "enable_spellchecker_chips_ui" to FlagOverride.forceTrue(),
        "enable_spellchecker_chips_ui_web_view" to FlagOverride.forceTrue(),
        "spellchecker_enable_chips_ui" to FlagOverride.forceTrue(),
        "spellchecker_enable_chips_ui_web_view" to FlagOverride.forceTrue(),
        "enable_spell_checker_extension" to FlagOverride.forceTrue(),
        "enable_spell_checker_highlight_on_web_input" to FlagOverride.forceTrue(),
        "enable_spell_checker_training_cache" to FlagOverride.forceTrue(),
    )
}

val GboardSmartAutoCorrection = patch(
    name = "Smart auto-correction & fast learning",
    description = "Enhances auto-correction accuracy, backspace auto-correct revert, and user history learning.",
    use = false,
) {
    gboardFlagOverrides(
        "auto_correct_with_replace_text" to FlagOverride.forceTrue(),
        "enable_revert_auto_correct_on_pk" to FlagOverride.forceTrue(),
        "intended_oov_min_count" to FlagOverride.forceLong(2L),
        "min_char_num_limit_for_single_word_predictions" to FlagOverride.forceLong(2L),
        "threshold_for_candidates_from_user_history" to FlagOverride.forceDouble(-5.0),
        "add_pending_oovs_on_reset_max_ms" to FlagOverride.forceLong(500L),
        "add_pending_oovs_on_create_max_ms" to FlagOverride.forceLong(500L),
        "enable_pk_spatial_model_features" to FlagOverride.forceTrue(),
        "enable_pk_auto_correction_trigger_predictor" to FlagOverride.forceBoolean(),
        "enable_post_correction_trigger_predictor" to FlagOverride.forceTrue(),
        "populate_preemptive_next_key_predictions" to FlagOverride.forceTrue(),
        "enable_space_transposition_post_correction" to FlagOverride.forceTrue(),
        "update_streaming_touch_data_set_is_gesture" to FlagOverride.forceTrue(),
        "enable_two_stage_decoder" to FlagOverride.forceTrue(),
        "fix_first_auto_correction_commit" to FlagOverride.forceTrue(),
        "learning_for_editor_without_auto_correction" to FlagOverride.forceTrue(),
        "enable_pc_user_history_ngram_count" to FlagOverride.forceTrue(),
        "populate_ngram_count_with_context" to FlagOverride.forceTrue(),
        "populate_ngram_timestamp_in_user_history" to FlagOverride.forceTrue(),
        "enable_multiword_predictions_from_user_history" to FlagOverride.forceTrue(),
        "enable_multiword_suggestions_from_user_history" to FlagOverride.forceTrue(),
        "enable_dynamic_lm_unigram_continuation_scoring" to FlagOverride.forceTrue(),
        "preserve_context_in_dynamic_lm_compute_history" to FlagOverride.forceTrue(),
        "enable_dynamic_lm_noise_filter" to FlagOverride.forceTrue(),
        "enable_oov_deduplication" to FlagOverride.forceTrue(),
    )
}

val GboardUndoControls = patch(
    name = "Undo action controls",
    description = "Enables proactive 1-tap Undo buttons in the suggestion strip after text replacements and autocorrection.",
    use = false,
) {
    gboardFlagOverrides(
        "undo_proactive_post_correction" to FlagOverride.forceTrue(),
        "undo_proactive_auto_correction_cooperative" to FlagOverride.forceTrue(),
        "undo_enable_chunk_fusion" to FlagOverride.forceTrue(),
        "nga_enable_undo_delete" to FlagOverride.forceTrue(),
        "undo_stop_deferred_range_notification" to FlagOverride.forceFalse(),
        "undo_stop_pk_handling" to FlagOverride.forceFalse(),
        "undo_promotion_banner_threshold" to FlagOverride.forceLong(1L),
        "undo_max_chunk" to FlagOverride.forceLong(100L),
        "undo_truncate_suffix_len" to FlagOverride.forceLong(64L),
        "undo_suppress_app_pattern" to FlagOverride.forceString(""),
    )
}

val GboardClipboardEnhancements = patch(
    name = "Extended clipboard & screenshot chips",
    description = "Extends clipboard item retention, removes character truncation, and enables screenshot suggestion chips.",
    use = false,
) {
    gboardFlagOverrides(
        "text_clip_item_char_limit" to FlagOverride.forceLong(100_000L),
        "enable_screenshot_in_clipboard" to FlagOverride.forceTrue(),
        "enable_clipboard_image_suggestion" to FlagOverride.forceTrue(),
        "enable_screenshot_notification_flow" to FlagOverride.forceTrue(),
        "enable_screenshot_chip" to FlagOverride.forceTrue(),
        "enable_clipboard_recent_screenshot" to FlagOverride.forceTrue(),
        "clipboard_screenshot_enabled_at_least_once" to FlagOverride.forceTrue(),
        "should_auto_enable_enable_screenshot_in_clipboard" to FlagOverride.forceTrue(),
        "enable_auto_paste_chips" to FlagOverride.forceTrue(),
        "pref_key_enable_clipboard_suggestion" to FlagOverride.forceTrue(),
        "enable_extended_clipboard_history" to FlagOverride.forceTrue(),
        "enable_system_clipboard_direct_paste_for_quick_paste" to FlagOverride.forceTrue(),
    )
    enableGboardScreenshotPreferences()
    GboardClipboardHistoryRuntime.install(classLoader)

    val oneYearMs = TimeUnit.DAYS.toMillis(365L)
    runCatching {
        val ttlMethod = XposedHelpers.findClassIfExists(
            "com.google.android.apps.inputmethod.libs.clipboard.ClipboardContentProvider",
            classLoader,
        )?.declaredMethods?.firstOrNull { m ->
            m.returnType == java.lang.Long.TYPE &&
                m.parameterTypes.size == 1 &&
                m.parameterTypes[0] == Context::class.java
        }
        if (ttlMethod != null) {
            XposedBridge.hookMethod(ttlMethod, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.result = oneYearMs
                }
            })
        }
    }
}

val GboardKeypressHaptics = patch(
    name = "Keypress vibration intensity control",
    description = "Unlocks hardware VibrationEffect haptic primitives and vibration strength slider.",
    use = false,
) {
    gboardFlagOverrides(
        "vibration_effect_min_sdk" to FlagOverride.forceLong(1L),
        "vibration_strength_supported" to FlagOverride.forceTrue(),
        "enable_vibration_strength_slider" to FlagOverride.forceTrue(),
        "enable_haptic_feedback_level" to FlagOverride.forceTrue(),
    )
}

val GboardSplitKeyboard = patch(
    name = "Split keyboard on all devices",
    description = "Enables split keyboard layout mode across phones, foldables, and tablets.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_split_keyboard_on_foldable" to FlagOverride.forceTrue(),
        "split_keyboard_support_all_devices" to FlagOverride.forceTrue(),
        "enable_split_keyboard_in_landscape" to FlagOverride.forceTrue(),
        "force_split_keyboard" to FlagOverride.forceTrue(),
    )
}

val GboardTranslateLimit = patch(
    name = "Remove Translate Limit",
    description = "Removes the 200-character limit for inline translation.",
    use = false,
) {
    runCatching {
        val translateCls = classLoader.loadClass("com.google.android.apps.inputmethod.libs.translate.TranslateKeyboard")
        val editCls = classLoader.loadClass("com.google.android.libraries.inputmethod.widgets.EditTextOnKeyboard")
        val softKbCls = classLoader.loadClass("com.google.android.libraries.inputmethod.widgets.SoftKeyboardView")
        val defCls = classLoader.loadClass("com.google.android.libraries.inputmethod.metadata.KeyboardViewDef")
        translateCls.declaredMethods.filter { m ->
            m.returnType == Void.TYPE &&
                m.parameterTypes.size == 2 &&
                m.parameterTypes[0] == softKbCls &&
                m.parameterTypes[1] == defCls
        }.forEach { method ->
            XposedBridge.hookMethod(method, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val kb = param.thisObject ?: return
                    val editField = translateCls.declaredFields.firstOrNull { it.type == editCls }
                        ?.apply { isAccessible = true } ?: return
                    val editText = editField.get(kb) as? EditText ?: return
                    val filtered = editText.filters?.filterNot { it is InputFilter.LengthFilter }?.toTypedArray()
                        ?: emptyArray()
                    editText.filters = filtered
                }
            })
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion: Gboard TranslateLimit hook skipped" } }
}

val GboardTerminalPasteAndSelectAll = patch(
    name = "Terminal paste & auto select-all",
    description = "Fixes paste shortcuts in raw terminal input fields (Termux) and auto-selects all text before copy/cut when nothing is selected.",
    use = false,
) {
    GboardEditingHook.install(classLoader)
}

val GboardSpacebarLogo = patch(
    name = "G Logo on Spacebar",
    description = "Renders the Google G logo icon on the spacebar with clean keycap centering.",
    use = false,
) {
    GboardSpacebarLogoHook.install(classLoader)
}

val GboardIncognitoMode = patch(
    name = "Manual Incognito mode toggle",
    description = "Adds a manual Incognito mode toggle button in Gboard's toolbar access points.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_incognito_mode_entry_point" to FlagOverride.forceTrue(),
        "allow_incognito_mode_switch" to FlagOverride.forceTrue(),
    )
}

val GboardForceIncognito = patch(
    name = "Force incognito mode",
    description = "Forces incognito keyboard mode and disables personalized learning.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_incognito_mode" to FlagOverride.forceTrue(),
        "incognito_mode" to FlagOverride.forceTrue(),
    )
    enableGboardPreferences(
        booleans = mapOf(
            "enable_personalized_learning" to false,
            "enable_sync_user_dictionary" to false,
        ),
    )
}

val GboardHideIncognitoIcon = patch(
    name = "Hide incognito icon",
    description = "Replaces the incognito mask icon in the toolbar with the standard access point icon while keeping incognito mode active.",
    use = false,
) {
    runCatching {
        val editorInfoClass = android.view.inputmethod.EditorInfo::class.java
        val targetClassNames = listOf(
            "com.google.android.apps.inputmethod.libs.framework.keyboard.widget.AccessPointsPanel",
            "com.google.android.apps.inputmethod.libs.framework.keyboard.widget.AccessPointsBar",
        )
        for (className in targetClassNames) {
            val cls = runCatching { classLoader.loadClass(className) }.getOrNull() ?: continue
            for (m in cls.declaredMethods) {
                val pts = m.parameterTypes
                if (pts.size == 3 && pts[0] == editorInfoClass && pts[1] == java.lang.Boolean.TYPE && pts[2] == java.lang.Boolean.TYPE) {
                    XposedBridge.hookMethod(m, object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            param.args[2] = false
                        }
                    })
                }
            }
        }
    }
    Unit
}

val GboardAccessibilityLayout = patch(
    name = "Accessibility layout",
    description = "Enables physical keyboard simulator and accessibility keyboard layout mode.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_pk_simulator" to FlagOverride.forceTrue(),
    )
}

val GboardDeveloperOptions = patch(
    name = "Developer options & internal flags",
    description = "Unlocks Gboard's internal developer options and experimental feature flag menus in settings.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_dev_options" to FlagOverride.forceTrue(),
        "show_debug_menu" to FlagOverride.forceTrue(),
        "enable_feature_flags_menu" to FlagOverride.forceTrue(),
    )
}

val GboardBackupRestore = patch(
    name = "Backup & Restore settings",
    description = "Enables Gboard personal dictionary, preferences, and custom theme backup and restore options.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_backup_restore" to FlagOverride.forceTrue(),
        "enable_gboard_backup" to FlagOverride.forceTrue(),
    )
}

val GboardDisablePhenotypeSync = patch(
    name = "Disable Phenotype sync",
    description = "Stops Google from changing Gboard feature flags remotely.",
    use = false,
) {
    for (receiverName in listOf(
        "com.google.android.libraries.phenotype.client.stable.PhenotypeUpdateBackgroundBroadcastReceiver",
        "com.google.android.libraries.phenotype.client.stable.AccountRemovedBroadcastReceiver",
    )) {
        runCatching {
            val cls = classLoader.loadClass(receiverName)
            XposedBridge.hookAllMethods(cls, "onReceive", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.result = null
                }
            })
        }
    }
}

val GboardSignatureBypass = patch(
    name = "Bypass signature check",
    description = "Neutralizes Gboard signature verification so modified or Xposed-hooked setups work cleanly.",
    use = false,
) {
    GboardSignatureBypassHook.install(classLoader)
}

val GboardPatches = arrayOf(
    GboardSettingsMenu,
    GboardRamblerVoiceTyping,
    GboardBluetoothMic,
    GboardWritingTools,
    GboardScanTextOcr,
    GboardSignToText,
    GboardRoundedKeycaps,
    GboardGoogleSansTypography,
    GboardAccessPointsRedesign,
    GboardDismissSuggestions,
    GboardCursorTrackpad,
    GboardQuickInsert,
    GboardEmojiPaletteV2,
    GboardQuickAndMagicEmoji,
    GboardCandidateEmojiVibrancy,
    GboardSmartCompose,
    GboardSpellCheckerChips,
    GboardSmartAutoCorrection,
    GboardUndoControls,
    GboardClipboardEnhancements,
    GboardKeypressHaptics,
    GboardSplitKeyboard,
    GboardTranslateLimit,
    GboardTerminalPasteAndSelectAll,
    GboardSpacebarLogo,
    GboardIncognitoMode,
    GboardForceIncognito,
    GboardHideIncognitoIcon,
    GboardAccessibilityLayout,
    GboardDeveloperOptions,
    GboardBackupRestore,
    GboardDisablePhenotypeSync,
    GboardSignatureBypass,
)
