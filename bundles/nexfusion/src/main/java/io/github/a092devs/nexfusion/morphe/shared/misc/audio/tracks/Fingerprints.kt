package io.github.a092devs.nexfusion.morphe.shared.misc.audio.tracks

import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findClassDirect
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.fingerprint
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.CurrentAudioVideoFormatToStringFingerprint
import io.github.a092devs.nexfusion.morphe.string

internal val formatStreamModelToStringFingerprint = fingerprint {
    accessFlags(AccessFlags.PUBLIC, AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    name("toString")
    strings(
        // Strings are partial matches.
        "isDefaultAudioTrack=",
        "audioTrackId="
    )
}

val formatStringModelClass = findClassDirect {
    formatStreamModelToStringFingerprint().declaredClass!!
}

/*
* isDefaultAudioTrack
* audioTrackId
* audioTrackDisplayName
* */
val getFormatStreamModelGetter = findMethodListDirect {
    val formatStringModelClass = formatStringModelClass().name
    formatStreamModelToStringFingerprint().invokes.windowed(3).first {
        it[0].returnTypeName == "boolean" &&
                it[1].returnTypeName == "java.lang.String" &&
                it[2].returnTypeName == "java.lang.String"
    }.also {
        it.forEach { m ->
            require(m.paramCount == 0) { "Expected no parameters for FormatStreamModel getter methods" }
            require(m.declaredClassName == formatStringModelClass) { "Expected FormatStreamModel instance method" }
        }
    }
}

internal const val AUDIO_STREAM_IGNORE_DEFAULT_FEATURE_FLAG = 45666189L

internal object AudioTrackRecordToStringFingerprint : Fingerprint(
    name = "toString",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/String;",
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            definingClass = "this",
            type = "Ljava/lang/String;"
        ),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            definingClass = "this",
            type = "Ljava/lang/String;",
            location = MatchAfterWithin(5)
        ),
        fieldAccess(
            opcode = Opcode.IGET_BOOLEAN,
            definingClass = "this",
            type = "Z",
            location = MatchAfterWithin(5)
        ),
        fieldAccess(
            opcode = Opcode.IGET_BOOLEAN,
            definingClass = "this",
            type = "Z",
            location = MatchAfterWithin(8)
        ),
        string("id;displayName;isAutoDubbed;isDefault")
    )
)

private object AudioTrackItemOnClickParentFingerprint : Fingerprint(
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
    filters = listOf(
        resourceLiteral(ResourceType.STRING, "audio_tracks_title"),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            smali = "Landroid/content/res/Resources;->getString(I)Ljava/lang/String;",
            location = MatchAfterWithin(3)
        )
    )
)

internal object AudioTrackItemOnClickFingerprint : Fingerprint(
    classFingerprint = AudioTrackItemOnClickParentFingerprint,
    name = "onItemClick",
    returnType = "V",
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            type = "Ljava/lang/String;"
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = listOf("Ljava/lang/String;"),
            location = MatchAfterWithin(3)
        )
    )
)

internal object CurrentAudioFormatConstructorFingerprint : Fingerprint(
    classFingerprint = CurrentAudioVideoFormatToStringFingerprint,
    name = "<init>",
    returnType = "V",
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this",
            type = "[L"
        )
    )
)

internal val audioTrackRecordIdFieldDirect = findFieldDirect {
    AudioTrackRecordToStringFingerprint.instructionMatches[0].instruction.fieldRef!!
}

internal val audioTrackRecordDisplayNameFieldDirect = findFieldDirect {
    AudioTrackRecordToStringFingerprint.instructionMatches[1].instruction.fieldRef!!
}

internal val audioTrackRecordIsDefaultFieldDirect = findFieldDirect {
    AudioTrackRecordToStringFingerprint.instructionMatches[3].instruction.fieldRef!!
}

internal val setAudioTrackMethodDirect = findMethodDirect {
    AudioTrackItemOnClickFingerprint.instructionMatches.last().instruction.methodRef!!
}

internal val audioTrackRecordArrayFieldDirect = findFieldDirect {
    CurrentAudioFormatConstructorFingerprint.instructionMatches.last().instruction.fieldRef!!
}

internal fun getSetVideoQualityListFingerprint(
    audioVideoFormatClass: String
) = object : Fingerprint(
    parameters = listOf(audioVideoFormatClass),
    returnType = "V",
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            definingClass = audioVideoFormatClass,
            type = "[L"
        ),
        resourceLiteral(ResourceType.STRING, "quality_auto"),
    )
) {}

internal fun getShortsQualityMenuControllerFingerprint(
    qualityMenuControllerClass: String,
    playerControllerClass: String
) = object : Fingerprint(
    name = "<init>",
    returnType = "V",
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_DIRECT,
            definingClass = qualityMenuControllerClass,
            name = "<init>"
        ),
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this",
            type = playerControllerClass
        )
    )
) {}

internal fun getShortsQualityMenuControllerIsShortsPlayerFingerprint(
    shortsQualityMenuControllerClass: String
) = object : Fingerprint(
    definingClass = shortsQualityMenuControllerClass,
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        methodCall(smali = "Lj$/util/Optional;->isPresent()Z"),
        methodCall(
            smali = "Lj$/util/Optional;->orElse(Ljava/lang/Object;)Ljava/lang/Object;",
            location = MatchAfterWithin(20)
        )
    )
) {}
