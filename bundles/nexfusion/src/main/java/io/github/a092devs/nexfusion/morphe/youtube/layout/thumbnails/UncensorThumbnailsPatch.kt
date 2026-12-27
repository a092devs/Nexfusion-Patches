package io.github.a092devs.nexfusion.morphe.youtube.layout.thumbnails

import app.morphe.extension.youtube.patches.UncensorThumbnailsPatch
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.layout.dearrow.GlideRequestBuilderLoadGenericFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.misc.imageurlhook.addImageUrlHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.imageurlhook.cronetImageUrlHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.patch

val UncensorThumbnails = patch(
    name = "Uncensor thumbnails",
    description = "Adds an option to show the thumbnails that YouTube blurs as sensitive content without the blur.",
    use = false,
) {
    dependsOn(
        SettingsHook,
        cronetImageUrlHookPatch,
    )

    PreferenceScreen.FEED.addPreferences(
        SwitchPreference("morphe_uncensor_thumbnails", summary = true),
    )

    addImageUrlHook(UncensorThumbnailsPatch::overrideImageURL, highPriority = true)

    runCatching {
        GlideRequestBuilderLoadGenericFingerprint.hookMethod {
            before { param ->
                val arg = param.args?.getOrNull(0) ?: return@before
                param.args[0] = UncensorThumbnailsPatch.overrideImageModel(arg)
            }
        }
    }
}
