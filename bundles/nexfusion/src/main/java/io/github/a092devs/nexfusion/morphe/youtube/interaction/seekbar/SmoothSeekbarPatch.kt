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
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_30_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.shared.SeekbarFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.shared.seekbarOnDrawFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.video.information.SeekFingerprint
import io.github.a092devs.nexfusion.patch
import java.lang.reflect.Field
import java.util.concurrent.atomic.AtomicReference

private fun resolveSeekbarReceiver(
    seekbar: Any,
    expectedClass: Class<*>,
    cachedField: AtomicReference<Field?>,
): Any? {
    if (expectedClass.isInstance(seekbar)) return seekbar
    var field = cachedField.get()
    if (field == null) {
        var cls: Class<*>? = seekbar.javaClass
        while (cls != null && cls != Any::class.java) {
            val candidate = cls.declaredFields.firstOrNull { f ->
                f.isAccessible = true
                expectedClass.isAssignableFrom(f.type) ||
                    runCatching { f.get(seekbar)?.let { expectedClass.isInstance(it) } == true }.getOrDefault(false)
            }
            if (candidate != null) {
                field = candidate
                cachedField.compareAndSet(null, candidate)
                break
            }
            cls = cls.superclass
        }
    }
    return field?.get(seekbar)
}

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

private object SeekbarPublishThumbPositionFingerprint : Fingerprint(
    classFingerprint = SeekbarFingerprint,
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET, definingClass = "this", type = "I"),
        methodCall(name = "getLeft", parameters = listOf(), returnType = "I"),
        methodCall(name = "getTop", parameters = listOf(), returnType = "I"),
        methodCall(smali = "Landroid/graphics/Point;-><init>(II)V"),
    ),
)

private val smoothSeekbarBufferedRectField = findFieldDirect {
    SeekbarCopyPlayedRectFingerprint.instructionMatches[1].instruction.fieldRef!!
}

private val smoothSeekbarPlayedRectField = findFieldDirect {
    SeekbarCopyPlayedRectFingerprint.instructionMatches.last().instruction.fieldRef!!
}

