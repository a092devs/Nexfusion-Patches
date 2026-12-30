package io.github.a092devs.nexfusion.morphe.youtube

import android.app.Activity
import app.morphe.extension.shared.Utils
import io.github.libxposed.api.XposedInterface
import io.github.a092devs.nexfusion.addModuleAssets
import io.github.a092devs.nexfusion.injectHostClassLoaderToSelf
import io.github.a092devs.nexfusion.hookExtensionClassLoading
import io.github.a092devs.nexfusion.morphe.shared.misc.debugging.experimentalIndexedBooleanFeatureFlagFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_42_or_greater
import io.github.a092devs.nexfusion.morphe.shared.misc.CheckRecycleBitmapMediaSession
import io.github.a092devs.nexfusion.morphe.shared.misc.debugging.experimentalBooleanFeatureFlagFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.ad.HideAds
import io.github.a092devs.nexfusion.morphe.youtube.interaction.copytext.CopyText
import io.github.a092devs.nexfusion.morphe.youtube.interaction.pictureinpicture.ChangePipActions
import io.github.a092devs.nexfusion.morphe.youtube.interaction.postimages.OpenPostImagesFullscreen
import io.github.a092devs.nexfusion.morphe.youtube.layout.disableupdates.DisableLayoutUpdates
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.endscreensuggestedvideo.HideEndScreenSuggestedVideo
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.shelves.HideHorizontalShelves
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.updatescreen.HideUpdateScreen
import io.github.a092devs.nexfusion.morphe.youtube.layout.notifications.UngroupNotifications
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.fullscreen.ForceFullscreenLandscape
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.overlay.CustomPlayerOverlayOpacity
import io.github.a092devs.nexfusion.morphe.youtube.misc.aislist.AiSList
import io.github.a092devs.nexfusion.morphe.youtube.video.buffer.PlaybackBuffer
import io.github.a092devs.nexfusion.morphe.youtube.video.livestream.RememberLiveStreamPosition
import io.github.a092devs.nexfusion.morphe.youtube.interaction.autoplay.AutoplayControl
import io.github.a092devs.nexfusion.morphe.youtube.interaction.continuewatching.DisableContinueWatchingPrompt
import io.github.a092devs.nexfusion.morphe.youtube.interaction.channelsearch.ChannelSearch
import io.github.a092devs.nexfusion.morphe.youtube.interaction.copyvideolink.CopyVideoLinkButtonPatch
import io.github.a092devs.nexfusion.morphe.youtube.interaction.downloads.Downloads
import io.github.a092devs.nexfusion.morphe.youtube.interaction.markwatched.MarkAsWatched
import io.github.a092devs.nexfusion.morphe.youtube.interaction.playlistsearch.PlaylistSearch
import io.github.a092devs.nexfusion.morphe.youtube.interaction.doubletap.disableChapterSkipDoubleTapPatch
import io.github.a092devs.nexfusion.morphe.youtube.interaction.onthego.onTheGoPatch
import io.github.a092devs.nexfusion.morphe.youtube.interaction.pictureinpicture.PictureinPictureButton
import io.github.a092devs.nexfusion.morphe.youtube.interaction.playlist.PlaylistPatch
import io.github.a092devs.nexfusion.morphe.youtube.interaction.playlistpanel.PlaylistPanelButton
import io.github.a092devs.nexfusion.morphe.youtube.interaction.sleeptimer.SleepTimerButton
import io.github.a092devs.nexfusion.morphe.youtube.interaction.videobookmarks.VideoBookmarks
import io.github.a092devs.nexfusion.morphe.youtube.interaction.seekbar.seekbarPatch
import io.github.a092devs.nexfusion.morphe.youtube.interaction.swipecontrols.SwipeControls
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.action.HideVideoActionButtons
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.navigation.NavigationBar
import io.github.a092devs.nexfusion.morphe.youtube.layout.captions.AutoCaptions
import io.github.a092devs.nexfusion.morphe.youtube.layout.captions.CaptionsInPip
import io.github.a092devs.nexfusion.morphe.youtube.layout.dearrow.deArrowPatch
import io.github.a092devs.nexfusion.morphe.youtube.layout.sponsorblock.SponsorBlock
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.ambientmode.AmbientMode
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.autoplaypreview.HideAutoplayPreview
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.endscreencards.HideEndScreenCards
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.relatedvideooverlay.HideRelatedVideoOverlay
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.rollingnumber.DisableRollingNumberAnimation
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.general.HideLayoutComponents
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.musicplaylists.HideMusicPlaylists
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.player.flyoutmenu.HidePlayerFlyoutMenuComponents
import io.github.a092devs.nexfusion.morphe.youtube.misc.fix.accessibility.FixAccessibility
import io.github.a092devs.nexfusion.morphe.youtube.misc.fix.guidecache.FixGuideCache
import io.github.a092devs.nexfusion.morphe.youtube.misc.fix.imagegradient.FixImageGradientEdges
import io.github.a092devs.nexfusion.morphe.youtube.misc.fix.litholayout.FixLithoLayoutLoop
import io.github.a092devs.nexfusion.morphe.youtube.misc.fix.backtoexitgesture.FixBackToExitGesture
import io.github.a092devs.nexfusion.morphe.youtube.interaction.keyboard.KeyboardShortcuts
import io.github.a092devs.nexfusion.morphe.youtube.misc.medianotification.MediaNotificationControls
import io.github.a092devs.nexfusion.morphe.youtube.interaction.commentsearch.CommentSearch
import io.github.a092devs.nexfusion.morphe.youtube.interaction.loop.LoopCount
import io.github.a092devs.nexfusion.morphe.youtube.misc.fix.padding.FixPagePadding
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.shorts.HideShortsComponents
import io.github.a092devs.nexfusion.morphe.youtube.layout.shortsactionbuttons.ShortsActionButtons
import io.github.a092devs.nexfusion.morphe.youtube.misc.fix.mediasession.FixMediaSessionStop
import io.github.a092devs.nexfusion.morphe.youtube.layout.shortsautoplay.ShortsAutoplay
import io.github.a092devs.nexfusion.morphe.youtube.layout.shortsincognito.EnableShortsIncognitoScrolling
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.playlistpanel.FullscreenPlaylistPanel
import io.github.a092devs.nexfusion.morphe.youtube.layout.statusbar.HideStatusBar
import io.github.a092devs.nexfusion.morphe.youtube.layout.miniplayer.Miniplayer
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.pip.PipSeekButtons
import io.github.a092devs.nexfusion.morphe.youtube.layout.playlistautoplay.DisablePlaylistAutoplay
import io.github.a092devs.nexfusion.morphe.youtube.layout.shortsnoresume.DisableShortsResumingOnStartup
import io.github.a092devs.nexfusion.morphe.youtube.layout.startpage.changeStartPagePatch
import io.github.a092devs.nexfusion.morphe.youtube.layout.thumbnails.BypassImageRegionRestrictionsPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.backgroundplayback.BackgroundPlayback
import io.github.a092devs.nexfusion.morphe.youtube.interaction.livecalendar.LiveStreamCalendar
import io.github.a092devs.nexfusion.morphe.youtube.misc.commandrouter.CommandRouterHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.loadvideo.LoadVideoHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.dailylimit.DailyLimit
import io.github.a092devs.nexfusion.morphe.youtube.misc.debugging.EnableDebugging
import io.github.a092devs.nexfusion.morphe.youtube.misc.privacy.DisablePostHistory
import io.github.a092devs.nexfusion.morphe.youtube.misc.privacy.SanitizeSharingLinks
import io.github.a092devs.nexfusion.morphe.youtube.misc.spoof.dimensions.SpoofDeviceDimensions
import io.github.a092devs.nexfusion.morphe.youtube.misc.spoof.SpoofVideoStreams
import io.github.a092devs.nexfusion.morphe.youtube.misc.whitelist.channelWhitelistPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.verticalscroll.FixVerticalScroll
import io.github.a092devs.nexfusion.morphe.youtube.shared.YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE
import io.github.a092devs.nexfusion.morphe.youtube.shared.mainActivityClass
import io.github.a092devs.nexfusion.morphe.youtube.video.audio.ForceOriginalAudio
import io.github.a092devs.nexfusion.morphe.youtube.video.audio.DisableDRCAudio
import io.github.a092devs.nexfusion.morphe.youtube.video.effects.VideoEffects
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay.GlassPlayerControlButtons
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay.HidePlayerOverlayButtons
import io.github.a092devs.nexfusion.morphe.youtube.layout.glassmenus.GlassMenus
import io.github.a092devs.nexfusion.morphe.youtube.layout.snackbar.Snackbar
import io.github.a092devs.nexfusion.morphe.youtube.layout.topbar.GlassTopBar
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.fullscreen.DisableFullscreenGestures
import io.github.a092devs.nexfusion.morphe.youtube.layout.formfactor.ChangeFormFactor
import io.github.a092devs.nexfusion.morphe.youtube.layout.animations.ForceAnimations
import io.github.a092devs.nexfusion.morphe.youtube.layout.feedcards.FeedCardLayout
import io.github.a092devs.nexfusion.morphe.youtube.misc.toolbar.ActionBarMenuHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.fix.videoactionbar.RestoreOldVideoActionBar
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.rendernext.hookRenderNextLayout
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.rendernext.hookRenderNextTouch
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.rendernext.hookRenderNextBackgroundColor
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.rendernext.hookRenderNextImageDraw
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.youtube.video.codecs.DisableVideoCodecs
import io.github.a092devs.nexfusion.morphe.youtube.video.delay.VideoDelay
import io.github.a092devs.nexfusion.morphe.youtube.video.quality.VideoQuality
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.interaction.holdgesture.HoldGesture
import io.github.a092devs.nexfusion.morphe.youtube.layout.playlistautoplay.ReversePlaylistAutoplay
import io.github.a092devs.nexfusion.morphe.youtube.layout.returnyoutubeusername.ReturnYouTubeUsername
import io.github.a092devs.nexfusion.morphe.youtube.video.speed.PlaybackSpeed
import io.github.a092devs.nexfusion.morphe.youtube.video.speed.replay.ReplaySlower
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.ForceSystemLanguage
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.screenInfoPreferenceCategory
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.relatedvideos.HideRelatedVideos
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.rendernext.ForceRenderNext
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import org.luckypray.dexkit.wrap.DexMethod

