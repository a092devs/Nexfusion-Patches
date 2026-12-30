package io.github.a092devs.nexfusion.morphe.youtube.misc.contexthook

import io.github.a092devs.nexfusion.PatchExecutor
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_21_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_33_or_greater
import io.github.a092devs.nexfusion.patch
import org.luckypray.dexkit.wrap.DexMethod
import java.lang.reflect.Field

enum class Endpoint {
    BROWSE(BrowseEndpointParentFingerprint),
    GET_WATCH({ ::GetWatchEndpointConstructor.dexMethodList }),
    GUIDE(GuideEndpointConstructorFingerprint),
    NEXT(NextEndpointParentFingerprint),
    PLAYER(PlayerEndpointParentFingerprint),
    REEL(
        // 21.21+ removed "reel/create_reel_items" and the replacement isn't clear.
        *(arrayOf(
            ReelItemWatchEndpointConstructorFingerprint,
            ReelWatchSequenceEndpointConstructorFingerprint,
        ) + if (!is_21_21_or_greater) arrayOf(ReelCreateItemsEndpointConstructorFingerprint) else emptyArray())
    ),
    SEARCH(SearchRequestBuildParametersFingerprint),
    TRANSCRIPT(TranscriptEndpointConstructorFingerprint);

    val matchers: List<PatchExecutor.() -> List<DexMethod>>
    var hooks = mutableListOf<(Any) -> Unit>()
    var contextHooks = mutableListOf<(Any) -> Unit>()

    constructor(vararg parentFingerprints: Fingerprint) {
        this.matchers = parentFingerprints.map { { listOf(it.dexMethod) } }
    }

    constructor(vararg parentFingerprints: PatchExecutor.() -> List<DexMethod>) {
        this.matchers = parentFingerprints.toList()
    }
}

val clientContextHookPatch = patch(
    description = "Hooks the context body of the endpoint.",
) {
    dependsOn(VersionCheck)

    val clientInfoField = ::clientInfoField.field
    val messageLiteBuilderField = ::messageLiteBuilderField.field

    val messageLiteBuilderMethod = if (is_21_33_or_greater)
        ::messageLiteBuilderMethod.method else
        ::messageLiteBuilderMethodLegacy.method

//    clientVersionFieldRef = ::clientVersionField.field
    osNameFieldRef = ::osNameField.field
    messageLiteBuilderFieldRef = messageLiteBuilderField
    incognitoFlagFieldRef = ::incognitoFlagField.field
    userInfoFieldRef = ::userInfoField.field
    clientFormFactorFieldRef = runCatching { ::clientFormFactorField.field }.getOrNull()
    browseIdFieldRef = runCatching { ::browseEndpointBrowseIdField.field }.getOrNull()

    Endpoint.entries.forEach { endpoint ->
        endpoint.matchers.forEach { matcher ->
            matcher().forEach { method ->
                method.hookMethod {
                    after {
                        val contextBody = it.thisObject
                            .let { messageLiteBuilderMethod(it) }
                            .let { messageLiteBuilderField.get(it) }

                        if (contextBody != null) {
                            endpoint.contextHooks.forEach { hook ->
                                hook(contextBody)
                            }
                            val clientInfo = clientInfoField.get(contextBody)
                            if (clientInfo != null) {
                                endpoint.hooks.forEach { hook ->
                                    hook(clientInfo)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

lateinit var osNameFieldRef: Field
private lateinit var messageLiteBuilderFieldRef: Field
private lateinit var incognitoFlagFieldRef: Field
private lateinit var userInfoFieldRef: Field

fun addOSNameHook(endPoint: Endpoint, hook: (String?) -> String) {
    endPoint.hooks.add { clientInfo ->
        osNameFieldRef.set(clientInfo, hook(osNameFieldRef.get(clientInfo) as String?))
    }
}

fun addUserIncognitoHook(endPoint: Endpoint, hook: (Boolean) -> Boolean) {
    var toBuilderMethod: java.lang.reflect.Method? = null
    var copyOnWriteMethod: java.lang.reflect.Method? = null
    var buildMethod: java.lang.reflect.Method? = null

    endPoint.contextHooks.add { contextBody ->
        val userInfo = userInfoFieldRef.get(contextBody) ?: return@add
        val current = incognitoFlagFieldRef.getBoolean(userInfo)
        val updated = hook(current)
        if (updated == current) return@add

        val toBuilder = toBuilderMethod ?: messageLiteBuilderFieldRef.type.getMethod("toBuilder").also {
            toBuilderMethod = it
        }
        val copyOnWrite = copyOnWriteMethod ?: messageLiteBuilderFieldRef.declaringClass.getMethod("copyOnWrite").also {
            copyOnWriteMethod = it
        }
        val build = buildMethod ?: messageLiteBuilderFieldRef.declaringClass.getMethod("build").also {
            buildMethod = it
        }

        val builder = toBuilder.invoke(userInfo) ?: return@add
        copyOnWrite.invoke(builder)
        val instance = messageLiteBuilderFieldRef.get(builder) ?: return@add
        incognitoFlagFieldRef.setBoolean(instance, updated)
        userInfoFieldRef.set(contextBody, build.invoke(builder))
    }
}

private var clientFormFactorFieldRef: Field? = null
private var browseIdFieldRef: Field? = null

fun addClientFormFactorHook(endPoint: Endpoint, hook: (Int) -> Int) {
    val ffField = clientFormFactorFieldRef ?: return
    endPoint.hooks.add { clientInfo ->
        val current = ffField.getInt(clientInfo)
        val updated = hook(current)
        if (updated != current) {
            ffField.setInt(clientInfo, updated)
        }
    }
}

fun addBrowseClientFormFactorHook(hook: (Int, String?) -> Int) {
    val ffField = clientFormFactorFieldRef ?: return
    val bField = browseIdFieldRef
    Endpoint.BROWSE.contextHooks.add { contextBody ->
        val clientInfo = runCatching {
            contextBody.javaClass.declaredFields.firstOrNull {
                it.type == ffField.declaringClass
            }?.apply { isAccessible = true }?.get(contextBody)
        }.getOrNull() ?: return@add
        val current = ffField.getInt(clientInfo)
        val browseId = runCatching { bField?.get(contextBody) as? String }.getOrNull()
        val updated = hook(current, browseId)
        if (updated != current) {
            ffField.setInt(clientInfo, updated)
        }
    }
}