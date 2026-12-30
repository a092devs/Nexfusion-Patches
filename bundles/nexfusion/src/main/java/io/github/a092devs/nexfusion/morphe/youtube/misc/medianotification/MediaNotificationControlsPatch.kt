package io.github.a092devs.nexfusion.morphe.youtube.misc.medianotification

import app.morphe.extension.shared.patches.MediaNotificationControlsPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object PlaybackNotificationAddActionFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "I", "I", "Landroid/app/PendingIntent;", "Ljava/util/List;", "Z"),
    filters = listOf(
        methodCall(smali = "Landroid/content/Context;->getText(I)Ljava/lang/CharSequence;"),
    ),
)

private object MediaSessionSkipToNextFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(string("onSkipToNext()")),
)

private object MediaSessionSkipToPreviousFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(string("onSkipToPrevious()")),
)

private object MediaSessionFastForwardFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(string("onFastForward()")),
)

private object MediaSessionRewindFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(string("onRewind()")),
)

// Requires compile-time superclass method override for MediaSessionSeekRelativeFingerprint (getSeekLength).
private const val SEEK_LENGTH_SUPPORTED = false

val MediaNotificationControls = patch(
    name = "Media notification controls",
    description = "Adds options to hide or repurpose the previous and next actions in the media notification.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        *buildList {
            add(ListPreference("morphe_notification_media_prev_next"))
            if (SEEK_LENGTH_SUPPORTED) {
                // Missing upstream hook: getSeekLength(J)J requires DexLib2 superclass method rewrite.
                add(TextPreference("morphe_seek_notification_media_rewind_length", inputType = InputType.NUMBER))
                add(TextPreference("morphe_seek_notification_media_fast_forward_length", inputType = InputType.NUMBER))
            }
        }.toTypedArray(),
    )

    runCatching {
        PlaybackNotificationAddActionFingerprint.hookMethod {
            before { param ->
                val titleResId = param.args.getOrNull(2) as? Int ?: return@before
                if (MediaNotificationControlsPatch.hideNotificationAction(titleResId)) {
                    param.result = null
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "MediaNotificationControls: addAction hook skipped" } }

    runCatching {
        val ffMethod = MediaSessionFastForwardFingerprint.method.apply { isAccessible = true }
        val rwMethod = MediaSessionRewindFingerprint.method.apply { isAccessible = true }

        MediaSessionSkipToNextFingerprint.hookMethod {
            before { param ->
                if (MediaNotificationControlsPatch.seekInsteadOfSkip()) {
                    ffMethod.invoke(param.thisObject)
                    param.result = null
                }
            }
        }
        MediaSessionSkipToPreviousFingerprint.hookMethod {
            before { param ->
                if (MediaNotificationControlsPatch.seekInsteadOfSkip()) {
                    rwMethod.invoke(param.thisObject)
                    param.result = null
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "MediaNotificationControls: skip/seek hook skipped" } }
}
