package io.github.a092devs.nexfusion.morphe.music.layout.lyrics

import app.morphe.extension.music.patches.components.LyricsPanelFilter
import app.morphe.extension.music.patches.lyrics.LyricsButtonPatch
import app.morphe.extension.music.shared.CommandResolvers
import app.morphe.extension.music.patches.lyrics.session.LockScreenLyrics
import app.morphe.extension.music.patches.lyrics.session.MiniplayerLyrics
import app.morphe.extension.music.settings.preference.LyricsAiPromptPreference
import app.morphe.extension.music.settings.preference.LyricsAnimationPreference
import app.morphe.extension.music.settings.preference.LyricsBackgroundPreference
import app.morphe.extension.music.settings.preference.LyricsClearCachePreference
import app.morphe.extension.music.settings.preference.LyricsCoverStyleParamsPreference
import app.morphe.extension.music.settings.preference.LyricsEmbeddingFilterPreference
import app.morphe.extension.music.settings.preference.LyricsEncapsulationPreference
import app.morphe.extension.music.settings.preference.LyricsLineLimitsPreference
import app.morphe.extension.music.settings.preference.LyricsOrderedListPreference
import app.morphe.extension.music.settings.preference.LyricsTargetLanguagePreference
import app.morphe.extension.music.settings.preference.LyricsTextSizeColorPreference
import app.morphe.extension.music.settings.preference.LyricsTrackFormatPreference
import app.morphe.extension.music.settings.preference.LyricsTuningParamsPreference
import app.morphe.extension.music.settings.preference.LyricsWordCloudProperNounsPreference
import app.morphe.extension.music.settings.preference.LyricsWordCloudStopwordsPreference
import app.morphe.extension.shared.settings.preference.SeekBarPreference
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.anyInstruction
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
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
                    tag = LyricsTextSizeColorPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                ),
                SwitchPreference("morphe_music_lyrics_word_sync", summary = true),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_animation_style",
                    titleKey = "morphe_music_lyrics_animation_style_title",
                    summaryKey = "morphe_music_lyrics_animation_style_summary",
                    tag = LyricsAnimationPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                ),
                SwitchPreference("morphe_music_lyrics_gap_dots", summary = true),
                SwitchPreference("morphe_music_lyrics_focus_spotlight", summary = true),
                SwitchPreference("morphe_music_lyrics_blur_inactive", summary = true),
                SwitchPreference("morphe_music_lyrics_line_scale", summary = true),
                SwitchPreference("morphe_music_lyrics_split_background", summary = true),
                NonInteractivePreference(
                    key = "morphe_music_lyrics_tuning_params",
                    tag = LyricsTuningParamsPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
                )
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
                NonInteractivePreference(
                    key = "morphe_music_lyrics_panel_bg_mode",
                    titleKey = "morphe_music_lyrics_panel_bg_title",
                    summaryKey = "morphe_music_lyrics_panel_bg_summary",
                    tag = LyricsBackgroundPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_lyrics_enabled"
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
        val pauseFp = Fingerprint(
            returnType = "V",
            parameters = listOf("I"),
            strings = listOf("MedialibPlayer.pauseVideo()"),
        )
        pauseFp.hookMethod {
            before { app.morphe.extension.music.patches.lyrics.LyricsPatch.onPauseVideo() }
        }
    }.onFailure { PatcherLog.info(it) { "YTMusic: Lyrics onPauseVideo hook skipped" } }

    runCatching {
        val playFp = Fingerprint(
            returnType = "V",
            strings = listOf("playVideo", "MedialibPlayer.playVideo()"),
        )
        playFp.hookMethod {
            before { app.morphe.extension.music.patches.lyrics.LyricsPatch.onPlayVideo() }
        }
    }.onFailure { PatcherLog.info(it) { "YTMusic: Lyrics onPlayVideo hook skipped" } }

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

    runCatching {
        val removeOfflineTrackStr = "Couldn't delete single track through orchestration: %s"
        Fingerprint(
            returnType = "L",
            parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;"),
            filters = listOf(string(removeOfflineTrackStr)),
        ).hookMethod {
            before { param ->
                (param.args.getOrNull(0) as? String)?.let {
                    app.morphe.extension.music.patches.lyrics.DownloadLyricsSync.onVideoRemoved(it)
                }
            }
        }
        Fingerprint(
            returnType = "V",
            parameters = listOf("Ljava/lang/String;"),
            filters = listOf(string(removeOfflineTrackStr)),
        ).hookMethod {
            before { param ->
                (param.args.getOrNull(0) as? String)?.let {
                    app.morphe.extension.music.patches.lyrics.DownloadLyricsSync.onVideoRemoved(it)
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTMusic: Lyrics onVideoRemoved hook skipped" } }

    runCatching {
        val sideloadedMethod = SideloadedWatchNextResponseFingerprint.method
        val tabTypeClass = ::lyricsTabTypeField.field.type
        val tabDefaultInstance = tabTypeClass.declaredFields
            .first { java.lang.reflect.Modifier.isStatic(it.modifiers) && it.type == tabTypeClass }
            .apply { isAccessible = true }
            .get(null)
        val tabMessageClass = tabTypeClass.superclass!!

        val appendTabMethod = runCatching {
            ::lyricsAppendTabMethod.method.apply { isAccessible = true }
        }.getOrNull()

        val devLyricsCls = app.morphe.extension.music.patches.lyrics.ui.DeviceLyricsTab::class.java
        devLyricsCls.getDeclaredMethod("defaultTab").apply { isAccessible = true }.hookMethod {
            before { it.result = tabDefaultInstance }
        }
        devLyricsCls.getDeclaredMethod("parseTab", Any::class.java, ByteArray::class.java).apply { isAccessible = true }.hookMethod {
            before { param ->
                val bytes = param.args.getOrNull(1) as? ByteArray ?: return@before
                param.result = parseWithHostRegistry(classLoader, tabMessageClass, bytes)
            }
        }

        if (appendTabMethod != null) {
            val builderClass = appendTabMethod.declaringClass
            val inAppend = ThreadLocal.withInitial { false }
            appendTabMethod.hookMethod {
                after { param ->
                    if (inAppend.get() == true) return@after
                    val realBuilder = param.thisObject ?: return@after
                    if (!builderClass.isInstance(realBuilder)) return@after
                    val proxy = app.morphe.extension.music.patches.lyrics.ui.DeviceLyricsTab.TabsBuilderAccess { tab ->
                        inAppend.set(true)
                        try {
                            appendTabMethod.invoke(realBuilder, tab)
                        } finally {
                            inAppend.set(false)
                        }
                    }
                    app.morphe.extension.music.patches.lyrics.ui.DeviceLyricsTab.addTab(proxy)
                }
            }
        }

        val tabbedViewField = ::lyricsTabbedViewField.field.apply { isAccessible = true }
        val removeTabMethod = TabControllerRemoveTabFingerprint.method.apply { isAccessible = true }
        val tabModelRendererField = ::lyricsTabModelRendererField.field.apply { isAccessible = true }
        val tabProxyToReal = java.util.Collections.synchronizedMap(java.util.WeakHashMap<Any, Any>())

        TabControllerAddTabFingerprint.hookMethod {
            before { param ->
                val controller = param.thisObject ?: return@before
                val tabbedView = tabbedViewField.get(controller) as? android.view.ViewGroup ?: return@before
                val realTab = param.args.getOrNull(0) ?: return@before
                val page = param.args.getOrNull(2) as? android.view.View
                val controllerProxy = app.morphe.extension.music.patches.lyrics.ui.DeviceLyricsTab.TabControllerAccess { tabProxy ->
                    val targetTab = tabProxyToReal[tabProxy] ?: tabProxy
                    removeTabMethod.invoke(controller, targetTab)
                }
                val tabProxy = app.morphe.extension.music.patches.lyrics.ui.DeviceLyricsTab.TabModelAccess {
                    val renderer = tabModelRendererField.get(realTab) ?: return@TabModelAccess null
                    renderer.javaClass.getMethod("toByteArray").invoke(renderer) as? ByteArray
                }
                tabProxyToReal[tabProxy] = realTab
                val updatedPage = app.morphe.extension.music.patches.lyrics.ui.DeviceLyricsTab.onAddTab(
                    tabbedView,
                    controllerProxy,
                    tabProxy,
                    page,
                )
                if (updatedPage !== page) {
                    param.args[2] = updatedPage
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTMusic: DeviceLyricsTab hook skipped" } }
}

private val lyricsTabTypeField = io.github.a092devs.nexfusion.morphe.findFieldDirect {
    SideloadedWatchNextResponseFingerprint.instructionMatches.last().instruction.fieldRef!!
}

private val lyricsAppendTabMethod = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    val tabTypeName = SideloadedWatchNextResponseFingerprint.instructionMatches.last().instruction.fieldRef!!.className
    SideloadedWatchNextResponseFingerprint.instructionMatches
        .first {
            val m = it.instruction.methodRef
            it.instruction.opcode.toString().startsWith("INVOKE") &&
                m?.returnTypeName == "void" &&
                m.paramTypeNames.singleOrNull() == tabTypeName
        }
        .instruction.methodRef!!
}

private val lyricsTabbedViewField = io.github.a092devs.nexfusion.morphe.findFieldDirect {
    TabControllerAddTabFingerprint.instructionMatches[1].instruction.fieldRef!!
}

private val lyricsTabModelRendererField = io.github.a092devs.nexfusion.morphe.findFieldDirect {
    TabModelConstructorFingerprint.instructionMatches.first().instruction.fieldRef!!
}

private object SideloadedWatchNextResponseFingerprint : Fingerprint(
    returnType = "Lcom/google/common/util/concurrent/ListenableFuture;",
    strings = listOf("Playlist panel has no current sideloaded track."),
    filters = listOf(
        opcode(Opcode.MOVE_RESULT_OBJECT),
        opcode(Opcode.CHECK_CAST, location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            type = "Ljava/lang/Object;",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(3),
        ),
        literal(58174010L, location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT, type = "I", location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
    ),
)

private object TabControllerAddTabFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("L", "Landroid/view/View;", "Landroid/view/View;", "L", "I"),
    filters = listOf(
        methodCall(definingClass = "Ljava/util/Map;", name = "put"),
        fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Lcom/google/android/libraries/youtube/rendering/ui/tabs/DefaultTabsBar;"),
    ),
)

private object TabControllerRemoveTabFingerprint : Fingerprint(
    classFingerprint = TabControllerAddTabFingerprint,
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        methodCall(
            definingClass = "Lcom/google/android/libraries/youtube/rendering/ui/tabs/DefaultTabsBar;",
            parameters = listOf("Ljava/lang/Runnable;"),
            returnType = "V",
        ),
        methodCall(definingClass = "Ljava/util/Map;", name = "remove"),
    ),
)

private object TabModelConstructorFingerprint : Fingerprint(
    name = "<init>",
    filters = listOf(
        fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this"),
    ),
)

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
