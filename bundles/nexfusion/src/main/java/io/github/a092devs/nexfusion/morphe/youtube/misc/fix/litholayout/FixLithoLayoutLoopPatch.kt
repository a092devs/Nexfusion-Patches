package io.github.a092devs.nexfusion.morphe.youtube.misc.fix.litholayout

import android.view.View
import app.morphe.extension.youtube.patches.FixLithoLayoutLoopPatch
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_51_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_15_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_23_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_28_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_33_or_greater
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

    runCatching {
        LayoutStateFutureFingerprint.hookMethod {
            before { FixLithoLayoutLoopPatch.onLayoutWaitStarted() }
            after { FixLithoLayoutLoopPatch.onLayoutWaitFinished() }
        }
    }

    runCatching {
        val unmountItemsField = ::unmountItemsFieldRef.field.apply { isAccessible = true }
        val unmountViewField = ::unmountViewFieldRef.field.apply { isAccessible = true }
        RecyclerBinderUnmountFingerprint.hookMethod {
            before { param ->
                val binder = param.thisObject ?: return@before
                val listProxy = object : FixLithoLayoutLoopPatch.LithoList {
                    override fun patch_isMeasuring(): Boolean = false
                    override fun patch_getView(): android.support.v7.widget.RecyclerView? =
                        unmountViewField.get(binder) as? android.support.v7.widget.RecyclerView
                    override fun patch_releaseItems() {
                        @Suppress("UNCHECKED_CAST")
                        val items = unmountItemsField.get(binder) as? MutableList<Any?> ?: return
                        items.clear()
                    }
                }
                FixLithoLayoutLoopPatch.releaseItems(listProxy)
            }
        }
    }

    if (is_21_15_or_greater) {
        runCatching {
            val sizingMethod = ::collectionSizingMethodRef.method
            CollectionComponentFingerprint.hookMethod(
                scopedHook(sizingMethod) {
                    after { param ->
                        val sizing = param.result as? Int ?: return@after
                        param.result = FixLithoLayoutLoopPatch.getCollectionSizing(null, sizing)
                    }
                }
            )
        }
    }

    if (is_21_33_or_greater) {
        runCatching {
            val setOnTouch = View::class.java.getMethod("setOnTouchListener", View.OnTouchListener::class.java)
            PressLightMountFingerprint.hookMethod(
                scopedHook(setOnTouch) {
                    before { param ->
                        val listener = param.args.getOrNull(0) as? View.OnTouchListener ?: return@before
                        val lightProxy = FixLithoLayoutLoopPatch.PressLight { }
                        param.args[0] = FixLithoLayoutLoopPatch.getPressLightListener(listener, lightProxy)
                    }
                }
            )
        }
    }
}

private object RecyclerBinderUnmountFingerprint : Fingerprint(
    classFingerprint = RecyclerBinderFingerprint,
    returnType = "V",
    parameters = listOf("Landroid/support/v7/widget/RecyclerView;"),
    strings = listOf("SectionsRecyclerView has not been set yet."),
    filters = listOf(
        opcode(Opcode.MONITOR_ENTER),
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Ljava/util/List;", location = MatchAfterImmediately()),
        checkCast("L", location = MatchAfterWithin(10)),
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, definingClass = "this", location = MatchAfterImmediately()),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, returnType = "V", parameters = listOf("Z"), location = MatchAfterImmediately()),
        opcode(Opcode.MONITOR_EXIT, location = MatchAfterWithin(5)),
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Landroid/support/v7/widget/RecyclerView;", location = MatchAfterImmediately()),
    )
)

private val unmountItemsFieldRef = findFieldDirect {
    RecyclerBinderUnmountFingerprint.instructionMatches[1].instruction.fieldRef!!
}

private val unmountViewFieldRef = findFieldDirect {
    RecyclerBinderUnmountFingerprint.instructionMatches.last().instruction.fieldRef!!
}

private object CollectionComponentFingerprint : Fingerprint(
    strings = listOf("Span count should be at least 1 for GridCollectionLayout. Provided 0"),
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_INTERFACE, returnType = "I", parameters = listOf()),
        methodCall(opcode = Opcode.INVOKE_INTERFACE, returnType = "I", parameters = listOf()),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately())
    )
)

private val collectionSizingMethodRef = findMethodDirect {
    CollectionComponentFingerprint.instructionMatches[1].instruction.methodRef!!
}

private object PressLightComponentFingerprint : Fingerprint(
    name = "<init>",
    returnType = "V",
    parameters = listOf(),
    filters = listOf(string("Neon"))
)

private object PressLightMountFingerprint : Fingerprint(
    classFingerprint = PressLightComponentFingerprint,
    returnType = "V",
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_DIRECT, name = "<init>", parameters = listOf("Ljava/lang/Object;", "I")),
        methodCall(smali = "Landroid/view/View;->setOnTouchListener(Landroid/view/View\$OnTouchListener;)V", location = MatchAfterImmediately())
    )
)

private object LayoutStateFutureFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    accessFlags = listOf(
        io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC,
        io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL,
    ),
    parameters = listOf("I"),
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.methodCall(
            opcode = io.github.a092devs.nexfusion.morphe.Opcode.INVOKE_STATIC,
            returnType = "Ljava/lang/Object;",
            parameters = listOf("Ljava/util/concurrent/Future;"),
        ),
        io.github.a092devs.nexfusion.morphe.opcode(
            io.github.a092devs.nexfusion.morphe.Opcode.MOVE_RESULT_OBJECT,
            io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
        io.github.a092devs.nexfusion.morphe.string(
            "FUTURE_TASK_END",
            io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(15),
        ),
    ),
)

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
