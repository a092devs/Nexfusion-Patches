package io.github.a092devs.nexfusion.morphe.youtube.layout.topbar

import android.graphics.drawable.Drawable
import android.view.View
import app.morphe.extension.shared.settings.preference.SeekBarPreference
import app.morphe.extension.youtube.patches.GlassTopBarPatch
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_49_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

private const val TRANSLUCENT_TOP_BAR_FLAG = 45849976L
private const val FROSTED_TOP_BAR_FLAG = 45850330L
private const val PAGE_TRANSITION_TOP_BAR_BACKGROUND_FLAG = 45826171L
private const val SOLID_TOP_BAR_FLAG = 45851852L
private val TOP_BAR_STYLE_FLAGS = listOf(SOLID_TOP_BAR_FLAG, 45848109L, 45851776L, 45890676L, 45921666L)

private object BrowsePageFrostedTopBarFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        literal(FROSTED_TOP_BAR_FLAG),
    ),
)

private object BrowsePageTranslucentTopBarFingerprint : Fingerprint(
    classFingerprint = BrowsePageFrostedTopBarFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    filters = listOf(
        literal(TRANSLUCENT_TOP_BAR_FLAG),
    ),
)

private val browsePageTranslucentMethod = findMethodDirect {
    BrowsePageTranslucentTopBarFingerprint()
}

private object TopBarBlurSupportedFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Z",
    parameters = listOf("Landroid/content/Context;"),
    filters = listOf(
        methodCall(parameters = listOf("Landroid/view/WindowManager;"), returnType = "Z"),
    ),
)

private object TopBarUpdateFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        literal(TRANSLUCENT_TOP_BAR_FLAG),
        resourceLiteral(ResourceType.ID, "frosted_top_bar_backdrop_stub"),
    ),
)

private object FrostedTopBarShowFingerprint : Fingerprint(
    classFingerprint = TopBarUpdateFingerprint,
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "frosted_top_bar_backdrop"),
    ),
)

private object FrostedTopBarBackdropFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    returnType = "V",
    parameters = listOf(
        "L",
        "L",
        "Landroid/view/View;",
        "Landroid/view/View;",
        "Lcom/google/android/material/appbar/AppBarLayout;",
        "I",
        "I",
        "L",
    ),
    filters = listOf(
        literal(SOLID_TOP_BAR_FLAG),
    ),
)

private object FrostedTopBarBoundsFingerprint : Fingerprint(
    classFingerprint = FrostedTopBarBackdropFingerprint,
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(smali = "Lcom/google/android/material/appbar/AppBarLayout;->getBottom()I"),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        methodCall(smali = "Ljava/lang/Math;->max(II)I", location = MatchAfterWithin(5)),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
    ),
)

private object FrostedTopBarBackgroundFingerprint : Fingerprint(
    classFingerprint = FrostedTopBarBackdropFingerprint,
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(smali = "Landroid/view/View;->setBackground(Landroid/graphics/drawable/Drawable;)V"),
    ),
)

val GlassTopBar = patch(
    name = "Glass top bar",
    description = "Adds options to show the top bar of the Home feed as glass, with the feed blurred behind it. " +
        "This patch works with YouTube 21.49 and newer.",
    use = false,
) {
    dependsOn(VersionCheck)

    if (!is_21_49_or_greater) return@patch

    PreferenceScreen.GENERAL.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_glass_top_bar_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_top_bar_glass", summary = true),
                NonInteractivePreference(
                    key = "morphe_top_bar_glass_opacity",
                    titleKey = "morphe_glass_opacity_title",
                    tag = SeekBarPreference::class.java,
                    selectable = true,
                ),
                SwitchPreference("morphe_top_bar_glass_fade", summary = true),
            ),
        )
    )

    runCatching {
        TopBarUpdateFingerprint.hookMethod {
            before { GlassTopBarPatch.onTopBarChanged() }
        }
    }

    runCatching {
        FrostedTopBarShowFingerprint.hookMethod {
            before { GlassTopBarPatch.onFrostedTopBarShown() }
        }
    }

    runCatching {
        val isTranslucentMethod = ::browsePageTranslucentMethod.method.apply { isAccessible = true }
        BrowsePageFrostedTopBarFingerprint.hookMethod {
            before { param ->
                if (GlassTopBarPatch.isEnabled()) {
                    param.result = isTranslucentMethod.invoke(param.thisObject)
                }
            }
        }
    }

    insertLiteralOverride(TRANSLUCENT_TOP_BAR_FLAG, GlassTopBarPatch::useTranslucentTopBar)
    insertLiteralOverride(FROSTED_TOP_BAR_FLAG, GlassTopBarPatch::useFrostedTopBar)
    insertLiteralOverride(PAGE_TRANSITION_TOP_BAR_BACKGROUND_FLAG, GlassTopBarPatch::useTranslucentTopBar)
    TOP_BAR_STYLE_FLAGS.forEach { flag ->
        insertLiteralOverride(flag, GlassTopBarPatch::useTopBarStyle)
    }

    runCatching {
        TopBarBlurSupportedFingerprint.hookMethod {
            before { param ->
                if (GlassTopBarPatch.isEnabled()) {
                    param.result = true
                }
            }
        }
    }

    runCatching {
        FrostedTopBarBackdropFingerprint.hookMethod {
            before { param ->
                val src = param.args.getOrNull(2) as? View ?: return@before
                val behind = param.args.getOrNull(3) as? View ?: return@before
                GlassTopBarPatch.setGlassSource(src, behind)
            }
        }
    }

    // Note: Do not hook java.lang.Math.max(int, int) via LSPosed scopedHook; it is an ART
    // @IntrinsicCandidate and hooking it triggers SIGILL / stack corruption on ARM64.

    runCatching {
        val inSetBg = ThreadLocal.withInitial { false }
        FrostedTopBarBackgroundFingerprint.hookMethod(
            scopedHook(DexMethod("Landroid/view/View;->setBackground(Landroid/graphics/drawable/Drawable;)V").toMember()) {
                before { param ->
                    if (inSetBg.get() == true) return@before
                    val view = param.thisObject as? View ?: return@before
                    val drawable = param.args.getOrNull(0) as? Drawable
                    inSetBg.set(true)
                    try {
                        GlassTopBarPatch.setGlassBackground(view, drawable)
                    } finally {
                        inSetBg.set(false)
                    }
                    param.result = null
                }
            }
        )
    }

    setExtensionIsPatchIncluded(GlassTopBarPatch::class.java)
}
