package io.github.a092devs.nexfusion.morphe.music.layout.miniplayer

import app.morphe.extension.music.patches.EnableForcedMiniplayerPatch
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch

private object MinimizedPlayerFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "L"),
    filters = listOf(string("w_st")),
)

val EnableForcedMiniplayer = patch(
    name = "Enable forced miniplayer",
    description = "Adds an option to enable forced miniplayer when switching between music videos, podcasts, or songs.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_enable_forced_miniplayer", summary = true),
    )

    // Note: Do NOT hook java.lang.Boolean.booleanValue() via Xposed/scopedHook because
    // LSPosed's own hook dispatcher unboxes Booleans and causes infinite recursion.
    runCatching {
        MinimizedPlayerFingerprint.hookMethod {
            before { param ->
                for (i in param.args.indices) {
                    val original = param.args[i] as? Boolean ?: continue
                    param.args[i] = EnableForcedMiniplayerPatch.enableForcedMiniplayerPatch(original)
                }
            }
        }
    }
}
