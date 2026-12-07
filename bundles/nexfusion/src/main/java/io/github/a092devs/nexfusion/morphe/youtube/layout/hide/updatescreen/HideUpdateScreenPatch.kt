package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.updatescreen

import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_28_or_greater
import io.github.a092devs.nexfusion.patch

private object AppBlockingCheckResultConstructorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    parameters = listOf("Landroid/content/Intent;", "Z"),
    strings = listOf("AppBlockingCheckResult{intent=")
)

val HideUpdateScreen = patch(
    description = "Hides the YouTube undismissable 'Update your app' dialog if patching old versions of YouTube.",
    use = false,
) {
    dependsOn(VersionCheck)

    if (!is_20_28_or_greater) {
        runCatching {
            AppBlockingCheckResultConstructorFingerprint.hookMethod {
                before { param ->
                    param.args[0] = null
                }
            }
        }
    }
}
