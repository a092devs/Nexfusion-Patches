// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import androidx.annotation.RequiresApi

/**
 * Real Android 13+ AGSL Liquid Glass shader keycap renderer with Fresnel rim,
 * bevel, specular glare lobe, chromatic dispersion, and press lens bulge.
 */
object GboardGlassShader {
    @Volatile var shaderBroken = false
    @Volatile var lensBroken = false

    private const val CAP_AGSL = """
uniform float2 size;
uniform float radius;
uniform float dark;
uniform float2 light;
uniform float press;
uniform float dp;
uniform float tintK;
uniform float edgeK;
uniform float dispK;
uniform float density;
uniform float thicknessK;
uniform float depthK;
float sdRound(float2 p, float2 b, float r) {
  float2 q = abs(p) - b + r;
  return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}
half4 main(float2 xy) {
  float d = sdRound(xy - size * 0.5, size * 0.5, radius);
  float aa = 1.0 - smoothstep(-0.75, 0.75, d);
  if (aa <= 0.0) return half4(0);
  float e = 0.5;
  float2 g = float2(
    sdRound(xy + float2(e, 0.0) - size * 0.5, size * 0.5, radius) - sdRound(xy - float2(e, 0.0) - size * 0.5, size * 0.5, radius),
    sdRound(xy + float2(0.0, e) - size * 0.5, size * 0.5, radius) - sdRound(xy - float2(0.0, e) - size * 0.5, size * 0.5, radius)
  );
  float2 n = normalize(g + 1e-5);
  float2 c = size * 0.5;
  float2 p = xy - c;
  float v = clamp(xy.y / max(1.0, size.y), 0.0, 1.0);
  float depth = max(-d, 0.0);
  float body = (mix(0.09, 0.03, v) + 0.12 * press) * density * tintK;
  if (dark < 0.5) body = min(0.85, (mix(0.46, 0.36, v) + 0.10 * press) * mix(1.0, density, 0.5) * tintK);
  float2 ld = -normalize(light + 1e-5);
  float cs = dot(n, ld);
  float facing = max(cs, 0.0);
  float tk = max(0.25, thicknessK);
  float fres = pow(1.0 - clamp(depth / (1.4 * dp * tk), 0.0, 1.0), 3.0);
  float rimLit = fres * (0.24 + 0.50 * facing) * edgeK;
  float lobe = pow(cs * cs, 1.4);
  float side = mix(0.28, 1.0, smoothstep(-0.15, 0.15, cs));
  float glareGeo = pow(1.0 - clamp(depth / (3.0 * dp * tk), 0.0, 1.0), 2.2);
  float glare = lobe * side * glareGeo * (0.72 - 0.14 * dark) * (1.0 - 0.25 * press) * edgeK;
  float bevel = smoothstep(0.0, 1.0, 1.0 - clamp(depth / (5.5 * dp * tk), 0.0, 1.0)) * facing * 0.14 * edgeK;
  float ang = atan(n.y, n.x);
  float3 spectrum = 0.5 + 0.5 * cos(ang * 2.0 + float3(0.0, 2.094, 4.188));
  float fringe = fres * facing * 0.16 * dispK;
  float pool = press * exp(-dot(p / max(c, float2(1.0)), p / max(c, float2(1.0))) * 1.45) * 0.26;
  float glow = clamp(body + rimLit + glare + bevel + pool, 0.0, 1.0);
  float bandIn = smoothstep(0.6 * dp, 1.4 * dp, depth);
  float bandOut = 1.0 - smoothstep(2.2 * dp, 4.2 * dp, depth);
  float band = bandIn * bandOut * (0.09 + 0.08 * dark) * (1.0 - 0.6 * facing) * max(0.0, depthK);
  float3 col = float3(1.0) * glow + (spectrum - 0.5) * fringe;
  float a = clamp(glow + fringe * 0.5 + band * (1.0 - glow), 0.0, 1.0);
  col = clamp(col, float3(0.0), float3(a));
  return half4(half3(col) * half(aa), half(a * aa));
}
"""

