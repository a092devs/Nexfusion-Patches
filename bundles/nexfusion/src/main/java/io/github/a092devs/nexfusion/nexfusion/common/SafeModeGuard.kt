package io.github.a092devs.nexfusion.nexfusion.common

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Reusable dynamic crash-recovery guard for apps with in-app NexFusion toggles.
 *
 * Combines three non-destructive protections:
 * 1. Ring buffer of the last 10 toggle changes: on repeated startup crashes (2+),
 *    reverts only the most recent change so every other user customization stays intact.
 * 2. Automatic "last working" prefs snapshot saved after the app stays alive for 10 seconds.
 * 3. Safe Mode popup fallback if repeated crashes happen with no recent changes left to undo.
 */
object SafeModeGuard {
    private const val STABLE_DELAY_MS = 10_000L
    private const val CRASH_THRESHOLD = 2
    private const val MAX_HISTORY = 10

    private const val KEY_CRASH_COUNT = "crash_count"
    private const val KEY_HISTORY = "toggle_history"
    private const val KEY_SNAPSHOT = "last_good_snapshot"
    private const val KEY_PENDING_MSG = "pending_message"

    private data class Binding(
        val namespace: String,
        val appPrefs: SharedPreferences,
        val onOpenSettings: (Activity) -> Unit,
    )

    private val handler = Handler(Looper.getMainLooper())
    private val initialized = ConcurrentHashMap.newKeySet<String>()
    private val safeModeApps = ConcurrentHashMap<String, Boolean>()
    private val dialogShown = ConcurrentHashMap.newKeySet<String>()
    private val bindings = ConcurrentHashMap<String, Binding>()
    private val resumeHookInstalled = AtomicBoolean(false)
    private val crashHandlerInstalled = AtomicBoolean(false)
    @Volatile private var startupComplete = false
    @Volatile private var activeNamespace: String? = null
    @Volatile private var activeAppRef: Context? = null
    private val morpheListenerRegistered = ConcurrentHashMap.newKeySet<String>()
    private val morphePrefListeners = ConcurrentHashMap<String, SharedPreferences.OnSharedPreferenceChangeListener>()

