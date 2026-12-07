package io.github.a092devs.nexfusion.morphe.music.audio.exclusiveaudio

import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.OpcodesFilter
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.string


internal object AllowExclusiveAudioPlaybackFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = OpcodesFilter.opcodesToFilters(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.CHECK_CAST,
        Opcode.IF_NEZ,
        Opcode.IGET_OBJECT,
        Opcode.CHECK_CAST,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT
    )
)

internal object AllowExclusiveAudioPlaybackLegacyFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = OpcodesFilter.opcodesToFilters(
        Opcode.INVOKE_INTERFACE,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.CHECK_CAST,
        Opcode.IF_NEZ,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT
    )
)

internal object ExternalAudioRestrictionFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_STATIC, parameters = listOf("L"), returnType = "Z"),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        opcode(Opcode.IF_EQZ, location = MatchAfterImmediately()),
        methodCall(
            smali = "Lj$/util/concurrent/ConcurrentHashMap;->keySet()Ljava/util/Set;",
            location = MatchAfterWithin(7)
        ),
        methodCall(
            smali = "Lj$/util/Collection$-EL;->stream(Ljava/util/Collection;)Lj$/util/stream/Stream;",
            location = MatchAfterWithin(2)
        ),
        methodCall(
            smali = "Lj$/util/stream/Stream;->anyMatch(Ljava/util/function/Predicate;)Z",
            location = MatchAfterWithin(4)
        ),
        methodCall(
            smali = "Lj$/util/Objects;->equals(Ljava/lang/Object;Ljava/lang/Object;)Z",
            location = MatchAfterWithin(6)
        )
    )
)

internal object PlaybackModeStateEnumFingerprint : Fingerprint(
    name = "<clinit>",
    strings = listOf("ATV_PREFERRED_USER_TRIGGERED", "OMV_PREFERRED_USER_TRIGGERED")
)

internal val audioVideoSwitchPremiumCheckMethod = findMethodDirect {
    val playbackModeStateType = "L${PlaybackModeStateEnumFingerprint.match().method.declaredClassName.replace('.', '/')};"
    Fingerprint(
        returnType = "V",
        parameters = listOf(),
        filters = listOf(
            methodCall(
                definingClass = "this",
                returnType = "Z",
                parameters = listOf()
            ),
            methodCall(
                returnType = playbackModeStateType,
                parameters = listOf()
            ),
            methodCall(
                returnType = "V",
                parameters = listOf(playbackModeStateType)
            ),
            string("Failed to update user last selected audio")
        )
    ).match().instructionMatches[0].instruction.methodRef!!
}
