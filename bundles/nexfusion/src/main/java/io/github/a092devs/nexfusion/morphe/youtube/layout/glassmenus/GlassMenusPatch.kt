package io.github.a092devs.nexfusion.morphe.youtube.layout.glassmenus

import android.app.Dialog
import android.graphics.drawable.Drawable
import android.view.View
import app.morphe.extension.shared.patches.glassmenus.GlassMenusPatch as GlassMenusExt
import app.morphe.extension.shared.ui.SheetBottomDialog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.layout.flyout.flyoutPatch
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.ambientmode.LithoOnBoundsChangeFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.layout.hide.ambientmode.LithoOnBoundsChangeLegacyFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_05_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_30_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

internal object BottomSheetDialogClassFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(resourceLiteral(ResourceType.LAYOUT, "design_bottom_sheet_dialog"))
)

internal object BottomSheetDialogOnAttachedToWindowFingerprint : Fingerprint(
    classFingerprint = BottomSheetDialogClassFingerprint,
    name = "onAttachedToWindow",
    returnType = "V",
    parameters = listOf()
)

internal object DialogFragmentOnStartFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(definingClass = "Landroid/app/Dialog;", name = "show"),
        methodCall(definingClass = "Landroid/app/Dialog;", name = "getWindow", location = MatchAfterWithin(5)),
        methodCall(definingClass = "Landroid/view/Window;", name = "getDecorView", location = MatchAfterWithin(5))
    )
)

internal object AddToPlaylistCreateViewFingerprint : Fingerprint(
    returnType = "Landroid/view/View;",
    filters = listOf(resourceLiteral(ResourceType.LAYOUT, "playlist_add_to_fragment"))
)

internal object AccountSwitcherCreateViewFingerprint : Fingerprint(
    returnType = "Landroid/view/View;",
    parameters = listOf("Landroid/content/Context;"),
    filters = listOf(
        resourceLiteral(
            ResourceType.LAYOUT,
            if (is_21_05_or_greater) "fusion_account_selector_layout_old" else "fusion_account_selector_layout"
        ),
        methodCall(
            smali = "Landroid/view/LayoutInflater;->inflate(ILandroid/view/ViewGroup;)Landroid/view/View;",
            location = MatchAfterWithin(2)
        ),
    )
)

val GlassMenus = patch(
    name = "Glass menus",
    description = "Adds an option to show menus as frosted glass with blurred backgrounds on Android 12+.",
    use = false,
) {
    dependsOn(
        VersionCheck,
        flyoutPatch,
    )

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
        AddToPlaylistCreateViewFingerprint.hookMethod {
            after { param ->
                val view = param.result as? View ?: return@after
                GlassMenusExt.onAddToPlaylistView(view)
            }
        }
    }

    runCatching {
        AccountSwitcherCreateViewFingerprint.hookMethod {
            after { param ->
                val view = param.result as? View ?: return@after
                GlassMenusExt.onAccountSwitcherView(view)
            }
        }
    }

    runCatching {
        val lithoBoundsChangeFingerprint = if (is_21_30_or_greater) {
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

    runCatching {
        val listPopupClass = android.widget.ListPopupWindow::class.java
        io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
            listPopupClass,
            "show",
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val popup = param.thisObject as? android.widget.ListPopupWindow ?: return
                    GlassMenusExt.onListPopupWindow(popup)
                }
            }
        )
    }

    runCatching {
        val progressDialogClass = android.app.ProgressDialog::class.java
        io.github.a092devs.nexfusion.compat.XposedHelpers.findAndHookMethod(
            progressDialogClass,
            "show",
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val dialog = param.thisObject as? android.app.ProgressDialog ?: return
                    GlassMenusExt.onProgressDialogShown(dialog)
                }
            }
        )
    }

    runCatching {
        val touchFeedbackDrawableClass = classLoader.loadClass(
            "com.google.android.libraries.youtube.rendering.ui.spec.motion.TouchFeedbackDrawable"
        )
        val ctor = touchFeedbackDrawableClass.getDeclaredConstructor(android.graphics.drawable.Drawable::class.java)
        io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
            ctor,
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val wrapper = param.thisObject as? android.graphics.drawable.Drawable ?: return
                    val wrapped = param.args.firstOrNull() as? android.graphics.drawable.Drawable ?: return
                    GlassMenusExt.onWrappedDrawable(wrapper, wrapped)
                }
            }
        )
    }
}
