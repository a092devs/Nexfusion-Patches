package io.github.a092devs.nexfusion.morphe.youtube.video.effects

import android.graphics.SurfaceTexture
import android.media.Image
import android.media.MediaFormat
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.view.Surface
import app.morphe.extension.shared.patches.VideoEffectsPatch as VideoEffectsExt
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.StringComparisonType
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.loadvideo.LoadVideoHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.VideoId
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.videoIdHooks
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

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

internal object EglChooseConfigFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(definingClass = "Landroid/opengl/EGL14;", name = "eglChooseConfig"),
        string("createEglConfig: eglChooseConfig#2")
    )
)

internal object EglCreateSurfaceFingerprint : Fingerprint(
    classFingerprint = EglChooseConfigFingerprint,
    returnType = "V",
    parameters = listOf("Landroid/view/Surface;"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Landroid/opengl/EGLConfig;"),
        methodCall(definingClass = "Landroid/opengl/EGL14;", name = "eglCreateWindowSurface"),
        fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = "Landroid/opengl/EGLSurface;"),
        fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = "Landroid/view/Surface;")
    )
)

internal object ImageReaderDrawFrameFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/libraries/youtube/media/player/exo2/ImageReaderMediaGlRenderer;",
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this"),
        methodCall(definingClass = "Landroid/media/Image;", name = "getTimestamp")
    )
)

internal object SurfaceTextureDrawFrameFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this"),
        methodCall(definingClass = "Landroid/graphics/SurfaceTexture;", name = "updateTexImage"),
        methodCall(definingClass = "Landroid/graphics/SurfaceTexture;", name = "getTimestamp", location = MatchAfterWithin(10))
    )
)

internal object VideoFrameListenerFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("J", "J", "L", "Landroid/media/MediaFormat;")
)

internal object VideoViewTypeFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf("L", "L", "Z", "Z"),
    filters = listOf(
        string(";vdgsv."),
        opcode(Opcode.IF_NE),
        methodCall(parameters = listOf(), returnType = "Z", location = MatchAfterImmediately()),
        opcode(Opcode.MOVE_RESULT, MatchAfterImmediately()),
        opcode(Opcode.IF_NEZ, MatchAfterImmediately()),
        methodCall(parameters = listOf(), returnType = "Z", location = MatchAfterWithin(5)),
        opcode(Opcode.MOVE_RESULT, MatchAfterImmediately()),
        opcode(Opcode.IF_EQZ, MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.SGET_OBJECT, location = MatchAfterImmediately())
    )
)

internal val videoFrameListenerMethods = findMethodListDirect {
    VideoFrameListenerFingerprint.matchAll().map { it.method }
}

internal val eglConfigFieldRef = findFieldDirect {
    EglCreateSurfaceFingerprint.instructionMatches[0].instruction.fieldRef!!
}

internal val eglSurfaceFieldRef = findFieldDirect {
    EglCreateSurfaceFingerprint.instructionMatches[2].instruction.fieldRef!!
}

internal val eglSurfaceViewFieldRef = findFieldDirect {
    EglCreateSurfaceFingerprint.instructionMatches[3].instruction.fieldRef!!
}

internal val imageReaderHelperFieldRef = findFieldDirect {
    val eglHelperDesc = "L${EglCreateSurfaceFingerprint().declaredClassName.replace('.', '/')};"
    ImageReaderDrawFrameFingerprint.instructionMatches.firstOrNull {
        it.instruction.fieldRef?.typeName == eglHelperDesc ||
            it.instruction.fieldRef?.type?.descriptor == eglHelperDesc
    }?.instruction?.fieldRef
        ?: ImageReaderDrawFrameFingerprint.instructionMatches[0].instruction.fieldRef!!
}

internal val surfaceTextureHelperFieldRef = findFieldDirect {
    SurfaceTextureDrawFrameFingerprint.instructionMatches[0].instruction.fieldRef!!
}

