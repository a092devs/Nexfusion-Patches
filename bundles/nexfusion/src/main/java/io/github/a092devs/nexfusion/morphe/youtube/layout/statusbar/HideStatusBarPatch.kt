package io.github.a092devs.nexfusion.morphe.youtube.layout.statusbar

import android.app.Activity
import android.app.Dialog
import android.graphics.Rect
import android.view.View
import app.morphe.extension.youtube.patches.HideStatusBarPatch
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_35_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_49_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.shared.YouTubeActivityOnCreateFingerprint
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

private object ShortsPlayerTopInsetPaddingFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(
        methodCall(name = "setPadding"),
        resourceLiteral(ResourceType.ID, "reel_static_header_group"),
        methodCall(name = "setPadding"),
    ),
)

private object DisplayCutoutConstructorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    returnType = "V",
    parameters = listOf("Landroid/graphics/Rect;", "L"),
    filters = listOf(
        string("Null boundingRects")
    )
)

private object WindowInsetsConstructorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    returnType = "V",
    filters = listOf(string("Null mandatorySystemGestureInsets")),
)

private object StatusBarBackgroundShowParentFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(smali = "Landroid/view/View;->bringToFront()V"),
        methodCall(smali = "Landroid/view/View;->getParent()Landroid/view/ViewParent;"),
        methodCall(smali = "Landroid/view/View;->bringToFront()V"),
    ),
)

private object StatusBarBackgroundShowFingerprint : Fingerprint(
    classFingerprint = StatusBarBackgroundShowParentFingerprint,
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("I"),
    filters = listOf(
        methodCall(smali = "Landroid/view/View;->setVisibility(I)V"),
        methodCall(smali = "Landroid/view/View;->setBackgroundColor(I)V"),
    ),
)

private object LiveChatInputDialogShowFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(smali = "Landroid/app/Dialog;->show()V"),
        string("live-chat-message-input"),
    ),
)

private val playerOverlaysInsetsMethod = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    val stableInsetsFieldRef = WindowInsetsConstructorFingerprint.run().instructions.first { ins ->
        ins.fieldRef?.typeName == "android.graphics.Rect"
    }.fieldRef!!
    Fingerprint(
        returnType = "Landroid/graphics/Rect;",
        filters = listOf(
            fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "L${stableInsetsFieldRef.declaredClassName.replace('.', '/')};", name = stableInsetsFieldRef.name),
            methodCall(smali = "Ljava/lang/Math;->max(II)I"),
            methodCall(smali = "Landroid/graphics/Rect;-><init>(IIII)V"),
            methodCall(smali = "Landroid/graphics/Rect;->set(Landroid/graphics/Rect;)V"),
        ),
    ).run()
}

