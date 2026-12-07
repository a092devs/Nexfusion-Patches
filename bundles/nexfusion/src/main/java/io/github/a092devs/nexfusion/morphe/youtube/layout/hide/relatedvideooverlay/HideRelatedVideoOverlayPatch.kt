package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.relatedvideooverlay

import app.morphe.extension.youtube.patches.HideRelatedVideoOverlayPatch
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object RelatedEndScreenResultsParentFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(resourceLiteral(ResourceType.LAYOUT, "app_related_endscreen_results")),
)

private object RelatedEndScreenResultsFingerprint : Fingerprint(
    classFingerprint = RelatedEndScreenResultsParentFingerprint,
    returnType = "V",
    parameters = listOf("I", "Z", "I"),
)

val HideRelatedVideoOverlay = patch(
    name = "Hide related video overlay",
    description = "Adds an option to hide the related video overlay shown when swiping up in fullscreen.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_hide_player_related_videos_overlay", summary = true),
    )

    runCatching {
        RelatedEndScreenResultsFingerprint.hookMethod {
            before { param ->
                if (HideRelatedVideoOverlayPatch.hideRelatedVideoOverlay()) {
                    param.result = null
                }
            }
        }
    }
}
