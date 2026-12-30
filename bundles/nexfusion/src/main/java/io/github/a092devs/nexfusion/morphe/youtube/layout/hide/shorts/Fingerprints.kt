package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.shorts

import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.string

internal object ShortsBottomBarContainerFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Landroid/view/View;", "Landroid/os/Bundle;"),
    strings = listOf("r_pfvc"),
)

internal object ShortsStaticHeaderFingerprint : Fingerprint(
    filters = listOf(
        resourceLiteral(ResourceType.ID, "reel_static_header_group"),
        methodCall(
            smali = "Landroid/view/View;->findViewById(I)Landroid/view/View;",
            location = MatchAfterWithin(5)
        )
    )
)

internal object ShortsHeaderElementContainerFingerprint : Fingerprint(
    returnType = "Landroid/view/View;",
    parameters = listOf("Landroid/view/LayoutInflater;", "Landroid/view/ViewGroup;", "Landroid/os/Bundle;"),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "elements_top_bar_container"),
        methodCall(
            smali = "Landroid/view/View;->findViewById(I)Landroid/view/View;",
            location = MatchAfterWithin(5)
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately())
    )
)

internal object ShortsExperimentalPlayerFeatureFlagFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        literal(45677719L)
    )
)

internal object RenderNextUIFeatureFlagFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        literal(45649743L)
    )
)

internal object DoubleTapToLikeLogicFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf("Landroid/view/MotionEvent;"),
    filters = listOf(
        literal(255),
        methodCall("Landroid/view/MotionEvent;->getEventTime()J"),
        methodCall("Ljava/lang/Math;->hypot(DD)D"),
        // If the taps are traced.
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            parameters = listOf(),
            returnType = "Z",
            location = MatchAfterWithin(15)
        ),
        // Traced first tap.
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            definingClass = "this",
            location = MatchAfterWithin(15)
        ),
        opcode(Opcode.IF_NEZ, location = MatchAfterImmediately()),
        // If there is a first tap that is not traced.
        fieldAccess(
            opcode = Opcode.IGET_BOOLEAN,
            definingClass = "this",
            location = MatchAfterWithin(5)
        ),
        opcode(Opcode.IF_NEZ, location = MatchAfterWithin(5))
    )
)

internal object DoubleTapToLikeLogicLegacyFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf("Landroid/view/MotionEvent;"),
    filters = listOf(
        literal(255),
        methodCall("Landroid/view/MotionEvent;->getEventTime()J"),
        methodCall("Ljava/lang/Math;->hypot(DD)D"),
        fieldAccess(
            opcode = Opcode.IGET_BOOLEAN,
            definingClass = "this",
            location = MatchAfterWithin(25)
        ),
        opcode(Opcode.IF_EQZ, location = MatchAfterWithin(5))
    )
)

val isTracedDoubleTapField = findFieldDirect {
    DoubleTapToLikeLogicFingerprint.instructionMatches[4].instruction.fieldRef!!
}

val isDoubleTapField = findFieldDirect {
    DoubleTapToLikeLogicFingerprint.instructionMatches[6].instruction.fieldRef!!
}

val isDoubleTapLegacyField = findFieldDirect {
    DoubleTapToLikeLogicLegacyFingerprint.instructionMatches[3].instruction.fieldRef!!
}

internal object ReelWatchFragmentClassFingerprint : Fingerprint(
    name = "<clinit>",
    filters = listOf(
        string($$"$ReelSequenceControllerStateKey"),
    ),
)

internal object ShortsNavigationBarModeFingerprint : Fingerprint(
    classFingerprint = ReelWatchFragmentClassFingerprint,
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT),
        opcode(Opcode.IF_NEZ, location = MatchAfterImmediately()),
        opcode(Opcode.SGET_OBJECT, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IGET, type = "I", location = MatchAfterImmediately()),
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            parameters = listOf("I"),
            returnType = "I",
            location = MatchAfterImmediately(),
        ),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        opcode(Opcode.IF_NEZ, location = MatchAfterImmediately()),
        opcode(Opcode.CONST_4, location = MatchAfterImmediately()),
        opcode(Opcode.ADD_INT_LIT8, location = MatchAfterImmediately()),
    ),
)

val reelWatchConfigField = findFieldDirect {
    ShortsNavigationBarModeFingerprint.instructionMatches[0].instruction.fieldRef!!
}

val navBarModeConvertMethod = findMethodDirect {
    ShortsNavigationBarModeFingerprint.instructionMatches[4].instruction.methodRef!!
}

internal object ShortsPushNotificationReceivedFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Landroid/content/Context;", "L"),
    filters = listOf(
        string("Exception processing push notif renderer."),
    ),
)

internal object ShortsBottomBarContainerHeightFingerprint : Fingerprint(
    classFingerprint = ShortsBottomBarContainerFingerprint,
    returnType = "I",
    parameters = listOf(),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "bottom_bar_container"),
        methodCall(name = "getHeight", location = MatchAfterWithin(5)),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
    ),
)
