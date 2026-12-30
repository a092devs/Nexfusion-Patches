package io.github.a092devs.nexfusion.morphe.youtube.video.speed.custom

import io.github.a092devs.nexfusion.RequireAppVersion
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.OpcodesFilter
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.fingerprint
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.parameters
import io.github.a092devs.nexfusion.morphe.returns
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.shared.InitializePlaybackSpeedValuesFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.shared.SpeedLimiterFingerprint

internal val speedArrayGeneratorFingerprint = fingerprint {
    accessFlags(AccessFlags.PUBLIC, AccessFlags.STATIC)
    returns("[L")
    parameters("L")
    strings("0.0#")
}

// found in com.google.android.libraries.youtube.innertube.model.media.PlayerConfigModel
val speedsFloatArrayField = findFieldDirect {
    speedArrayGeneratorFingerprint().usingFields.single {
        it.field.typeSign == "[F"
    }.field
}

@RequireAppVersion("20.34.00")
internal object ServerSideMaxSpeedFeatureFlagFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    filters = listOf(
        literal(45719140L)
    )
)

val clampFloatFingerprint = findMethodDirect {
    SpeedLimiterFingerprint().invokes.findMethod {
        matcher {
            parameters("F", "F", "F")
            returns("F")
        }
    }.single()
}

internal object PlaybackSpeedItemSpeedFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("[L", "F"),
    filters = listOf(
        methodCall(definingClass = "Ljava/lang/Float;", name = "compare"),
    ),
)

internal object PlaybackSpeedItemTextFingerprint : Fingerprint(
    classFingerprint = InitializePlaybackSpeedValuesFingerprint,
    parameters = listOf("[L", "I"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = "Ljava/lang/String;"),
        string("menu_item_playback_speed"),
    ),
)

internal val playbackSpeedItemTextField = findFieldDirect {
    PlaybackSpeedItemTextFingerprint.instructionMatches[0].instruction.fieldRef!!
}

internal object AudioOffloadVariableRateSupportedFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(string("offloadVariableRateSupported")),
)

internal object AudioOffloadEnabledFingerprint : Fingerprint(
    classFingerprint = AudioOffloadVariableRateSupportedFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = OpcodesFilter.opcodesToFilters(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.IGET_BOOLEAN,
        Opcode.CONST_4,
        Opcode.IF_NEZ,
        Opcode.IGET_BOOLEAN,
        Opcode.CONST_4,
        Opcode.IF_NEZ,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.IGET_BOOLEAN,
    ),
)

private const val PLAYER_OVERLAYS_LAYOUT_CLASS =
    "Lcom/google/android/apps/youtube/app/common/player/overlay/YouTubePlayerOverlaysLayout;"

internal object PlayerOverlayLayersFingerprint : Fingerprint(
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = PLAYER_OVERLAYS_LAYOUT_CLASS, type = "Ljava/util/Map;"),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            definingClass = PLAYER_OVERLAYS_LAYOUT_CLASS,
            parameters = listOf("Ljava/util/List;", "Ljava/util/Map;"),
            returnType = "V",
            location = MatchAfterWithin(5),
        ),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            definingClass = PLAYER_OVERLAYS_LAYOUT_CLASS,
            type = "Ljava/util/Map;",
            location = MatchAfterWithin(5),
        ),
    ),
)

internal val firstOverlayLayerField = findFieldDirect {
    PlayerOverlayLayersFingerprint.instructionMatches[0].instruction.fieldRef!!
}

internal val secondOverlayLayerField = findFieldDirect {
    PlayerOverlayLayersFingerprint.instructionMatches[2].instruction.fieldRef!!
}

internal object AddPlayerOverlaysFingerprint : Fingerprint(
    definingClass = PLAYER_OVERLAYS_LAYOUT_CLASS,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Ljava/util/List;", "Ljava/util/Map;"),
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_INTERFACE, smali = "Ljava/util/Map;->keySet()Ljava/util/Set;"),
        methodCall(opcode = Opcode.INVOKE_INTERFACE, smali = "Ljava/util/Set;->contains(Ljava/lang/Object;)Z"),
    ),
)
