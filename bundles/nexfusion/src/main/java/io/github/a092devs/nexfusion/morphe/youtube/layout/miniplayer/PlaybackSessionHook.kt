package io.github.a092devs.nexfusion.morphe.youtube.layout.miniplayer

import android.app.Activity
import android.media.session.MediaSession
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.youtube.patches.MiniplayerPatch as ExtensionMiniplayerPatch
import app.morphe.extension.youtube.patches.playback.PlaybackSessionPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.StringComparisonType
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.shared.YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE
import io.github.a092devs.nexfusion.morphe.youtube.video.information.PlayerInitFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.video.information.videoTimeHooks
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod
import java.lang.reflect.Field
import java.lang.reflect.Method

private object PlaybackStartDescriptorToStringFingerprint : Fingerprint(
    name = "toString",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/String;",
    filters = listOf(
        methodCall(smali = "Ljava/util/Locale;->getDefault()Ljava/util/Locale;"),
        methodCall(returnType = "Ljava/lang/String;", parameters = listOf()),
        string(
            "PlaybackStartDescriptor:\n  VideoId:%s\n  PlaylistId:%s\n  Index:%d\n  VideoIds:%s",
            StringComparisonType.STARTS_WITH,
        ),
    ),
)

private object PlaybackStartDescriptorStartPausedFingerprint : Fingerprint(
    classFingerprint = PlaybackStartDescriptorToStringFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        literal(0x4000L),
        fieldAccess(opcode = Opcode.IPUT_BOOLEAN, type = "Z"),
    ),
)

private object PlaybackStartDescriptorStartPositionFingerprint : Fingerprint(
    classFingerprint = PlaybackStartDescriptorToStringFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("J"),
    filters = listOf(
        literal(0x200L),
        fieldAccess(opcode = Opcode.IPUT_WIDE, type = "J"),
    ),
)

private object PlaybackStartDescriptorBuilderFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "L",
    parameters = listOf(),
    filters = listOf(
        string("Only one of localProto, command, videoIdList can be set"),
        fieldAccess(definingClass = "this", opcode = Opcode.IGET_OBJECT, type = "Ljava/util/List;"),
        methodCall(definingClass = "Ljava/util/List;", name = "get"),
    ),
)

private object VideoPlaybackIntentFingerprint : Fingerprint(
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf("L", "Ljava/util/Map;"),
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = listOf(), returnType = "L"),
        opcode(Opcode.MOVE_RESULT_OBJECT, MatchAfterImmediately()),
        string("PLAYBACK_START_DESCRIPTOR_MUTATOR", MatchAfterImmediately()),
        string("force_fullscreen"),
        string("VideoPresenterConstants.VIDEO_THUMBNAIL_BITMAP_KEY"),
    ),
)

private object PlayerStatusForSessionFingerprint : Fingerprint(
    classFingerprint = PlayerInitFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        opcode(Opcode.SGET_OBJECT),
        methodCall(definingClass = "Lj$/time/Instant;", name = "plus"),
    ),
)

private val sessionDescriptorVideoIdMethod = findMethodDirect {
    PlaybackStartDescriptorToStringFingerprint.instructionMatches[1].instruction.methodRef!!
}

private val sessionDescriptorBuilderVideoIdListField = findFieldDirect {
    PlaybackStartDescriptorBuilderFingerprint.instructionMatches[1].instruction.fieldRef!!
}

private val sessionWatchDescriptorGetterMethod = findMethodDirect {
    VideoPlaybackIntentFingerprint.instructionMatches[0].instruction.methodRef!!
}

