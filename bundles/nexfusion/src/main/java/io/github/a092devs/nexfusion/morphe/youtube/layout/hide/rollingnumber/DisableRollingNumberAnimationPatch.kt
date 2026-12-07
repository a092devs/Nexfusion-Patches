package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.rollingnumber

import android.text.style.ImageSpan
import app.morphe.extension.youtube.patches.DisableRollingNumberAnimationsPatch
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.newInstance
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

private object RollingNumberTextViewAnimationUpdateFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/graphics/Bitmap;"),
    filters = listOf(
        newInstance("Landroid/text/style/ImageSpan;"),
        methodCall(definingClass = "Landroid/text/SpannableString;", name = "setSpan"),
        methodCall(name = "setText", parameters = listOf("Ljava/lang/CharSequence;")),
    ),
)

val DisableRollingNumberAnimation = patch(
    name = "Disable rolling number animations",
    description = "Adds an option to disable rolling number animations of video view count, user likes, and upload time.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_disable_rolling_number_animations", summary = true),
    )

    runCatching {
        RollingNumberTextViewAnimationUpdateFingerprint.hookMethod(
            scopedHook(DexMethod("Landroid/text/SpannableString;->setSpan(Ljava/lang/Object;III)V").toMember()) {
                before { param ->
                    if (param.args.getOrNull(0) is ImageSpan &&
                        DisableRollingNumberAnimationsPatch.disableRollingNumberAnimations()
                    ) {
                        param.result = null
                    }
                }
            }
        )
    }
}
