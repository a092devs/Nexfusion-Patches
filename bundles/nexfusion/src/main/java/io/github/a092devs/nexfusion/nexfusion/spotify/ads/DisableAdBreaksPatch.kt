// Ported from 2eno/2eno-patches and yobreehs/yfimeF (GPL-3.0).
// https://github.com/2eno/2eno-patches
// https://github.com/yobreehs/yfimeF
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.spotify.ads

import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.nexfusion.extension.spotify.DisableAdBreaksPatch
import io.github.a092devs.nexfusion.nexfusion.spotify.coroutineClientBaseConstructor

val DisableAdBreaks = patch(
    name = "Disable ad breaks",
    description = "Disables the ad slots that play ads between songs. Experimental.",
    use = false,
) {
    runCatching {
        ::coroutineClientBaseConstructor.hookMethod {
            before { param ->
                val transport = param.args.getOrNull(0) ?: return@before
                DisableAdBreaksPatch.onTransportCreated(transport)
            }
        }
        PatcherLog.info { "Spotify: Disable ad breaks hook registered" }
    }.onFailure {
        PatcherLog.error(it) { "Spotify: Disable ad breaks hook failed" }
    }
}
