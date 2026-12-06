package io.github.a092devs.nexfusion.morphe.youtube.misc.privacy

import app.morphe.extension.youtube.patches.DisablePostHistoryPatch
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.request.addBuildRequestHeaderTransformHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.request.buildRequestPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

val DisablePostHistory = patch(
    name = "Disable post history",
    description = "Adds an option to stop community posts you open or scroll past from being added to your YouTube history.",
) {
    dependsOn(buildRequestPatch)

    PreferenceScreen.MISC.addPreferences(
        SwitchPreference("morphe_disable_post_history", summary = true),
    )

    addBuildRequestHeaderTransformHook { url, headers ->
        DisablePostHistoryPatch.removeAccountFromLogEvents(url, headers)
    }
}
