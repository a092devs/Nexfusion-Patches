package io.github.a092devs.nexfusion.nexfusion.gboard

import android.content.Context
import android.text.InputFilter
import android.widget.EditText
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.patch
import java.util.concurrent.TimeUnit

// Ported from assc0d3r/GLYPHCHEMY (GPL-3.0).

val GboardSettingsMenu = patch(
    name = "NexFusion settings",
    description = "Adds a NexFusion settings screen inside Gboard to manage clipboard, haptics, and feature toggles.",
    use = false,
) {
    GboardSettingsHook.install(classLoader)
}

val GboardAccessPointsRedesign = patch(
    name = "New toolbar menu",
    description = "Enables the redesigned Gboard access points toolbar menu and panel.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_access_points_menu_redesign" to FlagOverride.forceTrue(),
    )
}

val GboardKeyShapes = patch(
    name = "Key shapes",
    description = "Enables round and borderless keycap style selection.",
    use = false,
) {
    enableGboardRoundedKeysPreference()
    gboardFlagOverrides(
        "more_pill_keys" to FlagOverride.forceTrue(),
        "enable_rounded_keys" to FlagOverride.forceTrue(),
        "belka_rounded_keyboard" to FlagOverride.forceTrue(),
        "belka_ui" to FlagOverride.forceTrue(),
    )
}

val GboardCursorTrackpad = patch(
    name = "Cursor trackpad",
    description = "Move the text cursor in 2D by sliding on the spacebar.",
    use = false,
) {
    gboardFlagOverrides(
        "free_cursor" to FlagOverride.forceTrue(),
        "free_cursor_lock_mode" to FlagOverride.forceTrue(),
        "free_cursor_trackpadlike" to FlagOverride.forceTrue(),
    )
}

val GboardDismissSuggestions = patch(
    name = "Close button on suggestions",
    description = "Adds an X button to dismiss proactive suggestion chips.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_close_proactive_suggestions_access_point" to FlagOverride.forceTrue(),
    )
}

val GboardGrammarChecker = patch(
    name = "Grammar check",
    description = "Enables on-device grammar correction and inline smart predictions.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_grammar_checker" to FlagOverride.forceTrue(),
        "enable_inline_suggestions_on_client_side" to FlagOverride.forceTrue(),
    )
}

val GboardBluetoothMic = patch(
    name = "Bluetooth mic",
    description = "Enables the Bluetooth microphone setting for voice dictation.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_use_bluetooth_setting" to FlagOverride.forceTrue(),
    )
}

val GboardModernHaptics = patch(
    name = "Modern haptics",
    description = "Unlocks modern VibrationEffect haptic primitives by lowering vibration_effect_min_sdk.",
    use = false,
) {
    gboardFlagOverrides(
        "vibration_effect_min_sdk" to FlagOverride.forceLong(1L),
    )
}

val GboardClipboardEnhancements = patch(
    name = "Clipboard enhancements",
    description = "Extends clipboard item retention, removes character truncation, and enables screenshot suggestions.",
    use = false,
) {
    enableGboardScreenshotPreferences()
    gboardFlagOverrides(
        "text_clip_item_char_limit" to FlagOverride.forceLong(100_000L),
        "enable_screenshot_in_clipboard" to FlagOverride.forceTrue(),
        "enable_clipboard_image_suggestion" to FlagOverride.forceTrue(),
    )

    // Extend unpinned clipboard TTL to 365 days across Gboard clipboard manager classes.
    val oneYearMs = TimeUnit.DAYS.toMillis(365L)
    runCatching {
        val ttlMethod = XposedHelpers.findClassIfExists(
            "com.google.android.apps.inputmethod.libs.clipboard.ClipboardContentProvider",
            classLoader,
        )?.declaredMethods?.firstOrNull { m ->
            m.returnType == java.lang.Long.TYPE &&
                m.parameterTypes.size == 1 &&
                m.parameterTypes[0] == Context::class.java
        }
        if (ttlMethod != null) {
            XposedBridge.hookMethod(ttlMethod, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.result = oneYearMs
                }
            })
        }
    }
}

