package io.github.a092devs.nexfusion.morphe.youtube.misc.fix.guidecache

import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_28_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_31_or_greater
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

internal val FixGuideCache = patch(
    description = "Fixes startup guide responses not being cached.",
) {
    dependsOn(VersionCheck)
    if (!is_21_28_or_greater || is_21_31_or_greater) return@patch

    runCatching {
        ::guideAccountCheckMethods.dexMethodList.forEach { accountCheck ->
            GuideResponseAccountFingerprint.hookMethod(scopedHook(accountCheck.toMethod()) {
                after {
                    if (it.args[0] == 1073830184) it.result = true
                }
            })
        }
    }
}
