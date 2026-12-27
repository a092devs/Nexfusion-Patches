// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import java.lang.ref.WeakReference
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.E
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Inline math evaluator for Gboard with suggestion-chip presentation:
 * Typing an expression ending with `=` shows the calculated result as selectable chips above
 * Gboard's suggestion bar instead of immediately overwriting what the user typed.
 *
 * - Tap the result chip (e.g. `= 14`) to append the answer after `=` (`2(3+4)=14`).
 * - Tap `Replace` (or long-press the result chip) to replace the expression with just `14`.
 *
 * Supports:
 * - Basic & grouped math: `+`, `-`, `*`/`×`, `/`/`÷`, `^`, `%` (modulo or trailing percent), `!` (factorial), parentheses
 * - Implicit multiplication: e.g. `2(3+4)=`, `2pi=`, `(2+1)(3+2)=`
 * - Constants: `pi`/`π`, `e`
 * - Scientific functions (trig in degrees by default, `*r` for radians):
 *   `sqrt`/`√`, `cbrt`, `abs`, `round`, `floor`, `ceil`, `sin`, `cos`, `tan`,
 *   `asin`, `acos`, `atan`, `sinr`, `cosr`, `tanr`, `log`, `ln`, `exp`
 */
object GboardCalculator {
    private const val TAG = "NexFusion"
    private const val OVERLAY_TAG = "nexfusion_calc_overlay"
    private const val AUTO_DISMISS_MS = 10_000L
    private val installed = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val displayToken = java.util.concurrent.atomic.AtomicInteger(0)
    private var activeOverlay: WeakReference<View>? = null
    private var dismissRunnable: Runnable? = null
    private var pendingCheck: Runnable? = null

    // Matches a trailing candidate expression right before `=` without matching URLs or plain words.
    private val EXPR_REGEX = Regex(
        """(?<![A-Za-z0-9_:])([0-9A-Za-z_π√×÷+\-*/^%!().\s]+?)\s*=$""",
    )

    private val FUNCTIONS = setOf(
        "sqrt", "cbrt", "abs", "round", "floor", "ceil",
        "sin", "cos", "tan", "asin", "acos", "atan",
        "sinr", "cosr", "tanr", "log", "ln", "exp",
    )

    private val HAS_MATH_SIGNAL = Regex(
        """[+\-*/^%!×÷√]|\b(?:sqrt|cbrt|abs|round|floor|ceil|sin|cos|tan|asin|acos|atan|sinr|cosr|tanr|log|ln|exp|pi)\b|π""",
        RegexOption.IGNORE_CASE,
    )

    fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        runCatching {
            val imsClass = runCatching {
                classLoader.loadClass("android.inputmethodservice.InputMethodService")
            }.getOrNull() ?: InputMethodService::class.java

            XposedBridge.hookAllMethods(imsClass, "onUpdateSelection", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val ims = param.thisObject as? InputMethodService ?: return
                    if (!GboardPrefs.isEnabled(ims, "simple_calculator", true)) {
                        dismissSuggestion()
                        return
                    }
                    // Run immediately and also after a short delay in case the host editor
                    // commits `=` slightly after onUpdateSelection fires.
                    checkAndShow(ims)
                    pendingCheck?.let { mainHandler.removeCallbacks(it) }
                    val ref = WeakReference(ims)
                    val task = Runnable { ref.get()?.let(::checkAndShow) }
                    pendingCheck = task
                    mainHandler.postDelayed(task, 60L)
                }
            })

            XposedBridge.hookAllMethods(imsClass, "onFinishInputView", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    dismissSuggestion()
                }
            })

            Log.i(TAG, "NexFusion: Calculator overlay hooked")
        }.onFailure {
            Log.w(TAG, "NexFusion: Calculator hook failed: ${it.message}")
        }
    }

    private fun checkAndShow(ims: InputMethodService) {
        val ic = ims.currentInputConnection ?: run {
            dismissSuggestion()
            return
        }
        val before = ic.getTextBeforeCursor(128, 0)?.toString() ?: run {
            dismissSuggestion()
            return
        }
        if (!before.endsWith("=")) {
            dismissSuggestion()
            return
        }
        val match = EXPR_REGEX.find(before) ?: run {
            dismissSuggestion()
            return
        }
        val expr = extractTrailingExpression(match.groupValues[1]) ?: run {
            dismissSuggestion()
            return
        }
        if (!HAS_MATH_SIGNAL.containsMatchIn(expr)) {
            dismissSuggestion()
            return
        }
        val value = evaluate(expr) ?: run {
            dismissSuggestion()
            return
        }
        val formatted = formatResult(value)
        val startIdx = before.lastIndexOf(expr)
        if (startIdx < 0) {
            dismissSuggestion()
            return
        }
        val rawSpanLen = before.substring(startIdx).length
        showSuggestionBar(ims, formatted, rawSpanLen)
    }

    private fun dismissSuggestion() {
        displayToken.incrementAndGet()
        pendingCheck?.let { mainHandler.removeCallbacks(it) }
        pendingCheck = null
        dismissRunnable?.let { mainHandler.removeCallbacks(it) }
        dismissRunnable = null
        val remove = Runnable {
            activeOverlay?.get()?.let { old ->
                runCatching { (old.parent as? ViewGroup)?.removeView(old) }
            }
            activeOverlay = null
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            remove.run()
        } else {
            mainHandler.post(remove)
        }
    }

    private fun showSuggestionBar(
        ims: InputMethodService,
        answer: String,
        replaceSpanLen: Int,
    ) {
        val token = displayToken.incrementAndGet()
        val show = Runnable {
            if (token != displayToken.get()) return@Runnable
            val icNow = ims.currentInputConnection ?: return@Runnable
            val beforeNow = icNow.getTextBeforeCursor(128, 0)?.toString()
            if (beforeNow == null || !beforeNow.endsWith("=")) return@Runnable

            dismissRunnable?.let { mainHandler.removeCallbacks(it) }
            activeOverlay?.get()?.let { old ->
                runCatching { (old.parent as? ViewGroup)?.removeView(old) }
            }
            activeOverlay = null

            val root = (ims.window?.window?.decorView as? ViewGroup) ?: return@Runnable
            root.findViewWithTag<View>(OVERLAY_TAG)?.let { stale ->
                runCatching { (stale.parent as? ViewGroup)?.removeView(stale) }
            }

            val isDark = (ims.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val density = ims.resources.displayMetrics.density
            fun dp(v: Int) = (v * density).toInt()

            val inputArea = root.findViewById<View>(android.R.id.inputArea) ?: return@Runnable
            val strip = findSuggestionStripView(inputArea, density)
            val sampledBg = extractOpaqueColor(strip?.background)
                ?: extractOpaqueColor(inputArea.background)
            val sampledText = findSampleTextColor(strip)
            val chipBg = sampledBg?.let { blendTowards(it, if (isDark) Color.WHITE else Color.BLACK, 0.14f) }
                ?: if (isDark) Color.parseColor("#282C34") else Color.parseColor("#E3E8F0")
            val primaryText = sampledText
                ?: if (isColorDark(chipBg)) Color.WHITE else Color.parseColor("#181A1F")
            val accentStroke = if (isColorDark(chipBg)) Color.parseColor("#55FFFFFF") else Color.parseColor("#33000000")

            fun appendAnswer() {
                val ic = ims.currentInputConnection ?: return
                ic.beginBatchEdit()
                ic.commitText(answer, 1)
                ic.endBatchEdit()
                dismissSuggestion()
            }

            fun replaceExpression() {
                val ic = ims.currentInputConnection ?: return
                ic.beginBatchEdit()
                ic.deleteSurroundingText(replaceSpanLen, 0)
                ic.commitText(answer, 1)
                ic.endBatchEdit()
                dismissSuggestion()
            }

            // Rounded pill chip styled dynamically from Gboard's active suggestion strip colors.
            // Persists until the user taps it, edits/deletes past `=`, or closes the keyboard.
            val chip = TextView(ims).apply {
                tag = OVERLAY_TAG
                text = "= $answer"
                setTextColor(primaryText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                isSingleLine = true
                isClickable = true
                isFocusable = false
                setPadding(dp(18), dp(6), dp(18), dp(6))
                background = GradientDrawable().apply {
                    setColor(chipBg)
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(1), accentStroke)
                }
                elevation = dp(10).toFloat()
                translationZ = dp(10).toFloat()
                setOnClickListener { appendAnswer() }
                setOnLongClickListener {
                    replaceExpression()
                    true
                }
            }

            val rootLoc = IntArray(2)
            root.getLocationOnScreen(rootLoc)

            chip.measure(
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            )

            val topMarginPx = if (strip != null) {
                val stripLoc = IntArray(2)
                strip.getLocationOnScreen(stripLoc)
                val relY = stripLoc[1] - rootLoc[1]
                (relY + (strip.height - chip.measuredHeight) / 2).coerceAtLeast(0)
            } else {
                val areaLoc = IntArray(2)
                inputArea.getLocationOnScreen(areaLoc)
                ((findKeyboardVisibleTop(inputArea, areaLoc[1]) - rootLoc[1]) + dp(4)).coerceAtLeast(0)
            }

            val target: ViewGroup = (inputArea as? FrameLayout) ?: root
            val targetLoc = IntArray(2)
            target.getLocationOnScreen(targetLoc)
            val finalTop = (topMarginPx + rootLoc[1] - targetLoc[1]).coerceAtLeast(0)

            val lp = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL,
            ).apply {
                topMargin = finalTop
            }

            runCatching {
                target.addView(chip, lp)
                chip.bringToFront()
                activeOverlay = WeakReference(chip)
            }.onFailure {
                Log.w(TAG, "NexFusion: Calculator overlay attach failed: ${it.message}")
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            show.run()
        } else {
            mainHandler.post(show)
        }
    }

    private fun extractOpaqueColor(drawable: android.graphics.drawable.Drawable?): Int? {
        if (drawable == null) return null
        return when (drawable) {
            is ColorDrawable -> drawable.color.takeIf { (it ushr 24) >= 200 }
            is GradientDrawable -> drawable.color?.defaultColor?.takeIf { (it ushr 24) >= 200 }
            else -> null
        }
    }

    private fun findSampleTextColor(root: View?): Int? {
        if (root == null) return null
        if (root is TextView && root.visibility == View.VISIBLE && root.tag != OVERLAY_TAG) {
            val c = root.currentTextColor
            if ((c ushr 24) >= 180) return c
        }
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                findSampleTextColor(root.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

    private fun blendTowards(base: Int, target: Int, fraction: Float): Int {
        val inv = 1f - fraction
        val r = ((Color.red(base) * inv) + (Color.red(target) * fraction)).toInt().coerceIn(0, 255)
        val g = ((Color.green(base) * inv) + (Color.green(target) * fraction)).toInt().coerceIn(0, 255)
        val b = ((Color.blue(base) * inv) + (Color.blue(target) * fraction)).toInt().coerceIn(0, 255)
        return Color.argb(255, r, g, b)
    }

    private fun isColorDark(color: Int): Boolean {
        val lum = 0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)
        return lum < 140.0
    }

    /**
     * Dynamically locates Gboard's visible suggestion/header strip inside `inputArea`
     * (wide, ~28–80dp tall bar at the top of the keyboard) without relying on hardcoded IDs.
     */
    private fun findSuggestionStripView(inputArea: View, density: Float): View? {
        val minH = (28f * density).toInt()
        val maxH = (84f * density).toInt()
        val minW = (inputArea.width * 0.6f).toInt().coerceAtLeast(1)
        var best: View? = null
        var bestTop = Int.MAX_VALUE
        val loc = IntArray(2)

        fun walk(v: View) {
            if (v.visibility != View.VISIBLE || v.width <= 0 || v.height <= 0) return
            if (v.tag == OVERLAY_TAG) return
            if (v.width >= minW && v.height in minH..maxH) {
                v.getLocationOnScreen(loc)
                if (loc[1] > 0 && loc[1] < bestTop) {
                    bestTop = loc[1]
                    best = v
                }
            }
            if (v is ViewGroup) {
                for (i in 0 until v.childCount) walk(v.getChildAt(i))
            }
        }
        walk(inputArea)
        return best
    }

    private fun findKeyboardVisibleTop(inputArea: View, fallback: Int): Int {
        var bestTop = Int.MAX_VALUE
        val loc = IntArray(2)
        fun walk(v: View) {
            if (v.visibility != View.VISIBLE || v.width <= 0 || v.height <= 0) return
            if (v.tag == OVERLAY_TAG) return
            if (v !is ViewGroup) {
                v.getLocationOnScreen(loc)
                if (loc[1] > 0 && loc[1] < bestTop) bestTop = loc[1]
            } else {
                for (i in 0 until v.childCount) walk(v.getChildAt(i))
            }
        }
        walk(inputArea)
        return if (bestTop == Int.MAX_VALUE) fallback else bestTop
    }

    /**
     * When text like `"Total is 2*(3+4)"` precedes `=`, trim leading prose words so only
     * `"2*(3+4)"` is evaluated and suggested.
     */
    private fun extractTrailingExpression(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (evaluate(trimmed) != null) return trimmed

        val boundaries = ArrayList<Int>()
        for (i in trimmed.indices) {
            if (trimmed[i].isWhitespace() && i + 1 < trimmed.length && !trimmed[i + 1].isWhitespace()) {
                boundaries.add(i + 1)
            }
        }
        for (start in boundaries) {
            val cand = trimmed.substring(start).trim()
            if (cand.isNotEmpty() && HAS_MATH_SIGNAL.containsMatchIn(cand) && evaluate(cand) != null) {
                return cand
            }
        }
        return null
    }

    private fun formatResult(value: Double): String {
        val clean = if (abs(value) < 1e-12) 0.0 else value
        return when {
            clean % 1.0 == 0.0 && abs(clean) < 1e15 -> clean.toLong().toString()
            abs(clean) >= 1e12 || (clean != 0.0 && abs(clean) < 1e-6) -> {
                String.format(Locale.US, "%.6e", clean)
            }
            else -> {
                String.format(Locale.US, "%.6f", clean).trimEnd('0').trimEnd('.')
            }
        }
    }

    internal fun evaluate(expr: String): Double? = runCatching {
        val s = expr
            .replace(" ", "")
            .replace("\t", "")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .lowercase(Locale.ROOT)
        if (s.isEmpty()) return null

        var pos = 0

        fun peek(): Char = if (pos < s.length) s[pos] else '\u0000'
        fun eat(ch: Char): Boolean {
            if (peek() == ch) {
                pos++
                return true
            }
            return false
        }

        fun factorial(n: Double): Double {
            if (n < 0.0 || n > 170.0 || n % 1.0 != 0.0) {
                throw IllegalArgumentException("Invalid factorial")
            }
            var acc = 1.0
            var i = 2
            val limit = n.toInt()
            while (i <= limit) {
                acc *= i
                i++
            }
            return acc
        }

        fun applyFunction(name: String, arg: Double): Double = when (name) {
            "sqrt" -> {
                if (arg < 0.0) throw ArithmeticException("sqrt negative")
                sqrt(arg)
            }
            "cbrt" -> cbrt(arg)
            "abs" -> abs(arg)
            "round" -> round(arg)
            "floor" -> floor(arg)
            "ceil" -> ceil(arg)
            "sin" -> sin(Math.toRadians(arg))
            "cos" -> cos(Math.toRadians(arg))
            "tan" -> tan(Math.toRadians(arg))
            "asin" -> Math.toDegrees(asin(arg))
            "acos" -> Math.toDegrees(acos(arg))
            "atan" -> Math.toDegrees(atan(arg))
            "sinr" -> sin(arg)
            "cosr" -> cos(arg)
            "tanr" -> tan(arg)
            "log" -> {
                if (arg <= 0.0) throw ArithmeticException("log domain")
                log10(arg)
            }
            "ln" -> {
                if (arg <= 0.0) throw ArithmeticException("ln domain")
                ln(arg)
            }
            "exp" -> exp(arg)
            else -> throw IllegalArgumentException("Unknown function: $name")
        }

        lateinit var parseExpr: () -> Double
        lateinit var parseTerm: () -> Double
        lateinit var parsePow: () -> Double
        lateinit var parsePostfix: () -> Double
        lateinit var parsePrimary: () -> Double

        parsePrimary = {
            when {
                eat('+') -> parsePrimary()
                eat('-') -> -parsePrimary()
                eat('√') -> {
                    val v = parsePrimary()
                    applyFunction("sqrt", v)
                }
                eat('(') -> {
                    val x = parseExpr()
                    if (!eat(')')) throw IllegalArgumentException("Missing )")
                    x
                }
                eat('π') -> PI
                peek().isDigit() || peek() == '.' -> {
                    val start = pos
                    while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                    if (start == pos) throw IllegalArgumentException("Expected number")
                    s.substring(start, pos).toDouble()
                }
                peek().isLetter() -> {
                    val start = pos
                    while (pos < s.length && s[pos].isLetter()) pos++
                    val ident = s.substring(start, pos)
                    when {
                        ident == "pi" -> PI
                        ident == "e" -> E
                        ident in FUNCTIONS -> {
                            val arg = if (eat('(')) {
                                val inner = parseExpr()
                                if (!eat(')')) throw IllegalArgumentException("Missing )")
                                inner
                            } else {
                                parsePrimary()
                            }
                            applyFunction(ident, arg)
                        }
                        else -> throw IllegalArgumentException("Unknown identifier: $ident")
                    }
                }
                else -> throw IllegalArgumentException("Unexpected char: ${peek()}")
            }
        }

        parsePostfix = {
            var x = parsePrimary()
            while (true) {
                when {
                    eat('!') -> x = factorial(x)
                    eat('%') -> {
                        val next = peek()
                        val isBinary = next.isDigit() || next == '.' || next == '(' || next == 'π' || next == '√' || next.isLetter()
                        if (isBinary) {
                            pos--
                            break
                        }
                        x /= 100.0
                    }
                    else -> break
                }
            }
            x
        }

        parsePow = {
            val base = parsePostfix()
            if (eat('^')) base.pow(parsePow()) else base
        }

        parseTerm = {
            var x = parsePow()
            while (true) {
                when {
                    eat('*') -> x *= parsePow()
                    eat('/') -> {
                        val d = parsePow()
                        if (d == 0.0) throw ArithmeticException("Divide by zero")
                        x /= d
                    }
                    eat('%') -> {
                        val d = parsePow()
                        if (d == 0.0) throw ArithmeticException("Modulo by zero")
                        x %= d
                    }
                    peek() == '(' || peek() == 'π' || peek() == '√' || peek().isLetter() -> {
                        x *= parsePow()
                    }
                    else -> break
                }
            }
            x
        }

        parseExpr = {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+') -> x += parseTerm()
                    eat('-') -> x -= parseTerm()
                    else -> break
                }
            }
            x
        }

        val result = parseExpr()
        if (pos != s.length || result.isNaN() || result.isInfinite()) null else result
    }.getOrNull()
}
