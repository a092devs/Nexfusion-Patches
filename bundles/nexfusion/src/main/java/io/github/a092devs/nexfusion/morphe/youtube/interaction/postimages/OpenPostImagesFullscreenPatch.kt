package io.github.a092devs.nexfusion.morphe.youtube.interaction.postimages

import android.view.MotionEvent
import android.view.ViewGroup
import app.morphe.extension.youtube.patches.CommunityShelfPostsPatch
import app.morphe.extension.youtube.patches.OpenPostImagesFullscreenPatch
import com.google.protobuf.MessageLite
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableStringOverride
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.textComponentPatch
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.commandrouter.CommandRouterExecuteCommandFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.rendernext.hookRenderNextTouch
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.proto.elementProtoParserHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object FeedComponentHostTouchFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/litho/ComponentHost;",
    name = "dispatchTouchEvent",
    returnType = "Z",
    parameters = listOf("Landroid/view/MotionEvent;"),
)

private object LithoTextMeasureFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Ljava/lang/CharSequence;"),
        fieldAccess(opcode = Opcode.IGET, definingClass = "this", type = "I"),
        string("Text layout measured to less than 0 pixels"),
    ),
)

private object LithoTextBoundsFingerprint : Fingerprint(
    classFingerprint = LithoTextMeasureFingerprint,
    returnType = "V",
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Ljava/lang/CharSequence;"),
        fieldAccess(opcode = Opcode.IGET, definingClass = "this", type = "I"),
        methodCall(smali = "Landroid/text/Layout;->getEllipsisStart(I)I"),
        methodCall(smali = "Landroid/text/TextUtils;->concat([Ljava/lang/CharSequence;)Ljava/lang/CharSequence;"),
    ),
)

private val lithoTextCharSeqField = findFieldDirect {
    LithoTextMeasureFingerprint.instructionMatches[0].instruction.fieldRef!!
}

private val lithoTextMaxLinesField = findFieldDirect {
    LithoTextMeasureFingerprint.instructionMatches[1].instruction.fieldRef!!
}

val OpenPostImagesFullscreen = patch(
    name = "Open post images in fullscreen",
    description = "Adds options to open the images of posts in fullscreen, to show the full text of the posts " +
        "of community shelves, and to disable opening the community by tapping these posts.",
    use = false,
) {
    dependsOn(
        elementProtoParserHookPatch,
        textComponentPatch,
        VersionCheck,
    )

    PreferenceScreen.FEED.addPreferences(
        SwitchPreference("morphe_open_post_images_fullscreen", summary = true),
        ListPreference("morphe_feed_post_text"),
        SwitchPreference("morphe_disable_post_card_community_navigation", summary = true),
    )

    hookElement(OpenPostImagesFullscreenPatch::onElementLoaded)
    hookElement(CommunityShelfPostsPatch::onElementLoaded)
    hookSpannableStringOverride(CommunityShelfPostsPatch::onLithoTextLoaded)

    runCatching {
        val textField = ::lithoTextCharSeqField.field.apply { isAccessible = true }
        val maxLinesField = ::lithoTextMaxLinesField.field.apply { isAccessible = true }
        val maxLinesHook = { obj: Any ->
            val text = textField.get(obj) as? CharSequence
            val currentMax = maxLinesField.getInt(obj)
            val updated = CommunityShelfPostsPatch.getTextMaxLines(text, currentMax)
            if (updated != currentMax) {
                maxLinesField.setInt(obj, updated)
            }
        }
        LithoTextMeasureFingerprint.hookMethod {
            before { param -> param.thisObject?.let(maxLinesHook) }
        }
        LithoTextBoundsFingerprint.hookMethod {
            before { param -> param.thisObject?.let(maxLinesHook) }
        }
    }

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

    hookRenderNextTouch(CommunityShelfPostsPatch::onHostTouch)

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
