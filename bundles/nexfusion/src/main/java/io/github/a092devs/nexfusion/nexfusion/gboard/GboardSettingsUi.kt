// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import kotlin.system.exitProcess

/**
 * Injects a single "NexFusion" row into Gboard's Settings menu (`PreferenceHeaderFragment`)
 * and displays a clean Material 3 settings dialog for Gboard tweaks.
 */
object GboardSettingsUi {
    private const val TAG = "NexFusion"
    private const val ENTRY_KEY = "nexfusion_gboard_settings"
    private const val ENTRY_TITLE = "NexFusion"
    private const val PREFERENCE_SCREEN_CLASS = "androidx.preference.PreferenceScreen"

    @Volatile
    private var installed = false

    fun install(classLoader: ClassLoader) {
        if (installed) return
        installed = true

        val anchor = runCatching {
            classLoader.loadClass("com.google.android.libraries.inputmethod.preferencewidgets.PreferenceHeaderFragment")
        }.getOrNull() ?: runCatching {
            classLoader.loadClass("com.google.android.libraries.inputmethod.preferencewidgets.CommonPreferenceFragment")
        }.getOrNull()

        if (anchor == null) {
            Log.w(TAG, "GboardSettingsUi: PreferenceHeaderFragment not found")
            return
        }

        val hierarchy = generateSequence(anchor) { it.superclass }
            .takeWhile { it != Any::class.java }
            .toList()

        val prefBaseIdx = hierarchy.indexOfFirst { cls ->
            cls.declaredMethods.any { m ->
                m.parameterCount == 0 && m.returnType.name == PREFERENCE_SCREEN_CLASS
            }
        }
        val hookClasses = if (prefBaseIdx >= 0) hierarchy.take(prefBaseIdx + 1) else hierarchy.take(4)

        val injectHook = object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val fragment = param.thisObject ?: return
                if (!fragment.javaClass.name.contains("PreferenceHeaderFragment")) return
                val ctx = resolveContext(fragment)
                    ?: param.args.firstOrNull { it is Context } as? Context
                    ?: (param.args.firstOrNull { it is View } as? View)?.context
                    ?: return
                val explicitGroup = param.args.firstOrNull { it != null && it.javaClass.name == PREFERENCE_SCREEN_CLASS }
                runCatching { injectEntry(fragment, ctx, classLoader, explicitGroup) }
            }
        }

        val clickHook = object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                val pref = param.args.getOrNull(0) ?: return
                val key = readPrefString(pref, "getKey", "r")
                val title = readPrefString(pref, "getTitle", "q")
                if (key != ENTRY_KEY && !title.equals(ENTRY_TITLE, ignoreCase = true)) return
                val activity = resolveActivity(resolveContext(param.thisObject) ?: resolveContext(pref)) ?: return
                activity.runOnUiThread { showDialog(activity) }
                if ((param.method as? Method)?.returnType == Boolean::class.javaPrimitiveType) {
                    param.result = true
                }
            }
        }

        for (cls in hookClasses) {
            for (m in cls.declaredMethods) {
                if (Modifier.isAbstract(m.modifiers)) continue
                if (m.returnType == Void.TYPE && (m.parameterCount == 0 || m.parameterTypes.any {
                        it.name == "android.os.Bundle" || it.name == PREFERENCE_SCREEN_CLASS
                    })
                ) {
                    runCatching { XposedBridge.hookMethod(m, injectHook) }
                } else if (m.returnType == Boolean::class.javaPrimitiveType &&
                    m.parameterCount == 1 &&
                    m.parameterTypes[0].name.contains("Preference")
                ) {
                    runCatching { XposedBridge.hookMethod(m, clickHook) }
                }
            }
        }
        Log.i(TAG, "GboardSettingsUi: installed NexFusion settings entry hook")
    }

    private fun injectEntry(fragment: Any, context: Context, classLoader: ClassLoader, explicitGroup: Any?) {
        val screen = explicitGroup ?: run {
            var c: Class<*>? = fragment.javaClass
            var found: Any? = null
            while (c != null && c != Any::class.java && found == null) {
                val m = c.declaredMethods.firstOrNull {
                    it.parameterCount == 0 && it.returnType.name == PREFERENCE_SCREEN_CLASS
                }
                if (m != null) {
                    m.isAccessible = true
                    found = runCatching { m.invoke(fragment) }.getOrNull()
                }
                c = c.superclass
            }
            found
        } ?: return

        // Avoid duplicate injection
        val countMethod = screen.javaClass.methods.firstOrNull {
            it.parameterCount == 0 && it.returnType == Int::class.javaPrimitiveType &&
                (it.name == "getPreferenceCount" || it.name == "k")
        }
        val getAtMethod = screen.javaClass.methods.firstOrNull {
            it.parameterCount == 1 && it.parameterTypes[0] == Int::class.javaPrimitiveType &&
                it.returnType.name.contains("Preference")
        }
        if (countMethod != null && getAtMethod != null) {
            val n = (runCatching { countMethod.invoke(screen) as? Int }.getOrNull() ?: 0)
            for (i in 0 until n) {
                val existing = runCatching { getAtMethod.invoke(screen, i) }.getOrNull() ?: continue
                if (readPrefString(existing, "getKey", "r") == ENTRY_KEY) return
            }
        }

        val prefClass = classLoader.loadClass("androidx.preference.Preference")
        val ctor = prefClass.getConstructor(Context::class.java)
        val pref = ctor.newInstance(context)

        invokePrefSetter(pref, listOf("setKey", "P"), String::class.java, ENTRY_KEY, "r")
        invokePrefSetter(pref, listOf("setTitle", "V"), CharSequence::class.java, ENTRY_TITLE, "q")
        invokePrefSetter(pref, listOf("setSummary", "U"), CharSequence::class.java, "AI, Translate, Clipboard & Tweaks", "s")
        invokePrefSetter(pref, listOf("setOrder", "Q"), Int::class.javaPrimitiveType!!, -100, "p")

        val addMethod = screen.javaClass.methods.firstOrNull {
            it.parameterCount == 1 &&
                it.parameterTypes[0].isAssignableFrom(prefClass) &&
                (it.name == "addPreference" || it.name == "an")
        } ?: screen.javaClass.methods.firstOrNull {
            it.parameterCount == 1 &&
                it.parameterTypes[0].name == "androidx.preference.Preference" &&
                it.returnType == Boolean::class.javaPrimitiveType
        } ?: return
        addMethod.isAccessible = true
        addMethod.invoke(screen, pref)
    }

    private fun invokePrefSetter(pref: Any, names: List<String>, paramType: Class<*>, value: Any, fallbackField: String) {
        for (name in names) {
            val m = runCatching { pref.javaClass.getMethod(name, paramType) }.getOrNull()
            if (m != null) {
                runCatching { m.invoke(pref, value); return }
            }
        }
        runCatching {
            val f = pref.javaClass.getDeclaredField(fallbackField).apply { isAccessible = true }
            f.set(pref, value)
        }
    }

    private fun readPrefString(pref: Any, getterName: String, fallbackField: String): String {
        runCatching {
            val m = pref.javaClass.getMethod(getterName)
            return m.invoke(pref)?.toString().orEmpty()
        }
        return runCatching {
            var c: Class<*>? = pref.javaClass
            while (c != null && c != Any::class.java) {
                val f = runCatching { c.getDeclaredField(fallbackField) }.getOrNull()
                if (f != null) {
                    f.isAccessible = true
                    return f.get(pref)?.toString().orEmpty()
                }
                c = c.superclass
            }
            ""
        }.getOrDefault("")
    }

    private fun resolveContext(obj: Any?): Context? {
        if (obj == null) return null
        if (obj is Context) return obj
        runCatching {
            val m = obj.javaClass.methods.firstOrNull {
                it.parameterCount == 0 && (it.name == "getContext" || it.name == "getActivity")
            }
            val res = m?.invoke(obj)
            if (res is Context) return res
        }
        return null
    }

    private fun resolveActivity(context: Context?): Activity? {
        var c = context
        while (c is ContextWrapper) {
            if (c is Activity) return c
            val base = c.baseContext
            if (base === c) break
            c = base
        }
        return null
    }

    fun showDialog(activity: Activity) {
        val isDark = (activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val bg = if (isDark) Color.parseColor("#181A1F") else Color.parseColor("#FFFFFF")
        val cardBg = if (isDark) Color.parseColor("#23262E") else Color.parseColor("#F2F4F7")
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

        val header = TextView(activity).apply {
            text = "NexFusion"
            setTextColor(titleColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtitle = TextView(activity).apply {
            text = "Gboard Tweaks · Restart Gboard to apply flag changes"
            setTextColor(subColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(0, dp(2), 0, dp(12))
        }
        root.addView(header)
        root.addView(subtitle)

        val searchWrap = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(2), dp(6), dp(2))
            background = GradientDrawable().apply {
                setColor(cardBg)
                cornerRadius = dp(12).toFloat()
            }
        }
        val searchBox = EditText(activity).apply {
            hint = "Search toggles..."
            setHintTextColor(subColor)
            setTextColor(titleColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setSingleLine(true)
            background = null
            setPadding(dp(4), dp(8), dp(4), dp(8))
        }
        val clearBtn = TextView(activity).apply {
            text = "✕"
            setTextColor(subColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener { searchBox.setText("") }
        }
        searchWrap.addView(searchBox, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        searchWrap.addView(clearBtn)
        root.addView(searchWrap, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) })

        val listContainer = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
        }

        fun renderList(filter: String) {
            listContainer.removeAllViews()
            val q = filter.trim().lowercase()
            var lastCat = ""
            var matches = 0
            val sortedToggles = GboardPrefs.TOGGLES.sortedWith(
                compareBy<GboardPrefs.ToggleSpec>({ it.category.lowercase() }, { it.title.lowercase() })
            )
            for (spec in sortedToggles) {
                if (q.isNotEmpty() &&
                    !spec.title.lowercase().contains(q) &&
                    !spec.summary.lowercase().contains(q) &&
                    !spec.category.lowercase().contains(q)
                ) continue
                matches++

                if (spec.category != lastCat) {
                    lastCat = spec.category
                    val catView = TextView(activity).apply {
                        text = lastCat
                        setTextColor(accent)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding(dp(4), dp(10), 0, dp(4))
                    }
                    listContainer.addView(catView)
                }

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
                    text = spec.title
                    setTextColor(titleColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    typeface = Typeface.DEFAULT_BOLD
                })
                texts.addView(TextView(activity).apply {
                    text = spec.summary
                    setTextColor(subColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                })
                val hasStudio = GboardStudios.hasStudio(spec.key)
                val toggle = Switch(activity).apply {
                    isChecked = GboardPrefs.isEnabled(activity, spec.key, spec.default)
                    setOnCheckedChangeListener { _, checked ->
                        GboardPrefs.setEnabled(activity, spec.key, checked)
                    }
                }
                row.addView(texts)
                if (hasStudio) {
                    val customizeBtn = TextView(activity).apply {
                        text = "Customize"
                        setTextColor(accent)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding(dp(10), dp(6), dp(10), dp(6))
                        background = GradientDrawable().apply {
                            setColor(Color.argb(32, 76, 141, 255))
                            cornerRadius = dp(12).toFloat()
                        }
                        setOnClickListener {
                            GboardStudios.openStudioFor(activity, spec.key) {
                                renderList(searchBox.text?.toString().orEmpty())
                            }
                        }
                    }
                    row.addView(customizeBtn, LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    ).apply { marginEnd = dp(6) })
                }
                row.addView(toggle)
                row.setOnClickListener {
                    if (hasStudio) {
                        GboardStudios.openStudioFor(activity, spec.key) {
                            renderList(searchBox.text?.toString().orEmpty())
                        }
                    } else {
                        toggle.isChecked = !toggle.isChecked
                    }
                }
                listContainer.addView(row, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(6) })
            }
            if (matches == 0) {
                listContainer.addView(TextView(activity).apply {
                    text = "No results found"
                    setTextColor(subColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    gravity = Gravity.CENTER
                    setPadding(dp(16), dp(48), dp(16), dp(48))
                })
            } else if (q.isEmpty()) {
                val utilHdr = TextView(activity).apply {
                    text = "UTILITIES & BACKUP"
                    setTextColor(accent)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding(dp(4), dp(12), 0, dp(4))
                }
                listContainer.addView(utilHdr)

                fun addActionRow(title: String, summary: String, onClick: () -> Unit) {
                    val r = LinearLayout(activity).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(12), dp(10), dp(12), dp(10))
                        background = GradientDrawable().apply {
                            setColor(cardBg)
                            cornerRadius = dp(14).toFloat()
                        }
                        setOnClickListener { onClick() }
                    }
                    r.addView(TextView(activity).apply {
                        text = title
                        setTextColor(titleColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                        typeface = Typeface.DEFAULT_BOLD
                    })
                    r.addView(TextView(activity).apply {
                        text = summary
                        setTextColor(subColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    })
                    listContainer.addView(r, LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(6) })
                }

                val statsWords = GboardTypingStats.getTotalWords(activity)
                val statsChars = GboardTypingStats.getTotalChars(activity)
                addActionRow(
                    "Typing Statistics",
                    "$statsWords words · $statsChars characters typed locally · Tap to view",
                ) {
                    val wordsNow = GboardTypingStats.getTotalWords(activity)
                    val charsNow = GboardTypingStats.getTotalChars(activity)
                    val dlgDark = (activity.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                        android.content.res.Configuration.UI_MODE_NIGHT_YES
                    val dlgBg = if (dlgDark) Color.parseColor("#181A1F") else Color.parseColor("#FFFFFF")
                    val root = LinearLayout(activity).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(20), dp(20), dp(20), dp(14))
                        background = GradientDrawable().apply {
                            setColor(dlgBg)
                            cornerRadius = dp(24).toFloat()
                        }
                    }
                    root.addView(TextView(activity).apply {
                        text = "Typing Statistics"
                        setTextColor(titleColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                        typeface = Typeface.DEFAULT_BOLD
                    })
                    root.addView(TextView(activity).apply {
                        text = "Stored privately on your device"
                        setTextColor(subColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                        setPadding(0, dp(2), 0, dp(14))
                    })

                    fun addStatCard(label: String, value: String) {
                        val card = LinearLayout(activity).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(dp(14), dp(12), dp(14), dp(12))
                            background = GradientDrawable().apply {
                                setColor(cardBg)
                                cornerRadius = dp(14).toFloat()
                            }
                        }
                        card.addView(TextView(activity).apply {
                            text = value
                            setTextColor(titleColor)
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
                            typeface = Typeface.DEFAULT_BOLD
                        })
                        card.addView(TextView(activity).apply {
                            text = label
                            setTextColor(subColor)
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                        })
                        root.addView(
                            card,
                            LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            ).apply { bottomMargin = dp(8) },
                        )
                    }

                    addStatCard("Words typed", wordsNow.toString())
                    addStatCard("Characters typed", charsNow.toString())

                    val dlg = android.app.Dialog(activity).apply {
                        requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
                        setContentView(root)
                    }
                    val btnRow = LinearLayout(activity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.END
                        setPadding(0, dp(8), 0, 0)
                    }
                    btnRow.addView(TextView(activity).apply {
                        text = "Reset"
                        setTextColor(subColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding(dp(16), dp(10), dp(16), dp(10))
                        setOnClickListener {
                            GboardTypingStats.reset(activity)
                            android.widget.Toast.makeText(activity, "Typing statistics reset", android.widget.Toast.LENGTH_SHORT).show()
                            dlg.dismiss()
                        }
                    })
                    btnRow.addView(TextView(activity).apply {
                        text = "Done"
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                        typeface = Typeface.DEFAULT_BOLD
                        setPadding(dp(22), dp(10), dp(22), dp(10))
                        background = GradientDrawable().apply {
                            setColor(Color.parseColor("#4C8DFF"))
                            cornerRadius = dp(18).toFloat()
                        }
                        setOnClickListener { dlg.dismiss() }
                    })
                    root.addView(btnRow)
                    val dm = activity.resources.displayMetrics
                    dlg.window?.apply {
                        setBackgroundDrawableResource(android.R.color.transparent)
                        setGravity(Gravity.CENTER)
                        setDimAmount(0.55f)
                        attributes = attributes.apply {
                            y = 0
                            gravity = Gravity.CENTER
                        }
                    }
                    dlg.show()
                    dlg.window?.setLayout((dm.widthPixels * 0.88f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
                }
                addActionRow(
                    "Import Rboard / Gboard Theme [Beta]",
                    "Supports .zip, .pack, .themepack, .rboard, .gbtheme · Browse or Download/",
                ) {
                    GboardThemeImporter.showThemePicker(activity, keyBorder = false)
                }
                addActionRow("Reset to Stock Theme", "Remove any imported theme or custom color tint") {
                    val cleared = GboardThemeImporter.deactivateCustomTheme(activity)
                    GboardUtilities.setCustomThemeBgHex(activity, "")
                    GboardPrefs.setEnabled(activity, "custom_theme_import", false)
                    android.widget.Toast.makeText(
                        activity,
                        if (cleared) "Restored stock theme — restart Gboard" else "Custom theme cleared",
                        android.widget.Toast.LENGTH_LONG,
                    ).show()
                }
                addActionRow("Custom Theme Presets", "Pick a midnight, slate, ocean, obsidian, or forest theme") {
                    GboardUtilities.showThemePicker(activity)
                }
                addActionRow("Export Backup", "Save all toggles, shortcuts, and theme to Download & clipboard") {
                    GboardUtilities.exportBackup(activity)
                }
                addActionRow("Restore Backup", "Restore settings from Download/NexFusion/Gboard or clipboard") {
                    GboardUtilities.importBackup(activity)
                }
            }
        }

        renderList("")
        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString().orEmpty()
                clearBtn.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                renderList(query)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        val scroll = ScrollView(activity).apply {
            addView(listContainer)
            isFillViewport = true
        }
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f,
        ))

        val dialog = AlertDialog.Builder(activity)
            .setView(root)
            .create()
        val dm = activity.resources.displayMetrics
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setGravity(Gravity.CENTER)
            setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        }

        val btnBar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, dp(10), 0, 0)
        }
        val closeBtn = TextView(activity).apply {
            text = "Close"
            setTextColor(subColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener { dialog.dismiss() }
        }
        val restartBtn = TextView(activity).apply {
            text = "Restart Gboard"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(18), dp(10), dp(18), dp(10))
            background = GradientDrawable().apply {
                setColor(accent)
                cornerRadius = dp(18).toFloat()
            }
            setOnClickListener {
                dialog.dismiss()
                exitProcess(0)
            }
        }
        btnBar.addView(closeBtn)
        btnBar.addView(restartBtn)
        root.addView(btnBar)
        dialog.show()
        dialog.window?.setLayout((dm.widthPixels * 0.92f).toInt(), (dm.heightPixels * 0.72f).toInt())
    }
}
