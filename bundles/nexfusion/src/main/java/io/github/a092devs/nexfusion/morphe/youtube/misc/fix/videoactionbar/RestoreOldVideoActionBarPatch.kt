package io.github.a092devs.nexfusion.morphe.youtube.misc.fix.videoactionbar

import android.text.Layout
import app.morphe.extension.youtube.patches.RestoreOldVideoActionBarPatch
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.noTitleUnsortedPreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableStringOverride
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.textComponentPatch
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_23_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_49_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private val renderNextTextLayoutMaxLinesMethods = findMethodListDirect {
    Fingerprint(
        returnType = "Landroid/text/Layout;",
        parameters = listOf(
            "Ljava/lang/CharSequence;",
            "Landroid/text/TextPaint;",
            "I",
            "Landroid/text/Layout\$Alignment;",
            "Landroid/text/TextDirectionHeuristic;",
            "Z",
            "Z",
            "Landroid/text/TextUtils\$TruncateAt;",
            "I",
            "Z",
            "L",
            "L",
            "Ljava/lang/Integer;",
        ),
        filters = listOf(
            methodCall(definingClass = "Landroid/text/StaticLayout\$Builder;", name = "setMaxLines"),
        ),
    ).matchAll().map { it.method }
}

private object RenderNextTextLineCountFingerprint : Fingerprint(
    returnType = "I",
    parameters = listOf("I", "I", "Landroid/text/Layout;"),
    filters = listOf(
        methodCall(definingClass = "Landroid/text/Layout;", name = "getLineForVertical"),
        methodCall(definingClass = "Ljava/lang/Math;", name = "min"),
    ),
)

val RestoreOldVideoActionBar = patch(
    name = "Restore old video action bar",
    description = "Restores the old video action bar layout and shows the full video title.",
    use = false,
) {
    dependsOn(
        VersionCheck,
        textComponentPatch,
    )

    PreferenceScreen.PLAYER.addPreferences(
        noTitleUnsortedPreferenceCategory(
            ListPreference("morphe_video_action_bar_layout"),
            SwitchPreference("morphe_show_full_video_title", summary = true),
        )
    )

    hookElement(RestoreOldVideoActionBarPatch::setVideoActionBarLayout)
    hookElement(RestoreOldVideoActionBarPatch::setVideoMetadata)

    hookSpannableStringOverride { ctx, text ->
        RestoreOldVideoActionBarPatch.onLithoTextLoaded(ctx, text)
    }

    if (is_21_23_or_greater) {
        runCatching {
            ::renderNextTextLayoutMaxLinesMethods.dexMethodList.forEach { method ->
                method.hookMethod {
                    before { param ->
                        val text = param.args.getOrNull(0) as? CharSequence ?: return@before
                        val maxLines = param.args.getOrNull(8) as? Int ?: return@before
                        param.args[8] = RestoreOldVideoActionBarPatch.getTextMaxLines(text, maxLines)
                    }
                }
            }
        }
        runCatching {
            RenderNextTextLineCountFingerprint.hookMethod {
                before { param ->
                    val layout = param.args.getOrNull(2) as? Layout ?: return@before
                    val maxLines = param.args.getOrNull(0) as? Int ?: return@before
                    param.args[0] = RestoreOldVideoActionBarPatch.getTextMaxLines(layout.text, maxLines)
                }
            }
        }
    }

    if (is_21_49_or_greater) {
        insertLiteralOverride(45901975L, RestoreOldVideoActionBarPatch::useFullscreenPivot)
        insertLiteralOverride(45901976L, RestoreOldVideoActionBarPatch::useFullscreenPivot)
    }
}