val ExtensionHook = patch(name = "<ExtensionHook>") {
    dependsOn(VersionCheck)
    injectHostClassLoaderToSelf(bundle.classLoader, classLoader)
    hookExtensionClassLoading(bundle.classLoader)
    val hooked = runCatching {
        DexMethod("$YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE->onCreate(Landroid/os/Bundle;)V").hookMethod {
            before {
                val mainActivity = it.thisObject as Activity
                mainActivity.addModuleAssets()
                Utils.setContext(mainActivity)
            }
        }
    }.isSuccess
    if (!hooked) {
        runCatching {
            val targetClass = runCatching { classLoader.loadClass("com.google.android.apps.youtube.app.watchwhile.MainActivity") }
                .getOrNull() ?: ::mainActivityClass.clazz
            io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
                targetClass, "onCreate", android.os.Bundle::class.java,
                object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val mainActivity = param.thisObject as Activity
                        mainActivity.addModuleAssets()
                        Utils.setContext(mainActivity)
                    }
                }
            )
        }
    }
}

private val overrides = mutableMapOf<Long, (Boolean) -> Boolean>()

fun insertLiteralOverride(id: Long, override: Boolean = false) {
    overrides[id] = { override }
}

fun insertLiteralOverride(id: Long, override: (Boolean) -> Boolean) {
    overrides[id] = override
}

