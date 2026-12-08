/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3397
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package io.github.a092devs.nexfusion.morphe.youtube.interaction.pictureinpicture

import app.morphe.extension.youtube.patches.PictureinPictureButtonPatch as PictureinPictureButtonExt
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay.addPlayerOverlayPreferences
import io.github.a092devs.nexfusion.morphe.youtube.layout.flyout.flyoutPatch
import io.github.a092devs.nexfusion.patch

val PictureinPictureButton = patch(
    name = "Picture-in-picture button",
    description = "Adds an option to display a picture-in-picture button in the video player.",
    use = false,
) {
    dependsOn(flyoutPatch)

    setExtensionIsPatchIncluded(PictureinPictureButtonExt::class.java)

    addPlayerOverlayPreferences(
        SwitchPreference("morphe_pip_button_overlay"),
        SwitchPreference("morphe_pip_button_flyout"),
    )
}
