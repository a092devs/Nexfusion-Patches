package io.github.a092devs.nexfusion.morphe.youtube.video.information

import app.morphe.extension.shared.Logger
import app.morphe.extension.shared.patches.ExoPlayerInterface
import app.morphe.extension.youtube.patches.VideoInformation
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.PatchExecutor
import io.github.a092devs.nexfusion.bindProxy
import io.github.a092devs.nexfusion.createProxy
import io.github.a092devs.nexfusion.findFirstFieldByExactType
import io.github.a092devs.nexfusion.getStaticObjectField
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.context.conversionContextPatch
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.hookSpannableString
import io.github.a092devs.nexfusion.morphe.shared.misc.textcomponent.textComponentPatch
import io.github.a092devs.nexfusion.morphe.shared.misc.videoinformation.playbackParametersSetterFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.shared.InitializePlaybackSpeedValuesFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.shared.SpeedLimiterFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.shared.VideoQualityClass
import io.github.a092devs.nexfusion.morphe.youtube.video.playerresponse.Hook
import io.github.a092devs.nexfusion.morphe.youtube.video.playerresponse.PlayerResponseMethodHook
import io.github.a092devs.nexfusion.morphe.youtube.video.playerresponse.addPlayerResponseMethodHook
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.VideoId
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.hookPlayerResponseVideoId
import io.github.a092devs.nexfusion.morphe.youtube.video.videoid.videoIdHooks
import io.github.a092devs.nexfusion.new
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import java.lang.ref.WeakReference
import java.lang.reflect.Method

/**
 * Hook the player controller.  Called when a video is opened or the current video is changed.
 *
 * Note: This hook is called very early and is called before the video id, video time, video length,
 * and many other data fields are set.
 *
 * @param targetMethodClass The descriptor for the class to invoke when the player controller is created.
 * @param targetMethodName The name of the static method to invoke when the player controller is created.
 */
val onCreateHook = mutableListOf<(VideoInformation.PlaybackController) -> Unit>()
val videoTimeHooks = mutableListOf<(Long) -> Unit>()

/*
 * Hook when the video speed is changed for any reason _except when the user manually selects a new speed_.
 * */
val videoSpeedChangedHook = mutableListOf<(Float) -> Unit>()

/**
 * Hook the video speed selected by the user.
 */
val userSelectedPlaybackSpeedHook = mutableListOf<(Float) -> Unit>()

lateinit var setPlaybackSpeedMethod: Method

fun onUserSelectedPlaybackSpeed(speed: Float) {
    userSelectedPlaybackSpeedHook.forEach { it(speed) }
}

class PlaybackController(
    obj: Any,
    private val seekTo: Method,
    private val seekToRelative: Method,
    private val getVideoTime: Method,
    val seekSourceNone: Any
) : VideoInformation.PlaybackController {
    init {
        obj.bindProxy(this)
    }

    val obj = WeakReference(obj)

    override fun patch_seekTo(videoTime: Long): Boolean {
        return seekTo(obj.get(), videoTime, seekSourceNone) as Boolean
    }

    override fun patch_seekToRelative(videoTimeOffset: Long) {
        seekToRelative(obj.get(), videoTimeOffset, seekSourceNone)
    }

    override fun patch_getVideoTime(): Long {
        return getVideoTime(obj.get()) as Long
    }
}

val playerControllerFieldName = "playerController"

class PlaybackSpeedMenu(
    menu: Any
) : VideoInformation.PlaybackSpeedMenuInterface {
    val controller = WeakReference(XposedHelpers.getAdditionalInstanceField(menu, playerControllerFieldName))

    init {
        menu.bindProxy(this)
    }

    override fun patch_setSpeed(speed: Float) {
        setPlaybackSpeedMethod(controller.get(), speed)
    }
}

