package io.github.a092devs.nexfusion.morphe.youtube.misc.playercontrols

import android.view.View
import android.view.ViewGroup
import android.view.ViewStub
import android.widget.ImageView
import android.widget.RelativeLayout
import app.morphe.extension.shared.ResourceUtils
import app.morphe.extension.shared.Utils
import app.morphe.extension.youtube.patches.LegacyPlayerControlsPatch
import io.github.a092devs.nexfusion.HookDsl
import io.github.a092devs.nexfusion.IHookCallback
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchFirst
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_28_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_30_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_31_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_20_40_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_04_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_05_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_36_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_41_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_47_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_49_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

class ControlInitializer(
    val id: Int,
    @JvmField val initializeButton: (controlsView: ViewGroup) -> Unit,
)

private data class TopControlLayout(
    val layout: Int, val startViewId: Int, val endViewId: Int
)

private val topControlLayouts = mutableListOf<TopControlLayout>()
private val bottomControlLayouts = mutableListOf<Int>()
private val topButtonInitializers = mutableListOf<(View) -> Unit>()
private val topControls = mutableListOf<ControlInitializer>()
private val bottomControls = mutableListOf<ControlInitializer>()

fun addTopControl(layout: Int, startViewId: Int, endViewId: Int) {
    topControlLayouts.add(TopControlLayout(layout, startViewId, endViewId))
}

fun addLegacyBottomControl(layout: Int) {
    bottomControlLayouts.add(layout)
}

private var newPlayerControlsOverride = false

internal fun disableNewPlayerControlsFeatureFlag() {
    if (newPlayerControlsOverride) return
    newPlayerControlsOverride = true

    if (is_20_31_or_greater && !is_21_49_or_greater) {
        insertLiteralOverride(45698813, LegacyPlayerControlsPatch::forcePlayerSeekbar)
    }

    if (is_21_04_or_greater && !is_21_41_or_greater) {
        insertLiteralOverride(45752335L, LegacyPlayerControlsPatch::disableNewPlayerOverlays)
        insertLiteralOverride(45643739L, LegacyPlayerControlsPatch::getOriginalNewPlayerOverlays)
    }
}

fun addPlayerTopButton(initializeTopButton: (View) -> Unit) {
    topButtonInitializers.add(initializeTopButton)
}

fun initializeTopControl(control: ControlInitializer) {
    topControls.add(control)
}

fun initializeLegacyBottomControl(control: ControlInitializer) {
    bottomControls.add(control)
}

private fun onTopContainerInflate(viewStub: ViewStub, root: ViewGroup) {
    topControlLayouts.forEach { control ->
        viewStub.layoutInflater.inflate(control.layout, root, true)
    }

    var insertViewId = ResourceUtils.getIdIdentifier("player_video_heading")
    val anchorViewId = ResourceUtils.getIdIdentifier("music_app_deeplink_button")

    for (control in topControlLayouts) {
        val insertView = root.findViewById<View>(insertViewId) ?: continue
        val endView = root.findViewById<View>(control.endViewId) ?: continue

        (insertView.layoutParams as RelativeLayout.LayoutParams).addRule(
            RelativeLayout.START_OF, control.startViewId
        )

        (endView.layoutParams as RelativeLayout.LayoutParams).addRule(
            RelativeLayout.START_OF, anchorViewId
        )

        insertViewId = control.endViewId
    }

    topControls.forEach { control ->
        control.initializeButton(root)
    }
    topButtonInitializers.forEach { initializeTopButton ->
        initializeTopButton(root)
    }
}

private fun onBottomContainerInflate(viewStub: ViewStub, root: ViewGroup) {
    if (LegacyPlayerControlsPatch.usePlayerBottomControlsExploderLayout(/*ignored*/ true)) {
        return
    }

    bottomControlLayouts.forEach { layout ->
        viewStub.layoutInflater.inflate(layout, root, true)
    }
    bottomControls.forEach { control ->
        control.initializeButton(root)
    }
}