internal val secureSurfaceViewCheckMethods = findMethodListDirect {
    runCatching {
        listOf(
            VideoViewTypeFingerprint.instructionMatches[2].instruction.methodRef!!,
            VideoViewTypeFingerprint.instructionMatches[5].instruction.methodRef!!
        )
    }.getOrDefault(emptyList())
}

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
        ),
        SwitchPreference("morphe_video_effect_button_flyout", titleKey = "morphe_show_video_effect_menu_title"),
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

    // HDR color space & format hooks (matching upstream VideoEffectsPatch).
    runCatching {
        ::videoFrameListenerMethods.dexMethodList.forEach { method ->
            method.hookMethod {
                before { param ->
                    VideoEffectsExt.setVideoFormat(param.args[3] as? MediaFormat)
                }
            }
        }
    }

    runCatching {
        val inChooseEglConfig = ThreadLocal<Boolean>()
        EglChooseConfigFingerprint.hookMethod(
            scopedHook(
                DexMethod(
                    "Landroid/opengl/EGL14;->eglChooseConfig(Landroid/opengl/EGLDisplay;[II[Landroid/opengl/EGLConfig;II[II)Z"
                ).toMember()
            ) {
                before { param ->
                    if (inChooseEglConfig.get() == true) return@before
                    inChooseEglConfig.set(true)
                    try {
                        runCatching {
                            @Suppress("UNCHECKED_CAST")
                            param.result = VideoEffectsExt.chooseEglConfig(
                                param.args[0] as? EGLDisplay ?: return@before,
                                param.args[1] as? IntArray ?: return@before,
                                param.args[2] as? Int ?: return@before,
                                param.args[3] as? Array<EGLConfig> ?: return@before,
                                param.args[4] as? Int ?: return@before,
                                param.args[5] as? Int ?: return@before,
                                param.args[6] as? IntArray ?: return@before,
                                param.args[7] as? Int ?: return@before,
                            )
                        }
                    } finally {
                        inChooseEglConfig.remove()
                    }
                }
            }
        )
    }

    runCatching {
        val eglConfigField = ::eglConfigFieldRef.field.apply { isAccessible = true }
        val eglSurfaceField = ::eglSurfaceFieldRef.field.apply { isAccessible = true }
        val surfaceField = ::eglSurfaceViewFieldRef.field.apply { isAccessible = true }

        fun wrapEglHelper(instance: Any): VideoEffectsExt.VideoRenderer? {
            val cfg = eglConfigField.get(instance) as? EGLConfig ?: return null
            val surf = surfaceField.get(instance) as? Surface ?: return null
            val helper = object : VideoEffectsExt.EglHelper {
                override fun patch_getEglConfig(): EGLConfig =
                    (eglConfigField.get(instance) as? EGLConfig) ?: cfg
                override fun patch_setEglSurface(surface: EGLSurface?) =
                    eglSurfaceField.set(instance, surface)
                override fun patch_getSurface(): Surface =
                    (surfaceField.get(instance) as? Surface) ?: surf
            }
            return VideoEffectsExt.VideoRenderer { helper }
        }

        val imageReaderHelperField = ::imageReaderHelperFieldRef.field.apply { isAccessible = true }
        val activeImageRenderer = ThreadLocal<VideoEffectsExt.VideoRenderer?>()
        ImageReaderDrawFrameFingerprint.hookMethod {
            before { param ->
                val helper = imageReaderHelperField.get(param.thisObject) ?: return@before
                activeImageRenderer.set(wrapEglHelper(helper))
            }
            after { activeImageRenderer.remove() }
        }
        ImageReaderDrawFrameFingerprint.hookMethod(scopedHook(DexMethod("Landroid/media/Image;->getTimestamp()J").toMember()) {
            before { param ->
                val renderer = activeImageRenderer.get() ?: return@before
                runCatching {
                    VideoEffectsExt.setVideoDataSpace(param.thisObject as? Image)
                    VideoEffectsExt.updateOutputColorSpace(renderer)
                }
            }
        })

        val surfaceTextureHelperField = ::surfaceTextureHelperFieldRef.field.apply { isAccessible = true }
        val activeSurfaceRenderer = ThreadLocal<VideoEffectsExt.VideoRenderer?>()
        SurfaceTextureDrawFrameFingerprint.hookMethod {
            before { param ->
                val helper = surfaceTextureHelperField.get(param.thisObject) ?: return@before
                activeSurfaceRenderer.set(wrapEglHelper(helper))
            }
            after { activeSurfaceRenderer.remove() }
        }
        SurfaceTextureDrawFrameFingerprint.hookMethod(scopedHook(DexMethod("Landroid/graphics/SurfaceTexture;->getTimestamp()J").toMember()) {
            before { param ->
                val renderer = activeSurfaceRenderer.get() ?: return@before
                runCatching {
                    VideoEffectsExt.setVideoDataSpace(param.thisObject as? SurfaceTexture)
                    VideoEffectsExt.updateOutputColorSpace(renderer)
                }
            }
        })
    }

    runCatching {
        ::secureSurfaceViewCheckMethods.dexMethodList.forEach { method ->
            method.hookMethod {
                after { param ->
                    val orig = param.result as? Boolean ?: return@after
                    param.result = VideoEffectsExt.useSecureSurfaceView(orig)
                }
            }
        }
    }
}