val GboardTopToolbarItemCount = patch(
    name = "Top toolbar item count",
    description = "Increases the number of access point icons shown on the top toolbar.",
    use = false,
) {
    gboardFlagOverrides(
        "config_max_access_points" to FlagOverride.forceLong(8L),
        "config_default_access_points_num_on_bar" to FlagOverride.forceLong(8L),
    )
    runCatching {
        val barCls = classLoader.loadClass("com.google.android.libraries.inputmethod.accesspoint.widget.AccessPointsBar")
        val countMethod = barCls.declaredMethods.firstOrNull {
            it.name == "h" && it.parameterTypes.isEmpty() && it.returnType == java.lang.Integer.TYPE
        }
        if (countMethod != null) {
            XposedBridge.hookMethod(countMethod, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.result = 8
                }
            })
        }
    }
}

val GboardTranslateLimit = patch(
    name = "Remove Translate Limit",
    description = "Removes the 200-character limit for inline translation.",
    use = false,
) {
    runCatching {
        val translateCls = classLoader.loadClass("com.google.android.apps.inputmethod.libs.translate.TranslateKeyboard")
        val editCls = classLoader.loadClass("com.google.android.libraries.inputmethod.widgets.EditTextOnKeyboard")
        val softKbCls = classLoader.loadClass("com.google.android.libraries.inputmethod.widgets.SoftKeyboardView")
        val defCls = classLoader.loadClass("com.google.android.libraries.inputmethod.metadata.KeyboardViewDef")
        translateCls.declaredMethods.filter { m ->
            m.returnType == Void.TYPE &&
                m.parameterTypes.size == 2 &&
                m.parameterTypes[0] == softKbCls &&
                m.parameterTypes[1] == defCls
        }.forEach { method ->
            XposedBridge.hookMethod(method, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val kb = param.thisObject ?: return
                    val editField = translateCls.declaredFields.firstOrNull { it.type == editCls }
                        ?.apply { isAccessible = true } ?: return
                    val editText = editField.get(kb) as? EditText ?: return
                    val filtered = editText.filters?.filterNot { it is InputFilter.LengthFilter }?.toTypedArray()
                        ?: emptyArray()
                    editText.filters = filtered
                }
            })
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion: Gboard TranslateLimit hook skipped" } }
}

val GboardForceIncognito = patch(
    name = "Force incognito mode",
    description = "Forces incognito keyboard mode and disables personalized learning.",
    use = false,
) {
    gboardFlagOverrides(
        "enable_incognito_mode" to FlagOverride.forceTrue(),
        "incognito_mode" to FlagOverride.forceTrue(),
    )
    enableGboardPreferences(
        booleans = mapOf(
            "enable_personalized_learning" to false,
            "enable_sync_user_dictionary" to false,
        ),
    )
}

val GboardDisablePhenotypeSync = patch(
    name = "Disable Phenotype sync",
    description = "Stops Google from changing Gboard feature flags remotely.",
    use = false,
) {
    for (receiverName in listOf(
        "com.google.android.libraries.phenotype.client.stable.PhenotypeUpdateBackgroundBroadcastReceiver",
        "com.google.android.libraries.phenotype.client.stable.AccountRemovedBroadcastReceiver",
    )) {
        runCatching {
            val cls = classLoader.loadClass(receiverName)
            XposedBridge.hookAllMethods(cls, "onReceive", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.result = null
                }
            })
        }
    }
}

val GboardSignatureBypass = patch(
    name = "Bypass signature check",
    description = "Neutralizes Gboard signature verification so modified or Xposed-hooked setups work cleanly.",
    use = false,
) {
    GboardSignatureBypassHook.install(classLoader)
}

val GboardPatches = arrayOf(
    GboardSettingsMenu,
    GboardAccessPointsRedesign,
    GboardKeyShapes,
    GboardCursorTrackpad,
    GboardDismissSuggestions,
    GboardGrammarChecker,
    GboardBluetoothMic,
    GboardModernHaptics,
    GboardClipboardEnhancements,
    GboardTopToolbarItemCount,
    GboardTranslateLimit,
    GboardForceIncognito,
    GboardDisablePhenotypeSync,
    GboardSignatureBypass,
)
