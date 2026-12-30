package io.github.a092devs.nexfusion.morphe.youtube.layout.captions

import app.morphe.extension.youtube.patches.captions.AutoCaptionsPatch
import app.morphe.extension.youtube.settings.preference.captions.KnownCaptionLanguagesPreference
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_26_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.onCreateHook
import io.github.a092devs.nexfusion.patch

private object SubtitleManagerForcedTrackFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, type = "Z"),
        opcode(Opcode.IF_EQZ, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IGET, type = "I", location = MatchAfterImmediately()),
        opcode(Opcode.IF_LTZ, location = MatchAfterImmediately())
    )
)

private val forcedTrackBoolField = findFieldDirect {
    SubtitleManagerForcedTrackFingerprint.instructionMatches.first().instruction.fieldRef!!
}

val AutoCaptions = patch(
    name = "Auto captions",
    description = "Adds an option to disable captions from being automatically enabled.",
    use = false,
) {
    dependsOn(VersionCheck)

    PreferenceScreen.PLAYER.addPreferences(
        ListPreference("morphe_auto_captions_style"),
        NonInteractivePreference(
            "morphe_caption_known_audio_languages",
            tag = KnownCaptionLanguagesPreference::class.java,
            selectable = true,
            summaryKey = "morphe_caption_known_audio_languages_summary",
        ),
    )

    // TODO disableAutoCaptions

    onCreateHook.add { AutoCaptionsPatch.newVideoStarted(it) }

    StartVideoInformerFingerprint.hookMethod {
        before { AutoCaptionsPatch.videoInformationLoaded() }
    }

    // Disable mute auto captions feature flag.
    if (is_20_26_or_greater) {
        insertLiteralOverride(45692436L, AutoCaptionsPatch::disableMuteAutoCaptions)
    }

    runCatching {
        val forcedField = ::forcedTrackBoolField.field.apply { isAccessible = true }
        SubtitleManagerForcedTrackFingerprint.hookMethod {
            before { param ->
                val target = param.thisObject ?: return@before
                val current = forcedField.getBoolean(target)
                val updated = AutoCaptionsPatch.showForcedCaptions(
                    null,
                    current
                )
                if (updated != current) {
                    forcedField.setBoolean(target, updated)
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "AutoCaptions: showForcedCaptions hook skipped" } }
}
