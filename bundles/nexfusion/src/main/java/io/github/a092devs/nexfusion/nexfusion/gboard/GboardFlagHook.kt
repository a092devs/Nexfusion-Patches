package io.github.a092devs.nexfusion.nexfusion.gboard

import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.PatchExecutor
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import org.luckypray.dexkit.query.enums.StringMatchType
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.util.concurrent.ConcurrentHashMap

// Ported from jasonwu1994/Gboard-patches (GPL-3.0) and Akshayykadam/PixelBoard (GPL-3.0):
// - GboardFlagFamilyComposer and *Policy.java handle Phenotype flag overrides.
// - PixelBoard provides Belka rounded keycap and AI writing assistant flag mappings and
//   SharedPreferences persistence.

/** What an override does with a flag's stock value. */
class FlagOverride private constructor(
    private val accepts: (Any?) -> Boolean,
    private val replacement: Any,
) {
    fun applyTo(stock: Any?): Any? = if (accepts(stock)) replacement else stock

    companion object {
        /** Flips a stock false to true, like upstream's policies that check `Boolean.FALSE.equals`. */
        fun promote(): FlagOverride = FlagOverride({ it == false }, true)

        /** Replaces any non-null boolean (upstream checks only the type). */
        fun forceBoolean(): FlagOverride = FlagOverride({ it is Boolean }, true)

        /** Forces a boolean true, replacing null, false, or true. */
        fun forceTrue(): FlagOverride = FlagOverride({ it == null || it is Boolean }, true)

        /** Forces a boolean false, replacing null, false, or true. */
        fun forceFalse(): FlagOverride = FlagOverride({ it == null || it is Boolean }, false)

        /** Replaces any boxed long, like the count and character-limit policies. */
        fun forceLong(value: Long): FlagOverride = FlagOverride({ it is Long }, value)

        /** Replaces any floating-point double, like candidate threshold policies. */
        fun forceDouble(value: Double): FlagOverride = FlagOverride({ it is Double || it is Float }, value)

        /** Replaces any string, like the "all languages" allowlist policies. */
        fun forceString(value: String): FlagOverride = FlagOverride({ it == null || it is String }, value)
    }
}

/**
 * Known obfuscated class names that implement the Phenotype flag interface across Gboard releases.
 * `actb`, `actq`, and `actf` are the plain flag, metadata, and flag interface on Gboard 18.4.1.
 */
private val KNOWN_FLAG_CLASS_NAMES = listOf(
    "ome", "omn", "ona",                    // Gboard 18.8.3 release
    "adfs",                                 // Gboard 18.8.1 beta
    "odo", "oki", "okj", "okl",           // Gboard 18.6.3, 18.5.9, 18.5.3 & 18.5.4 release
    "actb", "actq", "acug", "acul",         // Gboard 18.4.1 beta
    "odx", "ody",                           // Gboard 18.4.1 release
    "acps", "obw", "ntk", "nuw", "lhf", "lhg", "kgj", "acta", "actc", "jzp", "jzq"
)

private val SCREENSHOT_PREF_KEYS = setOf(
    "enable_screenshot_in_clipboard",
    "clipboard_screenshot_enabled_at_least_once",
    "should_auto_enable_enable_screenshot_in_clipboard",
    "enable_clipboard_image_suggestion",
    "enable_screenshot_chip",
    "enable_clipboard_recent_screenshot",
    "pref_key_enable_clipboard_suggestion",
    "enable_auto_paste_chips"
)

private val overrides = ConcurrentHashMap<String, FlagOverride>()
private val nameFields = ConcurrentHashMap<Class<*>, Field>()
private val nameMethods = ConcurrentHashMap<Class<*>, java.lang.reflect.Method>()
private val receiverNameCache = java.util.concurrent.ConcurrentHashMap<Int, String>()
private val editorTargetCache = java.util.Collections.synchronizedMap(java.util.WeakHashMap<Any, Boolean>())
private val dynamicBooleanPrefOverrides = ConcurrentHashMap<String, Boolean>()
private val dynamicStringPrefOverrides = ConcurrentHashMap<String, String>()
private var installed = false
private var prefsHooked = false
private var mFileField: Field? = null

