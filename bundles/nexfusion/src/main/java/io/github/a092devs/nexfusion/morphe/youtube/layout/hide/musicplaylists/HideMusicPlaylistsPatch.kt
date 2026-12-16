package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.musicplaylists

import app.morphe.extension.youtube.patches.HideMusicPlaylistsPatch
import app.morphe.extension.youtube.patches.components.MusicPlaylistsFilter
import app.morphe.extension.youtube.settings.preference.MusicPlaylistsPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.youtube.interaction.playlistsearch.addActionBarMenuHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.addBrowseIdHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.addSearchResultsHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.browseIdHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

val HideMusicPlaylists = patch(
    name = "Hide music playlists",
    description = "Adds an option to hide music playlists from the Save to playlist menu. " +
        "Music playlists are selected in the settings or marked with the menu of a playlist page, " +
        "or have one of a list of words in their name.",
    use = false,
) {
    dependsOn(
        LithoFilter,
        browseIdHookPatch,
    )

    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_hide_music_playlists", summary = true),
        TextPreference("morphe_music_playlist_words", inputType = InputType.TEXT_MULTI_LINE),
        NonInteractivePreference(
            "morphe_music_playlists_select",
            tag = MusicPlaylistsPreference::class.java,
            selectable = true,
            dependency = "morphe_hide_music_playlists",
        ),
    )

    addLithoFilter(MusicPlaylistsFilter())
    addBrowseIdHook { HideMusicPlaylistsPatch.setBrowseId(it) }
    addSearchResultsHook { HideMusicPlaylistsPatch.clearBrowseId() }
    addActionBarMenuHook { HideMusicPlaylistsPatch.addMenuItem(it) }
}
