package io.github.a092devs.nexfusion.morphe.youtube.interaction.playlist

import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import app.morphe.extension.youtube.patches.PlaylistPatch as ExtensionPlaylistPatch
import com.google.protobuf.MessageLite
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findClassDirect
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.asBundleMessageLite
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.parseWithHostRegistry
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_05_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_26_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object PlaylistPanelScrollFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("I", "Z"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this"),
        methodCall(parameters = listOf("I"), returnType = "I", location = MatchAfterImmediately()),
        methodCall(smali = "Ljava/lang/Math;->max(II)I"),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            definingClass = "this",
            type = "Landroid/support/v7/widget/RecyclerView;"
        ),
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "Landroid/support/v7/widget/RecyclerView;"),
        methodCall(
            definingClass = "Landroid/support/v7/widget/LinearLayoutManager;",
            parameters = listOf("I", "I"),
            returnType = "V"
        )
    )
)

private object LinearLayoutManagerFindViewFingerprint : Fingerprint(
    definingClass = "Landroid/support/v7/widget/LinearLayoutManager;",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Landroid/view/View;",
    parameters = listOf("I")
)

private val scrollAdapterField = findFieldDirect {
    PlaylistPanelScrollFingerprint.instructionMatches[0].instruction.fieldRef!!
}

private val scrollGetPositionMethod = findMethodDirect {
    PlaylistPanelScrollFingerprint.instructionMatches[1].instruction.methodRef!!
}

private val scrollListField = findFieldDirect {
    PlaylistPanelScrollFingerprint.instructionMatches[3].instruction.fieldRef!!
}

private val scrollLayoutManagerField = findFieldDirect {
    PlaylistPanelScrollFingerprint.instructionMatches[4].instruction.fieldRef!!
}

private val scrollLayoutManagerClass = findClassDirect {
    val clsName = PlaylistPanelScrollFingerprint.instructionMatches.last().instruction.methodRef!!.className
    findClass { matcher { className(clsName) } }.single()
}

private val dragHandleTouchListenerCtor = findMethodDirect {
    findMethod {
        matcher {
            declaredClass {
                interfaces { add { className("android.view.View\$OnTouchListener") } }
            }
            name("<init>")
            paramTypes("android.view.View", null, null, "android.os.Handler", "int")
        }
    }.first { m ->
        m.invokes.any { it.declaredClassName == "android.view.ViewConfiguration" && it.name == "getScaledTouchSlop" }
    }
}

private object ComponentHostOnLayoutFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/litho/ComponentHost;",
    name = "onLayout",
    returnType = "V",
    parameters = listOf("Z", "I", "I", "I", "I"),
)

private object ComponentHostInterceptTouchFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/litho/ComponentHost;",
    name = "onInterceptTouchEvent",
    returnType = "Z",
    parameters = listOf("Landroid/view/MotionEvent;"),
)

private object QueueSaveEditErrorFingerprint : Fingerprint(
    filters = listOf(string("Error editing the playlist")),
)

private val playlistEditIdField = findFieldDirect {
    val cbDesc = QueueSaveEditErrorFingerprint.run().declaredClass!!.descriptor
    Fingerprint(
        definingClass = cbDesc,
        name = "<init>",
        filters = listOf(
            fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = "Ljava/lang/String;"),
            fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = "Ljava/util/List;", location = MatchAfterImmediately()),
        ),
    ).also { it.run() }.instructionMatches[0].instruction.fieldRef!!
}

private val playlistEditActionsField = findFieldDirect {
    val cbDesc = QueueSaveEditErrorFingerprint.run().declaredClass!!.descriptor
    Fingerprint(
        definingClass = cbDesc,
        name = "<init>",
        filters = listOf(
            fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = "Ljava/lang/String;"),
            fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = "Ljava/util/List;", location = MatchAfterImmediately()),
        ),
    ).also { it.run() }.instructionMatches[1].instruction.fieldRef!!
}

private val playlistEditSuccessMethod = findMethodDirect {
    val cbDesc = QueueSaveEditErrorFingerprint.run().declaredClass!!.descriptor
    Fingerprint(
        definingClass = cbDesc,
        parameters = listOf("L"),
        returnType = "V",
        filters = listOf(methodCall("Ljava/util/List;->iterator()Ljava/util/Iterator;")),
    ).run()
}

