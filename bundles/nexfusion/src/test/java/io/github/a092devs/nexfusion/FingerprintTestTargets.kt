package io.github.a092devs.nexfusion

val fingerprintTestTargets = mapOf(
    "com.reddit.frontpage" to FingerprintTestTarget("reddit", "nexfusion/reddit"),
    "com.google.android.youtube" to FingerprintTestTarget("youtube", "morphe/youtube", "morphe/shared"),
    "com.google.android.apps.youtube.music" to FingerprintTestTarget("music", "morphe/music", "morphe/shared"),
    "com.spotify.music" to FingerprintTestTarget("spotify", "nexfusion/spotify"),
    "com.linkedin.android" to FingerprintTestTarget("linkedin", "nexfusion/linkedin"),
    "ch.protonvpn.android" to FingerprintTestTarget("protonvpn", "nexfusion/protonvpn"),
    "com.crunchyroll.crunchyroid" to FingerprintTestTarget("crunchyroll", "nexfusion/crunchyroll"),
)
