package io.github.a092devs.nexfusion.nexfusion.reddit

import app.morphe.extension.reddit.patches.HideNavigationButtonsPatch as ExtHideNav
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.newInstance
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

internal object BottomNavScreenListBuilderFingerprint : Fingerprint(
    definingClass = "Lcom/reddit/launch/bottomnav/BottomNavScreen;",
    returnType = "L",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    filters = listOf(
        newInstance("Ljava/util/ArrayList;"),
        methodCall(
            opcode = Opcode.INVOKE_INTERFACE,
            smali = "Ljava/util/Iterator;->hasNext()Z",
        ),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            type = "Lcom/reddit/launch/bottomnav/BottomNavTab;",
        ),
    ),
)

val HideNavigationButtons = patch(
    name = "Hide Reddit navigation buttons",
    description = "Hides selected buttons (Games, Answers, Chat, Communities, Create) from Reddit's navigation bar.",
    use = false,
) {
    val listBuilder = BottomNavScreenListBuilderFingerprint.memberOrNull ?: return@patch
    val tabClass = runCatching {
        classLoader.loadClass("com.reddit.launch.bottomnav.BottomNavTab")
    }.getOrNull()
    val arrayListAdd = ArrayList::class.java.getDeclaredMethod("add", Any::class.java)

    XposedBridge.hookMethod(
        listBuilder,
        scopedHook(arrayListAdd) {
            before { param ->
                val item = param.args.getOrNull(0) ?: return@before
                val tabEnum: Enum<*>? = when {
                    item is Enum<*> -> item
                    else -> {
                        val fields = generateSequence<Class<*>>(item.javaClass) { it.superclass }
                            .flatMap { it.declaredFields.asSequence() }
                            .toList()
                        val field = (if (tabClass != null) fields.firstOrNull { it.type == tabClass } else null)
                            ?: fields.firstOrNull { Enum::class.java.isAssignableFrom(it.type) }
                        field?.apply { isAccessible = true }?.get(item) as? Enum<*>
                    }
                }
                if (ExtHideNav.hideNavigationTab(tabEnum)) {
                    param.result = false
                }
            }
        },
    )
}
