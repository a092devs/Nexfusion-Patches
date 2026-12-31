package io.github.a092devs.nexfusion.morphe.youtube.misc.navigation

import app.morphe.extension.youtube.shared.NavigationBar
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.anyInstruction
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.CopyOnWriteArrayList

internal object BrowseFragmentOnCreateViewFingerprint : Fingerprint(
    returnType = "Landroid/view/View;",
    parameters = listOf(
        "Landroid/view/LayoutInflater;",
        "Landroid/view/ViewGroup;",
        "Landroid/os/Bundle;",
    ),
    filters = listOf(
        string("Browse Fragment was given a navigation endpoint without browse data."),
    ),
)

internal val endpointField = findFieldDirect {
    val method = BrowseFragmentOnCreateViewFingerprint()
    val strIdx = method.instructions.indexOfFirst {
        it.string == "Browse Fragment was given a navigation endpoint without browse data."
    }
    val browseCls = method.declaredClass!!.descriptor
    method.instructions.take(strIdx).last {
        it.opcode == Opcode.IGET_OBJECT.opCode && it.fieldRef?.declaredClass?.descriptor == browseCls
    }.fieldRef!!
}

internal val browserIdMethod = findMethodDirect {
    val method = BrowseFragmentOnCreateViewFingerprint()
    val strIdx = method.instructions.indexOfFirst {
        it.string == "Browse Fragment was given a navigation endpoint without browse data."
    }
    val epField = endpointField()
    val epIdx = method.instructions.take(strIdx).indexOfLast { it.fieldRef?.descriptor == epField.descriptor }
    val browseDataExtensionField = method.instructions.drop(epIdx + 1)
        .first { it.opcode == Opcode.SGET_OBJECT.opCode }
        .fieldRef!!

    Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
        returnType = "Ljava/lang/String;",
        parameters = listOf(epField.type.descriptor),
        filters = listOf(
            fieldAccess(opcode = Opcode.SGET_OBJECT, reference = browseDataExtensionField),
            fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Ljava/lang/String;"),
            anyInstruction(
                opcode(Opcode.RETURN_OBJECT),
                opcode(Opcode.GOTO),
                location = MatchAfterImmediately(),
            ),
        ),
    ).matchAll().firstOrNull()?.method ?: method
}

internal val browseFragmentTargetMethod = findMethodDirect {
    val browseCls = BrowseFragmentOnCreateViewFingerprint().declaredClass!!.name
    val epField = endpointField()
    findMethod {
        matcher {
            declaredClass = browseCls
            returnType = "void"
            paramTypes(epField.typeName)
            usingFields {
                add {
                    declaredClass = browseCls
                    type = epField.typeName
                }
            }
        }
    }.single()
}

internal object SearchResultsFragmentOnCreateViewFingerprint : Fingerprint(
    returnType = "Landroid/view/View;",
    parameters = listOf(
        "Landroid/view/LayoutInflater;",
        "Landroid/view/ViewGroup;",
        "Landroid/os/Bundle;",
    ),
    filters = listOf(
        string("search_cache_key"),
    ),
)

private val browseIdHooks = CopyOnWriteArrayList<(String?) -> Unit>()
private val browsePageHooks = CopyOnWriteArrayList<(NavigationBar.BrowsePage?, String?) -> Unit>()
private val searchResultsHooks = CopyOnWriteArrayList<() -> Unit>()

fun addBrowseIdHook(hook: (String?) -> Unit) {
    browseIdHooks += hook
}

fun addBrowsePageHook(hook: (NavigationBar.BrowsePage?, String?) -> Unit) {
    browsePageHooks += hook
}

fun addSearchResultsHook(hook: () -> Unit) {
    searchResultsHooks += hook
}

internal val browseIdHookPatch = patch {
    runCatching {
        val getBrowseId = ::browserIdMethod.method
        val epField = ::endpointField.field
        val pageProxies = Collections.synchronizedMap(WeakHashMap<Any, NavigationBar.BrowsePage>())
        fun browsePageFor(fragment: Any): NavigationBar.BrowsePage =
            pageProxies.getOrPut(fragment) {
                object : NavigationBar.BrowsePage {
                    override fun patch_getBrowseId(): String? =
                        runCatching { getBrowseId.invoke(null, epField.get(fragment)) as String? }.getOrNull()

                    override fun patch_showBrowseId() {
                        val id = patch_getBrowseId()
                        browsePageHooks.forEach { hook -> hook(this, id) }
                    }
                }
            }
        if (getBrowseId.parameterTypes.size == 1) {
            ::browseFragmentTargetMethod.hookMethod {
                after {
                    val browseId = getBrowseId.invoke(null, it.args[0]) as String?
                    browseIdHooks.forEach { hook -> hook(browseId) }
                    val fragment = it.thisObject
                    val page = if (fragment != null) browsePageFor(fragment) else null
                    browsePageHooks.forEach { hook -> hook(page, browseId) }
                }
            }
            BrowseFragmentOnCreateViewFingerprint.hookMethod {
                after {
                    val fragment = it.thisObject ?: return@after
                    val page = browsePageFor(fragment)
                    val browseId = page.patch_getBrowseId()
                    browsePageHooks.forEach { hook -> hook(page, browseId) }
                }
            }
        }
    }
    runCatching {
        SearchResultsFragmentOnCreateViewFingerprint.hookMethod {
            before { searchResultsHooks.forEach { hook -> hook() } }
        }
    }
}
