package io.github.a092devs.nexfusion.nexfusion.gboard

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import java.util.WeakHashMap

/**
 * Ported from jasonwu1994/Gboard-patches / GLYPHCHEMY (GPL-3.0) GboardSpacebarLogo:
 *
 * Hooks Gboard's SoftKeyView binding (`SoftKeyDef` methods such as `s`, `c`, `D`, `A` on 18.8+)
 * to render a crisp vector Google "G" logo on the spacebar, with automatic label hiding.
 */
object GboardSpacebarLogoHook {

    private const val TAG = "NexFusion"
    private const val OVERLAY_TAG = "nexfusion:spacebar-logo"
    private const val KEYCODE_SPACE = 62

    // Fallback Gboard resource identifiers
    private const val ID_SPACEBAR = 0x7f0b05b5
    private const val ID_PRIMARY_LABEL = 0x7f0b05f5
    private const val ID_DRAWABLE_GOOGLE_G = 0x7f080467

    private val installed = java.util.concurrent.atomic.AtomicBoolean(false)
    private val originalLabelVisibilities = WeakHashMap<View, Int>()

    fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return

        val softKeyViewClass = runCatching {
            classLoader.loadClass("com.google.android.libraries.inputmethod.widgets.SoftKeyView")
        }.getOrNull() ?: return

        runCatching {
            val bindMethods = softKeyViewClass.declaredMethods.filter { m ->
                m.parameterTypes.any { it.name.endsWith("SoftKeyDef") } ||
                    (m.parameterCount in 1..3 && (m.name == "a" || m.name == "b" || m.name == "j" || m.name == "k"))
            }

            for (method in bindMethods) {
                XposedBridge.hookMethod(method, object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val view = param.thisObject as? View ?: return
                        if (isSpacebarView(view, param.args)) {
                            applySpacebarLogo(view)
                        }
                    }
                })
            }
            Log.i(TAG, "NexFusion: Hooked Gboard spacebar logo on ${bindMethods.size} SoftKeyView method(s)")
        }
    }

    private fun isSpacebarView(view: View, args: Array<Any?>): Boolean {
        if (view.id == ID_SPACEBAR) return true
        val spaceId = view.resources.getIdentifier("key_pos_space", "id", view.context.packageName)
        if (spaceId != 0 && view.id == spaceId) return true

        val desc = view.contentDescription?.toString()?.lowercase() ?: ""
        if (desc.contains("space") || desc.contains("spacebar") || desc.contains("空白")) return true

        for (arg in args) {
            if (arg != null && isSpaceMetadata(arg)) {
                return true
            }
        }
        return false
    }

    private fun isSpaceMetadata(metadata: Any): Boolean {
        return runCatching {
            val clazz = metadata.javaClass
            for (field in clazz.declaredFields) {
                if (field.type == Int::class.javaPrimitiveType) {
                    field.isAccessible = true
                    if (field.getInt(metadata) == KEYCODE_SPACE) return true
                }
            }
            false
        }.getOrDefault(false)
    }

    internal fun applySpacebarLogo(softKeyView: View) {
        val root = softKeyView as? ViewGroup ?: return
        try {
            val context = root.context
            val labelResId = context.resources.getIdentifier("label", "id", context.packageName)
            val labelView = (if (labelResId != 0) root.findViewById<View>(labelResId) else null)
                ?: root.findViewById<View>(ID_PRIMARY_LABEL)
                ?: findTextViewChild(root)

            val tintColor = (labelView as? TextView)?.currentTextColor ?: Color.WHITE
            if (labelView != null) {
                if (!originalLabelVisibilities.containsKey(labelView)) {
                    originalLabelVisibilities[labelView] = labelView.visibility
                }
                labelView.visibility = View.INVISIBLE
            }

            val drawable = GoogleGDrawable(tintColor)
            val existingOverlay = root.findViewWithTag<ImageView>(OVERLAY_TAG)
            if (existingOverlay != null) {
                existingOverlay.setImageDrawable(drawable)
                existingOverlay.visibility = View.VISIBLE
                return
            }

            val overlay = ImageView(context).apply {
                tag = OVERLAY_TAG
                scaleType = ImageView.ScaleType.FIT_CENTER
                isClickable = false
                isFocusable = false
                setImageDrawable(drawable)
            }
            val sizePx = (22 * context.resources.displayMetrics.density).toInt()
            val lp = FrameLayout.LayoutParams(sizePx, sizePx, Gravity.CENTER)
            root.addView(overlay, lp)
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to apply spacebar logo", t)
        }
    }

    private fun findTextViewChild(parent: ViewGroup): View? {
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            if (child is TextView) return child
            if (child is ViewGroup) {
                val found = findTextViewChild(child)
                if (found != null) return found
            }
        }
        return null
    }

    private class GoogleGDrawable(color: Int) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.BUTT
        }
        private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        private val oval = RectF()

        override fun draw(canvas: Canvas) {
            val b = bounds
            val size = minOf(b.width(), b.height()).toFloat()
            if (size <= 0f) return
            val cx = b.exactCenterX()
            val cy = b.exactCenterY()
            val stroke = size * 0.21f
            val r = (size - stroke) * 0.44f
            paint.strokeWidth = stroke
            oval.set(cx - r, cy - r, cx + r, cy + r)
            // Draw the C-arc of 'G' from 42 deg to 318 deg (open on right)
            canvas.drawArc(oval, 42f, 276f, false, paint)
            // Draw the horizontal crossbar of 'G'
            val barTop = cy - stroke * 0.48f
            val barBottom = cy + stroke * 0.48f
            val barLeft = cx
            val barRight = cx + r + stroke * 0.46f
            canvas.drawRect(barLeft, barTop, barRight, barBottom, barPaint)
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
            barPaint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
            barPaint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
