package io.github.a092devs.nexfusion.morphe.youtube.interaction.downloads

import app.morphe.extension.shared.settings.preference.ExportFolderPreference
import app.morphe.extension.shared.settings.preference.ExternalDownloaderPreference
import app.morphe.extension.youtube.patches.DownloadsPatch
import app.morphe.extension.youtube.patches.InAppDownloadsPatch
import app.morphe.extension.youtube.settings.preference.DownloadAudioLanguagePreference
import app.morphe.extension.youtube.settings.preference.DownloadQualityAboutPreference
import app.morphe.extension.youtube.videoplayer.ExternalDownloadButton
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.StringComparisonType
import io.github.a092devs.nexfusion.morphe.anyInstruction
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.asBundleMessageLite
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.parseWithHostRegistry
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patches.R
import org.luckypray.dexkit.query.enums.StringMatchType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.youtube.layout.player.buttons.playerOverlayButtonsHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.addBrowseIdHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols.LegacyPlayerControls
import io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols.addPlayerTopButton
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.patch

private object YouTubeOfflinePlaylistEndpointFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(
        "L",
        "Ljava/util/Map;",
        "Ljava/lang/String;",
        "L",
    ),
    filters = listOf(
        anyInstruction(
            string("Unsupported Offline Playlist Action: "),
            string("Unsupported Offline Playlist Action: %d"),
        ),
    ),
)

private object OfflineSettingCategoryToStringFingerprint : Fingerprint(
    name = "toString",
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
    filters = listOf(
        string("OfflineSettingCategory{isFullHdFormatOptionAvailable="),
    ),
)

private val OfflineSettingCategoryConstructorMethod = findMethodDirect {
    val declaringDesc = "L${OfflineSettingCategoryToStringFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        definingClass = declaringDesc,
        name = "<init>",
        parameters = listOf("Z", "Z", "Z", "Z", "L", "L", "L"),
    )()
}

private object OfflineSettingsConstructorFingerprint : Fingerprint(
    name = "<init>",
    parameters = listOf("Landroid/content/SharedPreferences;", "L", "I", "L", "L"),
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.methodCall(smali = "Ljava/util/Map;->keySet()Ljava/util/Set;"),
        io.github.a092devs.nexfusion.morphe.methodCall(
            opcode = io.github.a092devs.nexfusion.morphe.Opcode.INVOKE_STATIC,
            parameters = listOf("Ljava/util/Collection;"),
        ),
    ),
)

private val OfflineSettingsCopyImmutableListMethod = findMethodDirect {
    OfflineSettingsConstructorFingerprint.instructionMatches.last().instruction.methodRef!!
}

private object YouTubeResolveCommandFingerprint : Fingerprint(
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

private val youtubeSaveOfflineVideoMethod = findMethodDirect {
    val caller = findMethod {
        matcher {
            usingStrings(listOf("Object is not an offlineable video: %s"), StringMatchType.Contains)
        }
    }.first()
    caller.invokes.first { m ->
        m.returnTypeName == "void" && m.paramCount == 4 && m.paramTypeNames[0] == "java.lang.String"
    }
}

private object YouTubeUpdateOfflineVideoPolicyFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("L", "J", "L", "L"),
    filters = listOf(
        string("[Offline] UpdateVideoPolicy failed for video", StringComparisonType.CONTAINS),
    ),
)

// Requires compile-time addPatchInterface (FormatStreamInterface / StreamSelector) for 4K selection & markWatched.
private const val STREAM_SELECTOR_SUPPORTED = false

