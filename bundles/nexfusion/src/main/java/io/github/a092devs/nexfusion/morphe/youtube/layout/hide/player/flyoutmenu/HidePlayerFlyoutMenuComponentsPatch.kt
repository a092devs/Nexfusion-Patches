package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.player.flyoutmenu

import app.morphe.extension.youtube.patches.HidePlayerFlyoutMenuPatch
import app.morphe.extension.youtube.patches.components.PlayerFlyoutMenuComponentsFilter
import app.morphe.extension.youtube.settings.preference.HideAudioFlyoutMenuPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.node.hookTreeNodeResult
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.node.TreeNodeElementHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.proto.elementProtoParserHookPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

val HidePlayerFlyoutMenuComponents = patch(
    name = "Hide player flyout menu components",
    description = "Adds options to hide menu components that appear when pressing the gear icon in the video player.",
    use = false,
) {
    dependsOn(
        LithoFilter,
        PlayerTypeHook,
        elementProtoParserHookPatch,
        TreeNodeElementHook,
        VersionCheck,
    )

    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_hide_player_flyout",
            titleKey = "morphe_flyout_menu_screen_title",
            preferences = setOf(
                SwitchPreference("morphe_hide_player_flyout_additional_settings"),
                SwitchPreference("morphe_hide_player_flyout_ambient_mode"),
                SwitchPreference(
                    key = "morphe_hide_player_flyout_audio_track",
                    tag = HideAudioFlyoutMenuPreference::class.java,
                ),
                SwitchPreference(
                    key = "morphe_hide_player_flyout_audio_track_footer",
                    tag = HideAudioFlyoutMenuPreference::class.java,
                ),
                SwitchPreference("morphe_hide_player_flyout_captions"),
                SwitchPreference("morphe_hide_player_flyout_captions_footer"),
                SwitchPreference("morphe_hide_player_flyout_captions_header"),
                SwitchPreference("morphe_hide_player_flyout_help"),
                SwitchPreference("morphe_hide_player_flyout_listen_with_youtube_music"),
                SwitchPreference("morphe_hide_player_flyout_lock_screen"),
                SwitchPreference("morphe_hide_player_flyout_loop_video"),
                SwitchPreference("morphe_hide_player_flyout_on_the_go"),
                SwitchPreference("morphe_hide_player_flyout_quality"),
                SwitchPreference("morphe_hide_player_flyout_quality_footer"),
                SwitchPreference("morphe_hide_player_flyout_quality_header"),
                SwitchPreference("morphe_hide_player_flyout_sleep_timer"),
                SwitchPreference("morphe_hide_player_flyout_speed"),
                SwitchPreference("morphe_hide_player_flyout_stable_volume"),
                SwitchPreference("morphe_hide_player_flyout_watch_in_vr"),
            ),
        )
    )

    PreferenceScreen.SHORTS.addPreferences(
        SwitchPreference(
            key = "morphe_hide_shorts_flyout_audio_track",
            titleKey = "morphe_hide_player_flyout_audio_track_title",
            tag = HideAudioFlyoutMenuPreference::class.java,
        ),
        SwitchPreference(
            key = "morphe_hide_shorts_flyout_captions",
            titleKey = "morphe_hide_player_flyout_captions_title",
        ),
    )

    addLithoFilter(PlayerFlyoutMenuComponentsFilter())
    hookElement(HidePlayerFlyoutMenuPatch::hideNativeBottomSheetHeader)
    hookTreeNodeResult(HidePlayerFlyoutMenuPatch::hideNativeBottomSheetFooter)
    hookElement(HidePlayerFlyoutMenuPatch::hideOnTheGoItem)
}
