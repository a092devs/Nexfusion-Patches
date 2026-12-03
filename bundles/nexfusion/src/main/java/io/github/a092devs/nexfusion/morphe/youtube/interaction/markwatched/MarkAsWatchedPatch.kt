package io.github.a092devs.nexfusion.morphe.youtube.interaction.markwatched

import app.morphe.extension.youtube.patches.MarkAsWatchedPatch
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.layout.flyout.flyoutPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.auth.authHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

val MarkAsWatched = patch(
    name = "Mark as watched",
    description = "Adds an item to the menu of feed videos to mark them as watched.",
    use = false,
) {
    dependsOn(
        flyoutPatch,
        authHookPatch,
    )

    PreferenceScreen.FEED.addPreferences(
        SwitchPreference("morphe_mark_as_watched_flyout_button", summary = true),
    )

    setExtensionIsPatchIncluded(MarkAsWatchedPatch::class.java)
}
