package io.github.a092devs.nexfusion.morphe.youtube.interaction.seekbar

import android.graphics.Bitmap
import android.graphics.BitmapRegionDecoder
import android.graphics.Point
import android.graphics.Rect
import android.support.v7.widget.RecyclerView
import android.view.MotionEvent
import android.view.View
import android.widget.ImageView
import app.morphe.extension.youtube.patches.SeekbarThumbnailPreviewPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_12_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_21_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_49_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.shared.SeekbarFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.shared.seekbarOnDrawFingerprint
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private object SeekbarHandlerOnTouchFingerprint : Fingerprint(
    classFingerprint = SeekbarFingerprint,
    name = "onTouchEvent",
)

private object SeekbarUpdatePointFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf(),
    returnType = "V",
    filters = listOf(
        fieldAccess(definingClass = "this", type = "Landroid/graphics/Point;"),
        methodCall(
            opcode = Opcode.INVOKE_INTERFACE,
            parameters = listOf("Landroid/graphics/Point;"),
            returnType = "V",
            location = MatchAfterWithin(5),
        ),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            definingClass = "this",
            type = "Landroid/graphics/Rect;",
            location = MatchAfterWithin(10),
        ),
        fieldAccess(
            opcode = Opcode.IGET,
            smali = "Landroid/graphics/Rect;->left:I",
            location = MatchAfterWithin(5),
        ),
    ),
)

private object SlideSeekbarHandlerConstructorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    filters = listOf(
        resourceLiteral(ResourceType.DIMEN, "seek_easy_horizontal_touch_offset_to_start_scrubbing"),
    ),
)

private object SlideSeekbarHandlerOnTouchFingerprint : Fingerprint(
    classFingerprint = SlideSeekbarHandlerConstructorFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf("Landroid/view/View;", "Landroid/view/MotionEvent;"),
)

private object SlideSeekbarGetViewControllerFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/view/View;", "F"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", location = MatchAfterWithin(10)),
        fieldAccess(opcode = Opcode.IGET_OBJECT, location = MatchAfterWithin(10)),
        literal(124587, location = MatchAfterWithin(20)),
        fieldAccess(opcode = Opcode.IGET_OBJECT, location = MatchAfterWithin(10)),
        literal(67108864),
    ),
)

private object StoryboardFrameRegionFingerprint : Fingerprint(
    returnType = "Landroid/graphics/Bitmap;",
    parameters = listOf("L", "I", "Landroid/graphics/Bitmap;"),
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = listOf("I"), returnType = "Landroid/graphics/Rect;"),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
        methodCall(
            smali = $$"Landroid/graphics/BitmapRegionDecoder;->decodeRegion(Landroid/graphics/Rect;Landroid/graphics/BitmapFactory$Options;)Landroid/graphics/Bitmap;",
        ),
        string("Storyboard regionDecoder.decodeRegion exception - "),
    ),
)

private object SeekbarFineScrubbingBitmapFingerprint : Fingerprint(
    classFingerprint = StoryboardFrameRegionFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL, AccessFlags.DECLARED_SYNCHRONIZED),
    returnType = "V",
    parameters = listOf("Landroid/graphics/Bitmap;"),
)

private object SeekbarBigBoardsUpdateParentFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
    filters = listOf(string("player_overlay_big_boards")),
)

private object SeekbarBigBoardsUpdateFingerprint : Fingerprint(
    classFingerprint = SeekbarBigBoardsUpdateParentFingerprint,
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        literal(1),
        opcode(Opcode.SGET_OBJECT),
        opcode(Opcode.IF_EQ, location = MatchAfterWithin(3)),
        opcode(Opcode.SGET_OBJECT, location = MatchAfterImmediately()),
        opcode(Opcode.IF_EQ, location = MatchAfterImmediately()),
        opcode(Opcode.SGET_OBJECT, location = MatchAfterImmediately()),
    ),
)

private object SeekbarBigBoardsScaleTypeFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Z"),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.SGET_OBJECT,
            smali = $$"Landroid/widget/ImageView$ScaleType;->CENTER_CROP:Landroid/widget/ImageView$ScaleType;",
        ),
        fieldAccess(
            opcode = Opcode.SGET_OBJECT,
            smali = $$"Landroid/widget/ImageView$ScaleType;->FIT_CENTER:Landroid/widget/ImageView$ScaleType;",
        ),
    ),
)

private object SeekbarBigBoardsUpdateLegacyFingerprint : Fingerprint(
    classFingerprint = SeekbarBigBoardsScaleTypeFingerprint,
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        literal(1),
        opcode(Opcode.IF_NEZ, location = MatchAfterImmediately()),
        opcode(Opcode.RETURN, location = MatchAfterImmediately()),
    ),
)

private object SeekbarBigBoardsScrubFingerprint : Fingerprint(
    classFingerprint = SeekbarBigBoardsScaleTypeFingerprint,
    returnType = "V",
    parameters = listOf("I", "L", "J"),
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_DIRECT,
            definingClass = "this",
            parameters = listOf("L", "J"),
            returnType = "V",
        ),
    ),
)

private object SeekbarBigBoardsScrubLegacyFingerprint : Fingerprint(
    classFingerprint = SeekbarBigBoardsScaleTypeFingerprint,
    returnType = "V",
    parameters = listOf("I", "J"),
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_DIRECT,
            definingClass = "this",
            parameters = listOf("J"),
            returnType = "V",
        ),
    ),
)

private object PreciseSeekingRecyclerViewParentFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL, AccessFlags.BRIDGE, AccessFlags.SYNTHETIC),
    filters = listOf(resourceLiteral(ResourceType.LAYOUT, "film_strip_thumbnail_item")),
)

private object PreciseSeekingRecyclerViewFingerprint : Fingerprint(
    classFingerprint = PreciseSeekingRecyclerViewParentFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/support/v7/widget/RecyclerView;"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IPUT_OBJECT, type = "Landroid/support/v7/widget/RecyclerView;"),
        opcode(Opcode.RETURN_VOID, location = MatchAfterImmediately()),
    ),
)

private val seekbarUpdatePointMethod = findMethodDirect {
    SeekbarUpdatePointFingerprint.instructionMatches[1].instruction.methodRef!!
}

private val slideControllerField = findFieldDirect {
    SlideSeekbarGetViewControllerFingerprint.instructionMatches[0].instruction.fieldRef!!
}

private val slideScrubStateField = findFieldDirect {
    SlideSeekbarGetViewControllerFingerprint.instructionMatches[1].instruction.fieldRef!!
}

private val slideTimeBarField = findFieldDirect {
    SlideSeekbarGetViewControllerFingerprint.instructionMatches[3].instruction.fieldRef!!
}

