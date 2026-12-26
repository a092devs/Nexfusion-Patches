// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.content.ClipData
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.text.InputFilter
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import io.github.a092devs.nexfusion.PatchExecutor
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import org.luckypray.dexkit.query.enums.StringMatchType
import java.lang.reflect.Modifier

/**
 * Clean, version-independent runtime hooks for Gboard.
 * Every hook targets an exported Android/Gboard class or exact DexKit string anchor.
 */
object GboardRuntimeHooks {
    private const val TAG = "NexFusion"

    private val clipboardTtlMethods = findMethodListDirect {
        findMethod {
            matcher {
                usingStrings(listOf("getUnpinnedItemTimeLimitInMilliSeconds"), StringMatchType.Equals)
                paramTypes("android.content.Context")
                returnType("long")
            }
        }
    }

    /**
     * Removes the 200-character InputFilter.LengthFilter on TranslateKeyboard's EditText
     * without touching GoogleCloudTranslator or any network request.
     */
    fun installRemoveTranslateLimit(classLoader: ClassLoader) {
        runCatching {
            val translateKeyboardClass = classLoader.loadClass(
                "com.google.android.apps.inputmethod.libs.translate.TranslateKeyboard"
            )
            val softKeyboardViewClass = runCatching {
                classLoader.loadClass("com.google.android.libraries.inputmethod.widgets.SoftKeyboardView")
            }.getOrNull() ?: return@runCatching
            val keyboardViewDefClass = runCatching {
                classLoader.loadClass("com.google.android.libraries.inputmethod.metadata.KeyboardViewDef")
            }.getOrNull() ?: return@runCatching

            var hooked = 0
            for (method in translateKeyboardClass.declaredMethods) {
                val pts = method.parameterTypes
                if (method.returnType == Void.TYPE &&
                    pts.size == 2 &&
                    pts[0] == softKeyboardViewClass &&
                    pts[1] == keyboardViewDefClass
                ) {
                    XposedBridge.hookMethod(method, object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val self = param.thisObject ?: return
                            runCatching {
                                for (f in self.javaClass.declaredFields) {
                                    if (Modifier.isStatic(f.modifiers)) continue
                                    f.isAccessible = true
                                    val v = f.get(self)
                                    if (v is EditText) {
                                        stripLengthFilters(v)
                                    }
                                }
                            }
                        }
                    })
                    hooked++
                }
            }
            Log.i(TAG, "NexFusion: Remove Translate Limit hooked $hooked method(s)")
        }.onFailure {
            Log.w(TAG, "NexFusion: Remove Translate Limit failed: ${it.message}")
        }
    }

    private fun stripLengthFilters(editText: EditText) {
        val current = editText.filters ?: return
        val filtered = current.filterNot { it is InputFilter.LengthFilter }
        if (filtered.size != current.size) {
            editText.filters = filtered.toTypedArray()
        }
    }

    /**
     * Extends unpinned clipboard retention to 30 days.
     */
    fun installExtendedClipboardRetention(executor: PatchExecutor) {
        runCatching {
            val thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L
            val methods = executor.run { ::clipboardTtlMethods.dexMethodList }
            for (dm in methods) {
                val m = dm.getMethodInstance(executor.classLoader)
                XposedBridge.hookMethod(m, object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.result = thirtyDaysMs
                    }
                })
            }
            Log.i(TAG, "NexFusion: Extended clipboard retention hooked ${methods.size} method(s)")
        }.onFailure {
            Log.w(TAG, "NexFusion: Extended clipboard retention failed: ${it.message}")
        }
    }

    /**
     * Turns Gboard's dark keyboard background pure AMOLED black (#000000) in dark mode.
     */
    fun installAmoledDark(classLoader: ClassLoader) {
        runCatching {
            val imsClass = runCatching {
                classLoader.loadClass("android.inputmethodservice.InputMethodService")
            }.getOrNull() ?: InputMethodService::class.java

            val hook = object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val ims = param.thisObject as? InputMethodService ?: return
                    val nightMode = ims.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                    if (nightMode != Configuration.UI_MODE_NIGHT_YES) return
                    val decor = ims.window?.window?.decorView ?: return
                    decor.post { applyBlackBackground(decor, 0) }
                }
            }
            XposedBridge.hookAllMethods(imsClass, "onWindowShown", hook)
            Log.i(TAG, "NexFusion: AMOLED dark keyboard hooked")
        }.onFailure {
            Log.w(TAG, "NexFusion: AMOLED dark keyboard failed: ${it.message}")
        }
    }

    private fun applyBlackBackground(view: View, depth: Int) {
        if (depth > 4) return
        val bg = view.background
        if (bg is ColorDrawable && bg.color != Color.BLACK && Color.alpha(bg.color) > 200) {
            val lum = (Color.red(bg.color) + Color.green(bg.color) + Color.blue(bg.color)) / 3
            if (lum in 1..60) {
                view.setBackgroundColor(Color.BLACK)
            }
        } else if (bg is GradientDrawable && depth <= 2) {
            bg.setColor(Color.BLACK)
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                applyBlackBackground(view.getChildAt(i), depth + 1)
            }
        }
    }

    /**
     * Removes excess bottom padding on the keyboard window.
     */
    fun installZeroBottomInset(classLoader: ClassLoader) {
        runCatching {
            val imsClass = runCatching {
                classLoader.loadClass("android.inputmethodservice.InputMethodService")
            }.getOrNull() ?: InputMethodService::class.java
            XposedBridge.hookAllMethods(imsClass, "onWindowShown", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val ims = param.thisObject as? InputMethodService ?: return
                    val decor = ims.window?.window?.decorView ?: return
                    decor.post {
                        val content = decor.findViewById<View>(android.R.id.inputArea) ?: return@post
                        if (content.paddingBottom > 0) {
                            content.setPadding(
                                content.paddingLeft,
                                content.paddingTop,
                                content.paddingRight,
                                0
                            )
                        }
                    }
                }
            })
            Log.i(TAG, "NexFusion: Zero bottom inset hooked")
        }.onFailure {
            Log.w(TAG, "NexFusion: Zero bottom inset failed: ${it.message}")
        }
    }

    private val TRACKING_PARAMS = setOf(
        "fbclid", "gclid", "dclid", "gbraid", "wbraid",
        "yclid", "mc_cid", "mc_eid", "igshid", "igsh",
        "mkt_tok", "ref_src", "ref_url", "_hsenc", "_hsmi"
    )
    private val URL_REGEX = Regex("https?://[^\\s<>\"'()]+")

    /**
     * Strips tracking query parameters from URLs read from the clipboard.
     */
    fun installCleanClipboardLinks(classLoader: ClassLoader) {
        runCatching {
            val cmClass = classLoader.loadClass("android.content.ClipboardManager")
            XposedBridge.hookAllMethods(cmClass, "getPrimaryClip", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val clip = param.result as? ClipData ?: return
                    if (clip.itemCount <= 0) return
                    val text = clip.getItemAt(0)?.text?.toString() ?: return
                    if (!text.contains("http://") && !text.contains("https://")) return
                    val cleaned = URL_REGEX.replace(text) { m -> cleanUrl(m.value) }
                    if (cleaned != text) {
                        param.result = ClipData.newPlainText(clip.description?.label, cleaned)
                    }
                }
            })
            Log.i(TAG, "NexFusion: Clean clipboard links hooked")
        }.onFailure {
            Log.w(TAG, "NexFusion: Clean clipboard links failed: ${it.message}")
        }
    }

    private fun cleanUrl(raw: String): String = runCatching {
        val uri = Uri.parse(raw)
        val host = uri.host?.lowercase() ?: return raw
        val names = uri.queryParameterNames
        if (names.isEmpty()) return raw
        val isYouTube = host.contains("youtube.com") || host == "youtu.be"
        if (names.none { it.startsWith("utm_") || it in TRACKING_PARAMS || (isYouTube && it == "si") }) {
            return raw
        }
        val b = uri.buildUpon().clearQuery()
        for (n in names) {
            if (n.startsWith("utm_") || n in TRACKING_PARAMS || (isYouTube && n == "si")) continue
            for (v in uri.getQueryParameters(n)) b.appendQueryParameter(n, v)
        }
        b.build().toString()
    }.getOrDefault(raw)
}
