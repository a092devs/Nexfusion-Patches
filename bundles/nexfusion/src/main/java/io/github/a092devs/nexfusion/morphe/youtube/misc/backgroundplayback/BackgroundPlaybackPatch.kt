package io.github.a092devs.nexfusion.morphe.youtube.misc.backgroundplayback

import app.morphe.extension.youtube.patches.BackgroundPlaybackPatch
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement.returnConstant
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols.disableNewPlayerControlsFeatureFlag
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_29_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_49_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_15_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_21_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_36_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_46_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.onCreateHook
import io.github.a092devs.nexfusion.patch

val BackgroundPlayback = patch(
    name = "Remove background playback restrictions",
    description = "Removes restrictions on background playback, including playing kids videos in the background.",
    use = false,
) {

    dependsOn(VersionCheck)

    PreferenceScreen.SHORTS.addPreferences(
        SwitchPreference("morphe_shorts_disable_background_playback")
    )

    PreferenceScreen.MISC.addPreferences(
        SwitchPreference("morphe_remove_background_playback_restrictions"),
        SwitchPreference("morphe_media_notification_only_in_background", summary = true),
        ListPreference("morphe_auto_pause_on_screen_lock")
    )

    onCreateHook.add { BackgroundPlaybackPatch.initialize(it) }

    BackgroundPlaybackManagerFingerprint.hookMethod {
        after {
            it.result = BackgroundPlaybackPatch.isBackgroundPlaybackAllowed(it.result as Boolean)
        }
    }

    ::backgroundPlaybackManagerShortsFingerprint.dexMethodList.forEach {
        it.hookMethod {
            after {
                it.result =
                    BackgroundPlaybackPatch.isBackgroundShortsPlaybackAllowed(it.result as Boolean)
            }
        }
    }

    // Enable background playback option in YouTube settings
    ::backgroundPlaybackSettingsSubFingerprint.hookMethod {
        after {
            if (BackgroundPlaybackPatch.isPatchEnabled()) it.result = true
        }
    }

    // Prevents playback from resuming if it was interrupted from the notification
    // and the app was subsequently brought to the foreground.
    if (is_21_15_or_greater) {
        insertLiteralOverride(45770945L, BackgroundPlaybackPatch::isAutomaticForegroundPlaybackAllowed)
    }

    // Prevents playback from pausing when the overlay video settings is invoked.
    if (is_20_49_or_greater) {
        insertLiteralOverride(45741823L, BackgroundPlaybackPatch::isAutomaticPlaybackPauseInFlyout)
    }

    // Force allowing background play for Shorts.
    insertLiteralOverride(45415425, true)

    // Force allowing background play for videos labeled for kids.
    if (is_21_46_or_greater) {
        runCatching { KidsBackgroundPlaybackPolicyControllerFingerprint.hookMethod(returnConstant(Unit)) }
    } else {
        runCatching { KidsBackgroundPlaybackPolicyControllerLegacyFingerprint.hookMethod(returnConstant(Unit)) }
    }

    // Fix PiP buttons not working after locking/unlocking device screen.
    if (!is_21_21_or_greater) {
        insertLiteralOverride(45638483L)
    }

    if (is_20_29_or_greater && !is_21_36_or_greater) {
        // Client flag that interferes with background playback of some video types.
        // Exact purpose is not clear and it's used in ~ 100 locations.
        // Flag cannot be forced off with 21.36+ or the player seekbar is missing.
        //
        // Edit: This override may not be needed and only 45752335L override might be needed.
        insertLiteralOverride(45698813L)
    }

    // If NewPlayerTypeEnumFeatureFlagFingerprint is overridden then must also
    // force off new player control flags otherwise player has no buttons visible.
    disableNewPlayerControlsFeatureFlag()

    runCatching {
        android.media.session.MediaSession::class.java
            .getDeclaredMethod("setMetadata", android.media.MediaMetadata::class.java)
            .hookMethod {
                before { param ->
                    val session = param.thisObject as? android.media.session.MediaSession ?: return@before
                    val metadata = param.args[0] as? android.media.MediaMetadata
                    app.morphe.extension.shared.patches.MediaSessionPatch.onSetMetadata(session, metadata)
                }
            }
    }

    if (is_21_15_or_greater) {
        insertLiteralOverride(45673165L, BackgroundPlaybackPatch::isMediaSessionUpdaterUsingPlayerEvents)
        insertLiteralOverride(45728291L, BackgroundPlaybackPatch::isShortsMediaSessionControlsAllowed)
        insertLiteralOverride(45737166L, BackgroundPlaybackPatch::isMediaSessionUpdateBatchingAllowed)
        insertLiteralOverride(45740757L, BackgroundPlaybackPatch::isMediaSessionUpdateBatchingAllowed)
        runCatching {
            ShortsBackgroundServiceFingerprint.hookMethod {
                after { param ->
                    val allowed = param.result as? Boolean ?: return@after
                    param.result = BackgroundPlaybackPatch.isShortsBackgroundServiceAllowed(allowed)
                }
            }
        }
        runCatching {
            io.github.a092devs.nexfusion.morphe.Fingerprint(
                definingClass = "Lcom/google/android/apps/youtube/app/watchwhile/MainActivity;",
                name = "onStart",
                returnType = "V",
                parameters = listOf(),
            ).hookMethod {
                before { BackgroundPlaybackPatch.onMainActivityStarted() }
            }
        }
        insertLiteralOverride(45621798L, BackgroundPlaybackPatch::isShortsListenersKept)
        runCatching {
            MediaSessionImagesLoadedFingerprint.hookMethod {
                before { param ->
                    if (BackgroundPlaybackPatch.isMediaSessionImageOfShort()) {
                        param.result = null
                    }
                }
            }
        }
        runCatching {
            val playWhenReadyField = ::bgPlayWhenReadyField.field.apply { isAccessible = true }
            PlayerLoadVideoFingerprint.hookMethod {
                before { param ->
                    val player = param.thisObject ?: return@before
                    val current = playWhenReadyField.getBoolean(player)
                    val allowed = BackgroundPlaybackPatch.isPlaybackStartAllowed(player, current)
                    if (allowed != current) {
                        playWhenReadyField.setBoolean(player, allowed)
                    }
                }
            }
        }
    }

    runCatching {
        ShortsBackgroundServiceFingerprint.hookMethod {
            before {
                BackgroundPlaybackPatch.isShortPlayingInBackground()
            }
        }
    }
}

private object PlayerSetPlayWhenReadyFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Z", "Z"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, type = "Z"),
        fieldAccess(opcode = Opcode.IPUT_BOOLEAN, type = "Z"),
        opcode(Opcode.IF_EQZ, location = MatchAfterImmediately()),
        opcode(Opcode.CONST_4, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT_BOOLEAN, type = "Z", location = MatchAfterImmediately()),
        methodCall(
            definingClass = "Landroidx/media3/exoplayer/ExoPlayer;",
            returnType = "V",
            parameters = listOf("Z")
        )
    )
)

private object PlayerLoadVideoFingerprint : Fingerprint(
    returnType = "L",
    parameters = listOf("L"),
    filters = listOf(
        string("loadVideo."),
        fieldAccess(opcode = Opcode.IPUT_BOOLEAN, type = "Z"),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, returnType = "V", parameters = listOf("L"), location = MatchAfterImmediately())
    )
)

private val bgPlayWhenReadyField = findFieldDirect {
    PlayerSetPlayWhenReadyFingerprint.instructionMatches.first().instruction.fieldRef!!
}
