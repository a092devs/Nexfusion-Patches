package io.github.a092devs.nexfusion.morphe.youtube.misc.fix.backtoexitgesture

import app.morphe.extension.youtube.patches.FixBackToExitGesturePatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_45_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object ScrollPositionFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("L", "L", "Landroid/os/Bundle;", "Z", "Z", "Z"),
    filters = listOf(
        string("scroll_position"),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = listOf(), returnType = "V")
    )
)

private object RecyclerViewTopScrollingCallingMethodFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_INTERFACE,
            returnType = "V",
            parameters = listOf(),
        ),
        literal(45359224L, location = MatchAfterWithin(5)),
    ),
)

internal val FixBackToExitGesture = patch(
    name = "Fix back to exit gesture",
    description = "Fixes the swipe back to exit gesture.",
) {
    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_back_button_always_exits_feed", summary = true),
    )

    if (!is_21_45_or_greater) {
        insertLiteralOverride(45359221L, FixBackToExitGesturePatch::allowBackButtonToScrollToTopOfFeed)
    }

    runCatching {
        ScrollPositionFingerprint.hookMethod {
            before {
                FixBackToExitGesturePatch.onScrollingViews()
            }
        }
    }.onFailure { PatcherLog.info(it) { "FixBackToExitGesture: ScrollPosition hook skipped" } }

    runCatching {
        RecyclerViewTopScrollingCallingMethodFingerprint.hookMethod {
            before { param ->
                if (!FixBackToExitGesturePatch.allowBackButtonToScrollToTopOfFeed(true)) {
                    param.result = false
                }
            }
            after {
                FixBackToExitGesturePatch.onTopView()
            }
        }
    }.onFailure { PatcherLog.info(it) { "FixBackToExitGesture: top scrolling hook skipped" } }
}