val FeatureOverride = patch {
    dependsOn(VersionCheck)
    runCatching {
        ::experimentalBooleanFeatureFlagFingerprint.hookMethod {
            priority = XposedInterface.PRIORITY_DEFAULT - 1
            after { param ->
                val args = param.args ?: return@after
                val id = (args.getOrNull(args.size - 2) as? Long) ?: return@after
                val orig = (param.result as? Boolean) ?: return@after
                val match = overrides[id] ?: return@after
                param.result = match(orig)
            }
        }
    }
    if (is_21_42_or_greater) {
        insertLiteralOverride(45857115L, true) // Media session owner check
        runCatching {
            ::experimentalIndexedBooleanFeatureFlagFingerprint.hookMethod {
                priority = XposedInterface.PRIORITY_DEFAULT - 1
                after { param ->
                    val args = param.args ?: return@after
                    val id = (args.getOrNull(args.size - 2) as? Long) ?: return@after
                    val orig = (param.result as? Boolean) ?: return@after
                    val match = overrides[id] ?: return@after
                    param.result = match(orig)
                }
            }
        }
    }
}

val ReturnYouTubeDislike = patch(
    name = "Return YouTube Dislike",
    description = "Adds an option to show the dislike count of videos with Return YouTube Dislike, and the like count and like ratio on the thumbnails of feed videos.",
    use = false,
) {
    dependsOn(
        io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.textComponentPatch,
        io.github.a092devs.nexfusion.morphe.youtube.video.videoid.VideoId,
        io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeHook,
    )

    PreferenceScreen.RETURN_YOUTUBE_DISLIKE.addPreferences(
        SwitchPreference("morphe_ryd_enabled"),
        SwitchPreference("morphe_ryd_dislike_percentage", summary = true),
        ListPreference("morphe_ryd_feed_likes"),
        ListPreference("morphe_ryd_feed_counts_position"),
        SwitchPreference("morphe_ryd_estimated_like", summary = true),
        SwitchPreference("morphe_ryd_toast_on_connection_error", titleKey = "morphe_toast_on_connection_error_title", summary = true),
        screenInfoPreferenceCategory(
            key = "morphe_ryd_about",
            preferences = setOf(
                NonInteractivePreference(
                    key = "morphe_ryd_attribution",
                    titleKey = null,
                    tag = app.morphe.extension.shared.returnyoutubedislike.ui.ReturnYouTubeDislikeAboutPreference::class.java,
                    selectable = true
                )
            )
        ),
        PreferenceCategory(
            key = "morphe_ryd_statistics_category",
            sorting = Sorting.UNSORTED,
            preferences = emptySet(),
            tag = app.morphe.extension.shared.returnyoutubedislike.ui.ReturnYouTubeDislikeDebugStatsPreferenceCategory::class.java
        )
    )

    runCatching {
        io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded(
            app.morphe.extension.youtube.patches.ReturnYouTubeDislikePatch::class.java
        )
    }

    io.github.a092devs.nexfusion.morphe.youtube.video.videoid.videoIdHooks.add { videoId ->
        app.morphe.extension.youtube.patches.ReturnYouTubeDislikePatch.newVideoLoaded(videoId)
    }

    io.github.a092devs.nexfusion.morphe.youtube.video.videoid.hookPlayerResponseVideoId { videoId, isShortAndOpeningOrPlaying ->
        app.morphe.extension.youtube.patches.ReturnYouTubeDislikePatch.preloadVideoId(videoId, isShortAndOpeningOrPlaying)
    }

    io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableStringOverride { ctx, orig ->
        app.morphe.extension.youtube.patches.ReturnYouTubeDislikePatch.onLithoTextLoaded(ctx, orig)
    }

    if (io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_23_or_greater) {
        hookRenderNextLayout(
            app.morphe.extension.youtube.patches.ReturnYouTubeDislikePatch::onRenderNextLayout
        )
    }

    hookRenderNextTouch(
        app.morphe.extension.youtube.patches.ReturnYouTubeDislikePatch::onRenderNextTouch
    )

    hookRenderNextImageDraw { unit, canvas ->
        app.morphe.extension.youtube.patches.ReturnYouTubeDislikePatch.isRenderNextImageHidden(unit, canvas)
    }
    hookRenderNextBackgroundColor { unit, color ->
        app.morphe.extension.youtube.patches.ReturnYouTubeDislikePatch.getRenderNextColor(unit, color)
    }

    hookElement(
        app.morphe.extension.youtube.patches.ReturnYouTubeDislikeVideoDetailsPatch::addDislikesRow
    )

    runCatching {
        val componentHost = classLoader.loadClass("com.facebook.litho.ComponentHost")
        io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
            componentHost,
            "setContentDescription",
            CharSequence::class.java,
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val host = param.thisObject as? android.view.ViewGroup ?: return
                    param.args[0] = app.morphe.extension.youtube.patches.ReturnYouTubeDislikePatch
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
                    app.morphe.extension.youtube.patches.ReturnYouTubeDislikePatch.onYogaSetWidth(ptr, width)
                }
            }
        )
    }

    runCatching {
        val endpointSuper = dexkit.getClassDirectOrNull("ryd_dislike_super") {
            findMethod {
                matcher {
                    name = "<init>"
                    returnType = "void"
                    usingStrings("like/dislike")
                }
            }.first().declaredClass!!.superClass!!
        }
        val endpointSuperName = endpointSuper?.className
        if (endpointSuperName != null) {
            val serviceField = dexkit.getFieldDirectOrNull("ryd_endpoint_service_field") {
                findMethod {
                    matcher {
                        paramCount = 0
                        usingStrings("serviceName")
                    }
                }.first().usingFields.last {
                    it.field.typeName == "java.lang.String"
                }.field
            }
            val parserMethod = dexkit.getMethodDirectOrNull("ryd_like_endpoint_parser") {
                findMethod {
                    matcher {
                        declaredClass = endpointSuperName
                        returnType = "void"
                        usingStrings("")
                    }
                }.first()
            }
            val serviceFieldName = serviceField?.name
            if (parserMethod != null && serviceFieldName != null) {
                val parserCls = classLoader.loadClass(parserMethod.className)
                val targetMethod = parserCls.declaredMethods.firstOrNull { it.name == parserMethod.name }
                if (targetMethod != null) {
                    io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
                        targetMethod,
                        object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                            override fun afterHookedMethod(param: MethodHookParam) {
                                val serviceName = runCatching {
                                    io.github.a092devs.nexfusion.compat.XposedHelpers
                                        .getObjectField(param.thisObject, serviceFieldName) as? String
                                }.getOrNull() ?: return
                                if (!serviceName.contains("like/")) return
                                val videoId = param.thisObject.javaClass.declaredFields
                                    .asSequence()
                                    .mapNotNull { f ->
                                        runCatching {
                                            f.isAccessible = true
                                            val v = f.get(param.thisObject) ?: return@mapNotNull null
                                            v.javaClass.declaredFields.firstOrNull { sf ->
                                                sf.type == String::class.java && run {
                                                    sf.isAccessible = true
                                                    val sv = sf.get(v) as? String
                                                    sv != null && sv.length == 11 && sv.all { ch -> ch.isLetterOrDigit() || ch == '-' || ch == '_' }
                                                }
                                            }?.get(v) as? String
                                        }.getOrNull()
                                    }.firstOrNull() ?: return
                                app.morphe.extension.youtube.patches.ReturnYouTubeDislikePatch.sendVote(serviceName, videoId)
                            }
                        }
                    )
                }
            }
        }
    }
}

