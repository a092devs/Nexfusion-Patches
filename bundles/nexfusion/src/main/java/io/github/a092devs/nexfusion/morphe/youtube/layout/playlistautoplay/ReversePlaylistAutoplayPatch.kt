package io.github.a092devs.nexfusion.morphe.youtube.layout.playlistautoplay

import app.morphe.extension.youtube.patches.ReversePlaylistAutoplayPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.patch

private object NavigationIntentEnumFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.STATIC, AccessFlags.CONSTRUCTOR),
    filters = listOf(
        string("NEXT"),
        string("PREVIOUS"),
        string("AUTOPLAY"),
        string("AUTONAV"),
        string("JUMP"),
        methodCall(
            opcode = Opcode.INVOKE_DIRECT,
            definingClass = "this",
            name = "<init>",
            parameters = listOf("Ljava/lang/String;", "I", "L"),
        ),
        opcode(Opcode.RETURN_VOID),
    ),
)

private val navigationRequestClassRef = findFieldDirect {
    val enumType = NavigationIntentEnumFingerprint().declaredClass!!.descriptor
    val req = Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
        parameters = listOf(enumType, "L", "L"),
    )()
    val reqType = req.declaredClass!!.descriptor
    Fingerprint(
        definingClass = reqType,
        name = "<clinit>",
        filters = listOf(
            fieldAccess(type = reqType, opcode = Opcode.SPUT_OBJECT),
        ),
    ).instructionMatches.first().instruction.fieldRef!!
}

private val queueNavigationItemMethodRef = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    val enumType = NavigationIntentEnumFingerprint().declaredClass!!.descriptor
    val reqType = Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
        parameters = listOf(enumType, "L", "L"),
    )().declaredClass!!.descriptor
    Fingerprint(
        accessFlags = listOf(AccessFlags.PROTECTED, AccessFlags.FINAL),
        returnType = "L",
        parameters = listOf(reqType),
        filters = listOf(
            fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = reqType, type = enumType),
            methodCall(definingClass = enumType, name = "ordinal"),
        ),
    )()
}

private val queueNavigationEnumFieldRef = findFieldDirect {
    val enumType = NavigationIntentEnumFingerprint().declaredClass!!.descriptor
    val reqType = Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
        parameters = listOf(enumType, "L", "L"),
    )().declaredClass!!.descriptor
    Fingerprint(
        accessFlags = listOf(AccessFlags.PROTECTED, AccessFlags.FINAL),
        returnType = "L",
        parameters = listOf(reqType),
        filters = listOf(
            fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = reqType, type = enumType),
            methodCall(definingClass = enumType, name = "ordinal"),
        ),
    ).instructionMatches.first().instruction.fieldRef!!
}

val ReversePlaylistAutoplay = patch(
    name = "Reverse playlist autoplay",
    description = "Adds an option to autoplay playlists in reverse order, from the last video to the first.",
    use = false,
) {
    dependsOn(VideoInformationPatch)

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_reverse_playlist_autoplay", summary = true),
    )

    runCatching {
        val queueMethod = ::queueNavigationItemMethodRef.member
        val enumField = ::queueNavigationEnumFieldRef.field.apply { isAccessible = true }
        val reqClass = ::navigationRequestClassRef.field.declaringClass
        val previousRequest = reqClass.declaredFields
            .filter { java.lang.reflect.Modifier.isStatic(it.modifiers) && it.type == reqClass }
            .firstOrNull { f ->
                f.isAccessible = true
                val reqObj = f.get(null) ?: return@firstOrNull false
                val enumVal = enumField.get(reqObj) as? Enum<*> ?: return@firstOrNull false
                enumVal.name == "PREVIOUS"
            }?.get(null)
        if (previousRequest != null) {
            queueMethod.hookMethod {
                before { param ->
                    val reqObj = param.args.getOrNull(0) ?: return@before
                    val enumVal = enumField.get(reqObj) as? Enum<*> ?: return@before
                    if (ReversePlaylistAutoplayPatch.shouldPlayPrevious(enumVal)) {
                        param.args[0] = previousRequest
                    }
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "ReversePlaylistAutoplay: hook skipped" }
    }
}
