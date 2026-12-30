package io.github.a092devs.nexfusion.morphe.music.layout.miniplayer

import app.morphe.extension.music.patches.MiniplayerTopProgressBarPatch
import app.morphe.extension.shared.Logger
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.patch

private const val WATCH_WHILE_LAYOUT_CLASS =
    "Lcom/google/android/apps/youtube/music/watchpage/ui/WatchWhileLayout;"

private const val TIME_BAR_PLACEMENT_MINIPLAYER = 2

private object WatchWhileLayoutSetPlayerStateFingerprint : Fingerprint(
    definingClass = WATCH_WHILE_LAYOUT_CLASS,
    returnType = "V",
    parameters = listOf("L", "F"),
)

private object MiniplayerTimeBarPlacementFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        methodCall(
            definingClass = "this",
            returnType = "I",
        ),
        methodCall(smali = "Landroid/view/ViewGroup;->removeView(Landroid/view/View;)V"),
        methodCall(smali = "Landroid/view/ViewGroup;->addView(Landroid/view/View;)V"),
    ),
)

private val timeBarPlacementMethod = findMethodDirect {
    MiniplayerTimeBarPlacementFingerprint.instructionMatches.first().instruction.methodRef!!
}

val MiniplayerTopProgressBar = patch(
    name = "Miniplayer top progress bar",
    description = "Adds an option to show the miniplayer progress bar when the miniplayer is at the top of the screen.",
    use = false,
) {
    dependsOn(SettingsHook)

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_miniplayer_top_progress_bar", summary = true)
    )

    runCatching {
        ::timeBarPlacementMethod.hookMethod {
            before { param ->
                val state = param.args.getOrNull(0) as? Enum<*> ?: return@before
                if (MiniplayerTopProgressBarPatch.showProgressBar(state)) {
                    param.result = TIME_BAR_PLACEMENT_MINIPLAYER
                }
            }
        }
    }.onFailure {
        Logger.printInfo { "MiniplayerTopProgressBar: hook failed" + ": " + it.message }
    }
}
