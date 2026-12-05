package io.github.a092devs.nexfusion.morphe.music.video.audio.loudness

import android.media.AudioTrack
import app.morphe.extension.music.patches.SmartLoudnessMenuPatch
import app.morphe.extension.music.patches.SmartLoudnessPatch
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.anyInstruction
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.playermenu.addPlayerMenuItem
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.lang.reflect.Proxy

private const val EXO_PLAYER = "Landroidx/media3/exoplayer/ExoPlayer;"
private const val AUDIO_TRACK = "Landroid/media/AudioTrack;"

internal object VolumeStatsToStringFingerprint : Fingerprint(
    name = "toString",
    filters = listOf(
        string("VolumeStats(normalizationMode="),
        fieldAccess(type = "I", opcode = Opcode.IGET, location = MatchAfterWithin(4)),
        string(", loudnessForNormalization="),
        fieldAccess(type = "Ljava/lang/Float;", opcode = Opcode.IGET_OBJECT, location = MatchAfterWithin(3)),
        string(", absoluteNormalizationGain="),
        fieldAccess(type = "Ljava/lang/Float;", opcode = Opcode.IGET_OBJECT, location = MatchAfterWithin(3)),
        string(", finalVolume="),
        fieldAccess(type = "F", opcode = Opcode.IGET, location = MatchAfterWithin(3)),
    ),
)

internal object ApplyNormalizedVolumeFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("F"),
    filters = listOf(
        fieldAccess(type = EXO_PLAYER, opcode = Opcode.IGET_OBJECT),
        methodCall(
            definingClass = EXO_PLAYER,
            parameters = listOf("F"),
            returnType = "V",
            location = MatchAfterImmediately(),
        ),
    ),
)

internal object ExoPlayerImplFingerprint : Fingerprint(
    strings = listOf("ExoPlayerImpl", "seekTo ignored because an ad is playing"),
)

internal object ExoPlayerRenderersFingerprint : Fingerprint(
    classFingerprint = ExoPlayerImplFingerprint,
    name = "<init>",
    filters = listOf(
        methodCall(
            parameters = listOf("Landroid/os/Handler;", "L", "L", "L", "L"),
            returnType = "[L",
            opcodes = listOf(Opcode.INVOKE_INTERFACE, Opcode.INVOKE_INTERFACE_RANGE),
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", location = MatchAfterImmediately()),
    ),
)

internal object AudioSinkHandleBufferFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf("Ljava/nio/ByteBuffer;", "J", "I"),
    filters = listOf(
        methodCall(smali = "$AUDIO_TRACK->getAudioSessionId()I"),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
    ),
)

internal object MediaCodecAudioRendererNameFingerprint : Fingerprint(
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
    filters = listOf(
        string("MediaCodecAudioRenderer"),
        opcode(Opcode.RETURN_OBJECT, location = MatchAfterImmediately()),
    ),
)

internal object DecoderAudioRendererStreamChangesFingerprint : Fingerprint(
    filters = listOf(
        string("Too many stream changes, so dropping offset: "),
    ),
)

internal object ForwardingAudioSinkHandleBufferFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf("Ljava/nio/ByteBuffer;", "J", "I"),
    filters = listOf(
        fieldAccess(definingClass = "this", opcode = Opcode.IGET_OBJECT),
        methodCall(
            opcode = Opcode.INVOKE_INTERFACE,
            parameters = listOf("Ljava/nio/ByteBuffer;", "J", "I"),
            returnType = "Z",
            location = MatchAfterImmediately(),
        ),
    ),
)

internal object AudioSinkApplyVolumeFingerprint : Fingerprint(
    classFingerprint = AudioSinkHandleBufferFingerprint,
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(definingClass = "this", opcode = Opcode.IGET_OBJECT),
        fieldAccess(definingClass = "this", type = "F", opcode = Opcode.IGET, location = MatchAfterImmediately()),
        fieldAccess(type = AUDIO_TRACK, opcode = Opcode.IGET_OBJECT, location = MatchAfterWithin(3)),
        anyInstruction(
            methodCall(smali = "$AUDIO_TRACK->setVolume(F)I"),
            methodCall(
                smali = "Lapp/morphe/extension/music/patches/sonos/SonosCastPatch;->setVolume(${AUDIO_TRACK}F)I",
            ),
            location = MatchAfterImmediately(),
        ),
    ),
)

