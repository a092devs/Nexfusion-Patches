package io.github.a092devs.nexfusion.morphe.youtube.layout.formfactor

import app.morphe.extension.youtube.patches.ChangeFormFactorPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.noTitleUnsortedPreferenceCategory
import io.github.a092devs.nexfusion.morphe.youtube.misc.contexthook.Endpoint
import io.github.a092devs.nexfusion.morphe.youtube.misc.contexthook.addBrowseClientFormFactorHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.contexthook.addClientFormFactorHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.contexthook.clientContextHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object FormFactorEnumConstructorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.STATIC, AccessFlags.CONSTRUCTOR),
    strings = listOf(
        "UNKNOWN_FORM_FACTOR",
        "SMALL_FORM_FACTOR",
        "LARGE_FORM_FACTOR",
        "AUTOMOTIVE_FORM_FACTOR",
    ),
)

private val InnerTubeFormFactorField = findFieldDirect {
    val enumType = "L${FormFactorEnumConstructorFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "L",
        parameters = listOf(),
        filters = listOf(
            fieldAccess(definingClass = "Landroid/os/Build;", name = "MODEL"),
            fieldAccess(definingClass = enumType, type = "I", location = MatchAfterWithin(50)),
        ),
    ).instructionMatches.last().instruction.fieldRef!!
}

private object ResponsiveContainerPropertiesToStringFingerprint : Fingerprint(
    name = "toString",
    strings = listOf("ResponsiveContainerProperties{usingResponsiveContainerConfiguration="),
)

private val ResponsiveContainerPropertiesMethod = findMethodDirect {
    val propsType = "L${ResponsiveContainerPropertiesToStringFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        returnType = propsType,
        parameters = listOf("I", "I"),
    )()
}

val ChangeFormFactor = patch(
    name = "Change form factor",
    description = "Adds options to change the UI appearance to a phone, tablet, or automotive device, " +
        "and to use the automotive layout and auto-hide the navigation bar on a car display.",
    use = false,
) {
    dependsOn(clientContextHookPatch)

    PreferenceScreen.GENERAL.addPreferences(
        noTitleUnsortedPreferenceCategory(
            ListPreference("morphe_change_form_factor"),
            SwitchPreference("morphe_change_form_factor_car_display"),
            SwitchPreference("morphe_change_form_factor_car_display_hide_navigation_bar"),
            TextPreference(
                "morphe_change_form_factor_car_display_hide_navigation_bar_delay",
                inputType = InputType.NUMBER,
            ),
            SwitchPreference("morphe_change_form_factor_car_display_any"),
        )
    )

    runCatching {
        val formFactorField = ::InnerTubeFormFactorField.field.apply { isAccessible = true }
        val enumType = "L${formFactorField.declaringClass.name.replace('.', '/')};"
        Fingerprint(
            accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
            returnType = "L",
            parameters = listOf(),
            filters = listOf(
                fieldAccess(definingClass = "Landroid/os/Build;", name = "MODEL"),
                fieldAccess(definingClass = enumType, type = "I", location = MatchAfterWithin(50)),
            ),
        ).hookMethod {
            after { param ->
                val obj = param.result ?: return@after
                runCatching {
                    val cur = formFactorField.getInt(obj)
                    val updated = ChangeFormFactorPatch.getUniversalFormFactor(cur)
                    if (updated != cur) {
                        formFactorField.setInt(obj, updated)
                    }
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "ChangeFormFactor: InnerTubeClientConfig hook skipped" } }

    setOf(
        Endpoint.GET_WATCH,
        Endpoint.NEXT,
        Endpoint.GUIDE,
        Endpoint.REEL,
    ).forEach { endpoint ->
        addClientFormFactorHook(endpoint, ChangeFormFactorPatch::replaceBrokenFormFactor)
    }

    addBrowseClientFormFactorHook(ChangeFormFactorPatch::replaceBrowseFormFactor)

    runCatching {
        ::ResponsiveContainerPropertiesMethod.hookMethod {
            before { param ->
                val w = param.args.getOrNull(0) as? Int ?: return@before
                param.args[0] = ChangeFormFactorPatch.getResponsiveContainerWidth(w)
            }
        }
    }.onFailure { PatcherLog.info(it) { "ChangeFormFactor: ResponsiveContainerProperties hook skipped" } }

    runCatching {
        val listField = ::RepeatedItemSectionListField.field.apply { isAccessible = true }
        val getMethod = java.util.List::class.java.getMethod("get", Int::class.javaPrimitiveType)
        RepeatedItemSectionRendererFingerprint.hookMethod(
            io.github.a092devs.nexfusion.scopedHook(getMethod) {
                before { param ->
                    val list = param.thisObject as? List<*> ?: return@before
                    val idx = param.args.firstOrNull() as? Int ?: return@before
                    if (!ChangeFormFactorPatch.checkItemSectionRenderer(list, idx)) {
                        param.result = null
                    }
                }
            }
        )
    }.onFailure { PatcherLog.info(it) { "ChangeFormFactor: RepeatedItemSectionRenderer skipped" } }
}

private object RepeatedItemSectionRendererFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
    returnType = "V",
    strings = listOf("Number of sectionList models must be equal to the number of section states"),
    filters = listOf(
        fieldAccess(opcode = io.github.a092devs.nexfusion.morphe.Opcode.IGET_OBJECT, type = "Ljava/util/List;"),
        io.github.a092devs.nexfusion.morphe.methodCall(definingClass = "Ljava/util/List;", name = "get"),
    ),
)

private val RepeatedItemSectionListField = findFieldDirect {
    RepeatedItemSectionRendererFingerprint.instructionMatches.first().instruction.fieldRef!!
}