val RestoreOldCast = patch(
    name = "Restore old Cast behavior",
    description = "Adds an option to keep the Cast session connected when selecting a different video or closing the player.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_restore_old_cast_behavior", summary = true),
        SwitchPreference("morphe_disable_tv_autoconnect", summary = true)
    )
    insertLiteralOverride(45693138L) { app.morphe.extension.youtube.patches.CastingPatch.disconnectCastOnVideoSelect(it) }
    insertLiteralOverride(45798912L) { app.morphe.extension.youtube.patches.CastingPatch.disconnectCastOnPlayerClose(it) }
    runCatching {
        val tvAutoConnectFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            returnType = "Ljava/lang/String;",
            name = "toString",
            strings = listOf("AutoconnectEnablement{isEnabled=")
        )
        io.github.a092devs.nexfusion.morphe.Fingerprint(
            classFingerprint = tvAutoConnectFp,
            name = "<init>",
            parameters = listOf("Z", "Z", "Z", "Z", "L")
        ).hookMethod {
            before { param ->
                val enabled = param.args.firstOrNull() as? Boolean ?: return@before
                param.args[0] = app.morphe.extension.youtube.patches.CastingPatch.autoConnectToTv(enabled)
            }
        }
    }
}

val DisableHapticFeedback = patch(
    name = "Disable haptic feedback",
    description = "Adds an option to disable haptic feedback in the player for various actions.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            "morphe_disable_haptic_feedback",
            preferences = setOf(
                SwitchPreference("morphe_disable_haptic_feedback_chapters"),
                SwitchPreference("morphe_disable_haptic_feedback_precise_seeking"),
                SwitchPreference("morphe_disable_haptic_feedback_seek_undo"),
                SwitchPreference("morphe_disable_haptic_feedback_tap_and_hold"),
                SwitchPreference("morphe_disable_haptic_feedback_zoom"),
            )
        )
    )
    val hapticsTargets = listOf(
        "Failed to execute markers haptics vibrate." to { app.morphe.extension.youtube.patches.DisableHapticFeedbackPatch.disableChapterVibrate() },
        "Failed to haptics vibrate for fine scrubbing." to { app.morphe.extension.youtube.patches.DisableHapticFeedbackPatch.disablePreciseSeekingVibrate() },
        "Failed to execute seek undo haptics vibrate." to { app.morphe.extension.youtube.patches.DisableHapticFeedbackPatch.disableSeekUndoVibrate() },
        "Failed to haptics vibrate for video zoom" to { app.morphe.extension.youtube.patches.DisableHapticFeedbackPatch.disableZoomVibrate() },
        "Failed to easy seek haptics vibrate." to { app.morphe.extension.youtube.patches.DisableHapticFeedbackPatch.disableTapAndHoldVibrate(null) == null },
    )
    for ((marker, check) in hapticsTargets) {
        runCatching {
            io.github.a092devs.nexfusion.morphe.Fingerprint(
                returnType = "V",
                strings = listOf(marker),
            ).hookMethod {
                before { param ->
                    if (check()) param.result = Unit
                }
            }
        }
    }
}

