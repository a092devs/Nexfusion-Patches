/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package io.github.a092devs.nexfusion.morphe.youtube.misc.loadvideo

import app.morphe.extension.youtube.patches.LoadVideoPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.youtube.misc.commandrouter.CommandRouterHook
import io.github.a092devs.nexfusion.patch
import java.lang.ref.WeakReference
import java.lang.reflect.Method

// Keep strong references to the interface wrappers because LoadVideoPatch only stores WeakReferences.
@Volatile
private var activePlayerInterface: LoadVideoPatch.PlayerInterface? = null

@Volatile
private var activeInlinePlaybackInterface: LoadVideoPatch.InlinePlaybackInterface? = null

val LoadVideoHook = patch(
    name = "LoadVideoHook",
    description = "Hooks the player so the extension can dismiss it and open videos.",
    use = false,
) {
    dependsOn(CommandRouterHook)

    runCatching {
        val dismissPlayerMethod = ::dismissPlayerInnerMethod.dexMethod.toMethod()
        XposedBridge.hookAllConstructors(
            dismissPlayerMethod.declaringClass,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val instanceRef = WeakReference(param.thisObject ?: return)
                    val iface = LoadVideoPatch.PlayerInterface {
                        instanceRef.get()?.let { dismissPlayerMethod.invoke(it) }
                    }
                    activePlayerInterface = iface
                    LoadVideoPatch.initialize(iface)
                }
            }
        )
    }.onFailure { PatcherLog.info(it) { "NexFusion YouTube: LoadVideoHook player init skipped" } }

    runCatching {
        val blockMethod: Method = BlockInlinePlaybackFingerprint.memberOrNull as? Method
            ?: return@runCatching
        val inlineClass = blockMethod.declaringClass
        val unblockMethod: Method = UnblockInlinePlaybackFingerprint.memberOrNull as? Method
            ?: return@runCatching

        XposedBridge.hookAllConstructors(
            inlineClass,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val instanceRef = WeakReference(param.thisObject ?: return)
                    val iface = object : LoadVideoPatch.InlinePlaybackInterface {
                        override fun patch_blockInlinePlayback(reason: Int) {
                            instanceRef.get()?.let { blockMethod.invoke(it, reason) }
                        }

                        override fun patch_unblockInlinePlayback(reason: Int) {
                            instanceRef.get()?.let { unblockMethod.invoke(it, reason) }
                        }
                    }
                    activeInlinePlaybackInterface = iface
                    LoadVideoPatch.initializeInlinePlayback(iface)
                }
            }
        )
    }.onFailure { PatcherLog.info(it) { "NexFusion YouTube: LoadVideoHook inline playback skipped" } }

    runCatching {
        ::backButtonFinishActivityMethod.dexMethod.hookMethod(XC_MethodReplacement.DO_NOTHING)
    }.onFailure { PatcherLog.info(it) { "NexFusion YouTube: LoadVideoHook back-button finish skipped" } }
}
