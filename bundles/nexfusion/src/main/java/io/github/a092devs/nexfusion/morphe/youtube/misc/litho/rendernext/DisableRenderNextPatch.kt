package io.github.a092devs.nexfusion.morphe.youtube.misc.litho.rendernext

import app.morphe.extension.youtube.patches.DisableRenderNextPatch as ExtensionDisableRenderNextPatch
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_29_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_47_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_35_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_42_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_49_or_greater
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

val disableRenderNextPatch = patch(
    description = "Disables RenderNext, so the app is always rendered with Litho.",
) {

    dependsOn(VersionCheck)

    // Do not provide ElementsServices to the section list, required to convert Litho components.
    // 21.49+ never provides ElementsServices to the section list.
    if (!is_21_49_or_greater) {
        insertLiteralOverride(45661418L)
    }

    // Do not present elements with RenderNext, even if the server enables it.
    // On 21.42+, keep CSS-styled elements as RenderNext so Shorts doesn't crash,
    // while returning an empty element for all other elements so LithoFilter/AdsFilter sees them.
    if (!is_21_42_or_greater) {
        RenderNextEnablementCheckFingerprint.hookMethod(XC_MethodReplacement.returnConstant(false))
    } else {
        runCatching {
            val checkMethod = RenderNextEnablementCheckFingerprint.method
            val checksBytes = checkMethod.parameterTypes.firstOrNull() == ByteArray::class.java
            if (checksBytes) {
                RenderNextEnablementCheckFingerprint.hookMethod {
                    before { param ->
                        val bytes = param.args.firstOrNull() as? ByteArray ?: return@before
                        param.args[0] = ExtensionDisableRenderNextPatch.getRenderNextCheckElement(bytes)
                    }
                }
            } else {
                val readerHook = scopedHook(::renderNextProtoReaderMethod.method) {
                    before { param ->
                        val bytes = param.args.getOrNull(0) as? ByteArray ?: return@before
                        val off = param.args.getOrNull(1) as? Int ?: 0
                        val len = param.args.getOrNull(2) as? Int ?: bytes.size
                        val slice = if (off == 0 && len == bytes.size) {
                            bytes
                        } else if (off >= 0 && len >= 0 && off + len <= bytes.size) {
                            bytes.copyOfRange(off, off + len)
                        } else {
                            bytes
                        }
                        val filtered = ExtensionDisableRenderNextPatch.getRenderNextCheckElement(slice) ?: return@before
                        if (filtered !== slice) {
                            param.args[0] = filtered
                            if (param.args.size >= 3 && param.args[1] is Int && param.args[2] is Int) {
                                param.args[1] = 0
                                param.args[2] = filtered.size
                            }
                        }
                    }
                }
                ::renderNextEnablementCheckCallers.dexMethodList.forEach { caller ->
                    caller.hookMethod(readerHook)
                }
            }
        }
    }

    // Mutating the shared RenderNextConfigField on the config object causes Shorts to crash on
    // YouTube 21.47+ (ClassPropertiesConverter.nativeResolveStyle: FlexDirection must have an
    // identifier value). RenderNextEnablementCheckFingerprint + RenderNextTemplateCheckFingerprint
    // already disable RenderNext without mutating the shared config object.

    if (is_20_29_or_greater && !is_21_42_or_greater) {
        // Do not convert Litho components to RenderNext.
        // Skipped on 21.42+ where hooking RenderNextTemplateCheckFingerprint causes Shorts to crash
        // (ClassPropertiesConverter.nativeResolveStyle: FlexDirection must have an identifier value).
        RenderNextTemplateCheckFingerprint.hookMethod(XC_MethodReplacement.returnConstant(false))
    }

    if (is_21_35_or_greater) {
        // Do not open the Home with the page fragment, which renders the whole page with RenderNext.
        runCatching {
            PageFragmentRouteFingerprint.hookMethod(scopedHook(::pageFragmentRouteFlagMethod.method) {
                before {
                    if (it.args.firstOrNull() == 1073830434) {
                        it.result = false
                    }
                }
            })
        }
    }

    if (is_20_47_or_greater) {
        // TOD Safeguard: always present elements with Litho, even if they are RenderNext elements.
    }
}
