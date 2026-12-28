// Ported from 2eno/2eno-patches and yobreehs/yfimeF (GPL-3.0).
// https://github.com/2eno/2eno-patches
// https://github.com/yobreehs/yfimeF
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.spotify.ads

import android.media.MediaMetadata
import android.media.session.MediaSession
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.nexfusion.extension.spotify.BlockPopupAdsPatch
import io.github.a092devs.nexfusion.nexfusion.extension.spotify.HideAdSectionsPatch
import io.github.a092devs.nexfusion.nexfusion.extension.spotify.HideContextMenuUpsellsPatch
import io.github.a092devs.nexfusion.nexfusion.extension.spotify.HideNpvBrandAdsPatch
import io.github.a092devs.nexfusion.nexfusion.extension.spotify.HidePlayerAdsPatch
import io.github.a092devs.nexfusion.nexfusion.extension.spotify.MuteAudioAdsPatch
import io.github.a092devs.nexfusion.nexfusion.spotify.browseSectionsGetters
import io.github.a092devs.nexfusion.nexfusion.spotify.contextMenuViewModelClass
import io.github.a092devs.nexfusion.nexfusion.spotify.embeddedAdPlaylistPropertiesConstructor
import io.github.a092devs.nexfusion.nexfusion.spotify.homeSectionsGetters
import io.github.a092devs.nexfusion.nexfusion.spotify.npvPluginEntryConstructors
import io.github.a092devs.nexfusion.nexfusion.spotify.npvSectionsGetter
import io.github.a092devs.nexfusion.nexfusion.spotify.pendragonRequestMethods
import io.github.a092devs.nexfusion.nexfusion.spotify.premiumUpsellField
import java.lang.reflect.Constructor

val MuteAudioAds = patch(
    name = "Mute audio ads",
    description = "Mutes the music stream while an audio ad plays and restores the volume afterwards. " +
        "Enabling \"Device broadcast status\" in the Spotify settings improves the ad detection.",
    use = false,
) {
    MuteAudioAdsPatch.initialize(appContext)

    MediaSession::class.java.getMethod("setMetadata", MediaMetadata::class.java).hookMethod {
        after { MuteAudioAdsPatch.onMetadataChanged(it.args[0] as MediaMetadata?) }
    }
}

val HideAdSections = patch(
    name = "Hide ad sections",
    description = "Removes brand ad sections from the home, search and now playing pages.",
    use = false,
) {
    val homeGetters = ::homeSectionsGetters.dexMethodList
    val browseGetters = ::browseSectionsGetters.dexMethodList
    homeGetters.forEach {
        it.hookMethod {
            after { param -> (param.result as? List<*>)?.let(HideAdSectionsPatch::removeHomeSections) }
        }
    }
    browseGetters.forEach {
        it.hookMethod {
            after { param -> (param.result as? List<*>)?.let(HideAdSectionsPatch::removeBrowseSections) }
        }
    }

    // The now playing view feed is a separate structure. Older builds may not have it, so its
    // absence must not fail the patch.
    val npvHooked = runCatching {
        ::npvSectionsGetter.hookMethod {
            after { param ->
                (param.result as? List<*>)?.let(HideNpvBrandAdsPatch::removeNpvBrandAdSections)
            }
        }
        true
    }.onFailure {
        PatcherLog.info(it) { "Now playing view feed not found, skipping its brand ad removal" }
    }.getOrDefault(false)

    if (homeGetters.isEmpty() && browseGetters.isEmpty() && !npvHooked) {
        PatcherLog.info { "Spotify: Page sections not found on this version, skipping" }
    }
}
val HideContextMenuUpsells = patch(
    name = "Hide context menu upsells",
    description = "Removes \"Premium\" entries from the context menus of songs, albums and playlists.",
    use = false,
) {
    val isPremiumUpsell = runCatching { ::premiumUpsellField.field }.getOrNull()?.apply {
        isAccessible = true
    }
    if (isPremiumUpsell == null) {
        PatcherLog.info { "Legacy context menu item view model field not found, using destination matching" }
    }

    XposedBridge.hookAllConstructors(::contextMenuViewModelClass.clazz, object : XC_MethodHook() {
        override fun beforeHookedMethod(param: MethodHookParam) {
            val parameterTypes = (param.method as Constructor<*>).parameterTypes
            parameterTypes.forEachIndexed { index, type ->
                if (type != List::class.java) return@forEachIndexed
                val items = param.args[index] as? List<*> ?: return@forEachIndexed
                param.args[index] = HideContextMenuUpsellsPatch.filterContextMenuItems(items, isPremiumUpsell)
            }
        }
    })
}

val BlockPopupAds = patch(
    name = "Block popup ads",
    description = "Blocks fullscreen promotions (\"Pendragon\" messages) shown when opening the app.",
    use = false,
) {
    val requests = ::pendragonRequestMethods.dexMethodList
    if (requests.isEmpty()) throw Exception("Pendragon message requests not found")

    requests.forEach {
        it.hookMethod {
            after { param ->
                // A failed call has no result; setting one would swallow the exception.
                if (param.hasThrowable()) return@after
                param.result = BlockPopupAdsPatch.replaceRequest(param.result)
            }
        }
    }
}

val HidePlaylistAds = patch(
    name = "Hide playlist ads",
    description = "Removes ads embedded into playlists.",
    use = false,
) {
    ::embeddedAdPlaylistPropertiesConstructor.hookMethod {
        before { param ->
            // Every ad placement parameter is an enum with a NONE constant.
            val parameterTypes = (param.method as Constructor<*>).parameterTypes
            parameterTypes.forEachIndexed { index, type ->
                HidePlayerAdsPatch.noneOf(type)?.let { param.args[index] = it }
            }
        }
    }
}

val HideVideoAds = patch(
    name = "Hide video ads",
    description = "Disables the video ad plugin of the now playing view.",
    use = false,
) {
    val entries = ::npvPluginEntryConstructors.dexMethodList
    if (entries.isEmpty()) throw Exception("Now playing view plugin entries not found")

    entries.forEach {
        it.hookMethod {
            before { param ->
                param.args[2] = HidePlayerAdsPatch.isPluginEnabled(param.args[0] as String?, param.args[2] as Boolean)
            }
        }
    }
}
