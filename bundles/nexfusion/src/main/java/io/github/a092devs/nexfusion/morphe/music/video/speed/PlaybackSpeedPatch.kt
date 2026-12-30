package io.github.a092devs.nexfusion.morphe.music.video.speed

import app.morphe.extension.music.patches.PlaybackSpeedMenuPatch
import app.morphe.extension.music.patches.PlaybackSpeedPatch as ExtPlaybackSpeed
import app.morphe.extension.shared.Logger
import app.morphe.extension.shared.patches.ExoPlayerInterface
import io.github.a092devs.nexfusion.createProxy
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.music.misc.playermenu.addMenuItemIconHook
import io.github.a092devs.nexfusion.morphe.music.misc.playermenu.addPlayerMenuItem
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.videoinformation.playbackParametersSetterFingerprint
import io.github.a092devs.nexfusion.new
import io.github.a092devs.nexfusion.patch
import java.lang.reflect.Modifier
import java.util.Collections
import java.util.WeakHashMap

private object PlaybackSpeedButtonClickFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        resourceLiteral(ResourceType.STRING, "varispeed_unavailable_message")
    )
)

val PlaybackSpeed = patch(
    name = "Playback speed",
    description = "Adds options to change the playback speed and pitch of tracks.",
    use = false,
) {
    dependsOn(
        SettingsHook,
    )

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_playback_speed_enabled", summary = true),
    )

    val playerProxies = Collections.synchronizedMap(WeakHashMap<Any, ExoPlayerInterface>())

    runCatching {
        val exoPlayerClass =
            classLoader.loadClass(::playbackParametersSetterFingerprint.dexMethod.className)
        val setPlaybackParametersMethod = ::playbackParametersSetterFingerprint.method
        val playbackParametersClass =
            classLoader.loadClass(::playbackParametersSetterFingerprint.dexMethod.paramTypeNames[0])

        val floatFields = playbackParametersClass.declaredFields.filter { it.type == Float::class.java }
        val speedField = floatFields[0].apply { isAccessible = true }
        val pitchField = floatFields[1].apply { isAccessible = true }

        ::playbackParametersSetterFingerprint.hookMethod {
            before { param ->
                val instance = param.thisObject ?: return@before
                val player = playerProxies[instance] ?: return@before
                val speed = speedField.getFloat(param.args[0])
                val pitch = pitchField.getFloat(param.args[0])
                val overridden = ExtPlaybackSpeed.overridePlaybackParameters(player, speed, pitch)
                if (overridden != null) {
                    param.args[0] = playbackParametersClass.new(overridden[0], overridden[1])
                }
            }
        }

        exoPlayerClass.constructors.forEach { ctor ->
            ctor.hookMethod {
                before { param ->
                    val instance = param.thisObject ?: return@before
                    val proxy = instance.createProxy { impl ->
                        ExoPlayerInterface { speed, pitch ->
                            setPlaybackParametersMethod(
                                impl.get(),
                                playbackParametersClass.new(speed, pitch)
                            )
                        }
                    }
                    playerProxies[instance] = proxy
                    ExtPlaybackSpeed.initializeExoPlayer(proxy)
                }
            }
        }
    }.onFailure {
        Logger.printInfo { "PlaybackSpeed: ExoPlayer hook failed" + ": " + it.message }
    }

    addPlayerMenuItem(
        PlaybackSpeedMenuPatch::getPlaybackSpeedMenuItem,
        { list, item -> list + item },
        PlaybackSpeedMenuPatch::onMenuItemClick,
    )

    addMenuItemIconHook(PlaybackSpeedMenuPatch::setMenuItemIcon)

    runCatching {
        PlaybackSpeedButtonClickFingerprint.hookMethod {
            before { param ->
                if (PlaybackSpeedMenuPatch.showPlaybackSpeedSheet()) {
                    param.result = null
                }
            }
        }
    }.onFailure {
        Logger.printInfo { "PlaybackSpeed: ButtonClick hook failed" + ": " + it.message }
    }
}
