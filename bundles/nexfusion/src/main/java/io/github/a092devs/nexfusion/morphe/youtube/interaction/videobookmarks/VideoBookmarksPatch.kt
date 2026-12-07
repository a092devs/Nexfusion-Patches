/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/5917
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package io.github.a092devs.nexfusion.morphe.youtube.interaction.videobookmarks

import app.morphe.extension.youtube.videoplayer.VideoBookmarkButton
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.noTitleUnsortedPreferenceCategory
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay.addPlayerOverlayPreferences
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.buttons.addPlayerBottomButton
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.buttons.playerOverlayButtonsHook
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.patch

val VideoBookmarks = patch(
    name = "Video bookmarks",
    description = "Adds options to display buttons in the video player to bookmark times of videos and to show the saved bookmarks.",
    use = false,
) {
    dependsOn(
        playerOverlayButtonsHook,
        VideoInformationPatch,
    )

    addPlayerOverlayPreferences(
        noTitleUnsortedPreferenceCategory(
            SwitchPreference("morphe_video_bookmarks_button", summary = true),
            SwitchPreference("morphe_video_bookmarks_library_button", summary = true),
            NonInteractivePreference(
                "morphe_video_bookmarks_library",
                tag = app.morphe.extension.youtube.settings.preference.VideoBookmarksLibraryPreference::class.java,
                selectable = true,
            )
        )
    )

    addPlayerBottomButton(VideoBookmarkButton::initializeButton)
}
