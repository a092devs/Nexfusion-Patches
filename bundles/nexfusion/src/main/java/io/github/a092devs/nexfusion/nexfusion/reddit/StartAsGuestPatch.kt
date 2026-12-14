package io.github.a092devs.nexfusion.nexfusion.reddit

import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.newInstance
import io.github.a092devs.nexfusion.patch

internal object IsLoginForcedFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        methodCall(smali = "Lcom/reddit/session/Session;->isLoggedOut()Z"),
        newInstance("Lcom/reddit/auth/login/forcelogin/RedditForceLoginGate\$isLoginForced\$"),
    ),
)

// Ported from MorpheApp/morphe-patches (GPL-3.0),
// patches/src/main/kotlin/app/morphe/patches/reddit/misc/guest/StartAsGuestPatch.kt.
val StartAsGuest = patch(
    name = "Start Reddit as guest",
    description = "Skips the forced startup login screen using Reddit's native guest browsing mode.",
    use = false,
) {
    runCatching {
        ::FrontPageApplicationHasFinishedOnboarding.hookMethod(
            XC_MethodReplacement.returnConstant(true),
        )
    }.onFailure {
        PatcherLog.info(it) { "NexFusion: Reddit guest onboarding anchor not found" }
    }

    runCatching {
        IsLoginForcedFingerprint.hookMethod(
            XC_MethodReplacement.returnConstant(false),
        )
    }.onFailure {
        PatcherLog.info(it) { "NexFusion: Reddit IsLoginForced anchor not found" }
    }
}