val VideoInformationPatch = patch(
    name = "VideoInformationPatch",
    description = "Hooks YouTube to get information about the current playing video.",
    use = false,
) {
    dependsOn(
        VideoId,
        PlayerResponseMethodHook,
        conversionContextPatch,
        textComponentPatch,
    )

    //region playerController
    PlayerInitFingerprint.apply {
        val seekSourceType = ::seekSourceType.clazz
        val seekSourceNone = seekSourceType.getStaticObjectField("a")!!
        hookMethod {
            val seekFingerprint = SeekFingerprint.method
            val seekRelativeFingerprint = SeekRelativeFingerprint.method
            val getVideoTime = ::getVideoTime.method

            after { param ->
                val playerController = PlaybackController(
                    param.thisObject,
                    seekFingerprint,
                    seekRelativeFingerprint,
                    getVideoTime,
                    seekSourceNone,
                )
                onCreateHook.forEach { it(playerController) }
            }
        }
    }

    //endregion

    //region mdxPlayerDirector
    runCatching {
        MdxPlayerDirectorSetVideoStageFingerprint.apply {
            val seekSourceType = ::mdxSeekSourceType.clazz
            val seekSourceNone = seekSourceType.getStaticObjectField("a") ?: return@apply
            hookMethod {
                val mdxSeekFingerprint = MdxSeekFingerprint.method
                val mdxSeekRelativeFingerprint = MdxSeekRelativeFingerprint.method
                val getVideoTime = ::mdxGetVideoTime.method

                after { param ->
                    val playerController = PlaybackController(
                        param.thisObject,
                        mdxSeekFingerprint,
                        mdxSeekRelativeFingerprint,
                        getVideoTime,
                        seekSourceNone
                    )
                    VideoInformation.initializeMDX(playerController)
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "VideoInformation: MDX hooks skipped" }
    }
    //endregion

    VideoLengthFingerprint.hookMethod {
        val videoLengthField = ::videoLengthField.field
        val videoLengthHolderField = ::videoLengthHolderField.field

        after { param ->
            val videoLength = param.thisObject
                .let { videoLengthHolderField.get(it) }
                .let { videoLengthField.getLong(it) }
            VideoInformation.setVideoLength(videoLength)
        }
    }

    /*
     * Inject call for video ids
     */
    videoIdHooks.add { VideoInformation.setVideoId(it) }
    // rvxp: currently this is only used for ReloadVideoButtonPatch
//    hookPlayerResponsePlaylistId(VideoInformation::setPlayerResponsePlaylistId)
    hookPlayerResponseVideoId(VideoInformation::setPlayerResponseVideoId)

    // Call before any other video id hooks,
    // so they can use VideoInformation and check if the video id is for a Short.
    addPlayerResponseMethodHook(
        Hook.ProtoBufferParameterBeforeVideoId(
            VideoInformation::newPlayerResponseSignature
        )
    )

    /*
     * Forward the live state of every player response to the extension, used by the playback
     * speed for Shorts and the skip live Shorts features (upstream 3731d97f6).
     */
    ::channelInformationMethods.dexMethodList.forEach { dexMethod ->
        addLiveStreamDetection(dexMethod)
    }

    /*
     * Set the video time method
     * Note: This fingerprint may not match all YouTube versions; made optional so
     * VideoInformationPatch still applies even if video time tracking is unavailable.
     */
    runCatching {
        ::timeMethod.hookMethod {
            before { param ->
                val videoTime = param.args[0] as Long
                videoTimeHooks.forEach { it(videoTime) }
            }
        }
    }.onFailure { e ->
        Logger.printDebug { "VideoInformationPatch: timeMethod hook skipped: ${e.message}" }
    }

    // region Hook the user playback speed selection.

    // SetPlaybackSpeedFormattedStringFingerprint
    // formattedSpeedStringInsertMethodRef
    // extension custom change

    SpeedLimiterFingerprint.hookMethod {
        before { param ->
            videoSpeedChangedHook.forEach { it(param.args[0] as Float) }
        }
    }

    setPlaybackSpeedMethod = ::setPlaybackSpeedMethodReference.method

    ::setPlaybackSpeedMethodReference.hookMethod {
        before { param ->
            // Hook when the video speed is changed for any reason _except when the user manually selects a new speed_.
            videoSpeedChangedHook.forEach { it(param.args[0] as Float) }
        }
    }

    // legacySpeedSelection
    PlaybackSpeedOnItemClickFingerprint.hookMethod(scopedHook(::setPlaybackSpeedMethodReference.member) {
        before { param ->
            // Hook the video speed selected by the user.
            val speed = param.args[0] as Float
            Logger.printDebug { "onPlaybackSpeedItemClickFingerprint: ${speed}" }
            onUserSelectedPlaybackSpeed(speed)
        }
    })

    InitializePlaybackSpeedValuesFingerprint.declaredClass.constructors[0].hookMethod {
        val playerControllerClass = ::PlayerControllerClass.clazz
        after {
            val c = it.args.first { it.javaClass == playerControllerClass }
            XposedHelpers.setAdditionalInstanceField(
                it.thisObject,
                playerControllerFieldName,
                c
            )
            VideoInformation.setPlaybackSpeedMenu(PlaybackSpeedMenu(it.thisObject))
        }
    }

    // endregion.

    // region Handle new playback speed menu.
    ::playbackSpeedMenuSpeedChangedFingerprint.hookMethod(scopedHook(::setPlaybackSpeedMethodReference.member) {
        before { param ->
            val speed = param.args[0] as Float
            Logger.printDebug { "Playback speed menu speed changed: ${speed}" }
            onUserSelectedPlaybackSpeed(speed)
        }
    })

    hookSpannableString(
        VideoInformation::onNativePlaybackSpeedPanelLoaded
    )

    // endregion.

    // videoQuality
    val videoQualityClass = ::VideoQualityClass.clazz
    val qualityNameField = videoQualityClass.findFirstFieldByExactType(String::class.java)
    val resolutionField = videoQualityClass.findFirstFieldByExactType(Int::class.java)

    val getQualityName = { quality: Any -> qualityNameField.get(quality) as String }
    val getResolution = { quality: Any -> resolutionField.get(quality) as Int }

    // Fix bad data used by YouTube.
    XposedBridge.hookAllConstructors(
        videoQualityClass, object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val quality = param.thisObject
                val newResolution = VideoInformation.fixVideoQualityResolution(
                    getQualityName(quality), getResolution(quality)
                )
                resolutionField.set(quality, newResolution)
            }
        })

    // Detect video quality changes and override the current quality.
    class VideoQualityProxy(val quality: Any) : VideoInformation.VideoQualityInterface {
        override fun patch_getQualityName(): String = getQualityName(quality)
        override fun patch_getResolution(): Int = getResolution(quality)
        override fun patch_getFormatIds(): Collection<*> = emptyList<Any>()
        override fun toString(): String = quality.toString()
        override fun equals(other: Any?): Boolean =
            other is VideoQualityProxy && quality == other.quality

        override fun hashCode(): Int = quality.hashCode()
    }

    // Detect video quality changes and override the current quality.
    ::videoQualitySetterFingerprint.hookMethod {
        val onItemClickListenerClass = ::onItemClickListenerClassReference.field
        val setQualityField = ::setQualityFieldReference.field
        val setQualityMenuIndexMethod = ::setQualityMenuIndexMethod.method

        @Suppress("UNCHECKED_CAST") before { param ->
            val qualities =
                (param.args[0] as Array<out Any>).map { VideoQualityProxy(it) }.toTypedArray()

            val originalQualityIndex = param.args[1] as Int
            val menu = param.thisObject.let { onItemClickListenerClass.get(it) }
                .let { setQualityField.get(it) }

            param.args[1] = VideoInformation.setVideoQuality(
                qualities,
                { proxy -> setQualityMenuIndexMethod(menu, (proxy as VideoQualityProxy).quality) },
                originalQualityIndex
            )
        }
    }

    // TODO Set channel information.

    addExoPlayerHooks()

    onCreateHook.add { VideoInformation.initialize(it) }
    videoSpeedChangedHook.add { VideoInformation.videoSpeedChanged(it) }
    userSelectedPlaybackSpeedHook.add { VideoInformation.userSelectedPlaybackSpeed(it) }

    // TODO Addon
}