val DisablePlayerPopupPanels = patch(
    name = "Disable player popup panels",
    description = "Adds an option to disable panels (such as live chat) from opening automatically.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_disable_player_popup_panels", summary = true),
    )
    runCatching {
        io.github.a092devs.nexfusion.morphe.Fingerprint(
            accessFlags = listOf(io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC, io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL),
            returnType = "V",
            parameters = listOf("L", "Ljava/util/Map;", "L"),
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.string("triggered_on_ui_ready"),
                io.github.a092devs.nexfusion.morphe.methodCall(smali = "Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"),
                io.github.a092devs.nexfusion.morphe.methodCall(smali = "Ljava/util/Iterator;->hasNext()Z"),
            ),
        ).hookMethod {
            before { param ->
                if (app.morphe.extension.youtube.patches.DisablePlayerPopupPanelsPatch.disablePlayerPopupPanels()) {
                    param.result = Unit
                }
            }
        }
    }
}

val BypassLinkRedirects = patch(
    name = "Bypass link redirects",
    description = "Adds an option to bypass redirects and open the original link directly.",
    use = false,
) {
    PreferenceScreen.MISC.addPreferences(
        SwitchPreference("morphe_bypass_link_redirects", summary = true),
    )
    runCatching {
        io.github.a092devs.nexfusion.morphe.Fingerprint(
            accessFlags = listOf(io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC, io.github.a092devs.nexfusion.morphe.AccessFlags.STATIC),
            parameters = listOf("Landroid/content/Context;", "Landroid/net/Uri;"),
            returnType = "Z",
            strings = listOf("android.intent.action.VIEW", "text/html", "Activity not found to view uri"),
        ).hookMethod {
            before { param ->
                val uri = param.args.getOrNull(1) as? android.net.Uri ?: return@before
                param.args[1] = app.morphe.extension.youtube.patches.BypassLinkRedirectsPatch.parseRedirectUri(uri)
            }
        }
    }
    runCatching {
        val commentsUriMethod = io.github.a092devs.nexfusion.morphe.Fingerprint(
            accessFlags = listOf(io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC, io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL),
            parameters = listOf("L", "Ljava/util/Map;"),
            returnType = "V",
            strings = listOf("parentCsn", "URL_KEY", "navigation_endpoint", "WEB_VIEW_BOTTOM_SHEET_TAG"),
        ).memberOrNull
        if (commentsUriMethod != null) {
            val intentCtor = android.content.Intent::class.java.getConstructor(String::class.java, android.net.Uri::class.java)
            io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
                commentsUriMethod,
                io.github.a092devs.nexfusion.scopedHook(intentCtor) {
                    before { param ->
                        val uri = param.args.getOrNull(1) as? android.net.Uri ?: return@before
                        param.args[1] = app.morphe.extension.youtube.patches.BypassLinkRedirectsPatch.parseRedirectUri(uri)
                    }
                },
            )
        }
    }
}

