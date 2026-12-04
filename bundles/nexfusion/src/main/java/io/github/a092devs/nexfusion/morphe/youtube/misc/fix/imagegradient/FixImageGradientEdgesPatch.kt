package io.github.a092devs.nexfusion.morphe.youtube.misc.fix.imagegradient

import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import app.morphe.extension.youtube.patches.FixImageGradientEdgesPatch
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.patch
import org.luckypray.dexkit.query.enums.StringMatchType
import java.lang.reflect.Field
import java.lang.reflect.Modifier

private val borderImageProcessorDrawableClass = findMethodDirect {
    findMethod {
        matcher {
            name = "draw"
            returnType = "void"
            paramTypes("android.graphics.Canvas")
            usingStrings(listOf("BorderImageProcessorDrawable"), StringMatchType.Contains)
        }
    }.first()
}

private val borderImageProcessorDrawShapesMethod = findMethodDirect {
    val drawCls = borderImageProcessorDrawableClass(this).declaredClass!!
    drawCls.methods.first { m ->
        !Modifier.isStatic(m.modifiers) &&
            Modifier.isPrivate(m.modifiers) &&
            m.returnType?.name == "void" &&
            m.paramTypes.map { it.name } == listOf("android.graphics.Canvas") &&
            m.usingFields.any { it.field.typeName == "android.graphics.LinearGradient" }
    }
}

val FixImageGradientEdges = patch(
    description = "Fixes the light edges at the rounded corners of the images with a gradient, such as the feed cards.",
) {
    runCatching {
        val drawableCls = ::borderImageProcessorDrawableClass.method.declaringClass

        var gradientHolderField: Field? = null
        var gradientField: Field? = null
        for (f in drawableCls.declaredFields) {
            if (Modifier.isStatic(f.modifiers) || f.type.isPrimitive) continue
            val gradF = runCatching {
                f.type.declaredFields.firstOrNull { !Modifier.isStatic(it.modifiers) && it.type == LinearGradient::class.java }
            }.getOrNull()
            if (gradF != null) {
                f.isAccessible = true
                gradF.isAccessible = true
                gradientHolderField = f
                gradientField = gradF
                break
            }
        }
        val holderF = gradientHolderField ?: return@runCatching
        val gradF = gradientField ?: return@runCatching

        val activeDrawState = ThreadLocal<Pair<Any, LinearGradient>?>()

        ::borderImageProcessorDrawShapesMethod.hookMethod {
            before { param ->
                val holder = holderF.get(param.thisObject) ?: return@before
                val grad = gradF.get(holder) as? LinearGradient ?: return@before
                activeDrawState.set(holder to grad)
            }
            after {
                activeDrawState.get()?.let { (holder, grad) ->
                    runCatching { gradF.set(holder, grad) }
                }
                activeDrawState.remove()
            }
        }

        XposedBridge.hookMethod(
            Paint::class.java.getDeclaredMethod("setShader", Shader::class.java),
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val state = activeDrawState.get() ?: return
                    val shader = param.args.getOrNull(0) as? BitmapShader ?: return
                    val (holder, grad) = state
                    param.args[0] = FixImageGradientEdgesPatch.getImageShader(shader, grad)
                    runCatching { gradF.set(holder, null) }
                }
            },
        )
    }
}
