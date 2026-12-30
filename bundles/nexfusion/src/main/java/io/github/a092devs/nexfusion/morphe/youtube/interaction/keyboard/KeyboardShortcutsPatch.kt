package io.github.a092devs.nexfusion.morphe.youtube.interaction.keyboard

import android.app.Activity
import android.view.KeyEvent
import app.morphe.extension.youtube.patches.keyboard.KeyboardShortcutsPatch
import app.morphe.extension.youtube.patches.keyboard.PlayerControlsHider
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object PlayerControlsShowFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Z"),
    filters = listOf(
        literal(45675069L),
        fieldAccess(opcode = Opcode.IGET, definingClass = "this", type = "I"),
        literal(1, location = MatchAfterWithin(3)),
        fieldAccess(
            opcode = Opcode.IPUT,
            definingClass = "this",
            type = "I",
            location = MatchAfterWithin(5)
        )
    )
)

private object PlayerControlsHideFingerprint : Fingerprint(
    classFingerprint = PlayerControlsShowFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IPUT, definingClass = "this", type = "I")
    )
)

private val controlsShowingField = findFieldDirect {
    PlayerControlsShowFingerprint.instructionMatches.last().instruction.fieldRef!!
}

private object MainActivityDispatchKeyEventFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/app/watchwhile/MainActivity;",
    name = "dispatchKeyEvent",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf("Landroid/view/KeyEvent;"),
)

val KeyboardShortcuts = patch(
    name = "Keyboard shortcuts",
    description = "Adds options to control the player from a hardware keyboard.",
    use = false,
) {
    PreferenceScreen.GENERAL.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_keyboard_shortcuts_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_keyboard_shortcuts", summary = true),
                SwitchPreference("morphe_keyboard_shortcut_play_pause"),
                SwitchPreference("morphe_keyboard_shortcut_hold_speed", summary = true),
                SwitchPreference("morphe_keyboard_shortcut_seek"),
                ListPreference("morphe_keyboard_shortcut_seek_length"),
                SwitchPreference("morphe_keyboard_shortcut_speed", summary = true),
                SwitchPreference("morphe_keyboard_shortcut_step", summary = true),
                SwitchPreference("morphe_keyboard_shortcut_start_end"),
                SwitchPreference("morphe_keyboard_shortcut_percentage", summary = true),
                SwitchPreference("morphe_keyboard_shortcut_volume", summary = true),
                SwitchPreference("morphe_keyboard_shortcut_mute", summary = true),
                SwitchPreference("morphe_keyboard_shortcut_fullscreen"),
                SwitchPreference("morphe_keyboard_shortcut_miniplayer", summary = true),
                SwitchPreference("morphe_keyboard_shortcut_next_previous", summary = true),
                SwitchPreference("morphe_keyboard_shortcut_search"),
                SwitchPreference("morphe_keyboard_shortcut_refresh", summary = true),
                SwitchPreference("morphe_keyboard_shortcuts_show_list", summary = true),
                SwitchPreference("morphe_keyboard_shortcuts_hide_controls", summary = true),
            ),
        ),
    )

    runCatching {
        val showingField = ::controlsShowingField.field.apply { isAccessible = true }
        val hideMethod = runCatching { PlayerControlsHideFingerprint.method.apply { isAccessible = true } }.getOrNull()
        PlayerControlsShowFingerprint.hookMethod {
            before { param ->
                val instance = param.thisObject ?: return@before
                val proxy = PlayerControlsHider.PlayerControls {
                    hideMethod?.invoke(instance)
                }
                if (PlayerControlsHider.preventShowingControls(proxy)) {
                    param.result = null
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "KeyboardShortcuts: PlayerControlsShow hook skipped" } }

    runCatching {
        MainActivityDispatchKeyEventFingerprint.hookMethod {
            before { param ->
                val activity = param.thisObject as? Activity ?: return@before
                val event = param.args.getOrNull(0) as? KeyEvent ?: return@before
                if (KeyboardShortcutsPatch.handleKeyEvent(activity, event)) {
                    param.result = true
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "KeyboardShortcuts: dispatchKeyEvent hook skipped" } }
}
