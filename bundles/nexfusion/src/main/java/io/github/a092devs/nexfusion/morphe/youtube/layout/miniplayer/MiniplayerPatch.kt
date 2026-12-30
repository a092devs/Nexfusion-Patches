package io.github.a092devs.nexfusion.morphe.youtube.layout.miniplayer

import android.graphics.Rect
import android.view.MotionEvent
import app.morphe.extension.youtube.patches.MiniplayerPatch as ExtensionMiniplayerPatch
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.shared.seekbarOnDrawFingerprint
import io.github.a092devs.nexfusion.patch

/**
 * Adds options to change the in-app minimized player.
 *
 * Ported from Morphe v1.45.0 miniplayerPatch:
 * Modern miniplayer feature flags, horizontal drag / offscreen behavior and button-listener hooks.
 */
val Miniplayer = patch(
    name = "Miniplayer",
    description = "Adds options to change the in-app minimized player.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_miniplayer_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                ListPreference(
                    "morphe_miniplayer_type",
                    entriesKey = "morphe_miniplayer_type_21_29_entries",
                    entryValuesKey = "morphe_miniplayer_type_21_29_entry_values",
                ),
                SwitchPreference("morphe_miniplayer_restore_session", summary = true),
                SwitchPreference("morphe_miniplayer_hide_title"),
                SwitchPreference("morphe_miniplayer_glass", titleKey = "morphe_miniplayer_screen_title", summary = true),
                SwitchPreference("morphe_miniplayer_disable_rounded_corners"),
                PreferenceCategory(
                    key = "morphe_miniplayer_dragging_category",
                    sorting = Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_miniplayer_disable_drag_and_drop", summary = true),
                        SwitchPreference("morphe_miniplayer_disable_horizontal_drag", summary = true),
                        SwitchPreference("morphe_miniplayer_disable_horizontal_reposition", summary = true),
                    )
                ),
            ),
        ),
    )

    // << Continue watching on startup (PlaybackSessionPatch). >>
    dependsOn(PlaybackSessionHook)

    // << Modern miniplayer feature flag overrides (via the standard flag getter). >>
    insertLiteralOverride(45622882L) { ExtensionMiniplayerPatch.getModernFeatureFlagsActiveOverride(it) }
    insertLiteralOverride(45628823L) { ExtensionMiniplayerPatch.getMiniplayerDoubleTapAction(it) }
    insertLiteralOverride(45657015L) { ExtensionMiniplayerPatch.getMiniplayerOnCloseHandler(it) }
    insertLiteralOverride(45630429L) { ExtensionMiniplayerPatch.getModernMiniplayerOverride(it) }
    insertLiteralOverride(45628752L) { ExtensionMiniplayerPatch.getMiniplayerDragAndDrop(it) }
    insertLiteralOverride(45652224L) { ExtensionMiniplayerPatch.getRoundedCorners(it) }
    insertLiteralOverride(45644360L) { ExtensionMiniplayerPatch.getMaximizeAnimation() }

    // << Horizontal drag and offscreen handling. >>
    runCatching {
        MiniplayerOffscreenRectValidatorFingerprint.hookMethod {
            before { param ->
                if (ExtensionMiniplayerPatch.getHorizontalDrag()) param.result = 0
            }
        }
    }
    runCatching {
        ::MiniplayerOffscreenHandlerMethod.hookMethod {
            before { param ->
                if (ExtensionMiniplayerPatch.getHorizontalDrag()) {
                    param.result = null
                    return@before
                }
                val l = param.args.getOrNull(0) as? Int ?: return@before
                val t = param.args.getOrNull(1) as? Int ?: return@before
                val r = param.args.getOrNull(2) as? Int ?: return@before
                val b = param.args.getOrNull(3) as? Int ?: return@before
                val adjusted = app.morphe.extension.youtube.patches.MinimalMiniplayerPatch
                    .getMiniplayerBounds(l, t, r, b) ?: return@before
                param.args[0] = adjusted.left
                param.args[1] = adjusted.top
                param.args[2] = adjusted.right
                param.args[3] = adjusted.bottom
            }
        }
    }
    runCatching {
        NextGenWatchLayoutOnInterceptTouchEventFingerprint.hookMethod {
            before { param ->
                (param.args.firstOrNull() as? MotionEvent)
                    ?.let { ExtensionMiniplayerPatch.enableOffScreenMiniplayerButtonPressed(it) }
            }
        }
    }
    runCatching {
        ::MiniplayerHorizontalRepositionMethod.hookMethod {
            before { param ->
                val current = param.args.firstOrNull() as? Rect
                val previous = runCatching {
                    ::miniplayerPreviousRectField.field.get(param.thisObject) as? Rect
                }.getOrNull()
                val afterReposition = ExtensionMiniplayerPatch
                    .blockOffscreenMiniplayerHorizontalReposition(current, previous)
                param.args[0] = afterReposition?.let {
                    app.morphe.extension.youtube.patches.MinimalMiniplayerPatch.getMinimalBarBounds(it)
                }
            }
        }
    }

    // Glass minimal miniplayer: cut seekbar progress to the straight bottom edge of the glass.
    runCatching {
        ::seekbarOnDrawFingerprint.hookMethod {
            before { param ->
                val view = param.thisObject as? android.view.View
                val canvas = param.args.firstOrNull() as? android.graphics.Canvas
                if (view != null && canvas != null) {
                    app.morphe.extension.youtube.patches.MinimalMiniplayerPatch.clipSeekbar(view, canvas)
                }
            }
        }
    }

    runCatching {
        MiniplayerOffscreenPlaybackFingerprint.hookMethod {
            before { param ->
                if ((param.args.firstOrNull() as? Boolean) == true &&
                    ExtensionMiniplayerPatch.pausePlaybackWithHorizontalDrag()
                ) {
                    param.result = null
                }
            }
        }
    }

    runCatching {
        MiniplayerFlingFingerprint.hookMethod {
            before { param ->
                val args = param.args
                if (args.size >= 2) {
                    val vx = args[args.size - 2] as? Float
                    val vy = args[args.size - 1] as? Float
                    if (vx != null && vy != null) {
                        ExtensionMiniplayerPatch.setFlingVelocity(vx, vy)
                    }
                }
            }
            after { ExtensionMiniplayerPatch.clearFlingVelocity() }
        }
    }

    runCatching {
        val resumeCheckMethod = ::ShowMiniplayerResumeCheckMethod.method
        ::ShowMiniplayerCommandMethod.hookMethod(
            io.github.a092devs.nexfusion.scopedHook(resumeCheckMethod) {
                after { param ->
                    if (ExtensionMiniplayerPatch.disableResumingStartupMiniPlayer()) {
                        param.result = false
                    }
                }
            }
        )
    }

    runCatching {
        ::MiniplayerControlsVisibilityMethod.hookMethod(
            io.github.a092devs.nexfusion.scopedHook(
                android.view.ViewGroup::class.java.getMethod("setVisibility", Int::class.javaPrimitiveType)
            ) {
                before { param ->
                    val vis = param.args.getOrNull(0) as? Int ?: return@before
                    param.args[0] = app.morphe.extension.youtube.patches.MinimalMiniplayerPatch
                        .getLegacyControlsVisibility(vis)
                }
            }
        )
    }

    runCatching {
        val videoRectField = ::MiniplayerSecondControllerVideoRectField.field.apply { isAccessible = true }
        MiniplayerSecondControllerBoundsFingerprint.hookMethod {
            before { param ->
                val inst = param.thisObject ?: return@before
                val rect = param.args.getOrNull(0) as? Rect ?: return@before
                val proxy = inst.let { target ->
                    app.morphe.extension.youtube.patches.MinimalMiniplayerPatch.MiniplayerBoundsController { newBounds ->
                        runCatching {
                            param.method.let { m ->
                                if (m is java.lang.reflect.Method) {
                                    m.invoke(target, newBounds)
                                }
                            }
                        }
                    }
                }
                app.morphe.extension.youtube.patches.MinimalMiniplayerPatch.setBoundsController(proxy)
                val adjusted = app.morphe.extension.youtube.patches.MinimalMiniplayerPatch.getMinimalBarBounds(rect)
                if (adjusted !== rect) {
                    param.args[0] = adjusted
                }
            }
            after { param ->
                val inst = param.thisObject ?: return@after
                val rect = videoRectField.get(inst) as? Rect ?: return@after
                app.morphe.extension.youtube.patches.MinimalMiniplayerPatch.applyVideoRect(rect)
            }
        }
    }

    runCatching {
        MinimalBottomUiHeightFingerprint.hookMethod {
            before { param ->
                val height = param.args.getOrNull(0) as? Int ?: return@before
                app.morphe.extension.youtube.patches.MinimalMiniplayerPatch.setBottomUiHeight(height)
            }
        }
    }

    runCatching {
        WatchLayoutChildrenOrderedFingerprint.hookMethod {
            after {
                app.morphe.extension.youtube.patches.MinimalMiniplayerPatch.onWatchLayoutChildrenOrdered()
            }
        }
    }

    runCatching {
        MinimalPlaybackIconFingerprint.hookMethod {
            after { param ->
                val icon = param.args.getOrNull(1) as? Int ?: return@after
                app.morphe.extension.youtube.patches.MinimalMiniplayerPatch.setPlaybackIcon(icon)
            }
        }
    }

    runCatching {
        MiniplayerModernOverrideFingerprint.hookMethod {
            after { param ->
                val type = param.result as? Int ?: return@after
                param.result = app.morphe.extension.youtube.patches.MiniplayerPatch.getModernMiniplayerOverrideType(type)
            }
        }
    }

    runCatching {
        MiniplayerDefaultSizeFingerprint.hookMethod {
            after { param ->
                val size = param.result as? Int ?: return@after
                param.result = app.morphe.extension.youtube.patches.MiniplayerPatch.getMiniplayerDefaultSize(size)
            }
        }
    }

    runCatching {
        MiniplayerBoldIconsFingerprint.hookMethod {
            after { param ->
                val allow = param.result as? Boolean ?: return@after
                param.result = app.morphe.extension.youtube.patches.MiniplayerPatch.allowBoldIcons(allow)
            }
        }
    }
}

private object MinimalBottomUiHeightFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    returnType = "V",
    parameters = listOf("I"),
    filters = listOf(io.github.a092devs.nexfusion.morphe.string("bottom_ui_height")),
)

private object WatchLayoutChildrenOrderedFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    definingClass = "Lcom/google/android/apps/youtube/app/watch/nextgenwatch/ui/NextGenWatchLayout;",
    name = "onLayout",
    returnType = "V",
)

private object MinimalPlaybackIconFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    returnType = "V",
    parameters = listOf("L", "I"),
    filters = listOf(io.github.a092devs.nexfusion.morphe.string("miniplayer_playback_icon")),
)

private object MiniplayerModernOverrideFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    returnType = "I",
    filters = listOf(io.github.a092devs.nexfusion.morphe.literal(45622882L)),
)

private object MiniplayerDefaultSizeFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    returnType = "I",
    filters = listOf(io.github.a092devs.nexfusion.morphe.literal(45623000L)),
)

private object MiniplayerBoldIconsFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    returnType = "Z",
    filters = listOf(io.github.a092devs.nexfusion.morphe.literal(45630429L)),
)

private val ShowMiniplayerCommandMethod = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    val parent = io.github.a092devs.nexfusion.morphe.Fingerprint(
        filters = listOf(
            io.github.a092devs.nexfusion.morphe.literal(164817L),
            io.github.a092devs.nexfusion.morphe.literal(121253L),
        ),
    )
    io.github.a092devs.nexfusion.morphe.Fingerprint(
        classFingerprint = parent,
        accessFlags = listOf(io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC, io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf("L", "L", "Ljava/util/Map;"),
        filters = listOf(
            io.github.a092devs.nexfusion.morphe.methodCall(
                opcode = io.github.a092devs.nexfusion.morphe.Opcode.INVOKE_DIRECT,
                definingClass = "this",
                returnType = "Z",
            ),
        ),
    )()
}

