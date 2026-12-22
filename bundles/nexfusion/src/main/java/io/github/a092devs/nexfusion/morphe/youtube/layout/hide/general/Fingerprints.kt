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
import io.github.a092devs.nexfusion.morphe.literal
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
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL, AccessFlags.SYNTHETIC),
    returnType = "V",
    parameters = listOf("L", "L"),
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            parameters = listOf("Landroid/content/Context;", "L", "I", "L", "L"),
        ),
        methodCall(
            smali = "Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V",
            location = MatchAfterWithin(10)
        ),
    ),
    custom = {
        declaredClass {
            addField {
                type = "android.widget.CheckBox"
            }
        }
    },
)

val contextualMenuItemTextViewField = findFieldDirect {
    ContextualMenuItemBuilderFingerprint.match().method.declaredClass!!.fields.first { f ->
        f.typeName == "android.widget.TextView" || f.typeName == "android.view.View"
    }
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

internal object YouTubeDoodlesImageViewFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Landroid/view/View;",
    parameters = listOf("L", "L"),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "youtube_logo"),
    ),
)

internal object CreateSearchSuggestionsFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "I"),
    filters = listOf(
        methodCall(smali = "Ljava/util/Iterator;->next()Ljava/lang/Object;"),
        literal(0, location = MatchAfterWithin(30)),
        methodCall(smali = "Landroid/widget/ImageView;->setVisibility(I)V", location = MatchAfterWithin(10)),
        literal(8, location = MatchAfterWithin(10)),
        methodCall(smali = "Landroid/widget/ImageView;->setVisibility(I)V", location = MatchAfterWithin(10)),
        methodCall(smali = "Landroid/widget/ImageView;->setImageDrawable(Landroid/graphics/drawable/Drawable;)V"),
    ),
)

internal val searchTermThumbnailLoaderMethods = findMethodListDirect {
    CreateSearchSuggestionsFingerprint().invokes
        .filter { it.paramTypeNames == listOf("android.widget.ImageView", "android.net.Uri") }
        .distinctBy { it.descriptor }
}

internal object AccountListParentFingerprint : Fingerprint(
    filters = listOf(
        resourceLiteral(ResourceType.LAYOUT, "compact_list_item"),
    ),
)

internal object AccountListFingerprint : Fingerprint(
    classFingerprint = AccountListParentFingerprint,
    accessFlags = listOf(AccessFlags.PROTECTED, AccessFlags.FINAL, AccessFlags.SYNTHETIC),
    returnType = "V",
    filters = listOf(
        resourceLiteral(ResourceType.ATTR, "ytCallToAction"),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, name = "setText"),
    ),
)

internal val accountListSetTextMethod = findMethodDirect {
    AccountListFingerprint.instructionMatches.last().instruction.methodRef!!
}

internal object AccountMenuParentFingerprint : Fingerprint(
    filters = listOf(
        resourceLiteral(ResourceType.LAYOUT, "account_compact_link"),
        opcode(Opcode.CONST_4, location = MatchAfterWithin(5)),
        opcode(Opcode.INVOKE_VIRTUAL, location = MatchAfterWithin(5)),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
    ),
)

internal object AccountMenuFingerprint : Fingerprint(
    classFingerprint = AccountMenuParentFingerprint,
    returnType = "V",
    filters = listOf(
        opcode(Opcode.INVOKE_STATIC),
        opcode(Opcode.MOVE_RESULT_OBJECT, MatchAfterImmediately()),
        opcode(Opcode.INVOKE_STATIC, MatchAfterImmediately()),
        opcode(Opcode.IGET, MatchAfterImmediately()),
        opcode(Opcode.AND_INT_LIT16, MatchAfterImmediately()),
    ),
)

internal val accountMenuSetTextMethod = findMethodDirect {
    AccountMenuFingerprint.instructionMatches[2].instruction.methodRef!!
}

internal object AccountMenuLegacyParentFingerprint : Fingerprint(
    filters = listOf(
        resourceLiteral(ResourceType.LAYOUT, "compact_link"),
        opcode(Opcode.CONST_4, location = MatchAfterWithin(5)),
    ),
)

internal object AccountMenuLegacyFingerprint : Fingerprint(
    classFingerprint = AccountMenuLegacyParentFingerprint,
    returnType = "V",
    filters = listOf(
        opcode(Opcode.INVOKE_STATIC),
        opcode(Opcode.MOVE_RESULT_OBJECT, MatchAfterImmediately()),
        opcode(Opcode.INVOKE_STATIC, MatchAfterImmediately()),
        opcode(Opcode.IGET, MatchAfterImmediately()),
        opcode(Opcode.AND_INT_LIT16, MatchAfterImmediately()),
    ),
)

internal val accountMenuLegacySetTextMethod = findMethodDirect {
    AccountMenuLegacyFingerprint.instructionMatches[2].instruction.methodRef!!
}

internal object LithoTextLayoutFingerprint : Fingerprint(
    returnType = "Landroid/text/Layout;",
    parameters = listOf(),
    filters = listOf(
        methodCall(definingClass = $$"Landroid/text/StaticLayout$Builder;", name = "obtain"),
        methodCall(definingClass = $$"Landroid/text/StaticLayout$Builder;", name = "setMaxLines"),
        methodCall(definingClass = $$"Landroid/text/StaticLayout$Builder;", name = "build")
    ),
    strings = listOf(
        "TextLayoutBuilder",
        "Hit bug #35412, retrying with Spannables removed"
    )
)

internal object RenderNextParagraphLayoutFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.STATIC),
    returnType = "Landroid/text/Layout;",
    parameters = listOf(
        "Ljava/lang/CharSequence;",
        "Landroid/text/TextPaint;",
        "I",
        $$"Landroid/text/Layout$Alignment;",
        "Landroid/text/TextDirectionHeuristic;",
        "Z",
        "Z",
        $$"Landroid/text/TextUtils$TruncateAt;",
        "I",
        "Z",
        "L",
        "L",
        "Ljava/lang/Integer;"
    ),
    filters = listOf(
        methodCall(definingClass = $$"Landroid/text/StaticLayout$Builder;", name = "obtain"),
        methodCall(definingClass = $$"Landroid/text/StaticLayout$Builder;", name = "setMaxLines"),
        methodCall(definingClass = $$"Landroid/text/StaticLayout$Builder;", name = "build")
    )
)

internal val renderNextParagraphMethods = findMethodListDirect {
    RenderNextParagraphLayoutFingerprint.matchAll().map { it.method }
}
