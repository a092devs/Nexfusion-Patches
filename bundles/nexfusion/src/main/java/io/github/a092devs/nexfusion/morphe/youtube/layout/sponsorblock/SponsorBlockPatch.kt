package io.github.a092devs.nexfusion.morphe.youtube.layout.sponsorblock

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.shared.sponsorblock.objects.SegmentCategoryPreference
import app.morphe.extension.shared.sponsorblock.ui.SponsorBlockAboutPreference
import app.morphe.extension.youtube.settings.preference.ChannelWhitelistPreference
import app.morphe.extension.youtube.patches.ChaptersHookPatch
import app.morphe.extension.youtube.sponsorblock.SponsorBlockChapters
import app.morphe.extension.youtube.sponsorblock.SponsorBlockUtils
import app.morphe.extension.youtube.sponsorblock.YouTubeSponsorBlockConfig
import app.morphe.extension.youtube.sponsorblock.preferences.SponsorBlockApiUrlPreference
import app.morphe.extension.youtube.sponsorblock.preferences.SponsorBlockGuidelinesPreference
import app.morphe.extension.youtube.sponsorblock.preferences.SponsorBlockImportExportPreference
import app.morphe.extension.youtube.sponsorblock.preferences.SponsorBlockPlayerButtonSwitchPreference
import app.morphe.extension.youtube.sponsorblock.preferences.SponsorBlockPrivateUserIdPreference
import app.morphe.extension.youtube.sponsorblock.preferences.SponsorBlockSegmentStepPreference
import app.morphe.extension.youtube.sponsorblock.ui.SponsorBlockButton
import app.morphe.extension.youtube.sponsorblock.ui.SponsorBlockStatsPreferenceCategory
import app.morphe.extension.youtube.sponsorblock.ui.SponsorBlockViewController
import io.github.a092devs.nexfusion.addModuleAssets
import io.github.a092devs.nexfusion.patches.R
import io.github.a092devs.nexfusion.morphe.youtube.shared.seekbarOnDrawFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.BasePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.screenInfoPreferenceCategory
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.buttons.playerOverlayButtonsHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols.LegacyPlayerControls
import io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols.addPlayerTopButton
import io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols.disableNewPlayerControlsFeatureFlag
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_36_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.SeekFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.morphe.youtube.video.information.onCreateHook
import io.github.a092devs.nexfusion.morphe.youtube.video.information.videoTimeHooks
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.VideoId
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.videoIdHooks
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

private const val SB_PREFERENCES_PACKAGE = "app.morphe.extension.youtube.sponsorblock.preferences"
public fun categoryPreference(settingKey: String): BasePreference =
    object : BasePreference(settingKey, null, null, null, null, null, SegmentCategoryPreference::class.java) {}

