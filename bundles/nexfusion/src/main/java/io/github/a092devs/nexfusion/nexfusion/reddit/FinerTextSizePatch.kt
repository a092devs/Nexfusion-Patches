package io.github.a092devs.nexfusion.nexfusion.reddit

import app.morphe.extension.reddit.patches.FinerTextSizePatch as ExtFinerTextSize
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.patch

private object TextSizeStepsFingerprint : Fingerprint(
    name = "<clinit>",
    returnType = "V",
    filters = listOf(
        literal(1.3f),
        literal(1.5f),
        literal(1.8f),
        literal(2.0f),
        opcode(Opcode.FILLED_NEW_ARRAY),
        fieldAccess(opcode = Opcode.SPUT_OBJECT, type = "Ljava/util/List;"),
    ),
)

private val textSizeStepsFieldRef = findFieldDirect {
    TextSizeStepsFingerprint.instructionMatches.last().instruction.fieldRef!!
}

/**
 * Ported from MorpheApp/morphe-patches#5605 (GPL-3.0).
 * Gives the "Increase text size" slider finer steps, from 85% to 200%.
 */
val FinerTextSize = patch(
    name = "Finer text size",
    description = "Adds an option to give the Increase text size slider finer steps, from 85% to 200%.",
    use = false,
) {
    val stepsField = runCatching { ::textSizeStepsFieldRef.field.apply { isAccessible = true } }.getOrNull()
        ?: return@patch

    fun updateSteps() {
        runCatching {
            val current = stepsField.get(null) as? List<*> ?: return@runCatching
            @Suppress("UNCHECKED_CAST")
            val updated = ExtFinerTextSize.getTextSizeSteps(current as List<Float>)
            if (updated !== current) {
                stepsField.set(null, updated)
            }
        }
    }

    // Update immediately if <clinit> already ran, and hook <clinit> if it runs later.
    updateSteps()
    TextSizeStepsFingerprint.memberOrNull?.let { clinit ->
        XposedBridge.hookMethod(
            clinit,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) = updateSteps()
            },
        )
    }
}
