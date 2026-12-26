// Ported from MorpheApp/morphe-patches and jkennethcarino/adobo (GPL-3.0).
// https://github.com/MorpheApp/morphe-patches
// https://github.com/jkennethcarino/adobo
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.reddit

import android.app.Activity
import android.media.AudioTrack
import android.os.Bundle
import android.view.View
import app.morphe.extension.reddit.patches.AutoCaptionsPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.patch
import java.nio.ByteBuffer

private val audioWriteDepth = ThreadLocal.withInitial { 0 }

val RedditAutoCaptions = patch(
    name = "Auto captions",
    description = "Adds an option to show captions over videos as they play, made on your phone.",
    use = false,
) {
    if (!AutoCaptionsPatch.isSupported()) {
        PatcherLog.info { "RedditAutoCaptions: requires Android 13+" }
        return@patch
    }

    // 1. Register activity lifecycle callbacks via MainActivity.onCreate
    runCatching {
        val mainActivityClass = classLoader.loadClass("com.reddit.launch.main.MainActivity")
        val onCreate = XposedHelpers.findMethodExactIfExists(mainActivityClass, "onCreate", Bundle::class.java)
            ?: Activity::class.java.getDeclaredMethod("onCreate", Bundle::class.java)
        XposedBridge.hookMethod(onCreate, object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                val activity = param.thisObject as? Activity ?: return
                if (activity.javaClass.name == "com.reddit.launch.main.MainActivity") {
                    runCatching { AutoCaptionsPatch.onMainActivityCreated(activity) }
                }
            }
        })
    }.onFailure {
        PatcherLog.info { "RedditAutoCaptions: MainActivity.onCreate hook failed: ${it.message}" }
    }

    // 2. Intercept AudioTrack.write(ByteBuffer, int, int) for live on-device captions
    runCatching {
        val writeMethod = AudioTrack::class.java.getDeclaredMethod(
            "write",
            ByteBuffer::class.java,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
        )
        XposedBridge.hookMethod(writeMethod, object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (audioWriteDepth.get() != 0) return
                val track = param.thisObject as? AudioTrack ?: return
                val buf = param.args[0] as? ByteBuffer ?: return
                val size = param.args[1] as? Int ?: return
                val mode = param.args[2] as? Int ?: return
                audioWriteDepth.set(1)
                try {
                    param.result = AutoCaptionsPatch.write(track, buf, size, mode)
                } finally {
                    audioWriteDepth.set(0)
                }
            }
        })
    }.onFailure {
        PatcherLog.info { "RedditAutoCaptions: AudioTrack.write hook failed: ${it.message}" }
    }

    // 3. Forward SubtitleView.setCues(List) so existing captions suppress duplicate auto captions
    runCatching {
        val subtitleCandidates = listOf(
            "androidx.media3.ui.SubtitleView",
            "com.google.android.exoplayer2.ui.SubtitleView",
        )
        for (className in subtitleCandidates) {
            val cls = runCatching { classLoader.loadClass(className) }.getOrNull() ?: continue
            val setCues = XposedHelpers.findMethodExactIfExists(cls, "setCues", List::class.java) ?: continue
            XposedBridge.hookMethod(setCues, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as? View ?: return
                    @Suppress("UNCHECKED_CAST")
                    val cues = param.args[0] as? List<Any?>
                    runCatching { AutoCaptionsPatch.onSubtitleCues(view, cues) }
                }
            })
        }
    }.onFailure {
        PatcherLog.info { "RedditAutoCaptions: SubtitleView.setCues hook failed: ${it.message}" }
    }
}