val SponsorBlock = patch(
    name = "SponsorBlock",
    description = "Adds options to enable and configure SponsorBlock, which can skip undesired video segments such as sponsored content.",
    use = false,
) {
    dependsOn(
        VideoInformationPatch,
        VideoId,
        PlayerTypeHook,
        LegacyPlayerControls,
        VersionCheck
    )

    PreferenceScreen.SPONSORBLOCK.addPreferences(
        // SB setting is old code with lots of custom preferences and updating behavior.
        // Added as a preference group and not a fragment so the preferences are searchable.
        SwitchPreference("morphe_sb_enabled", summary = true),
        PreferenceCategory(
            key = "morphe_sb_appearance_category",
            titleKey = "morphe_appearance_title",
            sorting = PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = setOf(
                ListPreference("morphe_sb_chapters"),
                SwitchPreference(
                    key = "morphe_sb_player_button",
                    summary = true,
                    tag = SponsorBlockPlayerButtonSwitchPreference::class.java
                ),
                SwitchPreference("morphe_sb_compact_skip_button", summary = true),
                SwitchPreference("morphe_sb_auto_hide_skip_button", summary = true),
                ListPreference(key = "morphe_sb_auto_hide_skip_button_duration"),
                SwitchPreference("morphe_sb_toast_on_skip", titleKey = "morphe_toast_on_skip_title", summary = true),
                ListPreference(key = "morphe_sb_toast_on_skip_duration"),
                SwitchPreference("morphe_sb_video_length_without_segments", summary = true),
                SwitchPreference("morphe_sb_square_layout", summary = true)
            )
        ),
        PreferenceCategory(
            key = "morphe_sb_diff_segments",
            sorting = PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = setOf(
                categoryPreference("morphe_sb_sponsor_color"),
                categoryPreference("morphe_sb_selfpromo_color"),
                categoryPreference("morphe_sb_interaction_color"),
                categoryPreference("morphe_sb_highlight_color"),
                categoryPreference("morphe_sb_intro_color"),
                categoryPreference("morphe_sb_outro_color"),
                categoryPreference("morphe_sb_preview_color"),
                categoryPreference("morphe_sb_hook_color"),
                categoryPreference("morphe_sb_filler_color"),
                categoryPreference("morphe_sb_music_offtopic_color")
            )
        ),
        PreferenceCategory(
            key = "morphe_sb_create_segment_category",
            sorting = PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = setOf(
                TextPreference(
                    key = "morphe_sb_create_new_segment_step",
                    titleKey = "morphe_time_adjustment_step_title",
                    tag = SponsorBlockSegmentStepPreference::class.java,
                    inputType = InputType.NUMBER
                ),
                NonInteractivePreference(
                    key = "morphe_sb_guidelines",
                    tag = SponsorBlockGuidelinesPreference::class.java,
                    selectable = true
                )
            )
        ),
        PreferenceCategory(
            key = "morphe_sb_general",
            titleKey = "morphe_general_title",
            sorting = PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_sb_toast_on_connection_error", titleKey = "morphe_toast_on_connection_error_title", summary = true),
                SwitchPreference("morphe_sb_track_skip_count", summary = true),
                TextPreference(
                    key = "morphe_sb_min_segment_duration",
                    inputType = InputType.NUMBER_DECIMAL
                ),
                TextPreference(
                    key = "morphe_sb_private_user_id_Do_Not_Share",
                    titleKey = "morphe_private_user_id_title",
                    tag = SponsorBlockPrivateUserIdPreference::class.java,
                ),
                NonInteractivePreference(
                    key = "morphe_sb_api_url",
                    tag = SponsorBlockApiUrlPreference::class.java,
                    selectable = true
                ),
                NonInteractivePreference(
                    key = "morphe_sb_channel_whitelist",
                    tag = ChannelWhitelistPreference::class.java,
                    selectable = true
                ),
                SwitchPreference("morphe_sb_toast_on_whitelisted_channel", summary = true),
                SwitchPreference("morphe_sb_offline_segments", summary = true),
                TextPreference(
                    key = null,
                    titleKey = "morphe_sb_settings_ie_title",
                    summaryKey = "morphe_sb_settings_ie_summary",
                    tag = SponsorBlockImportExportPreference::class.java,
                )
            )
        ),
        PreferenceCategory(
            key = "morphe_sb_stats",
            sorting = PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = emptySet(), // Preferences are added by custom class at runtime.
            tag = SponsorBlockStatsPreferenceCategory::class.java
        ),
        screenInfoPreferenceCategory(
            key = "morphe_sb_about",
            preferences = setOf(
                NonInteractivePreference(
                    key = "morphe_sb_about_api",
                    titleKey = null,
                    tag = SponsorBlockAboutPreference::class.java,
                    selectable = true,
                )
            )
        )
    )

    addPlayerTopButton(SponsorBlockButton::initializeTopButton)

    // Hook the video time methods.
    videoTimeHooks.add { YouTubeSponsorBlockConfig.setVideoTime(it) }
    videoIdHooks.add { YouTubeSponsorBlockConfig.setCurrentVideoId(it) }
    runCatching {
        SeekFingerprint.hookMethod {
            before { param ->
                SponsorBlockUtils.onVideoSeek(param.args[0] as Long)
            }
        }
    }

    runCatching {
        io.github.a092devs.nexfusion.morphe.youtube.interaction.downloads.OfflineVideoEndpointFingerprint.hookMethod {
            before { param ->
                val videoId = param.args.getOrNull(2) as? String
                val action = param.args.getOrNull(3) as? Enum<*>
                YouTubeSponsorBlockConfig.offlineVideoAction(videoId, action)
            }
        }
    }

    // Seekbar drawing
    runCatching {
        var rectSetOnce = false
        val seekbarVisible = ThreadLocal.withInitial { true }
        ::seekbarOnDrawFingerprint.hookMethod {
            val sponsorBarRectField = ::SponsorBarRect.field
            before { param ->
                // Get left and right of seekbar rectangle.
                rectSetOnce = false
                val view = param.thisObject as? View
                if (view != null) SponsorBlockViewController.setSeekbar(view)
                seekbarVisible.set(view == null || (view.isShown && view.alpha > 0.01f))
                YouTubeSponsorBlockConfig.setSeekbarRectangle(sponsorBarRectField.get(param.thisObject) as Rect)
            }
            after {
                seekbarVisible.set(true)
            }
        }
        val drawCircle =
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R)
                "Landroid/view/DisplayListCanvas;->drawCircle(FFFLandroid/graphics/Paint;)V"
            else
                "Landroid/graphics/RecordingCanvas;->drawCircle(FFFLandroid/graphics/Paint;)V"
        ::seekbarOnDrawFingerprint.hookMethod(
            scopedHook(
                // Set the thickness of the segment.
                DexMethod("Landroid/graphics/Rect;->set(IIII)V").toMethod() to {
                    after { param ->
                        // Only the first call to Rect.set from onDraw sets the segment thickness.
                        if (rectSetOnce) return@after
                        YouTubeSponsorBlockConfig.setSeekbarThickness((param.thisObject as Rect).height())
                        rectSetOnce = true
                    }
                },
                // Find the drawCircle call and draw the segment before it.
                DexMethod(drawCircle).toMethod() to {
                    before { param ->
                        if (!seekbarVisible.get()) return@before
                        val radius = (param.args[2] as? Float) ?: 0f
                        val paint = param.args[3] as? Paint
                        if (radius <= 0f || (paint != null && paint.alpha <= 0)) return@before
                        YouTubeSponsorBlockConfig.drawSegmentTimeBars(
                            param.thisObject as Canvas, param.args[1] as Float
                        )
                    }
                },
            )
        )
    }

    // Change visibility of the buttons.
    // Initialized via addPlayerTopButton above.

    // Append the new time to the player layout.
    runCatching {
        AppendTimeFingerprint.hookMethod {
            before {
                it.args[2] = YouTubeSponsorBlockConfig.appendTimeWithoutSegments(it.args[2].toString())
            }
        }
    }

    // Initialize the player controller.
    onCreateHook.add { YouTubeSponsorBlockConfig.initialize(it) }

    // Initialize the SponsorBlock view.
    runCatching {
        val controls_overlay_layout =
            ResourceUtils.getLayoutIdentifier("size_adjustable_youtube_controls_overlay")
        ::controlsOverlayFingerprint.hookMethod(scopedHook(DexMethod("Landroid/view/LayoutInflater;->inflate(ILandroid/view/ViewGroup;)Landroid/view/View;").toMember()) {
            val insetOverlayViewLayout = inset_overlay_view_layout
            after { param ->
                if (param.args[0] != controls_overlay_layout) return@after
                val layout = param.result as ViewGroup
                val overlay_view = layout.findViewById<ViewGroup>(insetOverlayViewLayout)
                runCatching {
                    overlay_view.context?.addModuleAssets()
                    app.morphe.extension.shared.Utils.getContext()?.addModuleAssets()
                    app.morphe.extension.shared.Utils.getActivity()?.addModuleAssets()
                }
                SponsorBlockViewController.initialize(overlay_view)
            }
        })
    }

    runCatching {
        AdProgressTextViewVisibilityFingerprint.hookMethod {
            val adProgressTextField = ::AdProgressTextField.field
            after {
                val textView = adProgressTextField.get(it.thisObject) as TextView
                YouTubeSponsorBlockConfig.setAdProgressTextVisibility(textView.visibility)
            }
        }
    }

    // FIXME: Skip buttons do not show in new player controls layout.
    //        Skip buttons may need to be added at runtime like other overlay buttons.
    if (is_21_36_or_greater) {
        disableNewPlayerControlsFeatureFlag()
    }

    // SponsorBlock chapters in seekbar.
    runCatching {
        SetTimelineMarkersFingerprint.hookMethod {
            before { param ->
                val key = param.args.getOrNull(0) as? String
                val type = param.args.getOrNull(1) as? Enum<*>
                val markers = param.args.getOrNull(2)
                param.args[2] = SponsorBlockChapters.setTimelineMarkers(key, type, markers)
            }
        }

        ClearTimelineMarkersFingerprint.hookMethod {
            before { SponsorBlockChapters.timelineMarkersCleared() }
        }

        val markerCtor = ::timelineMarkerConstructorMethod.constructor.apply { isAccessible = true }
        val markerListCtor = ::timelineMarkerListConstructorMethod.constructor.apply { isAccessible = true }
        val markerListField = ::timelineMarkerListField.field.apply { isAccessible = true }
        val titleField = ::timelineMarkerTitleField.field.apply { isAccessible = true }
        val startField = ::timelineMarkerStartMillisField.field.apply { isAccessible = true }
        val endField = ::timelineMarkerEndMillisField.field.apply { isAccessible = true }
        val chapterEnum = ::chapterMarkerEnumField.field.apply { isAccessible = true }.get(null)
        val setMarkersMethod = SetTimelineMarkersFingerprint.method.apply { isAccessible = true }
        val setVisibleMethod = SetTimelineMarkersVisibleFingerprint.method.apply { isAccessible = true }

        fun wrapMarker(marker: Any): ChaptersHookPatch.TimelineMarker {
            return java.lang.reflect.Proxy.newProxyInstance(
                ChaptersHookPatch.TimelineMarker::class.java.classLoader,
                arrayOf(ChaptersHookPatch.TimelineMarker::class.java),
            ) { _, method, _ ->
                when (method.name) {
                    "patch_getStartMillis" -> startField.getLong(marker)
                    "patch_getEndMillis" -> endField.getLong(marker)
                    "patch_getTitle" -> titleField.get(marker) as? CharSequence
                    else -> null
                }
            } as ChaptersHookPatch.TimelineMarker
        }

        TimelineMarkerStoreConstructorFingerprint.hookMethod {
            after { param ->
                val store = param.thisObject ?: return@after
                val storeProxy = java.lang.reflect.Proxy.newProxyInstance(
                    SponsorBlockChapters.TimelineMarkerStore::class.java.classLoader,
                    arrayOf(SponsorBlockChapters.TimelineMarkerStore::class.java),
                ) { _, method, args ->
                    when (method.name) {
                        "patch_createChapterMarker" -> markerCtor.newInstance(
                            args[0] as Long,
                            args[1] as Long,
                            args[2] as Int,
                            args[3] as? CharSequence,
                            null,
                        )
                        "patch_createMarkerList" -> markerListCtor.newInstance(args[0] as List<*>)
                        "patch_getMarkers" -> {
                            val list = markerListField.get(args[0]) as? List<*> ?: emptyList<Any>()
                            list.filterNotNull().map(::wrapMarker)
                        }
                        "patch_setChapterMarkers" -> {
                            setMarkersMethod.invoke(store, args[0], chapterEnum, args[1])
                            null
                        }
                        "patch_setMarkersVisible" -> {
                            setVisibleMethod.invoke(store, args[0], args[1])
                            null
                        }
                        else -> null
                    }
                }
                SponsorBlockChapters.setTimelineMarkerStore(storeProxy)
            }
        }
    }

    runCatching {
        ::chapterListConstructorMethod.hookMethod {
            after { param ->
                val listObj = param.thisObject ?: return@after
                val thumbnails = param.args.getOrNull(1) as? List<*> ?: return@after
                SponsorBlockChapters.setChapterThumbnails(listObj, thumbnails)
            }
        }
    }

    runCatching {
        val chapterTitleId = ResourceUtils.getIdIdentifier("time_bar_chapter_title")
        if (chapterTitleId != 0) {
            ChapterTitleControllerFingerprint.hookMethod {
                after { param ->
                    val root = param.args.getOrNull(0) as? View ?: return@after
                    root.findViewById<View>(chapterTitleId)?.let(SponsorBlockChapters::setChapterTitleViews)
                }
            }
        }
    }

    runCatching {
        ::chapterTitleUpdateMethod.hookMethod(
            scopedHook(DexMethod("Lj$/util/Optional;->empty()Lj$/util/Optional;").toMember()) {
                after { param ->
                    val markerList = outerParam.args.getOrNull(0)
                    if (SponsorBlockChapters.showChapterTitleAsButton(markerList)) {
                        // Chapter title button behavior is handled by SponsorBlockChapters when non-empty.
                        param.result = param.result
                    }
                }
            }
        )
    }
}