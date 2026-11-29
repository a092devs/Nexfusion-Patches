package io.github.a092devs.nexfusion.morphe.youtube.interaction.seekbar

import android.graphics.Rect
import android.view.View
import app.morphe.extension.youtube.patches.SmoothSeekbarPatch as ExtSmoothSeekbar
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.newInstance
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.shared.SeekbarFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.shared.seekbarOnDrawFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.video.information.SeekFingerprint
import io.github.a092devs.nexfusion.patch

private object SeekbarProgressScaleFingerprint : Fingerprint(
    classFingerprint = SeekbarFingerprint,
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Landroid/graphics/Rect;"),
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Landroid/graphics/Rect;", location = MatchAfterImmediately()),
        methodCall(smali = "Landroid/graphics/Rect;->set(Landroid/graphics/Rect;)V", location = MatchAfterImmediately()),
        methodCall(parameters = listOf(), returnType = "J"),
        opcode(Opcode.MOVE_RESULT_WIDE, location = MatchAfterImmediately()),
        methodCall(parameters = listOf(), returnType = "J", location = MatchAfterImmediately()),
        opcode(Opcode.MOVE_RESULT_WIDE, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this"),
        fieldAccess(opcode = Opcode.IGET_WIDE, type = "J", location = MatchAfterImmediately()),
        opcode(Opcode.CMP_LONG, location = MatchAfterImmediately()),
        opcode(Opcode.IF_EQZ, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT_WIDE, type = "J", location = MatchAfterImmediately()),
    ),
)

private object SeekbarCopyPlayedRectFingerprint : Fingerprint(
    classFingerprint = SeekbarFingerprint,
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this"),
        fieldAccess(opcode = Opcode.IPUT_OBJECT, type = "Landroid/graphics/Rect;", location = MatchAfterImmediately()),
        newInstance("Landroid/graphics/Rect;", location = MatchAfterImmediately()),
        methodCall(smali = "Landroid/graphics/Rect;-><init>(Landroid/graphics/Rect;)V", location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT_OBJECT, type = "Landroid/graphics/Rect;", location = MatchAfterImmediately()),
    ),
)

private val smoothSeekbarBoundsField = findFieldDirect {
    SeekbarProgressScaleFingerprint.instructionMatches[1].instruction.fieldRef!!
}

private val smoothSeekbarDurationHolderField = findFieldDirect {
    SeekbarProgressScaleFingerprint.instructionMatches[7].instruction.fieldRef!!
}

private val smoothSeekbarDurationField = findFieldDirect {
    SeekbarProgressScaleFingerprint.instructionMatches.last().instruction.fieldRef!!
}

private val smoothSeekbarTimeGetter = findMethodDirect {
    SeekbarProgressScaleFingerprint.instructionMatches[3].instruction.methodRef!!
}

private val smoothSeekbarPlayedRectField = findFieldDirect {
    SeekbarCopyPlayedRectFingerprint.instructionMatches.last().instruction.fieldRef!!
}

val smoothSeekbarPatch = patch(
    name = "Smooth seekbar",
    description = "Adds an option to move the seekbar progress continuously while the video plays.",
    use = false,
) {
    PreferenceScreen.SEEKBAR.addPreferences(
        SwitchPreference("morphe_smooth_seekbar", summary = true),
    )

    runCatching {
        val boundsField = ::smoothSeekbarBoundsField.field.apply { isAccessible = true }
        val durationHolderField = ::smoothSeekbarDurationHolderField.field.apply { isAccessible = true }
        val durationField = ::smoothSeekbarDurationField.field.apply { isAccessible = true }
        val timeGetter = ::smoothSeekbarTimeGetter.method.apply { isAccessible = true }
        val playedRectField = ::smoothSeekbarPlayedRectField.field.apply { isAccessible = true }

        SeekbarCopyPlayedRectFingerprint.hookMethod {
            after { param ->
                val seekbar = param.thisObject as? View ?: return@after
                ExtSmoothSeekbar.registerProgressBar(
                    seekbar,
                    object : ExtSmoothSeekbar.ProgressBar {
                        override fun patch_getProgressBarBounds(): Rect =
                            boundsField.get(seekbar) as? Rect ?: Rect()

                        override fun patch_getProgressDuration(): Long {
                            val holder = durationHolderField.get(seekbar) ?: return 0L
                            return durationField.getLong(holder)
                        }

                        override fun patch_getProgressTime(): Long =
                            (timeGetter.invoke(seekbar) as? Long) ?: 0L
                    },
                )
                val played = playedRectField.get(seekbar) as? Rect ?: return@after
                ExtSmoothSeekbar.setPlayedRect(seekbar, played)
            }
        }

        ::seekbarOnDrawFingerprint.hookMethod {
            before { param ->
                val seekbar = param.thisObject as? View ?: return@before
                ExtSmoothSeekbar.onSeekbarDraw(seekbar)
            }
        }

        SeekFingerprint.hookMethod {
            before { param ->
                val source = param.args.getOrNull(2) as? Enum<*> ?: return@before
                ExtSmoothSeekbar.onSeek(source)
            }
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion YouTube: SmoothSeekbar hook skipped" } }
}
