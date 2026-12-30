package io.github.a092devs.nexfusion.morphe.music.interaction.downloads

import android.content.Context
import android.graphics.drawable.Drawable
import android.widget.ImageView
import android.widget.TextView
import app.morphe.extension.music.patches.downloads.InAppDownloadState
import com.google.common.util.concurrent.ListenableFuture
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.asBundleMessageLite
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.parseWithHostRegistry
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.PatchExecutor
import io.github.a092devs.nexfusion.scopedHook
import java.lang.reflect.Modifier

private object MusicOfflineVideoEndpointFp : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "Ljava/util/Map;"),
    strings = listOf("Object is not an offlineable video: %s"),
)

private object MusicOfflineVideoEndpointCtorFp : Fingerprint(
    classFingerprint = MusicOfflineVideoEndpointFp,
    name = "<init>",
    filters = listOf(opcode(Opcode.RETURN_VOID)),
)

private object MusicSaveTrackFp : Fingerprint(
    returnType = "L",
    parameters = listOf("Ljava/lang/String;"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this"),
        methodCall(parameters = listOf("Ljava/lang/String;"), returnType = "Lcom/google/common/util/concurrent/ListenableFuture;"),
    ),
)

private object MusicDownloadCompletedFp : Fingerprint(
    strings = listOf("OfflineVideoPolicy: offline video completed"),
    filters = listOf(
        methodCall(parameters = listOf("L"), returnType = "Z"),
    ),
)

private object MusicVideoAlreadySavedFp : Fingerprint(
    returnType = "V",
    strings = listOf("Video already saved"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Ljava/lang/String;"),
    ),
)

private object MenuItemIconLabelFp : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        string("toggleMenuItemMutations"),
        methodCall(smali = "Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V"),
    ),
)

private object TextComponentLookupFp : Fingerprint(
    returnType = "V",
    filters = listOf(
        fieldAccess(opcode = Opcode.IPUT_OBJECT, type = "Ljava/lang/CharSequence;"),
        string("TextComponent"),
    ),
)

private object ElementsVectorDrawableFp : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Z",
    parameters = listOf("Landroid/content/Context;", "L"),
    strings = listOf("vector"),
)

private object ElementsImageConverterFp : Fingerprint(
    returnType = "L",
    strings = listOf("ImageType.image missing"),
)

private object ElementsImageTargetFp : Fingerprint(
    returnType = "V",
    parameters = listOf("Landroid/graphics/drawable/Drawable;", "L"),
    filters = listOf(
        methodCall(definingClass = "Landroid/widget/ImageView;", name = "setImageDrawable"),
    ),
)

private val inAppReadTrackField = findFieldDirect {
    MusicSaveTrackFp.instructionMatches[0].instruction.fieldRef!!
}

private val inAppReadTrackMethod = findMethodDirect {
    MusicSaveTrackFp.instructionMatches[1].instruction.methodRef!!
}

private val inAppCompleteMethod = findMethodDirect {
    MusicDownloadCompletedFp.instructionMatches.first().instruction.methodRef!!
}

private val inAppVideoIdField = findFieldDirect {
    MusicVideoAlreadySavedFp.instructionMatches.last().instruction.fieldRef!!
}

private val inAppTextField = findFieldDirect {
    TextComponentLookupFp.instructionMatches[0].instruction.fieldRef!!
}

