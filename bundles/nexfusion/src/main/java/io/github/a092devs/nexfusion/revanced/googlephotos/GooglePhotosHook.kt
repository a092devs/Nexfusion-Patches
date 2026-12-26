package io.github.a092devs.nexfusion.revanced.googlephotos

import io.github.a092devs.nexfusion.nexfusion.common.createAmoledThemePatch
import io.github.a092devs.nexfusion.revanced.googlephotos.misc.backup.EnableDCIMFoldersBackupControl
import io.github.a092devs.nexfusion.revanced.googlephotos.misc.features.SpoofFeaturesPatch

val GooglePhotosAmoledTheme = createAmoledThemePatch("Google Photos")

val GooglePhotosPatches = arrayOf(
    SpoofFeaturesPatch,
    EnableDCIMFoldersBackupControl,
    GooglePhotosAmoledTheme,
)