internal object AudioSinkPlayFingerprint : Fingerprint(
    classFingerprint = AudioSinkHandleBufferFingerprint,
    filters = listOf(methodCall(smali = "$AUDIO_TRACK->play()V")),
)

internal object AudioSinkStopFingerprint : Fingerprint(
    classFingerprint = AudioSinkHandleBufferFingerprint,
    filters = listOf(methodCall(smali = "$AUDIO_TRACK->stop()V")),
)

val SmartLoudness = patch(
    name = "Smart loudness control",
    description = "Adds an option to change the loudness target of loudness normalization from the player menu, " +
        "and to raise the volume of quiet tracks.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_smart_loudness", summary = true),
    )

    addPlayerMenuItem(
        getMenuItem = { SmartLoudnessMenuPatch.getSmartLoudnessMenuItem(it) },
        addMenuItem = { list, item -> SmartLoudnessMenuPatch.addSmartLoudnessMenuItem(list, item) },
        onMenuItemClick = { SmartLoudnessMenuPatch.onMenuItemClick(it) },
    )

    runCatching {
        val exoImplCls = ExoPlayerRenderersFingerprint.method.declaringClass
        val renderersField = exoImplCls.declaredFields.first { f ->
            !Modifier.isStatic(f.modifiers) && f.type.isArray && !f.type.componentType.isPrimitive
        }.apply { isAccessible = true }

        val audioSinkIface = AudioSinkHandleBufferFingerprint.method.declaringClass.interfaces.single()
        val mcRendererCls = MediaCodecAudioRendererNameFingerprint.method.declaringClass
        val decRendererCls = DecoderAudioRendererStreamChangesFingerprint.method.declaringClass
        val mcSinkField = mcRendererCls.declaredFields.first {
            !Modifier.isStatic(it.modifiers) && it.type == audioSinkIface
        }.apply { isAccessible = true }
        val decSinkField = decRendererCls.declaredFields.first {
            !Modifier.isStatic(it.modifiers) && it.type == audioSinkIface
        }.apply { isAccessible = true }

        val fwdSinkCls = ForwardingAudioSinkHandleBufferFingerprint.method.declaringClass
        val fwdSinkField = fwdSinkCls.declaredFields.first {
            !Modifier.isStatic(it.modifiers) && it.type == audioSinkIface
        }.apply { isAccessible = true }

        fun wrapSinkDelegate(sink: Any?): Any? {
            if (sink == null) return null
            if (!fwdSinkCls.isInstance(sink)) return sink
            return Proxy.newProxyInstance(
                SmartLoudnessPatch::class.java.classLoader,
                arrayOf(SmartLoudnessPatch.SinkDelegate::class.java),
            ) { _, method, _ ->
                if (method.name == "patch_getLoudnessDelegate") {
                    wrapSinkDelegate(fwdSinkField.get(sink))
                } else {
                    null
                }
            }
        }

        fun wrapRenderer(renderer: Any?): Any? {
            if (renderer == null) return null
            val sinkField: Field = when {
                mcRendererCls.isInstance(renderer) -> mcSinkField
                decRendererCls.isInstance(renderer) -> decSinkField
                else -> return renderer
            }
            return Proxy.newProxyInstance(
                SmartLoudnessPatch::class.java.classLoader,
                arrayOf(SmartLoudnessPatch.RendererAccess::class.java),
            ) { _, method, _ ->
                if (method.name == "patch_getLoudnessSink") {
                    wrapSinkDelegate(sinkField.get(renderer))
                } else {
                    null
                }
            }
        }

        fun wrapPlayer(player: Any?): Any? {
            if (player == null) return null
            return Proxy.newProxyInstance(
                SmartLoudnessPatch::class.java.classLoader,
                arrayOf(SmartLoudnessPatch.PlayerAccess::class.java),
            ) { _, method, _ ->
                if (method.name == "patch_getLoudnessRenderers") {
                    val raw = renderersField.get(player) as? Array<*> ?: emptyArray<Any>()
                    Array(raw.size) { idx -> wrapRenderer(raw[idx]) }
                } else {
                    null
                }
            }
        }

        val statsCls = VolumeStatsToStringFingerprint.method.declaringClass
        val modeField = statsCls.declaredFields.first {
            !Modifier.isStatic(it.modifiers) && it.type == Int::class.javaPrimitiveType
        }.apply { isAccessible = true }
        val floatObjFields = statsCls.declaredFields.filter {
            !Modifier.isStatic(it.modifiers) && it.type == java.lang.Float::class.java
        }.onEach { it.isAccessible = true }
        val loudnessField = floatObjFields[0]
        val gainField = floatObjFields[1]

        val exoPlayerInterface = classLoader.loadClass("androidx.media3.exoplayer.ExoPlayer")
        val applyClass = ApplyNormalizedVolumeFingerprint.method.declaringClass
        val playerField = applyClass.declaredFields.first {
            !Modifier.isStatic(it.modifiers) && exoPlayerInterface.isAssignableFrom(it.type)
        }.apply { isAccessible = true }
        val statsFieldOnApply = applyClass.declaredFields.firstOrNull {
            !Modifier.isStatic(it.modifiers) && it.type == statsCls
        }?.apply { isAccessible = true }

        ApplyNormalizedVolumeFingerprint.hookMethod {
            before { param ->
                val stats = statsFieldOnApply?.get(param.thisObject) ?: return@before
                val player = playerField.get(param.thisObject) ?: return@before
                val loudness = loudnessField.get(stats) as? Float
                val gain = gainField.get(stats) as? Float
                val mode = modeField.getInt(stats)
                SmartLoudnessPatch.onNormalization(wrapPlayer(player), loudness, gain, mode)
            }
        }
    }

    runCatching {
        val sinkCls = AudioSinkApplyVolumeFingerprint.method.declaringClass
        val volumeField = sinkCls.declaredFields.first {
            !Modifier.isStatic(it.modifiers) && it.type == Float::class.javaPrimitiveType
        }.apply { isAccessible = true }
        val outputField = sinkCls.declaredFields.first { f ->
            !Modifier.isStatic(f.modifiers) &&
                !f.type.isPrimitive &&
                f.type != Any::class.java &&
                f.type.declaredFields.any { !Modifier.isStatic(it.modifiers) && it.type == AudioTrack::class.java }
        }.apply { isAccessible = true }
        val outputType = outputField.type
        val trackField = outputType.declaredFields.first {
            !Modifier.isStatic(it.modifiers) && it.type == AudioTrack::class.java
        }.apply { isAccessible = true }

        AudioSinkApplyVolumeFingerprint.hookMethod {
            before { param ->
                val output = outputField.get(param.thisObject) ?: return@before
                if (!outputType.isInstance(output)) return@before
                val track = trackField.get(output) as? AudioTrack ?: return@before
                val vol = volumeField.getFloat(param.thisObject)
                if (SmartLoudnessPatch.setVolume(param.thisObject, track, vol)) {
                    param.result = null
                }
            }
        }
    }

    runCatching {
        val sinkCls = AudioSinkPlayFingerprint.method.declaringClass
        val outputField = sinkCls.declaredFields.first { f ->
            !Modifier.isStatic(f.modifiers) &&
                !f.type.isPrimitive &&
                f.type != Any::class.java &&
                f.type.declaredFields.any { !Modifier.isStatic(it.modifiers) && it.type == AudioTrack::class.java }
        }.apply { isAccessible = true }
        val trackField = outputField.type.declaredFields.first {
            !Modifier.isStatic(it.modifiers) && it.type == AudioTrack::class.java
        }.apply { isAccessible = true }

        fun extractTrack(sink: Any?): AudioTrack? {
            val output = sink?.let { outputField.get(it) } ?: return null
            return trackField.get(output) as? AudioTrack
        }

        AudioSinkPlayFingerprint.hookMethod {
            after { param ->
                extractTrack(param.thisObject)?.let { SmartLoudnessPatch.startAudioTrack(it) }
            }
        }
        AudioSinkStopFingerprint.hookMethod {
            before { param ->
                extractTrack(param.thisObject)?.let { SmartLoudnessPatch.stopAudioTrack(it) }
            }
        }
    }
}
