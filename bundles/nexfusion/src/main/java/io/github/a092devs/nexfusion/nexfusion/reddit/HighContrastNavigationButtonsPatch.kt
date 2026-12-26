// Ported from MorpheApp/morphe-patches and jkennethcarino/adobo (GPL-3.0).
// https://github.com/MorpheApp/morphe-patches
// https://github.com/jkennethcarino/adobo
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.reddit

import app.morphe.extension.reddit.patches.HighContrastNavigationButtonsPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private val buttonColorFilters = arrayOf(
    methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = listOf(), returnType = "J"),
    opcode(Opcode.MOVE_RESULT_WIDE, location = MatchAfterImmediately()),
    methodCall(
        opcode = Opcode.INVOKE_VIRTUAL,
        parameters = listOf(),
        returnType = "J",
        location = MatchAfterWithin(8)
    ),
    opcode(Opcode.MOVE_RESULT_WIDE, location = MatchAfterImmediately())
)

private object BottomNavButtonColorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        string("bottom_nav_button"),
        *buttonColorFilters,
        methodCall(opcode = Opcode.INVOKE_DIRECT, name = "<init>"),
        opcode(Opcode.CONST, location = MatchAfterImmediately()),
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            returnType = "Landroidx/compose/runtime/internal/a;",
            location = MatchAfterImmediately()
        )
    )
)

private class BottomNavButtonLabelFingerprint(labelClass: String) : Fingerprint(
    definingClass = labelClass,
    name = "invoke",
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;", "Ljava/lang/Object;"),
    filters = listOf(*buttonColorFilters)
)

private object TopTabContentColorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = listOf(), returnType = "J"),
        opcode(Opcode.MOVE_RESULT_WIDE, location = MatchAfterImmediately()),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = listOf(),
            returnType = "J",
            location = MatchAfterWithin(8)
        ),
        opcode(Opcode.MOVE_RESULT_WIDE, location = MatchAfterImmediately()),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = listOf(),
            returnType = "J",
            location = MatchAfterWithin(8)
        ),
        opcode(Opcode.MOVE_RESULT_WIDE, location = MatchAfterImmediately()),
        methodCall(definingClass = "Lcom/reddit/ui/compose/ds/TabSize;", returnType = "F")
    )
)

private val bottomNavColorTargets = findMethodListDirect {
    BottomNavButtonColorFingerprint.matchAll().map { it.method }
}

private val bottomNavUnselectedColors = findMethodListDirect {
    BottomNavButtonColorFingerprint.matchAll()
        .mapNotNull { it.instructionMatches[3].instruction.methodRef }
        .distinctBy { it.descriptor }
}

private val bottomNavLabelTargets = findMethodListDirect {
    BottomNavButtonColorFingerprint.matchAll()
        .mapNotNull { it.instructionMatches[5].instruction.methodRef?.declaredClassName }
        .distinct()
        .map { className ->
            BottomNavButtonLabelFingerprint("L" + className.replace('.', '/') + ";").run()
        }
}

private val bottomNavLabelUnselectedColors = findMethodListDirect {
    BottomNavButtonColorFingerprint.matchAll()
        .mapNotNull { it.instructionMatches[5].instruction.methodRef?.declaredClassName }
        .distinct()
        .mapNotNull { className ->
            BottomNavButtonLabelFingerprint("L" + className.replace('.', '/') + ";")
                .instructionMatches[2].instruction.methodRef
        }
        .distinctBy { it.descriptor }
}

private val topTabUnselectedColor = findMethodDirect {
    TopTabContentColorFingerprint.instructionMatches[4].instruction.methodRef!!
}

val HighContrastNavigationButtons = patch(
    name = "High-contrast navigation buttons",
    description = "Shows the unselected buttons of the navigation bar and the top tabs in black or white instead of grey.",
    use = false,
) {
    runCatching {
        val colorTargets = ::bottomNavColorTargets.dexMethodList
        ::bottomNavUnselectedColors.dexMethodList.forEach { unselectedDex ->
            val unselectedMethod = unselectedDex.toMethod()
            colorTargets.forEach { target ->
                target.hookMethod(scopedHook(unselectedMethod) {
                    after { param ->
                        val orig = param.result as? Long ?: return@after
                        param.result = HighContrastNavigationButtonsPatch.getUnselectedButtonColor(orig)
                    }
                })
            }
        }

        val labelTargets = ::bottomNavLabelTargets.dexMethodList
        ::bottomNavLabelUnselectedColors.dexMethodList.forEach { unselectedDex ->
            val unselectedMethod = unselectedDex.toMethod()
            labelTargets.forEach { target ->
                target.hookMethod(scopedHook(unselectedMethod) {
                    after { param ->
                        val orig = param.result as? Long ?: return@after
                        param.result = HighContrastNavigationButtonsPatch.getUnselectedButtonColor(orig)
                    }
                })
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "NexFusion: Reddit bottom nav high-contrast color hook failed" }
    }

    runCatching {
        TopTabContentColorFingerprint.hookMethod(scopedHook(::topTabUnselectedColor.method) {
            after { param ->
                val orig = param.result as? Long ?: return@after
                param.result = HighContrastNavigationButtonsPatch.getUnselectedTabColor(orig)
            }
        })
    }.onFailure {
        PatcherLog.info(it) { "NexFusion: Reddit top tab high-contrast color hook failed" }
    }
}