    private const val LENS_AGSL = """
uniform shader content;
uniform float2 size;
uniform float2 at;
uniform float k;
uniform float dispersion;
half4 main(float2 xy) {
  float2 d = xy - at;
  float r = length(d) / max(1.0, min(size.x, size.y) * 0.62);
  float bulge = k * 0.42 * exp(-r * r * 1.35);
  float2 base = at + d * (1.0 - bulge);
  float2 disp = d * k * 0.024 * dispersion * smoothstep(0.14, 0.9, r);
  half4 m = content.eval(base);
  half4 sr = content.eval(base + disp);
  half4 sb = content.eval(base - disp);
  half a = m.a;
  return half4(min(half3(sr.r, m.g, sb.b), half3(a)), a);
}
"""

    fun isAvailable(): Boolean = Build.VERSION.SDK_INT >= 33 && !shaderBroken

    fun createKeyDrawable(
        cornerRadiusPx: Float,
        dp: Float,
        insetH: Float,
        insetV: Float,
        isDark: Boolean,
        tintK: Float,
        edgeK: Float,
        dispK: Float,
    ): Drawable? {
        if (!isAvailable()) return null
        return runCatching {
            AgslKeyCapDrawable(
                cornerRadiusPx = cornerRadiusPx,
                dp = dp,
                insetH = insetH,
                insetV = insetV,
                isDark = isDark,
                tintK = tintK,
                edgeK = edgeK,
                dispK = dispK,
            )
        }.onFailure {
            shaderBroken = true
        }.getOrNull()
    }

    fun applyPressLens(view: View, strength: Float, fx: Float, fy: Float, dispersion: Float = 0.65f) {
        if (Build.VERSION.SDK_INT < 33 || !isAvailable() || lensBroken) return
        if (strength < 0.02f || view.width <= 0 || view.height <= 0) {
            runCatching { view.setRenderEffect(null) }
            return
        }
        runCatching {
            applyLensApi33(view, strength, fx, fy, dispersion)
        }.onFailure {
            lensBroken = true
            runCatching { view.setRenderEffect(null) }
        }
    }

    fun clearPressLens(view: View) {
        if (Build.VERSION.SDK_INT >= 31) {
            runCatching { view.setRenderEffect(null) }
        }
    }

    @RequiresApi(33)
    private fun applyLensApi33(view: View, strength: Float, fx: Float, fy: Float, dispersion: Float) {
        val shader = RuntimeShader(LENS_AGSL).apply {
            setFloatUniform("size", view.width.toFloat(), view.height.toFloat())
            setFloatUniform("at", fx, fy)
            setFloatUniform("k", strength)
            setFloatUniform("dispersion", dispersion)
        }
        view.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "content"))
    }

    @RequiresApi(33)
    class AgslKeyCapDrawable(
        private val cornerRadiusPx: Float,
        private val dp: Float,
        private val insetH: Float,
        private val insetV: Float,
        private val isDark: Boolean,
        private val tintK: Float,
        private val edgeK: Float,
        private val dispK: Float,
    ) : Drawable() {
        private val shader = RuntimeShader(CAP_AGSL)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var lastW = -1f
        private var lastH = -1f

        override fun draw(canvas: Canvas) {
            if (!canvas.isHardwareAccelerated) return
            val w = (bounds.width() - insetH * 2f).coerceAtLeast(1f)
            val h = (bounds.height() - insetV * 2f).coerceAtLeast(1f)
            if (w != lastW || h != lastH) {
                lastW = w
                lastH = h
                shader.setFloatUniform("size", w, h)
                shader.setFloatUniform("radius", cornerRadiusPx.coerceAtMost(minOf(w, h) * 0.48f))
                shader.setFloatUniform("dark", if (isDark) 1f else 0f)
                shader.setFloatUniform("light", 0.35f, 0.94f)
                shader.setFloatUniform("press", 0f)
                shader.setFloatUniform("dp", dp)
                shader.setFloatUniform("tintK", tintK)
                shader.setFloatUniform("edgeK", edgeK)
                shader.setFloatUniform("dispK", dispK)
                shader.setFloatUniform("density", 1.0f)
                shader.setFloatUniform("thicknessK", 0.65f)
                shader.setFloatUniform("depthK", 0.55f)
                paint.shader = shader
            }
            val saved = canvas.save()
            canvas.translate(bounds.left + insetH, bounds.top + insetV)
            canvas.drawRect(0f, 0f, w, h, paint)
            canvas.restoreToCount(saved)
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
