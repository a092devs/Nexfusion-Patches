package io.github.a092devs.nexfusion.morphe.music.layout.branding

import android.view.View
import app.morphe.extension.music.patches.StartupAnimationPatch
import app.morphe.extension.shared.patches.CustomBrandingPatch
import com.airbnb.lottie.LottieAnimationView
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private object CairoSplashAnimationConfigFingerprint : Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/music/activities/MusicActivity;",
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
    filters = listOf(
        resourceLiteral(ResourceType.LAYOUT, "main_activity_launch_animation"),
        checkCast("Lcom/airbnb/lottie/LottieAnimationView;"),
        resourceLiteral(ResourceType.RAW, "app_launch"),
        methodCall(definingClass = "Lcom/airbnb/lottie/LottieAnimationView;"),
    ),
)

private object SplashAnimationContentReadyFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(string("sa_fo")),
)

val StartupAnimation = patch(
    name = "Custom startup animation",
    description = "Adds an option to change or disable the startup splash animation.",
    use = false,
) {
    PreferenceScreen.GENERAL.addPreferences(
        ListPreference("morphe_splash_screen_style")
    )

    runCatching {
        val lottieCls = classLoader.loadClass("com.airbnb.lottie.LottieAnimationView")
        val setAnimMethod = lottieCls.getMethod("setAnimation", Int::class.javaPrimitiveType)
        CairoSplashAnimationConfigFingerprint.hookMethod(
            scopedHook(setAnimMethod) {
                before { param ->
                    val view = param.thisObject as? LottieAnimationView ?: return@before
                    val rawRes = param.args.firstOrNull() as? Int ?: return@before
                    StartupAnimationPatch.setSplashAnimationLottie(view, rawRes)
                    param.result = Unit
                }
            }
        )
        val findViewMethod = android.app.Activity::class.java.getMethod("findViewById", Int::class.javaPrimitiveType)
        CairoSplashAnimationConfigFingerprint.hookMethod(
            scopedHook(findViewMethod) {
                after { param ->
                    val view = param.result as? View ?: return@after
                    if (lottieCls.isInstance(view)) {
                        param.result = CustomBrandingPatch.getLottieViewOrNull(view)
                    }
                }
            }
        )
    }.onFailure { PatcherLog.info(it) { "YTM StartupAnimation: Lottie hook skipped" } }

    runCatching {
        SplashAnimationContentReadyFingerprint.hookMethod {
            before { it.result = Unit }
        }
    }.onFailure { PatcherLog.info(it) { "YTM StartupAnimation: ContentReady skipped" } }
}
