package io.github.a092devs.nexfusion.morphe.music.layout.viewcount

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import app.morphe.extension.music.patches.PlayerViewCountPatch
import app.morphe.extension.music.patches.PlayerViewCountView
import app.morphe.extension.shared.Logger
import app.morphe.extension.shared.ResourceType
import app.morphe.extension.shared.ResourceUtils
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.music.video.information.MusicVideoInformation
import io.github.a092devs.nexfusion.morphe.music.video.information.musicVideoIdHooks
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.patch

private const val VIEW_COUNT_VIEW_TAG = "morphe_player_view_count_view"

val PlayerViewCount = patch(
    name = "Player view count",
    description = "Adds an option to show the view count of the song or video before the like button of the player.",
    use = false,
) {
    dependsOn(
        SettingsHook,
        MusicVideoInformation,
    )

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_player_view_count", summary = true),
    )

    musicVideoIdHooks.add { PlayerViewCountPatch.newVideoLoaded(it) }

    runCatching {
        val watchWhileId by lazy { ResourceUtils.getIdentifier(ResourceType.LAYOUT, "watch_while_layout") }
        val watchWhilePlayerId by lazy { ResourceUtils.getIdentifier(ResourceType.LAYOUT, "watch_while_layout_player") }
        val actionBarId by lazy { ResourceUtils.getIdentifier(ResourceType.ID, "video_action_bar") }

        fun maybeInject(root: View?) {
            if (root !is ViewGroup || actionBarId == 0) return
            val actionBar = root.findViewById<View>(actionBarId) ?: return
            val parent = actionBar.parent as? ViewGroup ?: return
            if (parent.findViewWithTag<View>(VIEW_COUNT_VIEW_TAG) != null) return

            val index = parent.indexOfChild(actionBar)
            val countView = PlayerViewCountView(parent.context).apply {
                tag = VIEW_COUNT_VIEW_TAG
                visibility = View.GONE
            }
            parent.addView(countView, index + 1, ViewGroup.LayoutParams(0, 0))
            PatcherLog.state { "YTMusic: PlayerViewCountView injected into ${parent.javaClass.simpleName}" }
        }

        LayoutInflater::class.java.getDeclaredMethod(
            "inflate",
            Int::class.javaPrimitiveType,
            ViewGroup::class.java,
            Boolean::class.javaPrimitiveType
        ).hookMethod {
            after { param ->
                val resId = param.args[0] as? Int ?: return@after
                if (resId == 0) return@after
                if (resId == watchWhileId || resId == watchWhilePlayerId) {
                    maybeInject(param.result as? View)
                }
            }
        }
    }.onFailure {
        PatcherLog.error(it) { "YTMusic: PlayerViewCount inflate hook failed" }
        Logger.printInfo { "PlayerViewCount inflate hook failed" + ": " + it.message }
    }
}
