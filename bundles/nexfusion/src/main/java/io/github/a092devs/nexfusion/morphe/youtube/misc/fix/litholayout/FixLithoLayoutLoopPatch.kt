package io.github.a092devs.nexfusion.morphe.youtube.misc.fix.litholayout

import app.morphe.extension.youtube.patches.FixLithoLayoutLoopPatch
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_51_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_23_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_28_or_greater
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import java.util.concurrent.ConcurrentHashMap

internal val FixLithoLayoutLoop = patch(
    description = "Fixes the high CPU usage of Litho layouts that are calculated again in a loop.",
) {
    dependsOn(VersionCheck)

    insertLiteralOverride(45532131L)
    insertLiteralOverride(45650902L)
    if (is_21_28_or_greater) insertLiteralOverride(45807884L)
    if (is_21_23_or_greater) insertLiteralOverride(45795775L, true)
    if (is_20_51_or_greater) insertLiteralOverride(45708674L, true)
    insertLiteralOverride(45866719L, true)

    runCatching {
        ComponentTreeUpdateStateFingerprint.hookMethod(scopedHook(::stateUpdateLoopMessageMethod.method) {
            before {
                if (it.args[1] == STATE_UPDATE_LOOP_MESSAGE) {
                    FixLithoLayoutLoopPatch.onStateUpdateLoop(it.args[0] as String?)
                }
            }
        })
    }

    runCatching {
        val heightsField = ::recyclerItemHeightsField.field
        RecyclerBinderConstructorFingerprint.hookMethod {
            after {
                if (it.hasThrowable()) return@after
                @Suppress("UNCHECKED_CAST")
                val heights = heightsField.get(it.thisObject) as? HashMap<Any, Int> ?: return@after
                heightsField.set(it.thisObject, RecyclerItemHeights(heights))
            }
        }

        ItemMeasureListenerFingerprint.hookMethod {
            before {
                it.setObjectExtra("previousHeightLookup", heightLookup.get())
                heightLookup.set(HeightLookup())
            }
            after {
                val previous = it.getObjectExtra("previousHeightLookup") as? HeightLookup
                if (previous == null) heightLookup.remove() else heightLookup.set(previous)
            }
        }
    }
}

private val heightLookup = ThreadLocal<HeightLookup>()

private class HeightLookup {
    var map: RecyclerItemHeights? = null
    var key: Any? = null
    var height: Int? = null
}

private class RecyclerItemHeights(heights: Map<Any, Int>) : ConcurrentHashMap<Any, Int>(heights) {
    override fun containsKey(key: Any): Boolean {
        val lookup = heightLookup.get() ?: return super.containsKey(key)
        val height = super.get(key)
        lookup.map = if (height == null) null else this
        lookup.key = key
        lookup.height = height
        return height != null
    }

    override fun get(key: Any): Int? {
        val lookup = heightLookup.get()
        if (lookup?.map === this && lookup.key === key) {
            lookup.map = null
            return lookup.height
        }
        return super.get(key)
    }
}
