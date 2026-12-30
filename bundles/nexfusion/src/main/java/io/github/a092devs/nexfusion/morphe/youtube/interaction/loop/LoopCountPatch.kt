package io.github.a092devs.nexfusion.morphe.youtube.interaction.loop

import app.morphe.extension.youtube.patches.LoopCountPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.createProxy
import io.github.a092devs.nexfusion.invokeOriginalMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object LoopVideoMenuItemKeyFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
    filters = listOf(
        string("menu_item_single_video_playback_loop"),
        opcode(Opcode.RETURN_OBJECT, location = MatchAfterImmediately()),
    ),
)

private val BottomSheetMenuCloseMethod = findMethodDirect {
    val parent = Fingerprint(
        parameters = listOf("Landroid/os/Bundle;"),
        filters = listOf(
            string("BaseBottomSheetDialogFragment.peekHeightEnabled"),
            string("BaseBottomSheetDialogFragment.largeFormWidthDp"),
        ),
    )
    Fingerprint(
        classFingerprint = parent,
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf(),
        filters = listOf(
            fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Landroid/view/ViewGroup;"),
            methodCall(opcode = Opcode.INVOKE_VIRTUAL, smali = "Landroid/view/ViewGroup;->post(Ljava/lang/Runnable;)Z"),
        ),
    )()
}

val LoopCount = patch(
    name = "Loop count",
    description = "Adds a player settings menu item to choose how many times the app loops a video.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_loop_count_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_loop_count", summary = true),
                SwitchPreference("morphe_loop_count_playlists", summary = true),
                NonInteractivePreference(
                    key = "morphe_loop_count_clear",
                    summaryKey = null,
                    tag = app.morphe.extension.youtube.settings.preference.LoopCountClearPreference::class.java,
                    selectable = true,
                ),
            ),
        ),
    )

    setExtensionIsPatchIncluded(LoopCountPatch::class.java)

    runCatching {
        LoopVideoMenuItemKeyFingerprint.hookMethod {
            before { LoopCountPatch.loopVideoMenuItemCreated() }
        }
    }.onFailure { PatcherLog.info(it) { "LoopCount: LoopVideoMenuItemKey hook skipped" } }

    runCatching {
        ::BottomSheetMenuCloseMethod.hookMethod {
            before { param ->
                val inst = param.thisObject ?: return@before
                val proxy = inst.createProxy { _ ->
                    LoopCountPatch.BottomSheetMenu {
                        runCatching { param.invokeOriginalMethod() }
                    }
                }
                if (!LoopCountPatch.closeMenu(proxy)) {
                    param.result = null
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "LoopCount: BottomSheetMenuClose hook skipped" } }
}