internal val PlaybackSessionHook = patch(
    description = "Saves the playback session, and restores it paused in the miniplayer when YouTube starts.",
) {
    setExtensionIsPatchIncluded(PlaybackSessionPatch::class.java)

    // 1. MainActivity.onCreate -> PlaybackSessionPatch.initialize(activity, state)
    try {
        DexMethod("$YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE->onCreate(Landroid/os/Bundle;)V").hookMethod {
            before { param ->
                val activity = param.thisObject as? Activity ?: return@before
                val state = param.args.getOrNull(0) as? Bundle
                PlaybackSessionPatch.initialize(activity, state)
            }
        }
    } catch (t: Throwable) {
        PatcherLog.info(t) { "NexFusion YouTube: PlaybackSession initialize hook skipped" }
    }

    // 2. PlayerType -> observeWatchPlayer(view)
    try {
        ::PlayerTypeFingerprint.hookMethod {
            before { param ->
                val view = param.thisObject as? View ?: return@before
                PlaybackSessionPatch.observeWatchPlayer(view)
            }
        }
    } catch (t: Throwable) {
        PatcherLog.info(t) { "NexFusion YouTube: PlaybackSession PlayerType hook skipped" }
    }

    // 3. VideoTime & PlayerStatus
    videoTimeHooks.add { time -> PlaybackSessionPatch.videoTimeChanged(time) }
    try {
        PlayerStatusForSessionFingerprint.hookMethod {
            before { param ->
                val status = param.args.firstOrNull() as? Enum<*> ?: return@before
                PlaybackSessionPatch.onPlayerStatus(status)
            }
        }
    } catch (t: Throwable) {
        PatcherLog.info(t) { "NexFusion YouTube: PlaybackSession PlayerStatus hook skipped" }
    }

    // 4. MediaSession -> attachMediaSession(session)
    try {
        XposedBridge.hookAllConstructors(
            MediaSession::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val session = param.thisObject as? MediaSession ?: return
                    PlaybackSessionPatch.attachMediaSession(session)
                }
            },
        )
    } catch (t: Throwable) {
        PatcherLog.info(t) { "NexFusion YouTube: PlaybackSession MediaSession hook skipped" }
    }

    // 5. Restored miniplayer overlay badge/controls
    try {
        val overlayLayoutId = ResourceUtils.getLayoutIdentifier("modern_miniplayer_controls_overlay")
        if (overlayLayoutId != 0) {
            XposedBridge.hookAllMethods(
                LayoutInflater::class.java,
                "inflate",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val resId = param.args.firstOrNull() as? Int ?: return
                        if (resId == overlayLayoutId) {
                            val view = param.result as? View ?: return
                            ExtensionMiniplayerPatch.bindRestoredMiniplayerOverlay(view)
                        }
                    }
                },
            )
        }
    } catch (t: Throwable) {
        PatcherLog.info(t) { "NexFusion YouTube: PlaybackSession overlay inflation hook skipped" }
    }

    // 6. PlaybackStartDescriptor adapter & VideoPlaybackIntent hook
    try {
        val videoIdMethod: Method = ::sessionDescriptorVideoIdMethod.method.apply { isAccessible = true }
        val startPausedMethod: Method = (PlaybackStartDescriptorStartPausedFingerprint.member as Method).apply {
            isAccessible = true
        }
        val startPositionMethod: Method = (PlaybackStartDescriptorStartPositionFingerprint.member as Method).apply {
            isAccessible = true
        }
        val builderMethod: Method = (PlaybackStartDescriptorBuilderFingerprint.member as Method).apply {
            isAccessible = true
        }
        val builderClass = builderMethod.declaringClass
        val videoIdListField: Field = ::sessionDescriptorBuilderVideoIdListField.field.apply { isAccessible = true }

        fun wrapDescriptor(raw: Any): PlaybackSessionPatch.Descriptor {
            val adapter = object : PlaybackSessionPatch.Descriptor {
                override fun patch_sessionVideoId(): String =
                    (videoIdMethod.invoke(raw) as? String) ?: ""

                override fun patch_startSessionPaused() {
                    startPausedMethod.invoke(raw)
                }

                override fun patch_setSessionPosition(positionMilliseconds: Long) {
                    startPositionMethod.invoke(raw, positionMilliseconds)
                }

                override fun patch_newSessionQueue(videoIds: MutableList<String>): PlaybackSessionPatch.Descriptor {
                    val builder = builderClass.getDeclaredConstructor().apply { isAccessible = true }.newInstance()
                    videoIdListField.set(builder, videoIds)
                    val built = builderMethod.invoke(builder)!!
                    return wrapDescriptor(built)
                }
            }
            PlaybackSessionPatch.registerDescriptor(raw, adapter)
            return adapter
        }

        val watchIntentMethod = VideoPlaybackIntentFingerprint.memberOrNull
        val descriptorGetter = ::sessionWatchDescriptorGetterMethod.method
        if (watchIntentMethod != null) {
            XposedBridge.hookMethod(
                watchIntentMethod,
                scopedHook(descriptorGetter) {
                    after { param ->
                        val raw = param.result ?: return@after
                        wrapDescriptor(raw)
                        val context = outerParam.args.getOrNull(1) as? Map<*, *>
                        val prepared = PlaybackSessionPatch.prepareWatchDescriptor(raw, context)
                        if (prepared == null) {
                            outerParam.result = Unit
                        } else {
                            param.result = prepared
                        }
                    }
                },
            )
        }
    } catch (t: Throwable) {
        PatcherLog.info(t) { "NexFusion YouTube: PlaybackSession PlaybackStartDescriptor hook skipped" }
    }
}
