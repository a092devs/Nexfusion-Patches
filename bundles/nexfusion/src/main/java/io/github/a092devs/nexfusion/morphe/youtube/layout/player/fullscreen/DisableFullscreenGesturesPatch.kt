package io.github.a092devs.nexfusion.morphe.youtube.layout.player.fullscreen

import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import app.morphe.extension.youtube.patches.DisableFullscreenGesturesPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_51_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_28_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_30_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_36_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private val PlayerDragGestureTypeMethod = findMethodDirect {
    Fingerprint(
        accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.STATIC),
        returnType = "Ljava/lang/String;",
        parameters = listOf("I"),
        strings = listOf("FULLSCREEN_DRAGGED_DOWN", "MAXIMIZED_PULLED_UP"),
    )()
}

private object PlayerDragGestureInitFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "I",
    parameters = listOf("I", "I", "I", "I"),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            type = "Lcom/google/android/apps/youtube/app/watch/nextgenwatch/ui/NextGenWatchLayout;",
        ),
    ),
)

private val VideoZoomScaleBeginMethod = findMethodDirect {
    findMethod {
        matcher {
            name("onScaleBegin")
            returnType("Z")
            paramTypes("android.view.ScaleGestureDetector")
        }
    }.first { m ->
        val cls = m.declaredClass ?: return@first false
        val fields = cls.fields
        cls.interfaces.any { it.name.contains("OnScaleGestureListener") } &&
            fields.any { it.typeName == "android.view.ScaleGestureDetector" } &&
            fields.any { it.typeName == "android.view.GestureDetector" }
    }
}

private val VideoZoomTouchMethod = findMethodDirect {
    val cls = VideoZoomScaleBeginMethod(this).declaredClass!!
    cls.methods.first { m ->
        m.returnTypeName == "boolean" &&
            m.paramTypeNames == listOf("android.view.View", "android.view.MotionEvent")
    }
}

private object YouTubePlayerOverlaysLayoutConstructorFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/app/common/player/overlay/YouTubePlayerOverlaysLayout;",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    returnType = "V",
    parameters = listOf("Landroid/content/Context;", "Landroid/util/AttributeSet;"),
    filters = listOf(opcode(Opcode.RETURN_VOID)),
)

val DisableFullscreenGestures = patch(
    name = "Disable fullscreen gestures",
    description = "Adds options to selectively disable gestures for entering and exiting fullscreen mode, and to disable pinch-to-zoom.",
    use = false,
) {
    dependsOn(VersionCheck)

    val gesturePreferences = mutableSetOf(
        SwitchPreference("morphe_disable_fullscreen_pulled_up_gesture"),
        SwitchPreference("morphe_disable_fullscreen_dragged_down_gesture"),
        SwitchPreference("morphe_disable_fullscreen_sliding_down_gesture"),
        SwitchPreference("morphe_disable_fullscreen_zoom_gesture"),
    )
    if (is_21_36_or_greater) {
        gesturePreferences += SwitchPreference("morphe_restore_pinch_to_zoom")
    }
    PreferenceScreen.SWIPE_CONTROLS.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_disable_fullscreen_gestures",
            sorting = Sorting.UNSORTED,
            preferences = gesturePreferences,
        )
    )

    runCatching {
        val typeMethod = ::PlayerDragGestureTypeMethod.method.apply { isAccessible = true }
        PlayerDragGestureInitFingerprint.hookMethod {
            before { param ->
                val typeInt = param.args.getOrNull(3) as? Int ?: return@before
                val name = typeMethod.invoke(null, typeInt) as? String ?: return@before
                if (DisableFullscreenGesturesPatch.disableFullscreenGestures(name)) {
                    param.result = 0
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "DisableFullscreenGestures: drag hook skipped" } }

    runCatching {
        val scaleBegin = ::VideoZoomScaleBeginMethod.method.apply { isAccessible = true }
        scaleBegin.hookMethod {
            before { param ->
                val detector = param.args.firstOrNull() as? ScaleGestureDetector ?: return@before
                if (DisableFullscreenGesturesPatch.disableZoomGestureBegin(detector)) {
                    param.result = false
                }
            }
        }
        ::VideoZoomTouchMethod.hookMethod {
            before { param ->
                val v = param.args.getOrNull(0) as? View ?: return@before
                val ev = param.args.getOrNull(1) as? MotionEvent ?: return@before
                DisableFullscreenGesturesPatch.onZoomTouchEvent(v, ev)
            }
        }
        if (is_21_36_or_greater) {
            val zoomClass = scaleBegin.declaringClass
            runCatching {
                zoomClass.getDeclaredMethod("onScale", ScaleGestureDetector::class.java).hookMethod {
                    before { param ->
                        (param.args.firstOrNull() as? ScaleGestureDetector)
                            ?.let { DisableFullscreenGesturesPatch.onPinchScale(it) }
                    }
                }
            }
            runCatching {
                zoomClass.getDeclaredMethod("onScaleEnd", ScaleGestureDetector::class.java).hookMethod {
                    before { param ->
                        (param.args.firstOrNull() as? ScaleGestureDetector)
                            ?.let { DisableFullscreenGesturesPatch.onPinchScaleEnd(it) }
                    }
                }
            }
            runCatching {
                YouTubePlayerOverlaysLayoutConstructorFingerprint.hookMethod {
                    after { param ->
                        (param.thisObject as? View)?.let { DisableFullscreenGesturesPatch.attachPlayerOverlay(it) }
                    }
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "DisableFullscreenGestures: zoom hook skipped" } }

    if (is_20_51_or_greater && !is_21_30_or_greater) {
        insertLiteralOverride(45729199L, DisableFullscreenGesturesPatch::enableShortsZoomGesture)
    }
    if (is_21_28_or_greater) {
        insertLiteralOverride(45797801L, DisableFullscreenGesturesPatch::enableShortsZoomGesture)
    }

    runCatching {
        val zoomFlagMethod = ::FullscreenGestureZoomBoolMethod.method
        FullscreenGestureZoomFingerprint.hookMethod(
            io.github.a092devs.nexfusion.scopedHook(zoomFlagMethod) {
                after { param ->
                    val orig = param.result as? Boolean ?: return@after
                    param.result = DisableFullscreenGesturesPatch.disableBrokenFullscreenZoomFlag(orig)
                }
            }
        )
    }.onFailure { PatcherLog.info(it) { "DisableFullscreenGestures: zoom flag hook skipped" } }
}

private object FullscreenGestureZoomFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        opcode(Opcode.IF_NEZ),
        opcode(Opcode.IF_EQZ, io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(3)),
        opcode(Opcode.MOVE, io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        opcode(Opcode.GOTO, io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        opcode(Opcode.MOVE, io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        opcode(Opcode.IPUT_BOOLEAN, io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        opcode(Opcode.IGET_OBJECT, io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        opcode(Opcode.IGET_OBJECT, io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        io.github.a092devs.nexfusion.morphe.methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            returnType = "Z",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
        opcode(Opcode.MOVE_RESULT, io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        io.github.a092devs.nexfusion.morphe.methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            returnType = "Z",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(12),
        ),
        io.github.a092devs.nexfusion.morphe.literal(267894L),
    ),
)

private val FullscreenGestureZoomBoolMethod = findMethodDirect {
    FullscreenGestureZoomFingerprint.instructionMatches[8].instruction.methodRef!!
}
