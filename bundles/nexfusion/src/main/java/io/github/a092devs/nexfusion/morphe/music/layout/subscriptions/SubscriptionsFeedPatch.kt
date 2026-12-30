/*
 * Copyright 2026 NexFusion contributors
 */

package io.github.a092devs.nexfusion.morphe.music.layout.subscriptions

import app.morphe.extension.music.patches.subscriptions.SubscriptionsFeedPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch

private object SubFeedBrowseRequestCallsFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "L"),
    filters = listOf(
        string("FEmusic_liked_playlists"),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, returnType = "V")
    )
)

val SubscriptionsFeed = patch(
    name = "Subscriptions feed",
    description = "Adds an option to show a chronological subscriptions feed."
) {
    dependsOn(SettingsHook)
    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_music_subscriptions_feed")
    )

    runCatching {
        SubFeedBrowseRequestCallsFingerprint.hookMethod {
            after {
                SubscriptionsFeedPatch.getPage(null, null)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "SubscriptionsFeed: hook skipped" }
    }
}