private fun isTargetPreferences(sp: Any?): Boolean {
    if (sp == null) return false
    val field = mFileField ?: run {
        var clz: Class<*>? = sp.javaClass
        var f: Field? = null
        while (clz != null && clz != Any::class.java) {
            f = runCatching { clz.getDeclaredField("mFile").apply { isAccessible = true } }.getOrNull()
            if (f != null) break
            clz = clz.superclass
        }
        if (f != null) {
            mFileField = f
            f
        } else null
    } ?: return true
    val file = runCatching { field.get(sp) as? java.io.File }.getOrNull() ?: return true
    val name = file.name
    return name.contains("latin_preferences") || name.endsWith("_preferences.xml") || name == "com.google.android.inputmethod.latin_preferences.xml"
}

private fun isTargetEditor(editor: Any?): Boolean {
    if (editor == null) return false
    return editorTargetCache[editor] ?: true
}

fun PatchExecutor.enableGboardPreferences(
    booleans: Map<String, Boolean> = emptyMap(),
    strings: Map<String, String> = emptyMap()
) {
    dynamicBooleanPrefOverrides.putAll(booleans)
    dynamicStringPrefOverrides.putAll(strings)

    fun seed(ctx: android.content.Context) {
        runCatching {
            val latinPrefs = ctx.getSharedPreferences(
                "${ctx.packageName}_preferences",
                android.content.Context.MODE_PRIVATE
            )
            val editor = latinPrefs.edit()
            var modified = false
            dynamicBooleanPrefOverrides.forEach { (k, v) ->
                val existing = runCatching { latinPrefs.all[k] }.getOrNull()
                if (existing != v) {
                    editor.putBoolean(k, v)
                    modified = true
                }
            }
            dynamicStringPrefOverrides.forEach { (k, v) ->
                val existing = runCatching { latinPrefs.all[k] }.getOrNull()
                if (existing != v) {
                    editor.putString(k, v)
                    modified = true
                }
            }
            if (modified) editor.apply()
        }
        runCatching {
            val defaultPrefs = android.preference.PreferenceManager.getDefaultSharedPreferences(ctx)
            val editor = defaultPrefs.edit()
            var modified = false
            dynamicBooleanPrefOverrides.forEach { (k, v) ->
                val existing = runCatching { defaultPrefs.all[k] }.getOrNull()
                if (existing != v) {
                    editor.putBoolean(k, v)
                    modified = true
                }
            }
            dynamicStringPrefOverrides.forEach { (k, v) ->
                val existing = runCatching { defaultPrefs.all[k] }.getOrNull()
                if (existing != v) {
                    editor.putString(k, v)
                    modified = true
                }
            }
            if (modified) editor.apply()
        }
    }

    java.util.concurrent.Executors.newSingleThreadExecutor().execute {
        seed(appContext)
        if (android.os.Build.VERSION.SDK_INT >= 24) {
            runCatching {
                val dps = appContext.createDeviceProtectedStorageContext()
                if (dps != null) seed(dps)
            }
        }
    }

    if (!prefsHooked) {
        prefsHooked = true
        runCatching {
            val sharedPrefsImpl = runCatching { classLoader.loadClass("android.app.SharedPreferencesImpl") }.getOrNull()
                ?: Class.forName("android.app.SharedPreferencesImpl")
            XposedHelpers.findAndHookMethod(
                sharedPrefsImpl,
                "getBoolean",
                String::class.java,
                Boolean::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!isTargetPreferences(param.thisObject)) return
                        val key = param.args[0] as? String ?: return
                        val override = dynamicBooleanPrefOverrides[key]
                        if (override != null) {
                            param.result = override
                            return
                        }
                        val sp = param.thisObject as? android.content.SharedPreferences
                        if (sp != null && sp.contains(key)) {
                            return
                        }
                    }
                }
            )
            XposedHelpers.findAndHookMethod(
                sharedPrefsImpl,
                "getString",
                String::class.java,
                String::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!isTargetPreferences(param.thisObject)) return
                        val key = param.args[0] as? String ?: return
                        val override = dynamicStringPrefOverrides[key]
                        if (override != null) {
                            param.result = override
                            return
                        }
                        val sp = param.thisObject as? android.content.SharedPreferences
                        if (sp != null && sp.contains(key)) {
                            return
                        }
                    }
                }
            )
            XposedHelpers.findAndHookMethod(
                sharedPrefsImpl,
                "getAll",
                object : XC_MethodHook() {
                    @Suppress("UNCHECKED_CAST")
                    override fun afterHookedMethod(param: MethodHookParam) {
                        if (!isTargetPreferences(param.thisObject)) return
                        val original = param.result as? Map<String, Any?> ?: return
                        val modified = HashMap(original)
                        dynamicBooleanPrefOverrides.forEach { (k, v) -> modified[k] = v }
                        dynamicStringPrefOverrides.forEach { (k, v) -> modified[k] = v }
                        param.result = modified
                    }
                }
            )
            XposedHelpers.findAndHookMethod(
                sharedPrefsImpl,
                "contains",
                String::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!isTargetPreferences(param.thisObject)) return
                        val key = param.args[0] as? String ?: return
                        if (dynamicBooleanPrefOverrides.containsKey(key) || dynamicStringPrefOverrides.containsKey(key)) {
                            param.result = true
                        }
                    }
                }
            )

            // Intercept SharedPreferences.Editor writes to prevent background sync from wiping overridden flags
            runCatching {
                XposedHelpers.findAndHookMethod(
                    sharedPrefsImpl,
                    "edit",
                    object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val editor = param.result ?: return
                            editorTargetCache[editor] = isTargetPreferences(param.thisObject)
                        }
                    }
                )
                val editorImpl = runCatching { classLoader.loadClass("android.app.SharedPreferencesImpl\$EditorImpl") }.getOrNull()
                    ?: Class.forName("android.app.SharedPreferencesImpl\$EditorImpl")
                XposedHelpers.findAndHookMethod(
                    editorImpl,
                    "putBoolean",
                    String::class.java,
                    Boolean::class.javaPrimitiveType,
                    object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            if (!isTargetEditor(param.thisObject)) return
                            val key = param.args[0] as? String ?: return
                            val override = dynamicBooleanPrefOverrides[key]
                            if (override != null) {
                                param.args[1] = override
                            }
                        }
                    }
                )
                XposedHelpers.findAndHookMethod(
                    editorImpl,
                    "putString",
                    String::class.java,
                    String::class.java,
                    object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            if (!isTargetEditor(param.thisObject)) return
                            val key = param.args[0] as? String ?: return
                            val override = dynamicStringPrefOverrides[key]
                            if (override != null) {
                                param.args[1] = override
                            }
                        }
                    }
                )
            }
        }
    }
}

