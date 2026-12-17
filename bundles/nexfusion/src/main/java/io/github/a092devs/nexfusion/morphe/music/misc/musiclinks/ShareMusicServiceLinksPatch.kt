package io.github.a092devs.nexfusion.morphe.music.misc.musiclinks

import android.content.Intent
import app.morphe.extension.music.patches.musiclinks.ShareMusicServiceLinksPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.patch

val ShareMusicServiceLinks = patch(
    name = "Share links of other music services",
    description = "Adds a button to the system share sheet of songs that copies the Spotify, " +
        "Apple Music, Deezer or TIDAL link of the song. The title and artist are sent to Apple Music or Deezer " +
        "to find their link, and to ListenBrainz to find the Spotify link.",
    use = false,
) {
    runCatching {
        XposedBridge.hookAllMethods(
            Intent::class.java,
            "createChooser",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val chooser = param.result as? Intent ?: return
                    ShareMusicServiceLinksPatch.addShareButton(chooser)
                }
            },
        )
    }.onFailure {
        PatcherLog.info(it) { "ShareMusicServiceLinks: Intent.createChooser hook skipped" }
    }
}
