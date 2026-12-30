package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.shorts

import android.view.View
import app.morphe.extension.shared.Logger
import app.morphe.extension.shared.ResourceUtils.getDimenIdentifier
import app.morphe.extension.shared.ResourceUtils.getIdIdentifier
import app.morphe.extension.youtube.patches.components.ShortsFilter
import com.google.protobuf.MessageLite
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.navigation.NavigationBar
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.addBrowseIdHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.engagement.EngagementPanelHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.observer.LayoutReloadObserver
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_49_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_51_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_05_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_19_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_23_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_42_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_51_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.proto.elementProtoParserHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import org.luckypray.dexkit.wrap.DexMethod

private object ReelSequenceControllerClassFingerprint : Fingerprint(
    filters = listOf(string("Request is already in flight"))
)

private object ReelWatchFragmentInitPlaybackFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        string("r_fs"),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = listOf("Ljava/lang/String;"),
            returnType = "V",
            location = MatchAfterWithin(3)
        )
    )
)

private val reelWatchInitPlaybackCalledMethod = findMethodDirect {
    ReelWatchFragmentInitPlaybackFingerprint.instructionMatches.last().instruction.methodRef!!
}

private object ReelSequenceResponseFingerprint : Fingerprint(
    classFingerprint = ReelSequenceControllerClassFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        methodCall(definingClass = "Ljava/util/Iterator;", name = "hasNext"),
        methodCall(definingClass = "Ljava/util/concurrent/Executor;", name = "execute"),
    )
)

private object ReelSequenceResponseLegacyFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(
        "L",
        "J",
        $$"Lcom/google/android/libraries/youtube/reel/internal/pager/ReelSequenceController$PendingContinuation;"
    ),
    filters = listOf(
        methodCall(definingClass = "Ljava/util/Iterator;", name = "hasNext"),
        methodCall(definingClass = "Ljava/util/concurrent/Executor;", name = "execute"),
    )
)