/**
 * Ensures Gboard's screenshot suggestions and clipboard image preview preferences are enabled
 * in SharedPreferences storage and runtime lookups.
 */
fun PatchExecutor.enableGboardScreenshotPreferences() {
    val prefs = mapOf(
        "enable_screenshot_in_clipboard" to true,
        "clipboard_screenshot_enabled_at_least_once" to true,
        "should_auto_enable_enable_screenshot_in_clipboard" to true,
        "enable_clipboard_image_suggestion" to true,
        "enable_screenshot_chip" to true,
        "enable_clipboard_recent_screenshot" to true,
        "pref_key_enable_clipboard_suggestion" to true,
        "enable_auto_paste_chips" to true,
    )
    enableGboardPreferences(booleans = prefs)
    // Force to true on disk directly so Gboard's provider and process see it immediately
    runCatching {
        appContext.getSharedPreferences("${appContext.packageName}_preferences", android.content.Context.MODE_PRIVATE)
            .edit()
            .apply { prefs.forEach { (k, v) -> putBoolean(k, v) } }
            .apply()
    }
}

/**
 * Ensures Gboard's rounded keys (Belka UI) preference is enabled in SharedPreferences storage
 * and runtime lookups.
 */
fun PatchExecutor.enableGboardRoundedKeysPreference() {
    enableGboardPreferences(
        booleans = mapOf(
            "enable_rounded_keys" to true,
            "belka_rounded_keyboard" to true,
            "belka_ui" to true,
            "belka_background" to true,
            "more_pill_keys" to true,
            "enable_rounded_key_by_default" to true,
            "rounded_key_banner" to true,
            "rounded_key_prompt" to true,
        )
    )
}