private val ShowMiniplayerResumeCheckMethod = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    val parent = io.github.a092devs.nexfusion.morphe.Fingerprint(
        filters = listOf(
            io.github.a092devs.nexfusion.morphe.literal(164817L),
            io.github.a092devs.nexfusion.morphe.literal(121253L),
        ),
    )
    io.github.a092devs.nexfusion.morphe.Fingerprint(
        classFingerprint = parent,
        accessFlags = listOf(io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC, io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf("L", "L", "Ljava/util/Map;"),
        filters = listOf(
            io.github.a092devs.nexfusion.morphe.methodCall(
                opcode = io.github.a092devs.nexfusion.morphe.Opcode.INVOKE_DIRECT,
                definingClass = "this",
                returnType = "Z",
            ),
        ),
    ).instructionMatches.first().instruction.methodRef!!
}

private object MiniplayerFlingFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.methodCall(definingClass = "Ljava/lang/Math;", name = "atan2"),
        io.github.a092devs.nexfusion.morphe.literal(-135.0),
        io.github.a092devs.nexfusion.morphe.methodCall(definingClass = "Lj$/util/Optional;", name = "empty"),
    ),
)

private object MiniplayerOffscreenPlaybackFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    accessFlags = listOf(io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC, io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Z"),
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.methodCall(definingClass = "this", parameters = listOf(), returnType = "Z"),
        io.github.a092devs.nexfusion.morphe.opcode(opcode = io.github.a092devs.nexfusion.morphe.Opcode.MOVE_RESULT, location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        io.github.a092devs.nexfusion.morphe.opcode(opcode = io.github.a092devs.nexfusion.morphe.Opcode.IF_EQ, location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        io.github.a092devs.nexfusion.morphe.fieldAccess(opcode = io.github.a092devs.nexfusion.morphe.Opcode.IGET_OBJECT, definingClass = "this", location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        io.github.a092devs.nexfusion.morphe.methodCall(definingClass = "Ljava/lang/Boolean;", name = "valueOf", location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
        io.github.a092devs.nexfusion.morphe.methodCall(parameters = listOf("Ljava/lang/Object;"), returnType = "V", location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(3)),
        io.github.a092devs.nexfusion.morphe.fieldAccess(opcode = io.github.a092devs.nexfusion.morphe.Opcode.IPUT_BOOLEAN, definingClass = "this"),
        io.github.a092devs.nexfusion.morphe.methodCall(definingClass = "this", parameters = listOf(), returnType = "V", location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately()),
    ),
)

private object MiniplayerControlsFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    name = "<init>",
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.resourceLiteral(
            io.github.a092devs.nexfusion.morphe.ResourceType.ID,
            "controls_layout",
        ),
        io.github.a092devs.nexfusion.morphe.checkCast(
            "Landroid/view/ViewGroup;",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(5),
        ),
    ),
)

private val MiniplayerControlsVisibilityMethod = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    val declaringDesc = "L${MiniplayerControlsFingerprint().declaredClass!!.name.replace('.', '/')};"
    io.github.a092devs.nexfusion.morphe.Fingerprint(
        definingClass = declaringDesc,
        accessFlags = listOf(
            io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC,
            io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL,
        ),
        returnType = "V",
        parameters = listOf("L"),
        filters = listOf(
            io.github.a092devs.nexfusion.morphe.methodCall(
                opcode = io.github.a092devs.nexfusion.morphe.Opcode.INVOKE_VIRTUAL,
                smali = "Landroid/view/ViewGroup;->getLayoutParams()Landroid/view/ViewGroup\$LayoutParams;",
            ),
            io.github.a092devs.nexfusion.morphe.literal(8),
            io.github.a092devs.nexfusion.morphe.methodCall(
                opcode = io.github.a092devs.nexfusion.morphe.Opcode.INVOKE_VIRTUAL,
                smali = "Landroid/view/ViewGroup;->setVisibility(I)V",
                location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
            ),
        ),
    )()
}

