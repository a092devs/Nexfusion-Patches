package io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay

import android.view.View
import android.view.ViewStub
import android.widget.ImageView
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.shared.settings.preference.SeekBarPreference
import app.morphe.extension.youtube.patches.HidePlayerOverlayButtonsPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.anyInstruction
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.noTitleUnsortedPreferenceCategory
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_35_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_42_or_greater
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import java.lang.reflect.Method

private object LayoutConstructorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        literal(159962),
        resourceLiteral(ResourceType.ID, "player_control_previous_button_touch_area"),
        resourceLiteral(ResourceType.ID, "player_control_next_button_touch_area"),
        methodCall(parameters = listOf("Landroid/view/View;", "I")),
    ),
)

private object OverlayCastButtonVisibilityFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        checkCast("Landroidx/mediarouter/app/MediaRouteButton;"),
        methodCall(
            smali = "Landroid/view/View;->setVisibility(I)V",
            location = MatchAfterImmediately(),
        ),
        checkCast("Lcom/google/android/libraries/youtube/mdx/mediaroute/entrypoint/MdxEntryPointButton;"),
        methodCall(
            smali = "Landroid/view/View;->setVisibility(I)V",
            location = MatchAfterImmediately(),
        ),
        literal(11208L),
    ),
)

private object OverlayCastButtonVisibilityLegacyFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        anyInstruction(
            methodCall(
                definingClass = "this",
                parameters = listOf("Landroid/view/View;", "Z"),
            ),
            methodCall(name = "setVisibility"),
        ),
        literal(11208L),
    ),
)

private object OverlayCastButtonVisibilityLegacy2135Fingerprint : Fingerprint(
    classFingerprint = OverlayCastButtonVisibilityLegacyFingerprint,
    returnType = "V",
    parameters = listOf("Landroid/view/View;", "Z"),
    filters = listOf(
        methodCall(smali = "Landroid/view/View;->setVisibility(I)V"),
        methodCall(smali = "Landroid/view/View;->setEnabled(Z)V"),
    ),
)

private object InflateControlsGroupLayoutStubFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf(),
    returnType = "V",
    filters = listOf(
        resourceLiteral(ResourceType.ID, "youtube_controls_button_group_layout_stub"),
        methodCall(name = "inflate"),
    ),
)

private object FullscreenButtonFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf("Landroid/view/View;"),
    returnType = "V",
    filters = listOf(
        resourceLiteral(ResourceType.ID, "fullscreen_button"),
        opcode(Opcode.CHECK_CAST, MatchAfterWithin(10)),
    ),
)

private object TitleAnchorFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        resourceLiteral(ResourceType.ID, "player_collapse_button"),
        opcode(Opcode.CHECK_CAST),
        resourceLiteral(ResourceType.ID, "title_anchor"),
        opcode(Opcode.MOVE_RESULT_OBJECT),
    ),
)

private object SubtitleButtonControllerFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            type = "Lcom/google/android/libraries/youtube/common/ui/TouchImageView;",
        ),
        resourceLiteral(ResourceType.STRING, "accessibility_captions_unavailable"),
        resourceLiteral(ResourceType.STRING, "accessibility_captions_button_name"),
    ),
)

private val layoutConstructorLastCallRef = findMethodDirect {
    LayoutConstructorFingerprint.instructionMatches.last().instruction.methodRef!!
}

private val inflateControlsStubMethodRef = findMethodDirect {
    InflateControlsGroupLayoutStubFingerprint.instructionMatches.last().instruction.methodRef!!
}

private val subtitleImageViewFieldRef = findFieldDirect {
    SubtitleButtonControllerFingerprint.instructionMatches.first().instruction.fieldRef!!
}

