package io.github.a092devs.nexfusion.morphe.youtube.video.quality

import android.app.Activity
import android.view.View
import app.morphe.extension.youtube.patches.playback.quality.AdvancedVideoQualityMenuPatch
import io.github.a092devs.nexfusion.createProxy
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.proto.elementProtoParserHookPatch
import io.github.a092devs.nexfusion.patch

val AdvancedVideoQualityMenu = patch {
    dependsOn(
        elementProtoParserHookPatch,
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

    hookElement(AdvancedVideoQualityMenuPatch::openQualityMenuOfPlayer)

    QualityListStyleFingerprint.hookMethod {
        before { param ->
            param.args[1] = AdvancedVideoQualityMenuPatch.getQualityListStyle(param.args[1] as Int)
        }
    }

    QualityListMenuViewFingerprint.hookMethod {
        after { param ->
            (param.result as? View)?.let(AdvancedVideoQualityMenuPatch::addDragHandle)
        }
    }
}