val HideShortsComponents = patch(
    name = "Hide Shorts components",
    description = "Adds options to hide components related to Shorts.",
    use = false,
) {
    dependsOn(
        EngagementPanelHook,
        LayoutReloadObserver,
        LithoFilter,
        NavigationBar,
        elementProtoParserHookPatch,
        VersionCheck
    )

    if (is_20_49_or_greater) {
        PreferenceScreen.addShortsPlayerPreferences(
            SwitchPreference("morphe_disable_shorts_horizontal_swiping"),
            SwitchPreference("morphe_disable_shorts_vertical_swiping"),
            SwitchPreference("morphe_hide_shorts_live_streams", titleKey = "morphe_hide_live_streams_title"),
            SwitchPreference("morphe_hide_shorts_posts"),
        )
    } else {
        PreferenceScreen.addShortsPlayerPreferences(
            SwitchPreference("morphe_disable_shorts_vertical_swiping"),
        )
    }

    PreferenceScreen.addShortsPlayerPreferences(
        // Shorts player components.
        // Ideally each group should be ordered similar to how they appear in the UI

        // Vertical row of buttons on right side of the screen.
        // Like fountain may no longer be used by YT anymore.
        //SwitchPreference("morphe_hide_shorts_like_fountain"),
        SwitchPreference("morphe_disable_shorts_double_tap_to_like"),
        SwitchPreference("morphe_hide_shorts_like_button", titleKey = "morphe_hide_like_button_title"),
        SwitchPreference("morphe_hide_shorts_comments_button", titleKey = "morphe_hide_comments_button_title"),
        SwitchPreference("morphe_hide_shorts_save_button", titleKey = "morphe_hide_save_button_title"),
        SwitchPreference("morphe_hide_shorts_share_button", titleKey = "morphe_hide_share_button_title"),
        SwitchPreference("morphe_hide_shorts_remix_button", titleKey = "morphe_hide_remix_button_title"),
//                SwitchPreference("morphe_hide_shorts_sound_button"),

        // Upper and middle area of the player.
        SwitchPreference("morphe_hide_shorts_header", summary = true),
        SwitchPreference("morphe_hide_shorts_join_button", titleKey = "morphe_hide_join_button_title"),
        SwitchPreference("morphe_hide_shorts_subscribe_button", titleKey = "morphe_hide_subscribe_button_title"),
        SwitchPreference("morphe_hide_shorts_gesture_hints"),
        SwitchPreference("morphe_hide_shorts_paused_overlay_buttons"),

        // Suggested actions.
        SwitchPreference("morphe_hide_shorts_preview_comment", titleKey = "morphe_hide_comments_preview_comment_title"),
        SwitchPreference("morphe_hide_shorts_save_sound_button"),
        SwitchPreference("morphe_hide_shorts_use_sound_button"),
        SwitchPreference("morphe_hide_shorts_use_template_button"),
        SwitchPreference("morphe_hide_shorts_upcoming_button"),
        SwitchPreference("morphe_hide_shorts_effect_button"),
        SwitchPreference("morphe_hide_shorts_green_screen_button"),
        SwitchPreference("morphe_hide_shorts_hashtag_button"),
        SwitchPreference("morphe_hide_shorts_new_posts_button"),
        SwitchPreference("morphe_hide_shorts_shop_button", titleKey = "morphe_hide_shop_button_title"),
        SwitchPreference("morphe_hide_shorts_tagged_products"),
        SwitchPreference("morphe_hide_shorts_search_suggestions"),
        SwitchPreference("morphe_hide_shorts_super_thanks_button"),

        // Bottom of the screen.
        SwitchPreference("morphe_hide_shorts_ai_button"),
        SwitchPreference("morphe_hide_shorts_auto_dubbed_label"),
        SwitchPreference("morphe_hide_shorts_location_label"),
        SwitchPreference("morphe_hide_shorts_channel_bar", titleKey = "morphe_hide_channel_bar_title"),
        SwitchPreference("morphe_hide_shorts_info_panel"),
        SwitchPreference("morphe_hide_shorts_full_video_link_label"),
        SwitchPreference("morphe_hide_shorts_video_title", titleKey = "morphe_hide_video_title_title"),
        SwitchPreference("morphe_hide_shorts_sound_metadata_label"),
//                SwitchPreference("morphe_hide_shorts_navigation_bar", titleKey = "morphe_hide_navigation_bar_title"),
    )

    PreferenceScreen.SHORTS.addPreferences(
        PreferenceCategory(
            titleKey = "morphe_hide_shorts_category_title",
            preferences = setOf(
                SwitchPreference("morphe_hide_shorts_channel", titleKey = "morphe_hide_in_channel_page_title"),
                SwitchPreference("morphe_hide_shorts_home"),
                SwitchPreference("morphe_hide_shorts_search", titleKey = "morphe_hide_in_search_results_title"),
                SwitchPreference("morphe_hide_shorts_subscriptions"),
                SwitchPreference("morphe_hide_shorts_video_description"),
                SwitchPreference("morphe_hide_shorts_history", titleKey = "morphe_hide_in_watch_history_title"),
                SwitchPreference("morphe_hide_shorts_notifications"),
            )
        )
    )

    addLithoFilter(ShortsFilter())
    addBrowseIdHook(ShortsFilter::setBrowseId)
    hookElement(ShortsFilter::hidePlayerOverlayComponents)
    if (is_21_19_or_greater) {
        hookElement(ShortsFilter::hideTopBarButtons)
    }

    runCatching {
        ShortsBottomBarContainerHeightFingerprint.hookMethod(
            io.github.a092devs.nexfusion.scopedHook(View::class.java.getDeclaredMethod("getHeight")) {
                after { param ->
                    val height = param.result as? Int ?: return@after
                    param.result = ShortsFilter.getNavigationBarHeight(height)
                }
            }
        )
    }

    if (is_20_51_or_greater) {
        runCatching {
            val emptyBarId = getIdIdentifier("reel_bottom_action_bar_container")
            if (emptyBarId != 0) {
                ShortsBottomBarContainerFingerprint.hookMethod {
                    after { param ->
                        val view = param.args.getOrNull(0) as? View ?: return@after
                        view.findViewById<View>(emptyBarId)?.let(ShortsFilter::hideEmptyBottomActionBar)
                    }
                }
            }
        }
    }

    runCatching {
        val configField = ::reelWatchConfigField.field.apply { isAccessible = true }
        val convertMethod = ::navBarModeConvertMethod.method
        ShortsNavigationBarModeFingerprint.hookMethod(
            io.github.a092devs.nexfusion.scopedHook(convertMethod) {
                before {
                    val config = outerParam.thisObject?.let { obj -> configField.get(obj) } as? MessageLite
                    ShortsFilter.setReelWatchConfig(config)
                }
                after { param ->
                    val mode = param.result as? Int ?: return@after
                    param.result = ShortsFilter.getNavigationBarMode(mode)
                }
            }
        )
    }

    if (!is_21_05_or_greater) {
        runCatching {
            val soundDimenId = getDimenIdentifier("reel_player_right_pivot_v2_size")
            if (soundDimenId != 0) {
                DexMethod("Landroid/content/res/Resources;->getDimensionPixelSize(I)I").hookMethod {
                    after { param ->
                        if ((param.args.getOrNull(0) as? Int) == soundDimenId) {
                            param.result = ShortsFilter.getSoundButtonSize(param.result as Int)
                        }
                    }
                }
            }
        }
    }

    runCatching {
        ShortsPushNotificationReceivedFingerprint.hookMethod {
            before { param ->
                val notif = param.args.getOrNull(1) as? MessageLite ?: return@before
                if (ShortsFilter.hideShortsNotification(notif)) {
                    param.result = null
                }
            }
        }
    }

    runCatching {
        io.github.a092devs.nexfusion.morphe.youtube.misc.commandrouter.CommandRouterExecuteCommandFingerprint.hookMethod {
            before { param ->
                val cmd = param.args.getOrNull(0) as? MessageLite ?: return@before
                @Suppress("UNCHECKED_CAST")
                val ctx = param.args.getOrNull(1) as? Map<String, Any>
                if (ShortsFilter.delaySoundPage(cmd, ctx)) {
                    param.result = null
                }
            }
        }
    }

    runCatching {
        val touchCls = if (is_21_51_or_greater) {
            DoubleTapToLikeLogicFingerprint.method.declaringClass
        } else {
            DoubleTapToLikeLogicLegacyFingerprint.method.declaringClass
        }
        io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
            android.view.View::class.java,
            "dispatchTouchEvent",
            android.view.MotionEvent::class.java,
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val v = param.thisObject as? View ?: return
                    if (!touchCls.isInstance(v)) return
                    val ev = param.args.getOrNull(0) as? android.view.MotionEvent ?: return
                    if (ShortsFilter.onPlayerTouch(v, ev)) {
                        param.result = true
                    }
                }
            },
        )
    }

    // Disable vertical swiping and pull-to-refresh in Shorts ReelRecyclerView.
    runCatching {
        val reelRecyclerClass = runCatching {
            classLoader.loadClass("com.google.android.libraries.youtube.reel.internal.pager.ReelRecyclerView")
        }.getOrNull()
        val swipeRefreshClass = runCatching {
            classLoader.loadClass("androidx.swiperefreshlayout.widget.SwipeRefreshLayout")
        }.getOrNull()
        if (reelRecyclerClass != null && swipeRefreshClass != null) {
            io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
                swipeRefreshClass,
                "canChildScrollUp",
                object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!ShortsFilter.disablePullToRefresh()) return
                        val srl = param.thisObject as? android.view.ViewGroup ?: return
                        for (i in 0 until srl.childCount) {
                            if (reelRecyclerClass.isInstance(srl.getChildAt(i))) {
                                param.result = true
                                return
                            }
                        }
                    }
                }
            )
        }
        if (reelRecyclerClass != null) {
            val touchHook = object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val rv = param.thisObject as? View ?: return
                    if (!reelRecyclerClass.isInstance(rv)) return
                    if (!ShortsFilter.allowVerticalSwiping(true)) {
                        param.result = false
                    }
                }
            }
            io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
                reelRecyclerClass,
                "onInterceptTouchEvent",
                android.view.MotionEvent::class.java,
                touchHook
            )
        }
    }

    // Hide the Shorts header (both static header and element container opened from Home feed).
    runCatching {
        val headerId = getIdIdentifier("reel_static_header_group")
        if (headerId != 0) {
            ShortsStaticHeaderFingerprint.hookMethod(
                io.github.a092devs.nexfusion.scopedHook(
                    View::class.java.getDeclaredMethod("findViewById", Int::class.javaPrimitiveType)
                ) {
                    after { param ->
                        if ((param.args[0] as? Int) == headerId) {
                            param.result = ShortsFilter.hideShortsHeader(param.result as? View)
                        }
                    }
                }
            )
        }
    }
    runCatching {
        val topBarId = getIdIdentifier("elements_top_bar_container")
        if (topBarId != 0) {
            ShortsHeaderElementContainerFingerprint.hookMethod(
                io.github.a092devs.nexfusion.scopedHook(
                    View::class.java.getDeclaredMethod("findViewById", Int::class.javaPrimitiveType)
                ) {
                    after { param ->
                        if ((param.args[0] as? Int) == topBarId) {
                            (param.result as? View)?.let(ShortsFilter::hideShortsHeaderElement)
                        }
                    }
                }
            )
        }
    }

    if (is_20_49_or_greater) {
        runCatching {
            val responseFingerprint = if (is_21_23_or_greater) {
                ReelSequenceResponseFingerprint
            } else {
                ReelSequenceResponseLegacyFingerprint
            }
            val targetMethod = responseFingerprint.method
            val responseClass = targetMethod.parameterTypes.firstOrNull()
            val registryClass = runCatching {
                classLoader.loadClass("com.google.protobuf.ExtensionRegistryLite")
            }.getOrNull()
            val parseFromWithRegistry = if (responseClass != null && registryClass != null) {
                runCatching {
                    responseClass.getMethod("parseFrom", ByteArray::class.java, registryClass)
                }.getOrNull()
            } else null
            val parseFromSimple = responseClass?.let { cls ->
                runCatching { cls.getMethod("parseFrom", ByteArray::class.java) }.getOrNull()
            }
            val registry = registryClass?.let { cls ->
                runCatching { cls.getDeclaredMethod("getGeneratedRegistry").invoke(null) }.getOrNull()
            }

            targetMethod.hookMethod {
                before { param ->
                    val msg = param.args.firstOrNull() as? MessageLite ?: return@before
                    val bytes = ShortsFilter.filterSequenceResponse(msg) ?: return@before
                    val parsed = when {
                        parseFromWithRegistry != null && registry != null ->
                            parseFromWithRegistry.invoke(null, bytes, registry)
                        parseFromSimple != null ->
                            parseFromSimple.invoke(null, bytes)
                        else -> null
                    }
                    if (parsed != null) {
                        param.args[0] = parsed
                    }
                }
            }
        }.onFailure { Logger.printDebug { "HideShortsComponents: disable horizontal swiping unavailable: $it" } }
    }

    // Hide the navigation bar in Shorts (bottomBarContainer hooked in NavigationBarHookPatch).
    runCatching {
        ::reelWatchInitPlaybackCalledMethod.hookMethod {
            before { param ->
                ShortsFilter.hidePivotBar(param.args.getOrNull(0) as? String)
            }
        }
    }

    // region Disable experimental Shorts flags.

    // Flags might be present in earlier targets, but they are not found in 19.47.53.
    // If these flags are forced on, the experimental layout is still not used, and
    // it appears the features requires additional server side data to fully use.

    // Experimental Shorts player uses Android native buttons and not Litho,
    // and the layout is provided by the server.
    //
    // Since the buttons are native components and not Litho, it should be possible to
    // fix the RYD Shorts loading delay by asynchronously loading RYD and updating
    // the button text after RYD has loaded.
    // Skipped on 21.42+ where disabling the experimental Shorts player / RenderNext UI flags
    // causes Shorts to crash (ClassPropertiesConverter.nativeResolveStyle: FlexDirection must have an identifier value).
    if (!is_21_42_or_greater) {
        ShortsExperimentalPlayerFeatureFlagFingerprint.hookMethod(
            XC_MethodReplacement.returnConstant(
                false
            )
        )

        // Experimental UI renderer must also be disabled since it requires the
        // experimental Shorts player. If this is enabled but Shorts player
        // is disabled then the app crashes when the Shorts player is opened.
        RenderNextUIFeatureFlagFingerprint.hookMethod(XC_MethodReplacement.returnConstant(false))
    }
    // endregion

    // region Disable double-tap to like.

    if (is_21_51_or_greater) {
        DoubleTapToLikeLogicFingerprint.hookMethod {
            val tracedField = ::isTracedDoubleTapField.field
            val doubleTapField = ::isDoubleTapField.field
            before {
                if (!ShortsFilter.allowDoubleTapToLike(true)) {
                    tracedField.set(it.thisObject, null)
                    doubleTapField.set(it.thisObject, false)
                }
            }
        }
    } else {
        DoubleTapToLikeLogicLegacyFingerprint.hookMethod {
            val doubleTapField = ::isDoubleTapLegacyField.field
            before {
                val originalValue = doubleTapField.get(it.thisObject) as Boolean
                val newValue = ShortsFilter.allowDoubleTapToLike(originalValue)
                doubleTapField.set(it.thisObject, newValue)
            }
        }
    }

    // endregion


    // region Hide Shorts gesture hints.

    DexMethod("Landroid/view/ViewStub;->setInflatedId(I)V").hookMethod {
        val speedmaster_indicator_chip = getIdIdentifier("speedmaster_indicator_chip")
        val reel_speedmaster_edu_container = getIdIdentifier("reel_speedmaster_edu_container")
        after {
            val id = it.args[0]
            if (id == speedmaster_indicator_chip || id == reel_speedmaster_edu_container) {
                ShortsFilter.hideGestureHints(it.thisObject as View?)
            }
        }
    }

    // endregion
}
