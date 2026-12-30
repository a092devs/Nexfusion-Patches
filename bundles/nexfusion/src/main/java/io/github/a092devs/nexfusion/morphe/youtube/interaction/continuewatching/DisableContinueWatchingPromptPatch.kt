package io.github.a092devs.nexfusion.morphe.youtube.interaction.continuewatching

import app.morphe.extension.youtube.patches.DisableContinueWatchingPromptPatch
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.anyInstruction
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_30_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

private object AutoplayInactivityLimitFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.SGET_OBJECT,
            definingClass = "Ljava/util/concurrent/TimeUnit;",
            name = "MINUTES",
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            definingClass = "Ljava/util/concurrent/TimeUnit;",
            name = "toMillis",
        ),
        opcode(Opcode.CMP_LONG),
        anyInstruction(
            opcode(Opcode.IF_LTZ),
            opcode(Opcode.IF_GEZ),
        ),
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            definingClass = "Landroid/animation/ObjectAnimator;",
            name = "ofObject",
        ),
    ),
)

private object InactivityLimitFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(
        literal(126827209L),
        fieldAccess(
            opcode = Opcode.SGET_OBJECT,
            definingClass = "Ljava/util/concurrent/TimeUnit;",
            name = "SECONDS",
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            definingClass = "Ljava/util/concurrent/TimeUnit;",
            name = "toMillis",
        ),
    ),
)

private object AutoplayConfirmDialogEnabledFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PROTECTED, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        literal(45381478L),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            definingClass = "Lj$/util/Optional;",
            name = "isPresent",
        ),
    ),
)

private object AutoplayConfirmDialogEnabledLegacyFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PROTECTED, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = listOf(), returnType = "Z"),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = listOf(), returnType = "I"),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            definingClass = "Lj$/util/Optional;",
            name = "isPresent",
        ),
    ),
)

private val autoplayBlockMethod = findMethodDirect {
    AutoplayInactivityLimitFingerprint.instructionMatches[4].instruction.methodRef!!
}

val DisableContinueWatchingPrompt = patch(
    name = "Disable continue watching prompt",
    description = "Adds an option to keep autoplay going instead of pausing with a " +
        "\"Continue watching\" prompt after a period of inactivity, " +
        "or to always show the autoplay countdown at the end of the video.",
    use = false,
) {
    dependsOn(VersionCheck)

    PreferenceScreen.PLAYER.addPreferences(
        ListPreference("morphe_continue_watching_prompt"),
    )

    val toMillisScope = scopedHook(DexMethod("Ljava/util/concurrent/TimeUnit;->toMillis(J)J").toMember()) {
        before { param ->
            if (DisableContinueWatchingPromptPatch.disableConfirmDialog() ||
                DisableContinueWatchingPromptPatch.adjustInactivityComparison(0) < 0
            ) {
                param.result = Long.MAX_VALUE
            }
        }
    }

    runCatching {
        AutoplayInactivityLimitFingerprint.hookMethod(toMillisScope)
    }
    runCatching {
        AutoplayInactivityLimitFingerprint.hookMethod(
            scopedHook(::autoplayBlockMethod.member) {
                after { param ->
                    val blocked = param.result as? Boolean ?: return@after
                    param.result = DisableContinueWatchingPromptPatch.adjustAutoplayBlocked(blocked)
                }
            }
        )
    }
    runCatching {
        InactivityLimitFingerprint.hookMethod(toMillisScope)
    }

    runCatching {
        val fp = if (is_21_30_or_greater) {
            AutoplayConfirmDialogEnabledFingerprint
        } else {
            AutoplayConfirmDialogEnabledLegacyFingerprint
        }
        fp.hookMethod {
            before { param ->
                if (DisableContinueWatchingPromptPatch.disableConfirmDialog()) {
                    param.result = false
                }
            }
        }
    }
}
