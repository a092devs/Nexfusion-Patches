package io.github.a092devs.nexfusion.morphe.youtube.interaction.postimages

import android.view.MotionEvent
import android.view.ViewGroup
import app.morphe.extension.youtube.patches.CommunityShelfPostsPatch
import app.morphe.extension.youtube.patches.OpenPostImagesFullscreenPatch
import com.google.protobuf.MessageLite
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableStringOverride
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.textComponentPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.commandrouter.CommandRouterExecuteCommandFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.misc.proto.elementProtoParserHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object FeedComponentHostTouchFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/litho/ComponentHost;",
    name = "dispatchTouchEvent",
    returnType = "Z",
    parameters = listOf("Landroid/view/MotionEvent;"),
)

val OpenPostImagesFullscreen = patch(
    name = "Open post images in fullscreen",
    description = "Adds options to open the images of posts in fullscreen, to show the full text of the posts " +
        "of community shelves, and to disable opening the community by tapping these posts.",
    use = false,
) {
    dependsOn(
        elementProtoParserHookPatch,
        textComponentPatch,
    )

    PreferenceScreen.FEED.addPreferences(
        SwitchPreference("morphe_open_post_images_fullscreen", summary = true),
        SwitchPreference("morphe_show_full_feed_post_text", summary = true),
        SwitchPreference("morphe_expand_feed_post_text", summary = true),
        SwitchPreference("morphe_disable_post_card_community_navigation", summary = true),
    )

    hookElement(OpenPostImagesFullscreenPatch::onElementLoaded)
    hookElement(CommunityShelfPostsPatch::onElementLoaded)
    hookSpannableStringOverride(CommunityShelfPostsPatch::onLithoTextLoaded)

    runCatching {
        FeedComponentHostTouchFingerprint.hookMethod {
            before { param ->
                val host = param.thisObject as? ViewGroup ?: return@before
                val event = param.args[0] as? MotionEvent ?: return@before
                if (CommunityShelfPostsPatch.onHostTouch(host, event)) {
                    param.result = true
                }
            }
        }
    }

    runCatching {
        CommandRouterExecuteCommandFingerprint.hookMethod {
            before { param ->
                val command = param.args.getOrNull(0) as? MessageLite ?: return@before
                @Suppress("UNCHECKED_CAST")
                val context = param.args.getOrNull(1) as? Map<String, Any>
                if (CommunityShelfPostsPatch.onCommand(command, context)) {
                    param.result = null
                }
            }
        }
    }
}
