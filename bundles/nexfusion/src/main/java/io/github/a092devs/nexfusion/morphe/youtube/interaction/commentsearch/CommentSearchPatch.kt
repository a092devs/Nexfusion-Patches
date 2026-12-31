package io.github.a092devs.nexfusion.morphe.youtube.interaction.commentsearch

import android.view.View
import app.morphe.extension.youtube.patches.components.CommentsSearchFilter
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.accessFlags
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.interaction.playlistsearch.addActionBarMenuHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.addBrowsePageHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.addSearchResultsHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.browseIdHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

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

private val entityMutationReadTagMethod = findMethodDirect {
    val method = EntityMutationPayloadFingerprint()
    val moveResultIdx = method.instructions.indexOfFirst { it.opcode == Opcode.MOVE_RESULT.opCode }
    if (moveResultIdx > 0) {
        method.instructions[moveResultIdx - 1].methodRef!!
    } else {
        method
    }
}

val CommentSearch = patch(
    name = "Comment search",
    description = "Adds a button to the comments to show only the loaded comments that contain the searched words.",
    use = false,
) {
    dependsOn(browseIdHookPatch)

    PreferenceScreen.GENERAL.addPreferences(
        SwitchPreference("morphe_comment_search", summary = true),
    )

    addLithoFilter(CommentsSearchFilter())
    hookElement(CommentsSearchFilter::onElementLoaded)

    runCatching {
        val entityTypeLocal = ThreadLocal<Int>()
        val readTagMethod = ::entityMutationReadTagMethod.method
        val payloadMethod = EntityMutationPayloadFingerprint.method
        if (readTagMethod != payloadMethod) {
            EntityMutationPayloadFingerprint.hookMethod(
                scopedHook(readTagMethod) {
                    after { param ->
                        val tag = param.result as? Int ?: return@after
                        entityTypeLocal.set(tag ushr 3)
                    }
                },
            )
        }
        EntityMutationPayloadFingerprint.hookMethod {
            after { param ->
                val payload = param.result as? ByteArray ?: return@after
                val entityType = entityTypeLocal.get() ?: 1
                entityTypeLocal.remove()
                param.result = CommentsSearchFilter.onEntityLoaded(entityType, payload)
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

    addBrowsePageHook { page, browseId -> CommentsSearchFilter.setBrowsePage(page, browseId) }
    addSearchResultsHook { CommentsSearchFilter.clearBrowsePage() }
    addActionBarMenuHook { menu -> CommentsSearchFilter.addSearchMenuItem(menu) }
}
