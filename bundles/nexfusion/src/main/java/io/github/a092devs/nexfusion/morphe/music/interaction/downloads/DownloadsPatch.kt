package io.github.a092devs.nexfusion.morphe.music.interaction.downloads

import app.morphe.extension.music.patches.DownloadsPatch
import app.morphe.extension.shared.spoof.SpoofVideoStreamsPatch
import app.morphe.extension.music.patches.components.PlaylistPageFilter
import app.morphe.extension.music.patches.components.SongMenuFilter
import app.morphe.extension.shared.settings.preference.ExportFolderPreference
import app.morphe.extension.shared.settings.preference.ExternalDownloaderPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.asBundleMessageLite
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.parseWithHostRegistry
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.StringComparisonType
import io.github.a092devs.nexfusion.morphe.anyInstruction
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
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

private object MusicOfflinePlayerResponse949Fingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "L",
    parameters = listOf("L"),
    filters = listOf(
        string("Shared in-flight offline player request did not complete for "),
        methodCall(
            opcode = Opcode.INVOKE_DIRECT,
            parameters = listOf("L", "I"),
            returnType = "L",
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = listOf("L"),
            returnType = "L",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(10),
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
    ),
)

private object MusicOfflinePlayerResponseFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "L",
    parameters = listOf("L"),
    filters = listOf(
        string("Some error occurred when reading from the cache player response"),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = listOf("L"),
            returnType = "L",
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT),
    ),
)

private object UpdateOfflineVideoPolicyFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("L", "J", "L", "L"),
    filters = listOf(
        string("[Offline] UpdateVideoPolicy failed for video", StringComparisonType.CONTAINS),
    ),
)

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
                SwitchPreference("morphe_download_force_1080p", summary = true),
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
                val rawCommand = param.args.getOrNull(0) ?: return@before
                val command = asBundleMessageLite(rawCommand) ?: return@before
                @Suppress("UNCHECKED_CAST")
                val map = param.args.getOrNull(1) as? Map<Any?, Any?>
                val replacement = DownloadsPatch.replaceDownloadCommand(command, map) ?: return@before
                if (replacement.isEmpty()) {
                    param.result = null
                    return@before
                }
                val parsed = parseWithHostRegistry(classLoader, rawCommand.javaClass, replacement)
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
                val parsed = parseWithHostRegistry(classLoader, offlineability.javaClass, unlockedBytes)
                if (parsed != null) {
                    param.args[1] = parsed
                }
            }
        }
    }.onFailure { PatcherLog.error(it) { "YTMusic: UnlockOfflineability hook failed" } }

    runCatching {
        var cachedFromBytesMethod: java.lang.reflect.Method? = null
        var cachedProtoGetter: java.lang.reflect.Method? = null
        val offlineResponseFp = listOf(
            MusicOfflinePlayerResponse949Fingerprint,
            MusicOfflinePlayerResponseFingerprint,
        ).firstOrNull { fp -> runCatching { fp.method }.isSuccess }
            ?: MusicOfflinePlayerResponse949Fingerprint
        offlineResponseFp.hookMethod {
            after { param ->
                val model = param.result ?: return@after
                val protoGetter = cachedProtoGetter ?: model.javaClass.methods.firstOrNull { m ->
                    m.parameterCount == 0 && !java.lang.reflect.Modifier.isStatic(m.modifiers) &&
                        runCatching { m.returnType.getMethod("toByteArray") }.isSuccess
                }?.also { cachedProtoGetter = it } ?: return@after
                val proto = protoGetter.invoke(model) ?: return@after
                val replacement = DownloadsPatch.replaceDeclinedOfflinePlayerResponse(proto, false) ?: return@after

                val fromBytes = cachedFromBytesMethod ?: run {
                    val modelDesc = "L" + model.javaClass.name.replace('.', '/') + ";"
                    val fromBytesFp = Fingerprint(
                        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
                        returnType = modelDesc,
                        parameters = listOf("[B", "J"),
                        filters = listOf(
                            methodCall(
                                parameters = listOf("[B", "Lcom/google/protobuf/MessageLite;"),
                                returnType = "Lcom/google/protobuf/MessageLite;",
                            ),
                        ),
                    )
                    runCatching {
                        val m = fromBytesFp.method
                        classLoader.loadClass(m.declaringClass.name).getDeclaredMethod(
                            m.name,
                            ByteArray::class.java,
                            Long::class.javaPrimitiveType,
                        ).apply { isAccessible = true }
                    }.getOrNull()
                }?.also { cachedFromBytesMethod = it } ?: return@after

                SpoofVideoStreamsPatch.setKeepStreamsOnThread(true)
                val newModel = fromBytes.invoke(null, replacement, System.currentTimeMillis())
                DownloadsPatch.onOfflinePlayerResponseReplaced(newModel)
                if (newModel != null) {
                    param.result = newModel
                }
            }
        }
    }.onFailure { PatcherLog.error(it) { "YTMusic: OfflinePlayerResponse hook failed" } }

    runCatching {
        UpdateOfflineVideoPolicyFingerprint.hookMethod {
            before { param ->
                val offlineState = param.args.getOrNull(2) ?: return@before
                val stateMsg = asBundleMessageLite(offlineState) ?: return@before
                val replacement = DownloadsPatch.replaceDisabledOfflineState(stateMsg) ?: return@before
                val parsed = parseWithHostRegistry(classLoader, offlineState.javaClass, replacement)
                if (parsed != null) {
                    param.args[2] = parsed
                }
            }
        }
    }.onFailure { PatcherLog.error(it) { "YTMusic: UpdateOfflineVideoPolicy hook failed" } }
}
