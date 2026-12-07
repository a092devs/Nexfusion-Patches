package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.endscreensuggestedvideo

import app.morphe.extension.youtube.patches.HideEndScreenSuggestedVideoPatch
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object AutoNavConstructorFingerprint : Fingerprint(
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    strings = listOf("main_app_autonav")
)

private object AutoNavStatusFingerprint : Fingerprint(
    classFingerprint = AutoNavConstructorFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf()
)

private object RemoveOnLayoutChangeListenerFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IPUT,
            type = "I"
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = listOf(),
            returnType = "V",
            location = MatchAfterWithin(3)
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            definingClass = "Lcom/google/android/apps/youtube/app/common/player/overlay/YouTubePlayerOverlaysLayout;",
            name = "removeOnLayoutChangeListener",
            returnType = "V"
        )
    )
)

private val autoNavStatusMethodRef = findMethodDirect {
    AutoNavStatusFingerprint()
}

private val endScreenMethodRef = findMethodDirect {
    val autoNavClass = AutoNavStatusFingerprint().className
    val autoNavName = AutoNavStatusFingerprint().name
    val endScreenMethodData = RemoveOnLayoutChangeListenerFingerprint.instructionMatches[1].instruction.methodRef!!
    Fingerprint(
        definingClass = endScreenMethodData.className,
        name = endScreenMethodData.name,
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf(),
        filters = listOf(
            fieldAccess(
                opcode = Opcode.IGET_OBJECT,
                definingClass = "this",
                type = "L${autoNavClass.replace('.', '/')};"
            ),
            methodCall(
                opcode = Opcode.INVOKE_VIRTUAL,
                name = autoNavName,
                definingClass = "L${autoNavClass.replace('.', '/')};",
                location = MatchAfterWithin(3)
            )
        )
    )()
}

private val endScreenAutoNavFieldRef = findFieldDirect {
    val autoNavClass = AutoNavStatusFingerprint().className
    val autoNavName = AutoNavStatusFingerprint().name
    val endScreenMethodData = RemoveOnLayoutChangeListenerFingerprint.instructionMatches[1].instruction.methodRef!!
    val fp = Fingerprint(
        definingClass = endScreenMethodData.className,
        name = endScreenMethodData.name,
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf(),
        filters = listOf(
            fieldAccess(
                opcode = Opcode.IGET_OBJECT,
                definingClass = "this",
                type = "L${autoNavClass.replace('.', '/')};"
            ),
            methodCall(
                opcode = Opcode.INVOKE_VIRTUAL,
                name = autoNavName,
                definingClass = "L${autoNavClass.replace('.', '/')};",
                location = MatchAfterWithin(3)
            )
        )
    )
    fp.instructionMatches.first().instruction.fieldRef!!
}

val HideEndScreenSuggestedVideo = patch(
    name = "Hide end screen suggested video",
    description = "Adds an option to hide the suggested video at the end of videos.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_hide_end_screen_suggested_video", summary = true),
    )

    runCatching {
        val autoNavField = ::endScreenAutoNavFieldRef.field
        val autoNavStatusMethod = ::autoNavStatusMethodRef.method
        ::endScreenMethodRef.hookMethod {
            before { param ->
                if (!HideEndScreenSuggestedVideoPatch.hideEndScreenSuggestedVideo()) return@before
                val instance = param.thisObject ?: return@before
                val autoNavObj = autoNavField.get(instance) ?: return@before
                val isAutoNavOn = autoNavStatusMethod.invoke(autoNavObj) as? Boolean ?: return@before
                if (!isAutoNavOn) {
                    param.result = null
                }
            }
        }
    }
}