internal fun PatchExecutor.hookInAppDownloadState() {
    runCatching {
        val resolveMethod = MusicOfflineVideoEndpointFp.method.apply { isAccessible = true }
        val commandType = resolveMethod.parameterTypes.firstOrNull()
        if (commandType != null) {
            MusicOfflineVideoEndpointCtorFp.hookMethod {
                after { param ->
                    val receiver = param.thisObject ?: return@after
                    InAppDownloadState.setEndpointResolver(
                        InAppDownloadState.EndpointResolver { bytes ->
                            val parsed = parseWithHostRegistry(classLoader, commandType, bytes)
                                ?: return@EndpointResolver
                            resolveMethod.invoke(receiver, parsed, HashMap<Any?, Any?>())
                        }
                    )
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM InAppDownloadState: EndpointResolver skipped" } }

    runCatching {
        val readTrackField = ::inAppReadTrackField.field.apply { isAccessible = true }
        val readTrackMethod = ::inAppReadTrackMethod.method.apply { isAccessible = true }
        val completeMethod = runCatching {
            ::inAppCompleteMethod.method.apply { isAccessible = true }
        }.getOrNull()

        MusicSaveTrackFp.hookMethod {
            before { param ->
                val store = readTrackField.get(param.thisObject) ?: return@before
                InAppDownloadState.setTrackStore(object : InAppDownloadState.TrackStore {
                    override fun patch_readTrackState(videoId: String): ListenableFuture<*> =
                        readTrackMethod.invoke(store, videoId) as ListenableFuture<*>

                    override fun patch_isDownloadComplete(trackState: Any?): Boolean =
                        if (completeMethod != null && trackState != null) {
                            (completeMethod.invoke(null, trackState) as? Boolean) ?: false
                        } else {
                            false
                        }
                })
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM InAppDownloadState: TrackStore skipped" } }

    runCatching {
        val videoIdField = ::inAppVideoIdField.field.apply { isAccessible = true }
        MusicVideoAlreadySavedFp.hookMethod {
            before { param ->
                val target = param.thisObject ?: return@before
                val cb = InAppDownloadState.AlreadySavedCallback {
                    videoIdField.get(target) as? String ?: ""
                }
                if (InAppDownloadState.onAlreadySaved(cb)) {
                    param.result = null
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM InAppDownloadState: onAlreadySaved skipped" } }

    runCatching {
        val setText = TextView::class.java.getMethod("setText", CharSequence::class.java)
        MenuItemIconLabelFp.hookMethod(
            scopedHook(setText) {
                after { param ->
                    val tv = param.thisObject as? TextView ?: return@after
                    InAppDownloadState.onNativeMenuLabelBound(tv)
                }
            }
        )
    }.onFailure { PatcherLog.info(it) { "YTM InAppDownloadState: onNativeMenuLabelBound skipped" } }

    runCatching {
        val textField = ::inAppTextField.field.apply { isAccessible = true }
        TextComponentLookupFp.hookMethod {
            before { param ->
                val target = param.thisObject ?: return@before
                val text = textField.get(target) as? CharSequence ?: return@before
                val updated = InAppDownloadState.onLithoMenuLabelBound(text)
                if (updated !== text) {
                    textField.set(target, updated)
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM InAppDownloadState: onLithoMenuLabelBound skipped" } }

    runCatching {
        val resIdMethod = ElementsVectorDrawableFp.method
        val setImageDrawable = ImageView::class.java.getMethod("setImageDrawable", Drawable::class.java)
        ElementsImageTargetFp.hookMethod(
            scopedHook(setImageDrawable) {
                before { param ->
                    val drawable = param.args.getOrNull(0) as? Drawable ?: return@before
                    val target = param.thisObject
                    val wrapped = InAppDownloadState.wrapLithoMenuIcon(drawable, target)
                    if (wrapped !== drawable) {
                        param.args[0] = wrapped
                    }
                }
            }
        )
        ElementsImageConverterFp.hookMethod {
            after { param ->
                val ctx = param.args.getOrNull(0) ?: return@after
                val androidCtx = ctx.javaClass.declaredFields
                    .firstOrNull { Context::class.java.isAssignableFrom(it.type) }
                    ?.apply { isAccessible = true }
                    ?.get(ctx) as? Context ?: return@after
                val source = param.args.getOrNull(1) ?: return@after
                val target = param.result ?: return@after
                val resId = runCatching { resIdMethod.invoke(null, androidCtx, source) as? Int }.getOrNull() ?: 0
                InAppDownloadState.markLithoMenuIcon(target, source, resId)
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM InAppDownloadState: LithoDownloadIcon skipped" } }
}
