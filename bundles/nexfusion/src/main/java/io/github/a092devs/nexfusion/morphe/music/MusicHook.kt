package io.github.a092devs.nexfusion.morphe.music

import android.app.Activity
import app.morphe.extension.shared.Utils
import io.github.a092devs.nexfusion.addModuleAssets
import io.github.a092devs.nexfusion.hookExtensionClassLoading
import io.github.a092devs.nexfusion.injectHostClassLoaderToSelf
import io.github.a092devs.nexfusion.morphe.music.ad.HideAds
import io.github.a092devs.nexfusion.morphe.music.audio.exclusiveaudio.EnableExclusiveAudioPlayback
import io.github.a092devs.nexfusion.morphe.music.interaction.dialog.RemoveViewerDiscretionDialog
import io.github.a092devs.nexfusion.morphe.music.interaction.crossfade.Crossfade
import io.github.a092devs.nexfusion.morphe.music.interaction.automaticmix.NoAutomaticMix
import io.github.a092devs.nexfusion.morphe.music.video.audio.loudness.SmartLoudness
import io.github.a092devs.nexfusion.morphe.music.misc.spoof.SpoofVideoStreams
import io.github.a092devs.nexfusion.morphe.music.interaction.dislikeredirection.DisableDislikeRedirection
import io.github.a092devs.nexfusion.morphe.music.interaction.downloads.Downloads
import io.github.a092devs.nexfusion.morphe.music.interaction.likefilter.QueueLikeFilter
import io.github.a092devs.nexfusion.morphe.music.interaction.loop.LoopVideo
import io.github.a092devs.nexfusion.morphe.music.interaction.playlisttracktap.PlaylistTrackTap
import io.github.a092devs.nexfusion.morphe.music.interaction.remember.repeatstate.RememberRepeatState
import io.github.a092devs.nexfusion.morphe.music.interaction.remember.shufflestate.RememberShuffleState
import io.github.a092devs.nexfusion.morphe.music.interaction.scrobbling.Scrobbling
import io.github.a092devs.nexfusion.morphe.music.interaction.sonos.SonosCast
import io.github.a092devs.nexfusion.morphe.music.interaction.soundproof.SoundProof
import io.github.a092devs.nexfusion.morphe.music.layout.applemusicartwork.AppleMusicArtwork
import io.github.a092devs.nexfusion.morphe.music.layout.applemusicplayer.AppleMusicPlayer
import io.github.a092devs.nexfusion.morphe.music.layout.miniplayer.ChangeMiniplayerColor
import io.github.a092devs.nexfusion.morphe.music.layout.miniplayer.EnableSwipeToDismissMiniplayer
import io.github.a092devs.nexfusion.morphe.music.layout.miniplayer.MiniplayerNextPreviousButtons
import io.github.a092devs.nexfusion.morphe.music.layout.playlisttags.PlaylistTags
import io.github.a092devs.nexfusion.morphe.music.layout.subscriptions.SubscriptionsFeed
import io.github.a092devs.nexfusion.morphe.music.interaction.remember.shufflestate.AlbumShuffle
import io.github.a092devs.nexfusion.morphe.music.video.quality.ModernVideoQualityMenu
import io.github.a092devs.nexfusion.morphe.music.layout.viewcount.PlayerViewCount
import io.github.a092devs.nexfusion.morphe.music.layout.buttons.navigation.NavigationBar
import io.github.a092devs.nexfusion.morphe.music.layout.captions.DisableAutoCaptions
import io.github.a092devs.nexfusion.morphe.music.layout.glassmenus.GlassMenus
import io.github.a092devs.nexfusion.morphe.music.layout.gradienteffects.GradientEffects
import io.github.a092devs.nexfusion.morphe.music.layout.hide.flyoutmenu.HideFlyoutMenuComponents
import io.github.a092devs.nexfusion.morphe.music.layout.miniplayer.EnableForcedMiniplayer
import io.github.a092devs.nexfusion.morphe.music.layout.startpage.ChangeStartPage
import io.github.a092devs.nexfusion.morphe.music.layout.hide.general.HideLayoutComponents
import io.github.a092devs.nexfusion.morphe.music.layout.lyrics.ThirdPartyLyrics
import io.github.a092devs.nexfusion.morphe.music.layout.orientation.ForcePortraitOrientation
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.ForceSystemLanguage
import io.github.a092devs.nexfusion.morphe.music.layout.sponsorblock.MusicSponsorBlock
import io.github.a092devs.nexfusion.morphe.music.misc.album.PlayAlbumSongs
import io.github.a092devs.nexfusion.morphe.music.misc.audio.drc.DisableDRCAudio
import io.github.a092devs.nexfusion.morphe.music.misc.backgroundplayback.BackgroundPlayback
import io.github.a092devs.nexfusion.morphe.music.misc.debugging.EnableDebugging
import io.github.a092devs.nexfusion.morphe.music.misc.mediasession.MediaSessionHook
import io.github.a092devs.nexfusion.morphe.music.misc.musiclinks.ShareMusicServiceLinks
import io.github.a092devs.nexfusion.morphe.music.misc.privacy.SanitizeSharingLinks
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.music.misc.sharesheet.OpenSystemShareSheet
import io.github.a092devs.nexfusion.morphe.music.shared.MusicActivityOnCreateFingerprint
import io.github.a092devs.nexfusion.morphe.music.video.audio.ForceOriginalAudio
import io.github.a092devs.nexfusion.morphe.music.video.audio.SkipSilence
import io.github.a092devs.nexfusion.morphe.music.video.effects.VideoEffects
import io.github.a092devs.nexfusion.morphe.music.video.information.MusicVideoInformation
import io.github.a092devs.nexfusion.morphe.music.video.quality.RememberVideoQuality
import io.github.a092devs.nexfusion.morphe.music.video.speed.PlaybackSpeed
import io.github.a092devs.nexfusion.morphe.shared.misc.CheckRecycleBitmapMediaSession
import io.github.a092devs.nexfusion.patch

