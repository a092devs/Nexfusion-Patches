package io.github.a092devs.nexfusion.morphe.youtube.layout.dearrow

import app.morphe.extension.youtube.patches.dearrow.DeArrowPatch
import app.morphe.extension.youtube.patches.dearrow.DeArrowTitleIcon
import app.morphe.extension.youtube.patches.dearrow.DeArrowVoteButton
import app.morphe.extension.youtube.settings.preference.DeArrowAboutPreference
import app.morphe.extension.youtube.settings.preference.DeArrowAccountPreferenceCategory
import app.morphe.extension.youtube.settings.preference.DeArrowGuidelinesPreference
import app.morphe.extension.youtube.settings.preference.DeArrowPrivateUserIdPreference
import app.morphe.extension.youtube.settings.preference.DeArrowTimeStepPreference
import app.morphe.extension.youtube.settings.preference.DeArrowVoteButtonSwitchPreference
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findClassDirect
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.screenInfoPreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols.addPlayerTopButton
import io.github.a092devs.nexfusion.morphe.youtube.misc.imageurlhook.addImageUrlErrorCallbackHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.imageurlhook.addImageUrlHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.imageurlhook.addImageUrlSuccessCallbackHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.imageurlhook.cronetImageUrlHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.rendernext.hookRenderNextTouch
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.NavigationBarHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.patch

