// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Interactive customization dialogs ("Studios") for Gboard visual effects,
 * custom keypress sounds, suggestion animations, and floating web search.
 */
object GboardStudios {
    private const val PREFS_NAME = "nexfusion_gboard_prefs"

    // --- Frosted Glass keys ---
    const val KEY_FROSTED_BLUR = "fx_frosted_blur_strength"          // 1..100 (maps to 1..160 px)
    const val KEY_FROSTED_BG_OPACITY = "fx_frosted_bg_opacity"       // 0..100%
    const val KEY_FROSTED_KEY_OPACITY = "fx_frosted_key_opacity"     // 0..100%
    const val KEY_FROSTED_SEAMLESS_NAV = "fx_frosted_seamless_nav"   // Boolean

    // --- Liquid Glass Keys ---
    const val KEY_LIQUID_FROST = "fx_liquid_frost"                   // 0..100%
    const val KEY_LIQUID_BACKDROP = "fx_liquid_backdrop_opacity"     // 0..100%
    const val KEY_LIQUID_EDGE = "fx_liquid_edge_intensity"           // 20..100%
    const val KEY_LIQUID_TINT = "fx_liquid_tint_intensity"           // 0..100%
    const val KEY_LIQUID_CORNER = "fx_liquid_corner_dp"              // 4..32 dp
    const val KEY_LIQUID_LENS = "fx_liquid_lens_highlight"           // Boolean
    const val KEY_LIQUID_JELLY = "fx_liquid_jelly_squish"            // Boolean

    // --- Key Press Visual Effects ---
    const val KEY_EFFECT_STYLE = "fx_key_style"                      // 0..5
    const val KEY_EFFECT_PALETTE = "fx_key_palette"                  // 0..8
    const val KEY_EFFECT_INTENSITY = "fx_key_intensity"              // 20..100%
    const val KEY_EFFECT_MOTION = "fx_key_motion_enabled"            // Boolean

    // --- Custom Key Press Sounds ---
    const val KEY_SOUND_PACK = "fx_sound_pack"                       // 0..4
    const val KEY_SOUND_VOLUME = "fx_sound_volume"                   // 10..100%

    // --- Smooth Suggestion Animations ---
    const val KEY_SUGG_STYLE = "fx_suggestion_style"                 // 0..3
    const val KEY_SUGG_DURATION = "fx_suggestion_duration_ms"        // 60..320 ms

    // --- Floating Web Search ---
    const val KEY_WEB_ENGINE = "fx_web_search_engine"                // google | duckduckgo | bing | custom
    const val KEY_WEB_CUSTOM_URL = "fx_web_search_custom_url"
    const val KEY_WEB_HEIGHT_PCT = "fx_web_search_height_pct"        // 50..90%
    const val KEY_WEB_TOOLBAR_BTN = "fx_web_search_toolbar_btn"      // Boolean

