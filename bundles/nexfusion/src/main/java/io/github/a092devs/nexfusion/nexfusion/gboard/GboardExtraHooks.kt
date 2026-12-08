package io.github.a092devs.nexfusion.nexfusion.gboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.util.Log
import android.view.View
import android.view.ViewGroup
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge

/**
 * Additional 18.8+ Gboard features inspired by GLYPHCHEMY:
 *
 * 1. `GboardCleanClipboardLinksHook`: Strips common tracking query parameters (`utm_*`, `fbclid`,
 *    `gclid`, `yclid`, `mc_eid`, `igshid`, and `si` on YouTube links) when reading/pasting clipboard links.
 * 2. `GboardAmoledDarkHook`: Turns Gboard's dark keyboard background pure AMOLED black (`#000000`)
 *    when dark mode is active.
 */
object GboardCleanClipboardLinksHook {

    private const val TAG = "NexFusion"
    private val installed = java.util.concurrent.atomic.AtomicBoolean(false)

    private val TRACKING_PARAMS = setOf(
        "fbclid", "gclid", "dclid", "gbraid", "wbraid",
        "yclid", "mc_cid", "mc_eid", "igshid", "igsh",
        "mkt_tok", "ref_src", "ref_url", "_hsenc", "_hsmi"
    )
    private val URL_REGEX = Regex("https?://[^\\s<>\"'()]+")

    fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return

        runCatching {
            val cmClass = classLoader.loadClass("android.content.ClipboardManager")
            XposedBridge.hookAllMethods(cmClass, "getPrimaryClip", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val clip = param.result as? ClipData ?: return
                    if (clip.itemCount <= 0) return
                    val first = clip.getItemAt(0)
                    val text = first.text?.toString() ?: return
                    val cleaned = cleanUrlsInText(text)
                    if (cleaned != text) {
                        param.result = ClipData.newPlainText(clip.description.label, cleaned)
                    }
                }
            })
            Log.i(TAG, "NexFusion: Hooked Gboard Clean clipboard links")
        }.onFailure {
            Log.w(TAG, "NexFusion: Failed to hook Clean clipboard links", it)
        }
    }

    private fun cleanUrlsInText(input: String): String {
        if (!input.contains("http://") && !input.contains("https://")) return input
        return URL_REGEX.replace(input) { match ->
            cleanSingleUrl(match.value)
        }
    }

    private fun cleanSingleUrl(rawUrl: String): String {
        return runCatching {
            val uri = Uri.parse(rawUrl)
            val host = uri.host?.lowercase() ?: return rawUrl
            val names = uri.queryParameterNames
            if (names.isEmpty()) return rawUrl

            val isYouTube = host.contains("youtube.com") || host == "youtu.be"
            val hasTracking = names.any { name ->
                name.startsWith("utm_") || name in TRACKING_PARAMS || (isYouTube && name == "si")
            }
            if (!hasTracking) return rawUrl

            val builder = uri.buildUpon().clearQuery()
            for (name in names) {
                if (name.startsWith("utm_") || name in TRACKING_PARAMS || (isYouTube && name == "si")) {
                    continue
                }
                for (v in uri.getQueryParameters(name)) {
                    builder.appendQueryParameter(name, v)
                }
            }
            builder.build().toString()
        }.getOrDefault(rawUrl)
    }
}

object GboardAmoledDarkHook {

    private const val TAG = "NexFusion"
    private const val KEYBOARD_ROOT_TAG = ".keyboard-base-area.keyboard-outline"
    private const val FLOATING_KEYBOARD_ROOT_TAG = ".keyboard-base-area"
    private val installed = java.util.concurrent.atomic.AtomicBoolean(false)
    private val hookedDecorViews = java.util.Collections.newSetFromMap(java.util.WeakHashMap<View, Boolean>())

    fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return

        val imsClass = runCatching {
            classLoader.loadClass("android.inputmethodservice.InputMethodService")
        }.getOrNull() ?: InputMethodService::class.java

        runCatching {
            val hook = object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val service = param.thisObject as? InputMethodService ?: return
                    val isDark = (service.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                        Configuration.UI_MODE_NIGHT_YES
                    if (!isDark) return
                    val window = service.window?.window ?: return
                    val decor = window.decorView
                    val applyBlack = Runnable {
                        runCatching {
                            applyPureBlackTree(decor)
                            @Suppress("DEPRECATION")
                            run {
                                window.navigationBarColor = Color.BLACK
                            }
                        }
                    }
                    if (hookedDecorViews.add(decor)) {
                        decor.viewTreeObserver.addOnGlobalLayoutListener {
                            if (service.isInputViewShown) {
                                applyBlack.run()
                            }
                        }
                    }
                    applyBlack.run()
                    decor.post(applyBlack)
                    decor.postDelayed(applyBlack, 80L)
                }
            }
            XposedBridge.hookAllMethods(imsClass, "onWindowShown", hook)
            XposedBridge.hookAllMethods(imsClass, "onConfigureWindow", hook)
            Log.i(TAG, "NexFusion: Hooked Gboard AMOLED dark keyboard")
        }.onFailure {
            Log.w(TAG, "NexFusion: Failed to hook AMOLED dark keyboard", it)
        }
    }

    private fun applyPureBlackTree(view: View) {
        val tagStr = view.tag?.toString() ?: ""
        val clsName = view.javaClass.name
        if (!clsName.contains("SoftKeyView") &&
            (tagStr.contains("keyboard-base-area") ||
                tagStr.contains("keyboard-body-area") ||
                tagStr.contains("keyboard-header") ||
                tagStr.contains("keyboard-area"))
        ) {
            val bg = view.background
            if (bg is GradientDrawable) {
                bg.mutate()
                bg.setColor(Color.BLACK)
                view.invalidate()
            } else {
                view.setBackgroundColor(Color.BLACK)
            }
        }
        if (view is ViewGroup && !clsName.contains("SoftKeyView")) {
            for (i in 0 until view.childCount) {
                applyPureBlackTree(view.getChildAt(i))
            }
        }
    }
}