internal fun PatchExecutor.addExoPlayerHooks() {

    val exoPlayerClass =
        classLoader.loadClass(::playbackParametersSetterFingerprint.dexMethod.className)

    val setPlaybackParametersMethod = ::playbackParametersSetterFingerprint.method

    val playbackParametersClass =
        classLoader.loadClass(::playbackParametersSetterFingerprint.dexMethod.paramTypeNames[0])

    val floatFields = playbackParametersClass.declaredFields.filter { it.type == Float::class.java }
    val speedField = floatFields[0]
    val pitchField = floatFields[1]
    ::playbackParametersSetterFingerprint.hookMethod {
        before {
            val speed = speedField.get(it.args[0]) as Float
            val pitch = pitchField.get(it.args[0]) as Float
            val newParam = playbackParametersClass.new(
                VideoInformation.overridePlaybackSpeed(speed),
                VideoInformation.overridePlaybackPitch(speed, pitch)
            )
            it.args[0] = newParam
        }
    }

    exoPlayerClass.constructors.single().hookMethod {
        before {
            VideoInformation.initializeExoPlayer(
                it.thisObject.createProxy { impl ->
                    ExoPlayerInterface { speed, pitch ->
                        setPlaybackParametersMethod(
                            impl.get(),
                            playbackParametersClass.new(speed, pitch)
                        )
                    }
                }
            )
        }
    }

}

