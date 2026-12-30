package io.github.a092devs.nexfusion.morphe.music.misc.settings

import android.app.Activity
import android.os.Bundle
import app.morphe.extension.music.settings.MusicActivityHook
import app.morphe.extension.music.settings.preference.AppLanguagePreference
import app.morphe.extension.shared.Logger
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.shared.Utils
import app.morphe.extension.shared.settings.preference.ClearNewSettingsIndicatorPreference
import app.morphe.extension.shared.settings.preference.ImportExportPreference
import app.morphe.extension.shared.settings.preference.SeekBarPreference
import app.morphe.extension.shared.settings.preference.SettingsNamePreference
import app.morphe.extension.shared.settings.preference.SortedListPreference
import app.morphe.extension.shared.settings.preference.about.MorpheAboutPreference
import io.github.a092devs.nexfusion.addModuleAssets
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.patches.R
import io.github.a092devs.nexfusion.morphe.music.shared.MusicActivityOnCreateFingerprint
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.BasePreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.noTitleUnsortedPreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.settings.preferences
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceFragmentCompat_addPreferencesFromResource
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceFragmentCompat_getPreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceGroup_findPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.Preference_setTitle
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.applyCustomSettingsName
import io.github.a092devs.nexfusion.patch

val SettingsHook = patch(
    description = "Adds settings for Morphe to YouTube Music.",
) {
    val addPreferencesFromResource = ::PreferenceFragmentCompat_addPreferencesFromResource.method
    val getPreferenceScreenMethod = runCatching { ::PreferenceFragmentCompat_getPreferenceScreen.method }.getOrNull()
    val findPreferenceMethod = runCatching { ::PreferenceGroup_findPreference.method }.getOrNull()
    val setTitleMethod = runCatching { ::Preference_setTitle.method }.getOrNull()

    ::PreferenceFragmentCompat_setPreferencesFromResource.hookMethod {
        before { param ->
            val context = Utils.getContext()
            val preferencesName = context.resources.getResourceName(param.args[0] as Int)
            Logger.printDebug { "setPreferencesFromResource $preferencesName" }
            if (!preferencesName.endsWith("settings_headers")) return@before
            addPreferencesFromResource.invoke(param.thisObject, R.xml.yt_morphe_settings_music)
            if (getPreferenceScreenMethod != null && findPreferenceMethod != null && setTitleMethod != null) {
                applyCustomSettingsName(
                    param.thisObject,
                    getPreferenceScreenMethod,
                    findPreferenceMethod,
                    setTitleMethod,
                )
            }
            addPreferencesFromResource.invoke(param.thisObject, param.args[0])
            param.result = Unit
        }
    }

    // Add an "About" preference to the top.
    preferences += NonInteractivePreference(
        key = "morphe_settings_music_screen_00_about",
        titleKey = "morphe_about_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_morphe",
        iconBold = "@drawable/morphe_settings_screen_morphe_bold",
        layout = "@layout/morphe_preference_with_icon",
        tag = MorpheAboutPreference::class.java,
        selectable = true
    )

    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_settings_search_bar", summary = true),
        SwitchPreference("morphe_settings_search_history"),
        SwitchPreference("morphe_show_menu_icons"),
        ListPreference(
            key = "morphe_settings_name",
            tag = SettingsNamePreference::class.java,
        ),
        SwitchPreference("morphe_music_hide_filter_bar"),
        SwitchPreference("morphe_open_system_share_sheet", summary = true),
    )

    PreferenceScreen.PLAYER.addPreferences(
        ListPreference(
            key = "morphe_video_quality_default_wifi",
            entriesKey = "morphe_video_quality_default_entries",
            entryValuesKey = "morphe_video_quality_default_entry_values"
        ),
        ListPreference(
            key = "morphe_video_quality_default_mobile",
            entriesKey = "morphe_video_quality_default_entries",
            entryValuesKey = "morphe_video_quality_default_entry_values"
        ),
        SwitchPreference("morphe_remember_video_quality_last_selected", summary = true),
        SwitchPreference("morphe_remember_video_quality_last_selected_toast", summary = true),
        SwitchPreference("morphe_music_disable_audio_ducking", summary = true),
        SwitchPreference("morphe_music_exclusive_audio_playback"),
        SwitchPreference("morphe_music_background_playback"),
        SwitchPreference("morphe_force_original_audio"),
        SwitchPreference("morphe_disable_drc_audio", titleKey = "morphe_disable_drc_audio_stream_title"),
        SwitchPreference("morphe_music_auto_song_version", summary = true),
        SwitchPreference("morphe_music_enable_audio_video_switch", summary = true),
        ListPreference(
            key = "morphe_music_audio_video_search",
            titleKey = "morphe_music_background_audio_video_search_title",
            tag = app.morphe.extension.shared.settings.preference.ExplainedListPreference::class.java
        ),
    )

    PreferenceScreen.FEED.addPreferences(
        SwitchPreference("morphe_music_hide_explore_shelf"),
        SwitchPreference("morphe_music_hide_grid_shelves"),
        SwitchPreference("morphe_music_hide_horizontal_shelves", titleKey = "morphe_hide_horizontal_shelves_title"),
        SwitchPreference("morphe_music_hide_list_shelves"),
        SwitchPreference("morphe_music_hide_new_from_shelf"),
        SwitchPreference("morphe_music_hide_playlist_shelves"),
        SwitchPreference("morphe_music_hide_speed_dial_shelf"),
        SwitchPreference("morphe_music_hide_you_may_also_like_section"),
        SwitchPreference("morphe_music_hide_your_downloads_shelf"),
    )

    PreferenceScreen.MISC.addPreferences(
        noTitleUnsortedPreferenceCategory(
            NonInteractivePreference(
                key = "morphe_settings_new_indicator_days",
                tag = SeekBarPreference::class.java,
                selectable = true,
            ),
            NonInteractivePreference(
                key = "morphe_settings_new_indicator_clear",
                tag = ClearNewSettingsIndicatorPreference::class.java,
                selectable = true,
            ),
        ),
        TextPreference(
            key = null,
            titleKey = "morphe_pref_import_export_title",
            summaryKey = "morphe_pref_import_export_summary",
            inputType = InputType.TEXT_MULTI_LINE,
            tag = ImportExportPreference::class.java,
        ),
        ListPreference(
            key = "morphe_language",
            tag = SortedListPreference::class.java,
        ),
        ListPreference("morphe_patches_update_notice"),
        NonInteractivePreference(
            key = "morphe_music_app_language",
            summaryKey = null,
            tag = AppLanguagePreference::class.java,
            selectable = true,
        ),
    )

    var preferenceScreenClosed = false

    runCatching {
        val superOnCreateMethod =
            Activity::class.java.getDeclaredMethod("onCreate", Bundle::class.java)

        val superOnCreate = xposed.getInvoker(superOnCreateMethod)

        ::googleApiActivityFingerprint.hookMethod {
            before { param ->
                val activity = param.thisObject as Activity
                activity.addModuleAssets()
                if (!preferenceScreenClosed) {
                    preferenceScreenClosed = true
                    PreferenceScreen.close()
                }
                MusicActivityHook.initialize(activity)
                activity.theme.applyStyle(R.style.ListDividerNull, true)
                superOnCreate.invokeSpecial(param.thisObject, *param.args)
                param.result = Unit
            }
        }
    }

    runCatching {
        // Remove other methods as they will break as the onCreate method is modified above.
        ::googleApiActivityNOTonCreate.dexMethodList.forEach {
            if (it.returnTypeName == "void") it.hookMethod(XC_MethodReplacement.DO_NOTHING)
        }
    }

    runCatching {
        MusicActivityOnCreateFingerprint.hookMethod {
            before {
                MusicActivityHook.onMainActivityCreate()
            }
        }
    }

    try {
        io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride(45685201L, MusicActivityHook::useBoldIcons)
    } catch (_: Throwable) {}

    val cl = bundle.classLoader
    val musicExtensionPatches = listOf(
        "app.morphe.extension.music.patches.AppleMusicArtworkPatch",
        "app.morphe.extension.music.patches.AppleMusicPlayerPatch",
        "app.morphe.extension.music.patches.AutoSongVersionPatch",
        "app.morphe.extension.music.patches.CastFixesPatch",
        "app.morphe.extension.music.patches.ChangeHeaderPatch",
        "app.morphe.extension.music.patches.ChangeMiniplayerColorPatch",
        "app.morphe.extension.music.patches.ChangeStartPagePatch",
        "app.morphe.extension.music.patches.CrossfadePatch",
        "app.morphe.extension.music.patches.DeviceFilesSearchPatch",
        "app.morphe.extension.music.patches.DisableAudioDuckingPatch",
        "app.morphe.extension.music.patches.DisableAutoCaptionsPatch",
        "app.morphe.extension.music.patches.DisableDislikeRedirectionPatch",
        "app.morphe.extension.music.patches.DisableSwipeToChangeTrackPatch",
        "app.morphe.extension.music.patches.DownloadsPatch",
        "app.morphe.extension.music.patches.EnableAudioVideoSwitchPatch",
        "app.morphe.extension.music.patches.EnableForcedMiniplayerPatch",
        "app.morphe.extension.music.patches.EnableSwipeToDismissMiniplayerPatch",
        "app.morphe.extension.music.patches.ForceOriginalAudioPatch",
        "app.morphe.extension.music.patches.HideAdsPatch",
        "app.morphe.extension.music.patches.HideFlyoutMenuComponentsPatch",
        "app.morphe.extension.music.patches.LoopVideoPatch",
        "app.morphe.extension.music.patches.MiniplayerPreviousNextButtonsPatch",
        "app.morphe.extension.music.patches.MusicMediaNotificationControlsPatch",
        "app.morphe.extension.music.patches.NavigationBarPatch",
        "app.morphe.extension.music.patches.OpenSystemShareSheetPatch",
        "app.morphe.extension.music.patches.PauseWhenMutedPatch",
        "app.morphe.extension.music.patches.PlaybackSpeedPatch",
        "app.morphe.extension.music.patches.PlaylistTagsPatch",
        "app.morphe.extension.music.patches.PlaylistTrackTapPatch",
        "app.morphe.extension.music.patches.QueueLikeFilterPatch",
        "app.morphe.extension.music.patches.RememberRepeatStatePatch",
        "app.morphe.extension.music.patches.RememberShuffleStatePatch",
        "app.morphe.extension.music.patches.RememberVideoQualityPatch",
        "app.morphe.extension.music.patches.ReturnYouTubeDislikePatch",
        "app.morphe.extension.music.patches.SettingsMenuFilterPatch",
        "app.morphe.extension.music.patches.SonosCastPatch",
        "app.morphe.extension.music.patches.SoundFxDialog",
        "app.morphe.extension.music.patches.SoundFxEngine",
        "app.morphe.extension.music.patches.SoundProofPatch",
        "app.morphe.extension.music.patches.StartupAnimationPatch",
        "app.morphe.extension.music.patches.ThemePatch",
        "app.morphe.extension.music.patches.VideoEffectMenuPatch",
        "app.morphe.extension.music.patches.lyrics.LyricsPatch",
        "app.morphe.extension.music.patches.scrobble.ScrobblePatch",
        "app.morphe.extension.music.patches.spoof.SpoofVideoStreamsPatch",
    )
    for (className in musicExtensionPatches) {
        runCatching {
            val cls = Class.forName(className, false, cl)
            val isPatchIncludedMethod = cls.getDeclaredMethod("isPatchIncluded")
            io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
                isPatchIncludedMethod,
                XC_MethodReplacement.returnConstant(true)
            )
        }
    }
    runCatching {
        val groupCategoryCls = Class.forName(
            "app.morphe.extension.shared.settings.preference.SettingsGroupCategory",
            false,
            cl,
        )
        val hideTitleMethod = groupCategoryCls.getDeclaredMethod("hideTitleWithoutIcons")
        io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
            hideTitleMethod,
            XC_MethodReplacement.returnConstant(true),
        )
    }
}

