package io.github.a092devs.nexfusion.morphe.youtube.layout.disableupdates

import app.morphe.extension.youtube.patches.DisableLayoutUpdatesPatch
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.newInstance
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object CronetHeaderFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;"),
    filters = listOf(
        string("Accept-Encoding"),
        newInstance("Ljava/util/AbstractMap\$SimpleEntry;")
    )
)

val DisableLayoutUpdates = patch(
    name = "Disable layout updates",
    description = "Adds an option to disable server side layout updates and use an older UI.",
    use = false,
) {
    PreferenceScreen.MISC.addPreferences(
        SwitchPreference("morphe_disable_layout_updates", summary = true)
    )

    CronetHeaderFingerprint.hookMethod {
        before { param ->
            val name = param.args[0] as? String
            val value = param.args[1] as? String
            param.args[1] = DisableLayoutUpdatesPatch.disableLayoutUpdates(name, value)
        }
    }

    // Without cold config data, the server sends related videos of fullscreen for an older layout,
    // and the modern related video overlay is then shown half open over the seekbar (#5871).
    // If layout updates are not disabled the flags are not changed (#6797).
    insertLiteralOverride(45679300L, DisableLayoutUpdatesPatch::fixRelatedVideoOverlay)
    insertLiteralOverride(45689892L, DisableLayoutUpdatesPatch::fixRelatedVideoOverlay)
}
