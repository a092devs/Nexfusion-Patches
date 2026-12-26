// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.inputmethodservice.InputMethodService
import android.util.Log
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Clean inline math evaluator for Gboard:
 * Typing an expression ending with `=` (e.g., `25*4+10=`) replaces it with the result (`110`),
 * supporting `+`, `-`, `*`, `/`, `%`, `^`, and parentheses.
 */
object GboardCalculator {
    private const val TAG = "NexFusion"
    private val installed = AtomicBoolean(false)
    private val EXPR_REGEX = Regex("""([0-9]+(?:\.[0-9]+)?(?:\s*[+\-*/^%()]\s*[0-9]*(?:\.[0-9]+)?)+)\s*=$""")

    fun install(classLoader: ClassLoader) {
        if (!installed.compareAndSet(false, true)) return
        runCatching {
            val imsClass = runCatching {
                classLoader.loadClass("android.inputmethodservice.InputMethodService")
            }.getOrNull() ?: InputMethodService::class.java

            XposedBridge.hookAllMethods(imsClass, "onUpdateSelection", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val ims = param.thisObject as? InputMethodService ?: return
                    if (!GboardPrefs.isEnabled(ims, "simple_calculator", true)) return
                    val ic = ims.currentInputConnection ?: return
                    val before = ic.getTextBeforeCursor(64, 0)?.toString() ?: return
                    if (!before.endsWith("=")) return
                    val match = EXPR_REGEX.find(before) ?: return
                    val expr = match.groupValues[1]
                    val value = evaluate(expr) ?: return
                    val formatted = if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e15) {
                        value.toLong().toString()
                    } else {
                        String.format(java.util.Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
                    }
                    ic.beginBatchEdit()
                    ic.deleteSurroundingText(match.value.length, 0)
                    ic.commitText(formatted, 1)
                    ic.endBatchEdit()
                }
            })
            Log.i(TAG, "NexFusion: Simple Calculator hooked")
        }.onFailure {
            Log.w(TAG, "NexFusion: Simple Calculator hook failed: ${it.message}")
        }
    }

    internal fun evaluate(expr: String): Double? = runCatching {
        val s = expr.replace(" ", "")
        var pos = 0

        fun peek(): Char = if (pos < s.length) s[pos] else '\u0000'
        fun eat(ch: Char): Boolean {
            if (peek() == ch) { pos++; return true }
            return false
        }

        lateinit var parseExpr: () -> Double
        lateinit var parseTerm: () -> Double
        lateinit var parsePow: () -> Double
        lateinit var parseFactor: () -> Double

        parseFactor = {
            if (eat('+')) parseFactor()
            else if (eat('-')) -parseFactor()
            else if (eat('(')) {
                val x = parseExpr()
                if (!eat(')')) throw IllegalArgumentException("Missing )")
                x
            } else {
                val start = pos
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                if (start == pos) throw IllegalArgumentException("Expected number")
                s.substring(start, pos).toDouble()
            }
        }
        parsePow = {
            var x = parseFactor()
            if (eat('^')) x = Math.pow(x, parsePow())
            x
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
                    eat('%') -> x %= parsePow()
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
