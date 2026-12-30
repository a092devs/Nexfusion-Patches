package io.github.a092devs.nexfusion.morphe.music.interaction.askmusic

import android.view.Menu
import app.morphe.extension.music.patches.askmusic.AskMusicPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.patch

private object MusicActivityOnCreateOptionsMenuFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/music/activities/MusicActivity;",
    name = "onCreateOptionsMenu",
    returnType = "Z",
    parameters = listOf("Landroid/view/Menu;"),
    filters = listOf(
        resourceLiteral(ResourceType.MENU, "main_menu"),
        methodCall(smali = "Landroid/view/MenuInflater;->inflate(ILandroid/view/Menu;)V"),
        resourceLiteral(ResourceType.ID, "action_search"),
    ),
)

val AskMusic = patch(
    name = "Ask Music",
    description = "Adds a button to the toolbar that opens a chat with an AI of your choice.",
    use = false,
) {
    runCatching {
        MusicActivityOnCreateOptionsMenuFingerprint.hookMethod {
            after { param ->
                val menu = param.args.getOrNull(0) as? Menu ?: return@after
                AskMusicPatch.showToolbarButton(menu)
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM AskMusic: showToolbarButton skipped" } }
}
