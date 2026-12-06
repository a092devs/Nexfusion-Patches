package io.github.a092devs.nexfusion.morphe.youtube.video.quality

import android.app.Activity
import android.view.View
import android.view.Window
import app.morphe.extension.youtube.patches.components.AdvancedVideoQualityMenuFilter
import app.morphe.extension.youtube.patches.playback.quality.AdvancedVideoQualityMenuPatch
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.createProxy
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.commandrouter.CommandRouterHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.proto.elementProtoParserHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.recyclerviewtree.addRecyclerViewTreeHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.recyclerviewtree.recyclerViewTreeHook
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

val AdvancedVideoQualityMenu = patch {
    dependsOn(
        elementProtoParserHookPatch,
        LithoFilter,
        recyclerViewTreeHook,
        CommandRouterHook,
        PlayerTypeHook,
    )

    settingsMenuVideoQualityGroup.add(
        SwitchPreference("morphe_advanced_video_quality_menu", summary = true)
    )

    val availableField = ::ShortsQualityAvailableField.field.apply {
        isAccessible = true
    }
    val showQualityMethod = ShortsQualityMenuFingerprint.method

    fun wrapQualityMenu(instance: Any): AdvancedVideoQualityMenuPatch.QualityMenu {
        return instance.createProxy { impl ->
            object : AdvancedVideoQualityMenuPatch.QualityMenu {
                override fun patch_isAvailable(): Boolean = availableField.getBoolean(impl.get())
                override fun patch_openAdvancedQualityMenu() {
                    showQualityMethod(impl.get(), true)
                }
            }
        }
    }

    ShortsQualityMenuFingerprint.hookMethod {
        before { param ->
            val menu = wrapQualityMenu(param.thisObject)
            if (AdvancedVideoQualityMenuPatch.openAvailableQualityMenu(menu)) {
                param.result = null
                return@before
            }
            param.args[0] = AdvancedVideoQualityMenuPatch.openAdvancedQualityMenu(param.args[0] as Boolean)
        }
    }

    QualityMenuConstructorFingerprint.hookMethod {
        after { param ->
            val activity = param.args.firstOrNull { it is Activity } as? Activity ?: return@after
            AdvancedVideoQualityMenuPatch.setQualityMenu(wrapQualityMenu(param.thisObject), activity)
        }
    }

    addRecyclerViewTreeHook += AdvancedVideoQualityMenuPatch::onFlyoutMenuCreate
    addLithoFilter(AdvancedVideoQualityMenuFilter())
    hookElement(AdvancedVideoQualityMenuPatch::setShortsQuickQualityMenu)

    val controllerStyleField = ::QualityMenuControllerStyleField.field.apply {
        isAccessible = true
    }
    val currentStyleController = ThreadLocal<Any?>()
    QualityListStyleFingerprint.hookMethod {
        before { param ->
            currentStyleController.set(param.thisObject)
            val currentStyle = controllerStyleField.getInt(param.thisObject)
            val newStyle = AdvancedVideoQualityMenuPatch.getQualityListStyle(currentStyle)
            if (newStyle != currentStyle) {
                controllerStyleField.setInt(param.thisObject, newStyle)
            }
        }
        after {
            currentStyleController.remove()
        }
    }
    QualityListStyleFingerprint.hookMethod(scopedHook(::QualityMenuStyleCheckMethod.member) {
        before { param ->
            val currentStyle = param.args[0] as Int
            val newStyle = AdvancedVideoQualityMenuPatch.getQualityListStyle(currentStyle)
            if (newStyle != currentStyle) {
                param.args[0] = newStyle
                currentStyleController.get()?.let { controller ->
                    controllerStyleField.setInt(controller, newStyle)
                }
            }
        }
    })

    QualityListMenuViewFingerprint.hookMethod {
        after { param ->
            (param.result as? View)?.let(AdvancedVideoQualityMenuPatch::addDragHandle)
        }
    }

    val qualityListMenuClass = QualityListMenuFingerprint.method.declaringClass
    val layingOutQualitySheet = ThreadLocal<Boolean>()
    SheetWindowLayoutFingerprint.hookMethod {
        before { param ->
            if (qualityListMenuClass.isInstance(param.thisObject)) {
                layingOutQualitySheet.set(true)
            }
        }
        after {
            layingOutQualitySheet.remove()
        }
    }
    XposedBridge.hookMethod(
        Window::class.java.getDeclaredMethod("setLayout", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType),
        object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (layingOutQualitySheet.get() != true) return
                val window = param.thisObject as? Window ?: return
                val width = param.args.getOrNull(0) as? Int ?: return
                param.args[0] = AdvancedVideoQualityMenuPatch.getQualityListMenuWidth(window, width)
            }
        },
    )
}