val PlaylistPatch = patch(
    name = "Playlist improvements",
    description = "Adds options to keep the position of the playlist panel and restore the old button that opens the playlist below the player.",
    use = false,
) {
    dependsOn(
        VersionCheck,
    )

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_keep_playlist_panel_position", summary = true),
    )

    runCatching {
        val adapterField = ::scrollAdapterField.field.apply { isAccessible = true }
        val getPositionMethod = ::scrollGetPositionMethod.method.apply { isAccessible = true }
        val listField = ::scrollListField.field.apply { isAccessible = true }
        val layoutManagerField = ::scrollLayoutManagerField.field.apply { isAccessible = true }
        val layoutManagerClass = ::scrollLayoutManagerClass.clazz
        val findViewMethod = LinearLayoutManagerFindViewFingerprint.method.apply { isAccessible = true }

        PlaylistPanelScrollFingerprint.hookMethod {
            before { param ->
                val list = listField.get(param.thisObject) ?: return@before
                val lm = layoutManagerField.get(list) ?: return@before
                if (!layoutManagerClass.isInstance(lm)) return@before
                val adapter = adapterField.get(param.thisObject) ?: return@before
                val pos = getPositionMethod.invoke(adapter, param.args[0]) as Int
                val view = findViewMethod.invoke(lm, pos) as? View
                if (ExtensionPlaylistPatch.keepPlaylistPanelPosition(view)) {
                    param.result = null
                }
            }
        }
    }.onFailure { PatcherLog.error(it) { "PlaylistPanelScroll hook failed" } }

    if (is_21_26_or_greater) {
        PreferenceScreen.PLAYER.addPreferences(
            SwitchPreference("morphe_restore_old_playlist_button", summary = true),
        )
        runCatching {
            insertLiteralOverride(45798642L, ExtensionPlaylistPatch::usePlaylistRoundButton)
        }.onFailure { PatcherLog.error(it) { "PlaylistRoundButtonFeatureFlag hook failed" } }
    }

    runCatching {
        ::dragHandleTouchListenerCtor.hookMethod {
            before { param ->
                (param.args.getOrNull(0) as? View)?.let { ExtensionPlaylistPatch.onDragHandleCreated(it) }
            }
        }
    }.onFailure { PatcherLog.info(it) { "Playlist: onDragHandleCreated hook skipped" } }

    if (is_21_05_or_greater) {
        runCatching {
            ComponentHostOnLayoutFingerprint.hookMethod {
                after { param ->
                    (param.thisObject as? ViewGroup)?.let { ExtensionPlaylistPatch.onComponentHostLayout(it) }
                }
            }
            ComponentHostInterceptTouchFingerprint.hookMethod {
                before { param ->
                    val vg = param.thisObject as? ViewGroup ?: return@before
                    val ev = param.args.getOrNull(0) as? MotionEvent ?: return@before
                    if (ExtensionPlaylistPatch.onComponentHostInterceptTouch(vg, ev)) {
                        param.result = true
                    }
                }
            }
        }.onFailure { PatcherLog.info(it) { "Playlist: ComponentHost drag hooks skipped" } }
    }

    runCatching {
        val idField = ::playlistEditIdField.field.apply { isAccessible = true }
        val actionsField = ::playlistEditActionsField.field.apply { isAccessible = true }
        ::playlistEditSuccessMethod.hookMethod {
            before { param ->
                val rawResp = param.args.getOrNull(0) ?: return@before
                val msg = asBundleMessageLite(rawResp) ?: return@before
                val cbObj = param.thisObject
                val playlistId = idField.get(cbObj) as? String
                @Suppress("UNCHECKED_CAST")
                val actions = actionsField.get(cbObj) as? List<MessageLite>
                val cb = ExtensionPlaylistPatch.PlaylistEditCallback { bytes ->
                    parseWithHostRegistry(classLoader, rawResp.javaClass, bytes) as? MessageLite
                }
                val updated = ExtensionPlaylistPatch.onPlaylistEditResponse(cb, playlistId, actions, msg)
                if (updated != null && updated !== msg) {
                    val parsed = parseWithHostRegistry(classLoader, rawResp.javaClass, updated.toByteArray())
                    if (parsed != null) {
                        param.args[0] = parsed
                    }
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "Playlist: onPlaylistEditResponse hook skipped" } }
}
