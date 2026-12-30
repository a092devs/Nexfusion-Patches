package io.github.a092devs.nexfusion.morphe.music.layout.applemusicartwork

import android.content.Context
import android.content.res.Resources
import android.content.res.TypedArray
import android.util.AttributeSet
import android.widget.ImageView
import app.morphe.extension.music.patches.animatedartwork.AnimatedArtworkAboutPreference
import app.morphe.extension.music.patches.animatedartwork.AnimatedArtworkPatch
import app.morphe.extension.shared.Logger
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.methodCall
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
import io.github.a092devs.nexfusion.scopedHook

private const val AUTO_CROP_IMAGE_VIEW_CLASS_TYPE =
    "Lcom/google/android/apps/youtube/music/ui/image/AutoCropImageView;"
private const val WATCH_WHILE_LAYOUT_CLASS =
    "Lcom/google/android/apps/youtube/music/watchpage/ui/WatchWhileLayout;"
private const val TYPED_ARRAY_CLASS = "Landroid/content/res/TypedArray;"
private const val RESOURCES_CLASS = "Landroid/content/res/Resources;"

internal object PlayerThumbnailFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "player_thumbnail"),
        checkCast(AUTO_CROP_IMAGE_VIEW_CLASS_TYPE),
        fieldAccess(opcode = Opcode.IPUT_OBJECT, type = AUTO_CROP_IMAGE_VIEW_CLASS_TYPE)
    )
)

internal object WatchWhileLayoutConstructorFingerprint : Fingerprint(
    definingClass = WATCH_WHILE_LAYOUT_CLASS,
    name = "<init>",
    parameters = listOf("Landroid/content/Context;", "Landroid/util/AttributeSet;"),
    filters = listOf(
        methodCall(
            definingClass = "Landroid/content/Context;",
            name = "obtainStyledAttributes"
        ),
        methodCall(
            definingClass = TYPED_ARRAY_CLASS,
            name = "getDimensionPixelSize"
        )
    )
)

internal object SwipeableThumbnailAdapterConstructorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    filters = listOf(
        resourceLiteral(ResourceType.DIMEN, "watch_fragment_corner_radius_maximized_large"),
        methodCall(
            definingClass = RESOURCES_CLASS,
            name = "getDimensionPixelSize",
            location = MatchAfterWithin(5)
        )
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
                NonInteractivePreference(
                    key = "morphe_music_artwork_background_brightness",
                    summaryKey = null,
                    tag = app.morphe.extension.shared.settings.preference.SeekBarPreference::class.java,
                    selectable = true
                ),
                SwitchPreference("morphe_music_glass_action_buttons", titleKey = "morphe_action_buttons_screen_title", summary = true),
                SwitchPreference("morphe_music_artwork_background_hide_bottom_gradient", summary = true),
                SwitchPreference("morphe_music_sharp_album_art_corners", summary = true),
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
                        ListPreference("morphe_music_animated_artwork_priority"),
                    )
                ),
                io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceCategory(
                    key = "morphe_music_animated_artwork_fullscreen_category",
                    sorting = PreferenceScreenPreference.Sorting.UNSORTED,
                    preferences = setOf(
                        SwitchPreference("morphe_music_fullscreen_animated_player", summary = true),
                        SwitchPreference("morphe_music_fullscreen_exclude_apple_artwork", summary = true),
                        SwitchPreference("morphe_music_fullscreen_hide_status_bar", summary = true),
                    )
                ),
                screenInfoPreferenceCategory(
                    key = "morphe_music_animated_artwork_about_category",
                    preferences = setOf(
                        NonInteractivePreference(
                            key = "morphe_music_animated_artwork_about",
                            titleKey = null,
                            tag = AnimatedArtworkAboutPreference::class.java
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
        PatcherLog.state { "YTMusic: AnimatedArtwork PlayerThumbnail hooked -> ${thumbField.declaringClass.name}#${thumbField.name}" }
    } catch (t: Throwable) {
        PatcherLog.error(t) { "YTMusic: AnimatedArtwork PlayerThumbnail hook failed" }
        Logger.printInfo { "AnimatedArtwork: PlayerThumbnail hook failed" + ": " + t.message }
    }

    val inGetDim = ThreadLocal<Boolean>()

    runCatching {
        val typedArrayGetDim = TypedArray::class.java.getDeclaredMethod(
            "getDimensionPixelSize",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType
        )
        WatchWhileLayoutConstructorFingerprint.hookMethod(
            scopedHook(typedArrayGetDim) {
                before { param ->
                    if (inGetDim.get() == true) return@before
                    val arr = param.thisObject as? TypedArray ?: return@before
                    val idx = param.args.getOrNull(0) as? Int ?: return@before
                    val defVal = param.args.getOrNull(1) as? Int ?: return@before
                    inGetDim.set(true)
                    try {
                        param.result = AnimatedArtworkPatch.getDimensionPixelSize(arr, idx, defVal)
                    } finally {
                        inGetDim.remove()
                    }
                }
            }
        )
    }.onFailure { PatcherLog.error(it) { "YTMusic: WatchWhileLayout getDimensionPixelSize hook failed" } }

    runCatching {
        val resGetDim = Resources::class.java.getDeclaredMethod(
            "getDimensionPixelSize",
            Int::class.javaPrimitiveType
        )
        SwipeableThumbnailAdapterConstructorFingerprint.hookMethod(
            scopedHook(resGetDim) {
                before { param ->
                    if (inGetDim.get() == true) return@before
                    val res = param.thisObject as? Resources ?: return@before
                    val id = param.args.getOrNull(0) as? Int ?: return@before
                    inGetDim.set(true)
                    try {
                        param.result = AnimatedArtworkPatch.getDimensionPixelSize(res, id)
                    } finally {
                        inGetDim.remove()
                    }
                }
            }
        )
    }.onFailure { PatcherLog.error(it) { "YTMusic: SwipeableThumbnailAdapter getDimensionPixelSize hook failed" } }

    setMetadataHooks.add { AnimatedArtworkPatch.onSetMetadata(it) }
    setPlaybackStateHooks.add { AnimatedArtworkPatch.onSetPlaybackState(it) }
}
