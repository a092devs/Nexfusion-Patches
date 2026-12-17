package io.github.a092devs.nexfusion.morphe.youtube.layout.returnyoutubeusername

import app.morphe.extension.youtube.patches.returnyoutubeusername.ReturnYouTubeUsernamePatch
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableStringOverride
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.textComponentPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

val ReturnYouTubeUsername = patch(
    name = "Return YouTube Username",
    description = "Adds an option to show channel names instead of handles in comments, below the video title and in Shorts.",
    use = false,
) {
    dependsOn(textComponentPatch)

    PreferenceScreen.GENERAL.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_return_youtube_username_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_return_youtube_username", summary = true),
                ListPreference("morphe_return_youtube_username_display_format"),
            ),
        ),
    )

    hookSpannableStringOverride { contextInterface, original ->
        ReturnYouTubeUsernamePatch.onLithoTextLoaded(contextInterface, original) ?: original
    }
}
