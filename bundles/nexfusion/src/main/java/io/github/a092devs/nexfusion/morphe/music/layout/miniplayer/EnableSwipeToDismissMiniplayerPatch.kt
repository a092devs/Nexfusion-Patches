/*
 * Copyright 2026 NexFusion contributors
 */

package io.github.a092devs.nexfusion.morphe.music.layout.miniplayer

import app.morphe.extension.music.patches.EnableSwipeToDismissMiniplayerPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.music.video.information.musicVideoIdHooks
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch

private object SwipeWatchWhileLayoutFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/music/watchpage/ui/WatchWhileLayout;",
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        opcode(Opcode.NEW_ARRAY),
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            parameters = listOf("[Landroid/view/View;"),
            returnType = "V"
        )
    )
)

private object SwipeMinimizedPlayerFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "L"),
    filters = listOf(
        string("w_st")
    )
)

val EnableSwipeToDismissMiniplayer = patch(
    name = "Enable swipe to dismiss miniplayer",
    description = "Adds an option to enable swiping down to dismiss the miniplayer."
) {
    dependsOn(SettingsHook)
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_enable_swipe_to_dismiss_miniplayer")
    )

    musicVideoIdHooks.add { videoId ->
        EnableSwipeToDismissMiniplayerPatch.newVideoLoaded(videoId)
    }

    runCatching {
        SwipeWatchWhileLayoutFingerprint.hookMethod {
            after {
                EnableSwipeToDismissMiniplayerPatch.enableSwipeToDismissMiniplayer()
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "EnableSwipeToDismissMiniplayer: WatchWhileLayout hook skipped" }
    }

    runCatching {
        SwipeMinimizedPlayerFingerprint.hookMethod {
            before { param ->
                val state = param.args[0] as? Enum<*>
                if (state != null) {
                    EnableSwipeToDismissMiniplayerPatch.onPlayerStateChanged(state)
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "EnableSwipeToDismissMiniplayer: MinimizedPlayer hook skipped" }
    }
}
