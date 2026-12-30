package io.github.a092devs.nexfusion.morphe.youtube.misc.fix.mediasession

import android.app.Activity
import app.morphe.extension.youtube.patches.FixMediaSessionStopPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.anyInstruction
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_42_or_greater
import io.github.a092devs.nexfusion.patch

private object MediaSessionOwnerChangedFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        string("MediaSession owner changed: %s -> %s"),
        fieldAccess(opcode = Opcode.IPUT_OBJECT, type = "Ljava/lang/Object;"),
    ),
)

private object MediaSessionStartFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this"),
        methodCall(returnType = "Z", parameters = listOf()),
        string("MediaSession setActive(true)"),
    ),
)

private object MediaSessionConstructorFingerprint : Fingerprint(
    classFingerprint = MediaSessionStartFingerprint,
    name = "<init>",
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_DIRECT, definingClass = "Ljava/lang/Object;", name = "<init>"),
    ),
)

private object BackgroundPlaybackStopFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET, definingClass = "this", type = "I"),
        opcode(Opcode.IF_NE, location = MatchAfterWithin(4)),
        anyInstruction(
            string("About to stop background service while in a pending state."),
            string("%s: About to stop background service while in a pending state."),
        ),
    ),
)

private object BackgroundPlaybackToForegroundFingerprint : Fingerprint(
    classFingerprint = BackgroundPlaybackStopFingerprint,
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(smali = "Landroid/content/Context;->bindService(Landroid/content/Intent;Landroid/content/ServiceConnection;I)Z"),
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, definingClass = "this", type = "Z"),
        io.github.a092devs.nexfusion.morphe.opcode(Opcode.IF_EQZ, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, type = "Z", location = MatchAfterImmediately()),
        io.github.a092devs.nexfusion.morphe.opcode(Opcode.IF_EQZ, location = MatchAfterImmediately()),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            definingClass = "this",
            parameters = listOf(),
            location = MatchAfterImmediately(),
        ),
    ),
)

private object BackgroundPlaybackPrepareFingerprint : Fingerprint(
    classFingerprint = BackgroundPlaybackStopFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(definingClass = "this", returnType = "Z", parameters = listOf()),
        methodCall(
            definingClass = "this",
            returnType = "V",
            parameters = listOf(),
            location = MatchAfterWithin(3),
        ),
    ),
)

private object MainActivityOnPauseFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/app/watchwhile/MainActivity;",
    name = "onPause",
    returnType = "V",
    parameters = listOf(),
)

private object MainActivityOnStopFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/app/watchwhile/MainActivity;",
    name = "onStop",
    returnType = "V",
    parameters = listOf(),
)

private object MainActivityOnResumeFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/app/watchwhile/MainActivity;",
    name = "onResume",
    returnType = "V",
    parameters = listOf(),
)

private object MediaSessionStopFingerprint : Fingerprint(
    classFingerprint = MediaSessionStartFingerprint,
    returnType = "V",
    parameters = listOf("Z"),
    filters = listOf(
        string("MediaSession setActive(false)"),
    ),
)

private val bgAppInBgObjFieldRef = findFieldDirect {
    BackgroundPlaybackToForegroundFingerprint.instructionMatches[3].instruction.fieldRef!!
}

private val bgAppInBgBoolFieldRef = findFieldDirect {
    BackgroundPlaybackToForegroundFingerprint.instructionMatches[4].instruction.fieldRef!!
}

private val mediaSessionFieldRef = findFieldDirect {
    MediaSessionStartFingerprint.instructionMatches[0].instruction.fieldRef!!
}

private val mediaSessionIsActiveMethodRef = findMethodDirect {
    MediaSessionStartFingerprint.instructionMatches[1].instruction.methodRef!!
}

private val mediaSessionOwnerFieldRef = findFieldDirect {
    MediaSessionOwnerChangedFingerprint.instructionMatches.last().instruction.fieldRef!!
}

private val bgTransitionStateFieldRef = findFieldDirect {
    BackgroundPlaybackStopFingerprint.instructionMatches.first().instruction.fieldRef!!
}

private val bgIsPlayingFieldRef = findFieldDirect {
    BackgroundPlaybackToForegroundFingerprint.instructionMatches[1].instruction.fieldRef!!
}