object PreferenceScreen : BasePreferenceScreen() {
    val ADS = Screen(
        key = "morphe_settings_music_screen_01_ads",
        titleKey = "morphe_ads_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_ads",
        iconBold = "@drawable/morphe_settings_screen_ads_bold",
        layout = "@layout/morphe_preference_with_icon"
    )
    val FEED = Screen(
        key = "morphe_settings_music_screen_02_feed",
        titleKey = "morphe_feed_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_feed",
        iconBold = "@drawable/morphe_settings_screen_feed_bold",
        layout = "@layout/morphe_preference_with_icon"
    )
    val GENERAL = Screen(
        key = "morphe_settings_music_screen_03_general",
        titleKey = "morphe_general_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_general",
        iconBold = "@drawable/morphe_settings_screen_general_bold",
        layout = "@layout/morphe_preference_with_icon"
    )
    val PLAYER = Screen(
        key = "morphe_settings_music_screen_06_player",
        titleKey = "morphe_player_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_player",
        iconBold = "@drawable/morphe_settings_screen_player_bold",
        layout = "@layout/morphe_preference_with_icon"
    )
    val LYRICS = Screen(
        key = "morphe_settings_music_screen_04_lyrics",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_lyrics",
        iconBold = "@drawable/morphe_settings_screen_lyrics_bold",
        layout = "@layout/morphe_preference_with_icon",
    )
    val SCROBBLING = Screen(
        key = "morphe_settings_music_screen_08_scrobbling",
        titleKey = "morphe_scrobbling_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_scrobbling",
        iconBold = "@drawable/morphe_settings_screen_scrobbling_bold",
        layout = "@layout/morphe_preference_with_icon",
    )
    val RETURN_YOUTUBE_DISLIKE = Screen(
        key = "morphe_settings_music_screen_07_return_youtube_dislike",
        titleKey = "morphe_ryd_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_return_youtube_dislike",
        iconBold = "@drawable/morphe_settings_screen_return_youtube_dislike_bold",
        layout = "@layout/morphe_preference_with_icon",
    )
    val SPONSORBLOCK = Screen(
        key = "morphe_settings_music_screen_09_sponsorblock",
        titleKey = "morphe_sponsorblock_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_sponsorblock",
        iconBold = "@drawable/morphe_settings_screen_sponsorblock_bold",
        layout = "@layout/morphe_preference_with_icon",
    )
    val MISC = Screen(
        key = "morphe_settings_music_screen_05_misc",
        titleKey = "morphe_misc_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_advanced",
        iconBold = "@drawable/morphe_settings_screen_advanced_bold",
        layout = "@layout/morphe_preference_with_icon"
    )
    val VIDEO = Screen(
        key = "morphe_settings_music_screen_10_video",
        titleKey = "morphe_video_screen_title",
        summaryKey = null,
        icon = "@drawable/morphe_settings_screen_video",
        iconBold = "@drawable/morphe_settings_screen_video_bold",
        layout = "@layout/morphe_preference_with_icon"
    )

    override fun commit(screen: PreferenceScreenPreference) {
        preferences += screen
    }
}

