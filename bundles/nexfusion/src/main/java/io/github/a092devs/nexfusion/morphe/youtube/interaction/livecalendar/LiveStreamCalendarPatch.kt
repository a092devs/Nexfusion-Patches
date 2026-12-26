/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/6970
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package io.github.a092devs.nexfusion.morphe.youtube.interaction.livecalendar

import app.morphe.extension.shared.Logger
import app.morphe.extension.youtube.patches.livecalendar.LiveStreamCalendarPatch as ExtLiveStreamCalendar
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.asBundleMessageLite
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.commandrouter.CommandRouterExecuteCommandFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

@Suppress("unused")
val LiveStreamCalendar = patch(
    name = "Live stream calendar",
    description = "Adds an option to add an upcoming live stream to the calendar of the device " +
        "when 'Notify me' is tapped, and to remove it when the reminder is turned off.",
    use = false,
) {
    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_live_stream_calendar", summary = true)
    )

    runCatching {
        CommandRouterExecuteCommandFingerprint.hookMethod {
            before { param ->
                val cmd = asBundleMessageLite(param.args.getOrNull(0)) ?: return@before
                ExtLiveStreamCalendar.onCommand(cmd)
            }
        }
    }.onFailure {
        Logger.printException({ "LiveStreamCalendar: CommandRouterExecuteCommand hook failed" }, it)
    }
}