val FixMediaSessionStop = patch {
    dependsOn(
        VersionCheck,
        PlayerTypeHook,
    )

    runCatching {
        val startMethod = MediaSessionStartFingerprint.method
        val sessionField = ::mediaSessionFieldRef.field.apply { isAccessible = true }
        val isActiveMethod = ::mediaSessionIsActiveMethodRef.method
        val ownerField = if (is_21_42_or_greater) {
            runCatching { ::mediaSessionOwnerFieldRef.field.apply { isAccessible = true } }.getOrNull()
        } else {
            null
        }

        MediaSessionConstructorFingerprint.hookMethod {
            after { param ->
                val sessionObj = param.thisObject ?: return@after
                FixMediaSessionStopPatch.setMediaSession(
                    object : FixMediaSessionStopPatch.MediaSession {
                        override fun patch_start() {
                            ownerField?.set(sessionObj, null)
                            startMethod.invoke(sessionObj)
                        }

                        override fun patch_isActive(): Boolean {
                            val inner = sessionField.get(sessionObj) ?: return false
                            return isActiveMethod.invoke(inner) as? Boolean ?: false
                        }
                    },
                )
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "FixMediaSessionStop: MediaSession hook skipped" }
    }

    runCatching {
        val stopMethod = BackgroundPlaybackStopFingerprint.method
        val prepareMethod = BackgroundPlaybackPrepareFingerprint.method
        val toForegroundMethod = BackgroundPlaybackToForegroundFingerprint.method
        val transitionField = ::bgTransitionStateFieldRef.field.apply { isAccessible = true }
        val isPlayingField = ::bgIsPlayingFieldRef.field.apply { isAccessible = true }

        val bgClass = stopMethod.declaringClass
        for (ctor in bgClass.declaredConstructors) {
            ctor.hookMethod {
                after { param ->
                    val bgObj = param.thisObject ?: return@after
                    FixMediaSessionStopPatch.setBackgroundPlayback(
                        object : FixMediaSessionStopPatch.BackgroundPlayback {
                            override fun patch_stop() {
                                stopMethod.invoke(bgObj)
                            }

                            override fun patch_prepare() {
                                prepareMethod.invoke(bgObj)
                            }

                            override fun patch_moveToForeground() {
                                toForegroundMethod.invoke(bgObj)
                            }

                            override fun patch_isPlaying(): Boolean {
                                return isPlayingField.getBoolean(bgObj)
                            }

                            override fun patch_setPlaying(playing: Boolean) {
                                isPlayingField.setBoolean(bgObj, playing)
                            }

                            override fun patch_isIdle(): Boolean {
                                return transitionField.getInt(bgObj) == 0
                            }
                        },
                    )
                }
            }
        }

        MainActivityOnPauseFingerprint.hookMethod {
            before { param ->
                val activity = param.thisObject as? Activity ?: return@before
                FixMediaSessionStopPatch.onMainActivityPaused(activity)
            }
        }
        MainActivityOnStopFingerprint.hookMethod {
            after { FixMediaSessionStopPatch.onMainActivityStopped() }
        }
        MainActivityOnResumeFingerprint.hookMethod {
            before { FixMediaSessionStopPatch.onMainActivityResumed() }
        }
        BackgroundPlaybackPrepareFingerprint.hookMethod {
            before { param ->
                if (!FixMediaSessionStopPatch.isBackgroundPlaybackPrepareAllowed()) {
                    param.result = null
                }
            }
        }
        BackgroundPlaybackStopFingerprint.hookMethod {
            before { param ->
                if (!FixMediaSessionStopPatch.isBackgroundPlaybackStopAllowed()) {
                    param.result = null
                }
            }
        }
        val appInBgObjField = ::bgAppInBgObjFieldRef.field.apply { isAccessible = true }
        val appInBgBoolField = ::bgAppInBgBoolFieldRef.field.apply { isAccessible = true }
        val origAppInBg = ThreadLocal<Boolean?>()
        BackgroundPlaybackToForegroundFingerprint.hookMethod {
            before { param ->
                val bgObj = param.thisObject ?: return@before
                val holder = appInBgObjField.get(bgObj) ?: return@before
                val current = appInBgBoolField.getBoolean(holder)
                val updated = FixMediaSessionStopPatch.isAppInBackground(current)
                if (updated != current) {
                    origAppInBg.set(current)
                    appInBgBoolField.setBoolean(holder, updated)
                }
            }
            after { param ->
                val prev = origAppInBg.get() ?: return@after
                origAppInBg.remove()
                val holder = param.thisObject?.let { appInBgObjField.get(it) } ?: return@after
                appInBgBoolField.setBoolean(holder, prev)
            }
        }
        if (!is_21_42_or_greater) {
            runCatching {
                MediaSessionStopFingerprint.hookMethod {
                    before { param ->
                        val stop = param.args.getOrNull(0) as? Boolean ?: return@before
                        if (!FixMediaSessionStopPatch.isMediaSessionStopAllowed(stop)) {
                            param.result = null
                        }
                    }
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "FixMediaSessionStop: BackgroundPlayback hook skipped" }
    }
}
