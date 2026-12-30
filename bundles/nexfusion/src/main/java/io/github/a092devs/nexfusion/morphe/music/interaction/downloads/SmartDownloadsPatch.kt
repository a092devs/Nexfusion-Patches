package io.github.a092devs.nexfusion.morphe.music.interaction.downloads

import android.media.MediaMetadata
import android.view.Menu
import app.morphe.extension.music.patches.smartdownloads.SmartDownloadsPatch
import app.morphe.extension.music.patches.smartdownloads.SmartDownloadsToolbarButton
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.video.information.musicVideoTimeHooks
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch

private object MusicRemoveOfflineTrackFingerprint : Fingerprint(
    returnType = "L",
    parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;"),
    filters = listOf(string("Couldn't delete single track through orchestration: %s")),
)

private object MusicRemoveOfflineTrackConstructorFingerprint : Fingerprint(
    classFingerprint = MusicRemoveOfflineTrackFingerprint,
    name = "<init>",
    filters = listOf(opcode(Opcode.RETURN_VOID)),
)

private object SmartDownloadsMenuFingerprint : Fingerprint(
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

val SmartDownloads = patch(
    name = "Smart downloads",
    description = "Adds smart downloads toolbar and metadata tracking.",
    use = false,
) {
    setExtensionIsPatchIncluded(SmartDownloadsPatch::class.java)

    musicVideoTimeHooks.add { time ->
        SmartDownloadsPatch.onVideoTimeUpdate(time)
    }

    runCatching {
        SmartDownloadsMenuFingerprint.hookMethod {
            after { param ->
                val menu = param.args.getOrNull(0) as? Menu ?: return@after
                SmartDownloadsToolbarButton.showToolbarButton(menu)
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM SmartDownloads: toolbar hook skipped" } }

    runCatching {
        val removeMethod = MusicRemoveOfflineTrackFingerprint.method.apply { isAccessible = true }
        MusicRemoveOfflineTrackConstructorFingerprint.hookMethod {
            after { param ->
                val receiver = param.thisObject ?: return@after
                SmartDownloadsPatch.setTrackRemover(
                    SmartDownloadsPatch.TrackRemover { videoId, syncIds ->
                        removeMethod.invoke(receiver, videoId, syncIds)
                    }
                )
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM SmartDownloads: TrackRemover hook skipped" } }

    runCatching {
        android.media.session.MediaSession::class.java.getMethod(
            "setMetadata",
            MediaMetadata::class.java,
        ).hookMethod {
            before { param ->
                val meta = param.args.getOrNull(0) as? MediaMetadata ?: return@before
                SmartDownloadsPatch.onSetMetadata(meta)
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM SmartDownloads: setMetadata hook skipped" } }
}
