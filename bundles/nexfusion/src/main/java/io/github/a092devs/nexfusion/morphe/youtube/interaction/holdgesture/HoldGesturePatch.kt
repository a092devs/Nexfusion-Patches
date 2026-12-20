package io.github.a092devs.nexfusion.morphe.youtube.interaction.holdgesture

import android.view.LayoutInflater
import android.view.ViewGroup
import app.morphe.extension.youtube.holdgesture.HoldGestureController
import app.morphe.extension.youtube.settings.preference.HoldGestureLauncherActionsPreference
import app.morphe.extension.youtube.settings.preference.HoldGestureSwitchPreference
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.youtube.layout.sponsorblock.controlsOverlayFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.morphe.youtube.video.speed.custom.CustomPlaybackSpeed
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private object TapAndHoldSpeedFingerprint : Fingerprint(
    name = "run",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Landroid/os/Handler;"),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, smali = "Landroid/os/Handler;->removeCallbacks(Ljava/lang/Runnable;)V"),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = listOf(), returnType = "Z"),
        opcode(Opcode.IF_EQZ),
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, type = "Z"),
        opcode(Opcode.IF_NEZ),
        opcode(Opcode.IGET_OBJECT),
        literal(2.0f),
    ),
)

private val alreadyPlayingFasterFieldRef = findFieldDirect {
    TapAndHoldSpeedFingerprint.instructionMatches[4].instruction.fieldRef!!
}

val HoldGesture = patch(
    name = "Hold gesture",
    description = "Adds options to change the playback speed, to keep it and to run actions by dragging after tapping and holding the video player.",
    use = false,
) {
    dependsOn(
        VideoInformationPatch,
        PlayerTypeHook,
        CustomPlaybackSpeed,
    )

    PreferenceScreen.SWIPE_CONTROLS.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_hold_gesture_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference(
                    key = "morphe_hold_gesture",
                    summary = true,
                    tag = HoldGestureSwitchPreference::class.java,
                ),
                SwitchPreference(
                    "morphe_hold_gesture_haptic_feedback",
                    titleKey = "morphe_haptic_feedback_title",
                    summary = true,
                ),
                PreferenceCategory(
                    key = "morphe_hold_gesture_speed_category",
                    titleKey = "morphe_swipe_zone_label_speed",
                    sorting = Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_hold_gesture_speed_swipe", summary = true),
                        ListPreference("morphe_hold_gesture_speed_step", titleKey = "morphe_speed_step_title"),
                        ListPreference("morphe_hold_gesture_speed_sensitivity"),
                        TextPreference("morphe_hold_gesture_speed_min", inputType = InputType.NUMBER_DECIMAL),
                        TextPreference("morphe_hold_gesture_speed_max", inputType = InputType.NUMBER_DECIMAL),
                    )
                ),
                PreferenceCategory(
                    key = "morphe_hold_gesture_lock_category",
                    sorting = Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_hold_gesture_lock", summary = true),
                        SwitchPreference("morphe_hold_gesture_lock_badge_always", summary = true),
                        SwitchPreference("morphe_hold_gesture_unlock_on_video_change", summary = true),
                    )
                ),
                PreferenceCategory(
                    key = "morphe_hold_gesture_launcher_category",
                    sorting = Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_hold_gesture_launcher", summary = true),
                        NonInteractivePreference(
                            "morphe_hold_gesture_launcher_actions",
                            summaryKey = null,
                            tag = HoldGestureLauncherActionsPreference::class.java,
                            selectable = true,
                        ),
                    )
                ),
            ),
        ),
    )

    runCatching {
        val fasterField = ::alreadyPlayingFasterFieldRef.field.apply { isAccessible = true }
        val receiverClass = fasterField.declaringClass
        TapAndHoldSpeedFingerprint.hookMethod {
            before { param ->
                val thiz = param.thisObject ?: return@before
                val target = if (receiverClass.isInstance(thiz)) {
                    thiz
                } else {
                    thiz.javaClass.declaredFields.firstNotNullOfOrNull { f ->
                        if (receiverClass.isAssignableFrom(f.type)) {
                            f.isAccessible = true
                            f.get(thiz)
                        } else null
                    }
                } ?: return@before
                val isFaster = runCatching { fasterField.getBoolean(target) }.getOrDefault(false)
                if (!isFaster && HoldGestureController.onTapAndHold()) {
                    param.result = null
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "HoldGesture: TapAndHoldSpeedFingerprint skipped" }
    }

    runCatching {
        val inflate = LayoutInflater::class.java.getMethod(
            "inflate",
            Int::class.javaPrimitiveType,
            ViewGroup::class.java,
        )
        ::controlsOverlayFingerprint.hookMethod(
            scopedHook(inflate) {
                after { param ->
                    val vg = param.result as? ViewGroup ?: return@after
                    HoldGestureController.initialize(vg)
                }
            },
        )
    }.onFailure {
        PatcherLog.info(it) { "HoldGesture: controlsOverlayFingerprint skipped" }
    }
}
