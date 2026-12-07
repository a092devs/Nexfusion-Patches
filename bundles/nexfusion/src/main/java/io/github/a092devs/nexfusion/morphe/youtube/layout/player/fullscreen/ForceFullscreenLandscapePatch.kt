package io.github.a092devs.nexfusion.morphe.youtube.layout.player.fullscreen

import app.morphe.extension.youtube.patches.ForceFullscreenLandscapePatch
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

val ForceFullscreenLandscape = patch(
    name = "Force fullscreen landscape",
    description = "Adds an option to rotate the player to landscape when entering fullscreen mode " +
        "on tablets and other large screen devices.",
    use = false,
) {
    dependsOn(PlayerTypeHook)

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_force_fullscreen_landscape", summary = true)
    )

    ::PlayerTypeFingerprint.hookMethod {
        before { param ->
            val playerType = param.args[0] as? Enum<*> ?: return@before
            ForceFullscreenLandscapePatch.onPlayerTypeChanged(playerType)
        }
    }
}