val ExtensionHook = patch(name = "<ExtensionHook>") {
    injectHostClassLoaderToSelf(bundle.classLoader, classLoader)
    hookExtensionClassLoading(bundle.classLoader)
    runCatching {
        MusicActivityOnCreateFingerprint.hookMethod {
            before {
                val activity = it.thisObject as Activity
                activity.addModuleAssets()
                Utils.setContext(activity)
                runCatching {
                    app.morphe.extension.shared.theme.ThemeColorPatch.setSplashScreenTheme(activity)
                }
            }
        }
    }
}

val PauseWhenMuted = patch(
    name = "Pause when muted",
    description = "Adds an option to pause playback automatically when volume is lowered to zero.",
    use = false,
) {
    dependsOn(MediaSessionHook)

    io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen.PLAYER.addPreferences(
        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference("morphe_music_pause_when_muted", summary = true)
    )
    runCatching {
        val mediaSessionClass = android.media.session.MediaSession::class.java
        io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
            mediaSessionClass,
            "setPlaybackState",
            android.media.session.PlaybackState::class.java,
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    app.morphe.extension.music.patches.PauseWhenMutedPatch.onSetPlaybackState(
                        param.args[0] as? android.media.session.PlaybackState
                    )
                }
            }
        )
    }
}

val ReturnYouTubeDislike = patch(
    name = "Return YouTube Dislike",
    description = "Displays public dislike counts on music videos and tracks.",
    use = false,
) {
    dependsOn(
        io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.textComponentPatch,
        io.github.a092devs.nexfusion.morphe.music.video.information.MusicVideoInformation,
    )

    io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen.RETURN_YOUTUBE_DISLIKE.addPreferences(
        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference("morphe_ryd_enabled"),
        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference("morphe_ryd_dislike_percentage", summary = true),
        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference("morphe_ryd_estimated_like", summary = true),
        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference("morphe_ryd_toast_on_connection_error", titleKey = "morphe_toast_on_connection_error_title", summary = true),
        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.screenInfoPreferenceCategory(
            key = "morphe_ryd_about",
            preferences = setOf(
                io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference(
                    key = "morphe_ryd_attribution",
                    titleKey = null,
                    tag = app.morphe.extension.shared.returnyoutubedislike.ui.ReturnYouTubeDislikeAboutPreference::class.java,
                    selectable = true
                )
            )
        ),
        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory(
            key = "morphe_ryd_statistics_category",
            sorting = io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = emptySet(),
            tag = app.morphe.extension.shared.returnyoutubedislike.ui.ReturnYouTubeDislikeDebugStatsPreferenceCategory::class.java
        )
    )

    io.github.a092devs.nexfusion.morphe.music.video.information.musicVideoIdHooks.add { videoId ->
        app.morphe.extension.music.patches.ReturnYouTubeDislikePatch.newVideoLoaded(videoId)
    }

    io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableStringOverride { ctx, orig ->
        app.morphe.extension.music.patches.ReturnYouTubeDislikePatch.onLithoTextLoaded(ctx, orig)
    }

    runCatching {
        val componentHost = classLoader.loadClass("com.facebook.litho.ComponentHost")
        io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
            componentHost,
            "setContentDescription",
            CharSequence::class.java,
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val host = param.thisObject as? android.view.ViewGroup ?: return
                    param.args[0] = app.morphe.extension.music.patches.ReturnYouTubeDislikePatch
                        .onComponentHostContentDescription(host, param.args[0] as? CharSequence)
                }
            }
        )
    }

    runCatching {
        val yogaNative = classLoader.loadClass("com.facebook.yoga.YogaNative")
        io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
            yogaNative,
            "jni_YGNodeStyleSetWidthJNI",
            Long::class.javaPrimitiveType,
            Float::class.javaPrimitiveType,
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val ptr = (param.args[0] as? Number)?.toLong() ?: return
                    val width = (param.args[1] as? Number)?.toFloat() ?: return
                    app.morphe.extension.music.patches.ReturnYouTubeDislikePatch.onYogaSetWidth(ptr, width)
                }
            }
        )
    }
}

