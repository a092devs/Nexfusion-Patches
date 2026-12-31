package io.github.a092devs.nexfusion.morphe.music.layout.uploaddate

import android.view.View
import android.view.ViewGroup
import app.morphe.extension.music.patches.components.UploadDateMenuFilter
import app.morphe.extension.music.patches.uploaddate.ShowUploadDatePatch
import app.morphe.extension.music.patches.uploaddate.UploadDateView
import app.morphe.extension.shared.Logger
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.music.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.music.video.information.MusicVideoInformation
import io.github.a092devs.nexfusion.morphe.music.video.information.musicVideoIdHooks
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableStringOverride
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.textComponentPatch
import io.github.a092devs.nexfusion.patch

private const val UPLOAD_DATE_TAG = "morphe_music_upload_date_view"

val ShowUploadDate = patch(
    name = "Show upload date",
    description = "Adds an option to show the upload date of songs and videos under the artist, in the player and in the song menu.",
    use = false,
) {
    dependsOn(
        SettingsHook,
        MusicVideoInformation,
        textComponentPatch,
        LithoFilter,
    )

    PreferenceScreen.PLAYER.addPreferences(
        ListPreference(
            "morphe_music_upload_date",
            titleKey = "morphe_music_show_upload_date_title",
            tag = app.morphe.extension.shared.settings.preference.ExplainedListPreference::class.java,
        ),
    )

    addLithoFilter(UploadDateMenuFilter())

    hookSpannableStringOverride { ctx, text ->
        ShowUploadDatePatch.onLithoTextLoaded(ctx, text)
    }

    musicVideoIdHooks.add { videoId ->
        ShowUploadDatePatch.onPlayerSongBound(videoId)
    }

    runCatching {
        val watchWhileClass = runCatching {
            classLoader.loadClass("com.google.android.apps.youtube.music.watchpage.ui.WatchWhileLayout")
        }.getOrNull() ?: return@runCatching

        val onFinish = watchWhileClass.getDeclaredMethod("onFinishInflate")
        XposedBridge.hookMethod(onFinish, object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val root = param.thisObject as? ViewGroup ?: return
                if (root.findViewWithTag<UploadDateView>(UPLOAD_DATE_TAG) != null) return
                runCatching {
                    val res = root.resources
                    val pkg = root.context.packageName
                    val containerId = res.getIdentifier("title_and_artist_container", "id", pkg)
                        .takeIf { it != 0 }
                        ?: res.getIdentifier("current_song_view", "id", pkg)
                    val artistId = res.getIdentifier("artist", "id", pkg)
                    if (containerId == 0 || artistId == 0) return@runCatching
                    val container = root.findViewById<ViewGroup>(containerId) ?: return@runCatching
                    var artistRow: View? = root.findViewById(artistId) ?: return@runCatching
                    while (artistRow != null && artistRow.parent !== container) {
                        artistRow = artistRow.parent as? View
                    }
                    if (artistRow == null) return@runCatching
                    val idx = container.indexOfChild(artistRow)
                    if (idx < 0) return@runCatching
                    val view = UploadDateView(root.context, null).apply {
                        tag = UPLOAD_DATE_TAG
                        visibility = View.GONE
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        )
                    }
                    container.addView(view, idx + 1)
                }.onFailure {
                    Logger.printDebug { "ShowUploadDate: failed to attach view: ${it.message}" }
                }
            }
        })
    }.onFailure {
        Logger.printException({ "ShowUploadDate: hook failed" }, it)
    }
}
