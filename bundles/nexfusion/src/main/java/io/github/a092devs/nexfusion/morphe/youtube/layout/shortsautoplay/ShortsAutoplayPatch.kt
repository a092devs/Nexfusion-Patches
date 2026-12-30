package io.github.a092devs.nexfusion.morphe.youtube.layout.shortsautoplay

import app.morphe.extension.youtube.patches.ShortsAutoplayPatch
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.layout.flyout.flyoutPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_18_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private object ReelEnumConstructorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.STATIC, AccessFlags.CONSTRUCTOR),
    filters = listOf(
        string("REEL_LOOP_BEHAVIOR_UNKNOWN"),
        string("REEL_LOOP_BEHAVIOR_SINGLE_PLAY"),
        string("REEL_LOOP_BEHAVIOR_REPEAT"),
        string("REEL_LOOP_BEHAVIOR_END_SCREEN"),
        opcode(io.github.a092devs.nexfusion.morphe.Opcode.RETURN_VOID)
    )
)

private object ReelPlaybackRepeatParentFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        methodCall("Lj$/time/Instant;->toEpochMilli()J"),
        string("r_tr")
    )
)

private val reelPlaybackRepeatMethod = findMethodDirect {
    val enumClassName = ReelEnumConstructorFingerprint.run().declaredClassName
    val parentClass = ReelPlaybackRepeatParentFingerprint.run().declaredClass!!
    parentClass.methods.first { m ->
        m.returnTypeName == "void" && m.paramCount == 1 &&
            m.invokes.any { it.name == "isDone" || it.name == "ofNullable" } &&
            m.invokes.any { it.returnTypeName == enumClassName }
    }
}

private val reelEnumLookupMethod = findMethodDirect {
    val enumClassName = ReelEnumConstructorFingerprint.run().declaredClassName
    reelPlaybackRepeatMethod().invokes.first { it.returnTypeName == enumClassName }
}

val ShortsAutoplay = patch(
    name = "Shorts autoplay",
    description = "Adds options to automatically play the next Short, and a Shorts player menu item to turn it on or off.",
    use = false,
) {
    dependsOn(
        VersionCheck,
        flyoutPatch,
    )

    PreferenceScreen.SHORTS.addPreferences(
        SwitchPreference("morphe_shorts_autoplay", summary = true),
        SwitchPreference("morphe_shorts_autoplay_background", summary = true),
        SwitchPreference("morphe_shorts_autoplay_flyout_button", summary = true)
    )

    setExtensionIsPatchIncluded(ShortsAutoplayPatch::class.java)

    val enumClass = classLoader.loadClass(ReelEnumConstructorFingerprint.dexMethod.className)
    val firstEnum = enumClass.enumConstants?.firstOrNull() as? Enum<*>
    if (firstEnum != null) {
        ShortsAutoplayPatch.setYTShortsRepeatEnum(firstEnum)
    }

    ::reelPlaybackRepeatMethod.hookMethod(scopedHook(::reelEnumLookupMethod.method) {
        after { param ->
            val current = param.result as? Enum<*> ?: return@after
            val updated = ShortsAutoplayPatch.changeShortsRepeatBehavior(current)
            if (!is_21_18_or_greater && ShortsAutoplayPatch.isAutoPlay(updated)) {
                param.result = updated
            } else {
                param.result = updated
            }
        }
    })
}
