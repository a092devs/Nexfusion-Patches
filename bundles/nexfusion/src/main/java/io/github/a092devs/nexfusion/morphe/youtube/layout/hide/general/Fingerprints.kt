package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.general

import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.StringComparisonType
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.string

internal object ParseElementFromBufferFingerprint : Fingerprint(
    parameters = listOf("L", "L", "[B", "L", "L"),
    filters = listOf(
        string("Failed to parse Element", StringComparisonType.STARTS_WITH),
    ),
)

private object PlayerOverlayFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "L",
    strings = listOf("player_overlay_in_video_programming"),
)

internal object ShowWatermarkFingerprint : Fingerprint(
    classFingerprint = PlayerOverlayFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "L"),
)

internal val showWatermarkSubFingerprint = findMethodDirect {
    ShowWatermarkFingerprint.run().invokes.findMethod {
        matcher {
            returnType = "void"
            paramTypes("android.view.View", "boolean")
        }
    }.single()
}

/**
 * The methods that find the live chat scroll to bottom button (upstream commit 19569880c,
 * "Hide live chat scroll to bottom button").
 */
internal object MoreCommentsIconFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Landroid/view/View;",
    parameters = listOf(),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "more_comments_icon"),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, name = "findViewById"),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
    )
)

internal val moreCommentsIconMethods = findMethodListDirect {
    MoreCommentsIconFingerprint.matchAllOrNull()?.mapNotNull { it.method } ?: emptyList()
}

/*
internal object BottomSheetMenuItemBuilderFingerprint : Fingerprint(
    returnType = "L",
    parameters = listOf("L"),
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            returnType = "Ljava/lang/CharSequence;",
            parameters = listOf("L")
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
        string("Text missing for BottomSheetMenuItem.")
    )
)

val bottomSheetMenuItemTextFingerprint = findMethodDirect {
    BottomSheetMenuItemBuilderFingerprint.instructionMatches[0].instruction.methodRef!!
}

*/

internal object ContextualMenuItemBuilderFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            returnType = "Ljava/lang/CharSequence;",
        ),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            type = "Landroid/view/View;",
            location = MatchAfterWithin(6)
        ),
        checkCast("Landroid/widget/TextView;", location = MatchAfterWithin(6)),
        methodCall(
            smali = "Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V",
            location = MatchAfterWithin(8)
        ),
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            returnType = "I",
            location = MatchAfterWithin(12),
        ),
        resourceLiteral(ResourceType.DIMEN, "poster_art_width_default"),
    )
)

val contextualMenuItemTextViewField = findFieldDirect {
    ContextualMenuItemBuilderFingerprint.instructionMatches[1].instruction.fieldRef!!
}

val contextualMenuItemTextFingerprint = findMethodDirect {
    ContextualMenuItemBuilderFingerprint.instructionMatches[0].instruction.methodRef!!
}

/**
 * A row of an app bar menu.
 */
internal object ListMenuItemViewOnMeasureFingerprint : Fingerprint(
    definingClass = "Landroid/support/v7/view/menu/ListMenuItemView;",
    name = "onMeasure",
    returnType = "V",
    parameters = listOf("I", "I")
)

internal val showFloatingMicrophoneButtonMethods = findMethodListDirect {
    val parents = findMethod {
        matcher {
            modifiers = java.lang.reflect.Modifier.PRIVATE or java.lang.reflect.Modifier.FINAL
            returnType = "void"
            paramTypes("boolean")
            usingStrings("Current FAB View Wrapper does not support this operation. Text: ")
        }
    }
    parents.flatMap { parent ->
        parent.declaredClass?.methods.orEmpty().filter { m ->
            java.lang.reflect.Modifier.isPublic(m.modifiers) &&
                java.lang.reflect.Modifier.isFinal(m.modifiers) &&
                m.returnTypeName == "void" &&
                m.paramCount == 3 &&
                m.paramTypeNames[0] == "android.view.View" &&
                (m.paramTypeNames[1] == "com.google.android.libraries.quantum.fab.FloatingActionButton" ||
                    m.paramTypeNames[1] == "android.view.ViewStub") &&
                m.paramTypeNames[2] == "android.view.ViewStub"
        }
    }
}

internal object LiveChatControllerStartFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL, AccessFlags.DECLARED_SYNCHRONIZED),
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        methodCall(name = "get", parameters = listOf("I"), returnType = "Ljava/lang/Object;"),
        opcode(Opcode.CHECK_CAST, InstructionLocation.MatchAfterWithin(4)),
        fieldAccess(opcode = Opcode.IGET_OBJECT, location = InstructionLocation.MatchAfterWithin(5)),
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            parameters = listOf("Ljava/lang/Object;"),
            location = InstructionLocation.MatchAfterWithin(6),
        ),
        methodCall(definingClass = "Ljava/lang/String;", name = "equals", location = InstructionLocation.MatchAfterWithin(10)),
    ),
)

internal val liveChatContinuationDataField = findFieldDirect {
    LiveChatControllerStartFingerprint.instructionMatches[2].instruction.fieldRef!!
}

internal val liveChatCreateContinuationMethod = findMethodDirect {
    LiveChatControllerStartFingerprint.instructionMatches[3].instruction.methodRef!!
}
