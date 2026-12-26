// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.view.View

/**
 * Hardware-canvas-safe clipped BackgroundBlurDrawable builder for Android 12+ Frosted Glass.
 *
 * Unlike `Window.setBackgroundBlurRadius(...)` (which blurs the entire full-height IME window),
 * `ViewRootImpl.createBackgroundBlurDrawable()` is clipped strictly to the keyboard container's
 * own bounds, keeping the app above the keyboard 100% sharp and untouched.
 */
object GboardGlassBlurLayer {

    fun createFrostedBackground(
        host: View,
        blurRadiusPx: Int,
        tintAlpha: Int,
        isDark: Boolean,
        topCornerPx: Float = 0f,
    ): Drawable {
        val tintColor = if (isDark) {
            Color.argb(tintAlpha.coerceIn(0, 235), 22, 24, 32)
        } else {
            Color.argb(tintAlpha.coerceIn(0, 235), 240, 243, 248)
        }
        val tint = ColorDrawable(tintColor)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return tint
        }

        val blurDrawable = createBackgroundBlurDrawable(host, blurRadiusPx.coerceIn(1, 160), topCornerPx)
            ?: return tint

        return SafeBlurLayerDrawable(arrayOf(blurDrawable, tint), blurDrawable)
    }

    private fun createBackgroundBlurDrawable(host: View, radiusPx: Int, topCornerPx: Float): Drawable? {
        return runCatching {
            val getRoot = host.javaClass.getMethod("getViewRootImpl")
            val viewRoot = getRoot.invoke(host) ?: return null
            val create = viewRoot.javaClass.getMethod("createBackgroundBlurDrawable")
            val drawable = create.invoke(viewRoot) as? Drawable ?: return null

            drawable.javaClass.getMethod("setBlurRadius", Int::class.javaPrimitiveType)
                .invoke(drawable, radiusPx)
            if (topCornerPx > 0f) {
                runCatching {
                    drawable.javaClass.getMethod(
                        "setCornerRadius",
                        Float::class.javaPrimitiveType,
                        Float::class.javaPrimitiveType,
                        Float::class.javaPrimitiveType,
                        Float::class.javaPrimitiveType,
                    ).invoke(drawable, topCornerPx, topCornerPx, 0f, 0f)
                }
            }
            drawable
        }.getOrNull()
    }

    /**
     * Prevents `BackgroundBlurDrawable` from crashing software canvases (e.g. Gboard CopyImageView
     * or platform snapshots) by skipping the blur layer whenever `canvas.isHardwareAccelerated` is false.
     */
    private class SafeBlurLayerDrawable(
        layers: Array<Drawable>,
        private val blur: Drawable,
    ) : LayerDrawable(layers) {
        @Volatile private var failed = false

        override fun draw(canvas: Canvas) {
            val drawBlur = !failed && canvas.isHardwareAccelerated
            for (i in 0 until numberOfLayers) {
                val layer = getDrawable(i) ?: continue
                if (layer !== blur) {
                    layer.draw(canvas)
                } else if (drawBlur) {
                    val saved = canvas.save()
                    try {
                        blur.draw(canvas)
                    } catch (_: Throwable) {
                        failed = true
                    } finally {
                        canvas.restoreToCount(saved)
                    }
                }
            }
        }
    }
}
