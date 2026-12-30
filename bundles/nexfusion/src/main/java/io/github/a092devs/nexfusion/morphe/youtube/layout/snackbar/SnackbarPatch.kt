package io.github.a092devs.nexfusion.morphe.youtube.layout.snackbar

import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.text.Layout
import android.view.View
import android.widget.FrameLayout
import app.morphe.extension.shared.settings.preference.ColorPickerPreference
import app.morphe.extension.shared.settings.preference.ColorPickerWithOpacitySliderPreference
import app.morphe.extension.youtube.patches.SnackbarPatch
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableStringOverride
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.textComponentPatch
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.ambientmode.LithoOnBoundsChangeFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.ambientmode.LithoOnBoundsChangeLegacyFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_30_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

private object SnackbarDisplayFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_INTERFACE, parameters = emptyList(), returnType = "Z"),
        methodCall(
            definingClass = "Lcom/google/android/apps/youtube/app/common/ui/bottomui/BottomUiContainer;",
            parameters = listOf("L", "L", "L"),
            returnType = "V",
        ),
        fieldAccess(
            opcode = Opcode.IPUT_BOOLEAN,
            definingClass = "Lcom/google/android/apps/youtube/app/common/ui/bottomui/BottomUiContainer;",
            type = "Z",
        ),
    ),
)

private val snackbarShouldDisplayMethod = findMethodDirect {
    SnackbarDisplayFingerprint.instructionMatches[0].instruction.methodRef!!
}

private object LithoSnackbarLayoutFingerprint : Fingerprint(
    returnType = "Landroid/view/View;",
    parameters = listOf("Landroid/view/LayoutInflater;", "Landroid/view/ViewGroup;", "Landroid/os/Bundle;"),
    filters = listOf(
        fieldAccess(definingClass = "this", opcode = Opcode.IPUT_OBJECT, type = "Landroid/widget/FrameLayout;"),
    ),
    strings = listOf(
        "instance_action_bar_color",
        "instance_status_bar_color",
        "instance_activated_text_color",
        "instance_secondary_text_color",
    ),
)

private val lithoSnackbarFrameField = findFieldDirect {
    LithoSnackbarLayoutFingerprint.instructionMatches[0].instruction.fieldRef!!
}

private object LithoSnackbarFingerprint : Fingerprint(
    returnType = "Landroid/view/View;",
    parameters = listOf("L", "L"),
    filters = listOf(
        resourceLiteral(ResourceType.LAYOUT, "inset_elements_wrapper"),
        methodCall(definingClass = "Landroid/widget/FrameLayout;", name = "setOutlineProvider"),
        methodCall(
            definingClass = "Landroid/widget/FrameLayout;",
            name = "setBackgroundColor",
            location = MatchAfterWithin(6),
        ),
        opcode(Opcode.RETURN_OBJECT, MatchAfterWithin(6)),
    ),
)

private object QuantumSnackbarFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/libraries/quantum/snackbar/Snackbar;",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    parameters = listOf("Landroid/content/Context;", "Landroid/util/AttributeSet;"),
    filters = listOf(methodCall(opcode = Opcode.INVOKE_DIRECT, name = "<init>")),
)

private object MaterialSnackbarFingerprint : Fingerprint(
    definingClass = $$"Lcom/google/android/material/snackbar/Snackbar$SnackbarLayout;",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    parameters = listOf("Landroid/content/Context;", "Landroid/util/AttributeSet;"),
    filters = listOf(methodCall(opcode = Opcode.INVOKE_DIRECT, name = "<init>")),
)

private object AppSnackbarFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/app/common/ui/bottomui/AppSnackbar;",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    parameters = listOf("Landroid/content/Context;"),
    filters = listOf(methodCall(opcode = Opcode.INVOKE_DIRECT, name = "<init>")),
)

private object YouTubeSnackbarFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/app/common/ui/bottomui/YouTubeSnackbar;",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    parameters = listOf("Landroid/content/Context;", "Landroid/util/AttributeSet;", "I"),
    filters = listOf(methodCall(opcode = Opcode.INVOKE_DIRECT, name = "<init>")),
)

private object MealbarFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/app/common/ui/bottomui/Mealbar;",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    parameters = listOf("Landroid/content/Context;", "Landroid/util/AttributeSet;", "I"),
    filters = listOf(methodCall(opcode = Opcode.INVOKE_DIRECT, name = "<init>")),
)

private object LithoTextDrawableDrawFingerprint : Fingerprint(
    name = "draw",
    returnType = "V",
    parameters = listOf("Landroid/graphics/Canvas;"),
    filters = listOf(
        methodCall(smali = "Landroid/text/Layout;->draw(Landroid/graphics/Canvas;Landroid/graphics/Path;Landroid/graphics/Paint;I)V"),
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Landroid/text/Layout;"),
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Ljava/lang/CharSequence;"),
    ),
)

