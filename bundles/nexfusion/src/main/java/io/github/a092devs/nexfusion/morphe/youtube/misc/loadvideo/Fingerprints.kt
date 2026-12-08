/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package io.github.a092devs.nexfusion.morphe.youtube.misc.loadvideo

import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.anyInstruction
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.string

internal val dismissPlayerInnerMethod = findMethodDirect {
    val hostClass = findMethod {
        matcher {
            usingStrings("InvalidProtocolBufferException while decoding MiniAppMetadata for MiniAppOpenYTContentCommand: ")
        }
    }.firstOrNull()?.declaredClass
        ?: findMethod {
            matcher {
                usingStrings("InvalidProtocolBufferException while decoding MiniAppWebToNativeParams for MiniAppOpenYTContentCommand: ")
            }
        }.firstOrNull()?.declaredClass
    val endpointMethod = Fingerprint(
        definingClass = hostClass?.descriptor,
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        filters = listOf(
            opcode(Opcode.CHECK_CAST),
            methodCall(
                opcode = Opcode.INVOKE_VIRTUAL,
                returnType = "V",
                parameters = listOf(),
                location = MatchAfterImmediately()
            )
        ),
        strings = listOf("no error message"),
        custom = {
            paramCount(1, 2)
        }
    ).match()
    endpointMethod.instructionMatches.last().instruction.methodRef!!
}

internal object AppWatchDescriptorToStringFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
    strings = listOf("AppWatchDescriptor{watchDescriptor=")
)

internal val backButtonFinishActivityMethod = findMethodDirect {
    val appWatchDescriptorClassType = "L${AppWatchDescriptorToStringFingerprint.match().method.declaredClassName.replace('.', '/')};"
    Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf("L"),
        filters = listOf(
            fieldAccess(
                opcode = Opcode.IGET_OBJECT,
                definingClass = appWatchDescriptorClassType
            ),
            methodCall(
                opcode = Opcode.INVOKE_VIRTUAL,
                parameters = listOf(),
                returnType = "Z",
                location = MatchAfterImmediately()
            )
        )
    ).match().method
}

private const val ACCESSIBILITY_STATE_CHANGE_LISTENER =
    "android.view.accessibility.AccessibilityManager\$AccessibilityStateChangeListener"

internal object BlockInlinePlaybackFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("I"),
    filters = listOf(
        methodCall(smali = "Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;"),
        methodCall(smali = "Ljava/util/Set;->add(Ljava/lang/Object;)Z")
    ),
    custom = {
        declaredClass {
            interfaces {
                add(ACCESSIBILITY_STATE_CHANGE_LISTENER)
            }
        }
    }
)

internal object UnblockInlinePlaybackFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("I"),
    filters = listOf(
        methodCall(smali = "Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;"),
        methodCall(smali = "Ljava/util/Set;->remove(Ljava/lang/Object;)Z")
    ),
    custom = {
        declaredClass {
            interfaces {
                add(ACCESSIBILITY_STATE_CHANGE_LISTENER)
            }
        }
    }
)