val OpenLinksExternally = patch(
    name = "Open links externally",
    description = "Adds an option to always open links in your browser instead of with the in-app browser.",
    use = false,
) {
    PreferenceScreen.MISC.addPreferences(
        SwitchPreference("morphe_external_browser", summary = true),
    )
    runCatching {
        val appPmClass = classLoader.loadClass("android.app.ApplicationPackageManager")
        io.github.a092devs.nexfusion.compat.XposedBridge.hookAllMethods(
            appPmClass,
            "queryIntentServices",
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val intent = param.args.firstOrNull() as? android.content.Intent ?: return
                    val action = intent.action ?: return
                    if (action == "android.support.customtabs.action.CustomTabsService") {
                        val rewritten = app.morphe.extension.youtube.patches.OpenLinksExternallyPatch.getIntent(action)
                        if (rewritten != action) {
                            param.result = emptyList<android.content.pm.ResolveInfo>()
                        }
                    }
                }
            },
        )
    }

    runCatching {
        val showWebViewFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
            returnType = "V",
            strings = listOf("InAppBrowserRenderer missing webview renderer."),
            filters = listOf(io.github.a092devs.nexfusion.morphe.string("InAppBrowserRenderer is null")),
        )
        showWebViewFp.hookMethod {
            val openMethod = runCatching { ::openInBrowserExternalMethod.method }.getOrNull()
            before { param ->
                val open = openMethod ?: return@before
                for (arg in param.args) {
                    if (arg == null) continue
                    val msg = io.github.a092devs.nexfusion.morphe.shared.misc.proto.asBundleMessageLite(arg) ?: continue
                    val uri = app.morphe.extension.youtube.patches.OpenLinksExternallyPatch.getInAppBrowserLink(msg)
                    if (uri != null) {
                        val ctx = app.morphe.extension.shared.Utils.getContext() ?: return@before
                        val opened = open.invoke(null, ctx, uri) as? Boolean ?: false
                        if (opened) {
                            param.result = Unit
                            return@before
                        }
                    }
                }
            }
        }
    }
}

