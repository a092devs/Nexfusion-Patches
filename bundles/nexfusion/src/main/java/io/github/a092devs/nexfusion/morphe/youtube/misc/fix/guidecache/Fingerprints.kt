package io.github.a092devs.nexfusion.morphe.youtube.misc.fix.guidecache

import io.github.a092devs.nexfusion.RequireAppVersion
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import org.luckypray.dexkit.result.ClassData

@RequireAppVersion(minVersion = "21.28.000", maxVersion = "21.31.000")
internal object GuideResponseAccountFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Lcom/google/common/util/concurrent/ListenableFuture;",
    parameters = listOf("L"),
    filters = listOf(
        literal(1073830184L),
        methodCall(
            opcode = Opcode.INVOKE_INTERFACE,
            parameters = listOf("I"),
            returnType = "Z",
            location = MatchAfterWithin(5),
        ),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
    ),
)

@get:RequireAppVersion(minVersion = "21.28.000", maxVersion = "21.31.000")
internal val guideAccountCheckMethods = findMethodListDirect {
    val called = GuideResponseAccountFingerprint.instructionMatches[1].instruction.methodRef!!
    val owner = called.declaredClass!!.descriptor
    fun implementsOwner(type: ClassData): Boolean =
        type.descriptor == owner || type.interfaces.any(::implementsOwner) ||
            type.superClass?.let(::implementsOwner) == true
    findMethod {
        matcher {
            name = called.name
            paramTypes("int")
            returnType = "boolean"
            not { accessFlags(AccessFlags.ABSTRACT.modifier) }
        }
    }.filter { implementsOwner(it.declaredClass!!) }.also { check(it.isNotEmpty()) }
}
