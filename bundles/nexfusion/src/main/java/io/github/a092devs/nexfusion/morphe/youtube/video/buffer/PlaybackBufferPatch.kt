package io.github.a092devs.nexfusion.morphe.youtube.video.buffer

import app.morphe.extension.youtube.patches.PlaybackBufferPatch
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.anyInstruction
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object ShouldContinueLoadingFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf("L"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_WIDE, type = "J"),
        opcode(Opcode.CMP_LONG, location = MatchAfterWithin(3)),
        literal(120000),
        literal(15000L)
    )
)

private val bufferedDurationFieldRef = findFieldDirect {
    ShouldContinueLoadingFingerprint.instructionMatches.first().instruction.fieldRef!!
}

private object TracksSelectedFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "[L"),
    filters = listOf(
        literal(389),
        literal(38),
        anyInstruction(
            literal(1024, listOf(Opcode.MUL_INT_LIT16)),
            literal(10, listOf(Opcode.SHL_INT_LIT8))
        )
    )
)

val PlaybackBuffer = patch(
    name = "Playback buffer",
    description = "Adds an option to change the video playback buffer size.",
    use = false,
) {
    PreferenceScreen.VIDEO.addPreferences(
        ListPreference("morphe_playback_buffer_size")
    )

    runCatching {
        val bufferedField = ::bufferedDurationFieldRef.field
        val savedBuffered = ThreadLocal<Long?>()
        ShouldContinueLoadingFingerprint.hookMethod {
            before { param ->
                val arg = param.args[0] ?: return@before
                val orig = bufferedField.getLong(arg)
                savedBuffered.set(orig)
                bufferedField.setLong(arg, PlaybackBufferPatch.scaleBufferedDurationUs(orig))
            }
            after { param ->
                val orig = savedBuffered.get() ?: return@after
                savedBuffered.remove()
                val arg = param.args[0] ?: return@after
                runCatching { bufferedField.setLong(arg, orig) }
            }
        }
    }

    runCatching {
        val scaledInstances = java.util.Collections.synchronizedMap(java.util.WeakHashMap<Any, Boolean>())
        TracksSelectedFingerprint.hookMethod {
            after { param ->
                val thiz = param.thisObject ?: return@after
                if (scaledInstances.put(thiz, true) != null) return@after
                thiz.javaClass.declaredFields.filter { it.type == Int::class.javaPrimitiveType }.forEach { f ->
                    runCatching {
                        f.isAccessible = true
                        val value = f.getInt(thiz)
                        // Only scale byte-limit fields (>= 512 KiB), never flags/indices/counts, and only once per instance.
                        if (value >= 512 * 1024) {
                            f.setInt(thiz, PlaybackBufferPatch.scaleByteLimit(value))
                        }
                    }
                }
            }
        }
    }
}
