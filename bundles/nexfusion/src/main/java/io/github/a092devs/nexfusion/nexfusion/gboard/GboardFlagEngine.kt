// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.util.Log
import io.github.a092devs.nexfusion.PatchExecutor
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import org.luckypray.dexkit.query.enums.StringMatchType
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.util.concurrent.ConcurrentHashMap

/**
 * Clean, zero-hardcode Phenotype flag override engine.
 *
 * Design guarantees:
 * - Zero hardcoded obfuscated R8 class names.
 * - Zero global SharedPreferencesImpl / EditorImpl hooks.
 * - Zero network, HTTP, API-host, or signature-bypass interference.
 * - Only overrides the exact flag names registered by enabled patches.
 */
object GboardFlagEngine {
    private const val TAG = "NexFusion"

    private val overrides = ConcurrentHashMap<String, Any>()
    private val nameFieldCache = ConcurrentHashMap<Class<*>, Field>()
    private val receiverNameCache = ConcurrentHashMap<Int, String>()

    @Volatile
    private var hooked = false

    private val flagGetterMethods = findMethodListDirect {
        val anchorFlags = listOf(
            "free_cursor",
            "enable_access_points_menu_redesign",
            "enable_grammar_checker",
            "text_clip_item_char_limit",
        )
        val clinits = anchorFlags.flatMap { flag ->
            findMethod {
                matcher {
                    name("<clinit>")
                    usingStrings(listOf(flag), StringMatchType.Equals)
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
            val cls = findClass { matcher { className(retType) } }.firstOrNull()
                ?: return@flatMap emptyList()
            if (Modifier.isInterface(cls.modifiers)) {
                val direct = findClass { matcher { interfaces { add(cls.name) } } }
                val sub = direct.filter { Modifier.isInterface(it.modifiers) }
                val indirect = sub.flatMap { s ->
                    findClass { matcher { interfaces { add(s.name) } } }
                }
                (direct + indirect).filter { !Modifier.isInterface(it.modifiers) && !Modifier.isAbstract(it.modifiers) }
            } else {
                listOf(cls)
            }
        }.distinctBy { it.name }

        // Only hook the exact standard Phenotype value getter `g()Ljava/lang/Object;`
        // so unrelated methods can never be accidentally intercepted.
        flagClasses.flatMap { cls ->
            cls.methods.filter { m ->
                m.name == "g" &&
                    m.paramCount == 0 &&
                    m.returnTypeName == "java.lang.Object" &&
                    !Modifier.isAbstract(m.modifiers) &&
                    !Modifier.isStatic(m.modifiers)
            }
        }
    }

    fun register(executor: PatchExecutor, entries: Map<String, Any>) {
        if (entries.isEmpty()) return
        overrides.putAll(entries)
        ensureHookInstalled(executor)
    }

    @Synchronized
    private fun ensureHookInstalled(executor: PatchExecutor) {
        if (hooked) return

        val hook = object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val receiver = param.thisObject ?: return
                val flagName = readFlagName(receiver) ?: return
                val replacement = overrides[flagName] ?: return
                val stock = param.result
                if (stock != null && stock.javaClass == replacement.javaClass) {
                    param.result = replacement
                } else if (stock == null && replacement is Boolean) {
                    param.result = replacement
                }
            }
        }

        var count = 0
        runCatching {
            val methods = executor.run { ::flagGetterMethods.dexMethodList }
            for (dm in methods) {
                runCatching {
                    val m = dm.getMethodInstance(executor.classLoader)
                    XposedBridge.hookMethod(m, hook)
                    count++
                }
            }
        }.onFailure {
            Log.w(TAG, "GboardFlagEngine: DexKit discovery failed: ${it.message}")
        }

        hooked = true
        Log.i(TAG, "GboardFlagEngine: hooked $count flag getter(s) for ${overrides.size} flag(s)")
    }

    private val nameMethodCache = ConcurrentHashMap<Class<*>, java.lang.reflect.Method>()

    private fun readFlagName(receiver: Any): String? {
        val id = System.identityHashCode(receiver)
        val cached = receiverNameCache[id]
        if (cached != null) return if (cached.isEmpty()) null else cached

        val cls = receiver.javaClass

        // 1. Primary: check Phenotype flag name field 'a' (or first instance String field).
        val field = nameFieldCache[cls] ?: findStringField(cls)?.also {
            nameFieldCache.putIfAbsent(cls, it)
        }
        val nameFromField = runCatching { field?.get(receiver) as? String }.getOrNull()
        if (!nameFromField.isNullOrEmpty()) {
            receiverNameCache[id] = nameFromField
            return nameFromField
        }

        // 2. Fallback: Gboard 18.8.4+ flag classes (omg, omj, omp, ona, onc) expose h()Ljava/lang/String;.
        val method = nameMethodCache[cls] ?: runCatching {
            cls.getMethod("h").takeIf {
                it.parameterCount == 0 && it.returnType == String::class.java
            }?.also { it.isAccessible = true; nameMethodCache.putIfAbsent(cls, it) }
        }.getOrNull()
        val nameFromMethod = runCatching { method?.invoke(receiver) as? String }.getOrNull()
        if (!nameFromMethod.isNullOrEmpty()) {
            receiverNameCache[id] = nameFromMethod
            return nameFromMethod
        }

        receiverNameCache[id] = ""
        return null
    }

    private fun findStringField(cls: Class<*>): Field? {
        runCatching { cls.getDeclaredField("a") }.getOrNull()
            ?.takeIf { !Modifier.isStatic(it.modifiers) && it.type == String::class.java }
            ?.let { return it.apply { isAccessible = true } }
        var c: Class<*>? = cls
        while (c != null && c != Any::class.java) {
            c.declaredFields
                .firstOrNull { !Modifier.isStatic(it.modifiers) && it.type == String::class.java }
                ?.let { return it.apply { isAccessible = true } }
            c = c.superclass
        }
        return null
    }
}
