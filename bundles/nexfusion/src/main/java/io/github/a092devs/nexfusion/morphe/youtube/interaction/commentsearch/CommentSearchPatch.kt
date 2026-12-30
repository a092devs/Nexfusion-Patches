package io.github.a092devs.nexfusion.morphe.youtube.interaction.commentsearch

import android.view.View
import app.morphe.extension.youtube.patches.components.CommentsSearchFilter
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object EntityMutationPayloadFingerprint : Fingerprint(
    returnType = "[B",
    filters = listOf(string("There can be only one field in EntityMutationPayload")),
)

private object PanelSubheaderFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "V",
    filters = listOf(
        resourceLiteral(ResourceType.ID, "panel_header"),
        resourceLiteral(ResourceType.ID, "close_button"),
        resourceLiteral(ResourceType.ID, "panel_subheader"),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, name = "removeAllViews"),
    ),
)

val CommentSearch = patch(
    name = "Comment search",
    description = "Adds a button to the comments to show only the loaded comments that contain the searched words.",
    use = false,
) {
    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_comment_search", summary = true),
    )

    addLithoFilter(CommentsSearchFilter())
    hookElement(CommentsSearchFilter::onElementLoaded)

    runCatching {
        EntityMutationPayloadFingerprint.hookMethod {
            after { param ->
                val payload = param.result as? ByteArray ?: return@after
                param.result = CommentsSearchFilter.onEntityLoaded(1, payload)
            }
        }
    }.onFailure { PatcherLog.info(it) { "CommentSearch: EntityMutationPayload hook skipped" } }

    runCatching {
        PanelSubheaderFingerprint.hookMethod {
            after { param ->
                val view = param.args.firstOrNull { it is View } as? View ?: return@after
                CommentsSearchFilter.onPanelHeaderSetUp(view)
            }
        }
    }.onFailure { PatcherLog.info(it) { "CommentSearch: PanelSubheader hook skipped" } }
}