val Downloads = patch(
    name = "Downloads",
    description = "Adds support to download videos with an external downloader app " +
            "using the in-app download button or a video player action button.",
    use = false,
) {
    dependsOn(
        LegacyPlayerControls,
        playerOverlayButtonsHook,
        VideoInformationPatch,
    )

    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_external_downloader_screen",
            sorting = PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = buildSet {
                add(ListPreference("morphe_download_mode"))
                if (STREAM_SELECTOR_SUPPORTED) {
                    // Missing upstream hooks: selectDownloadVideoStream / selectDownloadAudioStream require addPatchInterface.
                    add(SwitchPreference("morphe_download_force_4k", summary = true))
                }
                add(
                    ListPreference(
                        "morphe_download_audio_language",
                        tag = DownloadAudioLanguagePreference::class.java,
                        entriesKey = null,
                        entryValuesKey = null,
                    )
                )
                add(
                    NonInteractivePreference(
                        "morphe_download_quality_about",
                        tag = DownloadQualityAboutPreference::class.java,
                    )
                )
                add(
                    NonInteractivePreference(
                        key = "morphe_export_download_folder",
                        summaryKey = null,
                        tag = ExportFolderPreference::class.java,
                        selectable = true,
                    )
                )
                add(
                    TextPreference(
                        "morphe_external_downloader_name",
                        tag = ExternalDownloaderPreference::class.java
                    )
                )
                add(SwitchPreference("morphe_external_downloader_quick_menu", summary = true))
                if (STREAM_SELECTOR_SUPPORTED) {
                    // Missing upstream hook: markDownloadWatched requires DownloadTransferStreamsFingerprint addPatchInterface.
                    add(SwitchPreference("morphe_external_downloader_mark_watched", summary = true))
                }
                add(
                    PreferenceCategory(
                        key = "morphe_external_downloader_buttons_category",
                        titleKey = "morphe_buttons_category_title",
                        sorting = PreferenceScreenPreference.Sorting.UNSORTED,
                        preferences = setOf(
                            SwitchPreference("morphe_external_downloader_overlay_button", summary = true),
                            SwitchPreference("morphe_feed_download_flyout_button", summary = true),
                            SwitchPreference("morphe_shorts_download_flyout_button", summary = true),
                        )
                    )
                )
            },
        ),
    )

    io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded(DownloadsPatch::class.java)

    addPlayerTopButton(ExternalDownloadButton::initializeTopButton)

    OfflineVideoEndpointFingerprint.hookMethod {
        before {
            if (DownloadsPatch.inAppDownloadButtonOnClick(it.args[2] as String, it.args[3] as? Enum<*>)) it.result = null
        }
    }

    runCatching {
        YouTubeResolveCommandFingerprint.hookMethod {
            before { param ->
                val rawCommand = param.args.getOrNull(0) ?: return@before
                val command = asBundleMessageLite(rawCommand) ?: return@before
                val replacement = InAppDownloadsPatch.replaceDownloadActionCommand(command) ?: return@before
                val parsed = parseWithHostRegistry(classLoader, rawCommand.javaClass, replacement)
                if (parsed != null) {
                    param.args[0] = parsed
                }
            }
        }
    }.onFailure { PatcherLog.error(it) { "YouTube: ResolveCommand hook failed" } }

    runCatching {
        ::youtubeSaveOfflineVideoMethod.hookMethod {
            before { param ->
                val offlineability = param.args.getOrNull(1) ?: return@before
                val unlockedBytes = InAppDownloadsPatch.unlockOfflineability(offlineability) ?: return@before
                val parsed = parseWithHostRegistry(classLoader, offlineability.javaClass, unlockedBytes)
                if (parsed != null) {
                    param.args[1] = parsed
                }
            }
        }
    }.onFailure { PatcherLog.error(it) { "YouTube: UnlockOfflineability hook failed" } }

    runCatching {
        YouTubeUpdateOfflineVideoPolicyFingerprint.hookMethod {
            before { param ->
                val offlineState = param.args.getOrNull(2) ?: return@before
                val stateMsg = asBundleMessageLite(offlineState) ?: return@before
                val replacement = InAppDownloadsPatch.replaceDisabledOfflineState(stateMsg) ?: return@before
                val parsed = parseWithHostRegistry(classLoader, offlineState.javaClass, replacement)
                if (parsed != null) {
                    param.args[2] = parsed
                }
            }
        }
    }.onFailure { PatcherLog.error(it) { "YouTube: UpdateOfflineVideoPolicy hook failed" } }

    runCatching {
        YouTubeOfflinePlaylistEndpointFingerprint.hookMethod {
            before { param ->
                val playlistId = param.args.getOrNull(2) as? String ?: return@before
                val action = param.args.getOrNull(3) as? Enum<*> ?: return@before
                if (DownloadsPatch.offlinePlaylistEndpointOnClick(playlistId, action)) {
                    param.result = null
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "YouTube: offlinePlaylistEndpointOnClick hook skipped" } }

    runCatching {
        io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement(
            InAppDownloadsPatch::addPlaylistDownloadButton
        )
    }.onFailure { PatcherLog.info(it) { "YouTube: addPlaylistDownloadButton hook skipped" } }

    runCatching {
        val copyImmutableList = ::OfflineSettingsCopyImmutableListMethod.method
        ::OfflineSettingCategoryConstructorMethod.hookMethod {
            before { param ->
                val p1 = param.args.getOrNull(0) as? Boolean ?: return@before
                val p3 = param.args.getOrNull(2) as? Boolean ?: return@before
                @Suppress("UNCHECKED_CAST")
                val p5 = param.args.getOrNull(4) as? List<*> ?: return@before
                val p7 = param.args.getOrNull(6)
                param.args[0] = InAppDownloadsPatch.isFullHdFormatOptionAvailable(p1)
                param.args[2] = InAppDownloadsPatch.unlockOfflineSetting(p3)
                val updated = InAppDownloadsPatch.getDownloadQualityFormatTypes(p5, p7)
                param.args[4] = copyImmutableList.invoke(null, updated)
            }
        }
    }.onFailure { PatcherLog.info(it) { "YouTube: OfflineSettingCategory hook skipped" } }

    addBrowseIdHook { browseId ->
        InAppDownloadsPatch.onBrowsePageShown(browseId)
    }

    runCatching {
        OfflineQualityPickerFingerprint.hookMethod {
            before {
                InAppDownloadsPatch.expandDownloadQualityPicker()
            }
        }
    }

    runCatching {
        OfflineSettingCategoriesListFingerprint.hookMethod {
            after { param ->
                @Suppress("UNCHECKED_CAST")
                val list = param.result as? List<*> ?: return@after
                InAppDownloadsPatch.needsOfflineSettingCategory(list, Any::class.java)
            }
        }
    }

    runCatching {
        OfflineUpsellDialogFingerprint.hookMethod {
            before { param ->
                val msg = asBundleMessageLite(param.args.getOrNull(0)) ?: return@before
                InAppDownloadsPatch.replaceOfflineUpsell(msg, param.args.getOrNull(1))
            }
        }
    }

    runCatching {
        OfflinePlayerResponseFingerprint.hookMethod {
            after { param ->
                val resp = param.result ?: return@after
                val bytes = InAppDownloadsPatch.replaceDeclinedOfflinePlayerResponse(resp, true)
                if (bytes != null) {
                    InAppDownloadsPatch.onOfflinePlayerResponseReplaced(resp)
                }
            }
        }
    }
}

private object OfflineQualityPickerFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        string("download_quality_picker"),
    ),
)

private object OfflineSettingCategoriesListFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/util/List;",
    filters = listOf(
        string("offline_setting_categories"),
    ),
)

private object OfflineUpsellDialogFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        string("offline_upsell"),
    ),
)

private object OfflinePlayerResponseFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Lcom/google/android/libraries/youtube/innertube/model/player/PlayerResponseModel;",
    filters = listOf(
        string("offline_player_response"),
    ),
)