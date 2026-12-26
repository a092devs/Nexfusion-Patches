// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Clean, zero-distortion runtime effects for Gboard:
 * - Smooth Suggestion Animations (4 styles, configurable duration)
 * - Key Press Visual Effects (non-intercepting ripple glow overlay, 6 styles, 9 palettes)
 * - Custom Key Press Sounds (5 synthesized sound profiles, volume slider)
 * - Optional Custom Theme Background Color tint
 */
object GboardEffects {
    private const val TAG = "NexFusion"
    private const val KEYBOARD_ROOT_TAG = ".keyboard-base-area.keyboard-outline"
    private const val FLOATING_ROOT_TAG = ".keyboard-base-area"
    private const val KEYBOARD_HOLDER_CLASS =
        "com.google.android.libraries.inputmethod.widgets.KeyboardHolder"

    private val installed = AtomicBoolean(false)

    fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        runCatching {
            val imsClass = runCatching {
                classLoader.loadClass("android.inputmethodservice.InputMethodService")
            }.getOrNull() ?: InputMethodService::class.java

            XposedBridge.hookAllMethods(imsClass, "onWindowShown", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val ims = param.thisObject as? InputMethodService ?: return
                    val decor = ims.window?.window?.decorView as? ViewGroup ?: return
                    decor.post { applyCustomThemeTint(ims, decor) }
                }
            })

            // Smooth suggestion strip animations with customizable style & duration.
            runCatching {
                val holderCls = classLoader.loadClass(
                    "com.google.android.apps.inputmethod.latin.keyboard.widget.LatinFixedCountCandidatesHolderView"
                )
                XposedBridge.hookAllMethods(holderCls, "onViewAdded", object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val host = param.thisObject as? View ?: return
                        val child = param.args.getOrNull(0) as? View ?: return
                        val ctx = host.context ?: return
                        if (!GboardPrefs.isEnabled(ctx, "smooth_suggestion_animations", true)) return
                        val style = GboardStudios.getInt(ctx, GboardStudios.KEY_SUGG_STYLE, 0)
                        val dur = GboardStudios.getInt(ctx, GboardStudios.KEY_SUGG_DURATION, 140)
                            .coerceIn(60, 320).toLong()
                        child.alpha = 0f
                        when (style) {
                            1 -> {
                                child.translationY = 18f
                                child.animate().alpha(1f).translationY(0f).setDuration(dur).start()
                            }
                            2 -> child.animate().alpha(1f).setDuration(dur).start()
                            3 -> {
                                child.scaleX = 0.78f
                                child.scaleY = 0.78f
                                child.translationY = 14f
                                child.animate()
                                    .alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                                    .setDuration(dur)
                                    .setInterpolator(android.view.animation.OvershootInterpolator(1.6f))
                                    .start()
                            }
                            else -> {
                                child.scaleX = 0.88f
                                child.scaleY = 0.88f
                                child.translationY = 10f
                                child.animate()
                                    .alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                                    .setDuration(dur)
                                    .start()
                            }
                        }
                    }
                })
            }

            // Keypress visual effects, subtle tap motion, and custom sounds.
            runCatching {
                XposedBridge.hookAllMethods(ViewGroup::class.java, "dispatchTouchEvent", object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val ev = param.args.getOrNull(0) as? MotionEvent ?: return
                        if (ev.actionMasked != MotionEvent.ACTION_DOWN) return
                        val vg = param.thisObject as? ViewGroup ?: return
                        if (!vg.javaClass.name.endsWith("SoftKeyboardView")) return
                        val ctx = vg.context ?: return
                        val showFx = GboardPrefs.isEnabled(ctx, "key_press_visual_effects", false)
                        val playSnd = GboardPrefs.isEnabled(ctx, "custom_keypress_sounds", false)
                        if (!showFx && !playSnd) return
                        if (playSnd) GboardSounds.playClick(ctx)
                        if (showFx) {
                            spawnBurstOverlay(vg, ev.x, ev.y)
                            val minBodyHeightPx = (80 * ctx.resources.displayMetrics.density).toInt()
                            if (vg.height >= minBodyHeightPx &&
                                GboardStudios.getBool(ctx, GboardStudios.KEY_EFFECT_MOTION, true)
                            ) {
                                val target = findTouchedKey(vg, ev.x, ev.y, 0)
                                target?.animate()?.cancel()
                                target?.scaleX = 0.94f
                                target?.scaleY = 0.94f
                                target?.animate()?.scaleX(1f)?.scaleY(1f)?.setDuration(110L)?.start()
                            }
                        }
                    }
                })
            }

            Log.i(TAG, "NexFusion: Gboard effects installed")
        }.onFailure {
            Log.w(TAG, "NexFusion: Gboard effects failed: ${it.message}")
        }
    }

    private fun applyCustomThemeTint(ims: InputMethodService, decor: ViewGroup) {
        if (!GboardPrefs.isEnabled(ims, "custom_theme_import", false)) return
        val tint = GboardUtilities.getCustomThemeBgColor(ims)
        if (tint == 0) return
        val inputArea = decor.findViewById<ViewGroup>(android.R.id.inputArea) ?: return
        val kbRoot = findByTag(inputArea, KEYBOARD_ROOT_TAG, 0)
            ?: findByTag(inputArea, FLOATING_ROOT_TAG, 0)
            ?: findByClassName(inputArea, KEYBOARD_HOLDER_CLASS, 0)
            ?: return
        kbRoot.background = ColorDrawable(tint)
    }

    private fun findByTag(vg: ViewGroup, targetTag: String, depth: Int): ViewGroup? {
        if (depth > 10) return null
        if (vg.tag?.toString() == targetTag) return vg
        for (i in 0 until vg.childCount) {
            val c = vg.getChildAt(i)
            if (c is ViewGroup && c.visibility == View.VISIBLE) {
                findByTag(c, targetTag, depth + 1)?.let { return it }
            }
        }
        return null
    }

    private fun findByClassName(vg: ViewGroup, clsName: String, depth: Int): ViewGroup? {
        if (depth > 10) return null
        if (vg.javaClass.name == clsName) return vg
        for (i in 0 until vg.childCount) {
            val c = vg.getChildAt(i)
            if (c is ViewGroup && c.visibility == View.VISIBLE) {
                findByClassName(c, clsName, depth + 1)?.let { return it }
            }
        }
        return null
    }

    private fun findTouchedKey(vg: ViewGroup, x: Float, y: Float, depth: Int): View? {
        if (depth > 6) return null
        for (i in vg.childCount - 1 downTo 0) {
            val child = vg.getChildAt(i)
            if (child.visibility != View.VISIBLE) continue
            if (x >= child.left && x <= child.right && y >= child.top && y <= child.bottom) {
                if (child.javaClass.name.contains("SoftKeyView")) return child
                if (child is ViewGroup) {
                    val found = findTouchedKey(child, x - child.left, y - child.top, depth + 1)
                    if (found != null) return found
                }
            }
        }
        return null
    }

    private var colorIdx = 0
    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     * Renders the keypress burst on the host's ViewOverlay instead of calling host.addView(...).
     * This avoids mutating SoftKeyboardView's child hierarchy during dispatchTouchEvent and
     * prevents rendering glitches on reused header/Google Translate SoftKeyboardViews.
     */
    private fun spawnBurstOverlay(host: ViewGroup, x: Float, y: Float) {
        if (host.width <= 0 || host.height <= 0) return
        val ctx = host.context ?: return
        runCatching {
            val pIdx = GboardStudios.getInt(ctx, GboardStudios.KEY_EFFECT_PALETTE, 0)
                .coerceIn(0, GboardStudios.PALETTES.lastIndex)
            val palette = GboardStudios.PALETTES[pIdx]
            val color = palette[colorIdx++ % palette.size]
            val style = GboardStudios.getInt(ctx, GboardStudios.KEY_EFFECT_STYLE, 2)
            val intensity = GboardStudios.getInt(ctx, GboardStudios.KEY_EFFECT_INTENSITY, 80) / 100f
            val drawable = BurstDrawable(host, x, y, color, style, intensity)
            drawable.setBounds(0, 0, host.width, host.height)
            host.overlay.add(drawable)
            drawable.start()
        }
    }

    private class BurstDrawable(
        private val host: ViewGroup,
        private val cx: Float,
        private val cy: Float,
        private val color: Int,
        private val style: Int,
        private val intensity: Float,
    ) : Drawable() {
        private val handler = mainHandler
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val durationMs = 280L
        private val frameMs = 16L
        private val startMs = System.currentTimeMillis()
        private var removed = false

        private val ticker = object : Runnable {
            override fun run() {
                if (removed) return
                val elapsed = System.currentTimeMillis() - startMs
                if (elapsed >= durationMs || !host.isAttachedToWindow) {
                    removed = true
                    runCatching { host.overlay.remove(this@BurstDrawable) }
                    return
                }
                invalidateSelf()
                handler.postDelayed(this, frameMs)
            }
        }

        fun start() {
            handler.post(ticker)
        }

        override fun draw(canvas: Canvas) {
            val elapsed = System.currentTimeMillis() - startMs
            if (elapsed >= durationMs) return
            val t = elapsed.toFloat() / durationMs
            val alpha = ((1f - t) * 145f * intensity).toInt().coerceIn(0, 255)
            paint.style = if (style == 5) Paint.Style.STROKE else Paint.Style.FILL
            paint.strokeWidth = 5f
            paint.color = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
            val radius = when (style) {
                1 -> 10f + 50f * t
                2 -> 20f + 98f * t
                3 -> 24f + 86f * t
                4 -> 16f + 115f * t
                else -> 14f + 78f * t
            }
            canvas.drawCircle(cx, cy, radius, paint)
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
