package io.github.a092devs.nexfusion.morphe.youtube.video.quality

import app.morphe.extension.youtube.patches.VideoInformation
import app.morphe.extension.youtube.patches.playback.quality.RememberVideoQualityPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.findFirstFieldByExactType
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.parseWithHostRegistry
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeHook
import io.github.a092devs.nexfusion.morphe.youtube.shared.VideoQualityClass
import io.github.a092devs.nexfusion.morphe.youtube.shared.VideoQualityReceiver
import io.github.a092devs.nexfusion.morphe.youtube.shared.videoQualityChangedFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.video.information.VideoInformationPatch
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import `j$`.util.Optional
import java.lang.reflect.Method
import java.lang.reflect.Modifier

val RememberVideoQuality = patch {
    dependsOn(
        VideoInformationPatch,
        PlayerTypeHook,
    )

    settingsMenuVideoQualityGroup.addAll(
        listOf(
            ListPreference(
                key = "morphe_video_quality_default_mobile",
                entriesKey = "morphe_video_quality_default_entries",
                entryValuesKey = "morphe_video_quality_default_entry_values"
            ),
            ListPreference(
                key = "morphe_video_quality_default_wifi",
                entriesKey = "morphe_video_quality_default_entries",
                entryValuesKey = "morphe_video_quality_default_entry_values"
            ),
            SwitchPreference("morphe_remember_video_quality_last_selected", summary = true),

            ListPreference(
                key = "morphe_shorts_quality_default_mobile",
                entriesKey = "morphe_shorts_quality_default_entries",
                entryValuesKey = "morphe_shorts_quality_default_entry_values",
            ),
            ListPreference(
                key = "morphe_shorts_quality_default_wifi",
                entriesKey = "morphe_shorts_quality_default_entries",
                entryValuesKey = "morphe_shorts_quality_default_entry_values"
            ),
            SwitchPreference("morphe_remember_shorts_quality_last_selected", summary = true),
            SwitchPreference("morphe_remember_video_quality_last_selected_toast", summary = true)
        )
    )

    insertLiteralOverride(45408049L, RememberVideoQualityPatch::useInitialVideoQuality)

    /*
     * The server chooses the quality of SABR streams from the client ABR state sent with each
     * request. The first request of a video sends the initial video quality as the sticky
     * resolution, but the requests sent while the video plays have none, so the server can
     * switch to another quality. Forward every built ClientAbrState to the extension.
     * Host proto classes live in YouTube's ClassLoader (not the bundle's MessageLite), so we
     * serialize/deserialize via reflection on the returned ClientAbrState instance.
     */
    var toByteArrayMethod: Method? = null
    var singleArgParseFrom: Method? = null
    var twoArgParseFrom: Method? = null
    var defaultClientAbrInstance: Any? = null
    var protoReflectionResolved = false
    ClientAbrStateFingerprint.hookMethod {
        after {
            val original = it.result ?: return@after
            val cls = original.javaClass
            if (!protoReflectionResolved) {
                protoReflectionResolved = true
                toByteArrayMethod = cls.methods.firstOrNull { m ->
                    m.name == "toByteArray" && m.parameterCount == 0 && m.returnType == ByteArray::class.java
                } ?: run {
                    var c: Class<*>? = cls
                    var found: Method? = null
                    while (c != null && c != Any::class.java && found == null) {
                        found = c.declaredMethods.firstOrNull { m ->
                            m.parameterCount == 0 && m.returnType == ByteArray::class.java
                        }
                        c = c.superclass
                    }
                    found?.apply { isAccessible = true }
                }
                singleArgParseFrom = runCatching {
                    cls.getMethod("parseFrom", ByteArray::class.java)
                }.getOrNull()
                if (singleArgParseFrom == null) {
                    defaultClientAbrInstance = cls.declaredFields.firstOrNull { f ->
                        Modifier.isStatic(f.modifiers) && f.type == cls
                    }?.apply { isAccessible = true }?.get(null)
                    var c: Class<*>? = cls.superclass
                    while (c != null && c != Any::class.java && twoArgParseFrom == null) {
                        twoArgParseFrom = c.declaredMethods.firstOrNull { m ->
                            Modifier.isStatic(m.modifiers) &&
                                m.parameterCount == 2 &&
                                m.parameterTypes[1] == ByteArray::class.java &&
                                m.parameterTypes[0].isAssignableFrom(cls) &&
                                m.parameterTypes[0].isAssignableFrom(m.returnType)
                        }?.apply { isAccessible = true }
                        c = c.superclass
                    }
                }
            }
            val originalBytes = toByteArrayMethod?.invoke(original) as? ByteArray ?: return@after
            val overridden = RememberVideoQualityPatch.overrideClientAbrStateBytes(originalBytes) ?: return@after
            val reparsed = when {
                singleArgParseFrom != null -> singleArgParseFrom!!.invoke(null, overridden)
                twoArgParseFrom != null && defaultClientAbrInstance != null ->
                    twoArgParseFrom!!.invoke(null, defaultClientAbrInstance, overridden)
                else -> null
            }
            if (reparsed != null) {
                it.result = reparsed
            }
        }
    }

    // Inject a call to override initial video quality.
    ::PlaybackStartParametersInit.hookMethod {
        val initialResolutionField = ::InitialResolutionField.field
        after {
            val oldValue = initialResolutionField.get(it.thisObject)
            @Suppress("UNCHECKED_CAST")
            val newValue = RememberVideoQualityPatch.getInitialVideoQuality(oldValue as? Optional<Int>)
            initialResolutionField.set(it.thisObject, newValue)
        }
    }

    val videoQualityClass = ::VideoQualityClass.clazz
    val qualityNameField = videoQualityClass.findFirstFieldByExactType(String::class.java)
    val qualityResolutionField = videoQualityClass.findFirstFieldByExactType(Int::class.java)

    fun wrapVideoQuality(qObj: Any) = object : VideoInformation.VideoQualityInterface {
        private val name = (qualityNameField.get(qObj) as? String).orEmpty()
        private val resolution = VideoInformation.fixVideoQualityResolution(name, qualityResolutionField.getInt(qObj))
        override fun patch_getQualityName(): String = name
        override fun patch_getResolution(): Int = resolution
        override fun patch_getFormatIds(): Collection<*> = emptyList<Any>()
        override fun toString(): String = qObj.toString()
        override fun equals(other: Any?): Boolean = other?.toString() == qObj.toString()
        override fun hashCode(): Int = qObj.hashCode()
    }

    // Inject a call to remember the selected quality for Shorts.
    ::videoQualityItemOnClickFingerprint.hookMethod {
        before { param ->
            val menuArrayField = param.thisObject.javaClass.declaredFields.firstOrNull { f ->
                f.type.isArray && f.type.componentType == videoQualityClass
            }?.apply { isAccessible = true }
            val rawMenuQualities = menuArrayField?.get(param.thisObject) as? Array<*>
            val menuQualities = rawMenuQualities
                ?.mapNotNull { it?.let(::wrapVideoQuality) }
                ?.toTypedArray()
                ?: VideoInformation.getCurrentQualities()
            val index = param.args[2] as Int
            param.args[2] = RememberVideoQualityPatch.userChangedShortsQuality(menuQualities, index)
        }
        after {
            RememberVideoQualityPatch.clearShortsMenuSelectedQuality()
        }
    }

    // Inject a call to remember the user selected quality for regular videos.
    ::videoQualityChangedFingerprint.hookMethod(scopedHook(::VideoQualityReceiver.member) {
        before { param ->
            val qObj = param.args.firstOrNull() ?: return@before
            if (videoQualityClass.isInstance(qObj)) {
                val fixedResolution = wrapVideoQuality(qObj).patch_getResolution()
                RememberVideoQualityPatch.userChangedQuality(fixedResolution)
            }
        }
    })

    // If this flag is enabled, Shorts restart whenever the quality changes.
    insertLiteralOverride(45387052)
    insertLiteralOverride(45399743)

    // Use the 'Advanced' video quality setting instead of YouTube's automatic presets
    // (Auto, Higher picture quality, Data saver), both on the device and with SABR requests.
    runCatching {
        val advancedMenuValue = ::VideoQualityAdvancedMenuField.field.apply { isAccessible = true }.get(null)
        ::VideoQualitySettingMethod.hookMethod {
            before { param ->
                if (RememberVideoQualityPatch.useAdvancedVideoQualitySetting()) {
                    param.result = advancedMenuValue
                }
            }
        }

        // Override the last selected video quality in the player's quality constraint
        // so videos fall back to the highest available quality <= configured default
        // instead of dropping to 720p/1080p when the exact default (e.g. 2160p) is absent.
        val selectedTimeField = ::LastSelectedSelectedTimeField.field.apply { isAccessible = true }
        val videoIdField = ::LastSelectedVideoIdField.field.apply { isAccessible = true }
        val playbackStartTimeField = ::LastSelectedPlaybackStartTimeField.field.apply { isAccessible = true }
        val resolutionField = ::LastSelectedResolutionField.field.apply { isAccessible = true }
        val directionField = ::LastSelectedDirectionField.field.apply { isAccessible = true }

        LastSelectedVideoQualityConstructorFingerprint.hookMethod {
            after { param ->
                val resolution = RememberVideoQualityPatch.getLastSelectedVideoQuality(null)
                if (resolution >= 0) {
                    val instance = param.thisObject
                    resolutionField.setInt(instance, resolution)
                    directionField.setInt(instance, 0)
                    val now = System.currentTimeMillis()
                    selectedTimeField.setLong(instance, now)
                    playbackStartTimeField.setLong(instance, now)
                    if (videoIdField.get(instance) == null) {
                        videoIdField.set(instance, "")
                    }
                }
            }
        }

        val currentCpn = ThreadLocal<String?>()
        ::VideoQualityConstraintMethod.hookMethod {
            before { param -> currentCpn.set(param.args[2] as? String) }
            after { currentCpn.remove() }
        }
        ::VideoQualityConstraintMethod.hookMethod(scopedHook(::VideoQualityConstraintGetLastSelectedMethod.member) {
            after { param ->
                val lastSelected = param.result ?: return@after
                val cpn = currentCpn.get()
                val resolution = RememberVideoQualityPatch.getLastSelectedVideoQuality(cpn)
                if (resolution >= 0) {
                    resolutionField.setInt(lastSelected, resolution)
                    videoIdField.set(lastSelected, cpn)
                }
            }
        })
    }.onFailure {
        PatcherLog.info(it) { "RememberVideoQuality: quality constraint hooks skipped" }
    }

    // Track the playing video CPN so getLastSelectedVideoQuality(cpn) recognizes the active video.
    runCatching {
        val cpnField = ::PlayingVideoCpnField.field.apply { isAccessible = true }
        ::PlayingVideoCpnMethod.hookMethod {
            after { param ->
                RememberVideoQualityPatch.setPlayingVideoCpn(cpnField.get(param.thisObject) as? String)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "RememberVideoQuality: playingVideoCpn hook skipped" }
    }

    // Clear already-buffered lower quality segments when quality changes so the new resolution starts playing right away.
    runCatching {
        PlaybackControllerSetVideoFormatsFingerprint.hookMethod {
            before { param ->
                val clear = param.args[0] as? Boolean ?: return@before
                param.args[0] = RememberVideoQualityPatch.clearVideoBufferOnQualityChange(clear)
            }
        }
        AsyncMediaFetchControllerSetVideoFormatsFingerprint.hookMethod {
            before { param ->
                val clear = param.args[1] as? Boolean ?: return@before
                param.args[1] = RememberVideoQualityPatch.clearVideoBufferOnQualityChange(clear)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "RememberVideoQuality: clearVideoBuffer hooks skipped" }
    }

    insertLiteralOverride(45408049L, RememberVideoQualityPatch::useInitialVideoQuality)
    insertLiteralOverride(45399743L, RememberVideoQualityPatch::useSelectedQualityFormats)
    insertLiteralOverride(45400072L, true)

    runCatching {
        val playerField = ::PlayerPlaybackStartDescriptorPlayerField.field.apply { isAccessible = true }
        val descriptorMethod = ::PlayerPlaybackStartDescriptorMethod.method.apply { isAccessible = true }
        val videoIdMethod = ::PlaybackStartDescriptorVideoIdMethod.method.apply { isAccessible = true }
        ::PlaybackStartParametersInitialResolutionMethod.hookMethod {
            after { param ->
                val resolution = param.result as? Int
                val player = playerField.get(param.thisObject)
                val descriptor = player?.let { descriptorMethod.invoke(it) }
                val videoId = descriptor?.let { videoIdMethod.invoke(it) as? String }
                param.result = RememberVideoQualityPatch.getPlaybackStartVideoQuality(resolution, videoId)
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "RememberVideoQuality: getPlaybackStartVideoQuality hook skipped" }
    }

    runCatching {
        val advancedMenuValue = ::VideoQualityAdvancedMenuField.field.apply { isAccessible = true }.get(null)
        val eventResField = ::QualityMenuEventResField.field.apply { isAccessible = true }
        val eventSettingField = ::QualityMenuEventSettingField.field.apply { isAccessible = true }
        val eventClass = eventResField.declaringClass
        ::QualityMenuSelectedQualityMethod.hookMethod {
            before { param ->
                val candidates = mutableListOf<Any>()
                param.args.forEach { arg -> if (arg != null && eventClass.isInstance(arg)) candidates.add(arg) }
                param.thisObject?.let { obj ->
                    obj.javaClass.declaredFields.forEach { f ->
                        if (eventClass.isAssignableFrom(f.type)) {
                            f.isAccessible = true
                            f.get(obj)?.let { candidates.add(it) }
                        }
                    }
                }
                candidates.forEach { ev ->
                    if (eventSettingField.get(ev) == advancedMenuValue) {
                        val cur = eventResField.getInt(ev)
                        val updated = RememberVideoQualityPatch.getQualityMenuSelectedResolution(cur)
                        if (updated != cur) eventResField.setInt(ev, updated)
                    }
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "RememberVideoQuality: getQualityMenuSelectedResolution hook skipped" }
    }

    runCatching {
        val originField = ::OfflineVideoOriginField.field.apply { isAccessible = true }
        OfflineVideoLookupFingerprint.hookMethod {
            after { param ->
                val offlineVideo = param.result ?: return@after
                val origin = originField.get(offlineVideo) as? Enum<*>
                if (RememberVideoQualityPatch.ignoreOfflineVideo(origin)) {
                    param.result = null
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "RememberVideoQuality: ignoreOfflineVideo hook skipped" }
    }

    runCatching {
        ClientAbrStateFingerprint.hookMethod {
            after { param ->
                val state = param.result as? com.google.protobuf.MessageLite ?: return@after
                val overrideBytes = RememberVideoQualityPatch.overrideClientAbrState(state) ?: return@after
                val parsed = parseWithHostRegistry(classLoader, state.javaClass, overrideBytes)
                if (parsed != null) {
                    param.result = parsed
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "RememberVideoQuality: overrideClientAbrState hook skipped" }
    }

    runCatching {
        ::videoQualityChangedFingerprint.hookMethod {
            before { param ->
                val qualities = VideoInformation.getCurrentQualities()
                val menu = param.thisObject as? VideoInformation.VideoQualityMenuInterface
                if (menu != null) {
                    RememberVideoQualityPatch.setShortsMenuSelectedQuality(menu)
                }
                if (qualities != null) {
                    RememberVideoQualityPatch.setVideoFormats(VideoInformation.getVideoId(), emptyList())
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "RememberVideoQuality: setShortsMenuSelectedQuality hook skipped" }
    }

    runCatching {
        PlaybackControllerSetVideoFormatsFingerprint.hookMethod {
            after {
                RememberVideoQualityPatch.getClearVideoBufferTime()
                if (RememberVideoQualityPatch.shouldClearPlayedVideoSegment()) {
                    RememberVideoQualityPatch.onPlayedVideoSegmentCleared()
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "RememberVideoQuality: videoBuffer hooks skipped" }
    }
}
