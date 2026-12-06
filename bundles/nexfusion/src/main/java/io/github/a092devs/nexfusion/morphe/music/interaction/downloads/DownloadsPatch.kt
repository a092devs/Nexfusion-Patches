package io.github.a092devs.nexfusion.morphe.music.interaction.downloads

import app.morphe.extension.music.patches.DownloadsPatch
import app.morphe.extension.music.patches.components.PlaylistPageFilter
import app.morphe.extension.music.patches.components.SongMenuFilter
import app.morphe.extension.shared.settings.preference.ExportFolderPreference
import app.morphe.extension.shared.settings.preference.ExternalDownloaderPreference
import com.google.protobuf.ExtensionRegistryLite
import com.google.protobuf.MessageLite
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.anyInstruction
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.music.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.music.video.information.MusicVideoInformation
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableStringOverride
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.textComponentPatch
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import org.luckypray.dexkit.query.enums.StringMatchType

private object MusicResolveCommandFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "Ljava/util/Map;"),
    filters = listOf(
        anyInstruction(
            string("Unknown command not resolved"),
            string("Unknown command not resolved %s"),
        ),
    ),
)

private val musicSaveOfflineVideoMethod = findMethodDirect {
    val caller = findMethod {
        matcher {
            usingStrings(listOf("Object is not an offlineable video: %s"), StringMatchType.Contains)
        }
    }.first()
    caller.invokes.first { m ->
        m.returnTypeName == "void" && m.paramCount == 4 && m.paramTypeNames[0] == "java.lang.String"
    }
}

val Downloads = patch(
    name = "Downloads",
    description = "Adds support to download songs, albums, and playlists using the in-app " +
        "download button, either inside YouTube Music or with an external downloader app, " +
        "and exports songs and videos saved by the app to the device.",
    use = false,
) {
    dependsOn(
        SettingsHook,
        textComponentPatch,
        LithoFilter,
        MusicVideoInformation,
    )

    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_external_downloader_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                ListPreference("morphe_download_mode"),
                SwitchPreference("morphe_music_sync_in_app_downloads", summary = true),
                SwitchPreference("morphe_download_force_4k", summary = true),
                NonInteractivePreference(
                    key = "morphe_export_download_folder",
                    summaryKey = null,
                    tag = ExportFolderPreference::class.java,
                    selectable = true
                ),
                SwitchPreference("morphe_external_downloader_menu", summary = true),
                TextPreference(
                    "morphe_external_downloader_name",
                    tag = ExternalDownloaderPreference::class.java
                )
            )
        )
    )

    hookSpannableStringOverride { ctx, text ->
        DownloadsPatch.onLithoTextLoaded(ctx, text)
    }

    addLithoFilter(SongMenuFilter())
    addLithoFilter(PlaylistPageFilter())

    runCatching {
        MusicResolveCommandFingerprint.hookMethod {
            before { param ->
                val command = param.args.getOrNull(0) as? MessageLite ?: return@before
                @Suppress("UNCHECKED_CAST")
                val map = param.args.getOrNull(1) as? Map<Any?, Any?>
                val replacement = DownloadsPatch.replaceDownloadCommand(command, map) ?: return@before
                if (replacement.isEmpty()) {
                    param.result = null
                    return@before
                }
                val parsed = runCatching {
                    val reg = runCatching {
                        classLoader.loadClass("com.google.protobuf.ExtensionRegistryLite")
                            .getMethod("getGeneratedRegistry")
                            .invoke(null) as? ExtensionRegistryLite
                    }.getOrNull() ?: ExtensionRegistryLite.getEmptyRegistry()
                    command.parserForType.parseFrom(replacement, reg)
                }.getOrElse {
                    command.javaClass.getMethod("parseFrom", ByteArray::class.java).invoke(null, replacement)
                }
                if (parsed != null) {
                    param.args[0] = parsed
                }
            }
        }
    }.onFailure { PatcherLog.error(it) { "YTMusic: ResolveCommand hook failed" } }

    runCatching {
        ::musicSaveOfflineVideoMethod.hookMethod {
            before { param ->
                val offlineability = param.args.getOrNull(1) ?: return@before
                val unlockedBytes = DownloadsPatch.unlockOfflineability(offlineability) ?: return@before
                val parsed = runCatching {
                    val msg = offlineability as? MessageLite ?: return@runCatching null
                    val reg = runCatching {
                        classLoader.loadClass("com.google.protobuf.ExtensionRegistryLite")
                            .getMethod("getGeneratedRegistry")
                            .invoke(null) as? ExtensionRegistryLite
                    }.getOrNull() ?: ExtensionRegistryLite.getEmptyRegistry()
                    msg.parserForType.parseFrom(unlockedBytes, reg)
                }.getOrElse {
                    offlineability.javaClass.getMethod("parseFrom", ByteArray::class.java).invoke(null, unlockedBytes)
                }
                if (parsed != null) {
                    param.args[1] = parsed
                }
            }
        }
    }.onFailure { PatcherLog.error(it) { "YTMusic: UnlockOfflineability hook failed" } }
}