val HideStatusBar = patch(
    name = "Hide status bar",
    description = "Adds an option to hide the system status bar. Swipe down from the top edge to show it for a moment.",
    use = false,
) {
    dependsOn(VersionCheck)

    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_hide_status_bar", summary = true),
        SwitchPreference("morphe_hide_status_bar_avoid_cutout", summary = true),
    )

    io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded(HideStatusBarPatch::class.java)
    if (!is_21_49_or_greater) {
        if (is_21_35_or_greater) {
            insertLiteralOverride(45400535L, HideStatusBarPatch::useEdgeToEdgeTopBar)
            insertLiteralOverride(45830993L, HideStatusBarPatch::useStatusBarScrollColor)
            insertLiteralOverride(45686740L) { orig ->
                HideStatusBarPatch.setEdgeToEdgePages(orig)
                orig
            }
        }
    } else {
        runCatching {
            WindowInsetsConstructorFingerprint.hookMethod {
                before { param ->
                    val rect0 = param.args.getOrNull(0) as? Rect ?: return@before
                    val rect3 = param.args.getOrNull(3) as? Rect ?: return@before
                    HideStatusBarPatch.setWindowInsetsTop(rect0, rect3)
                }
            }
        }
    }

    runCatching {
        YouTubeActivityOnCreateFingerprint.hookMethod {
            before { param ->
                (param.thisObject as? Activity)?.let { HideStatusBarPatch.initialize(it) }
            }
        }
    }

    runCatching {
        val setBg = View::class.java.getMethod("setBackgroundColor", Int::class.javaPrimitiveType)
        StatusBarBackgroundShowFingerprint.hookMethod(
            scopedHook(setBg) {
                after { param ->
                    (param.thisObject as? View)?.let { HideStatusBarPatch.hideStatusBarBackground(it) }
                }
            },
        )
    }

    runCatching {
        val showDialog = Dialog::class.java.getMethod("show")
        LiveChatInputDialogShowFingerprint.hookMethod(
            scopedHook(showDialog) {
                before { param ->
                    (param.thisObject as? Dialog)?.let { HideStatusBarPatch.setLiveChatInputLayout(it) }
                }
            },
        )
    }

    runCatching {
        ::playerOverlaysInsetsMethod.hookMethod {
            after { param ->
                val rect = param.result as? Rect ?: return@after
                param.result = HideStatusBarPatch.getPlayerOverlaysInsets(rect)
            }
        }
    }

    runCatching {
        DisplayCutoutConstructorFingerprint.hookMethod {
            before { param ->
                val rect = param.args.getOrNull(0) as? Rect ?: return@before
                HideStatusBarPatch.setDisplayCutoutInsetTop(rect)
            }
        }
    }

    runCatching {
        ShortsPlayerTopInsetPaddingFingerprint.memberOrNull?.let { m ->
            val inHook = ThreadLocal.withInitial { false }
            XposedBridge.hookMethod(
                m,
                scopedHook(DexMethod("Landroid/view/View;->setPadding(IIII)V").toMember()) {
                    before { param ->
                        if (inHook.get() == true) return@before
                        val view = param.thisObject as? View ?: return@before
                        inHook.set(true)
                        try {
                            HideStatusBarPatch.setShortsPlayerPadding(
                                view,
                                param.args[0] as Int,
                                param.args[1] as Int,
                                param.args[2] as Int,
                                param.args[3] as Int,
                            )
                            param.result = null
                        } finally {
                            inHook.set(false)
                        }
                    }
                },
            )
        }
    }

    runCatching {
        val stableRectCtor = Rect::class.java.getConstructor(
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
        )
        PlayerStableInsetsFingerprint.hookMethod(
            scopedHook(stableRectCtor) {
                after { param ->
                    val rect = param.thisObject as? Rect ?: return@after
                    val updated = HideStatusBarPatch.getPlayerStableInsets(rect)
                    if (updated !== rect) {
                        rect.set(updated)
                    }
                }
            },
        )
    }

    runCatching {
        val subjectField = ::systemUiSubjectField.field.apply { isAccessible = true }
        val notifyMethod = ::systemUiNotifyMethod.method.apply { isAccessible = true }
        SystemUiVisibilityChangedFingerprint.hookMethod {
            after { param ->
                val owner = param.thisObject ?: return@after
                if (HideStatusBarPatch.notifySystemUiChanged()) {
                    val subject = subjectField.get(owner) ?: return@after
                    notifyMethod.invoke(subject, java.lang.Boolean.FALSE)
                }
            }
        }
    }

    runCatching {
        val viewField = ::systemWindowInsetsViewField.field.apply { isAccessible = true }
        val rectCopyCtor = Rect::class.java.getConstructor(Rect::class.java)
        SystemWindowInsetsChangedFingerprint.hookMethod(
            scopedHook(rectCopyCtor) {
                after { param ->
                    val rect = param.thisObject as? Rect ?: return@after
                    val view = outerParam.thisObject?.let { viewField.get(it) } as? View ?: return@after
                    HideStatusBarPatch.setSystemWindowInsetTop(rect, view)
                }
            },
        )
    }
}

private object PlayerStableInsetsFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;", "Ljava/lang/Object;"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            type = "Landroid/graphics/Rect;",
            location = MatchAfterImmediately(),
        ),
        methodCall(name = "isInMultiWindowMode"),
        methodCall(smali = "Landroid/graphics/Rect;-><init>(IIII)V"),
    ),
)

private object SystemUiVisibilityChangedFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(smali = "Landroid/view/View;->setSystemUiVisibility(I)V"),
        fieldAccess(opcode = Opcode.IGET_BOOLEAN),
        fieldAccess(opcode = Opcode.IGET_OBJECT, location = MatchAfterWithin(1)),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = listOf("Ljava/lang/Object;"),
            returnType = "V",
            location = MatchAfterWithin(2),
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = listOf(),
            returnType = "V",
            location = MatchAfterWithin(1),
        ),
        opcode(Opcode.RETURN_VOID, location = MatchAfterImmediately()),
    ),
)

private val systemUiSubjectField = findFieldDirect {
    SystemUiVisibilityChangedFingerprint.instructionMatches[2].instruction.fieldRef!!
}

private val systemUiNotifyMethod = findMethodDirect {
    SystemUiVisibilityChangedFingerprint.instructionMatches[3].instruction.methodRef!!
}

private object SystemWindowInsetsChangedFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(smali = "Landroid/graphics/Rect;-><init>(Landroid/graphics/Rect;)V"),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            definingClass = "this",
            type = "Landroid/view/View;",
            location = MatchAfterImmediately(),
        ),
    ),
)

private val systemWindowInsetsViewField = findFieldDirect {
    SystemWindowInsetsChangedFingerprint.instructionMatches[1].instruction.fieldRef!!
}

