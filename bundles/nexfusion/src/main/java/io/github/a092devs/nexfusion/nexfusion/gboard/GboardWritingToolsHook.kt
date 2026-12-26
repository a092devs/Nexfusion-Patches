// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.inputmethodservice.InputMethodService
import android.util.Log
import io.github.a092devs.nexfusion.PatchExecutor
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import org.luckypray.dexkit.query.enums.StringMatchType
import java.lang.reflect.Method
import java.lang.reflect.Modifier

/**
 * Runtime hooks for AI Writing Tools on Gboard 18.6+ / 18.8+:
 *
 * MobileBERT's confirmed `INTENT_AUTO_FIX` is dropped by Gboard's V2 disambiguation gate unless
 * the gate answers `COMMAND_AMBIGUITY_TYPE_UNAMBIGUOUS` for `INTENT_AUTO_FIX`.
 */
private val gboard_writingToolsAmbiguityGateMethods = findMethodListDirect {
    val ambiguityEnumClinit = findMethod {
        matcher {
            name("<clinit>")
            usingStrings(listOf("COMMAND_AMBIGUITY_TYPE_UNAMBIGUOUS"), StringMatchType.Equals)
        }
    }.firstOrNull() ?: return@findMethodListDirect emptyList()
    val ambiguityEnumType = ambiguityEnumClinit.declaredClassName

    findMethod {
        matcher {
            returnType(ambiguityEnumType)
            paramCount(1)
        }
    }.filter { !Modifier.isAbstract(it.modifiers) && !Modifier.isStatic(it.modifiers) }
}

private val gboard_writingToolsAutoFixIntentClasses = findMethodListDirect {
    findMethod {
        matcher {
            name("<clinit>")
            usingStrings(listOf("INTENT_AUTO_FIX"), StringMatchType.Equals)
        }
    }
}

private val gboard_componentsReadinessMethods = findMethodListDirect {
    val clinit = findMethod {
        matcher {
            name("<clinit>")
            usingStrings(
                listOf("com/google/android/libraries/inputmethod/notificationcenter/ComponentsReadinessManager"),
                StringMatchType.Equals,
            )
        }
    }.firstOrNull() ?: return@findMethodListDirect emptyList()
    val crmClass = clinit.declaredClassName

    val notifyMethod = findMethod {
        matcher {
            declaredClass(crmClass)
            returnType("boolean")
            paramCount(1)
            usingStrings(
                listOf("ComponentsReadinessManager.notifyOnComponentsReady->NotificationCenter.notify"),
                StringMatchType.Equals,
            )
        }
    }.firstOrNull() ?: return@findMethodListDirect emptyList()

    val tagType = notifyMethod.paramTypeNames.firstOrNull() ?: return@findMethodListDirect emptyList()
    val registerMethod = findMethod {
        matcher {
            declaredClass(crmClass)
            returnType("void")
            paramTypes(listOf("java.lang.String", tagType))
        }
    }.firstOrNull()

    listOfNotNull(notifyMethod, registerMethod)
}

private val gboard_handlerEverProvisionedHolderClasses = findMethodListDirect {
    findMethod {
        matcher {
            name("<clinit>")
            usingStrings(listOf("HandlerEverProvisionedTag"), StringMatchType.Equals)
        }
    }
}

object GboardWritingToolsHook {

    private const val TAG = "NexFusion"
    private val PROVISIONED_TAGS = setOf(
        "HandlerEverProvisionedTag",
        "CurrentHandlerModelProvisionedTag",
        "CurrentHandlerModelReadyTag",
    )
    private val installed = java.util.concurrent.atomic.AtomicBoolean(false)
    private val resolvedTags = java.util.concurrent.ConcurrentHashMap<String, Any>()

