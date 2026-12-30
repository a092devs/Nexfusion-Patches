package io.github.a092devs.nexfusion.morphe.music.misc.playermenu

import android.widget.ImageView
import app.morphe.extension.music.patches.MenuItems
import app.morphe.extension.shared.Logger
import io.github.a092devs.nexfusion.PatchExecutor
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.string
import java.lang.reflect.Modifier

internal object PlayerMenuAppItemsFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/util/List;",
    parameters = listOf("L", "Z"),
    filters = listOf(
        methodCall(name = "isEmpty", parameters = listOf(), returnType = "Z"),
        opcode(Opcode.INSTANCE_OF),
        opcode(Opcode.INSTANCE_OF),
        methodCall(opcode = Opcode.INVOKE_INTERFACE, parameters = listOf(), returnType = "L"),
    ),
)

internal object MenuItemFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        string("toggleMenuItemMutations"),
        fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Landroid/widget/FrameLayout;"),
    ),
)

internal object MenuItemClickFingerprint : Fingerprint(
    classFingerprint = MenuItemFingerprint,
    name = "onClick",
    returnType = "V",
    parameters = listOf("Landroid/view/View;"),
    filters = listOf(
        fieldAccess(definingClass = "this", opcode = Opcode.IGET_OBJECT),
    ),
)

internal object ProtobufClassParseByteArrayFingerprint : Fingerprint(
    name = "parseFrom",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "L",
    parameters = listOf("L", "[B"),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.SGET_OBJECT,
            definingClass = "Lcom/google/protobuf/ExtensionRegistryLite;",
            type = "Lcom/google/protobuf/ExtensionRegistryLite;",
        ),
    ),
)

private val playerMenuAppItemProviderMethod = findMethodDirect {
    PlayerMenuAppItemsFingerprint.instructionMatches.last().instruction.methodRef!!
}

internal fun PatchExecutor.addPlayerMenuItem(
    getMenuItem: (List<*>) -> ByteArray?,
    addMenuItem: (List<*>, Any) -> List<*> = MenuItems::append,
    onMenuItemClick: (Any?) -> Unit,
) {
    runCatching {
        val menuItemCls = ::playerMenuAppItemProviderMethod.method.returnType
        val defaultInstance = menuItemCls.declaredFields
            .first { Modifier.isStatic(it.modifiers) && it.type == menuItemCls }
            .apply { isAccessible = true }
            .get(null)
        val parseFromMethod = ProtobufClassParseByteArrayFingerprint.method.apply { isAccessible = true }

        PlayerMenuAppItemsFingerprint.hookMethod {
            after { param ->
                val list = param.result as? List<*> ?: return@after
                val bytes = getMenuItem(list) ?: return@after
                val parsed = parseFromMethod.invoke(null, defaultInstance, bytes) ?: return@after
                param.result = addMenuItem(list, parsed)
            }
        }

        val menuItemClass = MenuItemClickFingerprint.method.declaringClass
        val menuItemField = menuItemClass.declaredFields.first {
            !Modifier.isStatic(it.modifiers) && it.type != Any::class.java && it.type.isAssignableFrom(menuItemCls)
        }.apply { isAccessible = true }
        MenuItemClickFingerprint.hookMethod {
            before { param ->
                val item = menuItemField.get(param.thisObject)
                onMenuItemClick(item)
            }
        }
    }
}

private object MenuItemSetIconFingerprint : Fingerprint(
    classFingerprint = MenuItemFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(smali = "Landroid/widget/ImageView;->setImageResource(I)V"),
        methodCall(
            smali = "Landroid/widget/ImageView;->setImageDrawable(Landroid/graphics/drawable/Drawable;)V",
            location = MatchAfterWithin(5),
        ),
    ),
)

internal fun PatchExecutor.addMenuItemIconHook(
    setMenuItemIcon: (Any?, ImageView) -> Unit,
) {
    runCatching {
        val targetClass = MenuItemSetIconFingerprint.method.declaringClass
        val imageViewField = targetClass.declaredFields.firstOrNull {
            !Modifier.isStatic(it.modifiers) && ImageView::class.java.isAssignableFrom(it.type)
        }?.apply { isAccessible = true }
        val itemField = targetClass.declaredFields.firstOrNull {
            (!Modifier.isStatic(it.modifiers) &&
                !it.type.isPrimitive &&
                it.type != Any::class.java &&
                !ImageView::class.java.isAssignableFrom(it.type) &&
                !android.view.View::class.java.isAssignableFrom(it.type) &&
                it.type.name.startsWith("com.google.protos")) || it.type.name.length <= 8
        }?.apply { isAccessible = true }

        MenuItemSetIconFingerprint.hookMethod {
            after { param ->
                val icon = imageViewField?.get(param.thisObject) as? ImageView ?: return@after
                val item = itemField?.get(param.thisObject)
                setMenuItemIcon(item, icon)
            }
        }
    }.onFailure {
        Logger.printInfo { "PlayerMenuItem: MenuItemSetIcon hook failed" + ": " + it.message }
    }
}
