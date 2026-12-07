package io.github.a092devs.nexfusion.morphe.youtube.interaction.pictureinpicture

import android.app.PictureInPictureParams
import app.morphe.extension.youtube.patches.ChangePipActionsPatch
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.patch

val ChangePipActions = patch(
    name = "Change picture-in-picture actions",
    description = "Adds options to change the buttons shown in picture-in-picture mode.",
    use = false,
) {
    dependsOn(VideoInformationPatch)

    fun pipActionPreference(key: String) = ListPreference(
        key = key,
        entriesKey = "morphe_pip_action_entries",
        entryValuesKey = "morphe_pip_action_entry_values"
    )

    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_pip_actions_screen",
            sorting = PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = setOf(
                pipActionPreference("morphe_pip_action_left"),
                pipActionPreference("morphe_pip_action_center"),
                pipActionPreference("morphe_pip_action_right")
            )
        )
    )

    PictureInPictureParams.Builder::class.java
        .getDeclaredMethod("setActions", List::class.java)
        .hookMethod {
            before { param ->
                @Suppress("UNCHECKED_CAST")
                val actions = param.args[0] as? List<android.app.RemoteAction> ?: return@before
                param.args[0] = ChangePipActionsPatch.getActions(actions)
            }
        }
}
