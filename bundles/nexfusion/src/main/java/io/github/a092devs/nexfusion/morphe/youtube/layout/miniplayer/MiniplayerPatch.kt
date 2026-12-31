package io.github.a092devs.nexfusion.morphe.youtube.layout.miniplayer

import android.graphics.Rect
import android.view.MotionEvent
import app.morphe.extension.youtube.patches.MiniplayerPatch as ExtensionMiniplayerPatch
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.shared.seekbarOnDrawFingerprint
import io.github.a092devs.nexfusion.patch

/**
 * Adds options to change the in-app minimized player.
 *
 * Ported from Morphe v1.45.0 miniplayerPatch:
 * Modern miniplayer feature flags, horizontal drag / offscreen behavior and button-listener hooks.
 */
val Miniplayer = patch(
    name = "Miniplayer",
    description = "Adds options to change the in-app minimized player.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_miniplayer_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                ListPreference(
                    "morphe_miniplayer_type",
                    entriesKey = "morphe_miniplayer_type_21_29_entries",
                    entryValuesKey = "morphe_miniplayer_type_21_29_entry_values",
                ),
                SwitchPreference("morphe_miniplayer_restore_session", summary = true),
                SwitchPreference("morphe_miniplayer_hide_title"),
                SwitchPreference("morphe_miniplayer_glass", summary = true),
                SwitchPreference("morphe_miniplayer_disable_rounded_corners"),
                PreferenceCategory(
                    key = "morphe_miniplayer_dragging_category",
                    sorting = Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_miniplayer_disable_drag_and_drop", summary = true),
                        SwitchPreference("morphe_miniplayer_disable_horizontal_drag", summary = true),
                        SwitchPreference("morphe_miniplayer_disable_horizontal_reposition", summary = true),
                    )
                ),
            ),
        ),
    )

    // << Continue watching on startup (PlaybackSessionPatch). >>
    dependsOn(PlaybackSessionHook)

    // << Modern miniplayer feature flag overrides (via the standard flag getter). >>
    insertLiteralOverride(45622882L) { ExtensionMiniplayerPatch.getModernFeatureFlagsActiveOverride(it) }
    insertLiteralOverride(45628823L) { ExtensionMiniplayerPatch.getMiniplayerDoubleTapAction(it) }
    insertLiteralOverride(45657015L) { ExtensionMiniplayerPatch.getMiniplayerOnCloseHandler(it) }
    insertLiteralOverride(45630429L) { ExtensionMiniplayerPatch.getModernMiniplayerOverride(it) }
    insertLiteralOverride(45628752L) { ExtensionMiniplayerPatch.getMiniplayerDragAndDrop(it) }
    insertLiteralOverride(45652224L) { ExtensionMiniplayerPatch.getRoundedCorners(it) }

    // << Horizontal drag and offscreen handling. >>
    runCatching {
        MiniplayerOffscreenRectValidatorFingerprint.hookMethod {
            before { param ->
                if (ExtensionMiniplayerPatch.getHorizontalDrag()) param.result = 0
            }
        }
    }
    runCatching {
        ::MiniplayerOffscreenHandlerMethod.hookMethod {
            before { param ->
                if (ExtensionMiniplayerPatch.getHorizontalDrag()) {
                    param.result = null
                    return@before
                }
                val l = param.args.getOrNull(0) as? Int ?: return@before
                val t = param.args.getOrNull(1) as? Int ?: return@before
                val r = param.args.getOrNull(2) as? Int ?: return@before
                val b = param.args.getOrNull(3) as? Int ?: return@before
                val adjusted = app.morphe.extension.youtube.patches.MinimalMiniplayerPatch
                    .getMiniplayerBounds(l, t, r, b) ?: return@before
                param.args[0] = adjusted.left
                param.args[1] = adjusted.top
                param.args[2] = adjusted.right
                param.args[3] = adjusted.bottom
            }
        }
    }
    runCatching {
        NextGenWatchLayoutOnInterceptTouchEventFingerprint.hookMethod {
            before { param ->
                (param.args.firstOrNull() as? MotionEvent)
                    ?.let { ExtensionMiniplayerPatch.enableOffScreenMiniplayerButtonPressed(it) }
            }
        }
    }
    runCatching {
        ::MiniplayerHorizontalRepositionMethod.hookMethod {
            before { param ->
                val current = param.args.firstOrNull() as? Rect
                val previous = runCatching {
                    ::miniplayerPreviousRectField.field.get(param.thisObject) as? Rect
                }.getOrNull()
                val afterReposition = ExtensionMiniplayerPatch
                    .blockOffscreenMiniplayerHorizontalReposition(current, previous)
                param.args[0] = afterReposition?.let {
                    app.morphe.extension.youtube.patches.MinimalMiniplayerPatch.getMinimalBarBounds(it)
                }
            }
        }
    }

    // Glass minimal miniplayer: cut seekbar progress to the straight bottom edge of the glass.
    runCatching {
        ::seekbarOnDrawFingerprint.hookMethod {
            before { param ->
                val view = param.thisObject as? android.view.View
                val canvas = param.args.firstOrNull() as? android.graphics.Canvas
                if (view != null && canvas != null) {
                    app.morphe.extension.youtube.patches.MinimalMiniplayerPatch.clipSeekbar(view, canvas)
                }
            }
        }
    }
}

