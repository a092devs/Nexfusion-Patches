package io.github.a092devs.nexfusion.morphe.youtube.video.effects

import android.opengl.GLES20
import app.morphe.extension.shared.patches.VideoEffectsPatch as VideoEffectsExt
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.StringComparisonType
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.loadvideo.LoadVideoHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.VideoId
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.videoIdHooks
import io.github.a092devs.nexfusion.patch

internal object GlVideoRendererFeatureFlagFingerprint : Fingerprint(
    filters = listOf(literal(45727453L))
)

internal object PassthroughShaderDrawFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        methodCall(definingClass = "Landroid/opengl/GLES20;", name = "glUseProgram"),
        methodCall(definingClass = "Landroid/opengl/GLES20;", name = "glUniformMatrix4fv"),
        methodCall(definingClass = "Landroid/opengl/GLES20;", name = "glDrawArrays"),
        string("null shader input for recomposition")
    )
)

internal object PassthroughShaderConstructorFingerprint : Fingerprint(
    classFingerprint = PassthroughShaderDrawFingerprint,
    name = "<init>",
    filters = listOf(
        string("texCoordVar = (texTransMat * vTexCoord).xy;", StringComparisonType.CONTAINS),
        string("gl_FragColor = texture2D(texture, texCoordVar);", StringComparisonType.CONTAINS)
    )
)

val VideoEffects = patch(
    name = "Video effects",
    description = "Adds shader and post-processing video effects options and controls.",
    use = false,
) {
    dependsOn(
        VersionCheck,
        VideoId,
        LoadVideoHook,
    )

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
        )
    )

    setExtensionIsPatchIncluded(VideoEffectsExt::class.java)
    videoIdHooks += VideoEffectsExt::setVideoId

    insertLiteralOverride(45727453L, VideoEffectsExt::useGlVideoRenderer)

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
