package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.endscreencards

import android.view.View
import app.morphe.extension.youtube.patches.HideEndScreenCardsPatch
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object LayoutCircleFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf(),
    returnType = "Landroid/view/View;",
    filters = listOf(resourceLiteral(ResourceType.LAYOUT, "endscreen_element_layout_circle")),
)

private object LayoutIconFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf(),
    returnType = "Landroid/view/View;",
    filters = listOf(resourceLiteral(ResourceType.LAYOUT, "endscreen_element_layout_icon")),
)

private object LayoutVideoFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC),
    parameters = listOf(),
    returnType = "Landroid/view/View;",
    filters = listOf(resourceLiteral(ResourceType.LAYOUT, "endscreen_element_layout_video")),
)

val HideEndScreenCards = patch(
    name = "Hide end screen cards",
    description = "Adds an option to hide suggested video cards at the end of videos.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_hide_end_screen_cards"),
    )

    listOf(
        LayoutCircleFingerprint,
        LayoutIconFingerprint,
        LayoutVideoFingerprint,
    ).forEach { fingerprint ->
        runCatching {
            fingerprint.hookMethod {
                after { param ->
                    val view = param.result as? View ?: return@after
                    HideEndScreenCardsPatch.hideEndScreenCardView(view)
                }
            }
        }
    }
}
