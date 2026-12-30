package io.github.a092devs.nexfusion.morphe.music.misc.gms

import android.media.MediaRouter2
import app.morphe.extension.music.patches.CastFixesPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private object AudioCastAccountStateChangedFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/music/activities/MusicActivity;",
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = listOf(), returnType = "Z"),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        opcode(Opcode.IF_NEZ, location = MatchAfterImmediately()),
        methodCall(opcode = Opcode.INVOKE_INTERFACE, parameters = listOf(), returnType = "Z"),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        opcode(Opcode.IF_EQZ, location = MatchAfterImmediately()),
        methodCall(
            opcode = Opcode.INVOKE_INTERFACE,
            parameters = listOf(),
            returnType = "V",
            location = MatchAfterImmediately(),
        ),
    ),
)

private val AudioCastCheckMethod = findMethodDirect {
    AudioCastAccountStateChangedFingerprint.instructionMatches.first().instruction.methodRef!!
}

private object MediaRoute2ProviderRefreshRoutesFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    strings = listOf("androidx.mediarouter.media.KEY_ORIGINAL_ROUTE_ID"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Landroid/media/MediaRouter2;"),
        methodCall(
            parameters = listOf("Landroid/media/MediaRouter2;"),
            returnType = "Ljava/util/List;",
            location = MatchAfterImmediately(),
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
    ),
)

private val MediaRouter2GetRoutesOutlineMethod = findMethodDirect {
    MediaRoute2ProviderRefreshRoutesFingerprint.instructionMatches[1].instruction.methodRef!!
}

private object RestoreQueueFromHomepageFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    strings = listOf("restoreFromHomepage(currentPlayerViewMode: %s)"),
    filters = listOf(
        methodCall(definingClass = "Ljava/util/concurrent/atomic/AtomicBoolean;", name = "compareAndSet"),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        opcode(Opcode.IF_EQZ, location = MatchAfterImmediately()),
    ),
)

val CastFixes = patch(
    name = "Cast fixes",
    description = "Fixes casting to audio-only devices, duplicate Play Services routes, and queue restoration while casting.",
    use = false,
) {
    runCatching {
        ::AudioCastCheckMethod.hookMethod {
            before { it.result = true }
        }
    }.onFailure { PatcherLog.info(it) { "YTM CastFixes: allowCastingToAudioOnlyDevices skipped" } }

    runCatching {
        val getRoutesMethod = ::MediaRouter2GetRoutesOutlineMethod.method
        MediaRoute2ProviderRefreshRoutesFingerprint.hookMethod(
            scopedHook(getRoutesMethod) {
                after { param ->
                    @Suppress("UNCHECKED_CAST")
                    val routes = param.result as? List<android.media.MediaRoute2Info> ?: return@after
                    param.result = CastFixesPatch.filterRoutes(routes)
                }
            }
        )
    }.onFailure { PatcherLog.info(it) { "YTM CastFixes: filterRoutes skipped" } }

    insertLiteralOverride(45418016L, false)

    runCatching {
        RestoreQueueFromHomepageFingerprint.hookMethod {
            before { param ->
                if (CastFixesPatch.skipQueueRestoration()) {
                    param.result = Unit
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM CastFixes: skipQueueRestoration skipped" } }
}
