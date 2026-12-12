package io.github.a092devs.nexfusion.morphe.youtube.interaction.seekbar

import android.graphics.Rect
import android.view.View
import app.morphe.extension.youtube.patches.SmoothSeekbarPatch as ExtSmoothSeekbar
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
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

internal object SeekbarProgressScaleFingerprint : Fingerprint(
    classFingerprint = SeekbarFingerprint,
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Landroid/graphics/Rect;"),
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Landroid/graphics/Rect;", location = MatchAfterImmediately()),
        methodCall(smali = "Landroid/graphics/Rect;->set(Landroid/graphics/Rect;)V", location = MatchAfterImmediately()),
        methodCall(parameters = listOf(), returnType = "J"),
        opcode(Opcode.MOVE_RESULT_WIDE, location = MatchAfterImmediately()),
        methodCall(parameters = listOf(), returnType = "J", location = MatchAfterWithin(6)),
        opcode(Opcode.MOVE_RESULT_WIDE, location = MatchAfterImmediately()),
        // Whether the thumb is dragged. Then the thumb is at the time of the thumb, else at the time of the played part.
        methodCall(parameters = listOf(), returnType = "Z"),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this"),
        fieldAccess(opcode = Opcode.IPUT_WIDE, type = "J"),
    ),
)

private object SeekbarOnDrawThumbXFingerprint : Fingerprint(
    classFingerprint = SeekbarFingerprint,
    name = "onDraw",
    filters = listOf(
        methodCall(smali = "Landroid/graphics/Canvas;->save()I"),
        fieldAccess(opcode = Opcode.IGET, definingClass = "this", type = "I"),
        methodCall(smali = "Ljava/lang/Math;->max(II)I", location = MatchAfterImmediately()),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        methodCall(smali = "Ljava/lang/Math;->min(II)I", location = MatchAfterImmediately()),
    ),
)

private object SeekbarOnDrawThumbXFallbackFingerprint : Fingerprint(
    classFingerprint = SeekbarFingerprint,
    name = "onDraw",
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET, definingClass = "this", type = "I"),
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
    SeekbarProgressScaleFingerprint.instructionMatches[9].instruction.fieldRef!!
}

private val smoothSeekbarDurationField = findFieldDirect {
    SeekbarProgressScaleFingerprint.instructionMatches.last().instruction.fieldRef!!
}

private val smoothSeekbarThumbDraggedGetter = findMethodDirect {
    SeekbarProgressScaleFingerprint.instructionMatches[7].instruction.methodRef!!
}

private val smoothSeekbarThumbXField = findFieldDirect {
    runCatching { SeekbarOnDrawThumbXFingerprint.instructionMatches[1].instruction.fieldRef!! }.getOrNull()
        ?: SeekbarOnDrawThumbXFallbackFingerprint.instructionMatches[0].instruction.fieldRef!!
}

private val smoothSeekbarTimeGetter = findMethodDirect {
    SeekbarProgressScaleFingerprint.instructionMatches[3].instruction.methodRef!!
}

private val smoothSeekbarPlayedRectField = findFieldDirect {
    SeekbarCopyPlayedRectFingerprint.instructionMatches.last().instruction.fieldRef!!
}

val smoothSeekbarPatch = patch(
    name = "Smooth seekbar",
    description = "Moves the seekbar progress continuously while the video plays.",
    use = false,
) {
    runCatching {
        val boundsField = ::smoothSeekbarBoundsField.field.apply { isAccessible = true }
        val durationHolderField = ::smoothSeekbarDurationHolderField.field.apply { isAccessible = true }
        val durationField = ::smoothSeekbarDurationField.field.apply { isAccessible = true }
        val timeGetter = ::smoothSeekbarTimeGetter.method.apply { isAccessible = true }
        val playedRectField = ::smoothSeekbarPlayedRectField.field.apply { isAccessible = true }
        val draggedGetter = ::smoothSeekbarThumbDraggedGetter.method.apply { isAccessible = true }
        val thumbXField = ::smoothSeekbarThumbXField.field.apply { isAccessible = true }
        val originalThumb = ThreadLocal<Int?>()
        var playedRectHolderField: java.lang.reflect.Field? = null
        var playedRectHolderChecked = false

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

                        override fun patch_isThumbDragged(): Boolean =
                            draggedGetter.invoke(seekbar) as Boolean

                        override fun patch_getThumbX(): Int =
                            thumbXField.getInt(seekbar)
                    },
                )
                val playedTarget = if (playedRectField.declaringClass.isInstance(seekbar)) {
                    seekbar
                } else {
                    if (!playedRectHolderChecked) {
                        playedRectHolderField = seekbar.javaClass.declaredFields
                            .firstOrNull { it.type == playedRectField.declaringClass }
                            ?.apply { isAccessible = true }
                        playedRectHolderChecked = true
                    }
                    playedRectHolderField?.get(seekbar) ?: return@after
                }
                val played = playedRectField.get(playedTarget) as? Rect ?: return@after
                ExtSmoothSeekbar.setPlayedRect(seekbar, played)
            }
        }

        ::seekbarOnDrawFingerprint.hookMethod {
            before { param ->
                val seekbar = param.thisObject as? View ?: return@before
                ExtSmoothSeekbar.onSeekbarDraw(seekbar)
                val thumb = thumbXField.getInt(seekbar)
                originalThumb.set(thumb)
                thumbXField.setInt(seekbar, ExtSmoothSeekbar.getThumbX(seekbar, thumb))
            }
            after { param ->
                val seekbar = param.thisObject as? View ?: return@after
                originalThumb.get()?.let { thumbXField.setInt(seekbar, it) }
                originalThumb.remove()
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