private val gboard_flagGetterMethods = findMethodListDirect {
    val probeFlags = listOf(
        "free_cursor",
        "enable_access_points_menu_redesign",
        "enable_grammar_checker",
        "enable_clipboard_history",
    )
    val clinits = probeFlags.flatMap { flagName ->
        findMethod {
            matcher {
                name("<clinit>")
                usingStrings(listOf(flagName), StringMatchType.Equals)
            }
        }
    }
    if (clinits.isEmpty()) return@findMethodListDirect emptyList()

    val retTypes = clinits
        .flatMap { it.invokes }
        .map { it.returnTypeName }
        .filter { it.isNotBlank() && it != "void" && !it.startsWith("java.") }
        .distinct()

    val flagClasses = retTypes.flatMap { retType ->
        val retCls = findClass { matcher { className(retType) } }.firstOrNull() ?: return@flatMap emptyList()
        if (Modifier.isInterface(retCls.modifiers)) {
            val direct = findClass { matcher { interfaces { add(retCls.name) } } }
            val subIfaces = direct.filter { Modifier.isInterface(it.modifiers) }
            val indirect = subIfaces.flatMap { sub ->
                findClass { matcher { interfaces { add(sub.name) } } }
            }
            (direct + indirect).filter { !Modifier.isInterface(it.modifiers) && !Modifier.isAbstract(it.modifiers) }
        } else {
            listOf(retCls)
        }
    }.distinctBy { it.name }

    val directCandidates = flagClasses.flatMap { cls ->
        cls.methods.filter { m ->
            m.name == "g" && m.paramCount == 0 && m.returnTypeName == "java.lang.Object" &&
                !Modifier.isAbstract(m.modifiers) && !Modifier.isStatic(m.modifiers)
        }
    }
    if (directCandidates.isNotEmpty()) return@findMethodListDirect directCandidates

    // Fallback if R8 renamed `g()` in newer Gboard builds (e.g. 18.8.3+): match any 0-arg Object
    // getter on flag classes that carry a String flag-name field or 0-arg String method.
    flagClasses.flatMap { cls ->
        val hasNameMember = cls.fields.any { it.typeName == "java.lang.String" && !Modifier.isStatic(it.modifiers) } ||
            cls.methods.any { it.paramCount == 0 && it.returnTypeName == "java.lang.String" && !Modifier.isStatic(it.modifiers) }
        if (!hasNameMember) emptyList()
        else cls.methods.filter { m ->
            m.paramCount == 0 && m.returnTypeName == "java.lang.Object" &&
                !Modifier.isAbstract(m.modifiers) && !Modifier.isStatic(m.modifiers) &&
                m.name != "clone" && m.name != "toString"
        }
    }
}

/**
 * Registers [entries] and installs the shared value-getter hook on first use. Called from each
 * Gboard patch while it runs, so a disabled patch never contributes its flags.
 */
