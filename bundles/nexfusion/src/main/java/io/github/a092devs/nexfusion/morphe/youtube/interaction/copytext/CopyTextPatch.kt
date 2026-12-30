package io.github.a092devs.nexfusion.morphe.youtube.interaction.copytext

import android.view.MotionEvent
import android.view.ViewGroup
import app.morphe.extension.youtube.patches.CopyTextPatch
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableStringOverride
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.textComponentPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.rendernext.hookRenderNextTouch
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.patch

private object ComponentHostDispatchTouchEventFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/litho/ComponentHost;",
    name = "dispatchTouchEvent",
    returnType = "Z",
    parameters = listOf("Landroid/view/MotionEvent;")
)

val CopyText = patch(
    name = "Copy text",
    description = "Adds options to copy the video title and comments, and to select text of video descriptions " +
        "and posts, by tapping and holding them.",
    use = false,
) {
    dependsOn(
        textComponentPatch,
        VideoInformationPatch,
        VersionCheck,
    )

    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_copy_video_title", summary = true),
        SwitchPreference("morphe_copy_post_text", summary = true),
        SwitchPreference("morphe_copy_select_text", summary = true),
        SwitchPreference("morphe_copy_comments", summary = true),
    )

    hookSpannableStringOverride(CopyTextPatch::onLithoTextLoaded)

    runCatching {
        ComponentHostDispatchTouchEventFingerprint.hookMethod {
            before { param ->
                val host = param.thisObject as? ViewGroup ?: return@before
                val event = param.args[0] as? MotionEvent ?: return@before
                CopyTextPatch.onComponentHostTouch(host, event)
            }
        }
    }

    hookRenderNextTouch(CopyTextPatch::onRenderNextTouch)
}
