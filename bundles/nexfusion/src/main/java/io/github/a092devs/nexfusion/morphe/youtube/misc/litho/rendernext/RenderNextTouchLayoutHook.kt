package io.github.a092devs.nexfusion.morphe.youtube.misc.litho.rendernext

import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.ViewGroup
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_51_or_greater
import io.github.a092devs.nexfusion.scopedHook

private const val PAINT_UNIT_OWNER_CLASS =
    "com.google.android.libraries.multiplatform.elements.paintunit.PaintUnitOwner"

private val paintUnitOwnerTouchMethods = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass {
                superClass("android.view.ViewGroup")
                interfaces { add { className(PAINT_UNIT_OWNER_CLASS) } }
            }
            name("dispatchTouchEvent")
            returnType("boolean")
            paramTypes("android.view.MotionEvent")
        }
    }
}

private val paintUnitOwnerLayoutMethods = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass {
                superClass("android.view.ViewGroup")
                interfaces { add { className(PAINT_UNIT_OWNER_CLASS) } }
            }
            name("onLayout")
            returnType("void")
            paramTypes("boolean", "int", "int", "int", "int")
        }
    }
}

internal fun io.github.a092devs.nexfusion.PatchExecutor.hookRenderNextTouch(
    handler: (ViewGroup, MotionEvent) -> Boolean,
) {
    if (!is_20_51_or_greater) return
    runCatching {
        ::paintUnitOwnerTouchMethods.dexMethodList.forEach { method ->
            method.hookMethod {
                before { param ->
                    val vg = param.thisObject as? ViewGroup ?: return@before
                    val ev = param.args.getOrNull(0) as? MotionEvent ?: return@before
                    if (handler(vg, ev)) {
                        param.result = true
                    }
                }
            }
        }
    }
}

internal fun io.github.a092devs.nexfusion.PatchExecutor.hookRenderNextLayout(
    handler: (ViewGroup) -> Unit,
) {
    runCatching {
        ::paintUnitOwnerLayoutMethods.dexMethodList.forEach { method ->
            method.hookMethod {
                after { param ->
                    val vg = param.thisObject as? ViewGroup ?: return@after
                    handler(vg)
                }
            }
        }
    }
}

private const val PAINT_UNIT_CLASS =
    "com.google.android.libraries.multiplatform.elements.paintunit.PaintUnit"

private val backgroundPaintUnitDrawMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass {
                interfaces { add { className(PAINT_UNIT_CLASS) } }
                fields { add { type(PAINT_UNIT_OWNER_CLASS) } }
            }
            returnType("void")
            paramTypes("android.graphics.Canvas")
            usingFields {
                add {
                    field { type("android.graphics.Paint") }
                }
            }
        }
    }.first { m ->
        m.invokes.any { it.declaredClassName == "android.graphics.Paint" && it.name == "setColor" }
    }
}

private val imagePaintUnitDrawMethods = findMethodListDirect {
    findMethod {
        matcher {
            declaredClass {
                interfaces { add { className("android.graphics.drawable.Drawable\$Callback") } }
                fields { add { type("android.widget.ImageView\$ScaleType") } }
            }
            returnType("void")
            paramTypes("android.graphics.Canvas")
        }
    }.filter { m ->
        m.invokes.any { it.declaredClassName == "android.graphics.drawable.Drawable" && it.name == "draw" }
    }
}

private val currentBackgroundPaintUnit = ThreadLocal<Any?>()

internal fun io.github.a092devs.nexfusion.PatchExecutor.hookRenderNextBackgroundColor(
    handler: (Any, Int) -> Int,
) {
    runCatching {
        val drawMethod = ::backgroundPaintUnitDrawMethod.method
        drawMethod.hookMethod {
            before { currentBackgroundPaintUnit.set(it.thisObject) }
            after { currentBackgroundPaintUnit.remove() }
        }
        drawMethod.hookMethod(
            scopedHook(Paint::class.java.getDeclaredMethod("setColor", Int::class.javaPrimitiveType)) {
                before { param ->
                    val unit = currentBackgroundPaintUnit.get() ?: return@before
                    val color = param.args.getOrNull(0) as? Int ?: return@before
                    param.args[0] = handler(unit, color)
                }
            }
        )
    }
}

internal fun io.github.a092devs.nexfusion.PatchExecutor.hookRenderNextImageDraw(
    handler: (Any, Canvas) -> Boolean,
) {
    runCatching {
        ::imagePaintUnitDrawMethods.dexMethodList.forEach { method ->
            method.hookMethod {
                before { param ->
                    val unit = param.thisObject ?: return@before
                    val canvas = param.args.getOrNull(0) as? Canvas ?: return@before
                    if (handler(unit, canvas)) {
                        param.result = null
                    }
                }
            }
        }
    }
}
