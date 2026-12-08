package io.github.a092devs.nexfusion.morphe.youtube.misc.dailylimit

import android.view.View
import app.morphe.extension.youtube.patches.DailyLimitFeedBlocker
import app.morphe.extension.youtube.patches.DailyLimitManager
import app.morphe.extension.youtube.shared.NavigationBar
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.VideoId
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.hookPlayerResponseVideoId
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.videoIdHooks
import io.github.a092devs.nexfusion.patch

private object BrowseFragmentOnCreateViewFingerprint : Fingerprint(
    returnType = "Landroid/view/View;",
    parameters = listOf(
        "Landroid/view/LayoutInflater;",
        "Landroid/view/ViewGroup;",
        "Landroid/os/Bundle;",
    ),
    filters = listOf(
        string("Browse Fragment was given a navigation endpoint without browse data."),
    ),
)

val DailyLimit = patch(
    name = "Daily video limit",
    description = "Adds an option to limit the number of unique videos watched per day, " +
        "hiding Home and Subscriptions feeds once the limit is reached while keeping Search active.",
    use = false,
) {
    dependsOn(
        PlayerTypeHook,
        VideoId,
    )

    PreferenceScreen.FEED.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_daily_video_limit_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_daily_video_limit_enabled", summary = true),
                TextPreference("morphe_daily_video_limit_max", inputType = InputType.NUMBER),
            ),
        ),
    )

    videoIdHooks += { videoId ->
        DailyLimitManager.setVideoId(videoId)
    }
    hookPlayerResponseVideoId { videoId, isShortAndOpeningOrPlaying ->
        if (isShortAndOpeningOrPlaying) {
            DailyLimitManager.setVideoId(videoId)
        }
    }

    runCatching {
        val onCreateView = BrowseFragmentOnCreateViewFingerprint.memberOrNull ?: return@runCatching
        val endpointField = onCreateView.declaringClass.declaredFields.firstOrNull { f ->
            !f.type.isPrimitive &&
                (f.type.name.contains("NavigationEndpoint") ||
                    runCatching { f.type.getMethod("hasBrowseEndpoint") != null }.getOrDefault(false))
        }?.apply { isAccessible = true } ?: return@runCatching

        fun extractBrowseId(fragment: Any?): String? {
            if (fragment == null) return null
            val endpoint = runCatching { endpointField.get(fragment) }.getOrNull() ?: return null
            return runCatching {
                val hasBrowse = endpoint.javaClass.getMethod("hasBrowseEndpoint").invoke(endpoint) as? Boolean
                if (hasBrowse == true) {
                    val be = endpoint.javaClass.getMethod("getBrowseEndpoint").invoke(endpoint)
                    be?.javaClass?.getMethod("getBrowseId")?.invoke(be) as? String
                } else {
                    null
                }
            }.getOrNull()
        }

        XposedBridge.hookMethod(
            onCreateView,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val view = param.result as? View ?: return
                    val fragment = param.thisObject ?: return
                    val page = object : NavigationBar.BrowsePage {
                        override fun patch_getBrowseId(): String? = extractBrowseId(fragment)
                        override fun patch_showBrowseId() {}
                    }
                    DailyLimitFeedBlocker.onBrowseViewCreated(page, view)
                    DailyLimitFeedBlocker.setBrowsePage(page, extractBrowseId(fragment))
                }
            },
        )

        val endpointSetter = onCreateView.declaringClass.declaredMethods.firstOrNull { m ->
            m.returnType == Void.TYPE &&
                m.parameterTypes.size == 1 &&
                m.parameterTypes[0] == endpointField.type
        }
        if (endpointSetter != null) {
            XposedBridge.hookMethod(
                endpointSetter,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val fragment = param.thisObject ?: return
                        val page = object : NavigationBar.BrowsePage {
                            override fun patch_getBrowseId(): String? = extractBrowseId(fragment)
                            override fun patch_showBrowseId() {}
                        }
                        DailyLimitFeedBlocker.setBrowsePage(page, extractBrowseId(fragment))
                    }
                },
            )
        }
    }.onFailure {
        PatcherLog.info(it) { "NexFusion YouTube: DailyLimit browse hook skipped" }
    }
}
