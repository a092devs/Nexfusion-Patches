package io.github.a092devs.nexfusion.morphe.youtube.interaction.postimages

import app.morphe.extension.youtube.patches.OpenPostImagesFullscreenPatch
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.proto.elementProtoParserHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

val OpenPostImagesFullscreen = patch(
    name = "Open post images in fullscreen",
    description = "Adds an option to open the images of posts in fullscreen with one tap, instead of the posts feed.",
    use = false,
) {
    dependsOn(elementProtoParserHookPatch)

    PreferenceScreen.FEED.addPreferences(
        SwitchPreference("morphe_open_post_images_fullscreen", summary = true),
    )

    hookElement(OpenPostImagesFullscreenPatch::onElementLoaded)
}
