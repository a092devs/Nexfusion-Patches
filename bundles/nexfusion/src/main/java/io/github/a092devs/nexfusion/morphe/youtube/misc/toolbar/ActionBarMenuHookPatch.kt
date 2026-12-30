package io.github.a092devs.nexfusion.morphe.youtube.misc.toolbar

import android.view.Menu
import app.morphe.extension.youtube.shared.ActionBarMenu
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import java.util.WeakHashMap

private object ActionBarCreateMenuFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "V",
    filters = listOf(
        string("Unhandled menu item %s"),
        opcode(Opcode.RETURN_VOID),
    ),
)

private object ActionBarShowFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        string("[FragmentScopeTopBar] customView already has parent. CustomView: "),
    ),
)

private val ActionBarIconColorMethod = findMethodDirect {
    Fingerprint(
        classFingerprint = ActionBarShowFingerprint,
        accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf("I"),
        filters = listOf(
            methodCall(definingClass = "Landroid/graphics/drawable/Drawable;", name = "setColorFilter"),
        ),
    )()
}

val ActionBarMenuHook = patch(
    description = "Hooks the creation of the action bar menu and the color of its icons.",
) {
    runCatching {
        ActionBarCreateMenuFingerprint.hookMethod {
            before { param ->
                val tint = param.args.getOrNull(2)
                val color = param.args.getOrNull(4) as? Int ?: return@before
                ActionBarMenu.setIconColor(tint, color)
            }
            after { param ->
                val menu = param.args.firstOrNull() as? Menu ?: return@after
                ActionBarMenu.setMenu(menu)
            }
        }
    }.onFailure { PatcherLog.info(it) { "ActionBarMenuHook: createMenu skipped" } }

    runCatching {
        val iconColorMethod = ::ActionBarIconColorMethod.method.apply { isAccessible = true }
        val inCall = ThreadLocal.withInitial { false }
        val wrappers = java.util.Collections.synchronizedMap(WeakHashMap<Any, ActionBarMenu.ActionBarInterface>())
        fun wrap(instance: Any): ActionBarMenu.ActionBarInterface =
            wrappers.getOrPut(instance) {
                ActionBarMenu.ActionBarInterface { color ->
                    inCall.set(true)
                    try {
                        iconColorMethod.invoke(instance, color)
                    } finally {
                        inCall.set(false)
                    }
                }
            }

        iconColorMethod.hookMethod {
            before { param ->
                if (inCall.get() == true) return@before
                val inst = param.thisObject ?: return@before
                val color = param.args.firstOrNull() as? Int ?: return@before
                ActionBarMenu.onActionBarIconColor(wrap(inst), color)
            }
        }
        ActionBarShowFingerprint.hookMethod {
            before { param ->
                val inst = param.thisObject ?: return@before
                ActionBarMenu.onActionBarShown(wrap(inst))
            }
        }
    }.onFailure { PatcherLog.info(it) { "ActionBarMenuHook: iconColor/show skipped" } }
}
