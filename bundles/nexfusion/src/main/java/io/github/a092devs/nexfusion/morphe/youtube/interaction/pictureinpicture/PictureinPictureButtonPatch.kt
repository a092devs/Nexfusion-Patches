/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3397
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package io.github.a092devs.nexfusion.morphe.youtube.interaction.pictureinpicture

import app.morphe.extension.youtube.patches.PictureinPictureButtonPatch as PictureinPictureButtonExt
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchFirst
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.newInstance
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay.addPlayerOverlayPreferences
import io.github.a092devs.nexfusion.morphe.youtube.layout.flyout.flyoutPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_26_or_greater
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private object ApplyPipParamsFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        methodCall(
            definingClass = "this",
            returnType = "Z",
            parameters = listOf(),
            location = MatchFirst(),
        ),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        newInstance($$"Landroid/app/PictureInPictureParams$Builder;"),
        methodCall(
            returnType = "Ljava/lang/Object;",
            parameters = listOf("Ljava/util/function/Function;", "Ljava/lang/Object;"),
        ),
    ),
)

private val applyPipEnabledMethod = findMethodDirect {
    ApplyPipParamsFingerprint.instructionMatches.first().instruction.methodRef!!
}

val PictureinPictureButton = patch(
    name = "Picture-in-picture button",
    description = "Adds an option to display a picture-in-picture button in the video player.",
    use = false,
) {
    dependsOn(flyoutPatch, VersionCheck)

    setExtensionIsPatchIncluded(PictureinPictureButtonExt::class.java)

    addPlayerOverlayPreferences(
        SwitchPreference("morphe_pip_button_overlay"),
        SwitchPreference("morphe_pip_button_flyout"),
    )

    if (is_21_26_or_greater) {
        insertLiteralOverride(45789088L, PictureinPictureButtonExt::setUpPipActionsOnEnter)

        try {
            ApplyPipParamsFingerprint.hookMethod(
                scopedHook(::applyPipEnabledMethod.method) {
                    after { param ->
                        val enabled = param.result as? Boolean ?: return@after
                        param.result = PictureinPictureButtonExt.applyPipParams(enabled)
                    }
                },
            )
        } catch (t: Throwable) {
            PatcherLog.info(t) { "PictureinPictureButton: applyPipParams hook skipped" }
        }
    }
}
