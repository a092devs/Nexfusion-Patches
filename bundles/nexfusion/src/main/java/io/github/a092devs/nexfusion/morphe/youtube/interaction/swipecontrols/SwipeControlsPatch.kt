package io.github.a092devs.nexfusion.morphe.youtube.interaction.swipecontrols

import android.view.View
import app.morphe.extension.shared.settings.preference.ColorPickerWithOpacitySliderPreference
import app.morphe.extension.shared.settings.preference.SeekBarPreference
import app.morphe.extension.youtube.settings.preference.SwipeVolumeStepsPreference
import app.morphe.extension.youtube.settings.preference.SwipeZonePreference
import app.morphe.extension.youtube.swipecontrols.SwipeControlsHostActivity
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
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
}
