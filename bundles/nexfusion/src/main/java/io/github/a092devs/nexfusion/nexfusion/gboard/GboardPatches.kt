// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.content.Context
import io.github.a092devs.nexfusion.patch

/**
 * Single unified Gboard patch entry (matches Instagram / WhatsApp / Telegram pattern).
 *
 * Inside NexFusion Manager, users toggle ONE switch ("NexFusion").
 * Inside Gboard's own Settings screen, users see a single "NexFusion" menu to enable tweaks.
 */
private fun seedOptInPrefs(context: Context) {
    runCatching {
        val sp = context.getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE)
        val editor = sp.edit()
        var changed = false

        fun setIfNeeded(key: String, value: Boolean) {
            if (!sp.contains(key) || !sp.getBoolean(key, !value)) {
                editor.putBoolean(key, value)
                changed = true
            }
        }
        fun setStringIfNeeded(key: String, value: String) {
            if (sp.getString(key, null) != value) {
                editor.putString(key, value)
                changed = true
            }
        }

        if (GboardPrefs.isEnabled(context, "ai_writing_tools", true)) {
            setIfNeeded("pref_key_writing_tools_opt_in", true)
            setIfNeeded("pref_key_writing_tools_screen_context_opt_in", true)
            setIfNeeded("pref_key_writing_tools_screen_context_opt_in_v1", true)
            setIfNeeded("pref_ai_writing_tools_enabled", true)
            setIfNeeded("pref_ai_writing_tools_all_keyboards_enabled", true)
            setIfNeeded("pref_backend_force_server_v2", true)
            setIfNeeded("pref_v2_force_disabled_v1", true)
            setIfNeeded("pref_key_writing_tools_enable_pi_override", false)
            setIfNeeded("setting_writing_tools_pi_override", false)
            setIfNeeded("pref_key_ai_writing_tools_v2_enabled", true)
            setIfNeeded("pref_ai_writing_tools_v2_enabled", true)
            setStringIfNeeded("pref_ai_writing_tools_backend_type", "GBOARD_SERVER")
        }
        if (GboardPrefs.isEnabled(context, "rambler_voice_typing", true)) {
            setIfNeeded("enable_jetson", true)
            setIfNeeded("pref_key_auto_punctuation", true)
            setIfNeeded("pref_key_enable_auto_punctuation", true)
            setIfNeeded("pref_key_use_google_voice_typing", true)
            setIfNeeded("pref_advanced_voice_typing_enabled", true)
            setIfNeeded("voice_donation_opt_out", true)
            setIfNeeded("has_shown_voice_donation_promo", true)
            setIfNeeded("pref_key_always_show_agentic_dictation_promo_banner", false)
        }
        if (GboardPrefs.isEnabled(context, "extended_clipboard", true)) {
            setIfNeeded("enable_screenshot_in_clipboard", true)
            setIfNeeded("clipboard_screenshot_enabled_at_least_once", true)
            setIfNeeded("should_auto_enable_enable_screenshot_in_clipboard", true)
            setIfNeeded("enable_clipboard_image_suggestion", true)
            setIfNeeded("enable_screenshot_chip", true)
            setIfNeeded("enable_clipboard_recent_screenshot", true)
            setIfNeeded("pref_key_enable_clipboard_suggestion", true)
            setIfNeeded("enable_auto_paste_chips", true)
        }
        if (GboardPrefs.isEnabled(context, "magic_emoji", true)) {
            setIfNeeded("enable_emojify", true)
        }
        if (GboardPrefs.isEnabled(context, "key_shape_selection", true)) {
            setIfNeeded("enable_rounded_keys", true)
            setIfNeeded("belka_rounded_keyboard", true)
            setIfNeeded("more_pill_keys", true)
        }
        if (GboardPrefs.isEnabled(context, "incognito_toggle", true)) {
            setIfNeeded("enable_incognito_mode_entry_point", true)
            setIfNeeded("allow_incognito_mode_switch", true)
        }
        if (GboardPrefs.isEnabled(context, "cursor_trackpad", false)) {
            setIfNeeded("pref_key_enable_scrub_move", true)
        }

        if (changed) editor.apply()
    }
}

