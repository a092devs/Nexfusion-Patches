package io.github.a092devs.nexfusion.morphe.youtube.interaction.playlistsearch

import android.app.Dialog
import android.view.Menu
import android.view.View
import app.morphe.extension.youtube.patches.PlaylistSearchPatch
import app.morphe.extension.youtube.patches.SaveToPlaylistSearchPatch
import app.morphe.extension.youtube.patches.components.SaveToPlaylistFilter
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.addBrowseIdHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.addSearchResultsHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.browseIdHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

internal object ActionBarCreateMenuFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "V",
    filters = listOf(
        string("Unhandled menu item %s"),
        opcode(Opcode.RETURN_VOID),
    ),
)

private object FeedBottomSheetFlyoutFingerprint : Fingerprint(
    classFingerprint = Fingerprint(
        parameters = listOf("Landroid/os/Bundle;"),
        filters = listOf(
            string("BaseBottomSheetDialogFragment.peekHeightEnabled"),
            string("BaseBottomSheetDialogFragment.largeFormWidthDp"),
        ),
    ),
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = "Landroid/app/Dialog;",
    parameters = listOf("Landroid/os/Bundle;"),
)

private val actionBarMenuHooks = mutableListOf<(Menu) -> Unit>()

fun addActionBarMenuHook(hook: (Menu) -> Unit) {
    actionBarMenuHooks += hook
}

val PlaylistSearch = patch(
    name = "Playlist search",
    description = "Adds a button to playlist pages to search the videos of that playlist, " +
        "and a search field to the Save to playlist menu to find a playlist by its name.",
    use = false,
) {
    dependsOn(
        browseIdHookPatch,
        LithoFilter,
    )

    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_playlist_search", summary = true),
        SwitchPreference("morphe_save_to_playlist_search", summary = true),
    )

    addBrowseIdHook { PlaylistSearchPatch.setBrowseId(it) }
    addSearchResultsHook { PlaylistSearchPatch.clearBrowseId() }
    addActionBarMenuHook { PlaylistSearchPatch.addSearchMenuItem(it) }

    runCatching {
        ActionBarCreateMenuFingerprint.hookMethod {
            after { param ->
                val menu = param.args.firstOrNull { it is Menu } as? Menu ?: return@after
                actionBarMenuHooks.forEach { it(menu) }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "PlaylistSearch: ActionBarCreateMenuFingerprint skipped" }
    }

    runCatching {
        FeedBottomSheetFlyoutFingerprint.hookMethod {
            after { param ->
                val dialog = param.result as? Dialog ?: return@after
                SaveToPlaylistSearchPatch.onBottomSheetCreated(dialog)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "PlaylistSearch: FeedBottomSheetFlyoutFingerprint skipped" }
    }

    addLithoFilter(SaveToPlaylistFilter())

    runCatching {
        val lithoViewClass = classLoader.loadClass("com.facebook.litho.LithoView")
        val setMeasuredDimension = View::class.java.getDeclaredMethod(
            "setMeasuredDimension",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
        ).apply { isAccessible = true }
        val onMeasure = lithoViewClass.getDeclaredMethod(
            "onMeasure",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
        )
        io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
            onMeasure,
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as? View ?: return
                    if (SaveToPlaylistSearchPatch.isRowHidden(view)) {
                        val widthSpec = param.args[0] as Int
                        setMeasuredDimension.invoke(view, View.MeasureSpec.getSize(widthSpec), 0)
                        param.result = null
                    }
                }
            },
        )
    }.onFailure {
        PatcherLog.info(it) { "PlaylistSearch: LithoView.onMeasure hook skipped" }
    }
}