val LegacyPlayerControls = patch(
    name = "LegacyPlayerControls",
    description = "Manages the code for the player controls of the YouTube player.",
    use = false,
) {
    dependsOn(
        PlayerControlsOverlayVisibility,
        VersionCheck,
    )

    if (is_20_31_or_greater && !is_21_36_or_greater) {
        PreferenceScreen.PLAYER.addPreferences(
            SwitchPreference("morphe_restore_old_player_buttons", summary = true)
        )
    }

    if (is_21_36_or_greater) {
        disableNewPlayerControlsFeatureFlag()
    }

    // Override flags that interfere with old player icons override.
    insertLiteralOverride(45757309, LegacyPlayerControlsPatch::useElevatedPlayer)
    insertLiteralOverride(45771730, false)
    insertLiteralOverride(45763727, false)
    fun overrideExploderLayout(id: Long) = insertLiteralOverride(
        id, LegacyPlayerControlsPatch::usePlayerBottomControlsExploderLayout
    )

    // A/B test for a slightly different bottom overlay controls,
    // that uses layout file youtube_video_exploder_controls_bottom_ui_container.xml
    // The change to support this is simple and only requires adding buttons to both layout files,
    // but for now force this different layout off since it's still an experimental test.
    if (!is_21_47_or_greater) {
        overrideExploderLayout(45643739L)
    }

    // Turn off a/b tests of ugly player buttons that don't match the style of custom player buttons.
    if (!is_21_36_or_greater) {
        overrideExploderLayout(45686474L)
    }

    if (is_20_28_or_greater) {
        overrideExploderLayout(45709810L)
    }

    if (is_20_30_or_greater) {
        overrideExploderLayout(45713296)
    }

    DexMethod("Landroid/view/ViewStub;->inflate()Landroid/view/View;").hookMethod {
        after {
            val viewStub = it.thisObject as ViewStub
            val viewStubName = Utils.getContext().resources.getResourceName(viewStub.id)
//            Logger.printDebug { "ViewStub->inflate()" + viewStubName }

            when {
                viewStubName.endsWith("bottom_ui_container_stub") -> {
                    onBottomContainerInflate(viewStub, it.result as ViewGroup)
                }

                viewStubName.endsWith("controls_layout_stub") -> {
                    onTopContainerInflate(viewStub, it.result as ViewGroup)
                }

                else -> return@after
            }
//            Logger.printDebug { "inject into $viewStubName" }
        }
    }

    val youtube_controls_bottom_ui_container =
        ResourceUtils.getIdIdentifier("youtube_controls_bottom_ui_container")

    val onLayoutHook: HookDsl<IHookCallback>.() -> Unit = {
        after {
            val controlsView = it.thisObject as ViewGroup
            if (controlsView.id != youtube_controls_bottom_ui_container) return@after

            val fullscreenButton =
                Utils.getChildViewByResourceName<View>(controlsView, "fullscreen_button")
            var rightButton = fullscreenButton

            for (bottomControl in bottomControls) {
                val leftButton = controlsView.findViewById<View>(bottomControl.id) ?: continue
                if (leftButton.visibility == View.GONE) continue
                // put this button to the left
                leftButton.x = rightButton.x - leftButton.width
                leftButton.y = rightButton.y
                leftButton.layoutParams = leftButton.layoutParams.apply {
                    height = fullscreenButton.height
                }
                rightButton = leftButton
            }
        }
    }

    DexMethod("Landroid/support/constraint/ConstraintLayout;->onLayout(ZIIII)V").hookMethod(
        onLayoutHook
    )
    DexMethod("Landroidx/constraintlayout/widget/ConstraintLayout;->onLayout(ZIIII)V").hookMethod(
        onLayoutHook
    )

    if (is_21_05_or_greater) {
        insertLiteralOverride(45750838L, LegacyPlayerControlsPatch::useModernPlayerTopControls)
    }

    runCatching {
        val activeDrawable = ThreadLocal<android.graphics.drawable.Drawable?>()
        val boundsFp = if (io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_30_or_greater) {
            io.github.a092devs.nexfusion.morphe.youtube.layout.hide.ambientmode.LithoOnBoundsChangeFingerprint
        } else {
            io.github.a092devs.nexfusion.morphe.youtube.layout.hide.ambientmode.LithoOnBoundsChangeLegacyFingerprint
        }
        boundsFp.hookMethod {
            before { activeDrawable.set(it.thisObject as? android.graphics.drawable.Drawable) }
            after { activeDrawable.remove() }
        }
        boundsFp.hookMethod(
            scopedHook(DexMethod("Landroid/graphics/Paint;->setColor(I)V").toMember()) {
                before { param ->
                    val drawable = activeDrawable.get() ?: return@before
                    val color = param.args[0] as? Int ?: return@before
                    param.args[0] = LegacyPlayerControlsPatch.getBackgroundColor(drawable, color)
                }
            }
        )
    }

    if (is_20_40_or_greater) {
        runCatching {
            val scrimId = ResourceUtils.getIdIdentifier("bottom_gradient_scrim_overlay")
            if (scrimId != 0) {
                Fingerprint(
                    returnType = "V",
                    parameters = listOf(),
                    filters = listOf(
                        resourceLiteral(ResourceType.ID, "bottom_gradient_scrim_overlay"),
                        checkCast("Landroid/widget/ImageView;", MatchAfterWithin(10)),
                    ),
                ).hookMethod(
                    scopedHook(View::class.java.getDeclaredMethod("findViewById", Int::class.javaPrimitiveType)) {
                        after { param ->
                            if ((param.args[0] as? Int) == scrimId) {
                                val iv = param.result as? ImageView
                                if (LegacyPlayerControlsPatch.useNullBottomGradient()) {
                                    param.result = null
                                } else if (iv != null) {
                                    LegacyPlayerControlsPatch.hideBottomGradientScrim(iv)
                                }
                            }
                        }
                    },
                )
            }
        }
    }

    runCatching {
        val tintMethod = ::ElementsImageTintColorMethod.method.apply { isAccessible = true }
        val imageTypeClass = tintMethod.parameterTypes.single()
        tintMethod.hookMethod {
            before { param ->
                param.args.firstOrNull()?.let { LegacyPlayerControlsPatch.setTintImage(it) }
            }
            after { param ->
                val color = param.result as? Int ?: return@after
                param.result = LegacyPlayerControlsPatch.getImageTintColor(color)
            }
        }
        val prepareMethod = ::ElementsImagePrepareMethod.method.apply { isAccessible = true }
        val prepareClass = prepareMethod.declaringClass
        val conversionContextType = ::LithoConversionContextClass.clazz
        val contextField = prepareClass.declaredFields.firstOrNull {
            conversionContextType.isAssignableFrom(it.type)
        }?.apply { isAccessible = true }
        val imageFields = prepareClass.declaredFields.filter {
            it.type == imageTypeClass
        }.onEach { it.isAccessible = true }
        if (contextField != null && imageFields.isNotEmpty()) {
            prepareMethod.hookMethod {
                before { param ->
                    val inst = param.thisObject ?: return@before
                    val ctx = contextField.get(inst)
                    imageFields.forEach { f ->
                        LegacyPlayerControlsPatch.registerImage(ctx, f.get(inst))
                    }
                }
            }
        }
    }
}