val deArrowPatch = patch(
    name = "DeArrow",
    description = "Adds options to replace video thumbnails and titles using the DeArrow API, " +
            "or replace video thumbnails with image captures from the video.",
) {
    dependsOn(
        cronetImageUrlHookPatch,
        NavigationBarHook,
        VideoInformationPatch,
        VersionCheck,
    )
    io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded(DeArrowPatch::class.java)
    addPlayerTopButton(DeArrowVoteButton::initializeTopButton)
    val entries = "morphe_dearrow_thumbnail_options_entries"
    val values = "morphe_dearrow_thumbnail_options_entry_values"
    PreferenceScreen.DEARROW.addPreferences(
        PreferenceCategory(
            key = "morphe_dearrow_titles_category",
            titleKey = "morphe_dearrow_titles_title",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_dearrow_titles_home"),
                SwitchPreference("morphe_dearrow_titles_subscription"),
                SwitchPreference("morphe_dearrow_titles_library"),
                SwitchPreference("morphe_dearrow_titles_player"),
                SwitchPreference("morphe_dearrow_titles_search"),
                ListPreference("morphe_dearrow_icon"),
                SwitchPreference("morphe_dearrow_clean_up_titles", summary = true),
                SwitchPreference(
                    key = "morphe_dearrow_vote_button",
                    summary = true,
                    tag = DeArrowVoteButtonSwitchPreference::class.java
                ),
                SwitchPreference("morphe_dearrow_casual_mode", summary = true),
                TextPreference("morphe_dearrow_casual_mode_min_votes", inputType = InputType.NUMBER)
            )
        ),
        PreferenceCategory(
            key = "morphe_dearrow_thumbnails_category",
            titleKey = "morphe_dearrow_thumbnails_title",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                ListPreference(
                    key = "morphe_dearrow_thumbnail_home",
                    titleKey = "morphe_dearrow_titles_home_title",
                    entriesKey = entries,
                    entryValuesKey = values
                ),
                ListPreference(
                    key = "morphe_dearrow_thumbnail_subscription",
                    titleKey = "morphe_dearrow_titles_subscription_title",
                    entriesKey = entries,
                    entryValuesKey = values
                ),
                ListPreference(
                    key = "morphe_dearrow_thumbnail_library",
                    titleKey = "morphe_dearrow_titles_library_title",
                    entriesKey = entries,
                    entryValuesKey = values
                ),
                ListPreference(
                    key = "morphe_dearrow_thumbnail_player",
                    titleKey = "morphe_dearrow_titles_player_title",
                    entriesKey = entries,
                    entryValuesKey = values
                ),
                ListPreference(
                    key = "morphe_dearrow_thumbnail_search",
                    titleKey = "morphe_dearrow_titles_search_title",
                    entriesKey = entries,
                    entryValuesKey = values
                ),
                NonInteractivePreference("morphe_dearrow_thumbnail_stills_about"),
                ListPreference("morphe_dearrow_thumbnail_stills_time"),
            )
        ),
        PreferenceCategory(
            key = "morphe_dearrow_general_category",
            titleKey = "morphe_general_title",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                TextPreference("morphe_dearrow_api_url"),
                SwitchPreference("morphe_dearrow_anonymize", summary = true),
                SwitchPreference("morphe_dearrow_connection_toast", titleKey = "morphe_toast_on_connection_error_title", summary = true),
            )
        ),
        PreferenceCategory(
            key = "morphe_dearrow_submitting_category",
            titleKey = "morphe_dearrow_submitting_title",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                NonInteractivePreference(
                    key = "morphe_dearrow_guidelines",
                    tag = DeArrowGuidelinesPreference::class.java,
                    selectable = true
                ),
                TextPreference(
                    key = "morphe_dearrow_vote_time_step",
                    titleKey = "morphe_time_adjustment_step_title",
                    tag = DeArrowTimeStepPreference::class.java,
                    inputType = InputType.NUMBER
                ),
                TextPreference(
                    key = "morphe_sb_private_user_id_Do_Not_Share",
                    titleKey = "morphe_private_user_id_title",
                    summaryKey = "morphe_dearrow_private_user_id_summary",
                    tag = DeArrowPrivateUserIdPreference::class.java
                )
            ),
            tag = DeArrowAccountPreferenceCategory::class.java,
        ),
        screenInfoPreferenceCategory(
            key = "morphe_dearrow_about_category",
            preferences = setOf(
                NonInteractivePreference(
                    key = "morphe_dearrow_about",
                    titleKey = null,
                    // Custom about preference with link to the DeArrow website.
                    tag = DeArrowAboutPreference::class.java,
                    selectable = true,
                )
            )
        )
    )

    addImageUrlHook(DeArrowPatch::overrideImageURL)
    addImageUrlSuccessCallbackHook(DeArrowPatch::handleCronetSuccess)
    addImageUrlErrorCallbackHook(DeArrowPatch::handleCronetFailure)

    // Thumbnails are loaded with Glide, which caches them by the URL before it's replaced.
    // The original thumbnail of a video whose DeArrow icon was tapped is loaded with another image model,
    // so the replaced thumbnail cached for the URL is not shown.
    runCatching {
        GlideRequestBuilderLoadGenericFingerprint.hookMethod {
            before { param ->
                val arg = param.args?.getOrNull(0) ?: return@before
                param.args[0] = DeArrowPatch.getImageModel(arg)
            }
        }
    }

    runCatching {
        val imageModelField = ::glideImageModelField.field.apply { isAccessible = true }
        val viewTargetClass = ::glideViewTargetClass.clazz
        val viewTargetViewField = ::glideViewTargetViewField.field.apply { isAccessible = true }
        GlideRequestBuilderIntoFingerprint.hookMethod {
            before { param ->
                val target = param.args?.getOrNull(0) ?: return@before
                val view = if (viewTargetClass.isInstance(target)) {
                    viewTargetViewField.get(target) as? android.view.View
                } else {
                    null
                }
                val imageModel = imageModelField.get(param.thisObject)
                DeArrowPatch.onImageLoadStarted(view, target, imageModel)
            }
        }
    }

    hookRenderNextTouch(DeArrowTitleIcon::onRenderNextTouch)

    runCatching {
        val layoutField = ::lithoTextLayoutField.field.apply { isAccessible = true }
        LithoTextDrawableShouldHandleTouchEventFingerprint.hookMethod {
            before { param ->
                val drawable = param.thisObject as? android.graphics.drawable.Drawable ?: return@before
                val event = param.args.getOrNull(0) as? android.view.MotionEvent ?: return@before
                val layout = layoutField.get(drawable) as? android.text.Layout ?: return@before
                param.args[0] = DeArrowTitleIcon.iconTouchEvent(drawable, event, layout)
            }
        }
        LithoTextDrawableOnTouchEventFingerprint.hookMethod {
            before { param ->
                val drawable = param.thisObject as? android.graphics.drawable.Drawable ?: return@before
                val event = param.args.getOrNull(0) as? android.view.MotionEvent ?: return@before
                val layout = layoutField.get(drawable) as? android.text.Layout ?: return@before
                param.args[0] = DeArrowTitleIcon.iconTouchEvent(drawable, event, layout)
            }
        }
    }
}

