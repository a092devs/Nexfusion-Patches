/*
 * Copyright 2026 NexFusion contributors
 */

package io.github.a092devs.nexfusion.morphe.music.layout.playlisttags

import android.view.View
import app.morphe.extension.music.patches.PlaylistTagsPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch

private object PlaylistTagsGridRendererItemsFingerprint : Fingerprint(
    returnType = "Ljava/util/List;",
    parameters = listOf("L"),
    filters = listOf(
        string("Unsupported renderer in GridRenderer")
    )
)

private object PlaylistTagsSortFilterButtonConstructorFingerprint : Fingerprint(
    name = "<init>",
    returnType = "V",
    filters = listOf(
        resourceLiteral(ResourceType.LAYOUT, "music_sort_filter_button"),
        methodCall(
            "Landroid/view/LayoutInflater;->inflate(ILandroid/view/ViewGroup;)Landroid/view/View;",
            location = MatchAfterWithin(3)
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately())
    )
)

private object PlaylistTagsDeleteEventFingerprint : Fingerprint(
    name = "handleDeletePlaylistEvent",
    returnType = "V",
    parameters = listOf("L")
)

val PlaylistTags = patch(
    name = "Playlist tags",
    description = "Adds an option to tag playlists from their menu, and to filter the Library playlists by tag."
) {
    dependsOn(SettingsHook)
    PreferenceScreen.GENERAL.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_music_playlist_tags_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_music_playlist_tags", summary = true),
                NonInteractivePreference(
                    key = "morphe_music_playlist_tags_manage",
                    tag = app.morphe.extension.music.settings.preference.PlaylistTagsPreference::class.java,
                    selectable = true,
                    dependency = "morphe_music_playlist_tags"
                )
            )
        )
    )

    runCatching {
        val handleDelete = PlaylistTagsDeleteEventFingerprint.method
        val eventType = handleDelete.parameterTypes.firstOrNull()
        val idField = eventType?.declaredFields?.firstOrNull { it.type == String::class.java }
            ?.apply { isAccessible = true }
        PlaylistTagsDeleteEventFingerprint.hookMethod {
            before { param ->
                val event = param.args.firstOrNull() ?: return@before
                val id = idField?.get(event) as? String ?: return@before
                PlaylistTagsPatch.onPlaylistRemoved(id)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "PlaylistTags: DeletePlaylistEvent hook skipped" }
    }

    runCatching {
        PlaylistTagsGridRendererItemsFingerprint.hookMethod {
            before { param ->
                PlaylistTagsPatch.onGridItemsBuilding(param.thisObject)
            }
            after { param ->
                @Suppress("UNCHECKED_CAST")
                val result = param.result as? MutableList<Any?> ?: return@after
                param.result = PlaylistTagsPatch.filterGridItems(result)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "PlaylistTags: LibraryGridItems hook skipped" }
    }

    runCatching {
        PlaylistTagsSortFilterButtonConstructorFingerprint.hookMethod {
            after { param ->
                val view = param.thisObject as? View
                if (view != null) {
                    PlaylistTagsPatch.onSortFilterButtonCreated(view)
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "PlaylistTags: SortFilterButton hook skipped" }
    }
}
