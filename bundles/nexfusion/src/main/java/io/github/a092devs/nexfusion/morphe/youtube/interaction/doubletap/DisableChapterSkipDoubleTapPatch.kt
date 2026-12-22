package io.github.a092devs.nexfusion.morphe.youtube.interaction.doubletap

import app.morphe.extension.shared.Logger
import app.morphe.extension.youtube.patches.DisableDoubleTapActionsPatch
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_11_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_30_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_50_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

internal object DoubleTapInfoCtorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    parameters = listOf(
        "Landroid/view/MotionEvent;",
        "I",
        "Z",
        "Lj$/time/Duration;",
    ),
)

internal object DoubleTapInfoGetSeekSourceFingerprint : Fingerprint(
    classFingerprint = DoubleTapInfoCtorFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "L",
    parameters = listOf("Z"),
)

internal object DoubleTapChapterSkipConfigFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "L",
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, type = "Z"),
        opcode(opcode = Opcode.CONST_4, location = MatchAfterImmediately()),
        opcode(opcode = Opcode.IF_EQZ, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT_BOOLEAN, type = "Z", location = MatchAfterWithin(10)),
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, type = "Z"),
        opcode(opcode = Opcode.IF_EQZ, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT_BOOLEAN, type = "Z", location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, type = "Z"),
        opcode(opcode = Opcode.IF_EQZ, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT_BOOLEAN, type = "Z", location = MatchAfterImmediately()),
        opcode(opcode = Opcode.RETURN_OBJECT, location = MatchAfterWithin(5)),
    ),
)

internal object DoubleTapChapterSkipConfigLegacyFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "L",
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, type = "Z"),
        opcode(opcode = Opcode.CONST_4, location = MatchAfterImmediately()),
        opcode(opcode = Opcode.IF_EQZ, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT_BOOLEAN, type = "Z", location = MatchAfterWithin(10)),
        methodCall(
            name = "<init>",
            parameters = listOf("L", "L", "Landroid/os/Handler;", "L", "L", "L"),
        ),
    ),
)

private val chapterSkipConfigDestField = findFieldDirect {
    val fp = if (is_21_50_or_greater) DoubleTapChapterSkipConfigFingerprint else DoubleTapChapterSkipConfigLegacyFingerprint
    fp.instructionMatches[3].instruction.fieldRef!!
}

val disableChapterSkipDoubleTapPatch = patch(
    name = "Disable chapter skip double tap",
    description = "Adds an option to disable chapter skipping when double-tapping with two fingers.",
    use = false,
) {
    dependsOn(
        VersionCheck,
    )

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_disable_chapter_skip_double_tap", summary = true),
    )

    if (is_21_30_or_greater) {
        PreferenceScreen.PLAYER.addPreferences(
            SwitchPreference("morphe_disable_double_tap_seek_pill", summary = true),
        )
        runCatching {
            insertLiteralOverride(45768382L, DisableDoubleTapActionsPatch::disableDoubleTapSeekPill)
        }.onFailure {
            Logger.printException({ "DisableChapterSkipDoubleTap: SeekPill FeatureFlag hook failed" }, it)
        }
    }

    runCatching {
        DoubleTapInfoGetSeekSourceFingerprint.hookMethod {
            before { param ->
                val flag = param.args[0] as? Boolean ?: return@before
                param.args[0] = DisableDoubleTapActionsPatch.disableDoubleTapChapters(flag)
            }
        }
    }.onFailure {
        Logger.printException({ "DisableChapterSkipDoubleTap: GetSeekSource hook failed" }, it)
    }

    runCatching {
        DoubleTapInfoCtorFingerprint.hookMethod {
            before { param ->
                val flag = param.args[2] as? Boolean ?: return@before
                param.args[2] = DisableDoubleTapActionsPatch.disableDoubleTapChapters(flag)
            }
        }
    }.onFailure {
        Logger.printException({ "DisableChapterSkipDoubleTap: Ctor hook failed" }, it)
    }

    runCatching {
        val configFp = if (is_21_50_or_greater) DoubleTapChapterSkipConfigFingerprint else DoubleTapChapterSkipConfigLegacyFingerprint
        val destField = ::chapterSkipConfigDestField.field.apply { isAccessible = true }
        configFp.hookMethod {
            after { param ->
                val cfg = param.result ?: return@after
                if (destField.declaringClass.isInstance(cfg)) {
                    val cur = destField.getBoolean(cfg)
                    destField.setBoolean(cfg, DisableDoubleTapActionsPatch.enableDoubleTapChaptersConfig(cur))
                }
            }
        }
    }.onFailure {
        Logger.printException({ "DisableChapterSkipDoubleTap: Config hook failed" }, it)
    }

    if (is_21_11_or_greater) {
        runCatching {
            insertLiteralOverride(45767151L, DisableDoubleTapActionsPatch::disableDoubleTapChaptersFeatureFlag)
        }.onFailure {
            Logger.printException({ "DisableChapterSkipDoubleTap: FeatureFlag hook failed" }, it)
        }
    }
}
