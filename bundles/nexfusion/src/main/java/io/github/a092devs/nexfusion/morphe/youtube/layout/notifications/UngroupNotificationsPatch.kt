package io.github.a092devs.nexfusion.morphe.youtube.layout.notifications

import app.morphe.extension.youtube.patches.UngroupNotificationsPatch
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.newInstance
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_40_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.VideoId
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.videoIdHooks
import io.github.a092devs.nexfusion.patch

private object NetworkResponseHeadersFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.STATIC),
    returnType = "Ljava/util/Map;",
    parameters = listOf("Ljava/util/List;"),
    filters = listOf(
        newInstance("Ljava/util/TreeMap;"),
        fieldAccess(
            opcode = Opcode.SGET_OBJECT,
            definingClass = "Ljava/lang/String;",
            name = "CASE_INSENSITIVE_ORDER",
        )
    )
)

private object NetworkResponseBytesConstructorFingerprint : Fingerprint(
    classFingerprint = NetworkResponseHeadersFingerprint,
    name = "<init>",
    parameters = listOf("I", "[B", "Ljava/util/Map;", "Ljava/util/List;", "Z"),
)

private object NetworkResponseBuffersConstructorFingerprint : Fingerprint(
    classFingerprint = NetworkResponseHeadersFingerprint,
    name = "<init>",
    parameters = listOf("I", "Ljava/lang/Iterable;", "Ljava/util/List;", "Z", "Z"),
)

private object NetworkResponseBuffersConstructorLegacyFingerprint : Fingerprint(
    classFingerprint = NetworkResponseHeadersFingerprint,
    name = "<init>",
    parameters = listOf("I", "Ljava/lang/Iterable;", "Ljava/util/List;"),
)

val UngroupNotifications = patch(
    name = "Ungroup notifications",
    description = "Adds an option to show every video of the notifications that YouTube groups by " +
        "channel as its own notification.",
    use = false,
) {
    dependsOn(
        VersionCheck,
        VideoId,
        VideoInformationPatch,
        PlayerTypeHook,
    )

    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_ungroup_notifications", summary = true)
    )

    videoIdHooks.add(UngroupNotificationsPatch::onVideoLoaded)

    runCatching {
        NetworkResponseBytesConstructorFingerprint.hookMethod {
            before { param ->
                val bytes = param.args[1] as? ByteArray ?: return@before
                param.args[1] = UngroupNotificationsPatch.ungroupNotifications(bytes)
            }
        }
    }

    val buffersConstructorFingerprint = if (is_21_40_or_greater) {
        NetworkResponseBuffersConstructorFingerprint
    } else {
        NetworkResponseBuffersConstructorLegacyFingerprint
    }

    runCatching {
        buffersConstructorFingerprint.hookMethod {
            before { param ->
                @Suppress("UNCHECKED_CAST")
                val iterable = param.args[1] as? Iterable<java.nio.ByteBuffer> ?: return@before
                param.args[1] = UngroupNotificationsPatch.ungroupNotifications(iterable)
            }
        }
    }
}
