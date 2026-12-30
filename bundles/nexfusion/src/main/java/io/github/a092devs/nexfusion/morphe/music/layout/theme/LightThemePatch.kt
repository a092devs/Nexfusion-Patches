package io.github.a092devs.nexfusion.morphe.music.layout.theme

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import app.morphe.extension.music.patches.theme.LightThemePatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private object GlideOnResourceReadyFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        string("Expected to receive an object of "),
        string("Expected to receive a Resource<R> with an object of "),
        methodCall(
            parameters = listOf(),
            returnType = "Ljava/lang/Object;",
            opcode = Opcode.INVOKE_INTERFACE,
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
        fieldAccess(type = "Ljava/lang/Object;", opcode = Opcode.IGET_OBJECT),
    ),
)

private val GlideModelField = findFieldDirect {
    GlideOnResourceReadyFingerprint.instructionMatches[4].instruction.fieldRef!!
}

private val GlideResourceGetMethod = findMethodDirect {
    GlideOnResourceReadyFingerprint.instructionMatches[2].instruction.methodRef!!
}

private val BitmapDrawableConstructors = findMethodListDirect {
    val ctors1 = findMethod {
        matcher {
            name("<init>")
            paramTypes("android.graphics.Bitmap", "android.widget.ImageView\$ScaleType")
        }
    }.filter { m ->
        m.declaredClass?.superClass?.name == "android.graphics.drawable.Drawable" && m.paramCount == 3
    }
    val ctors2 = findMethod {
        matcher {
            name("<init>")
            paramTypes("android.graphics.Bitmap")
        }
    }.filter { m ->
        m.declaredClass?.superClass?.name == "android.graphics.drawable.Drawable" &&
            m.invokes.any { it.declaredClassName == "android.graphics.BitmapShader" }
    }
    (ctors1 + ctors2).distinctBy { it.descriptor }
}

val LightTheme = patch(
    description = "Keeps the header logo, switches and photos under text readable with inverted colors.",
    use = false,
) {
    runCatching {
        Fingerprint(
            definingClass = "Lcom/google/android/apps/youtube/music/activities/MusicActivity;",
            name = "onCreate",
            returnType = "V",
            parameters = listOf("Landroid/os/Bundle;"),
        ).hookMethod {
            before { param ->
                (param.thisObject as? Activity)?.let { LightThemePatch.onActivityCreated(it) }
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM LightTheme: onActivityCreated skipped" } }

    runCatching {
        val modelField = ::GlideModelField.field.apply { isAccessible = true }
        val getMethod = ::GlideResourceGetMethod.method.apply { isAccessible = true }
        GlideOnResourceReadyFingerprint.hookMethod(
            scopedHook(getMethod) {
                after { param ->
                    if (app.morphe.extension.shared.Utils.getContext() == null) return@after
                    val resource = param.result ?: return@after
                    val model = runCatching { modelField.get(param.thisObject) }.getOrNull()
                    LightThemePatch.onImageLoaded(model, resource)
                }
            }
        )
    }.onFailure { PatcherLog.info(it) { "YTM LightTheme: onImageLoaded skipped" } }

    runCatching {
        ::BitmapDrawableConstructors.dexMethodList.forEach { ctor ->
            ctor.hookMethod {
                after { param ->
                    if (app.morphe.extension.shared.Utils.getContext() == null) return@after
                    val drawable = param.thisObject as? Drawable ?: return@after
                    val bmp = param.args.firstOrNull() as? Bitmap ?: return@after
                    LightThemePatch.onImageDrawable(drawable, bmp)
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM LightTheme: onImageDrawable skipped" } }

    runCatching {
        val countId = app.morphe.extension.shared.ResourceUtils.getIdIdentifier("new_content_count")
        val dotId = app.morphe.extension.shared.ResourceUtils.getIdIdentifier("new_content_dot")
        val findHook = scopedHook(android.view.View::class.java.getDeclaredMethod("findViewById", Int::class.javaPrimitiveType)) {
            after { param ->
                val id = param.args.getOrNull(0) as? Int ?: return@after
                if (id == countId || id == dotId) {
                    val v = param.result as? android.view.View ?: return@after
                    app.morphe.extension.shared.theme.ThemeColorPatch.onNewContentIndicator(v)
                }
            }
        }
        TopBarNewContentCountFingerprint.hookMethod(findHook)
        TopBarNewContentDotFingerprint.hookMethod(findHook)
    }.onFailure { PatcherLog.info(it) { "YTM LightTheme: onNewContentIndicator skipped" } }
}

private object TopBarNewContentCountFingerprint : Fingerprint(
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.resourceLiteral(
            io.github.a092devs.nexfusion.morphe.ResourceType.ID,
            "new_content_count",
        ),
        methodCall(name = "findViewById", location = MatchAfterImmediately()),
        opcode(
            opcode = Opcode.CHECK_CAST,
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(3),
        ),
        methodCall(
            smali = "Landroid/view/ViewStub;->inflate()Landroid/view/View;",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(8),
        ),
    ),
)

private object TopBarNewContentDotFingerprint : Fingerprint(
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.resourceLiteral(
            io.github.a092devs.nexfusion.morphe.ResourceType.ID,
            "new_content_dot",
        ),
        methodCall(name = "findViewById", location = MatchAfterImmediately()),
        opcode(opcode = Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
        io.github.a092devs.nexfusion.morphe.resourceLiteral(
            io.github.a092devs.nexfusion.morphe.ResourceType.ID,
            "new_content_count",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(5),
        ),
    ),
)
