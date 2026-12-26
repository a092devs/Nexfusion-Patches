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
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Clean case-sensitive Text Shortcuts expander for Gboard.
 * Typing a configured shortcut followed by a space expands it automatically.
 */
object GboardTextShortcuts {
    private const val TAG = "NexFusion"
    private const val PREFS_NAME = "nexfusion_gboard_shortcuts"
    private const val KEY_MAP = "shortcuts_json"
    private val installed = AtomicBoolean(false)

    private val DEFAULTS = mapOf(
        "omw" to "On my way!",
        "brb" to "Be right back!",
        "tyvm" to "Thank you very much!",
    )

    fun loadAll(context: Context): LinkedHashMap<String, String> {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY_MAP, null)
        val map = LinkedHashMap<String, String>()
        if (raw.isNullOrBlank()) {
            map.putAll(DEFAULTS)
            return map
        }
        runCatching {
            val json = JSONObject(raw)
            val it = json.keys()
            while (it.hasNext()) {
                val k = it.next()
                map[k] = json.optString(k)
            }
        }
        return map
    }

    fun save(context: Context, shortcuts: Map<String, String>) {
        val json = JSONObject()
        shortcuts.forEach { (k, v) -> if (k.isNotBlank()) json.put(k.trim(), v) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MAP, json.toString())
            .apply()
    }

    fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        runCatching {
            val imsClass = runCatching {
                classLoader.loadClass("android.inputmethodservice.InputMethodService")
            }.getOrNull() ?: InputMethodService::class.java

            XposedBridge.hookAllMethods(imsClass, "onUpdateSelection", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val ims = param.thisObject as? InputMethodService ?: return
                    if (!GboardPrefs.isEnabled(ims, "text_shortcuts", true)) return
                    val ic = ims.currentInputConnection ?: return
                    val before = ic.getTextBeforeCursor(40, 0)?.toString() ?: return
                    if (!before.endsWith(" ")) return
                    val trimmed = before.dropLast(1)
                    val token = trimmed.substringAfterLast(' ').substringAfterLast('\n')
                    if (token.isEmpty()) return
                    val expansion = loadAll(ims)[token] ?: return
                    ic.beginBatchEdit()
                    ic.deleteSurroundingText(token.length + 1, 0)
                    ic.commitText("$expansion ", 1)
                    ic.endBatchEdit()
                }
            })
            Log.i(TAG, "NexFusion: Text Shortcuts hooked")
        }.onFailure {
            Log.w(TAG, "NexFusion: Text Shortcuts hook failed: ${it.message}")
        }
    }
}