val DisableAudioDucking = patch(
    name = "Disable audio ducking",
    description = "Prevents YouTube Music from lowering audio volume when navigation or system notifications trigger.",
    use = false,
) {
    runCatching {
        io.github.a092devs.nexfusion.morphe.Fingerprint(
            name = "onAudioFocusChange",
            returnType = "V",
            parameters = listOf("I"),
            filters = listOf(io.github.a092devs.nexfusion.morphe.string("AudioFocus DUCK"))
        ).hookMethod {
            before { param ->
                val focusChange = param.args.firstOrNull() as? Int ?: return@before
                if (app.morphe.extension.music.patches.DisableAudioDuckingPatch.ignoreAudioFocusChange(focusChange)) {
                    param.result = Unit
                }
            }
        }
    }
    runCatching {
        val compatClass = classLoader.loadClass("androidx.media.AudioFocusRequestCompat")
        io.github.a092devs.nexfusion.compat.XposedBridge.hookAllConstructors(
            compatClass,
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val lastIdx = param.args.lastIndex
                    if (lastIdx >= 0 && param.args[lastIdx] is Boolean) {
                        param.args[lastIdx] = app.morphe.extension.music.patches.DisableAudioDuckingPatch
                            .willPauseWhenDucked(param.args[lastIdx] as Boolean)
                    }
                }
            }
        )
    }
}

val MediaNotificationControls = patch(
    name = "Media notification controls",
    description = "Adds an option to replace the Shuffle button with the Loop button in the media notification.",
    use = false,
) {
    io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen.PLAYER.addPreferences(
        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference(
            "morphe_music_replace_shuffle_with_loop_button",
            summary = true
        )
    )
    runCatching {
        val shuffleNameFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            returnType = "Ljava/lang/String;",
            parameters = listOf(),
            filters = listOf(io.github.a092devs.nexfusion.morphe.string("shuffle_action")),
        )
        val shuffleShownFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            classFingerprint = shuffleNameFp,
            returnType = "Z",
            parameters = listOf(),
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.fieldAccess(
                    opcode = io.github.a092devs.nexfusion.morphe.Opcode.IGET_BOOLEAN,
                    definingClass = "this",
                    type = "Z"
                )
            ),
        )
        shuffleShownFp.hookMethod {
            before { param ->
                if (app.morphe.extension.music.patches.MusicMediaNotificationControlsPatch.hideShuffleAction()) {
                    param.result = false
                }
            }
        }
    }
}

