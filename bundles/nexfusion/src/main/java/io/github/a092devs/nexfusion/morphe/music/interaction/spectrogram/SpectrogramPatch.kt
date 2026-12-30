package io.github.a092devs.nexfusion.morphe.music.interaction.spectrogram

import android.view.View
import android.view.ViewGroup
import android.widget.Space
import app.morphe.extension.music.patches.SpectrogramMenuPatch
import app.morphe.extension.music.patches.SpectrogramPlayerButton
import app.morphe.extension.shared.Logger
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.music.misc.mediasession.MediaSessionHook
import io.github.a092devs.nexfusion.morphe.music.misc.playermenu.addMenuItemIconHook
import io.github.a092devs.nexfusion.morphe.music.misc.playermenu.addPlayerMenuItem
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.patch

private const val SPECTROGRAM_TAG = "morphe_spectrogram_player_button"

val Spectrogram = patch(
    name = "Spectrogram",
    description = "Adds an option to show a live spectrogram of the song from the player menu or a button in the player.",
    use = false,
) {
    dependsOn(
        SettingsHook,
        MediaSessionHook,
    )

    PreferenceScreen.PLAYER.addPreferences(
        ListPreference(
            key = "morphe_music_spectrogram_button",
            titleKey = "morphe_music_spectrogram_title",
            tag = app.morphe.extension.shared.settings.preference.ExplainedListPreference::class.java
        )
    )

    addPlayerMenuItem(
        SpectrogramMenuPatch::getSpectrogramMenuItem,
        { list, item -> list + item },
        SpectrogramMenuPatch::onMenuItemClick,
    )
    addMenuItemIconHook(SpectrogramMenuPatch::setMenuItemIcon)

    runCatching {
        val watchWhileClass = runCatching {
            classLoader.loadClass("com.google.android.apps.youtube.music.watchpage.ui.WatchWhileLayout")
        }.getOrNull() ?: return@runCatching

        val onFinish = watchWhileClass.getDeclaredMethod("onFinishInflate")
        XposedBridge.hookMethod(onFinish, object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val root = param.thisObject as? ViewGroup ?: return
                if (root.findViewWithTag<SpectrogramPlayerButton>(SPECTROGRAM_TAG) != null) return
                runCatching {
                    val res = root.resources
                    val pkg = root.context.packageName
                    val castId = res.getIdentifier("cast_button_container", "id", pkg)
                    if (castId == 0) return@runCatching
                    val castContainer = root.findViewById<View>(castId) ?: return@runCatching
                    val topBar = castContainer.parent as? ViewGroup ?: return@runCatching
                    var spacerIdx = -1
                    for (i in 0 until topBar.childCount) {
                        if (topBar.getChildAt(i) is Space) {
                            spacerIdx = i
                            break
                        }
                    }
                    if (spacerIdx < 0) return@runCatching
                    val sizeId = res.getIdentifier("remix_generic_button_size", "dimen", pkg)
                    val btnSize = if (sizeId != 0) res.getDimensionPixelSize(sizeId)
                        else (48f * res.displayMetrics.density).toInt()
                    val btn = SpectrogramPlayerButton(root.context, null).apply {
                        tag = SPECTROGRAM_TAG
                        layoutParams = ViewGroup.LayoutParams(btnSize, btnSize)
                    }
                    topBar.addView(btn, spacerIdx)
                }.onFailure {
                    Logger.printDebug { "Spectrogram: failed to attach button: ${it.message}" }
                }
            }
        })
    }.onFailure {
        Logger.printInfo { "Spectrogram: hook failed" + ": " + it.message }
    }
}
