package io.github.a092devs.nexfusion.morphe.youtube.interaction.seekbar

import android.graphics.Point
import android.view.MotionEvent
import android.view.View
import app.morphe.extension.youtube.patches.TapToSeekPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private val timeBarIsScrubbingMethodRef = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    TimeBarCompleteHiddenScrubFingerprint.instructionMatches.first().instruction.methodRef!!
}

private val timeBarCompleteScrubMethodRef = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    TimeBarCompleteHiddenScrubFingerprint.instructionMatches[3].instruction.methodRef!!
}

val enableTapToSeekPatch = patch(
    description = "Adds an option to enable tap to seek on the seekbar of the video player.",
) {
    PreferenceScreen.SEEKBAR.addPreferences(
        SwitchPreference("morphe_tap_to_seek", summary = true),
    )

    // Find the required methods to tap the seekbar.
    val startSeek = ::tapSeekStartMethod.method
    val updateSeek = ::tapSeekUpdateMethod.method
    val pointField = ::tapSeekPointField.field
    val getPoint = pointField.type.getMethod("get")

    TapToSeekFingerprint.hookMethod(scopedHook(::tapSeekTouchDownMethod.method) {
        after {
            if (it.hasThrowable() || it.thisObject !== outerParam.thisObject ||
                (outerParam.args[0] as MotionEvent).action != MotionEvent.ACTION_DOWN ||
                !TapToSeekPatch.tapToSeekEnabled()) return@after
            val point = getPoint(pointField.get(outerParam.thisObject)) as Point
            startSeek(outerParam.thisObject, point.x)
            updateSeek(outerParam.thisObject, point.x)
        }
    })

    try {
        val isScrubbingMethod = ::timeBarIsScrubbingMethodRef.method.apply { isAccessible = true }
        val completeScrubMethod = ::timeBarCompleteScrubMethodRef.method.apply { isAccessible = true }

        TimeBarCompleteHiddenScrubFingerprint.hookMethod {
            before { param ->
                val view = param.thisObject as? View ?: return@before
                val event = param.args.getOrNull(0) as? MotionEvent ?: return@before
                if (TapToSeekPatch.shouldCompleteScrub(view, event) &&
                    isScrubbingMethod.invoke(view) == true
                ) {
                    completeScrubMethod.invoke(view)
                }
            }
        }
    } catch (t: Throwable) {
        PatcherLog.info(t) { "EnableTapToSeek: shouldCompleteScrub hook skipped" }
    }
}
