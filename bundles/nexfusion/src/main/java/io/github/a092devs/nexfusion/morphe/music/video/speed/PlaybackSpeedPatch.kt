package io.github.a092devs.nexfusion.morphe.music.video.speed

import android.widget.ImageView
import app.morphe.extension.music.patches.PlaybackSpeedMenuPatch
import app.morphe.extension.music.patches.PlaybackSpeedPatch as ExtPlaybackSpeed
import app.morphe.extension.shared.Logger
import app.morphe.extension.shared.patches.ExoPlayerInterface
import io.github.a092devs.nexfusion.createProxy
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.playermenu.MenuItemFingerprint
import io.github.a092devs.nexfusion.morphe.music.misc.playermenu.PlayerMenuAppItemsFingerprint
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

private object MenuItemSetIconFingerprint : Fingerprint(
    classFingerprint = MenuItemFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(smali = "Landroid/widget/ImageView;->setImageResource(I)V"),
        methodCall(
            smali = "Landroid/widget/ImageView;->setImageDrawable(Landroid/graphics/drawable/Drawable;)V",
            location = MatchAfterWithin(5)
        )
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
        Logger.printException({ "PlaybackSpeed: ExoPlayer hook failed" }, it)
    }

    addPlayerMenuItem(
        PlaybackSpeedMenuPatch::getPlaybackSpeedMenuItem,
        PlaybackSpeedMenuPatch::addPlaybackSpeedMenuItem,
        PlaybackSpeedMenuPatch::onMenuItemClick,
    )

    runCatching {
        val menuItemAppCls = PlayerMenuAppItemsFingerprint.method.returnType.let {
            // Try to infer from the MenuItemSetIconFingerprint class fields if needed; List<?> return type means we check non-primitive Object fields.
            it
        }
        val targetClass = MenuItemSetIconFingerprint.method.declaringClass
        val imageViewField = targetClass.declaredFields.firstOrNull {
            !Modifier.isStatic(it.modifiers) && ImageView::class.java.isAssignableFrom(it.type)
        }?.apply { isAccessible = true }
        val itemField = targetClass.declaredFields.firstOrNull {
            !Modifier.isStatic(it.modifiers) &&
                !it.type.isPrimitive &&
                it.type != Any::class.java &&
                !ImageView::class.java.isAssignableFrom(it.type) &&
                !android.view.View::class.java.isAssignableFrom(it.type) &&
                it.type.name.startsWith("com.google.protos") || it.type.name.length <= 8
        }?.apply { isAccessible = true }

        MenuItemSetIconFingerprint.hookMethod {
            after { param ->
                val icon = imageViewField?.get(param.thisObject) as? ImageView ?: return@after
                val item = itemField?.get(param.thisObject)
                PlaybackSpeedMenuPatch.setMenuItemIcon(item, icon)
            }
        }
    }.onFailure {
        Logger.printException({ "PlaybackSpeed: MenuItemSetIcon hook failed" }, it)
    }

    runCatching {
        PlaybackSpeedButtonClickFingerprint.hookMethod {
            before { param ->
                if (PlaybackSpeedMenuPatch.showPlaybackSpeedSheet()) {
                    param.result = null
                }
            }
        }
    }.onFailure {
        Logger.printException({ "PlaybackSpeed: ButtonClick hook failed" }, it)
    }
}
