/*
 * Copyright 2026 Morphe / NexFusion contributors
 * https://github.com/MorpheApp/morphe-patches/pull/6359
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package io.github.a092devs.nexfusion.morphe.youtube.interaction.sleeptimer

import app.morphe.extension.youtube.videoplayer.SleepTimerButton as ExtensionSleepTimerButton
import com.google.protobuf.MessageLite
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XC_MethodHook.MethodHookParam
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay.addPlayerOverlayPreferences
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.buttons.playerOverlayButtonsHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.commandrouter.CommandRouterHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols.LegacyPlayerControls
import io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols.addPlayerTopButton
import io.github.a092devs.nexfusion.patch
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Proxy

internal object PlayerSettingsMenuShowFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/view/View;", "I", "Ljava/util/Set;"),
)

internal object PlayerSettingsMenuMergeFingerprint : Fingerprint(
    classFingerprint = PlayerSettingsMenuShowFingerprint,
    accessFlags = listOf(AccessFlags.STATIC),
    returnType = "L",
    parameters = listOf("L", "L"),
)

internal object PlayerSettingsMenuConstructorFingerprint : Fingerprint(
    classFingerprint = PlayerSettingsMenuShowFingerprint,
    name = "<init>",
    filters = listOf(
        methodCall(smali = "Ljava/lang/Object;-><init>()V"),
    ),
)

@Volatile
private var cachedMenuFields: Array<Field>? = null

val SleepTimerButton = patch(
    name = "Sleep timer button",
    description = "Adds an option to display a button in the video player that opens the sleep timer.",
    use = false,
) {
    dependsOn(
        LegacyPlayerControls,
        playerOverlayButtonsHook,
        CommandRouterHook,
    )

    addPlayerOverlayPreferences(
        SwitchPreference("morphe_sleep_timer_button"),
    )

    addPlayerTopButton(ExtensionSleepTimerButton::initializeTopButton)

    runCatching {
        val mergeMethod = runCatching {
            PlayerSettingsMenuMergeFingerprint.memberOrNull as? Method
        }.getOrNull() ?: return@runCatching
        val menuTypeName = mergeMethod.returnType.name
        val ctor = runCatching {
            PlayerSettingsMenuConstructorFingerprint.memberOrNull
        }.getOrNull() ?: return@runCatching

        val proxyInterface = ExtensionSleepTimerButton.PlayerSettingsMenu::class.java
        XposedBridge.hookMethod(ctor, object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val instance = param.thisObject ?: return
                val fields = cachedMenuFields ?: instance.javaClass.declaredFields
                    .filter { it.type.name == menuTypeName }
                    .onEach { it.isAccessible = true }
                    .toTypedArray()
                    .also { cachedMenuFields = it }

                val proxy = Proxy.newProxyInstance(
                    proxyInterface.classLoader,
                    arrayOf(proxyInterface),
                ) { _, method, _ ->
                    when (method.name) {
                        "patch_getMenus" -> Array<MessageLite?>(fields.size) { index ->
                            fields[index].get(instance) as? MessageLite
                        }
                        "toString" -> "SleepTimerButton.PlayerSettingsMenuProxy($instance)"
                        "hashCode" -> System.identityHashCode(instance)
                        "equals" -> false
                        else -> null
                    }
                } as ExtensionSleepTimerButton.PlayerSettingsMenu

                ExtensionSleepTimerButton.setPlayerSettingsMenu(proxy)
            }
        })
    }.onFailure { PatcherLog.info(it) { "NexFusion YouTube: SleepTimerButton setup skipped" } }
}
