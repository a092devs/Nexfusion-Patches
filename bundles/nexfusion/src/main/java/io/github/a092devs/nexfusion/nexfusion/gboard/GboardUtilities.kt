// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Environment
import android.os.IBinder
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder

/**
 * Utility features for Gboard NexFusion:
 * - Floating Web Search (in-app WebView dialog attachable to Activity OR keyboard IME window)
 * - Backup & Restore (JSON export/import to Download/NexFusion and clipboard)
 * - Custom Theme color presets
 */
object GboardUtilities {
    private const val THEME_PREF_KEY = "custom_theme_bg_hex"
    private const val BACKUP_DIR = "NexFusion/Gboard"
    private const val BACKUP_FILE = "gboard_backup.json"

    fun getCustomThemeBgColor(context: Context): Int {
        val hex = context.getSharedPreferences("nexfusion_gboard_prefs", Context.MODE_PRIVATE)
            .getString(THEME_PREF_KEY, null) ?: return 0
        return runCatching { Color.parseColor(hex) }.getOrDefault(0)
    }

    fun setCustomThemeBgHex(context: Context, hex: String) {
        context.getSharedPreferences("nexfusion_gboard_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString(THEME_PREF_KEY, hex)
            .apply()
    }

    private fun resolveStartUrl(context: Context, query: String): String {
        val engine = GboardStudios.getStr(context, GboardStudios.KEY_WEB_ENGINE, "google")
        if (query.isNotBlank()) {
            val enc = URLEncoder.encode(query, "UTF-8")
            return when (engine) {
                "duckduckgo" -> "https://duckduckgo.com/?q=$enc"
                "bing" -> "https://www.bing.com/search?q=$enc"
                else -> "https://www.google.com/search?q=$enc"
            }
        }
        return when (engine) {
            "duckduckgo" -> "https://duckduckgo.com/"
            "bing" -> "https://www.bing.com/"
            "custom" -> GboardStudios.getStr(context, GboardStudios.KEY_WEB_CUSTOM_URL, "https://www.google.com/")
                .ifBlank { "https://www.google.com/" }
            else -> "https://www.google.com/"
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun showFloatingWebSearch(context: Context, initialQuery: String = "", windowToken: IBinder? = null) {
        runCatching {
            val dm = context.resources.displayMetrics
            val density = dm.density
            fun dp(v: Int) = (v * density).toInt()
            val heightPct = GboardStudios.getInt(context, GboardStudios.KEY_WEB_HEIGHT_PCT, 72)
                .coerceIn(50, 90) / 100f

            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(12), dp(12), dp(12))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#181A1F"))
                    cornerRadius = dp(20).toFloat()
                    setStroke(dp(1), Color.parseColor("#323742"))
                }
            }
            val bar = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val urlInput = EditText(context).apply {
                hint = "Search the web..."
                setHintTextColor(Color.parseColor("#9DA4B0"))
                setTextColor(Color.WHITE)
                setText(initialQuery)
                setSingleLine(true)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#23262E"))
                    cornerRadius = dp(10).toFloat()
                }
            }
            val webView = WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient = WebViewClient()
                loadUrl(resolveStartUrl(context, initialQuery))
            }
            val goBtn = TextView(context).apply {
                text = "Go"
                setTextColor(Color.WHITE)
                setPadding(dp(14), dp(8), dp(14), dp(8))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#4C8DFF"))
                    cornerRadius = dp(10).toFloat()
                }
                setOnClickListener {
                    val q = urlInput.text?.toString()?.trim().orEmpty()
                    if (q.startsWith("http://") || q.startsWith("https://")) {
                        webView.loadUrl(q)
                    } else if (q.isNotEmpty()) {
                        webView.loadUrl(resolveStartUrl(context, q))
                    }
                }
            }
            val dialog = android.app.Dialog(context, android.R.style.Theme_DeviceDefault_NoActionBar)
            dialog.setContentView(root)
            val openExtBtn = TextView(context).apply {
                text = "↗"
                setTextColor(Color.parseColor("#C2C8D4"))
                setPadding(dp(8), dp(6), dp(4), dp(6))
                setOnClickListener {
                    runCatching {
                        val url = webView.url ?: resolveStartUrl(context, initialQuery)
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
            val closeBtn = TextView(context).apply {
                text = "✕"
                setTextColor(Color.parseColor("#C2C8D4"))
                setPadding(dp(8), dp(6), dp(6), dp(6))
                setOnClickListener { dialog.dismiss() }
            }
            bar.addView(urlInput, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(8)
            })
            bar.addView(goBtn)
            bar.addView(openExtBtn)
            bar.addView(closeBtn)
            root.addView(bar, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) })
            root.addView(webView, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (dm.heightPixels * (heightPct - 0.14f).coerceAtLeast(0.35f)).toInt(),
            ))

            dialog.window?.apply {
                setBackgroundDrawableResource(android.R.color.transparent)
                setGravity(Gravity.CENTER)
                if (context !is Activity && windowToken != null) {
                    val lp = attributes
                    lp.type = WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG
                    lp.token = windowToken
                    attributes = lp
                }
            }
            dialog.show()
            dialog.window?.setLayout(
                (dm.widthPixels * 0.94f).toInt(),
                (dm.heightPixels * heightPct).toInt(),
            )
        }.onFailure {
            Toast.makeText(context, "Unable to open in-app web search: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun exportBackup(context: Context) {
        runCatching {
            val prefsJson = JSONObject()
            for (spec in GboardPrefs.TOGGLES) {
                prefsJson.put(spec.key, GboardPrefs.isEnabled(context, spec.key, spec.default))
            }
            val shortcutsJson = JSONObject()
            GboardTextShortcuts.loadAll(context).forEach { (k, v) -> shortcutsJson.put(k, v) }
            val root = JSONObject().apply {
                put("version", 1)
                put("prefs", prefsJson)
                put("shortcuts", shortcutsJson)
                put("themeHex", context.getSharedPreferences("nexfusion_gboard_prefs", Context.MODE_PRIVATE)
                    .getString(THEME_PREF_KEY, ""))
            }
            val payload = root.toString(2)

            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("NexFusion Gboard Backup", payload))

            runCatching {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    BACKUP_DIR
                ).apply { mkdirs() }
                File(dir, BACKUP_FILE).writeText(payload)
            }
            Toast.makeText(context, "Backup copied & saved to Download/$BACKUP_DIR/$BACKUP_FILE", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(context, "Backup failed: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun importBackup(context: Context) {
        runCatching {
            val file = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "$BACKUP_DIR/$BACKUP_FILE"
            )
            val raw = if (file.exists()) {
                file.readText()
            } else {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
            }
            if (raw.isBlank()) {
                Toast.makeText(context, "No backup file or clipboard JSON found", Toast.LENGTH_SHORT).show()
                return
            }
            val root = JSONObject(raw)
            root.optJSONObject("prefs")?.let { p ->
                val it = p.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    GboardPrefs.setEnabled(context, k, p.optBoolean(k))
                }
            }
            root.optJSONObject("shortcuts")?.let { s ->
                val map = LinkedHashMap<String, String>()
                val it = s.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    map[k] = s.optString(k)
                }
                GboardTextShortcuts.save(context, map)
            }
            val hex = root.optString("themeHex", "")
            if (hex.isNotBlank()) setCustomThemeBgHex(context, hex)
            Toast.makeText(context, "Backup restored — restart Gboard to apply", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(context, "Restore failed: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun showThemePicker(activity: Activity) {
        val presets = arrayOf(
            "Import Rboard / Gboard Theme (.zip) — No Borders" to "__ZIP_NOBORDER__",
            "Import Rboard / Gboard Theme (.zip) — With Key Borders" to "__ZIP_BORDER__",
            "Reset to Stock Theme" to "__RESET__",
            "Import HEX / Theme JSON from Clipboard" to "__IMPORT__",
            "Pure Midnight (#000000)" to "#FF000000",
            "Deep Slate (#11141B)" to "#FF11141B",
            "Ocean Night (#0D1B2A)" to "#FF0D1B2A",
            "Obsidian Purple (#16101F)" to "#FF16101F",
            "Forest Dark (#0E1914)" to "#FF0E1914",
        )
        AlertDialog.Builder(activity)
            .setTitle("Custom Themes & Rboard ZIP")
            .setItems(presets.map { it.first }.toTypedArray()) { _, idx ->
                val action = presets[idx].second
                when (action) {
                    "__ZIP_NOBORDER__" -> GboardThemeZipImporter.showZipPicker(activity, keyBorder = false)
                    "__ZIP_BORDER__" -> GboardThemeZipImporter.showZipPicker(activity, keyBorder = true)
                    "__RESET__" -> {
                        val cleared = GboardThemeZipImporter.deactivateCustomTheme(activity)
                        setCustomThemeBgHex(activity, "")
                        GboardPrefs.setEnabled(activity, "custom_theme_import", false)
                        Toast.makeText(
                            activity,
                            if (cleared) "Restored stock theme — restart Gboard" else "Cleared custom theme tint",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                    "__IMPORT__" -> importThemeFromClipboard(activity)
                    else -> {
                        setCustomThemeBgHex(activity, action)
                        GboardPrefs.setEnabled(activity, "custom_theme_import", action.isNotEmpty())
                        Toast.makeText(activity, "Applied: ${presets[idx].first}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun importThemeFromClipboard(activity: Activity) {
        runCatching {
            val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val raw = cm.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
            val hex = if (raw.startsWith("{")) {
                JSONObject(raw).optString("themeHex", JSONObject(raw).optString("bg", ""))
            } else {
                raw
            }
            if (hex.isBlank()) {
                Toast.makeText(activity, "Copy a #RRGGBB hex color or theme JSON first", Toast.LENGTH_SHORT).show()
                return
            }
            Color.parseColor(hex) // validate
            setCustomThemeBgHex(activity, hex)
            GboardPrefs.setEnabled(activity, "custom_theme_import", true)
            Toast.makeText(activity, "Imported theme color: $hex", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(activity, "Invalid theme hex/JSON in clipboard", Toast.LENGTH_SHORT).show()
        }
    }
}
