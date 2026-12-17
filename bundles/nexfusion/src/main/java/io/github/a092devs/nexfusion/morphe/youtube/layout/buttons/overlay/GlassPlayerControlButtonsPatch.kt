package io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay

import android.view.View
import android.view.ViewGroup
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.shared.settings.preference.ColorPickerPreference
import app.morphe.extension.shared.settings.preference.SeekBarPreference
import app.morphe.extension.youtube.patches.GlassPlayerControlsPatch
import app.morphe.extension.youtube.settings.preference.GlassTintPreference
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.patch

private object QuickActionsElementSyntheticFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/view/View;"),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "quick_actions_element_container"),
        checkCast("Landroid/view/ViewGroup;", location = MatchAfterWithin(10)),
    ),
)

val GlassPlayerControlButtons = patch(
    name = "Glass player control buttons",
    description = "Adds an option to draw the background of the player control buttons, of the video time, " +
        "of the fullscreen quick actions and of the SponsorBlock skip buttons as frosted glass.",
) {
    dependsOn(
        PlayerOverlayButtonsSettings,
        HidePlayerOverlayButtons,
    )

    addPlayerOverlayPreferences(
        SwitchPreference("morphe_glass_player_control_buttons", summary = true),
        ListPreference(
            key = "morphe_glass_player_control_buttons_tint",
            tag = GlassTintPreference::class.java,
        ),
        TextPreference(
            "morphe_glass_player_control_buttons_tint_custom_color",
            tag = ColorPickerPreference::class.java,
            inputType = InputType.TEXT_CAP_CHARACTERS,
        ),
        NonInteractivePreference(
            key = "morphe_glass_player_control_buttons_tint_intensity",
            tag = SeekBarPreference::class.java,
            selectable = true,
        ),
    )

    runCatching {
        val quickActionsId = appContext.resources.getIdentifier("quick_actions_element_container", "id", appContext.packageName)
        if (quickActionsId != 0) {
            QuickActionsElementSyntheticFingerprint.hookMethod {
                after { param ->
                    val root = param.args.getOrNull(0) as? View ?: return@after
                    val container = root.findViewById<ViewGroup>(quickActionsId) ?: return@after
                    GlassPlayerControlsPatch.onQuickActionsContainer(container)
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "GlassPlayerControlButtons: QuickActionsElementSyntheticFingerprint skipped" }
    }

    setExtensionIsPatchIncluded(GlassPlayerControlsPatch::class.java)
}
