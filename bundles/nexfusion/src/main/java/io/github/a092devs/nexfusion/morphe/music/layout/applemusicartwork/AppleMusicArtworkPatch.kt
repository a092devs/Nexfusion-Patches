package io.github.a092devs.nexfusion.morphe.music.layout.applemusicartwork

import android.widget.ImageView
import app.morphe.extension.music.patches.animatedartwork.AnimatedArtworkPatch
import app.morphe.extension.shared.Logger
import app.morphe.extension.shared.ResourceType as ExtResourceType
import app.morphe.extension.shared.ResourceUtils
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.music.misc.mediasession.MediaSessionHook
import io.github.a092devs.nexfusion.morphe.music.misc.mediasession.setMetadataHooks
import io.github.a092devs.nexfusion.morphe.music.misc.mediasession.setPlaybackStateHooks
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.screenInfoPreferenceCategory
import io.github.a092devs.nexfusion.patch

private const val AUTO_CROP_IMAGE_VIEW_CLASS_TYPE =
    "Lcom/google/android/apps/youtube/music/ui/image/AutoCropImageView;"

internal object PlayerThumbnailFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "player_thumbnail"),
        checkCast(AUTO_CROP_IMAGE_VIEW_CLASS_TYPE),
        fieldAccess(opcode = Opcode.IPUT_OBJECT, type = AUTO_CROP_IMAGE_VIEW_CLASS_TYPE)
    )
)

internal val playerThumbnailField = findFieldDirect {
    PlayerThumbnailFingerprint.instructionMatches.last().instruction.fieldRef!!
}

val AppleMusicArtwork = patch(
    name = "Apple Music animated artwork",
    description = "Adds an option to show the animated album artwork of Apple Music in the player.",
    use = false,
) {
    dependsOn(
        SettingsHook,
        MediaSessionHook,
    )

    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_music_animated_artwork_screen",
            sorting = PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = setOf(
                io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory(
                    key = "morphe_music_animated_artwork_sources_category",
                    sorting = PreferenceScreenPreference.Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_music_apple_music_artwork", summary = true),
                        SwitchPreference("morphe_music_spotify_canvas", summary = true),
                        NonInteractivePreference(
                            key = "morphe_music_animated_artwork_spotify_token",
                            tag = app.morphe.extension.music.settings.preference.SpotifyTokenPreference::class.java,
                            selectable = true,
                            dependency = "morphe_music_spotify_canvas"
                        ),
                        SwitchPreference("morphe_music_yandex_music_video_shot", summary = true),
                        NonInteractivePreference(
                            key = "morphe_music_artwork_background_brightness",
                            summaryKey = null,
                            tag = app.morphe.extension.shared.settings.preference.SeekBarPreference::class.java,
                            selectable = true
                        ),
                        ListPreference("morphe_music_animated_artwork_priority"),
                    )
                ),
                io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory(
                    key = "morphe_music_animated_artwork_fullscreen_category",
                    sorting = PreferenceScreenPreference.Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_music_fullscreen_exclude_apple_artwork", summary = true),
                    )
                ),
                screenInfoPreferenceCategory(
                    key = "morphe_music_animated_artwork_about_category",
                    preferences = setOf(
                        NonInteractivePreference(
                            key = "morphe_music_animated_artwork_about",
                            titleKey = null,
                            summaryKey = "morphe_music_animated_artwork_about_summary",
                            selectable = false
                        )
                    )
                )
            )
        )
    )

    try {
        val thumbField = ::playerThumbnailField.field.apply { isAccessible = true }

        PlayerThumbnailFingerprint.hookMethod {
            after { param ->
                (thumbField.get(param.thisObject) as? ImageView)?.let {
                    AnimatedArtworkPatch.setPlayerThumbnail(it)
                }
            }
        }
    } catch (t: Throwable) {
        Logger.printException({ "AnimatedArtwork: PlayerThumbnail hook failed" }, t)
    }

    setMetadataHooks.add { AnimatedArtworkPatch.onSetMetadata(it) }
    setPlaybackStateHooks.add { AnimatedArtworkPatch.onSetPlaybackState(it) }
}
