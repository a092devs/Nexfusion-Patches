package io.github.a092devs.nexfusion.morphe.youtube.layout.buttons.overlay

import android.view.View
import android.view.ViewGroup
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.shared.settings.preference.ColorPickerPreference
import app.morphe.extension.shared.settings.preference.SeekBarPreference
import app.morphe.extension.youtube.patches.GlassPlayerControlsPatch
import app.morphe.extension.youtube.settings.preference.GlassTintPreference
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.patch

private object QuickActionsElementSyntheticFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/view/View;"),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "quick_actions_element_container"),
        checkCast("Landroid/view/ViewGroup;", location = MatchAfterWithin(10)),
    ),
)

val GlassPlayerControlButtons = patch(
    name = "Glass player control buttons",
    description = "Adds an option to draw the background of the player control buttons, of the video time, " +
        "of the fullscreen quick actions and of the SponsorBlock skip buttons as frosted glass.",
) {
    dependsOn(
        PlayerOverlayButtonsSettings,
        HidePlayerOverlayButtons,
    )

    addPlayerOverlayPreferences(
        SwitchPreference("morphe_glass_player_control_buttons", summary = true),
        SwitchPreference("morphe_glass_player_controls_player_buttons", summary = true),
        SwitchPreference("morphe_glass_player_controls_miniplayer_buttons", summary = true),
        SwitchPreference("morphe_glass_player_controls_quick_actions", summary = true),
        SwitchPreference("morphe_glass_player_controls_skip_buttons", summary = true),
        SwitchPreference("morphe_glass_player_controls_swipe_overlay", summary = true),
        SwitchPreference("morphe_glass_player_controls_heatmap", summary = true),
        SwitchPreference("morphe_glass_player_control_buttons_edge", summary = true),
        ListPreference(
            key = "morphe_glass_player_control_buttons_tint",
            tag = GlassTintPreference::class.java,
        ),
        TextPreference(
            "morphe_glass_player_control_buttons_tint_custom_color",
            tag = ColorPickerPreference::class.java,
            inputType = InputType.TEXT_CAP_CHARACTERS,
        ),
        NonInteractivePreference(
            key = "morphe_glass_player_control_buttons_tint_intensity",
            tag = SeekBarPreference::class.java,
            selectable = true,
        ),
    )

    runCatching {
        val quickActionsId = appContext.resources.getIdentifier("quick_actions_element_container", "id", appContext.packageName)
        if (quickActionsId != 0) {
            QuickActionsElementSyntheticFingerprint.hookMethod {
                after { param ->
                    val root = param.args.getOrNull(0) as? View ?: return@after
                    val container = root.findViewById<ViewGroup>(quickActionsId) ?: return@after
                    GlassPlayerControlsPatch.onQuickActionsContainer(container)
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "GlassPlayerControlButtons: QuickActionsElementSyntheticFingerprint skipped" }
    }

    // Track video cover and miniplayer end-screen thumbnail views for glass blur.
    runCatching {
        val miniThumbId = appContext.resources.getIdentifier("mini_thumbnail", "id", appContext.packageName)
        if (miniThumbId != 0) {
            val miniplayerEndScreenFp = Fingerprint(
                returnType = "Landroid/view/View;",
                parameters = listOf("Landroid/content/Context;"),
                filters = listOf(resourceLiteral(ResourceType.ID, "mini_thumbnail")),
            )
            miniplayerEndScreenFp.hookMethod {
                after { param ->
                    val root = param.result as? View ?: return@after
                    val thumb = root.findViewById<android.widget.ImageView>(miniThumbId) ?: return@after
                    GlassPlayerControlsPatch.onVideoCoverCreated(thumb)
                }
            }
        }
        val videoCoverFp = Fingerprint(
            returnType = "Landroid/view/View;",
            parameters = listOf("Landroid/content/Context;"),
            filters = listOf(
                io.github.a092devs.nexfusion.morphe.methodCall(
                    definingClass = "Lcom/google/android/apps/youtube/app/player/overlay/SizeAdjustableOverlayWrapperLayout;",
                    name = "<init>",
                ),
                io.github.a092devs.nexfusion.morphe.methodCall(smali = "Landroid/widget/ImageView;->setBackgroundColor(I)V"),
            ),
        )
        val setScaleType = android.widget.ImageView::class.java.getMethod(
            "setScaleType",
            android.widget.ImageView.ScaleType::class.java,
        )
        videoCoverFp.hookMethod(io.github.a092devs.nexfusion.scopedHook(setScaleType) {
            after { param ->
                val iv = param.thisObject as? android.widget.ImageView ?: return@after
                GlassPlayerControlsPatch.onVideoCoverCreated(iv)
            }
        })
    }.onFailure {
        PatcherLog.info(it) { "GlassPlayerControlButtons: VideoCover hook skipped" }
    }

    runCatching {
        val heatMarkerClass = classLoader.loadClass(
            "com.google.android.libraries.youtube.player.features.markers.HeatMarkerView"
        )
        val drawPath = android.graphics.Canvas::class.java.getMethod(
            "drawPath",
            android.graphics.Path::class.java,
            android.graphics.Paint::class.java,
        )
        val drawRect = android.graphics.Canvas::class.java.getMethod(
            "drawRect",
            Float::class.javaPrimitiveType,
            Float::class.javaPrimitiveType,
            Float::class.javaPrimitiveType,
            Float::class.javaPrimitiveType,
            android.graphics.Paint::class.java,
        )
        val onDraw = heatMarkerClass.getDeclaredMethod("onDraw", android.graphics.Canvas::class.java)
        io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
            onDraw,
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    (param.thisObject as? View)?.let { GlassPlayerControlsPatch.onDrawHeatmap(it) }
                }
            },
        )
        io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
            onDraw,
            io.github.a092devs.nexfusion.scopedHook(
                drawPath to {
                    before { param ->
                        val canvas = param.thisObject as? android.graphics.Canvas ?: return@before
                        val path = param.args.getOrNull(0) as? android.graphics.Path ?: return@before
                        val paint = param.args.getOrNull(1) as? android.graphics.Paint ?: return@before
                        GlassPlayerControlsPatch.drawHeatmapShape(canvas, path, paint)
                        param.result = null
                    }
                },
                drawRect to {
                    before { param ->
                        val canvas = param.thisObject as? android.graphics.Canvas ?: return@before
                        val left = param.args.getOrNull(0) as? Float ?: return@before
                        val top = param.args.getOrNull(1) as? Float ?: return@before
                        val right = param.args.getOrNull(2) as? Float ?: return@before
                        val bottom = param.args.getOrNull(3) as? Float ?: return@before
                        val paint = param.args.getOrNull(4) as? android.graphics.Paint ?: return@before
                        GlassPlayerControlsPatch.drawHeatmapBase(canvas, left, top, right, bottom, paint)
                        param.result = null
                    }
                },
            ),
        )
    }.onFailure {
        PatcherLog.info(it) { "GlassPlayerControlButtons: HeatMarkerView hook skipped" }
    }

    setExtensionIsPatchIncluded(GlassPlayerControlsPatch::class.java)
}
