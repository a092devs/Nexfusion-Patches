package io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.navigation

import io.github.a092devs.nexfusion.RequireAppVersion
import io.github.a092devs.nexfusion.SkipTest
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.OpcodesFilter
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.StrictQuery
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.shorts.ShortsBottomBarContainerFingerprint

/**
 * Sets the bottom padding of the navigation bar to the bottom window inset, the room for
 * the system navigation buttons when the bar is drawn behind them. The bar height also grows
 * by the same value, which is first stored in a field of the bar.
 */
@SkipTest
internal object NavigationBarBottomPaddingFingerprint : Fingerprint(
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IPUT,
            definingClass = "Lcom/google/android/libraries/youtube/rendering/ui/pivotbar/PivotBar;",
            type = "I"
        ),
        methodCall(
            definingClass = "Lcom/google/android/libraries/youtube/rendering/ui/pivotbar/PivotBar;",
            name = "setPadding",
            location = MatchAfterWithin(10)
        )
    )
)

internal val navigationBarBottomPaddingMethods = findMethodListDirect {
    NavigationBarBottomPaddingFingerprint.matchAll().map { it.method }
}

internal val navigationBarBottomPaddingField = findFieldDirect {
    NavigationBarBottomPaddingFingerprint.matchAll().map {
        it.instructionMatches.first().instruction.fieldRef!!
    }.distinctBy { it.descriptor }.single()
}

internal val navigationBarRelayoutMethods = findMethodListDirect {
    val paddingField = navigationBarBottomPaddingField()
    NavigationBarBottomPaddingFingerprint.matchAll().map { match ->
        // The stored padding is consumed by the immediately following height update.
        val instruction = match.method.instructions[match.instructionMatches.first().index + 1]
        check(instruction.opcode == Opcode.INVOKE_VIRTUAL.opCode ||
                instruction.opcode == Opcode.INVOKE_VIRTUAL_RANGE.opCode)
        val reference = instruction.methodRef!!
        check(reference.declaredClass!!.descriptor == paddingField.declaredClass!!.descriptor &&
                reference.returnType!!.descriptor == "V" && reference.paramTypes.isEmpty())
        // A cross-dex method reference may have no body; resolve its definition before checking it.
        Fingerprint(
            definingClass = reference.declaredClass!!.descriptor,
            name = reference.name,
            returnType = "V",
            parameters = emptyList()
        ).match().method.also { method ->
            check(method.instructions.any {
                it.opcode == Opcode.IGET.opCode &&
                        it.fieldRef?.descriptor == paddingField.descriptor
            })
        }
    }.distinctBy { it.descriptor }
}

internal object CreatePivotBarFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    returnType = "V",
    parameters = listOf(
        "Lcom/google/android/libraries/youtube/rendering/ui/pivotbar/PivotBar;",
        "Landroid/widget/TextView;",
        "Ljava/lang/CharSequence;",
    ),
    filters = OpcodesFilter.opcodesToFilters(
        Opcode.INVOKE_VIRTUAL,
        Opcode.RETURN_VOID,
    ),
)

internal object AutoHideNavigationBarOnFeedScrollingFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/support/v7/widget/RecyclerView;", "I", "I"),
    filters = listOf(
        methodCall("Landroid/view/ViewConfiguration;->get(Landroid/content/Context;)Landroid/view/ViewConfiguration;"),
        methodCall(
            smali = "Landroid/view/ViewConfiguration;->getScaledTouchSlop()I",
            location = MatchAfterWithin(5)
        )
    )
)

internal object AutoHideNavigationBarOnDismissMiniplayerFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("F"),
    filters = listOf(
        literal(2),
        methodCall(
            smali = "Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;",
            location = MatchAfterWithin(5)
        ),
        methodCall(
            smali = "Ljava/util/Set;->iterator()Ljava/util/Iterator;",
            location = MatchAfterWithin(5)
        ),
        methodCall(
            smali = "Ljava/util/Iterator;->hasNext()Z",
            location = MatchAfterWithin(5)
        ),
        methodCall(
            smali = "Ljava/util/Iterator;->next()Ljava/lang/Object;",
            location = MatchAfterWithin(5)
        )
    )
)

internal object PageBottomMarginFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Landroid/graphics/Rect;", "Z"),
    filters = listOf(
        methodCall(smali = "Landroid/view/View;->findFocus()Landroid/view/View;"),
        methodCall(
            smali = "Landroid/view/View;->onCheckIsTextEditor()Z",
            location = MatchAfterWithin(5)
        ),
        fieldAccess(
            opcode = Opcode.IGET,
            definingClass = "Landroid/graphics/Rect;",
            name = "bottom"
        ),
        // Keyboard height.
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            parameters = listOf("Landroid/view/View;"),
            returnType = "I",
            location = MatchAfterWithin(10)
        ),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately())
    )
)

internal object PageBottomMarginLegacyFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Landroid/graphics/Rect;"),
    filters = listOf(
        methodCall(smali = "Landroid/view/View;->findFocus()Landroid/view/View;"),
        methodCall(
            smali = "Landroid/view/View;->onCheckIsTextEditor()Z",
            location = MatchAfterWithin(5)
        ),
        fieldAccess(
            opcode = Opcode.IGET,
            definingClass = "Landroid/graphics/Rect;",
            name = "bottom"
        )
    )
)

@RequireAppVersion(minVersion = "20.26.000")
@StrictQuery
internal object FeedListPaddingFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(
            definingClass = "Landroid/support/v7/widget/RecyclerView;",
            name = "setClipToPadding"
        ),
        methodCall(
            definingClass = "Landroid/support/v7/widget/RecyclerView;",
            name = "setPadding",
            location = MatchAfterImmediately()
        )
    )
)

internal object NavigationBarBlurDrawFingerprint : Fingerprint(
    classFingerprint = Fingerprint(
        filters = listOf(
            string("frostedGlassRenderNode")
        )
    ),
    name = "draw",
    returnType = "V",
    parameters = listOf("Landroid/graphics/Canvas;"),
    filters = listOf(
        methodCall(smali = "Landroid/graphics/Canvas;->isHardwareAccelerated()Z"),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        methodCall(smali = "Landroid/view/View;->draw(Landroid/graphics/Canvas;)V")
    )
)

internal val shortsBottomRoomConstructor = findMethodDirect {
    val method = ShortsBottomBarContainerFingerprint()
    val getHeightIdx = method.instructions.indexOfFirst { it.methodRef?.name == "getHeight" }
    method.instructions.drop(getHeightIdx + 1).first {
        it.opcode in listOf(Opcode.INVOKE_DIRECT.opCode, Opcode.INVOKE_DIRECT_RANGE.opCode) &&
                it.methodRef?.name == "<init>"
    }.methodRef!!.also { constructor ->
        check(constructor.paramTypes.zipWithNext().any { (view, height) ->
            view.descriptor == "Landroid/view/View;" && height.descriptor == "I"
        })
    }
}

internal val pageBottomMarginConstructor = findMethodDirect {
    val match = runCatching { PageBottomMarginFingerprint.match() }.getOrNull()
        ?: PageBottomMarginLegacyFingerprint.match()
    match.method.instructions.drop(match.instructionMatches.last().index + 1).first {
        it.methodRef?.name == "<init>" &&
                it.methodRef?.paramTypes?.map { it.descriptor } == listOf("I", "I", "[B")
    }.methodRef!!
}

internal val pageKeyboardInsetsMethod = findMethodDirect {
    val match = runCatching { PageBottomMarginFingerprint.match() }.getOrNull()
        ?: PageBottomMarginLegacyFingerprint.match()
    val instructions = match.method.instructions
    // Newer targets read the keyboard inset through a helper without calling getRootView.
    // Both forms occur only on the keyboard branch, immediately before the Rect.bottom fallback.
    instructions.subList(
        match.instructionMatches[1].index + 1,
        match.instructionMatches.last().index
    ).last {
        it.opcode in listOf(Opcode.INVOKE_STATIC.opCode, Opcode.INVOKE_STATIC_RANGE.opCode) &&
                it.methodRef?.paramTypes?.map { it.descriptor } == listOf("Landroid/view/View;")
    }.methodRef!!
}

object PivotBarRendererFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    parameters = listOf("L"),
    returnType = "Lj$/util/Optional;",
    filters = listOf(
        literal(117501096L),
        opcode(Opcode.IF_NE),
        opcode(Opcode.CHECK_CAST),
        methodCall(
            opcode = Opcode.INVOKE_DIRECT_RANGE,
            definingClass = "this",
            name = "<init>",
            returnType = "V"
        ),
        opcode(Opcode.RETURN_OBJECT)
    )
)

object PivotBarIconOnlyRendererFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    parameters = listOf("L"),
    returnType = "Lj$/util/Optional;",
    filters = listOf(
        literal(117501096L),
        literal(318370163L),
        opcode(Opcode.IF_NE, location = MatchAfterWithin(3)),
        opcode(Opcode.CHECK_CAST, location = MatchAfterWithin(6)),
        methodCall(
            opcode = Opcode.INVOKE_DIRECT_RANGE,
            definingClass = "this",
            name = "<init>",
            returnType = "V"
        )
    )
)

object PivotBarRendererListFingerprint : Fingerprint(
    parameters = listOf("L"),
    returnType = "V",
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            definingClass = "this",
            type = "L"
        ),
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            parameters = listOf("L"),
            returnType = "L"
        ),
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this",
            type = "L"
        ),
        methodCall(smali = "Ljava/lang/Class;->isInstance(Ljava/lang/Object;)Z")
    )
)

internal val pivotBarRendererListBuilderMethod = findMethodDirect {
    PivotBarRendererListFingerprint.instructionMatches[1].instruction.methodRef!!
}

object MoreCommentsIconFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Landroid/view/View;",
    parameters = listOf(),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "more_comments_icon"),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            name = "findViewById"
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately())
    )
)

internal object BrowseResponseTabsFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL, AccessFlags.DECLARED_SYNCHRONIZED),
    returnType = "L",
    parameters = listOf(),
    filters = listOf(
        literal(58173949L),
        methodCall(name = "stream"),
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this"
        )
    )
)

internal object PivotBarItemProtoFactoryFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "L",
    parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;", "L", "Z"),
    filters = listOf(
        literal(117501096L)
    )
)

internal object NavigationBarBlurTintCallFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/libraries/youtube/rendering/ui/pivotbar/PivotBar;",
    filters = listOf(
        methodCall(smali = "Landroid/content/res/TypedArray;->getColor(II)I"),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = listOf("I"),
            returnType = "V",
            location = MatchAfterImmediately()
        ),
        methodCall(
            smali = "Lcom/google/android/libraries/youtube/rendering/ui/pivotbar/PivotBar;->setBackground(Landroid/graphics/drawable/Drawable;)V",
            location = MatchAfterWithin(3)
        )
    )
)

internal object NavigationBarBlurTintFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("I"),
    filters = listOf(
        methodCall(smali = "Landroid/graphics/Paint;->setColor(I)V"),
        methodCall(smali = "Landroid/graphics/Paint;->setAlpha(I)V", location = MatchAfterWithin(4))
    )
)

internal val navigationBarBlurTintMethod = findMethodDirect {
    NavigationBarBlurTintCallFingerprint.match().instructionMatches[2].instruction.methodRef!!
}

internal object ToolBarButtonFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        resourceLiteral(ResourceType.ID, "menu_item_view"),
        methodCall(smali = "Landroid/view/MenuItem;->setShowAsAction(I)V"),
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            returnType = "L",
            parameters = listOf("I")
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, MatchAfterImmediately()),
        methodCall(
            opcode = Opcode.INVOKE_INTERFACE,
            returnType = "I",
            parameters = listOf("L")
        ),
        opcode(Opcode.MOVE_RESULT, MatchAfterImmediately()),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            type = "Landroid/widget/ImageView;",
            location = MatchAfterWithin(6)
        ),
        methodCall(
            definingClass = "Landroid/content/res/Resources;",
            name = "getDrawable",
            location = MatchAfterWithin(10)
        )
    )
)

internal val toolBarEnumLookupMethod = findMethodDirect {
    ToolBarButtonFingerprint.match().instructionMatches[2].instruction.methodRef!!
}

internal val toolBarImageViewField = findFieldDirect {
    ToolBarButtonFingerprint.match().instructionMatches[6].instruction.fieldRef!!
}

private object OldSearchButtonAccessibilityLabelFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/CharSequence;",
    parameters = listOf(),
    filters = listOf(
        resourceLiteral(ResourceType.STRING, "menu_search")
    )
)

internal object OldSearchButtonVisibilityFingerprint : Fingerprint(
    classFingerprint = OldSearchButtonAccessibilityLabelFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_INTERFACE,
            smali = "Landroid/view/MenuItem;->setShowAsAction(I)V"
        )
    )
)

internal object SearchResultButtonVisibilityFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Landroid/view/View;",
    filters = listOf(
        literal(45423782L),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            smali = "Landroid/view/View;->setOnClickListener(Landroid/view/View\$OnClickListener;)V"
        )
    )
)

internal object TopBarRendererSecondaryFilterFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_INTERFACE,
            smali = "Ljava/util/List;->iterator()Ljava/util/Iterator;"
        ),
        literal(120823052L)
    )
)
