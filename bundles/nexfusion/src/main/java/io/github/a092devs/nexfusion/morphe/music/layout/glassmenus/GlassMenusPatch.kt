package io.github.a092devs.nexfusion.morphe.music.layout.glassmenus

import android.app.Dialog
import android.graphics.drawable.Drawable
import app.morphe.extension.shared.patches.glassmenus.GlassMenusPatch as GlassMenusExt
import app.morphe.extension.shared.ui.SheetBottomDialog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.layout.glassmenus.BottomSheetDialogOnAttachedToWindowFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.layout.glassmenus.DialogFragmentOnStartFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.ambientmode.LithoOnBoundsChangeFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.ambientmode.LithoOnBoundsChangeLegacyFingerprint
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

val GlassMenus = patch(
    name = "Glass menus",
    description = "Adds an option to show menus as frosted glass with blurred backgrounds on Android 12+.",
    use = false,
) {
    PreferenceScreen.GENERAL.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_glass_menus_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_glass_menus", summary = true),
                NonInteractivePreference(
                    key = "morphe_glass_menus_opacity",
                    titleKey = "morphe_glass_opacity_title",
                    tag = app.morphe.extension.shared.settings.preference.SeekBarPreference::class.java,
                    selectable = true,
                ),
                NonInteractivePreference(
                    key = "morphe_glass_menus_blur",
                    tag = app.morphe.extension.shared.settings.preference.SeekBarPreference::class.java,
                    selectable = true,
                ),
                NonInteractivePreference(
                    key = "morphe_glass_menus_dim",
                    tag = app.morphe.extension.shared.settings.preference.SeekBarPreference::class.java,
                    selectable = true,
                ),
            ),
        )
    )

    setExtensionIsPatchIncluded(GlassMenusExt::class.java)

    runCatching {
        BottomSheetDialogOnAttachedToWindowFingerprint.hookMethod {
            before { param ->
                val dialog = param.thisObject as? Dialog ?: return@before
                GlassMenusExt.onBottomSheetDialog(dialog)
            }
        }
    }

    runCatching {
        val showMethod = DexMethod("Landroid/app/Dialog;->show()V").toMember()
        DialogFragmentOnStartFingerprint.hookMethod(scopedHook(showMethod) {
            after { param ->
                val dialog = param.thisObject as? Dialog ?: return@after
                GlassMenusExt.onDialogShown(dialog)
            }
        })
    }

    runCatching {
        val createSlideDialog = SheetBottomDialog::class.java.methods.firstOrNull {
            it.name == "createSlideDialog"
        }
        if (createSlideDialog != null) {
            io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
                createSlideDialog,
                object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val dialog = param.result as? Dialog ?: return
                        GlassMenusExt.onSlideDialog(dialog)
                    }
                }
            )
        }
    }

    runCatching {
        val lithoBoundsChangeFingerprint = if (runCatching { LithoOnBoundsChangeFingerprint.method }.isSuccess) {
            LithoOnBoundsChangeFingerprint
        } else {
            LithoOnBoundsChangeLegacyFingerprint
        }
        val activeLithoDrawable = ThreadLocal<Drawable?>()
        lithoBoundsChangeFingerprint.hookMethod {
            before { activeLithoDrawable.set(it.thisObject as? Drawable) }
            after { activeLithoDrawable.remove() }
        }
        lithoBoundsChangeFingerprint.hookMethod(
            scopedHook(DexMethod("Landroid/graphics/Paint;->setColor(I)V").toMember()) {
                before { param ->
                    val drawable = activeLithoDrawable.get() ?: return@before
                    val color = param.args[0] as? Int ?: return@before
                    GlassMenusExt.onLithoBackgroundColor(drawable, color)
                }
            }
        )
    }
}