private object LithoTextDrawableGetTextItemsFingerprint : Fingerprint(
    name = "getTextItems",
    returnType = "Ljava/util/List;",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Ljava/lang/CharSequence;"),
        methodCall(
            smali = "Ljava/util/Collections;->singletonList(Ljava/lang/Object;)Ljava/util/List;",
            location = MatchAfterWithin(3),
        ),
    ),
)

private object LithoTextDrawableDrawFingerprint : Fingerprint(
    classFingerprint = LithoTextDrawableGetTextItemsFingerprint,
    name = "draw",
    returnType = "V",
    parameters = listOf("Landroid/graphics/Canvas;"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = "Landroid/text/Layout;"),
    ),
)

private val lithoTextLayoutField = findFieldDirect {
    LithoTextDrawableDrawFingerprint.instructionMatches.first().instruction.fieldRef!!
}

private object LithoTextDrawableShouldHandleTouchEventFingerprint : Fingerprint(
    classFingerprint = LithoTextDrawableGetTextItemsFingerprint,
    returnType = "Z",
    parameters = listOf("Landroid/view/MotionEvent;"),
    filters = listOf(
        methodCall(definingClass = "this", parameters = listOf("Landroid/view/MotionEvent;"), returnType = "Z"),
        methodCall(
            definingClass = "this",
            parameters = listOf("Landroid/view/MotionEvent;"),
            returnType = "Z",
            location = MatchAfterWithin(5),
        ),
    ),
)

private object LithoTextDrawableOnTouchEventFingerprint : Fingerprint(
    classFingerprint = LithoTextDrawableGetTextItemsFingerprint,
    returnType = "Z",
    parameters = listOf("Landroid/view/MotionEvent;", "Landroid/view/View;"),
    filters = listOf(
        methodCall(smali = "Landroid/text/style/ClickableSpan;->onClick(Landroid/view/View;)V"),
    ),
)

private val glideImageModelField = findFieldDirect {
    GlideRequestBuilderLoadGenericFingerprint.instructionMatches.first().instruction.fieldRef!!
}

private val glideViewTargetClass = findClassDirect {
    GlideViewTargetGetRequestFingerprint().declaredClass!!
}

private val glideViewTargetViewField = findFieldDirect {
    GlideViewTargetGetRequestFingerprint.instructionMatches.first().instruction.fieldRef!!
}

private object GlideViewTargetGetRequestFingerprint : Fingerprint(
    returnType = "L",
    parameters = listOf(),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            definingClass = "this",
            type = "Landroid/view/View;",
        ),
        string("You must not call setTag() on a view Glide is targeting"),
    ),
)

/**
 * Glide RequestBuilder.into(Target, RequestListener, BaseRequestOptions, Executor).
 */
private object GlideRequestBuilderIntoFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        string("You must call #load() before calling #into()"),
    ),
)

/**
 * Glide RequestBuilder.loadGeneric(Object), which all load(...) methods use to set the image model.
 */
internal object GlideRequestBuilderLoadGenericFingerprint : Fingerprint(
    classFingerprint = GlideRequestBuilderIntoFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "L",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this",
            type = "Ljava/lang/Object;",
        ),
        fieldAccess(
            opcode = Opcode.IPUT_BOOLEAN,
            definingClass = "this",
            location = MatchAfterWithin(3),
        ),
    ),
)