/**
 * Live stream detection (port of the upstream ChannelInformationFingerprint injection, upstream
 * commit 3731d97f6): every method that receives the player response of the current video reports
 * the live state to the extension. The exact boolean getter of the player response is resolved
 * the first time a wrapper runs, by capturing which of the response's own zero-argument boolean
 * methods is invoked first (the same call upstream fingerprints as the live getter).
 */
private object LiveStreamDetectionState {
    @Volatile var liveStateMethod: Method? = null
    @Volatile var channelIdMethod: Method? = null
    @Volatile var channelNameMethod: Method? = null
    @Volatile var videoTitleMethod: Method? = null
    @Volatile var metadataResolved = false
    val resolutionLock = Any()
    var candidateHooksInstalled = false
    val wrapperDepth: ThreadLocal<Int> = ThreadLocal.withInitial { 0 }
}

private val channelIdGetterMethod = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    val respType = ChannelInformationMethodsFingerprint.run().paramTypes[0].descriptor
    io.github.a092devs.nexfusion.morphe.Fingerprint(
        accessFlags = listOf(io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC, io.github.a092devs.nexfusion.morphe.AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf("Ljava/lang/Object;"),
        filters = listOf(
            io.github.a092devs.nexfusion.morphe.methodCall(definingClass = respType, returnType = "Z"),
            io.github.a092devs.nexfusion.morphe.methodCall(definingClass = respType, returnType = "Ljava/lang/String;"),
            io.github.a092devs.nexfusion.morphe.string(
                "com.google.android.apps.youtube.mdx.watch.LAST_MEALBAR_PROMOTED_LIVE_FEED_CHANNELS",
                location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(20),
            ),
        ),
    ).instructionMatches[1].instruction.methodRef!!
}

private val channelNameGetterMethod = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    val respType = ChannelInformationMethodsFingerprint.run().paramTypes[0].descriptor
    io.github.a092devs.nexfusion.morphe.Fingerprint(
        filters = listOf(
            io.github.a092devs.nexfusion.morphe.string("Person"),
            io.github.a092devs.nexfusion.morphe.methodCall(
                definingClass = respType,
                returnType = "Ljava/lang/String;",
                location = io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin(5),
            ),
        ),
    ).instructionMatches.last().instruction.methodRef!!
}