private object MiniplayerSecondControllerBoundsFingerprint : io.github.a092devs.nexfusion.morphe.Fingerprint(
    accessFlags = listOf(
        io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC,
        io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL,
    ),
    returnType = "V",
    parameters = listOf("Landroid/graphics/Rect;"),
    filters = listOf(
        io.github.a092devs.nexfusion.morphe.fieldAccess(
            opcode = io.github.a092devs.nexfusion.morphe.Opcode.IGET_OBJECT,
            definingClass = "this",
            type = "Landroid/graphics/Rect;",
        ),
        io.github.a092devs.nexfusion.morphe.methodCall(
            smali = "Landroid/graphics/Rect;->set(Landroid/graphics/Rect;)V",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
        io.github.a092devs.nexfusion.morphe.fieldAccess(
            opcode = io.github.a092devs.nexfusion.morphe.Opcode.IGET_OBJECT,
            definingClass = "this",
            type = "Landroid/graphics/Rect;",
        ),
        io.github.a092devs.nexfusion.morphe.fieldAccess(
            opcode = io.github.a092devs.nexfusion.morphe.Opcode.IGET,
            type = "F",
            location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately(),
        ),
        io.github.a092devs.nexfusion.morphe.literal(2.25f),
    ),
)

private val MiniplayerSecondControllerVideoRectField = io.github.a092devs.nexfusion.morphe.findFieldDirect {
    MiniplayerSecondControllerBoundsFingerprint.instructionMatches[2].instruction.fieldRef!!
}