    fun install(executor: PatchExecutor) {
        if (!installed.compareAndSet(false, true)) return
        val classLoader = executor.classLoader

        installHandlerProvisionedHook(executor, classLoader)

        val intentEnumClass = runCatching {
            val className = executor.run { ::gboard_writingToolsAutoFixIntentClasses.dexMethodList }
                .firstOrNull()?.declaredClassName ?: return@runCatching null
            classLoader.loadClass(className)
        }.getOrNull() ?: return

        val autoFixEnum = runCatching {
            intentEnumClass.enumConstants?.firstOrNull { (it as? Enum<*>)?.name == "INTENT_AUTO_FIX" }
                ?: intentEnumClass.declaredFields.firstOrNull { field ->
                    Modifier.isStatic(field.modifiers) && field.type == intentEnumClass && run {
                        field.isAccessible = true
                        (field.get(null) as? Enum<*>)?.name == "INTENT_AUTO_FIX" ||
                            field.get(null)?.toString()?.contains("INTENT_AUTO_FIX") == true
                    }
                }?.apply { isAccessible = true }?.get(null)
        }.getOrNull() ?: return

        var hooked = 0
        runCatching {
            for (dm in executor.run { ::gboard_writingToolsAmbiguityGateMethods.dexMethodList }) {
                val m = runCatching { dm.getMethodInstance(classLoader) }.getOrNull() ?: continue
                val ambiguityEnumClass = m.returnType
                val unambiguousEnum = ambiguityEnumClass.enumConstants?.firstOrNull {
                    (it as? Enum<*>)?.name == "COMMAND_AMBIGUITY_TYPE_UNAMBIGUOUS"
                } ?: ambiguityEnumClass.declaredFields.firstOrNull { field ->
                    Modifier.isStatic(field.modifiers) && field.type == ambiguityEnumClass && run {
                        field.isAccessible = true
                        val v = field.get(null)
                        (v as? Enum<*>)?.name == "COMMAND_AMBIGUITY_TYPE_UNAMBIGUOUS" ||
                            v?.toString()?.contains("UNAMBIGUOUS") == true
                    }
                }?.apply { isAccessible = true }?.get(null) ?: continue

                XposedBridge.hookMethod(m, object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val route = param.args.getOrNull(0) ?: return
                        if (routeHasIntent(route, intentEnumClass, autoFixEnum)) {
                            param.result = unambiguousEnum
                        }
                    }
                })
                hooked++
                Log.i(TAG, "NexFusion: Hooked Writing Tools INTENT_AUTO_FIX gate in ${m.declaringClass.name}.${m.name}()")
            }
        }
        if (hooked > 0) {
            Log.i(TAG, "NexFusion: Writing Tools 18.8+ gate active on $hooked method(s)")
        }
    }

    private fun routeHasIntent(route: Any, intentEnumClass: Class<*>, autoFixEnum: Any): Boolean {
        return runCatching {
            for (m in route.javaClass.declaredMethods) {
                if (m.parameterTypes.isEmpty() && m.returnType == intentEnumClass && !Modifier.isStatic(m.modifiers)) {
                    m.isAccessible = true
                    if (m.invoke(route) === autoFixEnum) return true
                }
            }
            for (f in route.javaClass.declaredFields) {
                if (f.type == intentEnumClass && !Modifier.isStatic(f.modifiers)) {
                    f.isAccessible = true
                    if (f.get(route) === autoFixEnum) return true
                }
            }
            false
        }.getOrDefault(false)
    }

    private fun installHandlerProvisionedHook(executor: PatchExecutor, classLoader: ClassLoader) {
        runCatching {
            val methods = executor.run { ::gboard_componentsReadinessMethods.dexMethodList }
                .mapNotNull { runCatching { it.getMethodInstance(classLoader) }.getOrNull() }
            val notifyMethod = methods.firstOrNull {
                it.parameterTypes.size == 1 && it.returnType == Boolean::class.javaPrimitiveType
            } ?: return@runCatching
            notifyMethod.isAccessible = true
            val crmClass = notifyMethod.declaringClass

            val registerMethod = methods.firstOrNull {
                it.parameterTypes.size == 2 && it.parameterTypes[0] == String::class.java
            }
            if (registerMethod != null) {
                XposedBridge.hookMethod(registerMethod, object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val name = param.args.getOrNull(0) as? String ?: return
                        if (name in PROVISIONED_TAGS) {
                            val tag = param.args.getOrNull(1) ?: return
                            resolvedTags[name] = tag
                            markTagReady(notifyMethod, name, tag)
                        }
                    }
                })
            }

            // Force static init of the tag holder class if not yet initialized, or read from CRM map.
            executor.run { ::gboard_handlerEverProvisionedHolderClasses.dexMethodList }
                .firstOrNull()?.declaredClassName?.let { holderClassName ->
                    runCatching { Class.forName(holderClassName, true, classLoader) }
                }

            syncAndMarkTagsReady(crmClass, notifyMethod)

            val imsClass = runCatching {
                classLoader.loadClass("android.inputmethodservice.InputMethodService")
            }.getOrNull() ?: InputMethodService::class.java
            XposedBridge.hookAllMethods(imsClass, "onStartInputView", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    syncAndMarkTagsReady(crmClass, notifyMethod)
                }
            })

            Log.i(TAG, "NexFusion: Hooked ComponentsReadinessManager for Jarvis readiness tags")
        }.onFailure {
            Log.w(TAG, "NexFusion: Failed to hook ComponentsReadinessManager for Jarvis readiness tags", it)
        }
    }

    private fun syncAndMarkTagsReady(crmClass: Class<*>, notifyMethod: Method) {
        for (tagName in PROVISIONED_TAGS) {
            val tag = resolvedTags[tagName]
                ?: findRegisteredTagFromCrmMaps(crmClass, tagName)?.also { resolvedTags[tagName] = it }
                ?: continue
            markTagReady(notifyMethod, tagName, tag)
        }
    }

    private fun markTagReady(notifyMethod: Method, tagName: String, tag: Any) {
        runCatching {
            val changed = notifyMethod.invoke(null, tag) as? Boolean ?: false
            if (changed) {
                Log.i(TAG, "NexFusion: Marked $tagName ready")
            }
        }
    }

    private fun findRegisteredTagFromCrmMaps(crmClass: Class<*>, targetName: String): Any? {
        return runCatching {
            for (field in crmClass.declaredFields) {
                if (!Modifier.isStatic(field.modifiers) || !Map::class.java.isAssignableFrom(field.type)) continue
                field.isAccessible = true
                val map = field.get(null) as? Map<*, *> ?: continue
                val pair = map[targetName] ?: continue
                for (pf in pair.javaClass.declaredFields) {
                    if (Modifier.isStatic(pf.modifiers)) continue
                    pf.isAccessible = true
                    val v = pf.get(pair)
                    if (v != null && v != targetName) {
                        return v
                    }
                }
            }
            null
        }.getOrNull()
    }
}