private val lithoTextDrawableLayoutField = findFieldDirect {
    LithoTextDrawableDrawFingerprint.instructionMatches[1].instruction.fieldRef!!
}

private val lithoTextDrawableTextField = findFieldDirect {
    LithoTextDrawableDrawFingerprint.instructionMatches[2].instruction.fieldRef!!
}

val Snackbar = patch(
    name = "Snackbar",
    description = "Adds options to hide the snackbar, draw it as glass, or change its colors and shape.",
    use = false,
) {
    dependsOn(
        VersionCheck,
        textComponentPatch,
    )

    PreferenceScreen.GENERAL.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_snackbar_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_hide_snackbar"),
                SwitchPreference("morphe_snackbar_glass", titleKey = "morphe_snackbar_screen_title", summary = true),
                SwitchPreference("morphe_custom_snackbar_theme", summary = true),
                TextPreference(
                    "morphe_custom_snackbar_color_dark",
                    tag = ColorPickerPreference::class.java,
                    inputType = InputType.TEXT_CAP_CHARACTERS,
                ),
                TextPreference(
                    "morphe_custom_snackbar_color_light",
                    tag = ColorPickerPreference::class.java,
                    inputType = InputType.TEXT_CAP_CHARACTERS,
                ),
                TextPreference(
                    "morphe_custom_snackbar_stroke_color",
                    tag = ColorPickerWithOpacitySliderPreference::class.java,
                    inputType = InputType.TEXT_CAP_CHARACTERS,
                ),
                TextPreference(
                    "morphe_custom_snackbar_corner_radius",
                    titleKey = "morphe_corner_radius_title",
                    inputType = InputType.NUMBER,
                ),
            ),
        )
    )

    runCatching {
        SnackbarDisplayFingerprint.hookMethod(
            scopedHook(::snackbarShouldDisplayMethod.method) {
                after { param ->
                    val show = param.result as? Boolean ?: return@after
                    param.result = SnackbarPatch.hideSnackbar(show)
                }
            }
        )
    }

    runCatching {
        val frameField = ::lithoSnackbarFrameField.field.apply { isAccessible = true }
        LithoSnackbarLayoutFingerprint.hookMethod {
            after { param ->
                val frame = param.thisObject?.let { frameField.get(it) } as? FrameLayout
                SnackbarPatch.hideLithoSnackbar(frame)
            }
        }
    }

    runCatching {
        MealbarFingerprint.hookMethod {
            after { param ->
                (param.thisObject as? View)?.let(SnackbarPatch::hideSnackbarView)
            }
        }
    }

    arrayOf(
        QuantumSnackbarFingerprint,
        MaterialSnackbarFingerprint,
        AppSnackbarFingerprint,
        YouTubeSnackbarFingerprint,
    ).forEach { fp ->
        runCatching {
            fp.hookMethod {
                after { param ->
                    (param.thisObject as? View)?.let(SnackbarPatch::onSnackbarCreated)
                }
            }
        }
    }

    runCatching {
        LithoSnackbarFingerprint.hookMethod {
            after { param ->
                (param.result as? FrameLayout)?.let(SnackbarPatch::onLithoSnackbarCreated)
            }
        }
    }

    runCatching {
        val activeDrawable = ThreadLocal<Drawable?>()
        val boundsFp = if (is_21_30_or_greater) LithoOnBoundsChangeFingerprint else LithoOnBoundsChangeLegacyFingerprint
        boundsFp.hookMethod {
            before { activeDrawable.set(it.thisObject as? Drawable) }
            after { activeDrawable.remove() }
        }
        boundsFp.hookMethod(
            scopedHook(DexMethod("Landroid/graphics/Paint;->setColor(I)V").toMember()) {
                before { param ->
                    val drawable = activeDrawable.get() ?: return@before
                    val color = param.args[0] as? Int ?: return@before
                    param.args[0] = SnackbarPatch.getLithoColor(drawable, color)
                }
            }
        )
    }

    hookSpannableStringOverride(SnackbarPatch::setLithoTextColor)

    runCatching {
        val layoutField = ::lithoTextDrawableLayoutField.field.apply { isAccessible = true }
        val textField = ::lithoTextDrawableTextField.field.apply { isAccessible = true }
        LithoTextDrawableDrawFingerprint.hookMethod {
            before { param ->
                val drawable = param.thisObject as? Drawable ?: return@before
                val layout = layoutField.get(drawable) as? Layout
                val text = textField.get(drawable) as? CharSequence
                SnackbarPatch.setLithoTextDrawColor(drawable, layout, text)
            }
        }
    }
}
