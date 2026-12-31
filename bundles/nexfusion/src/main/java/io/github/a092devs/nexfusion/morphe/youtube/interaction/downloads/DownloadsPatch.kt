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
import io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols.LegacyPlayerControls
import io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols.addPlayerTopButton
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.patch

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
            preferences = setOf(
                ListPreference("morphe_download_mode"),
                SwitchPreference("morphe_download_force_4k", summary = true),
                ListPreference(
                    "morphe_download_audio_language",
                    tag = DownloadAudioLanguagePreference::class.java,
                    entriesKey = null,
                    entryValuesKey = null,
                ),
                NonInteractivePreference(
                    "morphe_download_quality_about",
                    tag = DownloadQualityAboutPreference::class.java,
                ),
                NonInteractivePreference(
                    key = "morphe_export_download_folder",
                    summaryKey = null,
                    tag = ExportFolderPreference::class.java,
                    selectable = true,
                ),
                TextPreference(
                    "morphe_external_downloader_name",
                    tag = ExternalDownloaderPreference::class.java
                ),
                SwitchPreference("morphe_external_downloader_quick_menu", summary = true),
                SwitchPreference("morphe_external_downloader_mark_watched", summary = true),
                PreferenceCategory(
                    key = "morphe_external_downloader_buttons_category",
                    titleKey = "morphe_buttons_category_title",
                    sorting = PreferenceScreenPreference.Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_external_downloader_overlay_button", summary = true),
                        SwitchPreference("morphe_feed_download_flyout_button", summary = true),
                        SwitchPreference("morphe_shorts_download_flyout_button", summary = true),
                    )
                ),
            ),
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
}