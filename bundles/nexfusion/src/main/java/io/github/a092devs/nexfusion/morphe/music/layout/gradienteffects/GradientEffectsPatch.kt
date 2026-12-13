/*
 * Copyright 2026 Morphe / NexFusion contributors
 * https://github.com/MorpheApp/morphe-patches/pull/6074
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package io.github.a092devs.nexfusion.morphe.music.layout.gradienteffects

import android.view.View
import app.morphe.extension.music.patches.GradientEffectsPatch as ExtensionGradientEffectsPatch
import app.morphe.extension.music.patches.components.GradientEffectsFilter
import app.morphe.extension.shared.ResourceType as ExtResourceType
import app.morphe.extension.shared.ResourceUtils
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XC_MethodHook.MethodHookParam
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.music.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference.Sorting
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch

internal object MiniPlayerConstructorFingerprint : Fingerprint(
    name = "<init>",
    filters = listOf(
        resourceLiteral(ResourceType.ID, "mini_player_play_pause_replay_button"),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            name = "findViewById",
            location = MatchAfterWithin(5),
        ),
        string("sharedToggleMenuItemMutations"),
    ),
)

internal object PlayerBackgroundGradientFingerprint : Fingerprint(
    classFingerprint = MiniPlayerConstructorFingerprint,
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("I", "I", "J"),
    filters = listOf(
        opcode(Opcode.FILLED_NEW_ARRAY),
        methodCall(smali = "Landroid/widget/ImageView;->setImageTintList(Landroid/content/res/ColorStateList;)V"),
        methodCall(smali = "Landroid/graphics/drawable/ColorDrawable;-><init>(I)V"),
    ),
)

internal object PlayerBottomSheetColorFingerprint : Fingerprint(
    classFingerprint = MiniPlayerConstructorFingerprint,
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
    returnType = "I",
    parameters = listOf("L"),
    filters = listOf(
        resourceLiteral(ResourceType.ATTR, "ytBaseBackground"),
    ),
)

internal object PlayerBottomSheetColorStaticFingerprint : Fingerprint(
    classFingerprint = MiniPlayerConstructorFingerprint,
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "I",
    parameters = listOf("L"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT),
        fieldAccess(opcode = Opcode.IGET, location = MatchAfterImmediately()),
        opcode(Opcode.RETURN, location = MatchAfterImmediately()),
    ),
)

internal object HomeTabBackdropFingerprint : Fingerprint(
    name = "onCreateView",
    filters = listOf(
        resourceLiteral(ResourceType.ID, "background_image_container"),
        methodCall(
            name = "findViewById",
            location = MatchAfterImmediately(),
        ),
        opcode(
            opcode = Opcode.MOVE_RESULT_OBJECT,
            location = MatchAfterImmediately(),
        ),
        opcode(
            opcode = Opcode.CHECK_CAST,
            location = MatchAfterWithin(3),
        ),
    ),
)

val GradientEffects = patch(
    name = "Gradient effects",
    description = "Adds options to disable gradient background effects in the player, Home tab, and playlist or album headers.",
    use = false,
) {
    dependsOn(
        SettingsHook,
        LithoFilter,
    )

    PreferenceScreen.GENERAL.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_music_gradient_effects_screen",
            sorting = Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_music_disable_player_background_gradient", summary = true),
                SwitchPreference("morphe_music_disable_home_tab_gradient", summary = true),
                SwitchPreference("morphe_music_disable_header_gradient", summary = true),
            ),
        ),
    )

    addLithoFilter(GradientEffectsFilter())

    runCatching {
        PlayerBackgroundGradientFingerprint.memberOrNull?.let { method ->
            XposedBridge.hookMethod(method, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (ExtensionGradientEffectsPatch.disablePlayerBackgroundGradient()) {
                        val color = ExtensionGradientEffectsPatch.getPlayerBackgroundColor()
                        if (param.args.size >= 2) {
                            param.args[0] = color
                            param.args[1] = color
                        }
                    }
                }
            })
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion Music: PlayerBackgroundGradient hook skipped" } }

    runCatching {
        val bottomSheetColorMethod = runCatching {
            PlayerBottomSheetColorStaticFingerprint.memberOrNull
        }.getOrNull() ?: runCatching {
            PlayerBottomSheetColorFingerprint.memberOrNull
        }.getOrNull()

        bottomSheetColorMethod?.let { method ->
            XposedBridge.hookMethod(method, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (ExtensionGradientEffectsPatch.disablePlayerBackgroundGradient()) {
                        param.result = ExtensionGradientEffectsPatch.getPlayerBackgroundColor()
                    }
                }
            })
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion Music: PlayerBottomSheetColor hook skipped" } }

    runCatching {
        HomeTabBackdropFingerprint.memberOrNull?.let { method ->
            val containerId = ResourceUtils.getIdentifier(ExtResourceType.ID, "background_image_container")
            if (containerId != 0) {
                XposedBridge.hookMethod(method, object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val root = param.result as? View ?: return
                        val backdrop = root.findViewById<View>(containerId) ?: return
                        ExtensionGradientEffectsPatch.hideHomeBackdrop(backdrop)
                    }
                })
            }
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion Music: HomeTabBackdrop hook skipped" } }
}
