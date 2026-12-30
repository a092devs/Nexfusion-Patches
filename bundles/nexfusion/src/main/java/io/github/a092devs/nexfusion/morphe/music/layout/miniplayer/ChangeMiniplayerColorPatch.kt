/*
 * Copyright 2026 NexFusion contributors
 */

package io.github.a092devs.nexfusion.morphe.music.layout.miniplayer

import android.view.View
import app.morphe.extension.music.patches.ChangeMiniplayerColorPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.music.video.information.musicVideoIdHooks
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import java.lang.reflect.Proxy

private object ColorMiniPlayerConstructorFingerprint : Fingerprint(
    name = "<init>",
    filters = listOf(
        resourceLiteral(ResourceType.ID, "mini_player_play_pause_replay_button"),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            name = "findViewById",
            location = MatchAfterWithin(5)
        ),
        string("sharedToggleMenuItemMutations")
    )
)

private object ColorSwitchToggleFingerprint : Fingerprint(
    classFingerprint = ColorMiniPlayerConstructorFingerprint,
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "J"),
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_STATIC, smali = "Lj$/time/Duration;->ofMillis(J)Lj$/time/Duration;"),
        fieldAccess(opcode = Opcode.SGET_OBJECT, location = MatchAfterWithin(5)),
        opcode(Opcode.IF_NE, location = MatchAfterWithin(3)),
        opcode(Opcode.IGET_OBJECT, location = MatchAfterImmediately()),
        opcode(Opcode.GOTO, location = MatchAfterWithin(5)),
        fieldAccess(opcode = Opcode.IGET, type = "I", location = MatchAfterWithin(5)),
        fieldAccess(opcode = Opcode.IGET_OBJECT, type = "L", location = MatchAfterWithin(5))
    )
)

private object ColorMiniplayerResetColorsFingerprint : Fingerprint(
    classFingerprint = ColorMiniPlayerConstructorFingerprint,
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET, definingClass = "this", type = "I"),
        fieldAccess(opcode = Opcode.IGET, definingClass = "this", type = "I", location = MatchAfterImmediately()),
        opcode(Opcode.IF_EQ, location = MatchAfterWithin(2)),
        fieldAccess(opcode = Opcode.IPUT, definingClass = "this", type = "I", location = MatchAfterImmediately())
    )
)

private object ColorNavigationBarTabLayoutFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        string("FEmusic_radio_builder"),
        resourceLiteral(ResourceType.COLOR, "ytm_color_grey_12"),
        methodCall(name = "setBackgroundColor")
    )
)

private val ColorMiniplayerField = findFieldDirect {
    ColorMiniplayerResetColorsFingerprint.instructionMatches[1].instruction.fieldRef!!
}

val ChangeMiniplayerColor = patch(
    name = "Change miniplayer color",
    description = "Adds an option to change the miniplayer background color to match the fullscreen player."
) {
    dependsOn(SettingsHook)
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_change_miniplayer_color")
    )

    musicVideoIdHooks.add { videoId ->
        ChangeMiniplayerColorPatch.newVideoLoaded(videoId)
    }

    runCatching {
        val ctor = ColorMiniPlayerConstructorFingerprint.method
        val colorField = runCatching {
            ::ColorMiniplayerField.field.apply { isAccessible = true }
        }.getOrNull()

        ctor.hookMethod {
            after { param ->
                val instance = param.thisObject ?: return@after
                val accessProxy = Proxy.newProxyInstance(
                    instance.javaClass.classLoader,
                    arrayOf(ChangeMiniplayerColorPatch.MiniplayerAccess::class.java)
                ) { _, method, args ->
                    if (method.name == "patch_setDefaultColor" && args != null && args.isNotEmpty()) {
                        val defaultColor = args[0] as Int
                        colorField?.setInt(instance, defaultColor)
                    }
                    null
                } as ChangeMiniplayerColorPatch.MiniplayerAccess
                ChangeMiniplayerColorPatch.setDefaultMiniplayerColor(accessProxy, 0)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "ChangeMiniplayerColor: MiniPlayerConstructor hook skipped" }
    }

    runCatching {
        ColorSwitchToggleFingerprint.hookMethod {
            before {
                if (ChangeMiniplayerColorPatch.changeMiniplayerColor()) {
                    ChangeMiniplayerColorPatch.onMiniplayerEmpty()
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "ChangeMiniplayerColor: SwitchToggleColor hook skipped" }
    }

    runCatching {
        val navMethod = ColorNavigationBarTabLayoutFingerprint.method
        val setBg = View::class.java.getMethod("setBackgroundColor", Int::class.javaPrimitiveType)
        val inHook = ThreadLocal.withInitial { false }
        navMethod.hookMethod {
            before { inHook.set(true) }
            after { inHook.set(false) }
        }
        setBg.hookMethod {
            before { param ->
                if (inHook.get() != true) return@before
                val view = param.thisObject as? View ?: return@before
                val color = param.args[0] as Int
                ChangeMiniplayerColorPatch.registerNavigationBar(view, color)
                param.args[0] = ChangeMiniplayerColorPatch.overrideNavigationBarColor(color)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "ChangeMiniplayerColor: NavigationBarTabLayout hook skipped" }
    }
}
