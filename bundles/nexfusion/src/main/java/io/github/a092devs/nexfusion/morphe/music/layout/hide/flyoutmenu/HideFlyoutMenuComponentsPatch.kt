package io.github.a092devs.nexfusion.morphe.music.layout.hide.flyoutmenu

import android.view.View
import app.morphe.extension.music.patches.HideFlyoutMenuComponentsPatch as ExtHideFlyout
import app.morphe.extension.music.patches.components.PlayerFlyoutMenuComponentsFilter
import app.morphe.extension.shared.Logger
import app.morphe.extension.shared.ResourceType as ExtResourceType
import app.morphe.extension.shared.ResourceUtils
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.music.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

internal object EndButtonsContainerFingerprint : Fingerprint(
    filters = listOf(
        resourceLiteral(ResourceType.ID, "end_buttons_container"),
    ),
)

private object MenuItemFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        string("toggleMenuItemMutations"),
        fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Landroid/widget/FrameLayout;"),
    ),
)

private object MenuItemIconFingerprint : Fingerprint(
    classFingerprint = MenuItemFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(smali = "Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V"),
        fieldAccess(definingClass = "this", opcode = Opcode.IGET_OBJECT),
        methodCall(opcode = Opcode.INVOKE_STATIC, location = MatchAfterImmediately()),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
        fieldAccess(type = "I", opcode = Opcode.IGET, location = MatchAfterImmediately()),
        methodCall(opcode = Opcode.INVOKE_STATIC, parameters = listOf("I"), location = MatchAfterImmediately()),
        methodCall(smali = "Landroid/widget/ImageView;->setImageResource(I)V"),
    ),
)

private val menuItemRendererFieldRef = io.github.a092devs.nexfusion.morphe.findFieldDirect {
    MenuItemIconFingerprint.instructionMatches[1].instruction.fieldRef!!
}

private val menuItemIconMethodRef = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    MenuItemIconFingerprint.instructionMatches[2].instruction.methodRef!!
}

private val menuItemIconTypeFieldRef = io.github.a092devs.nexfusion.morphe.findFieldDirect {
    MenuItemIconFingerprint.instructionMatches[4].instruction.fieldRef!!
}

private val menuItemIconTypeEnumMethodRef = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    MenuItemIconFingerprint.instructionMatches[5].instruction.methodRef!!
}

