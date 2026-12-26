package io.github.a092devs.nexfusion.life360

import io.github.a092devs.nexfusion.AppPatchInfo
import io.github.a092devs.nexfusion.AppTarget
import io.github.a092devs.nexfusion.PatchBundle

/** Entry point of the bundle, named by `nexfusionBundle.entry`. */
object Life360Patches : PatchBundle {
    override val apps = listOf(
        AppPatchInfo(
            appName = "Life360",
            packageName = "com.life360.android.safetymapd",
            patches = arrayOf(UnlockPlatinum),
            targets = listOf(AppTarget("26.48.0")),
            // Life360 brand purple.
            appIconColor = 0xFF4B2A85.toInt(),
        ),
    )
}
