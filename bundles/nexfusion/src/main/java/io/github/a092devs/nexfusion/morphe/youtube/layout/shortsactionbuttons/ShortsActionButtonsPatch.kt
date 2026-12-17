package io.github.a092devs.nexfusion.morphe.youtube.layout.shortsactionbuttons

import android.view.View
import app.morphe.extension.youtube.patches.ShortsActionButtonsPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_21_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.patch

private object ShortsPlayerViewCreatedFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/view/View;", "Landroid/os/Bundle;"),
    filters = listOf(
        string("r_pfvc"),
    ),
)

private object ReelWatchFragmentClassFingerprint : Fingerprint(
    name = "<clinit>",
    filters = listOf(
        string("\$ReelSequenceControllerStateKey"),
    ),
)

private object ReelWatchFragmentStartPlaybackFingerprint : Fingerprint(
    classFingerprint = ReelWatchFragmentClassFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        string("r_fs"),
    ),
)

private object ClearScreenControllerFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        string("shorts_clear_mode_global_key"),
    ),
)

private object IsClearScreenActiveFingerprint : Fingerprint(
    classFingerprint = ClearScreenControllerFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        checkCast("Ljava/lang/Boolean;"),
        methodCall(definingClass = "Ljava/lang/Boolean;", name = "booleanValue"),
    ),
)

private object ClearScreenStateEnumFingerprint : Fingerprint(
    name = "<clinit>",
    filters = listOf(
        string("REEL_CONTENT_CLEAR_MODE_STATE_ACTIVE"),
        fieldAccess(opcode = Opcode.SPUT_OBJECT, location = MatchAfterWithin(5)),
    ),
)

private val clearScreenActiveStateFieldRef = findFieldDirect {
    ClearScreenStateEnumFingerprint.instructionMatches.last().instruction.fieldRef!!
}

private val setClearScreenStateMethodRef = findMethodDirect {
    val enumType = ClearScreenStateEnumFingerprint().declaredClass!!.descriptor
    val controllerType = ClearScreenControllerFingerprint().declaredClass!!.descriptor
    Fingerprint(
        classFingerprint = ReelWatchFragmentClassFingerprint,
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf(enumType),
        filters = listOf(
            fieldAccess(type = controllerType, opcode = Opcode.IGET_OBJECT),
            methodCall(definingClass = controllerType, returnType = "V"),
        ),
    )()
}

private val clearScreenControllerFieldRef = findFieldDirect {
    val enumType = ClearScreenStateEnumFingerprint().declaredClass!!.descriptor
    val controllerType = ClearScreenControllerFingerprint().declaredClass!!.descriptor
    Fingerprint(
        classFingerprint = ReelWatchFragmentClassFingerprint,
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf(enumType),
        filters = listOf(
            fieldAccess(type = controllerType, opcode = Opcode.IGET_OBJECT),
            methodCall(definingClass = controllerType, returnType = "V"),
        ),
    ).instructionMatches.first().instruction.fieldRef!!
}

val ShortsActionButtons = patch(
    name = "Shorts action buttons",
    description = "Adds Clear Screen and Download buttons and the view count to the Shorts player. " +
        "The Clear Screen button works with YouTube 21.20 and newer.",
    use = false,
) {
    dependsOn(
        VideoInformationPatch,
        VersionCheck,
    )

    setExtensionIsPatchIncluded(ShortsActionButtonsPatch::class.java)

    runCatching {
        ShortsPlayerViewCreatedFingerprint.hookMethod {
            before { param ->
                val view = param.args.getOrNull(0) as? View ?: return@before
                ShortsActionButtonsPatch.onShortsViewCreated(view)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "ShortsActionButtons: ShortsPlayerViewCreatedFingerprint skipped" }
    }

    if (is_21_21_or_greater) {
        PreferenceScreen.addShortsPlayerPreferences(
            SwitchPreference("morphe_shorts_clear_screen_button"),
        )

        runCatching {
            val activeState = ::clearScreenActiveStateFieldRef.field.apply { isAccessible = true }.get(null)
            val setClearScreenMethod = ::setClearScreenStateMethodRef.method
            val controllerField = ::clearScreenControllerFieldRef.field.apply { isAccessible = true }
            val isClearScreenActiveMethod = IsClearScreenActiveFingerprint.method

            ReelWatchFragmentStartPlaybackFingerprint.hookMethod {
                before { param ->
                    val fragment = param.thisObject ?: return@before
                    ShortsActionButtonsPatch.setReelWatchFragment(
                        object : ShortsActionButtonsPatch.ReelWatchFragment {
                            override fun patch_enterClearScreen() {
                                setClearScreenMethod.invoke(fragment, activeState)
                            }

                            override fun patch_isClearScreenActive(): Boolean {
                                val controller = controllerField.get(fragment) ?: return false
                                return isClearScreenActiveMethod.invoke(controller) as? Boolean ?: false
                            }
                        },
                    )
                }
            }

            val isIncluded = ShortsActionButtonsPatch::class.java.getDeclaredMethod("isClearScreenIncluded")
            XposedBridge.hookMethod(isIncluded, XC_MethodReplacement.returnConstant(true))
        }.onFailure {
            PatcherLog.info(it) { "ShortsActionButtons: Clear screen hooks skipped" }
        }
    }

    PreferenceScreen.addShortsPlayerPreferences(
        SwitchPreference("morphe_shorts_download_action_button"),
        SwitchPreference("morphe_shorts_view_count", summary = true),
    )
}
