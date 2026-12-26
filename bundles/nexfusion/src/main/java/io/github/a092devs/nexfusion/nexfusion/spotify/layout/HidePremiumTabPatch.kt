// Ported from 2eno/2eno-patches and yobreehs/yfimeF (GPL-3.0).
// https://github.com/2eno/2eno-patches
// https://github.com/yobreehs/yfimeF
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.spotify.layout

import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.nexfusion.extension.spotify.HidePremiumTabPatch
import io.github.a092devs.nexfusion.nexfusion.spotify.navigationTabSetConstructor
import io.github.a092devs.nexfusion.nexfusion.spotify.premiumTabEnabledMethod

val HidePremiumTab = patch(
    name = "Hide Premium tab",
    description = "Removes the \"Premium\" tab from the bottom navigation bar.",
    use = false,
) {
    ::navigationTabSetConstructor.hookMethod {
        before { param ->
            val args = param.args
            val tabs = HidePremiumTabPatch.filterTabs(args[0], args[1], args[2], args[3], args[4]) ?: return@before
            tabs.copyInto(args)
            args[5] = HidePremiumTabPatch.filterFlags(args[5] as Int)
        }
    }

    runCatching {
        ::premiumTabEnabledMethod.hookMethod {
            before { param ->
                param.result = false
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "premium_tab_enabled property getter not found, relying on tab set filter" }
    }
}
