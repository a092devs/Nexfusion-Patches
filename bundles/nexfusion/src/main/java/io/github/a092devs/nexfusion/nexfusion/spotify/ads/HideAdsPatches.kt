// Ported from 2eno/2eno-patches and yobreehs/yfimeF (GPL-3.0).
// https://github.com/2eno/2eno-patches
// https://github.com/yobreehs/yfimeF
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.spotify.ads

import android.media.MediaMetadata
import android.media.session.MediaSession
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.compat.XposedHelpers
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

    // Hook protobuf Parser methods AND GeneratedMessageLite.parse* static methods
    // so R8-inlined builds (e.g. 9.2.10.3040) are filtered right at deserialization time.
    val hookedParserClasses = HashSet<Class<*>>()
    listOf(
        "com.spotify.casita.v1.resolved.HomeStructure",
        "com.spotify.homeapi.proto.HomeStructure",
        "com.spotify.browsita.v1.resolved.BrowseStructure",
        "com.spotify.scrollsita.v1.NpvScrollStructure",
    ).forEach { className ->
        runCatching {
            val structClass = XposedHelpers.findClassIfExists(className, classLoader) ?: return@forEach
            val baseProtoClass = structClass.superclass
            if (baseProtoClass != null && baseProtoClass != Any::class.java && hookedParserClasses.add(baseProtoClass)) {
                baseProtoClass.declaredMethods.forEach { method ->
                    if (!java.lang.reflect.Modifier.isStatic(method.modifiers)) return@forEach
                    if (method.returnType != baseProtoClass) return@forEach
                    val params = method.parameterTypes
                    if (params.size < 2 || params[0] != baseProtoClass) return@forEach
                    XposedBridge.hookMethod(method, object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val res = param.result ?: return
                            when {
                                res.javaClass.name.endsWith(".HomeStructure") ->
                                    HideAdSectionsPatch.removeAdsFromHomeStructure(res)
                                res.javaClass.name.endsWith(".BrowseStructure") ->
                                    HideAdSectionsPatch.removeAdsFromBrowseStructure(res)
                                res.javaClass.name.endsWith(".NpvScrollStructure") ->
                                    HideAdSectionsPatch.removeAdsFromNpvStructure(res)
                            }
                        }
                    })
                }
            }
            val parser = structClass.getMethod("parser").invoke(null) ?: return@forEach
            var cls: Class<*>? = parser.javaClass
            while (cls != null && cls != Any::class.java) {
                if (hookedParserClasses.add(cls)) {
                    cls.declaredMethods.forEach { method ->
                        if (java.lang.reflect.Modifier.isStatic(method.modifiers)) return@forEach
                        val ret = method.returnType
                        if (ret == Void.TYPE || ret.isPrimitive) return@forEach
                        XposedBridge.hookMethod(method, object : XC_MethodHook() {
                            override fun afterHookedMethod(param: MethodHookParam) {
                                val res = param.result ?: return
                                when {
                                    res.javaClass.name.endsWith(".HomeStructure") ->
                                        HideAdSectionsPatch.removeAdsFromHomeStructure(res)
                                    res.javaClass.name.endsWith(".BrowseStructure") ->
                                        HideAdSectionsPatch.removeAdsFromBrowseStructure(res)
                                    res.javaClass.name.endsWith(".NpvScrollStructure") ->
                                        HideAdSectionsPatch.removeAdsFromNpvStructure(res)
                                }
                            }
                        })
                    }
                }
                cls = cls.superclass
            }
        }.onFailure {
            PatcherLog.info(it) { "Parser hook skipped for $className" }
        }
    }
    if (hookedParserClasses.isEmpty() && homeGetters.isEmpty() && browseGetters.isEmpty()) {
        throw Exception("Page sections not found")
    }
    // The now playing view feed is a separate structure. Older builds may not have it, so its
    // absence must not fail the patch.
    runCatching {
        ::npvSectionsGetter.hookMethod {
            after { param ->
                (param.result as? List<*>)?.let(HideNpvBrandAdsPatch::removeNpvBrandAdSections)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "Now playing view feed not found, skipping its brand ad removal" }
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