private val videoTitleGetterMethod = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    val respType = ChannelInformationMethodsFingerprint.run().paramTypes[0].descriptor
    io.github.a092devs.nexfusion.morphe.Fingerprint(
        accessFlags = listOf(io.github.a092devs.nexfusion.morphe.AccessFlags.PUBLIC, io.github.a092devs.nexfusion.morphe.AccessFlags.STATIC),
        returnType = "Ljava/lang/String;",
        parameters = listOf(respType),
        filters = listOf(
            io.github.a092devs.nexfusion.morphe.methodCall(definingClass = respType, returnType = "Ljava/lang/String;"),
        ),
    ).instructionMatches.first().instruction.methodRef!!
}

internal fun PatchExecutor.addLiveStreamDetection(dexMethod: org.luckypray.dexkit.wrap.DexMethod) {
    dexMethod.hookMethod {
        before { param ->
            val depth = LiveStreamDetectionState.wrapperDepth.get() ?: 0
            LiveStreamDetectionState.wrapperDepth.set(depth + 1)

            val response = param.args[0] ?: return@before
            if (depth > 0) return@before

            synchronized(LiveStreamDetectionState.resolutionLock) {
                if (!LiveStreamDetectionState.metadataResolved) {
                    LiveStreamDetectionState.metadataResolved = true
                    runCatching { LiveStreamDetectionState.channelIdMethod = ::channelIdGetterMethod.method }
                    runCatching { LiveStreamDetectionState.channelNameMethod = ::channelNameGetterMethod.method }
                    runCatching { LiveStreamDetectionState.videoTitleMethod = ::videoTitleGetterMethod.method }
                }
                LiveStreamDetectionState.channelIdMethod?.let { m ->
                    runCatching { VideoInformation.setChannelId(m.invoke(response) as? String) }
                }
                LiveStreamDetectionState.channelNameMethod?.let { m ->
                    runCatching { VideoInformation.setChannelName(m.invoke(response) as? String) }
                }
                LiveStreamDetectionState.videoTitleMethod?.let { m ->
                    runCatching { VideoInformation.setVideoTitle(m.invoke(response) as? String) }
                }
                val liveStateMethod = LiveStreamDetectionState.liveStateMethod
                if (liveStateMethod != null) {
                    runCatching {
                        VideoInformation.setLiveStream(liveStateMethod.invoke(response) as Boolean)
                    }
                } else if (!LiveStreamDetectionState.candidateHooksInstalled) {
                    LiveStreamDetectionState.candidateHooksInstalled = true
                    installLiveStateCandidateHooks(response.javaClass)
                }
            }
        }
        after {
            val depth = LiveStreamDetectionState.wrapperDepth.get() ?: 0 - 1
            LiveStreamDetectionState.wrapperDepth.set(if (depth > 0) depth else 0)
        }
    }
}

private fun PatchExecutor.installLiveStateCandidateHooks(responseClass: Class<*>) {
    val candidates = responseClass.declaredMethods.filter {
        it.parameterTypes.isEmpty() &&
            it.returnType == java.lang.Boolean.TYPE &&
            !java.lang.reflect.Modifier.isStatic(it.modifiers) &&
            !it.isBridge && !it.isSynthetic
    }
    for (candidate in candidates) {
        runCatching {
            candidate.hookMethod {
                after { param ->
                    // Only capture calls made while a channel information method is executing,
                    // and only the first one (upstream matches the first `Z` call of the player
                    // response type in the wrapper).
                    if ((LiveStreamDetectionState.wrapperDepth.get() ?: 0) > 0 &&
                        LiveStreamDetectionState.liveStateMethod == null
                    ) {
                        val isLive = param.result as? Boolean ?: return@after
                        LiveStreamDetectionState.liveStateMethod = candidate
                        runCatching { VideoInformation.setLiveStream(isLive) }
                    }
                }
            }
        }
    }
}
