package io.github.a092devs.nexfusion.morphe.music.layout.miniplayer

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import app.morphe.extension.music.patches.MiniplayerPreviousNextButtonsPatch
import app.morphe.extension.music.patches.lyrics.session.MiniplayerLyrics
import app.morphe.extension.shared.ResourceType as ExtResourceType
import app.morphe.extension.shared.ResourceUtils
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.music.misc.mediasession.MediaSessionHook
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import java.lang.reflect.Method

private object MiniPlayerCtorBtnsFingerprint : Fingerprint(
    name = "<init>",
    returnType = "V",
    filters = listOf(
        resourceLiteral(ResourceType.ID, "mini_player"),
        methodCall(name = "findViewById", parameters = listOf("I"), returnType = "Landroid/view/View;"),
        resourceLiteral(ResourceType.ID, "mini_player_play_pause_replay_button"),
    ),
)

private object MppWatchWhileLayoutBtnsFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/music/watchpage/ui/WatchWhileLayout;",
    name = "onFinishInflate",
    returnType = "V",
    filters = listOf(
        resourceLiteral(ResourceType.ID, "mini_player_play_pause_replay_button"),
    ),
)

val MiniplayerNextPreviousButtons = patch(
    name = "Miniplayer previous and next buttons",
    description = "Adds options to show previous and next track buttons in the miniplayer.",
    use = false,
) {
    dependsOn(SettingsHook, MediaSessionHook)

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_miniplayer_next_button"),
        SwitchPreference("morphe_music_miniplayer_previous_button"),
    )

    runCatching {
        MiniPlayerCtorBtnsFingerprint.hookMethod {
            after { param ->
                val root = param.args.firstOrNull { it is ViewGroup } as? ViewGroup ?: return@after
                val miniPlayerId = ResourceUtils.getIdentifier(ExtResourceType.ID, "mini_player")
                val miniPlayer = (if (miniPlayerId != 0) root.findViewById<ViewGroup>(miniPlayerId) else null) ?: root
                val playPauseId = ResourceUtils.getIdentifier(ExtResourceType.ID, "mini_player_play_pause_replay_button")
                val prevId = ResourceUtils.getIdentifier(ExtResourceType.ID, "mini_player_previous_button")
                val nextId = ResourceUtils.getIdentifier(ExtResourceType.ID, "mini_player_next_button")
                val ctx = miniPlayer.context
                val btnSize = ResourceUtils.getDimenIdentifier("remix_generic_button_size").let {
                    if (it != 0) ctx.resources.getDimensionPixelSize(it) else (48 * ctx.resources.displayMetrics.density).toInt()
                }
                val pad = ResourceUtils.getDimenIdentifier("item_medium_spacing").let {
                    if (it != 0) ctx.resources.getDimensionPixelSize(it) else (8 * ctx.resources.displayMetrics.density).toInt()
                }
                if (prevId != 0 && miniPlayer.findViewById<View>(prevId) == null) {
                    val prev = ImageView(ctx).apply {
                        id = prevId
                        layoutParams = ViewGroup.LayoutParams(btnSize, btnSize)
                        setPadding(pad, pad, pad, pad)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        val dr = ResourceUtils.getDrawableIdentifier("yt_fill_experimental_skip_previous_vd_theme_36")
                            .takeIf { it != 0 } ?: ResourceUtils.getDrawableIdentifier("music_player_prev")
                        if (dr != 0) setImageResource(dr)
                    }
                    val playPause = if (playPauseId != 0) miniPlayer.findViewById<View>(playPauseId) else null
                    val idx = if (playPause != null) miniPlayer.indexOfChild(playPause).coerceAtLeast(0) else 0
                    miniPlayer.addView(prev, idx)
                }
                if (nextId != 0 && miniPlayer.findViewById<View>(nextId) == null) {
                    val next = ImageView(ctx).apply {
                        id = nextId
                        layoutParams = ViewGroup.LayoutParams(btnSize, btnSize)
                        setPadding(pad, pad, pad, pad)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        val dr = ResourceUtils.getDrawableIdentifier("yt_fill_experimental_skip_next_vd_theme_36")
                            .takeIf { it != 0 } ?: ResourceUtils.getDrawableIdentifier("music_player_next")
                        if (dr != 0) setImageResource(dr)
                    }
                    miniPlayer.addView(next)
                }
                MiniplayerPreviousNextButtonsPatch.setPreviousNextButtonOnClickListener(miniPlayer)
                MiniplayerLyrics.onMiniPlayerViewCreated(miniPlayer)
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM MiniplayerNextPreviousButtons: ctor hook skipped" } }

    runCatching {
        val m = MppWatchWhileLayoutBtnsFingerprint.method
        val helperCall = m.declaringClass.methods.firstOrNull {
            java.lang.reflect.Modifier.isStatic(it.modifiers) &&
                it.parameterTypes.any { pt -> pt == Array<View>::class.java }
        }
        if (helperCall != null) {
            MppWatchWhileLayoutBtnsFingerprint.hookMethod(
                scopedHook(helperCall) {
                    before { param ->
                        val layout = param.thisObject as? View ?: return@before
                        val idx = param.args.indexOfFirst { it is Array<*> }
                        if (idx >= 0) {
                            @Suppress("UNCHECKED_CAST")
                            val arr = param.args[idx] as Array<View>
                            param.args[idx] = MiniplayerPreviousNextButtonsPatch.setPreviousNextButton(layout, arr)
                        }
                    }
                }
            )
        }
    }.onFailure { PatcherLog.info(it) { "YTM MiniplayerNextPreviousButtons: WatchWhileLayout hook skipped" } }
}
