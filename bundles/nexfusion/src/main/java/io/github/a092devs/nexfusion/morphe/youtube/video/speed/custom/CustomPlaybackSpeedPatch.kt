package io.github.a092devs.nexfusion.morphe.youtube.video.speed.custom

import app.morphe.extension.youtube.patches.components.PlaybackSpeedMenuFilter
import app.morphe.extension.youtube.patches.playback.speed.CustomPlaybackSpeedPatch
import app.morphe.extension.youtube.patches.playback.speed.CustomPlaybackSpeedPatch.customPlaybackSpeeds
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.invokeOriginalMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableStringOverride
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_34_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_02_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_12_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.recyclerviewtree.addRecyclerViewTreeHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.recyclerviewtree.recyclerViewTreeHook
import io.github.a092devs.nexfusion.morphe.youtube.shared.SpeedLimiterFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.shared.SpeedLimiterParentFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.video.speed.settingsMenuVideoSpeedGroup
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
    )
)

private val tapAndHoldEnabledCheckMethod = findMethodDirect {
    TapAndHoldSpeedFingerprint.instructionMatches[2].instruction.methodRef!!
}

private val tapAndHoldSetSpeedMethod = findMethodDirect {
    TapAndHoldSpeedFingerprint().invokes.firstOrNull { it.paramTypeNames == listOf("float") }
        ?: TapAndHoldSpeedFingerprint()
}

val CustomPlaybackSpeed = patch(
    description = "Adds custom playback speed options.",
) {
    dependsOn(
        LithoFilter, recyclerViewTreeHook
    )

    settingsMenuVideoSpeedGroup.addAll(
        listOf(
            SwitchPreference("morphe_custom_speed_menu"),
            // SwitchPreference("morphe_restore_old_speed_menu"),
            SwitchPreference("morphe_enable_playback_audio_pitch_controls"),
            SwitchPreference("morphe_playback_audio_time_stretching", summary = true),
            TextPreference(
                "morphe_custom_playback_speeds",
                inputType = InputType.TEXT_MULTI_LINE
            ),
            TextPreference("morphe_speed_tap_and_hold", inputType = InputType.NUMBER_DECIMAL),
        )
    )

    // Override the min/max speeds that can be used.
    setOf(
        SpeedLimiterFingerprint,
        SpeedLimiterParentFingerprint
    ).forEach { fingerprint ->
        fingerprint.hookMethod(scopedHook(::clampFloatFingerprint.member) {
            before {
                if (it.args[1] == 0.25f && it.args[2] == 4.0f){
                    it.args[1] = 0.0f
                    it.args[2] = 8.0f
                }
            }
        })
    }

    // Turn off client side flag that use server provided min/max speeds.
    if (is_20_34_or_greater) {
        ServerSideMaxSpeedFeatureFlagFingerprint.hookMethod(XC_MethodReplacement.returnConstant(false))
    }

    if (is_21_02_or_greater && !is_21_12_or_greater) {
        insertLiteralOverride(45731126L, CustomPlaybackSpeedPatch::useNewFlyoutMenu)
    }

    // region Force old playback speed.

    // Replace the speeds float array with custom speeds.

    ::speedArrayGeneratorFingerprint.hookMethod {
        val source = ::speedsFloatArrayField.field.get(null) as FloatArray
        val chunkSize = source.size
        before {
            /*
            * The method hardcoded array length (determined during compilation/obfuscation)
            * to iterate through the playback speed float values in PlayerConfigModel.
            * To bypass this constraint,
            * We divide the custom speeds into chunks matching the original array's size,
            * repeatedly populate the original static float array,
            * Invoke the original method for each chunk to transform raw floats into the expected Model objects.
            * */
            val result = customPlaybackSpeeds.asIterable().chunked(chunkSize).map { chunk ->
                chunk.forEachIndexed { index, value -> source[index] = value }
                (it.invokeOriginalMethod() as Array<*>)
            }.flatMap { it.asIterable() }

            val arr = java.lang.reflect.Array.newInstance(result.first()!!.javaClass, result.size)
            result.forEachIndexed { i, v -> java.lang.reflect.Array.set(arr, i, v) }

            it.result = arr
        }
    }

    // Fix restore old playback speed menu.
    // TODO

    // endregion

    // Close the unpatched playback dialog and show the custom speeds.
    addRecyclerViewTreeHook.add { CustomPlaybackSpeedPatch.onFlyoutMenuCreate(it) }

    // Required to check if the playback speed menu is currently shown.
    addLithoFilter(PlaybackSpeedMenuFilter())

    // Custom tap and hold 2x speed.
    runCatching {
        TapAndHoldSpeedFingerprint.hookMethod(scopedHook(::tapAndHoldEnabledCheckMethod.member) {
            after { param ->
                val orig = param.result as? Boolean ?: return@after
                param.result = CustomPlaybackSpeedPatch.disableTapAndHoldSpeed(orig)
            }
        })
        val setSpeed = ::tapAndHoldSetSpeedMethod.method
        if (setSpeed.parameterTypes.size == 1 && setSpeed.parameterTypes[0] == Float::class.javaPrimitiveType) {
            TapAndHoldSpeedFingerprint.hookMethod(scopedHook(setSpeed) {
                before { param ->
                    val speed = param.args.getOrNull(0) as? Float ?: return@before
                    if (speed == 2.0f) {
                        param.args[0] = CustomPlaybackSpeedPatch.getTapAndHoldSpeed()
                    }
                }
            })
        }
    }

    hookSpannableStringOverride(CustomPlaybackSpeedPatch::onSeekEduOverlayLoaded)

    runCatching {
        PlaybackSpeedItemSpeedFingerprint.hookMethod {
            before { param ->
                val speed = param.args.getOrNull(1) as? Float ?: return@before
                CustomPlaybackSpeedPatch.setPlaybackSpeedItemSpeed(speed)
            }
        }
    }

    runCatching {
        val textField = ::playbackSpeedItemTextField.field.apply { isAccessible = true }
        PlaybackSpeedItemTextFingerprint.hookMethod {
            after { param ->
                val obj = param.thisObject ?: return@after
                val text = textField.get(obj) as? String ?: return@after
                val updated = CustomPlaybackSpeedPatch.getPlaybackSpeedItemText(text)
                if (updated != text) {
                    textField.set(obj, updated)
                }
            }
        }
    }

    runCatching {
        val firstField = ::firstOverlayLayerField.field.apply { isAccessible = true }
        val secondField = ::secondOverlayLayerField.field.apply { isAccessible = true }
        AddPlayerOverlaysFingerprint.hookMethod(
            scopedHook(org.luckypray.dexkit.wrap.DexMethod("Ljava/util/Set;->contains(Ljava/lang/Object;)Z").toMember()) {
                before { param ->
                    val set = param.thisObject as? Set<*> ?: return@before
                    val key = param.args.getOrNull(0) ?: return@before
                    val layout = outerParam.thisObject ?: return@before
                    val first = firstField.get(layout) as? Map<*, *>
                    val second = secondField.get(layout) as? Map<*, *>
                    param.result = CustomPlaybackSpeedPatch.containsOverlay(set, key, first, second)
                }
            }
        )
    }

    runCatching {
        AudioOffloadEnabledFingerprint.hookMethod {
            after { param ->
                val enabled = param.result as? Boolean ?: return@after
                param.result = CustomPlaybackSpeedPatch.disableAudioOffload(enabled)
            }
        }
    }
}


