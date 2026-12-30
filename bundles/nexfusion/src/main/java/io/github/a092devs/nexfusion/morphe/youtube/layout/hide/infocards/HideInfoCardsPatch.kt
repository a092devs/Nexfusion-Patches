package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.infocards

import app.morphe.extension.youtube.patches.HideInfoCardsPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

/**
 * Hides info cards that creators add to videos. Ported from Morphe dev branch.
 *
 * Supports YouTube 21.41.525.
 */
val hideInfoCardsPatch = patch(
    name = "Hide info cards",
    description = "Adds an option to hide info cards that creators add in the video player.",
    use = false,
) {
    dependsOn(VersionCheck)

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_hide_info_cards"),
    )

    runCatching {
        ::hideInfoCardsMethod.hookMethod {
            before { param ->
                if (HideInfoCardsPatch.hideInfoCardsMethodCall()) {
                    param.result = null
                }
            }
        }
        PatcherLog.info { "NexFusion YouTube: Hide info cards installed" }
    }.onFailure { PatcherLog.info(it) { "NexFusion YouTube: Hide info cards skipped" } }
}