val HideFlyoutMenuComponents = patch(
    name = "Hide flyout menu components",
    description = "Adds options to hide individual items from the player and queue flyout menus.",
    use = false,
) {
    dependsOn(LithoFilter)

    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_music_hide_flyout_menu_components_screen",
            titleKey = "morphe_flyout_menu_screen_title",
            preferences = setOf(
                SwitchPreference("morphe_music_hide_flyout_menu_3_column_component"),
                SwitchPreference("morphe_music_hide_flyout_menu_like_dislike", titleKey = "morphe_hide_like_dislike_buttons_title"),
                SwitchPreference("morphe_music_hide_flyout_menu_taste_match"),
                SwitchPreference("morphe_music_hide_flyout_menu_captions"),
                SwitchPreference("morphe_music_hide_flyout_menu_dont_recommend_artist"),
                SwitchPreference("morphe_music_hide_flyout_menu_download"),
                SwitchPreference("morphe_music_hide_flyout_menu_help"),
                SwitchPreference("morphe_music_hide_flyout_menu_mark_episode_as_played"),
                SwitchPreference("morphe_music_hide_flyout_menu_not_interested"),
                SwitchPreference("morphe_music_hide_flyout_menu_quality"),
                SwitchPreference("morphe_music_hide_flyout_menu_report"),
                SwitchPreference("morphe_music_hide_flyout_menu_share"),
                SwitchPreference("morphe_music_hide_flyout_menu_stats_for_nerds"),
                SwitchPreference("morphe_music_hide_flyout_menu_subscribe"),
                io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory(
                    key = "morphe_music_hide_flyout_menu_playback_category",
                    titleKey = "morphe_settings_group_playback_title",
                    sorting = PreferenceScreenPreference.Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_music_hide_flyout_menu_add_to_queue"),
                        SwitchPreference("morphe_music_hide_flyout_menu_play_next"),
                        SwitchPreference("morphe_music_hide_flyout_menu_shuffle_play"),
                        SwitchPreference("morphe_music_hide_flyout_menu_start_radio"),
                        SwitchPreference("morphe_music_hide_flyout_menu_dismiss_queue"),
                        SwitchPreference("morphe_music_hide_flyout_menu_sleep_timer"),
                    )
                ),
                io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory(
                    key = "morphe_music_hide_flyout_menu_library_category",
                    sorting = PreferenceScreenPreference.Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_music_hide_flyout_menu_add_to_listen_later"),
                        SwitchPreference("morphe_music_hide_flyout_menu_save_to_playlist"),
                        SwitchPreference("morphe_music_hide_flyout_menu_save_episode_for_later_save_to_library"),
                        SwitchPreference("morphe_music_hide_flyout_menu_remove_from_library"),
                        SwitchPreference("morphe_music_hide_flyout_menu_remove_from_playlist"),
                        SwitchPreference("morphe_music_hide_flyout_menu_edit_playlist"),
                        SwitchPreference("morphe_music_hide_flyout_menu_delete_playlist"),
                        SwitchPreference("morphe_music_hide_flyout_menu_pin_to_speed_dial"),
                        SwitchPreference("morphe_music_hide_flyout_menu_unpin_from_speed_dial"),
                    )
                ),
                io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory(
                    key = "morphe_music_hide_flyout_menu_go_to_category",
                    sorting = PreferenceScreenPreference.Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_music_hide_flyout_menu_go_to_album"),
                        SwitchPreference("morphe_music_hide_flyout_menu_go_to_artist"),
                        SwitchPreference("morphe_music_hide_flyout_menu_go_to_episode"),
                        SwitchPreference("morphe_music_hide_flyout_menu_go_to_podcast"),
                        SwitchPreference("morphe_music_hide_flyout_menu_view_song_credit"),
                    )
                ),
            ),
        )
    )

    runCatching {
        val findViewById = View::class.java.getMethod("findViewById", Int::class.javaPrimitiveType)
        val endButtonsId = ResourceUtils.getIdentifier(ExtResourceType.ID, "end_buttons_container")
        if (endButtonsId != 0) {
            EndButtonsContainerFingerprint.hookMethod(
                scopedHook(findViewById) {
                    after { param ->
                        if (innerDepth == 0 && (param.args[0] as? Int) == endButtonsId) {
                            (param.result as? View)?.let { ExtHideFlyout.hideLikeDislikeContainer(it) }
                        }
                    }
                },
            )
        }
    }.onFailure {
        Logger.printInfo { "HideFlyoutMenuComponents: EndButtonsContainer hook failed" + ": " + it.message }
    }

    try {
        val menuItemRendererField = ::menuItemRendererFieldRef.field.apply { isAccessible = true }
        val iconMethod = ::menuItemIconMethodRef.method.apply { isAccessible = true }
        val iconTypeField = ::menuItemIconTypeFieldRef.field.apply { isAccessible = true }
        val iconTypeEnumMethod = ::menuItemIconTypeEnumMethodRef.method.apply { isAccessible = true }

        MenuItemFingerprint.hookMethod {
            before { param ->
                val renderer = menuItemRendererField.get(param.thisObject) ?: return@before
                val icon = iconMethod.invoke(null, renderer) ?: return@before
                val iconType = iconTypeField.getInt(icon)
                val iconEnum = iconTypeEnumMethod.invoke(null, iconType) as? Enum<*> ?: return@before
                if (ExtHideFlyout.hideComponents(iconEnum)) {
                    param.result = null
                }
            }
        }
    } catch (t: Throwable) {
        Logger.printInfo { "HideFlyoutMenuComponents: MenuItem hook failed" + ": " + t.message }
    }

    addLithoFilter(PlayerFlyoutMenuComponentsFilter())
}