    val EFFECT_STYLES = arrayOf("Splash", "Bubbles", "Watercolor", "Soft Halo", "Color Wave", "Border Pulse")
    val PALETTE_NAMES = arrayOf(
        "Rainbow", "Mint & Sky", "Pastel Pop", "Ocean & Teal",
        "Peach & Sky", "Spring", "Sunset & Berry", "Neon Violet", "Emerald & Ice",
    )
    val PALETTES: Array<IntArray> = arrayOf(
        intArrayOf(0xFFFF5252.toInt(), 0xFFFFD740.toInt(), 0xFF69F0AE.toInt(), 0xFF40C4FF.toInt()),
        intArrayOf(0xFF7BC8F6.toInt(), 0xFF8BE0E0.toInt(), 0xFFA2E6C1.toInt(), 0xFFCDECA8.toInt()),
        intArrayOf(0xFFA4D8EC.toInt(), 0xFFF3A6C8.toInt(), 0xFF8FD6B4.toInt(), 0xFFFFCA4B.toInt()),
        intArrayOf(0xFF3E63DD.toInt(), 0xFF4E80EE.toInt(), 0xFF00C2D1.toInt(), 0xFF3CE0B0.toInt()),
        intArrayOf(0xFF82C4F8.toInt(), 0xFFFCD09E.toInt(), 0xFFF9B596.toInt(), 0xFFF48C82.toInt()),
        intArrayOf(0xFF9EE4B5.toInt(), 0xFFC9ECAD.toInt(), 0xFFF5E6A3.toInt(), 0xFFF5B7B8.toInt()),
        intArrayOf(0xFF1F9A95.toInt(), 0xFFFFD54F.toInt(), 0xFFFF6D3B.toInt(), 0xFFB81D6F.toInt()),
        intArrayOf(0xFF8E24AA.toInt(), 0xFFE040FB.toInt(), 0xFFFFB74D.toInt(), 0xFFFFE0B2.toInt()),
        intArrayOf(0xFF3CA38B.toInt(), 0xFF34C4A8.toInt(), 0xFF66C9DF.toInt(), 0xFFC5F0FF.toInt()),
    )
    val SOUND_PACKS = arrayOf("Mechanical Click", "Soft Pop", "Typewriter", "Bubble", "Muted Tick")
    val SUGG_STYLES = arrayOf("Fade + Pop", "Slide Up", "Fade Only", "Bounce")

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    fun getInt(ctx: Context, key: String, def: Int) = prefs(ctx).getInt(key, def)
    fun setInt(ctx: Context, key: String, v: Int) = prefs(ctx).edit().putInt(key, v).apply()
    fun getBool(ctx: Context, key: String, def: Boolean) = prefs(ctx).getBoolean(key, def)
    fun setBool(ctx: Context, key: String, v: Boolean) = prefs(ctx).edit().putBoolean(key, v).apply()
    fun getStr(ctx: Context, key: String, def: String) = prefs(ctx).getString(key, def) ?: def
    fun setStr(ctx: Context, key: String, v: String) = prefs(ctx).edit().putString(key, v).apply()

    fun hasStudio(key: String): Boolean = when (key) {
        "key_press_visual_effects",
        "custom_keypress_sounds",
        "smooth_suggestion_animations",
        "custom_theme_import",
        -> true
        else -> false
    }

    fun openStudioFor(activity: Activity, key: String, onChanged: () -> Unit = {}) {
        when (key) {
            "key_press_visual_effects" -> showKeyEffectsStudio(activity, onChanged)
            "custom_keypress_sounds" -> showCustomSoundsStudio(activity, onChanged)
            "smooth_suggestion_animations" -> showSuggestionAnimationsStudio(activity, onChanged)
            "custom_theme_import" -> {
                GboardUtilities.showThemePicker(activity)
                onChanged()
            }
        }
    }

    // =========================================================================
    // 1. Frosted Glass Studio
    // =========================================================================
    fun showFrostedGlassStudio(activity: Activity, onChanged: () -> Unit = {}) {
        buildStudioDialog(
            activity = activity,
            title = "Frosted Glass",
            subtitle = "Live translucent keyboard blur (Android 12+)",
            onReset = {
                setInt(activity, KEY_FROSTED_BLUR, 28)
                setInt(activity, KEY_FROSTED_BG_OPACITY, 68)
                setInt(activity, KEY_FROSTED_KEY_OPACITY, 82)
                setBool(activity, KEY_FROSTED_SEAMLESS_NAV, true)
                Toast.makeText(activity, "Frosted Glass reset to defaults", Toast.LENGTH_SHORT).show()
            },
            onClose = onChanged,
        ) { ui ->
            ui.addToggle("Enable Frosted Glass", "Turns off Liquid Glass Keys automatically",
                GboardPrefs.isEnabled(activity, "frosted_glass", false)) { on ->
                GboardPrefs.setEnabled(activity, "frosted_glass", on)
                if (on) GboardPrefs.setEnabled(activity, "liquid_glass_keys", false)
            }
            ui.addSlider("Blur Strength", 1, 100, getInt(activity, KEY_FROSTED_BLUR, 28), "%") {
                setInt(activity, KEY_FROSTED_BLUR, it)
            }
            ui.addSlider("Background Opacity", 0, 100, getInt(activity, KEY_FROSTED_BG_OPACITY, 68), "%") {
                setInt(activity, KEY_FROSTED_BG_OPACITY, it)
            }
            ui.addSlider("Key Surface Opacity", 15, 100, getInt(activity, KEY_FROSTED_KEY_OPACITY, 82), "%") {
                setInt(activity, KEY_FROSTED_KEY_OPACITY, it)
            }
            ui.addToggle("Seamless Navigation Bar", "Extend frosted background behind gesture bar",
                getBool(activity, KEY_FROSTED_SEAMLESS_NAV, true)) {
                setBool(activity, KEY_FROSTED_SEAMLESS_NAV, it)
            }
        }
    }

