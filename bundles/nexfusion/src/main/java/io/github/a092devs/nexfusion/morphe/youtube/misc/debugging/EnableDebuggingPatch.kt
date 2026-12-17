package io.github.a092devs.nexfusion.morphe.youtube.misc.debugging

import app.morphe.extension.youtube.settings.preference.SavedPushNotificationsPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.debugging.enableDebuggingPatch
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_40_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_41_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_42_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen

val EnableDebugging = enableDebuggingPatch(
    block = {
        dependsOn(VersionCheck)
    },
    hookIndexedBooleanFeatureFlag = { is_21_42_or_greater },
    hookStringFeatureFlag = { true },
    // 20.40 has changes not worth supporting.
    hookLongFeatureFlag = { !is_20_40_or_greater || is_20_41_or_greater },
    hookDoubleFeatureFlag = { !is_20_40_or_greater || is_20_41_or_greater },
    preferenceScreen = PreferenceScreen.MISC,
    additionalDebugPreferences = listOf(
        SwitchPreference(
            "morphe_debug_protobuffer",
            summary = true
        ),
        ListPreference("morphe_debug_litho"),
        SwitchPreference("morphe_debug_render_next", summary = true),
        SwitchPreference("morphe_debug_save_push_notifications", summary = true),
        NonInteractivePreference(
            "morphe_debug_saved_push_notifications",
            tag = SavedPushNotificationsPreference::class.java,
            selectable = true
        ),
    )
)
