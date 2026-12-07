package io.github.a092devs.nexfusion.morphe.music.layout.miniplayer

import app.morphe.extension.music.patches.EnableForcedMiniplayerPatch
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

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

    runCatching {
        MinimizedPlayerFingerprint.hookMethod(
            scopedHook(DexMethod("Ljava/lang/Boolean;->booleanValue()Z").toMember()) {
                after { param ->
                    val original = param.result as? Boolean ?: return@after
                    param.result = EnableForcedMiniplayerPatch.enableForcedMiniplayerPatch(original)
                }
            }
        )
    }
}
