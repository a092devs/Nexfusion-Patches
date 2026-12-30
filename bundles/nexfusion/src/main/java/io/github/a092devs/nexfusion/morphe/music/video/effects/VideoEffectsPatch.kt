package io.github.a092devs.nexfusion.morphe.music.video.effects

import android.opengl.GLES20
import app.morphe.extension.music.patches.VideoEffectMenuPatch
import app.morphe.extension.shared.patches.VideoEffectsPatch as VideoEffectsExt
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.music.misc.playermenu.addPlayerMenuItem
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.effects.GlVideoRendererFeatureFlagFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.video.effects.PassthroughShaderConstructorFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.video.effects.PassthroughShaderDrawFingerprint
import io.github.a092devs.nexfusion.patch

val VideoEffects = patch(
    name = "Video effects",
    description = "Adds shader and post-processing video effects options and controls.",
    use = false,
) {
    PreferenceScreen.VIDEO.addPreferences(
        ListPreference(
            key = "morphe_video_effect",
            tag = app.morphe.extension.shared.settings.preference.VideoEffectListPreference::class.java,
            entriesKey = null,
            entryValuesKey = null
        ),
        NonInteractivePreference(
            key = "morphe_video_effects_custom",
            tag = app.morphe.extension.shared.settings.preference.VideoEffectCustomEffectsPreference::class.java,
            selectable = true
        ),
        SwitchPreference("morphe_music_video_effect_menu", titleKey = "morphe_show_video_effect_menu_title", summary = true),
    )

    setExtensionIsPatchIncluded(VideoEffectsExt::class.java)

    addPlayerMenuItem(
        VideoEffectMenuPatch::getVideoEffectMenuItem,
        VideoEffectMenuPatch::addVideoEffectMenuItem,
        VideoEffectMenuPatch::onMenuItemClick,
    )

    runCatching {
        PassthroughShaderConstructorFingerprint.hookMethod {
            before { param ->
                val args = param.args
                if (args.isNotEmpty()) {
                    for (i in args.indices) {
                        val s = args[i] as? String ?: continue
                        if (s.contains("gl_FragColor")) {
                            args[i] = VideoEffectsExt.getFragmentShader(s)
                        } else if (s.contains("texCoordVar")) {
                            args[i] = VideoEffectsExt.getVertexShader(s)
                        }
                    }
                }
            }
        }
    }

    runCatching {
        val inPassthroughDraw = ThreadLocal<Boolean>()
        val inExtensionGlCall = ThreadLocal<Boolean>()

        PassthroughShaderDrawFingerprint.hookMethod {
            before { inPassthroughDraw.set(true) }
            after { inPassthroughDraw.set(false) }
        }

        XposedHelpers.findAndHookMethod(
            GLES20::class.java,
            "glUseProgram",
            Int::class.javaPrimitiveType,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (inPassthroughDraw.get() != true || inExtensionGlCall.get() == true) return
                    val programId = param.args[0] as? Int ?: return
                    inExtensionGlCall.set(true)
                    try {
                        VideoEffectsExt.useProgram(programId)
                        param.result = null
                    } finally {
                        inExtensionGlCall.set(false)
                    }
                }
            }
        )

        XposedHelpers.findAndHookMethod(
            GLES20::class.java,
            "glUniformMatrix4fv",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Boolean::class.javaPrimitiveType,
            FloatArray::class.java,
            Int::class.javaPrimitiveType,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (inPassthroughDraw.get() != true || inExtensionGlCall.get() == true) return
                    val location = param.args[0] as? Int ?: return
                    val count = param.args[1] as? Int ?: return
                    val transpose = param.args[2] as? Boolean ?: return
                    val value = param.args[3] as? FloatArray ?: return
                    val offset = param.args[4] as? Int ?: return
                    inExtensionGlCall.set(true)
                    try {
                        VideoEffectsExt.setTextureTransform(location, count, transpose, value, offset)
                        param.result = null
                    } finally {
                        inExtensionGlCall.set(false)
                    }
                }
            }
        )
    }
}