private val openInBrowserExternalMethod = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    io.github.a092devs.nexfusion.morphe.Fingerprint(
        accessFlags = listOf(io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC, io.github.a092devs.nexfusion.morphe.AccessFlags.STATIC),
        parameters = listOf("Landroid/content/Context;", "Landroid/net/Uri;"),
        returnType = "Z",
        strings = listOf("android.intent.action.VIEW", "text/html", "Activity not found to view uri"),
    )()
}

val YouTubePatches = arrayOf(
    ExtensionHook,
    BackgroundPlayback,
    SanitizeSharingLinks,
    HideAds,
    CopyVideoLinkButtonPatch,
    Downloads,
    MarkAsWatched,
    ChannelSearch,
    HideShortsComponents,
    ShortsActionButtons,
    FixMediaSessionStop,
    ShortsAutoplay,
    EnableShortsIncognitoScrolling,
    DisableShortsResumingOnStartup,
    NavigationBar,
    SwipeControls,
    seekbarPatch,
    onTheGoPatch,
    disableChapterSkipDoubleTapPatch,
    VideoQuality,
    HideLayoutComponents,
    HideMusicPlaylists,
    HidePlayerFlyoutMenuComponents,
    HideEndScreenCards,
    HideAutoplayPreview,
    DisableRollingNumberAnimation,
    HideRelatedVideoOverlay,
    FixImageGradientEdges,
    HideVideoActionButtons,
    PlaybackSpeed,
    AutoCaptions,
    io.github.a092devs.nexfusion.morphe.youtube.layout.comments.CommentTranslate,
    CaptionsInPip,
    EnableDebugging,
    ForceOriginalAudio,
    DisableVideoCodecs,
    deArrowPatch,
    SponsorBlock,
    VideoDelay,
    BypassImageRegionRestrictionsPatch,
    io.github.a092devs.nexfusion.morphe.youtube.layout.thumbnails.UncensorThumbnails,
    io.github.a092devs.nexfusion.morphe.youtube.video.voiceovertranslation.VoiceOverTranslation,
    AmbientMode,
    HideStatusBar,
    Miniplayer,
    PipSeekButtons,
    DisablePlaylistAutoplay,
    ReversePlaylistAutoplay,
    HoldGesture,
    ReturnYouTubeUsername,
    ReturnYouTubeDislike,
    PlaylistSearch,
    ReplaySlower,
    CheckRecycleBitmapMediaSession,
    changeStartPagePatch,
    FixVerticalScroll,
    AutoplayControl,
    DisableContinueWatchingPrompt,
    PlaylistPatch,
    PlaylistPanelButton,
    SleepTimerButton,
    PictureinPictureButton,
    VideoBookmarks,
    FullscreenPlaylistPanel,
    CommandRouterHook,
    LiveStreamCalendar,
    LoadVideoHook,
    VideoEffects,
    DisableDRCAudio,
    GlassMenus,
    GlassTopBar,
    DisableFullscreenGestures,
    ChangeFormFactor,
    ForceAnimations,
    FeedCardLayout,
    ActionBarMenuHook,
    Snackbar,
    RestoreOldVideoActionBar,
    HidePlayerOverlayButtons,
    GlassPlayerControlButtons,
    RestoreOldCast,
    DisableHapticFeedback,
    DisablePlayerPopupPanels,
    BypassLinkRedirects,
    OpenLinksExternally,
    DisablePostHistory,
    SpoofDeviceDimensions,
    SpoofVideoStreams,
    channelWhitelistPatch,
    HideEndScreenSuggestedVideo,
    CustomPlayerOverlayOpacity,
    DisableLayoutUpdates,
    PlaybackBuffer,
    RememberLiveStreamPosition,
    ForceFullscreenLandscape,
    AiSList,
    HideHorizontalShelves,
    UngroupNotifications,
    ChangePipActions,
    OpenPostImagesFullscreen,
    HideUpdateScreen,
    FixAccessibility,
    FixGuideCache,
    FixLithoLayoutLoop,
    FixBackToExitGesture,
    KeyboardShortcuts,
    MediaNotificationControls,
    CommentSearch,
    LoopCount,
    FixPagePadding,
    CopyText,
    DailyLimit,
    ForceSystemLanguage,
    HideRelatedVideos,
    ForceRenderNext,
    // make sure settingsHook at end to build preferences
    SettingsHook,
    FeatureOverride
)