val seekbarThumbnailPreviewPatch = patch(
    name = "Seekbar thumbnail preview",
    description = "Adds an option to restore the seekbar thumbnail preview.",
    use = false,
) {
    dependsOn(VersionCheck)

    PreferenceScreen.SEEKBAR.addPreferences(
        SwitchPreference("morphe_seekbar_thumbnail_preview", summary = true),
    )

    runCatching {
        val updatePoint = ::seekbarUpdatePointMethod.method.apply { isAccessible = true }
        SeekbarHandlerOnTouchFingerprint.hookMethod {
            before { param ->
                val view = param.thisObject as? View ?: return@before
                val event = param.args.getOrNull(0) as? MotionEvent ?: return@before
                val point = Point()
                updatePoint.invoke(view, point)
                SeekbarThumbnailPreviewPatch.updateHandlerThumbnailPreview(view, event, point)
            }
        }
    }.onFailure { PatcherLog.info(it) { "SeekbarThumbnailPreview: handler touch hook skipped" } }

    runCatching {
        val updatePoint = ::seekbarUpdatePointMethod.method.apply { isAccessible = true }
        val ctrlField = ::slideControllerField.field.apply { isAccessible = true }
        val scrubField = ::slideScrubStateField.field.apply { isAccessible = true }
        val barField = ::slideTimeBarField.field.apply { isAccessible = true }

        SlideSeekbarHandlerOnTouchFingerprint.hookMethod {
            before { param ->
                val view = param.args.getOrNull(0) as? View ?: return@before
                val event = param.args.getOrNull(1) as? MotionEvent ?: return@before
                val ctrl = ctrlField.get(param.thisObject) ?: return@before
                val scrub = scrubField.get(ctrl) ?: return@before
                val bar = barField.get(scrub) ?: return@before
                val point = Point()
                updatePoint.invoke(bar, point)
                SeekbarThumbnailPreviewPatch.updateSlideThumbnailPreview(view, event, point)
            }
        }
    }.onFailure { PatcherLog.info(it) { "SeekbarThumbnailPreview: slide touch hook skipped" } }

    runCatching {
        SeekbarFineScrubbingBitmapFingerprint.hookMethod {
            before { param ->
                val bmp = param.args.getOrNull(0) as? Bitmap ?: return@before
                SeekbarThumbnailPreviewPatch.setFineScrubbingPreviewBitmap(bmp)
            }
        }
    }.onFailure { PatcherLog.info(it) { "SeekbarThumbnailPreview: fine scrubbing hook skipped" } }

    runCatching {
        val decodeRegion = BitmapRegionDecoder::class.java.getMethod(
            "decodeRegion",
            Rect::class.java,
            android.graphics.BitmapFactory.Options::class.java,
        )
        StoryboardFrameRegionFingerprint.hookMethod(
            scopedHook(decodeRegion) {
                before { param ->
                    val decoder = param.thisObject as? BitmapRegionDecoder ?: return@before
                    val rect = param.args.getOrNull(0) as? Rect ?: return@before
                    SeekbarThumbnailPreviewPatch.fixStoryboardFrameRect(rect, decoder)
                }
            },
        )
    }.onFailure { PatcherLog.info(it) { "SeekbarThumbnailPreview: storyboard frame hook skipped" } }

    runCatching {
        ::seekbarOnDrawFingerprint.hookMethod {
            before { param ->
                val view = param.thisObject as? View ?: return@before
                SeekbarThumbnailPreviewPatch.setSeekbarRectangle(view)
            }
        }
    }.onFailure { PatcherLog.info(it) { "SeekbarThumbnailPreview: onDraw hook skipped" } }

    runCatching {
        val bigBoardsUpdateFp = if (is_21_12_or_greater) {
            SeekbarBigBoardsUpdateFingerprint
        } else {
            SeekbarBigBoardsUpdateLegacyFingerprint
        }
        bigBoardsUpdateFp.hookMethod {
            before { param ->
                if (SeekbarThumbnailPreviewPatch.disableBigBoardUpdate()) {
                    param.result = false
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "SeekbarThumbnailPreview: bigBoardUpdate hook skipped" } }

    runCatching {
        val scrubFp = if (is_21_49_or_greater) {
            SeekbarBigBoardsScrubFingerprint
        } else {
            SeekbarBigBoardsScrubLegacyFingerprint
        }
        val scrubMethod = scrubFp.method
        val previewField = scrubMethod.declaringClass.declaredFields
            .single { it.type == ImageView::class.java }
            .apply { isAccessible = true }
        scrubFp.hookMethod {
            before { param ->
                val iv = previewField.get(param.thisObject) as? ImageView ?: return@before
                SeekbarThumbnailPreviewPatch.setBigBoardScale(iv)
            }
        }
    }.onFailure { PatcherLog.info(it) { "SeekbarThumbnailPreview: setBigBoardScale hook skipped" } }

    runCatching {
        PreciseSeekingRecyclerViewFingerprint.hookMethod {
            before { param ->
                val rv = param.args.getOrNull(0) as? RecyclerView ?: return@before
                SeekbarThumbnailPreviewPatch.setPreciseSeekingVisible(rv)
            }
        }
    }.onFailure { PatcherLog.info(it) { "SeekbarThumbnailPreview: preciseSeeking hook skipped" } }

    if (is_21_21_or_greater) {
        insertLiteralOverride(45787901L, SeekbarThumbnailPreviewPatch::disableShortsSeekbarThumbnails)
    }

    insertLiteralOverride(45421233L, false)
}
