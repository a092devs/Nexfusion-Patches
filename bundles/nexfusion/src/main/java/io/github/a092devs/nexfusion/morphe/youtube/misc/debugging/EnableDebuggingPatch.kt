package io.github.a092devs.nexfusion.morphe.youtube.misc.debugging

import app.morphe.extension.youtube.patches.RenderNextLoggingPatch
import app.morphe.extension.youtube.settings.preference.SavedPushNotificationsPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.debugging.enableDebuggingPatch
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.rendernext.hookRenderNextLayout
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_40_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_41_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_42_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen

val EnableDebugging = enableDebuggingPatch(
    block = {
        dependsOn(VersionCheck)
        runCatching {
            val pushNotifFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
                returnType = "V",
                parameters = listOf("Landroid/content/Context;", "L"),
                filters = listOf(
                    io.github.a092devs.nexfusion.morphe.string("Exception processing push notif renderer."),
                ),
            )
            pushNotifFp.hookMethod {
                before { param ->
                    val raw = param.args.getOrNull(1) ?: return@before
                    val msg = io.github.a092devs.nexfusion.morphe.shared.misc.proto.asBundleMessageLite(raw) ?: return@before
                    app.morphe.extension.youtube.patches.SavePushNotificationsPatch.savePushNotification(msg)
                }
            }
        }
        hookRenderNextLayout(RenderNextLoggingPatch::onRenderNextLayout)
    },
    hookIndexedBooleanFeatureFlag = { is_21_42_or_greater },
    hookStringFeatureFlag = { true },
    // 20.40 has changes not worth supporting.
    hookLongFeatureFlag = { !is_20_40_or_greater || is_20_41_or_greater },
    hookDoubleFeatureFlag = { !is_20_40_or_greater || is_20_41_or_greater },
    preferenceScreen = PreferenceScreen.MISC,
    additionalDebugPreferences = listOf(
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