    // =========================================================================
    // 2. Liquid Glass Keys Studio
    // =========================================================================
    fun showLiquidGlassStudio(activity: Activity, onChanged: () -> Unit = {}) {
        buildStudioDialog(
            activity = activity,
            title = "Liquid Glass Keys",
            subtitle = "Translucent specular glass keycaps with rim highlights",
            onReset = {
                setInt(activity, KEY_LIQUID_FROST, 45)
                setInt(activity, KEY_LIQUID_BACKDROP, 52)
                setInt(activity, KEY_LIQUID_EDGE, 80)
                setInt(activity, KEY_LIQUID_TINT, 30)
                setInt(activity, KEY_LIQUID_CORNER, 14)
                setBool(activity, KEY_LIQUID_LENS, true)
                setBool(activity, KEY_LIQUID_JELLY, true)
                Toast.makeText(activity, "Liquid Glass reset to defaults", Toast.LENGTH_SHORT).show()
            },
            onClose = onChanged,
        ) { ui ->
            ui.addToggle("Enable Liquid Glass Keys", "Turns off Frosted Glass automatically",
                GboardPrefs.isEnabled(activity, "liquid_glass_keys", false)) { on ->
                GboardPrefs.setEnabled(activity, "liquid_glass_keys", on)
                if (on) GboardPrefs.setEnabled(activity, "frosted_glass", false)
            }
            ui.addSlider("Frost Haze", 0, 100, getInt(activity, KEY_LIQUID_FROST, 45), "%") {
                setInt(activity, KEY_LIQUID_FROST, it)
            }
            ui.addSlider("Backdrop Opacity", 0, 100, getInt(activity, KEY_LIQUID_BACKDROP, 85), "%") {
                setInt(activity, KEY_LIQUID_BACKDROP, it)
            }
            ui.addSlider("Edge Rim Intensity", 20, 100, getInt(activity, KEY_LIQUID_EDGE, 80), "%") {
                setInt(activity, KEY_LIQUID_EDGE, it)
            }
            ui.addSlider("Glass Tint Intensity", 0, 100, getInt(activity, KEY_LIQUID_TINT, 30), "%") {
                setInt(activity, KEY_LIQUID_TINT, it)
            }
            ui.addSlider("Corner Radius", 4, 32, getInt(activity, KEY_LIQUID_CORNER, 14), " dp") {
                setInt(activity, KEY_LIQUID_CORNER, it)
            }
            ui.addToggle("Specular Lens Highlight", "Add subtle top-edge glass sheen on keycaps",
                getBool(activity, KEY_LIQUID_LENS, true)) {
                setBool(activity, KEY_LIQUID_LENS, it)
            }
            ui.addToggle("Jelly Press Squish", "Subtle spring bounce when a key is pressed",
                getBool(activity, KEY_LIQUID_JELLY, true)) {
                setBool(activity, KEY_LIQUID_JELLY, it)
            }
        }
    }