val smoothSeekbarPatch = patch(
    name = "Smooth seekbar",
    description = "Moves the seekbar progress continuously while the video plays.",
    use = false,
) {
    dependsOn(VersionCheck)

    runCatching {
        val boundsField = ::smoothSeekbarBoundsField.field.apply { isAccessible = true }
        val durationHolderField = ::smoothSeekbarDurationHolderField.field.apply { isAccessible = true }
        val durationField = ::smoothSeekbarDurationField.field.apply { isAccessible = true }
        val timeGetter = ::smoothSeekbarTimeGetter.method.apply { isAccessible = true }
        val bufferedRectField = ::smoothSeekbarBufferedRectField.field.apply { isAccessible = true }
        val playedRectField = ::smoothSeekbarPlayedRectField.field.apply { isAccessible = true }
        val draggedGetter = ::smoothSeekbarThumbDraggedGetter.method.apply { isAccessible = true }
        val thumbXField = ::smoothSeekbarThumbXField.field.apply { isAccessible = true }
        val originalThumb = ThreadLocal<Int?>()
        val originalPublishedThumb = ThreadLocal<Int?>()
        val bufferedRectHolderRef = AtomicReference<Field?>()
        val playedRectHolderRef = AtomicReference<Field?>()
        val durationHolderRef = AtomicReference<Field?>()
        val draggedHolderRef = AtomicReference<Field?>()
        val thumbXHolderRef = AtomicReference<Field?>()

        SeekbarCopyPlayedRectFingerprint.hookMethod {
            after { param ->
                val seekbar = param.thisObject as? View ?: return@after
                ExtSmoothSeekbar.registerProgressBar(
                    seekbar,
                    object : ExtSmoothSeekbar.ProgressBar {
                        override fun patch_getProgressBarBounds(): Rect =
                            runCatching { boundsField.get(seekbar) as? Rect }.getOrNull() ?: Rect()

                        override fun patch_getProgressDuration(): Long = runCatching {
                            val holder = resolveSeekbarReceiver(seekbar, durationField.declaringClass, durationHolderRef)
                                ?: durationHolderField.get(seekbar)
                                ?: return@runCatching 0L
                            if (durationField.declaringClass.isInstance(holder)) {
                                durationField.getLong(holder)
                            } else {
                                0L
                            }
                        }.getOrDefault(0L)

                        override fun patch_getProgressTime(): Long = runCatching {
                            val receiver = if (java.lang.reflect.Modifier.isStatic(timeGetter.modifiers)) {
                                null
                            } else {
                                resolveSeekbarReceiver(seekbar, timeGetter.declaringClass, AtomicReference()) ?: seekbar
                            }
                            (timeGetter.invoke(receiver) as? Long) ?: 0L
                        }.getOrDefault(0L)

                        override fun patch_isThumbDragged(): Boolean = runCatching {
                            if (java.lang.reflect.Modifier.isStatic(draggedGetter.modifiers)) {
                                (draggedGetter.invoke(null) as? Boolean) ?: false
                            } else {
                                val target = resolveSeekbarReceiver(seekbar, draggedGetter.declaringClass, draggedHolderRef)
                                    ?: return@runCatching false
                                (draggedGetter.invoke(target) as? Boolean) ?: false
                            }
                        }.getOrDefault(false)

                        override fun patch_getThumbX(): Int = runCatching {
                            val target = resolveSeekbarReceiver(seekbar, thumbXField.declaringClass, thumbXHolderRef)
                                ?: return@runCatching 0
                            thumbXField.getInt(target)
                        }.getOrDefault(0)
                    },
                )
                val bufferedTarget = resolveSeekbarReceiver(seekbar, bufferedRectField.declaringClass, bufferedRectHolderRef)
                if (bufferedTarget != null) {
                    val buffered = bufferedRectField.get(bufferedTarget) as? Rect
                    if (buffered != null) {
                        val updated = ExtSmoothSeekbar.getBufferedRect(seekbar, buffered)
                        if (updated !== buffered) {
                            bufferedRectField.set(bufferedTarget, updated)
                        }
                    }
                }
                val playedTarget = resolveSeekbarReceiver(seekbar, playedRectField.declaringClass, playedRectHolderRef)
                    ?: return@after
                val played = playedRectField.get(playedTarget) as? Rect ?: return@after
                ExtSmoothSeekbar.setPlayedRect(seekbar, played)
            }
        }

        val publishMethod = if (is_21_30_or_greater) {
            try {
                SeekbarPublishThumbPositionFingerprint.method.apply { isAccessible = true }
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }

        if (publishMethod != null) {
            runCatching {
                SeekbarPublishThumbPositionFingerprint.hookMethod {
                    before { param ->
                        val seekbar = param.thisObject as? View ?: return@before
                        val target = resolveSeekbarReceiver(seekbar, thumbXField.declaringClass, thumbXHolderRef) ?: return@before
                        val thumb = thumbXField.getInt(target)
                        originalPublishedThumb.set(thumb)
                        thumbXField.setInt(target, ExtSmoothSeekbar.getPublishedThumbX(seekbar, thumb))
                    }
                    after { param ->
                        val seekbar = param.thisObject as? View ?: return@after
                        val target = resolveSeekbarReceiver(seekbar, thumbXField.declaringClass, thumbXHolderRef)
                        if (target != null) {
                            originalPublishedThumb.get()?.let { thumbXField.setInt(target, it) }
                        }
                        originalPublishedThumb.remove()
                    }
                }
            }.onFailure { PatcherLog.info(it) { "SmoothSeekbar: getPublishedThumbX hook skipped" } }
        }

        ::seekbarOnDrawFingerprint.hookMethod {
            before { param ->
                val seekbar = param.thisObject as? View ?: return@before
                ExtSmoothSeekbar.onSeekbarDraw(seekbar)
                val target = resolveSeekbarReceiver(seekbar, thumbXField.declaringClass, thumbXHolderRef) ?: return@before
                val thumb = thumbXField.getInt(target)
                originalThumb.set(thumb)
                thumbXField.setInt(target, ExtSmoothSeekbar.getThumbX(seekbar, thumb))
            }
            after { param ->
                val seekbar = param.thisObject as? View ?: return@after
                val target = resolveSeekbarReceiver(seekbar, thumbXField.declaringClass, thumbXHolderRef)
                if (target != null) {
                    originalThumb.get()?.let { thumbXField.setInt(target, it) }
                }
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
