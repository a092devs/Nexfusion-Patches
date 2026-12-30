package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.relatedvideos

import app.morphe.extension.youtube.patches.HideRelatedVideosPatch
import com.google.protobuf.MessageLite
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object WatchNextResultsFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        string("hint=%s,(%s=%s,cheatsheet=%b,key1=%s,w=%d,h=%d)"),
        fieldAccess(opcode = Opcode.IGET_OBJECT),
        fieldAccess(opcode = Opcode.IGET_OBJECT),
    )
)

val HideRelatedVideos = patch(
    name = "Hide related videos",
    description = "Adds options to hide related videos."
) {
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_hide_player_related_videos")
    )

    runCatching {
        WatchNextResultsFingerprint.hookMethod {
            after { param ->
                if (!HideRelatedVideosPatch.hideRelatedVideos()) return@after
                val results = param.args.getOrNull(0) ?: return@after
                results.javaClass.declaredFields.forEach { f ->
                    if (MutableList::class.java.isAssignableFrom(f.type)) {
                        f.isAccessible = true
                        @Suppress("UNCHECKED_CAST")
                        val list = f.get(results) as? MutableList<Any?> ?: return@forEach
                        val iter = list.iterator()
                        while (iter.hasNext()) {
                            val item = iter.next() as? MessageLite ?: continue
                            if (HideRelatedVideosPatch.isRelatedItems(item) ||
                                HideRelatedVideosPatch.isShelfRenderer(item)
                            ) {
                                iter.remove()
                            }
                        }
                    }
                }
                if (HideRelatedVideosPatch.isFiltered()) {
                    results.javaClass.declaredFields
                        .lastOrNull { MutableList::class.java.isAssignableFrom(it.type) }
                        ?.apply { isAccessible = true }
                        ?.set(results, java.util.Collections.emptyList<Any>())
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "HideRelatedVideos: hook skipped" } }
}