    // =========================================================================
    // 3. Key Press Visual Effects Studio (with live preview pad)
    // =========================================================================
    fun showKeyEffectsStudio(activity: Activity, onChanged: () -> Unit = {}) {
        buildStudioDialog(
            activity = activity,
            title = "Key Press Effects Studio",
            subtitle = "Tap the preview pad below to test style & colors live",
            onReset = {
                setInt(activity, KEY_EFFECT_STYLE, 2)
                setInt(activity, KEY_EFFECT_PALETTE, 0)
                setInt(activity, KEY_EFFECT_INTENSITY, 80)
                setBool(activity, KEY_EFFECT_MOTION, true)
                Toast.makeText(activity, "Key effects reset to defaults", Toast.LENGTH_SHORT).show()
            },
            onClose = onChanged,
        ) { ui ->
            ui.addToggle("Enable Key Press Effects", "Show animated glow & ripple particles on tap",
                GboardPrefs.isEnabled(activity, "key_press_visual_effects", false)) {
                GboardPrefs.setEnabled(activity, "key_press_visual_effects", it)
            }

            // Live interactive preview pad
            val preview = StudioPreviewPad(activity)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ui.dp(104),
            ).apply { bottomMargin = ui.dp(10) }
            ui.container.addView(preview, lp)

            ui.addChips("Effect Style", EFFECT_STYLES, getInt(activity, KEY_EFFECT_STYLE, 2)) { idx ->
                setInt(activity, KEY_EFFECT_STYLE, idx)
                preview.invalidate()
            }
            ui.addPaletteRow("Color Palette", getInt(activity, KEY_EFFECT_PALETTE, 0)) { idx ->
                setInt(activity, KEY_EFFECT_PALETTE, idx)
                preview.invalidate()
            }
            ui.addSlider("Intensity", 20, 100, getInt(activity, KEY_EFFECT_INTENSITY, 80), "%") {
                setInt(activity, KEY_EFFECT_INTENSITY, it)
            }
            ui.addToggle("Key Press Motion", "Subtle bounce scale feedback on touch",
                getBool(activity, KEY_EFFECT_MOTION, true)) {
                setBool(activity, KEY_EFFECT_MOTION, it)
            }
        }
    }

    // =========================================================================
    // 4. Custom Key Press Sounds Studio
    // =========================================================================
    fun showCustomSoundsStudio(activity: Activity, onChanged: () -> Unit = {}) {
        buildStudioDialog(
            activity = activity,
            title = "Custom Key Press Sounds",
            subtitle = "Choose a tactile sound profile & preview instantly",
            onReset = {
                setInt(activity, KEY_SOUND_PACK, 0)
                setInt(activity, KEY_SOUND_VOLUME, 45)
                Toast.makeText(activity, "Sound settings reset", Toast.LENGTH_SHORT).show()
            },
            onClose = onChanged,
        ) { ui ->
            ui.addToggle("Enable Custom Sounds", "Play synthesized tactile ticks on keypress",
                GboardPrefs.isEnabled(activity, "custom_keypress_sounds", false)) {
                GboardPrefs.setEnabled(activity, "custom_keypress_sounds", it)
            }
            ui.addChips("Sound Pack", SOUND_PACKS, getInt(activity, KEY_SOUND_PACK, 0)) { idx ->
                setInt(activity, KEY_SOUND_PACK, idx)
                GboardSounds.preview(activity, idx)
            }
            ui.addSlider("Volume", 10, 100, getInt(activity, KEY_SOUND_VOLUME, 45), "%") {
                setInt(activity, KEY_SOUND_VOLUME, it)
            }
            ui.addButton("Play Sound Preview") {
                GboardSounds.preview(activity, getInt(activity, KEY_SOUND_PACK, 0))
            }
        }
    }

    // =========================================================================
    // 5. Smooth Suggestion Animations Studio
    // =========================================================================
    fun showSuggestionAnimationsStudio(activity: Activity, onChanged: () -> Unit = {}) {
        buildStudioDialog(
            activity = activity,
            title = "Suggestion Animations",
            subtitle = "Customize how candidate chips animate onto the strip",
            onReset = {
                setInt(activity, KEY_SUGG_STYLE, 0)
                setInt(activity, KEY_SUGG_DURATION, 140)
            },
            onClose = onChanged,
        ) { ui ->
            ui.addToggle("Enable Smooth Animations", "Animate candidate chips as they appear",
                GboardPrefs.isEnabled(activity, "smooth_suggestion_animations", true)) {
                GboardPrefs.setEnabled(activity, "smooth_suggestion_animations", it)
            }
            ui.addChips("Animation Style", SUGG_STYLES, getInt(activity, KEY_SUGG_STYLE, 0)) { idx ->
                setInt(activity, KEY_SUGG_STYLE, idx)
            }
            ui.addSlider("Duration", 60, 320, getInt(activity, KEY_SUGG_DURATION, 140), " ms") {
                setInt(activity, KEY_SUGG_DURATION, it)
            }
        }
    }

    // =========================================================================
    // 6. Floating Web Search Studio
    // =========================================================================
    fun showFloatingWebSearchStudio(activity: Activity, onChanged: () -> Unit = {}) {
        val engines = arrayOf("Google", "DuckDuckGo", "Bing", "Custom")
        val engineKeys = arrayOf("google", "duckduckgo", "bing", "custom")
        val currentEngine = getStr(activity, KEY_WEB_ENGINE, "google")
        val currentIdx = engineKeys.indexOf(currentEngine).coerceAtLeast(0)

        buildStudioDialog(
            activity = activity,
            title = "Floating Web Search",
            subtitle = "Quick floating browser accessible directly from the keyboard",
            onReset = {
                setStr(activity, KEY_WEB_ENGINE, "google")
                setStr(activity, KEY_WEB_CUSTOM_URL, "https://www.google.com/")
                setInt(activity, KEY_WEB_HEIGHT_PCT, 72)
                setBool(activity, KEY_WEB_TOOLBAR_BTN, true)
            },
            onClose = onChanged,
        ) { ui ->
            ui.addToggle("Show Quick Button on Keyboard", "Adds a floating search icon on the keyboard header",
                getBool(activity, KEY_WEB_TOOLBAR_BTN, true)) {
                setBool(activity, KEY_WEB_TOOLBAR_BTN, it)
                GboardPrefs.setEnabled(activity, "floating_web_search", it)
            }
            ui.addChips("Search Engine", engines, currentIdx) { idx ->
                setStr(activity, KEY_WEB_ENGINE, engineKeys[idx])
            }
            ui.addTextInput("Custom Start URL", "https://www.google.com/",
                getStr(activity, KEY_WEB_CUSTOM_URL, "https://www.google.com/")) { url ->
                setStr(activity, KEY_WEB_CUSTOM_URL, url.trim())
            }
            ui.addSlider("Popup Height", 50, 90, getInt(activity, KEY_WEB_HEIGHT_PCT, 72), "%") {
                setInt(activity, KEY_WEB_HEIGHT_PCT, it)
            }
            ui.addButton("Open Floating Search Now") {
                GboardUtilities.showFloatingWebSearch(activity)
            }
        }
    }

    // =========================================================================
    // Reusable themed Studio Dialog Builder
    // =========================================================================
    private class StudioUi(
        val activity: Activity,
        val container: LinearLayout,
        val isDark: Boolean,
    ) {
        val density = activity.resources.displayMetrics.density
        val cardBg = if (isDark) Color.parseColor("#23262E") else Color.parseColor("#F2F4F7")
        val chipIdle = if (isDark) Color.parseColor("#2E323D") else Color.parseColor("#E3E7EE")
        val titleColor = if (isDark) Color.WHITE else Color.parseColor("#111318")
        val subColor = if (isDark) Color.parseColor("#9DA4B0") else Color.parseColor("#5F6673")
        val accent = Color.parseColor("#4C8DFF")

        fun dp(v: Int) = (v * density).toInt()

        fun addToggle(title: String, summary: String, initial: Boolean, onChange: (Boolean) -> Unit) {
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(10), dp(10), dp(10))
                background = GradientDrawable().apply {
                    setColor(cardBg)
                    cornerRadius = dp(14).toFloat()
                }
            }
            val texts = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            texts.addView(TextView(activity).apply {
                text = title
                setTextColor(titleColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.DEFAULT_BOLD
            })
            texts.addView(TextView(activity).apply {
                text = summary
                setTextColor(subColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            })
            val sw = Switch(activity).apply {
                isChecked = initial
                setOnCheckedChangeListener { _, checked -> onChange(checked) }
            }
            row.addView(texts)
            row.addView(sw)
            row.setOnClickListener { sw.isChecked = !sw.isChecked }
            container.addView(row, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) })
        }

        fun addSlider(label: String, min: Int, max: Int, initial: Int, unit: String, onChange: (Int) -> Unit) {
            val card = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = GradientDrawable().apply {
                    setColor(cardBg)
                    cornerRadius = dp(14).toFloat()
                }
            }
            val top = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val lbl = TextView(activity).apply {
                text = label
                setTextColor(titleColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val valView = TextView(activity).apply {
                text = "$initial$unit"
                setTextColor(accent)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
            }
            top.addView(lbl)
            top.addView(valView)

            val seek = SeekBar(activity).apply {
                this.max = (max - min).coerceAtLeast(1)
                progress = (initial - min).coerceIn(0, this.max)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                        val v = min + p
                        valView.text = "$v$unit"
                        if (fromUser) onChange(v)
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {}
                })
            }
            card.addView(top)
            card.addView(seek, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) })
            container.addView(card, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) })
        }

        fun addChips(label: String, options: Array<String>, selectedIdx: Int, onSelect: (Int) -> Unit) {
            val card = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = GradientDrawable().apply {
                    setColor(cardBg)
                    cornerRadius = dp(14).toFloat()
                }
            }
            card.addView(TextView(activity).apply {
                text = label
                setTextColor(titleColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, 0, 0, dp(8))
            })
            val rowsWrap = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
            var currentSel = selectedIdx.coerceIn(0, options.lastIndex)
            val chips = ArrayList<TextView>()

            fun restyle() {
                chips.forEachIndexed { idx, tv ->
                    val active = idx == currentSel
                    tv.background = GradientDrawable().apply {
                        setColor(if (active) accent else chipIdle)
                        cornerRadius = dp(16).toFloat()
                    }
                    tv.setTextColor(if (active) Color.WHITE else titleColor)
                }
            }

            // Arrange chips in tidy 2-column rows so nothing clips or overflows
            var i = 0
            while (i < options.size) {
                val line = LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                }
                for (col in 0 until 2) {
                    val idx = i + col
                    if (idx >= options.size) break
                    val chip = TextView(activity).apply {
                        text = options[idx]
                        gravity = Gravity.CENTER
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding(dp(10), dp(8), dp(10), dp(8))
                        setOnClickListener {
                            currentSel = idx
                            restyle()
                            onSelect(idx)
                        }
                    }
                    chips.add(chip)
                    line.addView(chip, LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
                    ).apply {
                        if (col == 0) marginEnd = dp(6)
                    })
                }
                rowsWrap.addView(line, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(6) })
                i += 2
            }
            restyle()
            card.addView(rowsWrap)
            container.addView(card, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) })
        }

        fun addPaletteRow(label: String, selectedIdx: Int, onSelect: (Int) -> Unit) {
            val card = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = GradientDrawable().apply {
                    setColor(cardBg)
                    cornerRadius = dp(14).toFloat()
                }
            }
            card.addView(TextView(activity).apply {
                text = label
                setTextColor(titleColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, 0, 0, dp(8))
            })
            var currentSel = selectedIdx.coerceIn(0, PALETTES.lastIndex)
            val rows = ArrayList<LinearLayout>()

            fun restyle() {
                rows.forEachIndexed { idx, row ->
                    val active = idx == currentSel
                    row.background = GradientDrawable().apply {
                        setColor(if (active) Color.argb(48, 76, 141, 255) else chipIdle)
                        cornerRadius = dp(12).toFloat()
                        if (active) setStroke(dp(2), accent)
                    }
                }
            }

            PALETTES.forEachIndexed { idx, colors ->
                val row = LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    setOnClickListener {
                        currentSel = idx
                        restyle()
                        onSelect(idx)
                    }
                }
                row.addView(TextView(activity).apply {
                    text = PALETTE_NAMES[idx]
                    setTextColor(titleColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                })
                colors.forEach { c ->
                    row.addView(View(activity).apply {
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(c)
                        }
                    }, LinearLayout.LayoutParams(dp(16), dp(16)).apply { marginStart = dp(4) })
                }
                rows.add(row)
                card.addView(row, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(5) })
            }
            restyle()
            container.addView(card, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) })
        }

        fun addTextInput(label: String, hint: String, initial: String, onSave: (String) -> Unit) {
            val card = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = GradientDrawable().apply {
                    setColor(cardBg)
                    cornerRadius = dp(14).toFloat()
                }
            }
            card.addView(TextView(activity).apply {
                text = label
                setTextColor(titleColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, 0, 0, dp(6))
            })
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val edit = EditText(activity).apply {
                this.hint = hint
                setText(initial)
                setTextColor(titleColor)
                setHintTextColor(subColor)
                setSingleLine(true)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                background = GradientDrawable().apply {
                    setColor(chipIdle)
                    cornerRadius = dp(10).toFloat()
                }
                setPadding(dp(10), dp(8), dp(10), dp(8))
            }
            val saveBtn = TextView(activity).apply {
                text = "Save"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = GradientDrawable().apply {
                    setColor(accent)
                    cornerRadius = dp(10).toFloat()
                }
                setOnClickListener {
                    onSave(edit.text?.toString().orEmpty())
                    Toast.makeText(activity, "Saved", Toast.LENGTH_SHORT).show()
                }
            }
            row.addView(edit, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(6)
            })
            row.addView(saveBtn)
            card.addView(row)
            container.addView(card, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) })
        }

        fun addButton(label: String, onClick: () -> Unit) {
            val btn = TextView(activity).apply {
                text = label
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply {
                    setColor(accent)
                    cornerRadius = dp(14).toFloat()
                }
                setOnClickListener { onClick() }
            }
            container.addView(btn, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) })
        }
    }

    private fun buildStudioDialog(
        activity: Activity,
        title: String,
        subtitle: String,
        onReset: (() -> Unit)? = null,
        onClose: () -> Unit = {},
        builder: (StudioUi) -> Unit,
    ) {
        val isDark = (activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val bg = if (isDark) Color.parseColor("#181A1F") else Color.parseColor("#FFFFFF")
        val titleColor = if (isDark) Color.WHITE else Color.parseColor("#111318")
        val subColor = if (isDark) Color.parseColor("#9DA4B0") else Color.parseColor("#5F6673")
        val accent = Color.parseColor("#4C8DFF")
        val density = activity.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(12))
            background = GradientDrawable().apply {
                setColor(bg)
                cornerRadius = dp(24).toFloat()
            }
        }
        root.addView(TextView(activity).apply {
            text = title
            setTextColor(titleColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(activity).apply {
            text = subtitle
            setTextColor(subColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(0, dp(2), 0, dp(12))
        })

        val container = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val ui = StudioUi(activity, container, isDark)
        builder(ui)

        val scroll = ScrollView(activity).apply {
            addView(container)
            isFillViewport = true
        }
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val dialog = AlertDialog.Builder(activity).setView(root).create()
        val btnBar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, dp(10), 0, 0)
        }
        if (onReset != null) {
            btnBar.addView(TextView(activity).apply {
                text = "Reset"
                setTextColor(subColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(14), dp(10), dp(14), dp(10))
                setOnClickListener {
                    onReset()
                    dialog.dismiss()
                    onClose()
                }
            })
        }
        btnBar.addView(TextView(activity).apply {
            text = "Done"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(20), dp(10), dp(20), dp(10))
            background = GradientDrawable().apply {
                setColor(accent)
                cornerRadius = dp(18).toFloat()
            }
            setOnClickListener {
                dialog.dismiss()
                onClose()
            }
        })
        root.addView(btnBar)
        dialog.setOnDismissListener { onClose() }
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setGravity(Gravity.CENTER)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        }
        val dm = activity.resources.displayMetrics
        dialog.show()
        dialog.window?.setLayout((dm.widthPixels * 0.92f).toInt(), (dm.heightPixels * 0.72f).toInt())
    }

    /** Interactive preview pad inside Key Press Effects Studio. */
    private class StudioPreviewPad(context: Context) : View(context) {
        private data class Burst(val x: Float, val y: Float, val startMs: Long, val color: Int)
        private val bursts = CopyOnWriteArrayList<Burst>()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B0B8C8")
            textSize = 36f
            textAlign = Paint.Align.CENTER
        }
        private var colorIdx = 0

        init {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#111318"))
                cornerRadius = 28f
                setStroke(2, Color.parseColor("#303642"))
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                val palette = PALETTES[getInt(context, KEY_EFFECT_PALETTE, 0).coerceIn(0, PALETTES.lastIndex)]
                val c = palette[colorIdx++ % palette.size]
                bursts.add(Burst(event.x, event.y, System.currentTimeMillis(), c))
                postInvalidateOnAnimation()
                return true
            }
            return super.onTouchEvent(event)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val now = System.currentTimeMillis()
            val style = getInt(context, KEY_EFFECT_STYLE, 2)
            val intensity = getInt(context, KEY_EFFECT_INTENSITY, 80) / 100f
            val alive = ArrayList<Burst>()
            for (b in bursts) {
                val elapsed = now - b.startMs
                if (elapsed >= 340L) continue
                alive.add(b)
                val t = elapsed / 340f
                val alpha = ((1f - t) * 180f * intensity).toInt().coerceIn(0, 255)
                paint.style = if (style == 5) Paint.Style.STROKE else Paint.Style.FILL
                paint.strokeWidth = 6f
                paint.color = Color.argb(alpha, Color.red(b.color), Color.green(b.color), Color.blue(b.color))
                val r = when (style) {
                    1 -> 12f + 56f * t
                    2 -> 24f + 110f * t
                    3 -> 28f + 95f * t
                    4 -> 18f + 130f * t
                    else -> 16f + 85f * t
                }
                canvas.drawCircle(b.x, b.y, r, paint)
            }
            bursts.retainAll(alive.toSet())
            canvas.drawText("Tap here to preview effect", width / 2f, height / 2f + 12f, textPaint)
            if (alive.isNotEmpty()) postInvalidateOnAnimation()
        }
    }
}
