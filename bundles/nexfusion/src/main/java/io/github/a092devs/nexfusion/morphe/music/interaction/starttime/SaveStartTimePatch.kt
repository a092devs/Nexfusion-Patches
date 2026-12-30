package io.github.a092devs.nexfusion.morphe.music.interaction.starttime

import app.morphe.extension.music.patches.SaveStartTimePatch
import io.github.a092devs.nexfusion.morphe.music.misc.playermenu.addPlayerMenuItem
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.music.video.information.MusicVideoInformation
import io.github.a092devs.nexfusion.morphe.music.video.information.musicVideoIdHooks
import io.github.a092devs.nexfusion.morphe.music.video.information.musicVideoTimeHooks
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.patch

val SaveStartTime = patch(
    name = "Save start time",
    description = "Adds an option to set a custom start time for each song, which is used whenever the song plays again.",
    use = false,
) {
    dependsOn(
        SettingsHook,
        MusicVideoInformation,
    )

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_save_start_time", summary = true)
    )

    addPlayerMenuItem(
        SaveStartTimePatch::getStartTimeMenuItem,
        { list, item -> list + item },
        SaveStartTimePatch::onMenuItemClick,
    )
    musicVideoIdHooks.add(SaveStartTimePatch::onVideoIdChanged)
    musicVideoTimeHooks.add(SaveStartTimePatch::onVideoTimeChanged)
}
