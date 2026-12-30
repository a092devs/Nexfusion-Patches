package io.github.a092devs.nexfusion.morphe.music.misc.audiovideoswitch

import android.media.session.MediaSession
import android.view.View
import app.morphe.extension.music.patches.AutoSongVersionPatch
import app.morphe.extension.music.patches.EnableAudioVideoSwitchPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.createProxy
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.noTitleUnsortedPreferenceCategory
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook

private const val AUDIO_VIDEO_SWITCH_VIEW =
    "Lcom/google/android/apps/youtube/music/player/audiovideoswitcher/ui/AudioVideoSwitcherToggleView;"

private object AudioVideoToggleFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(definingClass = "this", returnType = "Z", parameters = listOf()),
        methodCall(parameters = listOf()),
        methodCall(returnType = "V"),
        string("Failed to update user last selected audio"),
    ),
)

private val AudioVideoCanSwitchMethod = findMethodDirect {
    AudioVideoToggleFingerprint.instructionMatches.first().instruction.methodRef!!
}

private val AudioVideoUnavailableMethod = findMethodDirect {
    val declaringDesc = "L${AudioVideoToggleFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        definingClass = declaringDesc,
        returnType = "V",
        parameters = listOf(),
        filters = listOf(resourceLiteral(ResourceType.STRING, "av_switch_video_unavailable")),
    )()
}

private object AudioVideoSwitchSetAvailableFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Z"),
    filters = listOf(
        methodCall(
            definingClass = AUDIO_VIDEO_SWITCH_VIEW,
            name = "setAlpha",
            parameters = listOf("F"),
            returnType = "V",
        ),
        fieldAccess(
            opcode = Opcode.IPUT_BOOLEAN,
            definingClass = AUDIO_VIDEO_SWITCH_VIEW,
            type = "Z",
        ),
    ),
)

private object AudioVideoSwitchIconTintFingerprint : Fingerprint(
    definingClass = AUDIO_VIDEO_SWITCH_VIEW,
    returnType = "Landroid/content/res/ColorStateList;",
    parameters = listOf("Z"),
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, definingClass = "this", type = "Z"),
    ),
)

private val AudioVideoSwitchAvailableField = findFieldDirect {
    AudioVideoSwitchIconTintFingerprint.instructionMatches.first().instruction.fieldRef!!
}

private val AccountPreferencesConstructorMethod = findMethodDirect {
    findMethod {
        matcher {
            name("<init>")
            returnType("V")
            paramTypes("android.content.SharedPreferences", "android.content.SharedPreferences")
        }
    }.firstOrNull { m ->
        m.declaredClass?.interfaces?.any { it.name == "android.content.SharedPreferences" } == true
    } ?: findMethod {
        matcher {
            name("<init>")
            returnType("V")
        }
    }.first { m ->
        m.declaredClass?.interfaces?.any { it.name == "android.content.SharedPreferences" } == true &&
            m.declaredClass?.methods?.any { it.name == "getBoolean" } == true
    }
}

val EnableAudioVideoSwitch = patch(
    name = "Enable audio/video switch",
    description = "Adds an option to switch between the song and the music video of a track without YouTube Music Premium.",
    use = false,
) {
    PreferenceScreen.PLAYER.addPreferences(
        noTitleUnsortedPreferenceCategory(
            SwitchPreference("morphe_music_enable_audio_video_switch", summary = true),
            ListPreference(
                key = "morphe_music_audio_video_search",
                titleKey = "morphe_music_background_audio_video_search_title",
            ),
            SwitchPreference("morphe_music_auto_song_version", summary = true),
        ),
    )

    runCatching {
        val canSwitch = ::AudioVideoCanSwitchMethod.method.apply { isAccessible = true }
        AudioVideoToggleFingerprint.hookMethod {
            before { param ->
                val dispatcher = param.thisObject ?: return@before
                val proxy = dispatcher.createProxy { impl ->
                    EnableAudioVideoSwitchPatch.SwitchAccess {
                        runCatching { canSwitch.invoke(impl.get()) as? Boolean ?: false }.getOrDefault(false)
                    }
                }
                if (EnableAudioVideoSwitchPatch.onSwitchClicked(proxy)) {
                    param.result = null
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM EnableAudioVideoSwitch: onSwitchClicked skipped" } }

    runCatching {
        ::AudioVideoUnavailableMethod.hookMethod {
            before { param ->
                val dispatcher = param.thisObject ?: return@before
                if (EnableAudioVideoSwitchPatch.onSwitchUnavailable(dispatcher)) {
                    param.result = null
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM EnableAudioVideoSwitch: onSwitchUnavailable skipped" } }

    runCatching {
        val toggleViewCls = classLoader.loadClass(
            "com.google.android.apps.youtube.music.player.audiovideoswitcher.ui.AudioVideoSwitcherToggleView"
        )
        toggleViewCls.getDeclaredMethod("onFinishInflate").hookMethod {
            before { param ->
                (param.thisObject as? View)?.let(EnableAudioVideoSwitchPatch::onSwitchViewInflated)
            }
        }

        val setAlphaMethod = View::class.java.getMethod("setAlpha", Float::class.javaPrimitiveType)
        AudioVideoSwitchSetAvailableFingerprint.hookMethod(
            scopedHook(setAlphaMethod) {
                before { param ->
                    val view = param.thisObject as? View ?: return@before
                    if (toggleViewCls.isInstance(view)) {
                        val alpha = param.args.getOrNull(0) as? Float ?: return@before
                        EnableAudioVideoSwitchPatch.setSwitchAlpha(view, alpha)
                        param.result = null
                    }
                }
            }
        )

        runCatching {
            val availableField = ::AudioVideoSwitchAvailableField.field.apply { isAccessible = true }
            AudioVideoSwitchIconTintFingerprint.hookMethod {
                before { param ->
                    val inst = param.thisObject ?: return@before
                    val cur = availableField.getBoolean(inst)
                    val updated = EnableAudioVideoSwitchPatch.isSwitchAvailable(cur)
                    if (updated != cur) {
                        availableField.setBoolean(inst, updated)
                    }
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM EnableAudioVideoSwitch: view hooks skipped" } }

    runCatching {
        val callbackClass = MediaSession.Callback::class.java
        listOf(
            "onPlay" to emptyArray<Class<*>>(),
            "onPause" to emptyArray<Class<*>>(),
            "onSeekTo" to arrayOf(Long::class.javaPrimitiveType!!),
        ).forEach { (name, params) ->
            callbackClass.getMethod(name, *params).hookMethod {
                before { EnableAudioVideoSwitchPatch.onTransportCommand() }
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM EnableAudioVideoSwitch: transport hooks skipped" } }

    runCatching {
        ::AccountPreferencesConstructorMethod.hookMethod {
            after { param ->
                val prefs = param.thisObject as? android.content.SharedPreferences ?: return@after
                AutoSongVersionPatch.setAccountPreferences(prefs)
            }
        }
    }.onFailure { PatcherLog.info(it) { "YTM EnableAudioVideoSwitch: account prefs skipped" } }
}
