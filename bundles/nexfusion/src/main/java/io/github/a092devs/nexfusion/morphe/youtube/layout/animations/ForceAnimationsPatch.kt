package io.github.a092devs.nexfusion.morphe.youtube.layout.animations

import android.graphics.Canvas
import android.widget.EditText
import app.morphe.extension.youtube.patches.ForceAnimationsPatch
import app.morphe.extension.youtube.patches.ForceAnimationsPatch.AnimationsMode
import app.morphe.extension.youtube.settings.Settings
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_41_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_49_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_45_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private object AnimationDecisionForCategoryFingerprint : Fingerprint(
    returnType = "L",
    parameters = listOf("L"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET, type = "I"),
        fieldAccess(opcode = Opcode.IGET, type = "I", location = MatchAfterWithin(5)),
        string("#getAnimationDecisionForCategory: no category provided"),
    ),
)

private object FloatingMenuPopupWindowShowFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(definingClass = "Landroid/widget/PopupWindow;", name = "<init>"),
        methodCall(definingClass = "Landroid/widget/PopupWindow;", name = "showAtLocation"),
        methodCall(definingClass = "Landroid/widget/PopupWindow;", name = "setOnDismissListener"),
    ),
)

val ForceAnimations = patch(
    name = "Force animations",
    description = "Adds an option to always turn on or off the app animations that YouTube can turn off, " +
        "such as the player transitions, and to animate the cursor of the search bar.",
    use = false,
) {
    dependsOn(VersionCheck)

    PreferenceScreen.GENERAL.addPreferences(
        ListPreference("morphe_force_animations"),
        SwitchPreference("morphe_animate_search_cursor", summary = true),
    )

    runCatching {
        AnimationDecisionForCategoryFingerprint.hookMethod {
            after { param ->
                val res = param.result ?: return@after
                param.result = ForceAnimationsPatch.getAnimationDecision(res)
            }
        }
    }.onFailure { PatcherLog.info(it) { "ForceAnimations: AnimationDecision hook skipped" } }

    insertLiteralOverride(45694309L, ForceAnimationsPatch::useAnimationDecision)
    if (is_20_41_or_greater && !is_21_45_or_greater) {
        insertLiteralOverride(45728204L, ForceAnimationsPatch::useAnimationDecision)
    }

    if (is_20_49_or_greater) {
        insertLiteralOverride(45744104L) { original ->
            when (Settings.FORCE_ANIMATIONS.get()) {
                AnimationsMode.ALWAYS_ON -> false
                AnimationsMode.ALWAYS_OFF -> true
                else -> original
            }
        }
    }

    runCatching {
        val showMethod = android.widget.PopupWindow::class.java.getMethod(
            "showAtLocation",
            android.view.View::class.java,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
        )
        FloatingMenuPopupWindowShowFingerprint.hookMethod(
            scopedHook(showMethod) {
                before { param ->
                    val popup = param.thisObject as? android.widget.PopupWindow ?: return@before
                    val anchor = param.args.firstOrNull() as? android.view.View ?: return@before
                    ForceAnimationsPatch.setFloatingMenuAnchor(popup, anchor)
                    ForceAnimationsPatch.setFloatingMenuAnimation(popup)
                }
            }
        )
    }.onFailure { PatcherLog.info(it) { "ForceAnimations: FloatingMenu hook skipped" } }

    runCatching {
        val editTextCls = classLoader.loadClass("com.google.android.apps.youtube.app.ui.SearchEditText")
        editTextCls.getDeclaredMethod("onDraw", Canvas::class.java).hookMethod {
            after { param ->
                val et = param.thisObject as? EditText ?: return@after
                val canvas = param.args.firstOrNull() as? Canvas ?: return@after
                ForceAnimationsPatch.drawSearchCursor(et, canvas)
            }
        }
    }.onFailure { PatcherLog.info(it) { "ForceAnimations: SearchEditText onDraw hook skipped" } }
}
