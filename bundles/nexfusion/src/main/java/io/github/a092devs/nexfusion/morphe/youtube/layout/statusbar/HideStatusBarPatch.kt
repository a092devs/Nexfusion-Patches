package io.github.a092devs.nexfusion.morphe.youtube.layout.statusbar

import android.graphics.Rect
import android.view.View
import app.morphe.extension.youtube.patches.HideStatusBarPatch
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_35_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

private object ShortsPlayerTopInsetPaddingFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(
        methodCall(name = "setPadding"),
        resourceLiteral(ResourceType.ID, "reel_static_header_group"),
        methodCall(name = "setPadding"),
    ),
)

private object DisplayCutoutConstructorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    returnType = "V",
    parameters = listOf("Landroid/graphics/Rect;", "L"),
    filters = listOf(
        string("Null boundingRects")
    )
)

val HideStatusBar = patch(
    name = "Hide status bar",
    description = "Adds an option to hide the system status bar. Swipe down from the top edge to show it for a moment.",
    use = false,
) {
    dependsOn(VersionCheck)

    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_hide_status_bar", summary = true),
        SwitchPreference("morphe_hide_status_bar_avoid_cutout", summary = true),
    )

    io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded(HideStatusBarPatch::class.java)
    if (is_21_35_or_greater) {
        insertLiteralOverride(45400535L, HideStatusBarPatch::useEdgeToEdgeTopBar)
        insertLiteralOverride(45830993L, HideStatusBarPatch::useStatusBarScrollColor)
    }

    runCatching {
        DisplayCutoutConstructorFingerprint.hookMethod {
            before { param ->
                val rect = param.args.getOrNull(0) as? Rect ?: return@before
                HideStatusBarPatch.setDisplayCutoutInsetTop(rect)
            }
        }
    }

    runCatching {
        ShortsPlayerTopInsetPaddingFingerprint.memberOrNull?.let { m ->
            val inHook = ThreadLocal.withInitial { false }
            XposedBridge.hookMethod(
                m,
                scopedHook(DexMethod("Landroid/view/View;->setPadding(IIII)V").toMember()) {
                    before { param ->
                        if (inHook.get() == true) return@before
                        val view = param.thisObject as? View ?: return@before
                        inHook.set(true)
                        try {
                            HideStatusBarPatch.setShortsPlayerPadding(
                                view,
                                param.args[0] as Int,
                                param.args[1] as Int,
                                param.args[2] as Int,
                                param.args[3] as Int,
                            )
                            param.result = null
                        } finally {
                            inHook.set(false)
                        }
                    }
                },
            )
        }
    }
}

