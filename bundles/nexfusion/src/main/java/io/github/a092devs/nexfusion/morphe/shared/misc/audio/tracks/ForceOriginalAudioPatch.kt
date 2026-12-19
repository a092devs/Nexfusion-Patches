package io.github.a092devs.nexfusion.morphe.shared.misc.audio.tracks

import app.morphe.extension.shared.patches.ForceOriginalAudioPatch
import app.morphe.extension.shared.settings.preference.ForceOriginalAudioSwitchPreference
import io.github.a092devs.nexfusion.PatchExecutor
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.BasePreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.patch
import java.lang.reflect.Field
import java.lang.reflect.Method

/**
 * Patch shared with YouTube and YT Music.
 */
internal fun forceOriginalAudioPatch(
    block: PatchExecutor.() -> Unit = {},
    executeBlock: PatchExecutor.() -> Unit = {},
    fixUseLocalizedAudioTrackFlag: PatchExecutor.() -> Boolean,
    fixVideoFormatsMaxFrameRateFlag: PatchExecutor.() -> Boolean = { false },
    forcedServerAdaptiveStreaming: PatchExecutor.() -> Boolean,
    shortsQualityMenuController: Boolean = false,
    mainActivityOnCreateFingerprint: Fingerprint,
    subclassExtensionClassDescriptor: String,
    preferenceScreen: BasePreferenceScreen.Screen
) = patch(
    name = "Force original audio",
    description = "Adds an option to always use the original audio track.",
) {
    block()

    preferenceScreen.addPreferences(
        SwitchPreference(
            key = "morphe_force_original_audio",
            tag = ForceOriginalAudioSwitchPreference::class.java
        )
    )

    val getFormatStreamModelGetter = ::getFormatStreamModelGetter.dexMethodList
    val getIsDefaultAudioTrackFingerprint = getFormatStreamModelGetter[0]
    val getAudioTrackIdFingerprint = getFormatStreamModelGetter[1]
    val getAudioTrackDisplayNameFingerprint = getFormatStreamModelGetter[2]

    getIsDefaultAudioTrackFingerprint.hookMethod {
        val getAudioTrackIdMethod = getAudioTrackIdFingerprint.toMethod()
        val getAudioTrackDisplayNameMethod = getAudioTrackDisplayNameFingerprint.toMethod()
        after {
            it.result = ForceOriginalAudioPatch.isDefaultAudioStream(
                it.result as Boolean,
                getAudioTrackIdMethod(it.thisObject) as String?,
                getAudioTrackDisplayNameMethod(it.thisObject) as String?
            )
        }
    }

    // Disable feature flag that ignores the default track flag
    // and instead overrides to the user region language.
    if (fixUseLocalizedAudioTrackFlag()) {
        insertLiteralOverride(
            AUDIO_STREAM_IGNORE_DEFAULT_FEATURE_FLAG,
            ForceOriginalAudioPatch::ignoreDefaultAudioStream
        )
    }

    if (fixVideoFormatsMaxFrameRateFlag()) {
        insertLiteralOverride(
            45673827L,
            ForceOriginalAudioPatch::disableVideoFormatsMaxFrameRate
        )
    }

    runCatching {
        val extClassName = subclassExtensionClassDescriptor
            .removePrefix("L")
            .removeSuffix(";")
            .replace('/', '.')
        val setEnabledMethod = classLoader.loadClass(extClassName).getMethod("setEnabled")
        mainActivityOnCreateFingerprint.hookMethod {
            before {
                setEnabledMethod.invoke(null)
            }
        }
    }.onFailure { PatcherLog.info(it) { "ForceOriginalAudio: setEnabled hook failed" } }

    // If there is no feature flag, the SABR protocol parameter (proto buffer) must be overridden:
    // https://github.com/LuanRT/googlevideo/commit/173a2b0717c19c922e5fb53b170640a9c9d58819
    if (forcedServerAdaptiveStreaming()) {
        runCatching {
            val idField = ::audioTrackRecordIdFieldDirect.field.apply { isAccessible = true }
            val displayNameField = ::audioTrackRecordDisplayNameFieldDirect.field.apply { isAccessible = true }
            val isDefaultField = ::audioTrackRecordIsDefaultFieldDirect.field.apply { isAccessible = true }

            val setAudioTrackDexMethod = ::setAudioTrackMethodDirect.dexMethod
            val setAudioTrackMethod = ::setAudioTrackMethodDirect.method.apply { isAccessible = true }
            val playerControllerDexType = "L${setAudioTrackDexMethod.className.replace('.', '/')};"
            val playerControllerClass = classLoader.loadClass(setAudioTrackDexMethod.className)

            val audioTrackRecordArrayDexField = ::audioTrackRecordArrayFieldDirect.dexField
            val audioTrackRecordArrayField = ::audioTrackRecordArrayFieldDirect.field.apply { isAccessible = true }
            val audioVideoFormatDexType = "L${audioTrackRecordArrayDexField.declaredClassName.replace('.', '/')};"

            val setVideoQualityListFp = getSetVideoQualityListFingerprint(audioVideoFormatDexType)
            val qualityMenuDexMethod = setVideoQualityListFp.dexMethod
            val qualityMenuClass = classLoader.loadClass(qualityMenuDexMethod.className)
            val qualityMenuDexType = "L${qualityMenuDexMethod.className.replace('.', '/')};"
            val playerControllerField = qualityMenuClass.declaredFields
                .single { it.type == playerControllerClass }
                .apply { isAccessible = true }

            var shortsQualityMenuClass: Class<*>? = null
            var shortsIsShortsPlayerMethod: Method? = null
            var shortsPlayerControllerField: Field? = null
            if (shortsQualityMenuController) {
                runCatching {
                    val shortsFp = getShortsQualityMenuControllerFingerprint(
                        qualityMenuControllerClass = qualityMenuDexType,
                        playerControllerClass = playerControllerDexType
                    )
                    val shortsClassName = shortsFp.dexMethod.className
                    val shortsDexType = "L${shortsClassName.replace('.', '/')};"
                    val shortsClazz = classLoader.loadClass(shortsClassName)
                    shortsQualityMenuClass = shortsClazz
                    shortsIsShortsPlayerMethod = getShortsQualityMenuControllerIsShortsPlayerFingerprint(shortsDexType)
                        .dexMethod.toMethod().apply { isAccessible = true }
                    shortsPlayerControllerField = shortsClazz.declaredFields
                        .single { it.type == playerControllerClass }
                        .apply { isAccessible = true }
                }.onFailure { PatcherLog.info(it) { "ForceOriginalAudio: ShortsQualityMenuController hook skipped" } }
            }

            class AudioTrackAdapter(
                private val raw: Any,
                private val hasOriginalSuffix: Boolean,
            ) : ForceOriginalAudioPatch.AudioTrackInterface {
                override fun patch_getDisplayName(): String? = displayNameField.get(raw) as? String
                override fun patch_getId(): String? = idField.get(raw) as? String
                override fun patch_getIsDefault(): Boolean {
                    val id = patch_getId()
                    return if (hasOriginalSuffix) {
                        id?.endsWith(ForceOriginalAudioPatch.ORIGINAL_AUDIO_TRACK_ID_SUFFIX) == true
                    } else {
                        isDefaultField.getBoolean(raw)
                    }
                }
                override fun equals(other: Any?): Boolean =
                    other is AudioTrackAdapter && raw == other.raw
                override fun hashCode(): Int = raw.hashCode()
            }

            setVideoQualityListFp.hookMethod {
                after { param ->
                    val audioVideoFormat = param.args.firstOrNull() ?: return@after
                    val rawTracks = audioTrackRecordArrayField.get(audioVideoFormat) as? Array<*> ?: return@after
                    val hasOriginalSuffix = rawTracks.any { elem ->
                        elem != null && (idField.get(elem) as? String)
                            ?.endsWith(ForceOriginalAudioPatch.ORIGINAL_AUDIO_TRACK_ID_SUFFIX) == true
                    }
                    val adapters = rawTracks.mapNotNull { elem ->
                        elem?.let { AudioTrackAdapter(it, hasOriginalSuffix) }
                    }.toTypedArray()
                    val targetTrackId = ForceOriginalAudioPatch.getDefaultAudioTrackId(adapters) ?: return@after

                    val targetObj = param.thisObject ?: return@after
                    val useShortsController = shortsQualityMenuClass?.isInstance(targetObj) == true &&
                        (shortsIsShortsPlayerMethod?.invoke(targetObj) as? Boolean) == true
                    val controller = if (useShortsController) {
                        shortsPlayerControllerField?.get(targetObj)
                    } else {
                        playerControllerField.get(targetObj)
                    } ?: return@after

                    setAudioTrackMethod.invoke(controller, targetTrackId)
                }
            }
        }.onFailure { PatcherLog.info(it) { "ForceOriginalAudio: forcedServerAdaptiveStreaming hook failed" } }
    }

    executeBlock()
}