package io.github.a092devs.nexfusion.morphe.music.layout.applemusicplayer

import android.widget.ImageView
import app.morphe.extension.music.patches.AppleMusicPlayerPatch
import app.morphe.extension.shared.Logger
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.music.layout.applemusicartwork.PlayerThumbnailFingerprint
import io.github.a092devs.nexfusion.morphe.music.layout.applemusicartwork.playerThumbnailField
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.patch

val AppleMusicPlayer = patch(
    name = "Apple Music player",
    description = "Adds an option to show song artwork edge to edge at the top of the player, like the Apple Music player.",
) {
    dependsOn(SettingsHook)

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_apple_music_player", summary = true)
    )

    try {
        val thumbField = ::playerThumbnailField.field.apply { isAccessible = true }

        PlayerThumbnailFingerprint.hookMethod {
            after { param ->
                (thumbField.get(param.thisObject) as? ImageView)?.let {
                    AppleMusicPlayerPatch.setPlayerThumbnail(it)
                }
            }
        }
        PatcherLog.state { "YTMusic: AppleMusicPlayer hooked -> ${thumbField.declaringClass.name}#${thumbField.name}" }
    } catch (t: Throwable) {
        PatcherLog.error(t) { "YTMusic: AppleMusicPlayer hook failed" }
        Logger.printInfo { "AppleMusicPlayer: PlayerThumbnail hook failed" + ": " + t.message }
    }
}