fun PatchExecutor.gboardFlagOverrides(vararg entries: Pair<String, FlagOverride>) {
    for ((name, override) in entries) {
        overrides.putIfAbsent(name, override)
    }
    if (installed) return

    val hook = object : XC_MethodHook() {
        override fun afterHookedMethod(param: MethodHookParam) {
            val receiver = param.thisObject ?: return
            val name = flagName(receiver) ?: return
            if (name == "agentic_dictation_deactivation_delay_ms") {
                param.result = GboardRamblerRotationGrace.deactivationDelayMs()
                return
            }
            val override = overrides[name] ?: return
            val oldVal = param.result
            val newVal = override.applyTo(oldVal)
            param.result = newVal
        }
    }

    var hooked = 0
    val hookedMethods = HashSet<java.lang.reflect.Member>()

    // Always run dynamic DexKit discovery first so R8 class-name collisions on newer Gboard
    // builds (18.8 / 18.8.3+) never mask the real Phenotype flag getter class.
    runCatching {
        for (dm in ::gboard_flagGetterMethods.dexMethodList) {
            runCatching {
                val m = dm.getMethodInstance(classLoader)
                if (hookedMethods.add(m)) {
                    XposedBridge.hookMethod(m, hook)
                    hooked++
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "NexFusion: Gboard DexKit flag discovery failed" }
    }

    if (hooked == 0) {
        for (className in KNOWN_FLAG_CLASS_NAMES) {
            val flagClass = runCatching { classLoader.loadClass(className) }.getOrNull() ?: continue
            if (flagClass.isInterface || java.lang.reflect.Modifier.isAbstract(flagClass.modifiers)) continue
            val m = flagClass.declaredMethods.firstOrNull {
                it.name == "g" && it.parameterTypes.isEmpty() && it.returnType == Any::class.java &&
                    !java.lang.reflect.Modifier.isAbstract(it.modifiers) &&
                    !java.lang.reflect.Modifier.isStatic(it.modifiers)
            } ?: continue
            if (hookedMethods.add(m)) {
                runCatching {
                    XposedBridge.hookMethod(m, hook)
                    hooked++
                }
            }
        }
    }

    if (hooked == 0) {
        android.util.Log.w("NexFusion", "Gboard flag getter not found among known classes in this build")
        PatcherLog.info { "NexFusion: Gboard flag getter not found among known classes in this build" }
    } else {
        installed = true
        android.util.Log.i("NexFusion", "Gboard flag hook installed on $hooked class(es): ${hookedMethods.joinToString { "${it.declaringClass.name}.${it.name}" }}")
        PatcherLog.info { "NexFusion: Gboard flag hook installed on $hooked class(es)" }
    }
}

/** The flag's name, read from field 'a' or method h(); null when the receiver is unexpected. */
private fun flagName(receiver: Any): String? {
    val id = System.identityHashCode(receiver)
    val cached = receiverNameCache[id]
    if (cached != null) {
        return if (cached.isEmpty()) null else cached
    }
    val receiverClass = receiver.javaClass

    // 1. Primary: read field 'a' of type String (standard across Gboard releases: odo, oki, odx, obw, acps, etc.)
    val field = nameFields[receiverClass] ?: run {
        var resolved: Field? = runCatching {
            receiverClass.getDeclaredField("a").apply { isAccessible = true }
        }.getOrNull()?.takeIf { it.type == String::class.java }

        if (resolved == null) {
            var c: Class<*>? = receiverClass.superclass
            while (c != null && c != Any::class.java) {
                resolved = runCatching {
                    c.getDeclaredField("a").apply { isAccessible = true }
                }.getOrNull()?.takeIf { it.type == String::class.java }
                if (resolved != null) break
                c = c.superclass
            }
        }
        if (resolved == null) {
            resolved = runCatching {
                receiverClass.declaredFields.firstOrNull { it.type == String::class.java }?.apply { isAccessible = true }
            }.getOrNull()
        }
        if (resolved != null) {
            nameFields.putIfAbsent(receiverClass, resolved) ?: resolved
        } else null
    }
    val nameFromField = runCatching { field?.get(receiver) as? String }.getOrNull()
    if (!nameFromField.isNullOrEmpty()) {
        receiverNameCache[id] = nameFromField
        return nameFromField
    }

    // 2. Fall back to method h() returning String (present in Gboard 18.4.1 actb, actq, etc.)
    val method = nameMethods[receiverClass] ?: run {
        val m = runCatching { receiverClass.getMethod("h") }.getOrNull()
            ?.takeIf { it.returnType == String::class.java && it.parameterTypes.isEmpty() }
        if (m != null) nameMethods.putIfAbsent(receiverClass, m) ?: m else null
    }
    if (method != null) {
        val name = runCatching { method.invoke(receiver) as? String }.getOrNull()
        if (!name.isNullOrEmpty()) {
            receiverNameCache[id] = name
            return name
        }
    }

    receiverNameCache[id] = ""
    return null
}


