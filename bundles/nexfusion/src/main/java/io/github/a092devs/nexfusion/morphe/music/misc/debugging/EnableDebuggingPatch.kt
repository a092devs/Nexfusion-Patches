package io.github.a092devs.nexfusion.morphe.music.misc.debugging

import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.misc.debugging.enableDebuggingPatch
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference

val EnableDebugging = enableDebuggingPatch(
    // String feature flag does not appear to be present with YT Music.
    hookStringFeatureFlag = { false },
    hookLongFeatureFlag = { true },
    hookDoubleFeatureFlag = { true },
    preferenceScreen = PreferenceScreen.MISC,
    additionalDebugPreferences = listOf(ListPreference("morphe_debug_litho"))
)