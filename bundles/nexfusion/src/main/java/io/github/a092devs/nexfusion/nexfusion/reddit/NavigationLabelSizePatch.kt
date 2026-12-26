// Ported from MorpheApp/morphe-patches and jkennethcarino/adobo (GPL-3.0).
// https://github.com/MorpheApp/morphe-patches
// https://github.com/jkennethcarino/adobo
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.reddit

import app.morphe.extension.reddit.patches.NavigationLabelSizePatch as ExtNavLabelSize
import app.morphe.extension.reddit.settings.Settings
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

internal object NavigationLabelStyleFingerprint : Fingerprint(
    definingClass = "Lcom/reddit/widget/bottomnav/",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "L",
    parameters = listOf("L"),
    filters = listOf(
        literal(0xff7fff),
        methodCall(opcode = Opcode.INVOKE_STATIC_RANGE, returnType = "L"),
    ),
)

internal object NavigationLabelFitCheckFingerprint : Fingerprint(
    name = "invoke",
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;", "Ljava/lang/Object;"),
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            definingClass = "Lcom/reddit/widget/bottomnav/",
            parameters = listOf("L"),
            returnType = "L",
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = listOf(),
            returnType = "Z",
            location = MatchAfterWithin(20),
        ),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
    ),
)

private val navLabelTextStyleCopyMethodRef = findMethodDirect {
    NavigationLabelStyleFingerprint.instructionMatches.last().instruction.methodRef!!
}

private val navLabelOverflowMethodRef = findMethodDirect {
    NavigationLabelFitCheckFingerprint.instructionMatches[1].instruction.methodRef!!
}

val NavigationLabelSize = patch(
    name = "Navigation label size",
    description = "Adds an option to change the text size of the navigation bar button names.",
    use = false,
) {
    val percent = Settings.NAVIGATION_LABEL_SIZE.get()
    if (percent <= 0 || percent == 100) return@patch

    if (!Settings.GLASS_NAVIGATION_BAR.get()) {
        BottomNavRowHeightFingerprint.memberOrNull?.let { rowHeightMember ->
            val heightMethod = runCatching { ::bottomNavRowHeightMethodRef.member }.getOrNull() ?: return@let
            XposedBridge.hookMethod(
                rowHeightMember,
                scopedHook(heightMethod) {
                    before { param ->
                        val h = param.args[1] as? Float ?: return@before
                        if (h == 50f) {
                            param.args[1] = ExtNavLabelSize.getBarRowHeight(h)
                        }
                    }
                },
            )
        }
    }

    NavigationLabelStyleFingerprint.memberOrNull?.let { styleMember ->
        val copyMethod = runCatching { ::navLabelTextStyleCopyMethodRef.member }.getOrNull() ?: return@let
        XposedBridge.hookMethod(
            styleMember,
            scopedHook(copyMethod) {
                before { param ->
                    if (param.args.size >= 4) {
                        val fontSize = param.args[2] as? Long ?: return@before
                        val maskIdx = param.args.size - 1
                        val mask = param.args[maskIdx] as? Int ?: return@before
                        param.args[2] = ExtNavLabelSize.getLabelFontSize(fontSize)
                        param.args[maskIdx] = ExtNavLabelSize.getLabelStyleDefaults(mask)
                    }
                }
            },
        )
    }

    NavigationLabelFitCheckFingerprint.memberOrNull?.let { fitMember ->
        val overflowMethod = runCatching { ::navLabelOverflowMethodRef.member }.getOrNull() ?: return@let
        XposedBridge.hookMethod(
            fitMember,
            scopedHook(overflowMethod) {
                after { param ->
                    val overflow = param.result as? Boolean ?: return@after
                    param.result = ExtNavLabelSize.hasLabelOverflow(overflow)
                }
            },
        )
    }
}
