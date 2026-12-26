/*
 * Copyright 2026 NexFusion contributors
 * GPL-3.0-or-later
 */

package io.github.a092devs.nexfusion.nexfusion.common

import android.app.Activity
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import io.github.a092devs.nexfusion.Patch
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.patch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Shared dynamic AMOLED black theme patch.
 *
 * Maps Material 3 / Compose / View neutral dark surfaces to pure `#000000` (base) or
 * `#0E0E0E` (subtle elevated containers such as floating search bars and pills so they
 * remain clearly distinguishable against pure black). Safe in light mode because all
 * hooks respect the active night-mode configuration.
 */
fun createAmoledThemePatch(
    appLabel: String,
    preserveElevatedSearchBar: Boolean = false,
): Patch = patch(
    name = "AMOLED black",
    description = "Applies pure AMOLED black backgrounds dynamically to $appLabel dark mode surfaces, bars, cards, and sheets.",
    use = false,
) {
    val elevatedSurface = 0xFF0E0E0E.toInt()
    val lastKnownDark = AtomicBoolean(false)

    fun isDark(res: Resources?): Boolean {
        val r = res ?: return lastKnownDark.get()
        val dark = (r.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        lastKnownDark.set(dark)
        return dark
    }

    fun mapDarkSurface(color: Int, allowSlightlyHigherBg: Boolean = false): Int {
        val alpha = color ushr 24
        if (alpha < 230) return color
        val r = (color ushr 16) and 0xFF
        val g = (color ushr 8) and 0xFF
        val b = color and 0xFF
        val max = maxOf(r, g, b)
        val ceiling = if (allowSlightlyHigherBg) 76 else 68
        if (max > ceiling || max == 0) return color
        val min = minOf(r, g, b)
        if (max - min > 22) return color
        val mapped = if (preserveElevatedSearchBar) {
            if (max <= 38) Color.BLACK else elevatedSurface
        } else {
            if (max <= 64) Color.BLACK else elevatedSurface
        }
        return if (alpha == 0xFF) mapped else (alpha shl 24) or (mapped and 0x00FFFFFF)
    }

    fun mapColorStateList(csl: ColorStateList, allowSlightlyHigherBg: Boolean = false): ColorStateList {
        val defaultColor = csl.defaultColor
        val mapped = mapDarkSurface(defaultColor, allowSlightlyHigherBg)
        return if (mapped != defaultColor) ColorStateList.valueOf(mapped) else csl
    }

    val applyWindowBlack = object : XC_MethodHook() {
        override fun afterHookedMethod(param: MethodHookParam) {
            val activity = param.thisObject as? Activity ?: return
            if (!isDark(activity.resources)) return
            activity.window?.apply {
                setBackgroundDrawable(ColorDrawable(Color.BLACK))
                @Suppress("DEPRECATION")
                runCatching {
                    statusBarColor = Color.BLACK
                    navigationBarColor = Color.BLACK
                }
            }
        }
    }

    // Only apply window background in onPostCreate so activity resume / transition
    // animations remain untouched.
    runCatching { XposedBridge.hookAllMethods(Activity::class.java, "onPostCreate", applyWindowBlack) }

    runCatching {
        val getColor2 = Resources::class.java.getMethod(
            "getColor",
            Int::class.javaPrimitiveType,
            Resources.Theme::class.java,
        )
        XposedBridge.hookMethod(
            getColor2,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (!isDark(param.thisObject as? Resources)) return
                    val color = param.result as? Int ?: return
                    val mapped = mapDarkSurface(color)
                    if (mapped != color) param.result = mapped
                }
            },
        )
    }

    runCatching {
        @Suppress("DEPRECATION")
        val getColor1 = Resources::class.java.getMethod("getColor", Int::class.javaPrimitiveType)
        XposedBridge.hookMethod(
            getColor1,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (!isDark(param.thisObject as? Resources)) return
                    val color = param.result as? Int ?: return
                    val mapped = mapDarkSurface(color)
                    if (mapped != color) param.result = mapped
                }
            },
        )
    }

    runCatching {
        XposedBridge.hookAllMethods(
            View::class.java,
            "setBackgroundColor",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as? View ?: return
                    if (!isDark(view.resources)) return
                    val color = param.args.firstOrNull() as? Int ?: return
                    val mapped = mapDarkSurface(color, allowSlightlyHigherBg = true)
                    if (mapped != color) param.args[0] = mapped
                }
            },
        )
    }

    runCatching {
        XposedBridge.hookAllMethods(
            View::class.java,
            "setBackgroundTintList",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as? View ?: return
                    if (!isDark(view.resources)) return
                    val csl = param.args.firstOrNull() as? ColorStateList ?: return
                    val mapped = mapColorStateList(csl, allowSlightlyHigherBg = true)
                    if (mapped !== csl) param.args[0] = mapped
                }
            },
        )
    }

    runCatching {
        XposedBridge.hookAllConstructors(
            ColorDrawable::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!lastKnownDark.get()) return
                    val color = param.args.firstOrNull() as? Int ?: return
                    val mapped = mapDarkSurface(color, allowSlightlyHigherBg = true)
                    if (mapped != color) param.args[0] = mapped
                }
            },
        )
    }

    runCatching {
        XposedBridge.hookAllMethods(
            ColorDrawable::class.java,
            "setColor",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!lastKnownDark.get()) return
                    val color = param.args.firstOrNull() as? Int ?: return
                    val mapped = mapDarkSurface(color, allowSlightlyHigherBg = true)
                    if (mapped != color) param.args[0] = mapped
                }
            },
        )
    }

    runCatching {
        XposedBridge.hookAllMethods(
            GradientDrawable::class.java,
            "setColor",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!lastKnownDark.get()) return
                    val arg = param.args.firstOrNull() ?: return
                    if (arg is Int) {
                        val mapped = mapDarkSurface(arg, allowSlightlyHigherBg = true)
                        if (mapped != arg) param.args[0] = mapped
                    } else if (arg is ColorStateList) {
                        val mapped = mapColorStateList(arg, allowSlightlyHigherBg = true)
                        if (mapped !== arg) param.args[0] = mapped
                    }
                }
            },
        )
    }

    // Opaque-only neutral dark surface mapping for Jetpack Compose (e.g. GmmComposeView rows in
    // Maps Settings using #131314) without touching semi-transparent fades, ripples, or animations.
    fun mapOpaqueDarkComposeSurface(color: Int): Int? {
        if ((color ushr 24) != 0xFF) return null
        val r = (color ushr 16) and 0xFF
        val g = (color ushr 8) and 0xFF
        val b = color and 0xFF
        val max = maxOf(r, g, b)
        val composeCeiling = if (preserveElevatedSearchBar) 44 else 64
        if (max == 0 || max > composeCeiling) return null
        val min = minOf(r, g, b)
        if (max - min > 14) return null
        return Color.BLACK
    }

    runCatching {
        val paintSetColorInt = Paint::class.java.getMethod("setColor", Int::class.javaPrimitiveType)
        XposedBridge.hookMethod(
            paintSetColorInt,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!lastKnownDark.get()) return
                    val color = param.args[0] as? Int ?: return
                    val mapped = mapOpaqueDarkComposeSurface(color) ?: return
                    param.args[0] = mapped
                }
            },
        )
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching {
            val paintSetColorLong = Paint::class.java.getMethod("setColor", Long::class.javaPrimitiveType)
            XposedBridge.hookMethod(
                paintSetColorLong,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!lastKnownDark.get()) return
                        val colorLong = param.args[0] as? Long ?: return
                        if (!Color.isSrgb(colorLong)) return
                        val mapped = mapOpaqueDarkComposeSurface(Color.toArgb(colorLong)) ?: return
                        param.args[0] = Color.pack(mapped)
                    }
                },
            )
        }
    }
}