val GboardUnifiedPatch = patch(
    name = "NexFusion",
    description = "Adds a NexFusion settings menu inside Gboard to enable keyboard tweaks.",
    use = true,
) {
    val ctx = appContext
    val sp = ctx.getSharedPreferences("nexfusion_gboard_prefs", Context.MODE_PRIVATE)
    if (io.github.a092devs.nexfusion.nexfusion.common.SafeModeGuard.isSafeMode("gboard")) {
        return@patch
    }
    io.github.a092devs.nexfusion.nexfusion.common.SafeModeGuard.attach(
        context = ctx,
        namespace = "gboard",
        appPrefs = sp,
    ) {}

    // 1. Seed one-time opt-in preferences so AI Writing Tools, Rambler & Clipboard appear enabled
    //    without hooking SharedPreferencesImpl globally (keeps Google Translate unaffected).
    seedOptInPrefs(ctx)
    if (android.os.Build.VERSION.SDK_INT >= 24) {
        runCatching {
            ctx.createDeviceProtectedStorageContext()?.let(::seedOptInPrefs)
        }
    }

    // 2. Inject single "NexFusion" entry inside Gboard's Settings menu.
    GboardSettingsHook.install(classLoader)

    // 3. Register active Phenotype feature flags from user prefs.
    GboardFlagEngine.register(this, GboardPrefs.activeFlags(ctx))

    // 4. Install AI Writing Tools INTENT_AUTO_FIX gate & readiness tags.
    if (GboardPrefs.isEnabled(ctx, "ai_writing_tools", true)) {
        GboardWritingToolsHook.install(this)
    }

    // 5. Install clean anchored runtime hooks per user preference.
    if (GboardPrefs.isEnabled(ctx, "remove_translate_limit", true)) {
        GboardRuntimeHooks.installRemoveTranslateLimit(classLoader)
    }
    if (GboardPrefs.isEnabled(ctx, "extended_clipboard", true)) {
        GboardRuntimeHooks.installExtendedClipboardRetention(this)
    }
    if (GboardPrefs.isEnabled(ctx, "clean_clipboard_links", true)) {
        GboardRuntimeHooks.installCleanClipboardLinks(classLoader)
    }
    if (GboardPrefs.isEnabled(ctx, "amoled_dark", false)) {
        GboardRuntimeHooks.installAmoledDark(classLoader)
    }
    if (GboardPrefs.isEnabled(ctx, "zero_bottom_inset", false)) {
        GboardRuntimeHooks.installZeroBottomInset(classLoader)
    }

    // 6. Install productivity & visual effects runtime modules.
    GboardCalculator.install(classLoader)
    GboardTextShortcuts.install(classLoader)
    GboardTypingStats.install(classLoader)
    GboardEffects.install(classLoader)
}

private val gboardCoreInstalled = java.util.concurrent.atomic.AtomicBoolean(false)

private fun ensureGboardCore(patchExecutor: io.github.a092devs.nexfusion.PatchExecutor) {
    val ctx = patchExecutor.appContext
    val classLoader = patchExecutor.classLoader
    val sp = ctx.getSharedPreferences("nexfusion_gboard_prefs", Context.MODE_PRIVATE)
    if (io.github.a092devs.nexfusion.nexfusion.common.SafeModeGuard.isSafeMode("gboard")) return
    io.github.a092devs.nexfusion.nexfusion.common.SafeModeGuard.attach(
        context = ctx,
        namespace = "gboard",
        appPrefs = sp,
    ) {}
    if (!gboardCoreInstalled.compareAndSet(false, true)) return

    seedOptInPrefs(ctx)
    if (android.os.Build.VERSION.SDK_INT >= 24) {
        runCatching {
            ctx.createDeviceProtectedStorageContext()?.let(::seedOptInPrefs)
        }
    }
    GboardSettingsHook.install(classLoader)
    GboardFlagEngine.register(patchExecutor, GboardPrefs.activeFlags(ctx))
    GboardCalculator.install(classLoader)
    GboardTextShortcuts.install(classLoader)
    GboardTypingStats.install(classLoader)
    GboardEffects.install(classLoader)
}

private fun gboardTogglePatch(spec: GboardPrefs.ToggleSpec) = patch(
    name = spec.title,
    description = spec.summary,
    use = false,
) {
    ensureGboardCore(this)
    if (io.github.a092devs.nexfusion.nexfusion.common.SafeModeGuard.isSafeMode("gboard")) return@patch
    val ctx = appContext
    when (spec.key) {
        "ai_writing_tools" -> GboardWritingToolsHook.install(this)
        "remove_translate_limit" -> GboardRuntimeHooks.installRemoveTranslateLimit(classLoader)
        "extended_clipboard" -> GboardRuntimeHooks.installExtendedClipboardRetention(this)
        "clean_clipboard_links" -> GboardRuntimeHooks.installCleanClipboardLinks(classLoader)
        "amoled_dark" -> GboardRuntimeHooks.installAmoledDark(classLoader)
        "zero_bottom_inset" -> GboardRuntimeHooks.installZeroBottomInset(classLoader)
    }
    if (spec.flags.isNotEmpty()) {
        GboardFlagEngine.register(this, spec.flags)
    }
}

val GboardPatches = arrayOf(GboardUnifiedPatch)
