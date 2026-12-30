/*
 * Copyright 2026 NexFusion contributors
 */

package io.github.a092devs.nexfusion.morphe.music.misc.sharesheet

import app.morphe.extension.music.patches.OpenSystemShareSheetPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private val networkCheckMethodRef = findMethodDirect {
    ShareEntityServiceEndpointCommandFingerprint.instructionMatches[1].instruction.methodRef!!
}

private val serializedShareEntityFieldRef = findFieldDirect {
    ShareEntityServiceEndpointCommandFingerprint.instructionMatches[3].instruction.fieldRef!!
}

val OpenSystemShareSheet = patch(
    name = "Open system share sheet",
    description = "Adds an option to always open the system share sheet instead of the in-app share sheet.",
    use = false,
) {
    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_open_system_share_sheet", summary = true)
    )

    try {
        val networkCheckMethod = ::networkCheckMethodRef.method
        val serializedField = runCatching { ::serializedShareEntityFieldRef.field }.getOrNull()
        val activeEndpoint = ThreadLocal<Any?>()

        ShareEntityServiceEndpointCommandFingerprint.hookMethod {
            before { param ->
                activeEndpoint.set(param.args.firstOrNull())
            }
            after {
                activeEndpoint.remove()
            }
        }

        ShareEntityServiceEndpointCommandFingerprint.hookMethod(
            scopedHook(networkCheckMethod) {
                after { param ->
                    if (innerDepth != 0) return@after
                    val endpoint = activeEndpoint.get() ?: return@after
                    val connected = (param.result as? Boolean) ?: return@after
                    if (serializedField != null) {
                        runCatching {
                            serializedField.isAccessible = true
                            val current = serializedField.get(endpoint) as? String
                            val updated = OpenSystemShareSheetPatch.getSerializedShareEntity(current, endpoint)
                            if (updated != null && updated != current) {
                                serializedField.set(endpoint, updated)
                            }
                        }
                    }
                    param.result = OpenSystemShareSheetPatch.useInAppShareSheet(connected, endpoint)
                }
            }
        )
    } catch (t: Throwable) {
        PatcherLog.info(t) { "NexFusion YT Music: Open system share sheet hook skipped" }
    }
}
