package io.github.a092devs.nexfusion.morphe.youtube.misc.fix.padding

import io.github.a092devs.nexfusion.RequireAppVersion
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.StrictQuery
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.SearchResultsFragmentOnCreateViewFingerprint

@RequireAppVersion(maxVersion = "21.46.000")
internal object PageBottomMarginLegacyFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Landroid/graphics/Rect;"),
    filters = listOf(
        methodCall(smali = "Landroid/view/View;->findFocus()Landroid/view/View;"),
        methodCall(
            smali = "Landroid/view/View;->onCheckIsTextEditor()Z",
            location = MatchAfterWithin(5),
        ),
        fieldAccess(
            opcode = Opcode.IGET,
            definingClass = "Landroid/graphics/Rect;",
            name = "bottom",
        ),
    ),
)

@RequireAppVersion(minVersion = "21.46.000")
internal object PageBottomMarginFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Landroid/graphics/Rect;", "Z"),
    filters = listOf(
        methodCall(smali = "Landroid/view/View;->findFocus()Landroid/view/View;"),
        methodCall(
            smali = "Landroid/view/View;->onCheckIsTextEditor()Z",
            location = MatchAfterWithin(5),
        ),
        fieldAccess(opcode = Opcode.IGET, definingClass = "Landroid/graphics/Rect;", name = "bottom"),
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            parameters = listOf("Landroid/view/View;"),
            returnType = "I",
            location = MatchAfterWithin(10),
        ),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
    ),
)

@get:RequireAppVersion(minVersion = "21.46.000")
internal val pageKeyboardHeightMethod = findMethodDirect {
    PageBottomMarginFingerprint.instructionMatches[3].instruction.methodRef!!
}

@RequireAppVersion(minVersion = "20.26.000")
@StrictQuery
internal object FeedListPaddingFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(
            definingClass = "Landroid/support/v7/widget/RecyclerView;",
            name = "setClipToPadding",
        ),
        methodCall(
            definingClass = "Landroid/support/v7/widget/RecyclerView;",
            name = "setPadding",
            location = MatchAfterImmediately(),
        ),
    ),
)

@RequireAppVersion(minVersion = "21.30.000")
internal object PageListCreationFingerprint : Fingerprint(
    filters = listOf(
        literal(45708229L),
        opcode(Opcode.IF_NEZ, location = MatchAfterWithin(30)),
        methodCall(
            definingClass = "Landroid/support/v7/widget/RecyclerView;",
            name = "addOnAttachStateChangeListener",
            location = MatchAfterWithin(40),
        ),
    ),
)

@get:StrictQuery
internal val searchResultsListBottomPaddingMethods = findMethodListDirect {
    val searchCls = SearchResultsFragmentOnCreateViewFingerprint().declaredClass!!.name
    findMethod {
        matcher {
            returnType = "void"
            usingFields {
                add {
                    declaredClass = searchCls
                    type = "android.support.v7.widget.RecyclerView"
                }
            }
            addInvoke {
                declaredClass = "android.support.v7.widget.RecyclerView"
                name = "getPaddingRight"
            }
            addInvoke {
                declaredClass = "android.support.v7.widget.RecyclerView"
                name = "setPadding"
            }
        }
    }
}

@get:RequireAppVersion(maxVersion = "21.46.000")
internal val pageBottomMarginConstructor = findMethodDirect {
    val match = PageBottomMarginLegacyFingerprint.match()
    match.method.instructions.drop(match.instructionMatches.last().index + 1).first {
        it.methodRef?.name == "<init>" &&
            it.methodRef?.paramTypes?.map { t -> t.descriptor } == listOf("I", "I", "[B")
    }.methodRef!!
}

@get:RequireAppVersion(maxVersion = "21.46.000")
internal val pageKeyboardInsetsMethod = findMethodDirect {
    val match = PageBottomMarginLegacyFingerprint.match()
    val instructions = match.method.instructions
    instructions.subList(
        match.instructionMatches[1].index + 1,
        match.instructionMatches.last().index,
    ).last {
        it.opcode in listOf(Opcode.INVOKE_STATIC.opCode, Opcode.INVOKE_STATIC_RANGE.opCode) &&
            it.methodRef?.paramTypes?.map { t -> t.descriptor } == listOf("Landroid/view/View;")
    }.methodRef!!
}
