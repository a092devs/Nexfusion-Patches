package io.github.a092devs.nexfusion.morphe.youtube.layout.shortsincognito

import app.morphe.extension.youtube.patches.EnableShortsIncognitoScrollingPatch
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.contexthook.Endpoint
import io.github.a092devs.nexfusion.morphe.youtube.misc.contexthook.addUserIncognitoHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.contexthook.clientContextHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object ReelSoftRefreshFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        literal(45681255L)
    )
)

val EnableShortsIncognitoScrolling = patch(
    name = "Enable Shorts scrolling in incognito",
    description = "Adds an option to scroll through Shorts while in incognito mode.",
    use = false,
) {
    dependsOn(clientContextHookPatch)

    PreferenceScreen.SHORTS.addPreferences(
        SwitchPreference("morphe_enable_shorts_incognito_scrolling", summary = true),
    )

    addUserIncognitoHook(Endpoint.REEL) {
        EnableShortsIncognitoScrollingPatch.overrideIncognito(it)
    }

    ReelSoftRefreshFingerprint.hookMethod {
        before { param ->
            if (EnableShortsIncognitoScrollingPatch.disableSoftRefresh()) {
                param.result = null
            }
        }
    }
}
