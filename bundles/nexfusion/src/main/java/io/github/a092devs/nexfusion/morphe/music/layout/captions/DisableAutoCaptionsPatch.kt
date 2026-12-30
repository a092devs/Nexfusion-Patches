/*
 * Copyright 2026 NexFusion contributors
 */

package io.github.a092devs.nexfusion.morphe.music.layout.captions

import app.morphe.extension.music.patches.DisableAutoCaptionsPatch as ExtDisableAutoCaptions
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XC_MethodHook.MethodHookParam
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.patch

val DisableAutoCaptions = patch(
    name = "Disable auto captions",
    description = "Adds an option to disable captions from being automatically enabled.",
    use = false,
) {
    io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen.PLAYER.addPreferences(
        io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference("morphe_music_disable_auto_captions", summary = true)
    )
    runCatching {
        SetCaptionTrackFingerprint.memberOrNull?.let { member ->
            XposedBridge.hookMethod(member, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val event = param.args.firstOrNull() ?: return
                    val intFields = event.javaClass.declaredFields.filter {
                        it.type == Int::class.javaPrimitiveType || it.type == java.lang.Integer::class.java
                    }
                    for (field in intFields) {
                        field.isAccessible = true
                        val reason = field.getInt(event)
                        if (!ExtDisableAutoCaptions.disableAutoCaptions(true, reason) ||
                            !ExtDisableAutoCaptions.disableDefaultCaptionTrack(true)
                        ) {
                            param.result = null
                            return
                        }
                    }
                }
            })
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion YT Music: Disable auto captions hook skipped" } }
}
