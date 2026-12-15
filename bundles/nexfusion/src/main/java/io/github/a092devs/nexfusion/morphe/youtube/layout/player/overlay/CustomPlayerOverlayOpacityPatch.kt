package io.github.a092devs.nexfusion.morphe.youtube.layout.player.overlay

import android.widget.ImageView
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.shared.settings.preference.SeekBarPreference
import app.morphe.extension.youtube.patches.CustomPlayerOverlayOpacityPatch
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay.addPlayerOverlayPreferences
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

private object CreatePlayerOverviewFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        resourceLiteral(ResourceType.ID, "scrim_overlay"),
        checkCast("Landroid/widget/ImageView;", location = MatchAfterWithin(10))
    )
)

val CustomPlayerOverlayOpacity = patch(
    name = "Custom player overlay opacity",
    description = "Adds an option to change the opacity of the video player background when player controls are visible.",
    use = false,
) {
    addPlayerOverlayPreferences(
        NonInteractivePreference(
            key = "morphe_player_overlay_opacity",
            summaryKey = "morphe_opacity_summary",
            tag = SeekBarPreference::class.java,
            selectable = true,
        )
    )

    val scrimOverlayId = ResourceUtils.getIdIdentifier("scrim_overlay")
    CreatePlayerOverviewFingerprint.hookMethod(
        scopedHook(DexMethod("Landroid/view/View;->findViewById(I)Landroid/view/View;").toMember()) {
            after { param ->
                if (param.args[0] == scrimOverlayId) {
                    val scrim = param.result as? ImageView ?: return@after
                    CustomPlayerOverlayOpacityPatch.changeOpacity(scrim)
                }
            }
        }
    )
}
