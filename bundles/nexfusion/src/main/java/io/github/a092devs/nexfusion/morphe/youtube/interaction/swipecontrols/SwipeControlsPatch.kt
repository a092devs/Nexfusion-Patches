package io.github.a092devs.nexfusion.morphe.youtube.interaction.swipecontrols

import android.view.View
import app.morphe.extension.shared.settings.preference.ColorPickerWithOpacitySliderPreference
import app.morphe.extension.shared.settings.preference.SeekBarPreference
import app.morphe.extension.youtube.settings.preference.SwipeVolumeStepsPreference
import app.morphe.extension.youtube.settings.preference.SwipeZonePreference
import app.morphe.extension.youtube.swipecontrols.SwipeControlsHostActivity
import app.morphe.extension.youtube.swipecontrols.controller.SwipeSeekController
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_34_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.audio.soundBoostPatch
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.patch

val SwipeControls = patch(
    name = "Swipe controls",
    description = "Adds options to enable and configure volume and brightness swipe controls.",
    use = false,
) {
    dependsOn(
        PlayerTypeHook,
        VideoInformationPatch,
        soundBoostPatch,
        VersionCheck
    )

//    if (!is_20_34_or_greater) {
//        PreferenceScreen.SWIPE_CONTROLS.addPreferences(
//            SwitchPreference("morphe_swipe_change_video", summary = true)
//        )
//    }

    PreferenceScreen.SWIPE_CONTROLS.addPreferences(
        PreferenceCategory(
            key = "morphe_swipe_zones_category",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                ListPreference(
                    "morphe_swipe_left_zone",
                    entriesKey = "morphe_swipe_zone_action_entries",
                    entryValuesKey = "morphe_swipe_zone_action_entry_values"
                ),
                ListPreference(
                    "morphe_swipe_right_zone",
                    entriesKey = "morphe_swipe_zone_action_entries",
                    entryValuesKey = "morphe_swipe_zone_action_entry_values"
                ),
                ListPreference(
                    "morphe_swipe_top_zone",
                    entriesKey = "morphe_swipe_zone_action_entries",
                    entryValuesKey = "morphe_swipe_zone_action_entry_values"
                ),
                NonInteractivePreference(
                    key = "morphe_swipe_zone_width",
                    tag = SeekBarPreference::class.java,
                    selectable = true,
                ),
                NonInteractivePreference(
                    key = "morphe_swipe_speed_zone_height",
                    tag = SeekBarPreference::class.java,
                    selectable = true,
                ),
                NonInteractivePreference(
                    key = "morphe_swipe_zone_preview",
                    summaryKey = null,
                    tag = SwipeZonePreference::class.java,
                ),
            )
        ),
        PreferenceCategory(
            key = "morphe_swipe_seek_category",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_swipe_seek", summary = true),
                NonInteractivePreference(
                    key = "morphe_swipe_seek_sensitivity",
                    tag = SeekBarPreference::class.java,
                    selectable = true,
                ),
            )
        ),
        PreferenceCategory(
            key = "morphe_swipe_brightness_category",
            titleKey = "morphe_swipe_zone_label_brightness",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                NonInteractivePreference(
                    key = "morphe_swipe_brightness_sensitivity",
                    tag = SeekBarPreference::class.java,
                    selectable = true,
                ),
                SwitchPreference("morphe_swipe_save_and_restore_brightness", summary = true),
                SwitchPreference("morphe_swipe_lowest_value_enable_auto_brightness", summary = true),
            )
        ),
        PreferenceCategory(
            key = "morphe_swipe_volume_category",
            titleKey = "morphe_swipe_zone_label_volume",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                NonInteractivePreference(
                    key = "morphe_swipe_volume_distance",
                    tag = SeekBarPreference::class.java,
                    selectable = true,
                ),
                ListPreference(
                    "morphe_swipe_volume_steps",
                    tag = SwipeVolumeStepsPreference::class.java
                ),
                SwitchPreference("morphe_volume_boost", summary = true),
            )
        ),
        PreferenceCategory(
            key = "morphe_swipe_speed_category",
            titleKey = "morphe_swipe_zone_label_speed",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                NonInteractivePreference(
                    key = "morphe_swipe_speed_sensitivity",
                    tag = SeekBarPreference::class.java,
                    selectable = true,
                ),
                ListPreference("morphe_swipe_speed_step", titleKey = "morphe_speed_step_title"),
            )
        ),
        PreferenceCategory(
            key = "morphe_swipe_behavior_category",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_swipe_ignore_when_locked", summary = true),
                SwitchPreference("morphe_swipe_press_to_engage", summary = true),
                SwitchPreference("morphe_swipe_haptic_feedback", titleKey = "morphe_haptic_feedback_title", summary = true),
                TextPreference("morphe_swipe_threshold", inputType = InputType.NUMBER),
            )
        ),
        PreferenceCategory(
            key = "morphe_swipe_overlay_category",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                ListPreference("morphe_swipe_overlay_style"),
                NonInteractivePreference(
                    key = "morphe_swipe_overlay_background_opacity",
                    summaryKey = "morphe_opacity_summary",
                    tag = SeekBarPreference::class.java,
                    selectable = true,
                ),
                TextPreference("morphe_swipe_overlay_progress_brightness_color",
                    tag = ColorPickerWithOpacitySliderPreference::class.java,
                    inputType = InputType.TEXT_CAP_CHARACTERS),
                TextPreference("morphe_swipe_overlay_progress_volume_color",
                    tag = ColorPickerWithOpacitySliderPreference::class.java,
                    inputType = InputType.TEXT_CAP_CHARACTERS),
                TextPreference("morphe_swipe_overlay_progress_speed_color",
                    tag = ColorPickerWithOpacitySliderPreference::class.java,
                    inputType = InputType.TEXT_CAP_CHARACTERS),
                NonInteractivePreference(
                    key = "morphe_swipe_text_overlay_size",
                    tag = SeekBarPreference::class.java,
                    selectable = true,
                ),
                TextPreference("morphe_swipe_overlay_timeout", inputType = InputType.NUMBER),
            )
        ),
    )

    runCatching {
        val mainCls = io.github.a092devs.nexfusion.morphe.youtube.shared.mainActivityClass.let { prop ->
            dexkit.getClassDirectOrNull("main_activity_class") {
                findClass {
                    matcher {
                        className(".MainActivity", org.luckypray.dexkit.query.enums.StringMatchType.EndsWith)
                    }
                }.first()
            }?.getInstance(classLoader) ?: classLoader.loadClass("com.google.android.apps.youtube.app.watchwhile.MainActivity")
        }
        val hosts = java.util.Collections.synchronizedMap(java.util.WeakHashMap<android.app.Activity, SwipeControlsHostActivity>())

        io.github.a092devs.nexfusion.compat.XposedBridge.hookAllMethods(mainCls, "onCreate", object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val act = param.thisObject as? android.app.Activity ?: return
                if (!hosts.containsKey(act)) {
                    hosts[act] = SwipeControlsHostActivity.attachRuntimeHost(act)
                }
            }
        })
        io.github.a092devs.nexfusion.compat.XposedBridge.hookAllMethods(mainCls, "onStart", object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val act = param.thisObject as? android.app.Activity ?: return
                hosts[act]?.onHostStart()
            }
        })
        io.github.a092devs.nexfusion.compat.XposedBridge.hookAllMethods(mainCls, "onStop", object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                val act = param.thisObject as? android.app.Activity ?: return
                hosts[act]?.onHostStop()
            }
        })
        io.github.a092devs.nexfusion.compat.XposedBridge.hookAllMethods(mainCls, "onDestroy", object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val act = param.thisObject as? android.app.Activity ?: return
                hosts.remove(act)?.onHostDestroy()
            }
        })
        io.github.a092devs.nexfusion.compat.XposedBridge.hookAllMethods(mainCls, "dispatchTouchEvent", object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                val act = param.thisObject as? android.app.Activity ?: return
                val ev = param.args.firstOrNull() as? android.view.MotionEvent ?: return
                if (hosts[act]?.onHostDispatchTouchEvent(ev) == true) {
                    param.result = true
                }
            }
        })
        io.github.a092devs.nexfusion.compat.XposedBridge.hookAllMethods(mainCls, "dispatchKeyEvent", object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                val act = param.thisObject as? android.app.Activity ?: return
                val ev = param.args.firstOrNull() as? android.view.KeyEvent ?: return
                if (hosts[act]?.onHostDispatchKeyEvent(ev) == true) {
                    param.result = true
                }
            }
        })
    }

    if (!is_20_34_or_greater) {
        insertLiteralOverride(45631116L, SwipeControlsHostActivity::allowSwipeChangeVideo)
    }

    PlayerOverlayContainerFingerprint.hookMethod {
        val overlayNameField = ::PlayerOverlayNameField.field
        before {
            val overlayName = overlayNameField.get(it.thisObject) as String?
            SwipeControlsHostActivity.setPlayerOverlay(it.thisObject as View, overlayName)
        }
    }

    runCatching {
        val controllerField = ::slideSeekbarControllerField.field.apply { isAccessible = true }
        val scrubStateField = ::slideSeekbarScrubStateField.field.apply { isAccessible = true }
        val timeBarField = ::slideSeekbarTimeBarField.field.apply { isAccessible = true }
        val pointField = ::scrubStatePointField.field.apply { isAccessible = true }
        val rectField = ::scrubStateRectField.field.apply { isAccessible = true }
        val updatePointMethod = SeekbarUpdatePointFingerprint.method.apply { isAccessible = true }
        val getBoundsMethod = ::timeBarGetBoundsMethod.method.apply { isAccessible = true }
        val getScrubTimeMethod = ::timeBarGetScrubTimeMethod.method.apply { isAccessible = true }
        val startScrubMethod = TimeBarStartScrubFingerprint.method.apply { isAccessible = true }
        val moveScrubMethod = TimeBarMoveScrubFingerprint.method.apply { isAccessible = true }
        val completeScrubMethod = TimeBarCompleteScrubFingerprint.method.apply { isAccessible = true }

        SlideSeekbarHandlerConstructorFingerprint.hookMethod {
            after { param ->
                val handler = param.thisObject ?: return@after
                SwipeSeekController.setScrubber(
                    object : app.morphe.extension.youtube.swipecontrols.controller.SeekbarScrubber {
                        override fun patch_startScrub(): Int {
                            val controller = controllerField.get(handler)
                            val scrubState = scrubStateField.get(controller)
                            val timeBar = timeBarField.get(scrubState)
                            val rect = rectField.get(scrubState)
                            getBoundsMethod.invoke(timeBar, rect)
                            updatePointMethod.invoke(scrubState)
                            val point = pointField.get(scrubState) as android.graphics.Point
                            val x = point.x
                            startScrubMethod.invoke(timeBar, x)
                            return x
                        }

                        override fun patch_moveScrub(x: Int): Long {
                            val controller = controllerField.get(handler)
                            val scrubState = scrubStateField.get(controller)
                            val timeBar = timeBarField.get(scrubState)
                            moveScrubMethod.invoke(timeBar, x)
                            return (getScrubTimeMethod.invoke(timeBar) as? Long) ?: 0L
                        }

                        override fun patch_completeScrub(x: Int) {
                            val controller = controllerField.get(handler)
                            val scrubState = scrubStateField.get(controller)
                            val timeBar = timeBarField.get(scrubState)
                            completeScrubMethod.invoke(timeBar, x)
                        }
                    },
                )
            }
        }
    }
}

private object SlideSeekbarHandlerConstructorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    filters = listOf(
        resourceLiteral(ResourceType.DIMEN, "seek_easy_horizontal_touch_offset_to_start_scrubbing"),
    ),
)

private object SlideSeekbarGetViewControllerFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/view/View;", "F"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", location = MatchAfterWithin(10)),
        fieldAccess(opcode = Opcode.IGET_OBJECT, location = MatchAfterWithin(10)),
        literal(124587, location = MatchAfterWithin(20)),
        fieldAccess(opcode = Opcode.IGET_OBJECT, location = MatchAfterWithin(10)),
        literal(67108864),
    ),
)

private object SeekbarUpdatePointFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf(),
    returnType = "V",
    filters = listOf(
        fieldAccess(definingClass = "this", type = "Landroid/graphics/Point;"),
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Landroid/graphics/Rect;", location = MatchAfterWithin(5)),
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Landroid/graphics/Rect;", location = MatchAfterWithin(5)),
    ),
)

private object SlideSeekbarStartScrubFingerprint : Fingerprint(
    classFingerprint = SlideSeekbarHandlerConstructorFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf("Landroid/view/View;", "Landroid/view/MotionEvent;"),
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_INTERFACE, parameters = listOf("Landroid/graphics/Rect;"), returnType = "V"),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = listOf(), returnType = "V", location = MatchAfterWithin(6)),
        methodCall(opcode = Opcode.INVOKE_INTERFACE, parameters = listOf(), returnType = "J", location = MatchAfterWithin(8)),
    ),
)