val HidePlayerOverlayButtons = patch(
    name = "Hide player overlay buttons",
    description = "Adds options to hide the player Cast, Autoplay, Captions, Previous & Next buttons, " +
        "and to hide or change the opacity of the player control buttons background.",
) {
    dependsOn(
        VersionCheck,
        PlayerOverlayButtonsSettings,
    )

    addPlayerOverlayPreferences(
        noTitleUnsortedPreferenceCategory(
            SwitchPreference("morphe_hide_autoplay_button"),
            SwitchPreference("morphe_hide_captions_button"),
            SwitchPreference("morphe_hide_cast_button"),
            SwitchPreference("morphe_hide_collapse_button"),
            SwitchPreference("morphe_hide_fullscreen_button"),
            SwitchPreference("morphe_hide_player_control_buttons_background", summary = true),
            SwitchPreference(
                "morphe_hide_player_previous_next_buttons",
                titleKey = "morphe_hide_previous_next_buttons_title",
            ),
            SwitchPreference("morphe_hide_settings_button"),
        ),
        NonInteractivePreference(
            key = "morphe_player_control_buttons_background_opacity",
            tag = SeekBarPreference::class.java,
            selectable = true,
        ),
        SwitchPreference("morphe_player_top_buttons_background", summary = true),
    )

    // Hide player previous/next, settings, cast, and autoplay button via LayoutConstructorFingerprint.
    runCatching {
        val lastCall = ::layoutConstructorLastCallRef.memberOrNull
        val autonavToggleId = appContext.resources.getIdentifier("autonav_toggle", "id", appContext.packageName)
        val seenViews = java.util.Collections.newSetFromMap(java.util.WeakHashMap<View, Boolean>())
        if (lastCall != null) {
            LayoutConstructorFingerprint.hookMethod(
                scopedHook(lastCall) {
                    before { param ->
                        val view = param.args.getOrNull(0) as? View ?: return@before
                        if (seenViews.add(view)) {
                            HidePlayerOverlayButtonsPatch.hideCastButton(view)
                            HidePlayerOverlayButtonsPatch.hidePreviousNextButtons(view)
                            HidePlayerOverlayButtonsPatch.hideSettingsButton(view)
                            if (autonavToggleId != 0 && HidePlayerOverlayButtonsPatch.hideAutoplayButton()) {
                                view.findViewById<View>(autonavToggleId)?.visibility = View.GONE
                            }
                        }
                    }
                },
            )
        }
        if (autonavToggleId != 0) {
            LayoutConstructorFingerprint.hookMethod(
                scopedHook(ViewStub::class.java.getMethod("inflate")) {
                    before { param ->
                        val stub = param.thisObject as? ViewStub ?: return@before
                        if (stub.id == autonavToggleId && HidePlayerOverlayButtonsPatch.hideAutoplayButton()) {
                            stub.visibility = View.GONE
                        }
                    }
                },
            )
        }
    }.onFailure {
        PatcherLog.info(it) { "HidePlayerOverlayButtons: LayoutConstructorFingerprint skipped" }
    }

    // Hide cast button visibility & feature flags.
    runCatching {
        val setVisibility = View::class.java.getMethod("setVisibility", Int::class.javaPrimitiveType)
        when {
            is_21_42_or_greater -> OverlayCastButtonVisibilityFingerprint.hookMethod(
                scopedHook(setVisibility) {
                    before { param ->
                        val v = param.args[0] as? Int ?: return@before
                        param.args[0] = HidePlayerOverlayButtonsPatch.hideCastButton(v)
                    }
                },
            )
            is_21_35_or_greater -> OverlayCastButtonVisibilityLegacy2135Fingerprint.hookMethod(
                scopedHook(setVisibility) {
                    before { param ->
                        val v = param.args[0] as? Int ?: return@before
                        param.args[0] = HidePlayerOverlayButtonsPatch.hideCastButton(v)
                    }
                },
            )
            else -> OverlayCastButtonVisibilityLegacyFingerprint.hookMethod(
                scopedHook(setVisibility) {
                    before { param ->
                        val v = param.args[0] as? Int ?: return@before
                        param.args[0] = HidePlayerOverlayButtonsPatch.hideCastButton(v)
                    }
                },
            )
        }
    }.onFailure {
        PatcherLog.info(it) { "HidePlayerOverlayButtons: OverlayCastButtonVisibility skipped" }
    }

    insertLiteralOverride(45690091L) { HidePlayerOverlayButtonsPatch.hideCastButton(it) }
    insertLiteralOverride(45690090L) { HidePlayerOverlayButtonsPatch.hideCastButton(it) }

    // Hide captions button.
    runCatching {
        val field = ::subtitleImageViewFieldRef.field.apply { isAccessible = true }
        SubtitleButtonControllerFingerprint.hookMethod {
            after { param ->
                val imageView = field.get(param.thisObject) as? ImageView ?: return@after
                HidePlayerOverlayButtonsPatch.hideCaptionsButton(imageView)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "HidePlayerOverlayButtons: SubtitleButtonControllerFingerprint skipped" }
    }

    // Hide collapse button & adjust title anchor.
    runCatching {
        val collapseId = appContext.resources.getIdentifier("player_collapse_button", "id", appContext.packageName)
        val titleAnchorId = appContext.resources.getIdentifier("title_anchor", "id", appContext.packageName)
        val findViewById = View::class.java.getMethod("findViewById", Int::class.javaPrimitiveType)
        if (collapseId != 0 || titleAnchorId != 0) {
            TitleAnchorFingerprint.hookMethod(
                scopedHook(findViewById) {
                    after { param ->
                        val id = param.args[0] as? Int ?: return@after
                        when (id) {
                            collapseId -> (param.result as? ImageView)?.let {
                                HidePlayerOverlayButtonsPatch.hideCollapseButton(it)
                            }
                            titleAnchorId -> (param.result as? View)?.let {
                                HidePlayerOverlayButtonsPatch.setTitleAnchorStartMargin(it)
                            }
                        }
                    }
                },
            )
        }
    }.onFailure {
        PatcherLog.info(it) { "HidePlayerOverlayButtons: TitleAnchorFingerprint skipped" }
    }

    // Hide fullscreen button.
    runCatching {
        val fullscreenId = appContext.resources.getIdentifier("fullscreen_button", "id", appContext.packageName)
        if (fullscreenId != 0) {
            FullscreenButtonFingerprint.hookMethod {
                after { param ->
                    val root = param.args.getOrNull(0) as? View ?: return@after
                    val btn = root.findViewById<ImageView>(fullscreenId) ?: return@after
                    HidePlayerOverlayButtonsPatch.hideFullscreenButton(btn)
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "HidePlayerOverlayButtons: FullscreenButtonFingerprint skipped" }
    }

    // Style player control buttons background (opacity / hide / frosted glass).
    runCatching {
        val inflateMethod = ::inflateControlsStubMethodRef.memberOrNull as? Method
        if (inflateMethod != null) {
            InflateControlsGroupLayoutStubFingerprint.hookMethod(
                scopedHook(inflateMethod) {
                    after { param ->
                        val inflated = param.result as? View ?: return@after
                        HidePlayerOverlayButtonsPatch.styleControlButtonsBackground(inflated)
                    }
                },
            )
        }
    }.onFailure {
        PatcherLog.info(it) { "HidePlayerOverlayButtons: InflateControlsGroupLayoutStubFingerprint skipped" }
    }
}
