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
    val inHook = ThreadLocal.withInitial { false }

    XposedBridge.hookMethod(
        listBuilder,
        scopedHook(arrayListAdd) {
            before { param ->
                if (inHook.get() == true) return@before
                inHook.set(true)
                try {
                    val item = param.args.getOrNull(0) ?: return@before
                    val tabEnum: Enum<*>? = if (item is Enum<*>) {
                        item
                    } else {
                        var found: Enum<*>? = null
                        var cls: Class<*>? = item.javaClass
                        while (cls != null && cls != Any::class.java && found == null) {
                            val fields = cls.declaredFields
                            if (tabClass != null) {
                                for (f in fields) {
                                    if (f.type == tabClass) {
                                        f.isAccessible = true
                                        found = f.get(item) as? Enum<*>
                                        break
                                    }
                                }
                            }
                            if (found == null) {
                                for (f in fields) {
                                    if (Enum::class.java.isAssignableFrom(f.type)) {
                                        f.isAccessible = true
                                        found = f.get(item) as? Enum<*>
                                        if (found != null) break
                                    }
                                }
                            }
                            cls = cls.superclass
                        }
                        found
                    }
                    if (ExtHideNav.hideNavigationTab(tabEnum)) {
                        param.result = false
                    }
                } finally {
                    inHook.set(false)
                }
            }
        },
    )
}
