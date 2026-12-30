/*
 * Copyright 2026 NexFusion contributors
 */

package io.github.a092devs.nexfusion.morphe.music.interaction.remember.shufflestate

import app.morphe.extension.music.patches.AlbumShufflePatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.music.video.information.musicVideoTimeHooks
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.patch

private val AlbumShuffleControllerSetStateMethod = findMethodDirect {
    val shuffleClass = ShuffleOnClickFingerprint.instructionMatches.first().instruction.methodRef!!.className
    val shuffleEnum = ShuffleEnumFingerprint().declaredClass!!.descriptor
    Fingerprint(
        definingClass = "L${shuffleClass.replace('.', '/')};",
        returnType = "V",
        parameters = listOf(shuffleEnum),
        filters = listOf(
            fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this"),
            methodCall(name = "ordinal")
        )
    )()
}

val AlbumShuffle = patch(
    name = "Remember album shuffle state",
    description = "Adds an option to remember the shuffle state when playing albums."
) {
    dependsOn(SettingsHook)
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_remember_album_shuffle_state")
    )

    musicVideoTimeHooks.add { time ->
        AlbumShufflePatch.onPlaybackTime(time)
    }

    runCatching {
        ShuffleOnClickFingerprint.hookMethod {
            before {
                AlbumShufflePatch.onShuffleClick()
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "AlbumShuffle: ShuffleOnClick hook skipped" }
    }

    runCatching {
        ::AlbumShuffleControllerSetStateMethod.hookMethod {
            after { param ->
                val state = param.args.firstOrNull() as? Enum<*> ?: return@after
                AlbumShufflePatch.onShuffleStateChanged(state)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "AlbumShuffle: ShuffleControllerSetState hook skipped" }
    }
}