    private fun installCrashHandler() {
        if (!crashHandlerInstalled.compareAndSet(false, true)) return
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val ns = activeNamespace
                val ctx = activeAppRef
                if (!startupComplete && ns != null && ctx != null) {
                    val sp = guardPrefs(ctx, ns)
                    val next = sp.getInt(KEY_CRASH_COUNT, 0) + 1
                    sp.edit().putInt(KEY_CRASH_COUNT, next).commit()
                }
            }
            prev?.uncaughtException(thread, throwable)
        }
    }

    /**
     * Attaches SafeModeGuard to a Morphe-based app (YouTube, YouTube Music, Reddit).
     * Resolves Morphe's shared preferences dynamically and records boolean toggle flips
     * automatically without modifying upstream Morphe Java files.
     *
     * @return true if Safe Mode is active for this launch and hooks should be skipped.
     */
    fun attachMorphe(context: Context, namespace: String): Boolean {
        val sp = runCatching {
            val settingCls = Class.forName("app.morphe.extension.shared.settings.Setting")
            val prefCat = settingCls.getField("preferences").get(null)
            prefCat?.javaClass?.getField("preferences")?.get(prefCat) as? SharedPreferences
        }.getOrNull() ?: (context.applicationContext ?: context)
            .getSharedPreferences("morphe", Context.MODE_PRIVATE)

        attach(context = context, namespace = namespace, appPrefs = sp) {
            Toast.makeText(
                it,
                "Open Morphe settings inside $namespace to adjust toggles.",
                Toast.LENGTH_LONG,
            ).show()
        }

        if (morpheListenerRegistered.add(namespace)) {
            val lastKnown = ConcurrentHashMap<String, Boolean>()
            for ((k, v) in sp.all) {
                if (v is Boolean) lastKnown[k] = v
            }
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { shared, key ->
                if (key == null) return@OnSharedPreferenceChangeListener
                val next = shared.all[key] as? Boolean ?: return@OnSharedPreferenceChangeListener
                val prev = lastKnown.put(key, next) ?: !next
                if (prev != next) {
                    recordToggleChange(
                        context = context,
                        namespace = namespace,
                        prefKey = key,
                        oldValue = prev,
                        newValue = next,
                        label = key,
                    )
                }
            }
            morphePrefListeners[namespace] = listener
            sp.registerOnSharedPreferenceChangeListener(listener)
        }
        return isSafeMode(namespace)
    }

    private fun guardPrefs(context: Context, namespace: String): SharedPreferences =
        (context.applicationContext ?: context)
            .getSharedPreferences("nexfusion_safemode_$namespace", Context.MODE_PRIVATE)

    fun isSafeMode(namespace: String): Boolean = safeModeApps[namespace] == true

    fun attach(
        context: Context,
        namespace: String,
        appPrefs: SharedPreferences,
        onOpenSettings: (Activity) -> Unit,
    ) {
        bindings[namespace] = Binding(namespace, appPrefs, onOpenSettings)
        onAppStart(context, namespace, appPrefs)
        if (resumeHookInstalled.compareAndSet(false, true)) {
            runCatching {
                XposedBridge.hookAllMethods(
                    Activity::class.java,
                    "onResume",
                    object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val activity = param.thisObject as? Activity ?: return
                            val binding = bindings[namespace] ?: bindings.values.firstOrNull() ?: return
                            onMainActivityReady(
                                activity = activity,
                                namespace = binding.namespace,
                                appPrefs = binding.appPrefs,
                                onOpenSettings = { binding.onOpenSettings(activity) },
                            )
                        }
                    },
                )
            }
        }
    }

    fun onAppStart(context: Context, namespace: String, appPrefs: SharedPreferences) {
        if (!initialized.add(namespace)) return
        activeNamespace = namespace
        activeAppRef = context.applicationContext ?: context
        installCrashHandler()

        val sp = guardPrefs(context, namespace)
        val crashes = sp.getInt(KEY_CRASH_COUNT, 0)

        if (crashes >= CRASH_THRESHOLD) {
            sp.edit().putInt(KEY_CRASH_COUNT, 0).apply()
            val undone = undoMostRecentChange(sp, appPrefs)
            if (undone != null) {
                sp.edit()
                    .putString(KEY_PENDING_MSG, "NexFusion turned off \"$undone\" after repeated crashes.")
                    .apply()
            } else {
                safeModeApps[namespace] = true
            }
        }

        handler.postDelayed({
            runCatching {
                startupComplete = true
                saveSnapshot(sp, appPrefs)
                sp.edit().putInt(KEY_CRASH_COUNT, 0).apply()
            }
        }, STABLE_DELAY_MS)
    }

    fun recordToggleChange(
        context: Context,
        namespace: String,
        prefKey: String,
        oldValue: Boolean,
        newValue: Boolean,
        label: String = prefKey,
    ) {
        if (oldValue == newValue) return
        val sp = guardPrefs(context, namespace)
        val arr = runCatching { JSONArray(sp.getString(KEY_HISTORY, "[]")) }.getOrDefault(JSONArray())
        val entry = JSONObject().apply {
            put("key", prefKey)
            put("oldVal", oldValue)
            put("label", label)
            put("ts", System.currentTimeMillis())
        }
        arr.put(entry)
        val trimmed = JSONArray()
        val start = maxOf(0, arr.length() - MAX_HISTORY)
        for (i in start until arr.length()) trimmed.put(arr.get(i))
        sp.edit().putString(KEY_HISTORY, trimmed.toString()).apply()
    }

    fun onMainActivityReady(
        activity: Activity,
        namespace: String,
        appPrefs: SharedPreferences,
        onOpenSettings: () -> Unit,
    ) {
        val sp = guardPrefs(activity, namespace)
        val pendingMsg = sp.getString(KEY_PENDING_MSG, null)
        if (!pendingMsg.isNullOrBlank()) {
            sp.edit().remove(KEY_PENDING_MSG).apply()
            handler.post { Toast.makeText(activity, pendingMsg, Toast.LENGTH_LONG).show() }
        }

        if (!isSafeMode(namespace) || !dialogShown.add(namespace)) return
        val hasSnapshot = !sp.getString(KEY_SNAPSHOT, null).isNullOrBlank()

        handler.post {
            runCatching {
                val isDark = (activity.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                    android.content.res.Configuration.UI_MODE_NIGHT_YES
                val bg = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    activity.getColor(if (isDark) android.R.color.system_neutral1_900 else android.R.color.system_neutral1_10)
                } else {
                    if (isDark) 0xFF141619.toInt() else 0xFFFFFFFF.toInt()
                }
                val card = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    activity.getColor(if (isDark) android.R.color.system_neutral1_800 else android.R.color.system_neutral1_50)
                } else {
                    if (isDark) 0xFF1F2329.toInt() else 0xFFF1F3F5.toInt()
                }
                val accent = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    activity.getColor(if (isDark) android.R.color.system_accent1_200 else android.R.color.system_accent1_600)
                } else {
                    if (isDark) 0xFF8AB4F8.toInt() else 0xFF1A73E8.toInt()
                }
                val textPrimary = if (isDark) 0xFFF2F4F8.toInt() else 0xFF111418.toInt()
                val textSecondary = if (isDark) 0xFFAAB2BE.toInt() else 0xFF555E6B.toInt()
                val density = activity.resources.displayMetrics.density
                fun dp(v: Float) = (v * density).toInt()

                val root = android.widget.LinearLayout(activity).apply {
                    orientation = android.widget.LinearLayout.VERTICAL
                    setPadding(dp(22f), dp(20f), dp(22f), dp(18f))
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(bg)
                        cornerRadius = dp(22f).toFloat()
                    }
                }
                root.addView(android.widget.TextView(activity).apply {
                    text = "NexFusion Safe Mode"
                    textSize = 19f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                    setTextColor(textPrimary)
                })
                root.addView(android.widget.TextView(activity).apply {
                    text = "Repeated startup crashes were detected, so hooks were paused for this launch. Your other settings are still saved."
                    textSize = 14f
                    setTextColor(textSecondary)
                    setPadding(0, dp(10f), 0, dp(18f))
                })

                val dialog = AlertDialog.Builder(activity).setView(root).create()
                dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))

                fun pillButton(label: String, filled: Boolean, onClick: () -> Unit) =
                    android.widget.TextView(activity).apply {
                        text = label
                        textSize = 14f
                        gravity = android.view.Gravity.CENTER
                        setTypeface(typeface, android.graphics.Typeface.BOLD)
                        setPadding(dp(16f), dp(11f), dp(16f), dp(11f))
                        setTextColor(if (filled) (if (isDark) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()) else accent)
                        background = android.graphics.drawable.GradientDrawable().apply {
                            setColor(if (filled) accent else card)
                            cornerRadius = dp(14f).toFloat()
                        }
                        layoutParams = android.widget.LinearLayout.LayoutParams(
                            android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                        ).apply { bottomMargin = dp(8f) }
                        setOnClickListener {
                            dialog.dismiss()
                            onClick()
                        }
                    }

                root.addView(pillButton("Open Settings", filled = true) { onOpenSettings() })
                if (hasSnapshot) {
                    root.addView(pillButton("Restore Last Working", filled = false) {
                        val ok = restoreSnapshot(sp, appPrefs)
                        val msg = if (ok) {
                            "Restored last working settings. Restart the app to apply."
                        } else {
                            "No saved working snapshot found."
                        }
                        Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
                    })
                }
                root.addView(pillButton("Continue", filled = false) {})
                dialog.show()
            }
        }
    }

    private fun undoMostRecentChange(guardSp: SharedPreferences, appPrefs: SharedPreferences): String? {
        val raw = guardSp.getString(KEY_HISTORY, "[]") ?: return null
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return null
        if (arr.length() == 0) return null
        val last = arr.optJSONObject(arr.length() - 1) ?: return null
        val key = last.optString("key").takeIf { it.isNotBlank() } ?: return null
        val oldVal = last.optBoolean("oldVal", false)
        val label = last.optString("label", key).ifBlank { key }

        appPrefs.edit().putBoolean(key, oldVal).apply()

        val remaining = JSONArray()
        for (i in 0 until arr.length() - 1) remaining.put(arr.get(i))
        guardSp.edit().putString(KEY_HISTORY, remaining.toString()).apply()
        return label
    }

    private fun saveSnapshot(guardSp: SharedPreferences, appPrefs: SharedPreferences) {
        val root = JSONObject()
        for ((k, v) in appPrefs.all) {
            if (v is Boolean || v is String || v is Int || v is Long || v is Float) {
                root.put(k, v)
            }
        }
        guardSp.edit().putString(KEY_SNAPSHOT, root.toString()).apply()
    }

    private fun restoreSnapshot(guardSp: SharedPreferences, appPrefs: SharedPreferences): Boolean {
        val raw = guardSp.getString(KEY_SNAPSHOT, null) ?: return false
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return false
        val editor = appPrefs.edit()
        val keys = root.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            when (val v = root.opt(k)) {
                is Boolean -> editor.putBoolean(k, v)
                is String -> editor.putString(k, v)
                is Int -> editor.putInt(k, v)
                is Long -> editor.putLong(k, v)
                is Double -> editor.putFloat(k, v.toFloat())
            }
        }
        editor.apply()
        guardSp.edit().putInt(KEY_CRASH_COUNT, 0).apply()
        return true
    }
}
