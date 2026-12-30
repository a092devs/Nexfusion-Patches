package io.github.a092devs.nexfusion.morphe.youtube.video.codecs

import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint

internal object Vp9CapabilityFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    strings = listOf(
        "vp9_supported",
        "video/x-vnd.on2.vp9"
    )
)

internal object CodecSupportCheckFingerprint : Fingerprint(
    classFingerprint = Vp9CapabilityFingerprint,
    returnType = "Z",
    parameters = listOf(
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Z",
        "Ljava/util/Set;",
        "Ljava/util/Set;",
        "L",
        "I"
    )
)