private object ElementsImageComponentFingerprint : Fingerprint(
    strings = listOf(
        "Failed to find a valid source for the image. Please make sure image source array is not empty and " +
            "each image source has proper remote url / client resource name / serialized image data."
    )
)

private object ElementsImageTintFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "V",
    parameters = listOf("Landroid/graphics/drawable/Drawable;", "L"),
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            parameters = listOf("L"),
            returnType = "I",
            location = MatchFirst()
        ),
        methodCall(
            definingClass = "Landroid/graphics/drawable/Drawable;",
            name = "setColorFilter",
        ),
    )
)

private val ElementsImageTintColorMethod = findMethodDirect {
    ElementsImageTintFingerprint.instructionMatches.first().instruction.methodRef!!
}

private val ElementsImagePrepareMethod = findMethodDirect {
    val cls = ElementsImageComponentFingerprint().declaredClass!!
    cls.methods.first { method ->
        !java.lang.reflect.Modifier.isStatic(method.modifiers) &&
            method.returnTypeName == "void" &&
            method.paramCount == 3 &&
            method.invokes.any { inv -> inv.paramTypeNames.contains("android.content.Context") }
    }
}

private val LithoConversionContextClass = io.github.a092devs.nexfusion.morphe.findClassDirect {
    io.github.a092devs.nexfusion.morphe.shared.misc.litho.context.ConversionContextToStringFingerprint().declaredClass!!
}
