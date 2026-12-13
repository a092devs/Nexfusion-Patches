/*
 * Copyright 2026 NexFusion contributors
 */

package io.github.a092devs.nexfusion.morphe.youtube.interaction.playlistpanel

import app.morphe.extension.youtube.videoplayer.PlaylistPanelButton as ExtensionPlaylistPanelButton
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay.addPlayerOverlayPreferences
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.buttons.playerOverlayButtonsHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.commandrouter.CommandRouterHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols.LegacyPlayerControls
import io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols.addPlayerTopButton
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.patch

val PlaylistPanelButton = patch(
    name = "Playlist button",
    description = "Adds an option to display a button in the video player that opens the playlist panel.",
    use = false,
) {
    dependsOn(
        LegacyPlayerControls,
        playerOverlayButtonsHook,
        VideoInformationPatch,
        CommandRouterHook,
    )

    addPlayerOverlayPreferences(
        SwitchPreference("morphe_playlist_panel_button", summary = true),
    )

    addPlayerTopButton(ExtensionPlaylistPanelButton::initializeTopButton)
}
