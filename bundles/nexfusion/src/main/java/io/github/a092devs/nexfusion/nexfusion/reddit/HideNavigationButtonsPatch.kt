// Ported from MorpheApp/morphe-patches and jkennethcarino/adobo (GPL-3.0).
// https://github.com/MorpheApp/morphe-patches
// https://github.com/jkennethcarino/adobo
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.reddit

import app.morphe.extension.reddit.patches.HideNavigationButtonsPatch as ExtHideNav
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.newInstance
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.patch
import java.lang.reflect.Method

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
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, smali = "Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z"),
        methodCall(opcode = Opcode.INVOKE_STATIC, parameters = listOf("Ljava/lang/Iterable;"), returnType = "L"),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
        opcode(Opcode.RETURN_OBJECT, location = MatchAfterImmediately()),
    ),
)

internal val bottomNavTabFieldRef = findFieldDirect {
    BottomNavScreenListBuilderFingerprint.instructionMatches[2].instruction.fieldRef!!
}

internal val bottomNavImmutableListMethodRef = findMethodDirect {
    BottomNavScreenListBuilderFingerprint.instructionMatches[4].instruction.methodRef!!
}

val HideNavigationButtons = patch(
    name = "Hide Reddit navigation buttons",
    description = "Hides selected buttons (Games, Answers, Chat, Communities, Create) from Reddit's navigation bar.",
    use = false,
) {
    val listBuilder = BottomNavScreenListBuilderFingerprint.memberOrNull as? Method ?: return@patch
    val tabField = ::bottomNavTabFieldRef.field.apply { isAccessible = true }
    val toImmutableList = ::bottomNavImmutableListMethodRef.method.apply { isAccessible = true }
    val inputType = listBuilder.parameterTypes.firstOrNull() ?: return@patch
    if (!List::class.java.isAssignableFrom(inputType) || toImmutableList.returnType != inputType) return@patch

    XposedBridge.hookMethod(
        listBuilder,
        object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                // The builder consumes Reddit's immutable list of tab models and emits UI items.
                val tabs = param.args[0] as? List<*> ?: return
                val visibleTabs = tabs.filterNot { item ->
                    tabField.declaringClass.isInstance(item) &&
                        (tabField.get(item) as? Enum<*>)?.name?.let(ExtHideNav::isTabRemoved) == true
                }
                if (visibleTabs.size != tabs.size) {
                    param.args[0] = toImmutableList.invoke(null, visibleTabs)
                }
            }
        },
    )
}