val DisableSwipeToChangeTrack = patch(
    name = "Disable swipe to change track",
    description = "Adds options to disable changing the track by swiping left or right on the player or the miniplayer.",
    use = false,
) {
    io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen.PLAYER.addPreferences(
        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference(
            "morphe_music_disable_player_swipe_to_change_track",
            summary = true
        )
    )
    io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen.PLAYER.addPreferences(
        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference(
            "morphe_music_disable_miniplayer_swipe_to_change_track",
            titleKey = "morphe_music_disable_player_swipe_to_change_track_title",
            summary = true
        )
    )
    runCatching {
        val vp2Class = classLoader.loadClass("androidx.viewpager2.widget.ViewPager2")
        io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
            vp2Class,
            "setUserInputEnabled",
            Boolean::class.javaPrimitiveType,
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as? android.view.View ?: return
                    val original = param.args[0] as? Boolean ?: return
                    param.args[0] = app.morphe.extension.music.patches.DisableSwipeToChangeTrackPatch
                        .isUserInputEnabled(view, original)
                }
            }
        )
    }
}

val YTMusicPatches = arrayOf(
    ExtensionHook,
    MediaSessionHook,
    MusicVideoInformation,
    SpoofVideoStreams,
    BackgroundPlayback,
    NavigationBar,
    HideAds,
    HideLayoutComponents,
    HideFlyoutMenuComponents,
    ChangeStartPage,
    EnableForcedMiniplayer,
    ForcePortraitOrientation,
    MusicSponsorBlock,
    EnableExclusiveAudioPlayback,
    CheckRecycleBitmapMediaSession,
    EnableDebugging,
    SanitizeSharingLinks,
    OpenSystemShareSheet,
    ShareMusicServiceLinks,
    RememberVideoQuality,
    DisableAutoCaptions,
    VideoEffects,
    DisableDRCAudio,
    PlayAlbumSongs,
    GlassMenus,
    GradientEffects,
    LoopVideo,
    PauseWhenMuted,
    PlaylistTrackTap,
    QueueLikeFilter,
    RememberRepeatState,
    RememberShuffleState,
    RemoveViewerDiscretionDialog,
    DisableDislikeRedirection,
    ForceOriginalAudio,
    SkipSilence,
    PlaybackSpeed,
    ThirdPartyLyrics,
    SoundProof,
    io.github.a092devs.nexfusion.morphe.music.interaction.spectrogram.Spectrogram,
    io.github.a092devs.nexfusion.morphe.music.interaction.starttime.SaveStartTime,
    io.github.a092devs.nexfusion.morphe.music.misc.gms.CastFixes,
    io.github.a092devs.nexfusion.morphe.music.layout.theme.LightTheme,
    io.github.a092devs.nexfusion.morphe.music.layout.branding.header.ChangeHeader,
    io.github.a092devs.nexfusion.morphe.music.layout.branding.StartupAnimation,
    io.github.a092devs.nexfusion.morphe.music.layout.uploaddate.ShowUploadDate,
    io.github.a092devs.nexfusion.morphe.music.layout.comments.CommentTranslate,
    io.github.a092devs.nexfusion.morphe.music.layout.miniplayer.MiniplayerTopProgressBar,
    io.github.a092devs.nexfusion.morphe.music.misc.audiovideoswitch.EnableAudioVideoSwitch,
    io.github.a092devs.nexfusion.morphe.music.interaction.askmusic.AskMusic,
    io.github.a092devs.nexfusion.morphe.music.interaction.downloads.SmartDownloads,
    io.github.a092devs.nexfusion.morphe.music.layout.hide.settingsmenu.HideSettingsMenuFilter,
    Scrobbling,
    AppleMusicArtwork,
    AppleMusicPlayer,
    PlayerViewCount,
    SonosCast,
    ReturnYouTubeDislike,
    DisableAudioDucking,
    Crossfade,
    NoAutomaticMix,
    SmartLoudness,
    MediaNotificationControls,
    DisableSwipeToChangeTrack,
    Downloads,
    ForceSystemLanguage,
    MiniplayerNextPreviousButtons,
    ModernVideoQualityMenu,
    ChangeMiniplayerColor,
    EnableSwipeToDismissMiniplayer,
    SubscriptionsFeed,
    AlbumShuffle,
    PlaylistTags,
    SettingsHook
)