private object TimeBarStartScrubFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("I"),
    filters = listOf(string("maybeStartScrub")),
)

private object TimeBarMoveScrubFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("I"),
    filters = listOf(string("maybeMoveScrub")),
)

private object TimeBarCompleteScrubFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("I"),
    filters = listOf(string("maybeCompleteScrub")),
)

private val slideSeekbarControllerField = findFieldDirect {
    SlideSeekbarGetViewControllerFingerprint.instructionMatches[0].instruction.fieldRef!!
}

private val slideSeekbarScrubStateField = findFieldDirect {
    SlideSeekbarGetViewControllerFingerprint.instructionMatches[1].instruction.fieldRef!!
}

private val slideSeekbarTimeBarField = findFieldDirect {
    SlideSeekbarGetViewControllerFingerprint.instructionMatches[3].instruction.fieldRef!!
}

private val scrubStatePointField = findFieldDirect {
    SeekbarUpdatePointFingerprint.instructionMatches[0].instruction.fieldRef!!
}

private val scrubStateRectField = findFieldDirect {
    SeekbarUpdatePointFingerprint.instructionMatches[2].instruction.fieldRef!!
}

private val timeBarGetBoundsMethod = findMethodDirect {
    SlideSeekbarStartScrubFingerprint.instructionMatches[0].instruction.methodRef!!
}

private val timeBarGetScrubTimeMethod = findMethodDirect {
    SlideSeekbarStartScrubFingerprint.instructionMatches[2].instruction.methodRef!!
}
