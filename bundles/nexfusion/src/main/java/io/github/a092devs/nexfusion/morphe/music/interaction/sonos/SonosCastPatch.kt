package io.github.a092devs.nexfusion.morphe.music.interaction.sonos

import android.media.AudioManager
import android.media.AudioTrack
import android.view.View
import app.morphe.extension.music.patches.casting.CastingPatch
import app.morphe.extension.shared.Logger
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.StringComparisonType
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.mediasession.MediaSessionHook
import io.github.a092devs.nexfusion.morphe.music.misc.mediasession.setMetadataWithSessionHooks
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import java.lang.reflect.Modifier
import java.nio.ByteBuffer

internal object MdxMediaRouteButtonPerformClickFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/libraries/youtube/mdx/mediaroute/MdxMediaRouteButton;",
    name = "performClick",
    returnType = "Z",
    parameters = listOf()
)

private object MediaRouteButtonControllerFingerprint : Fingerprint(
    name = "<clinit>",
    filters = listOf(string("MediaRouteButtonController", StringComparisonType.ENDS_WITH))
)

internal object MediaRouteButtonControllerUpdateFingerprint : Fingerprint(
    classFingerprint = MediaRouteButtonControllerFingerprint,
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_STATIC, parameters = listOf("L", "I"), returnType = "Z"),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        fieldAccess(definingClass = "this", type = "Z", opcode = Opcode.IGET_BOOLEAN, location = MatchAfterImmediately())
    )
)

internal object AudioSinkWriteFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(
            definingClass = "Landroid/media/AudioTrack;",
            name = "write",
            parameters = listOf("Ljava/nio/ByteBuffer;", "I", "I"),
            returnType = "I"
        )
    )
)

internal object AudioSinkSetVolumeFingerprint : Fingerprint(
    classFingerprint = AudioSinkWriteFingerprint,
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(
            definingClass = "Landroid/media/AudioTrack;",
            name = "setVolume",
            parameters = listOf("F"),
            returnType = "I"
        )
    )
)

private val sonosIsRouteAvailableMethod = findMethodDirect {
    MediaRouteButtonControllerUpdateFingerprint.instructionMatches.first().instruction.methodRef!!
}

val SonosCast = patch(
    name = "Sonos Cast",
    description = "Adds an option to stream the audio to Sonos and other UPnP speakers on the same Wi-Fi network from the Cast button.",
    use = false,
) {
    dependsOn(
        SettingsHook,
        MediaSessionHook,
    )

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_sonos_cast", summary = true)
    )

    try {
        val isRouteAvailable = ::sonosIsRouteAvailableMethod.method

        MediaRouteButtonControllerUpdateFingerprint.hookMethod(
            scopedHook(isRouteAvailable) {
                after { param ->
                    if (innerDepth != 0) return@after
                    val orig = param.result as? Boolean ?: return@after
                    param.result = CastingPatch.isCastButtonAvailable(orig)
                }
            }
        )
    } catch (t: Throwable) {
        Logger.printInfo { "SonosCast: MediaRouteButtonControllerUpdate hook failed" + ": " + t.message }
    }

    runCatching {
        MdxMediaRouteButtonPerformClickFingerprint.hookMethod {
            before { param ->
                if (CastingPatch.onCastButtonClick(param.thisObject as View)) {
                    param.result = true
                }
            }
        }
    }.onFailure {
        Logger.printInfo { "SonosCast: MdxMediaRouteButton hook failed" + ": " + it.message }
    }

    runCatching {
        val setVolume = AudioTrack::class.java.getDeclaredMethod("setVolume", Float::class.javaPrimitiveType)
        AudioSinkSetVolumeFingerprint.hookMethod(
            scopedHook(setVolume) {
                before { param ->
                    if (innerDepth != 0) return@before
                    param.result = CastingPatch.setVolume(
                        param.thisObject as AudioTrack,
                        param.args[0] as Float
                    )
                }
            }
        )

        val write = AudioTrack::class.java.getDeclaredMethod(
            "write",
            ByteBuffer::class.java,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType
        )
        AudioSinkWriteFingerprint.hookMethod(
            scopedHook(write) {
                before { param ->
                    if (innerDepth != 0) return@before
                    val track = param.thisObject as AudioTrack
                    val buffer = param.args[0] as ByteBuffer
                    val size = param.args[1] as Int
                    val mode = param.args[2] as Int
                    if (app.morphe.extension.music.patches.SpectrogramPatch.isEnabled()) {
                        runCatching {
                            app.morphe.extension.music.patches.SpectrogramPatch.onAudioWritten(
                                track,
                                buffer.duplicate()
                            )
                        }
                    }
                    param.result = CastingPatch.writeAudio(
                        track,
                        buffer,
                        size,
                        mode
                    )
                }
            }
        )
    }.onFailure {
        Logger.printInfo { "SonosCast: AudioSink hooks failed" + ": " + it.message }
    }

    setMetadataWithSessionHooks.add { session, metadata ->
        CastingPatch.onSetMetadata(session, metadata)
    }

    runCatching {
        AudioFocusChangeCastFingerprint.hookMethod {
            before { param ->
                val listener = param.thisObject as? AudioManager.OnAudioFocusChangeListener ?: return@before
                val focusChange = param.args.getOrNull(0) as? Int ?: return@before
                if (CastingPatch.deferAudioFocusChange(listener, focusChange)) {
                    param.result = null
                }
            }
        }
    }.onFailure { Logger.printInfo { "SonosCast: AudioFocusChange hook skipped: ${it.message}" } }

    runCatching {
        CastButtonDrawableStateFingerprint.hookMethod {
            before { param ->
                val view = param.thisObject as? View ?: return@before
                CastingPatch.onCreateCastButtonState(view)
            }
            after { param ->
                val state = param.result as? IntArray ?: return@after
                param.result = CastingPatch.getCastButtonState(state)
            }
        }
    }.onFailure { Logger.printInfo { "SonosCast: CastButtonDrawableState hook skipped: ${it.message}" } }
}

private object AudioFocusChangeCastFingerprint : Fingerprint(
    name = "onAudioFocusChange",
    returnType = "V",
    parameters = listOf("I"),
    filters = listOf(string("AudioFocus DUCK")),
)

private object CastButtonDrawableStateFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/libraries/youtube/mdx/mediaroute/MdxMediaRouteButton;",
    name = "onCreateDrawableState",
    returnType = "[I",
    parameters = listOf("I"),
)
