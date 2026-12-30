/*
 * Copyright 2026 NexFusion contributors
 */

package io.github.a092devs.nexfusion.morphe.youtube.layout.player.playlistpanel

import app.morphe.extension.youtube.patches.FullscreenPlaylistPanelPatch as ExtensionFullscreenPlaylistPanelPatch
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XC_MethodHook.MethodHookParam
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.engagement.EngagementPanelHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.patch

private object PanelRefusedFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Z",
    parameters = listOf("L", "L", "L", "L", "L"),
    filters = listOf(literal(45673598L)),
)

private object PanelRefusedConfigFingerprint : Fingerprint(
    classFingerprint = PanelRefusedFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Z",
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_STATIC, parameters = listOf("L"), returnType = "L"),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, location = MatchAfterImmediately()),
    ),
)

val FullscreenPlaylistPanel = patch(
    name = "Fullscreen playlist panel",
    description = "Adds an option to show the playlist panel over the fullscreen player on tablets, instead of exiting fullscreen.",
    use = false,
) {
    dependsOn(
        EngagementPanelHook,
    )

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_fullscreen_playlist_panel")
    )

    runCatching {
        PanelExitsFullscreenFingerprint.memberOrNull?.let { member ->
            XposedBridge.hookMethod(member, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (ExtensionFullscreenPlaylistPanelPatch.keepFullscreen()) {
                        param.result = false
                    }
                }
            })
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion YouTube: Fullscreen playlist panel hook skipped" } }

    runCatching {
        PanelRefusedConfigFingerprint.hookMethod {
            after { param ->
                val orig = param.result as? Boolean ?: return@after
                param.result = ExtensionFullscreenPlaylistPanelPatch.useFullscreenOverlay(orig)
            }
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion YouTube: PanelRefusedConfig hook skipped" } }
}
