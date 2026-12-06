package io.github.a092devs.nexfusion.nexfusion.reddit

import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.patch

// Ported from MorpheApp/morphe-patches (GPL-3.0).
val SanitizeSharingLinks = patch(
    name = "Sanitize Reddit sharing links",
    description = "Removes tracking query parameters from shared links.",
    use = false,
) {
    runCatching {
        ShareLinkFormatterFingerprint.hookMethod {
            before { param ->
                val url = app.morphe.extension.reddit.patches.SanitizeSharingLinksPatch
                    .changeShareDomain(param.args[0] as? String)
                param.args[0] = url
                if (app.morphe.extension.reddit.patches.SanitizeSharingLinksPatch.stripQueryParameters()) {
                    param.result = url
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "NexFusion: Reddit share-link formatter anchor not found" }
    }
}
