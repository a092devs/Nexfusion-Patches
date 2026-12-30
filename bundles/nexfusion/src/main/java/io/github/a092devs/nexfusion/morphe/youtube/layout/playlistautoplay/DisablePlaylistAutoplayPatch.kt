package io.github.a092devs.nexfusion.morphe.youtube.layout.playlistautoplay

import app.morphe.extension.youtube.patches.DisablePlaylistAutoplayPatch as ExtensionDisablePlaylistAutoplayPatch
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object NativeNavigationStateFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    parameters = listOf("Z", "Z", "I", "Z"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IPUT_BOOLEAN, definingClass = "this"),
        fieldAccess(opcode = Opcode.IPUT_BOOLEAN, definingClass = "this", location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT, definingClass = "this", location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT_BOOLEAN, definingClass = "this", location = MatchAfterImmediately()),
        opcode(Opcode.RETURN_VOID, location = MatchAfterImmediately()),
    ),
)

/**
 * Adds an option to stop a playlist from automatically advancing to the next video.
 */
val DisablePlaylistAutoplay = patch(
    name = "Disable playlist autoplay",
    description = "Adds an option to stop a playlist from automatically advancing to the next video.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_disable_playlist_autoplay", summary = true),
    )

    runCatching {
        NativeNavigationStateFingerprint.hookMethod {
            before { param ->
                val repeatMode = param.args.getOrNull(2) as? Int ?: return@before
                ExtensionDisablePlaylistAutoplayPatch.setRepeatMode(repeatMode)
            }
        }
    }

    // The navigation intent wrapper passed to the queue-advancing methods carries the enum;
    // extract it and let the extension decide whether the playlist should advance.
    ::playlistAutoplayNavigationMethods.dexMethodList.forEach { method ->
        runCatching {
            method.hookMethod {
                before { param ->
                    val wrapper = param.args.firstOrNull() ?: return@before
                    val navigationIntent = runCatching {
                        ::playlistAutoplayNavigationIntentField.field.get(wrapper) as? Enum<*>
                    }.getOrNull() ?: return@before

                    if (ExtensionDisablePlaylistAutoplayPatch.shouldSkipPlaylistAutoplay(navigationIntent)) {
                        param.result = null
                    }
                }
            }
        }.onFailure { error ->
            app.morphe.extension.shared.Logger.printDebug {
                "Disable playlist autoplay: hook for $method failed: ${error.message}"
            }
        }
    }
}

