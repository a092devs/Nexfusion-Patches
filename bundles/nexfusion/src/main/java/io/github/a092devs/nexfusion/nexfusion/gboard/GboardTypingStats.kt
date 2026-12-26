// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.util.Log
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lightweight local typing statistics tracker stored privately on device.
 */
object GboardTypingStats {
    private const val TAG = "NexFusion"
    private const val PREFS_NAME = "nexfusion_gboard_stats"
    private const val KEY_WORDS = "words_typed"
    private const val KEY_CHARS = "chars_typed"
    private val installed = AtomicBoolean(false)

    @Volatile private var sessionWords = 0L
    @Volatile private var sessionChars = 0L

    fun getTotalWords(context: Context): Long =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getLong(KEY_WORDS, 0L) + sessionWords

    fun getTotalChars(context: Context): Long =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getLong(KEY_CHARS, 0L) + sessionChars

    fun reset(context: Context) {
        sessionWords = 0L
        sessionChars = 0L
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_WORDS, 0L)
            .putLong(KEY_CHARS, 0L)
            .apply()
    }

    private fun flush(context: Context) {
        if (sessionWords == 0L && sessionChars == 0L) return
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val w = sp.getLong(KEY_WORDS, 0L) + sessionWords
        val c = sp.getLong(KEY_CHARS, 0L) + sessionChars
        sessionWords = 0L
        sessionChars = 0L
        sp.edit().putLong(KEY_WORDS, w).putLong(KEY_CHARS, c).apply()
    }

    fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        runCatching {
            val imsClass = runCatching {
                classLoader.loadClass("android.inputmethodservice.InputMethodService")
            }.getOrNull() ?: InputMethodService::class.java

            var lastLen = 0
            XposedBridge.hookAllMethods(imsClass, "onUpdateSelection", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val ims = param.thisObject as? InputMethodService ?: return
                    if (!GboardPrefs.isEnabled(ims, "typing_stats", true)) return
                    val ic = ims.currentInputConnection ?: return
                    val text = ic.getTextBeforeCursor(16, 0)?.toString() ?: return
                    val delta = text.length - lastLen
                    lastLen = text.length
                    if (delta in 1..4) {
                        sessionChars += delta
                        if (text.endsWith(" ")) sessionWords++
                    }
                }
            })
            XposedBridge.hookAllMethods(imsClass, "onFinishInputView", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val ims = param.thisObject as? InputMethodService ?: return
                    flush(ims)
                }
            })
            Log.i(TAG, "NexFusion: Typing Statistics hooked")
        }.onFailure {
            Log.w(TAG, "NexFusion: Typing Statistics hook failed: ${it.message}")
        }
    }
}
