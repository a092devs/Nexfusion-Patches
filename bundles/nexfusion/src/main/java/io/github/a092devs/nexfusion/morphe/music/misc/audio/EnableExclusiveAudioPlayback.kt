package io.github.a092devs.nexfusion.morphe.music.audio.exclusiveaudio

import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.music.misc.playservice.is_9_32_or_greater
import io.github.a092devs.nexfusion.morphe.music.misc.playservice.versionCheckPatch
import io.github.a092devs.nexfusion.patch

private val externalAudioRestrictionMethod = findMethodDirect {
    ExternalAudioRestrictionFingerprint.match().instructionMatches[0].instruction.methodRef!!
}

val EnableExclusiveAudioPlayback = patch(
    name = "Enable exclusive audio playback",
    description = "Enables the option to play audio without video.",
    use = false,
) {
    dependsOn(
        versionCheckPatch
    )
    val fingerprint = if (is_9_32_or_greater) {
        AllowExclusiveAudioPlaybackFingerprint
    } else {
        AllowExclusiveAudioPlaybackLegacyFingerprint
    }

    fingerprint.hookMethod(XC_MethodReplacement.returnConstant(true))

    runCatching {
        val inRestriction = ThreadLocal<Boolean>()
        ExternalAudioRestrictionFingerprint.hookMethod {
            before { inRestriction.set(true) }
            after { inRestriction.set(false) }
        }
        ::externalAudioRestrictionMethod.dexMethod.hookMethod {
            before {
                if (inRestriction.get() == true) {
                    it.result = false
                }
            }
        }
    }

    runCatching {
        ::audioVideoSwitchPremiumCheckMethod.dexMethod.hookMethod(XC_MethodReplacement.returnConstant(true))
    }
}
