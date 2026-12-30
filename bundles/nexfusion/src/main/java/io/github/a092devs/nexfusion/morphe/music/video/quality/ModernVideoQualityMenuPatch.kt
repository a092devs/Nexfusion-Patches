/*
 * Copyright 2026 NexFusion contributors
 */

package io.github.a092devs.nexfusion.morphe.music.video.quality

import app.morphe.extension.music.patches.ModernVideoQualityMenuPatch
import app.morphe.extension.music.patches.RememberVideoQualityPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchFirst
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import java.lang.reflect.Proxy

private object ModernMenuSheetShowMenuFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("L", "Ljava/lang/Object;", "L", "L"),
    filters = listOf(
        string("MUSIC_MENU_BOTTOM_SHEET_FRAGMENT_TAG")
    )
)

private object ModernVideoQualityListFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    parameters = listOf("I", "L", "Ljava/lang/String;", "Z", "L")
)

private val modernVideoQualityMenuClass = findMethodDirect {
    val qDesc = ModernVideoQualityListFingerprint().declaredClass!!.descriptor
    Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf("[$qDesc", "I", "Z"),
        filters = listOf(
            fieldAccess(
                opcode = Opcode.IPUT_OBJECT,
                definingClass = "this",
                type = "[$qDesc",
                location = MatchFirst()
            )
        )
    )()
}

private object ModernMenuItemOnClickFingerprint : Fingerprint(
    name = "onClick",
    returnType = "V",
    parameters = listOf("Landroid/view/View;"),
    filters = listOf(
        string("MENU_ITEM_CLICKED")
    )
)

val ModernVideoQualityMenu = patch(
    name = "Modern video quality menu",
    description = "Adds an option to use the modern video quality menu."
) {
    dependsOn(SettingsHook)
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_modern_video_quality_menu")
    )

    runCatching {
        val showMenuMethod = ModernMenuSheetShowMenuFingerprint.method
        val paramTypes = showMenuMethod.parameterTypes
        val rendererType = paramTypes[0]
        val thirdType = paramTypes[2]

        showMenuMethod.hookMethod {
            before { param ->
                val sheetInstance = param.thisObject ?: return@before
                val logger = param.args[3]
                val thirdDefault = if (thirdType == Boolean::class.javaPrimitiveType) false else null

                val menuSheetProxy = Proxy.newProxyInstance(
                    sheetInstance.javaClass.classLoader,
                    arrayOf(ModernVideoQualityMenuPatch.MenuSheet::class.java)
                ) { _, method, args ->
                    if (method.name == "patch_showMenu" && args != null && args.size >= 2) {
                        val bytes = args[0] as ByteArray
                        val callLogger = args[1]
                        val parseFrom = runCatching {
                            rendererType.getMethod("parseFrom", ByteArray::class.java)
                        }.getOrNull() ?: rendererType.declaredMethods.firstOrNull {
                            it.parameterTypes.size == 1 && it.parameterTypes[0] == ByteArray::class.java
                        }
                        val parsed = parseFrom?.invoke(null, bytes)
                        if (parsed != null) {
                            showMenuMethod.invoke(sheetInstance, parsed, null, thirdDefault, callLogger)
                        }
                    }
                    null
                } as ModernVideoQualityMenuPatch.MenuSheet

                ModernVideoQualityMenuPatch.setMenuSheet(menuSheetProxy, logger)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "ModernVideoQualityMenu: MenuSheetShowMenu hook skipped" }
    }

    runCatching {
        ::modernVideoQualityMenuClass.hookMethod {
            after { param ->
                val menu = param.thisObject ?: return@after
                if (menu is RememberVideoQualityPatch.VideoQualityMenuInterface) {
                    ModernVideoQualityMenuPatch.setQualityMenu(menu)
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "ModernVideoQualityMenu: VideoQualityMenu hook skipped" }
    }

    runCatching {
        ModernMenuItemOnClickFingerprint.hookMethod {
            before { param ->
                val view = param.args.firstOrNull() ?: return@before
                ModernVideoQualityMenuPatch.onMenuItemClick(view)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "ModernVideoQualityMenu: MenuItemOnClick hook skipped" }
    }
}
