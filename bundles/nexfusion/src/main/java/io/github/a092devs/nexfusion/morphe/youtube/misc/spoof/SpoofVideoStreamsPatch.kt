package io.github.a092devs.nexfusion.morphe.youtube.misc.spoof

import android.app.Activity
import android.net.Uri
import app.morphe.extension.shared.spoof.WebViewCheck
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.SkipTest
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.InputType
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.TextPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_35_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.request.addBuildRequestBodyHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.request.buildRequestPatch
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.youtube.shared.VideoStreamingDataToStringFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.shared.YouTubeActivityOnCreateFingerprint
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.query.enums.StringMatchType
import java.lang.reflect.Modifier
import java.nio.ByteBuffer
import java.util.Collections
import app.morphe.extension.shared.spoof.SpoofVideoStreamsPatch as SharedSpoofVideoStreamsPatch
import app.morphe.extension.youtube.patches.spoof.SpoofVideoStreamsPatch as YouTubeSpoofVideoStreamsPatch

private const val STREAMING_DATA_OUTER_CLASS =
    $$"Lcom/google/protos/youtube/api/innertube/StreamingDataOuterClass$StreamingData;"

private val reloadPlayerResponseMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass {
                superClass("com.google.android.libraries.youtube.media.interfaces.PlaybackControllerCallbacks", StringMatchType.Equals)
            }
            returnType = "void"
            paramTypes("com.google.android.apps.youtube.proto.streaming.ReloadPlayerResponseOuterClass\$ReloadPlayerResponse")
        }
    }.first { !it.declaredClassName.endsWith("\$CppProxy") }
}

@SkipTest
private object OnesieResponseCompatibilityFingerprint : Fingerprint(
    definingClass = $$"Lcom/google/android/libraries/youtube/media/interfaces/OnesieResponseSelector$CppProxy;",
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = "Z",
    parameters = listOf(
        "Ljava/lang/String;",
        "Lcom/google/android/libraries/youtube/media/interfaces/PlayerResponseCompatibilityRequirements;"
    )
)

private object CreateStreamingDataParentFingerprint : Fingerprint(
    strings = listOf("Invalid playback type; streaming data is not playable")
)

private object CreateStreamingDataFingerprint : Fingerprint(
    classFingerprint = CreateStreamingDataParentFingerprint,
    name = "<init>",
    parameters = listOf("L"),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            type = STREAMING_DATA_OUTER_CLASS
        ),
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this",
            type = STREAMING_DATA_OUTER_CLASS,
            location = MatchAfterWithin(7)
        ),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            location = MatchAfterImmediately()
        ),
        opcode(
            opcode = Opcode.IF_NEZ,
            location = MatchAfterImmediately()
        ),
        fieldAccess(
            opcode = Opcode.SGET_OBJECT,
            location = MatchAfterImmediately()
        ),
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this",
            location = MatchAfterImmediately()
        ),
        opcode(Opcode.AND_INT_LIT8),
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            location = MatchAfterWithin(5)
        )
    )
)

private val createStreamingDataGetField = findFieldDirect {
    CreateStreamingDataFingerprint.instructionMatches.first().instruction.fieldRef!!
}

private val createStreamingDataVideoDetailsField = findFieldDirect {
    CreateStreamingDataFingerprint.instructionMatches[5].instruction.fieldRef!!
}

private val createStreamingDataPlayerConfigField = findFieldDirect {
    CreateStreamingDataFingerprint.instructionMatches.last().instruction.fieldRef!!
}

private object BuildMediaDataSourceFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    returnType = "V",
    filters = listOf(
        fieldAccess(definingClass = "this", opcode = Opcode.IPUT_OBJECT, type = "Landroid/net/Uri;"),
        fieldAccess(definingClass = "this", opcode = Opcode.IPUT, type = "I"),
        fieldAccess(definingClass = "this", opcode = Opcode.IPUT_OBJECT, type = "[B"),
        opcode(Opcode.RETURN_VOID)
    ),
    custom = {
        paramCount(10..11)
    }
)

private val buildMediaDataSourceUrlField = findFieldDirect {
    BuildMediaDataSourceFingerprint.instructionMatches[0].instruction.fieldRef!!
}

private val buildMediaDataSourceMethodField = findFieldDirect {
    BuildMediaDataSourceFingerprint.instructionMatches[1].instruction.fieldRef!!
}

private val buildMediaDataSourceBodyField = findFieldDirect {
    BuildMediaDataSourceFingerprint.instructionMatches[2].instruction.fieldRef!!
}

private val cronetUrlRequestBuildMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass {
                superClass("org.chromium.net.ExperimentalUrlRequest\$Builder", StringMatchType.Equals)
            }
            name = "build"
            modifiers = Modifier.PUBLIC or Modifier.FINAL
            returnType = "org.chromium.net.ExperimentalUrlRequest"
            paramCount = 0
        }
    }.first()
}

private val cronetUrlRequestHttpMethodField = findFieldDirect {
    val builderClass = cronetUrlRequestBuildMethod().declaredClassName
    Fingerprint(
        definingClass = "L" + builderClass.replace('.', '/') + ";",
        name = "setHttpMethod",
        accessFlags = listOf(AccessFlags.PUBLIC),
        returnType = $$"Lorg/chromium/net/ExperimentalUrlRequest$Builder;",
        parameters = listOf("Ljava/lang/String;"),
        filters = listOf(
            fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = "Ljava/lang/String;")
        )
    ).instructionMatches.first().instruction.fieldRef!!
}

private val priorityDataSourceOpenMethod = findMethodDirect {
    val tooLowCtor = priorityTooLowExceptionCtor()
    val proceedOrThrow = findMethod {
        matcher {
            returnType = "void"
            paramTypes("int")
            addInvoke {
                declaredClass = tooLowCtor.declaredClassName
                name = "<init>"
            }
        }
    }.first()
    findMethod {
        matcher {
            returnType = "long"
            paramCount = 1
            addInvoke {
                declaredClass = proceedOrThrow.declaredClassName
                name = proceedOrThrow.name
                paramTypes("int")
            }
        }
    }.first()
}

private object CronetDataSourceReadFingerprint : Fingerprint(
    returnType = "I",
    parameters = listOf("[B", "I", "I"),
    filters = listOf(
        methodCall(definingClass = "Ljava/nio/ByteBuffer;", name = "clear"),
        methodCall(definingClass = "this", parameters = listOf("Ljava/nio/ByteBuffer;", "L"), returnType = "V"),
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, definingClass = "this", type = "Z", location = MatchAfterImmediately()),
        opcode(Opcode.IF_EQZ, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT_WIDE, definingClass = "this", type = "J", location = MatchAfterImmediately())
    )
)

private object CronetDataSourceReadBufferFingerprint : Fingerprint(
    classFingerprint = CronetDataSourceReadFingerprint,
    returnType = "I",
    parameters = listOf("Ljava/nio/ByteBuffer;"),
    filters = listOf(
        methodCall(definingClass = "this", parameters = listOf("Ljava/nio/ByteBuffer;", "L"), returnType = "V"),
        fieldAccess(opcode = Opcode.IGET_BOOLEAN, definingClass = "this", type = "Z", location = MatchAfterImmediately()),
        opcode(Opcode.IF_EQZ, location = MatchAfterImmediately()),
        fieldAccess(opcode = Opcode.IPUT_WIDE, definingClass = "this", type = "J", location = MatchAfterImmediately())
    )
)

private val cronetReadRemainingBytesField = findFieldDirect {
    CronetDataSourceReadFingerprint.instructionMatches.last().instruction.fieldRef!!
}

private val cronetReadInternalMethod = findMethodDirect {
    CronetDataSourceReadFingerprint.instructionMatches[1].instruction.methodRef!!
}

private val invalidResponseCodeExceptionCtor = findMethodDirect {
    findMethod {
        matcher {
            name = "<init>"
            paramCount = 4
            usingStrings("Response code: ")
        }
    }.first()
}

private val priorityTooLowExceptionCtor = findMethodDirect {
    findMethod {
        matcher {
            declaredClass {
                superClass("java.io.IOException", StringMatchType.Equals)
            }
            name = "<init>"
            paramTypes("int", "int")
            usingStrings("Priority too low [priority=")
        }
    }.first()
}

private val nerdsStatsVideoFormatBuilderMethod = findMethodDirect {
    findMethod {
        matcher {
            modifiers = Modifier.PUBLIC or Modifier.STATIC
            returnType = "java.lang.String"
            paramCount = 1
            usingStrings("codecs=\"")
        }
    }.first { it.paramTypes.firstOrNull()?.name != "java.lang.String" }
}

@SkipTest
private object HlsCurrentTimeFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC),
    parameters = listOf("Z", "L"),
    filters = listOf(literal(45355374L))
)

private val mediaFetchSabrMethod = findMethodDirect {
    val enumClass = findClass {
        matcher {
            usingStrings("ENABLED", "DISABLED_FOR_PLAYBACK", "DISABLED_BY_SABR_STREAMING_URI")
        }
    }.first().name
    val videoStreamingDataClass = findClass {
        matcher {
            usingStrings("VideoStreamingData(itags=")
        }
    }.first().name
    findMethod {
        matcher {
            returnType = enumClass
            paramCount = 2
        }
    }.first { it.paramTypes.getOrNull(1)?.name == videoStreamingDataClass }
}

private val videoStreamingDataIdField = findFieldDirect {
    Fingerprint(
        classFingerprint = VideoStreamingDataToStringFingerprint,
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
        filters = listOf(
            fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = "Ljava/lang/String;")
        )
    ).instructionMatches.first().instruction.fieldRef!!
}

@SkipTest
private object MediaSessionFeatureFlagFingerprint : Fingerprint(
    parameters = listOf(),
    returnType = "Z",
    filters = listOf(
        literal(45640404L),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterWithin(3)),
        opcode(Opcode.RETURN, location = MatchAfterWithin(5))
    )
)

private val mediaSessionFlagMethods = findMethodListDirect {
    MediaSessionFeatureFlagFingerprint.matchAll().map { it.method }
}

val SpoofVideoStreams = patch(
    name = "Spoof video streams",
    description = "Adds options to spoof the client video streams to fix playback.",
    use = false,
) {
    dependsOn(buildRequestPatch)

    PreferenceScreen.MISC.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_spoof_video_streams_screen",
            sorting = PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference(
                    key = "morphe_spoof_video_streams",
                    titleKey = "morphe_spoof_video_streams_screen_title",
                    summary = true,
                ),
                ListPreference("morphe_spoof_video_streams_client_type"),
                NonInteractivePreference(
                    key = "morphe_spoof_video_streams_about",
                    summaryKey = null,
                    tag = app.morphe.extension.youtube.settings.preference.SpoofVideoStreamsSideEffectsPreference::class.java,
                ),
                NonInteractivePreference(
                    key = "morphe_spoof_video_streams_sign_in_mweb_about",
                    tag = app.morphe.extension.youtube.settings.preference.SpoofVideoStreamsWebsiteSignInPreference::class.java,
                    selectable = true,
                ),
                SwitchPreference("morphe_spoof_video_streams_av1", summary = true),
                SwitchPreference("morphe_spoof_video_streams_player_js_quack", summary = true),
                ListPreference("morphe_spoof_video_streams_player_js_variant"),
                TextPreference(
                    "morphe_spoof_video_streams_player_js_scriptlets",
                    inputType = InputType.TEXT_MULTI_LINE,
                ),
                TextPreference(
                    "morphe_spoof_video_streams_website_scriptlets",
                    inputType = InputType.TEXT_MULTI_LINE,
                ),
                SwitchPreference("morphe_spoof_video_streams_stats_for_nerds"),
            )
        )
    )

    setExtensionIsPatchIncluded(SharedSpoofVideoStreamsPatch::class.java)

    YouTubeActivityOnCreateFingerprint.hookMethod {
        before {
            runCatching { WebViewCheck.showDialogIfNeeded(it.thisObject as Activity) }
            YouTubeSpoofVideoStreamsPatch.setClientOrderToUse()
        }
    }

    addBuildRequestBodyHook { url, headers, body ->
        SharedSpoofVideoStreamsPatch.fetchStreams(url, headers, body)
    }

    runCatching {
        ::reloadPlayerResponseMethod.hookMethod {
            before { SharedSpoofVideoStreamsPatch.onReloadPlayerResponse() }
        }
    }

    val hasOnesieSelector = runCatching {
        classLoader.loadClass("com.google.android.libraries.youtube.media.interfaces.OnesieResponseSelector\$CppProxy")
        true
    }.getOrDefault(false)
    if (hasOnesieSelector) {
        runCatching {
            OnesieResponseCompatibilityFingerprint.hookMethod {
                before {
                    val arg = it.args.firstOrNull() as? String
                    if (SharedSpoofVideoStreamsPatch.skipOnesieCompatibilityCheck(arg)) {
                        it.result = false
                    }
                }
            }
        }.onFailure { err ->
            PatcherLog.error(err) { "YouTube SpoofVideoStreams: OnesieResponseCompatibilityFingerprint failed" }
        }
    }

    // Replace streaming data & player config in CreateStreamingData.<init>.
    runCatching {
        val getStreamingField = ::createStreamingDataGetField.field.apply { isAccessible = true }
        val videoDetailsFieldOnThis = ::createStreamingDataVideoDetailsField.field.apply { isAccessible = true }
        val playerConfigField = ::createStreamingDataPlayerConfigField.field.apply { isAccessible = true }

        val initMethod = (CreateStreamingDataFingerprint.member as java.lang.reflect.Constructor<*>)
        val playerProtoClass = initMethod.parameterTypes[0]
        val playerProtoDefault = playerProtoClass.getDeclaredField("a").apply { isAccessible = true }.get(null)
        val playerConfigClass = playerConfigField.type
        val playerConfigDefault = playerConfigClass.getDeclaredField("a").apply { isAccessible = true }.get(null)

        val videoDetailsClass = videoDetailsFieldOnThis.type
        val videoIdFieldOnDetails = (videoDetailsClass.declaredFields.firstOrNull {
            it.name == "c" && it.type == String::class.java
        } ?: videoDetailsClass.declaredFields.first {
            !Modifier.isStatic(it.modifiers) && it.type == String::class.java
        }).apply { isAccessible = true }

        val videoDetailsFieldOnProto = playerProtoClass.declaredFields.firstOrNull {
            it.type == videoDetailsClass
        }?.apply { isAccessible = true }

        var protoBaseClass: Class<*>? = playerProtoClass.superclass
        var foundParseFrom: java.lang.reflect.Method? = null
        while (protoBaseClass != null && foundParseFrom == null) {
            foundParseFrom = protoBaseClass.declaredMethods.firstOrNull { m ->
                m.name == "parseFrom" &&
                    m.parameterCount == 2 &&
                    m.parameterTypes[0].isAssignableFrom(playerProtoClass) &&
                    m.parameterTypes[1] == ByteArray::class.java
            }
            if (foundParseFrom == null) protoBaseClass = protoBaseClass.superclass
        }
        val parseFromMethod = foundParseFrom?.apply { isAccessible = true }
            ?: error("parseFrom(proto, byte[]) not found on ${playerProtoClass.name}")
        val toByteArrayMethod = playerConfigClass.getMethod("toByteArray")

        CreateStreamingDataFingerprint.hookMethod {
            before { param ->
                if (!SharedSpoofVideoStreamsPatch.isSpoofingEnabled()) return@before
                val playerProto = param.args.firstOrNull() ?: return@before
                val videoDetails = videoDetailsFieldOnProto?.get(playerProto) ?: return@before
                val videoId = videoIdFieldOnDetails.get(videoDetails) as? String ?: return@before

                val bytes = SharedSpoofVideoStreamsPatch.getStreamingData(videoId, playerProto) ?: return@before
                val parsedProto = parseFromMethod.invoke(null, playerProtoDefault, bytes) ?: return@before
                val newStreamingData = getStreamingField.get(parsedProto) ?: return@before
                getStreamingField.set(playerProto, newStreamingData)

                val origConfig = playerConfigField.get(playerProto)
                val origConfigBytes = origConfig?.let { toByteArrayMethod.invoke(it) as? ByteArray }
                val newConfigBytes = SharedSpoofVideoStreamsPatch.getPlayerConfig(videoId, origConfigBytes) ?: return@before
                val parsedNewConfig = parseFromMethod.invoke(null, playerConfigDefault, newConfigBytes) ?: return@before

                if (SharedSpoofVideoStreamsPatch.hasAndroidMedia(videoId)) {
                    playerConfigField.set(playerProto, parsedNewConfig)
                }
            }
        }
    }.onFailure {
        PatcherLog.error(it) { "YouTube SpoofVideoStreams: CreateStreamingData hook failed" }
    }

    runCatching {
        val urlField = ::buildMediaDataSourceUrlField.field.apply { isAccessible = true }
        val methodField = ::buildMediaDataSourceMethodField.field.apply { isAccessible = true }
        val bodyField = ::buildMediaDataSourceBodyField.field.apply { isAccessible = true }

        BuildMediaDataSourceFingerprint.hookMethod {
            after { param ->
                val uri = urlField.get(param.thisObject) as? Uri ?: return@after
                val httpMethod = methodField.getInt(param.thisObject)
                val body = bodyField.get(param.thisObject) as? ByteArray
                val newBody = SharedSpoofVideoStreamsPatch.removeVideoPlaybackPostBody(uri, httpMethod, body)
                bodyField.set(param.thisObject, newBody)
            }
        }
    }

    runCatching {
        val buildMethod = ::cronetUrlRequestBuildMethod.method
        val builderClass = buildMethod.declaringClass
        val urlField = builderClass.declaredFields.first {
            it.type == String::class.java && Modifier.isFinal(it.modifiers)
        }.apply { isAccessible = true }
        val uploadField = builderClass.declaredFields.first {
            it.type.name == "org.chromium.net.UploadDataProvider"
        }.apply { isAccessible = true }
        val httpMethodField = ::cronetUrlRequestHttpMethodField.field.apply { isAccessible = true }

        ::cronetUrlRequestBuildMethod.hookMethod {
            before { param ->
                val url = urlField.get(param.thisObject) as? String ?: return@before
                if (SharedSpoofVideoStreamsPatch.isPlainStreamRequest(url)) {
                    httpMethodField.set(param.thisObject, "GET")
                    uploadField.set(param.thisObject, null)
                    val limited = SharedSpoofVideoStreamsPatch.limitPlainStreamRange(url)
                    if (limited != null && limited != url) {
                        urlField.set(param.thisObject, limited)
                    }
                }
            }
        }
    }

    runCatching {
        ::priorityDataSourceOpenMethod.hookMethod {
            after { SharedSpoofVideoStreamsPatch.onPriorityDataSourceOpen() }
        }
    }

    runCatching {
        val remainingBytesField = ::cronetReadRemainingBytesField.field.apply { isAccessible = true }
        val readCtor = ::invalidResponseCodeExceptionCtor.constructor
        val dataSpecType = readCtor.parameterTypes[3]
        val dataSourceClass = (CronetDataSourceReadFingerprint.member as java.lang.reflect.Method).declaringClass
        val dataSpecField = dataSourceClass.declaredFields.first { it.type == dataSpecType }.apply { isAccessible = true }
        val pauseCtor = ::priorityTooLowExceptionCtor.constructor

        fun checkStreamResponse(instance: Any) {
            if (SharedSpoofVideoStreamsPatch.isStreamSabrErrorResponse()) {
                val dataSpec = dataSpecField.get(instance)
                throw readCtor.newInstance(503, null, Collections.emptyMap<String, List<String>>(), dataSpec) as Throwable
            }
            val remaining = remainingBytesField.getLong(instance)
            if (SharedSpoofVideoStreamsPatch.isLimitedStreamRangeFinished(remaining)) {
                throw pauseCtor.newInstance(0, 0) as Throwable
            }
        }

        val internalRead = ::cronetReadInternalMethod.method
        val internalReadHook = scopedHook(internalRead) {
            before { param ->
                val buf = param.args.firstOrNull() as? ByteBuffer
                SharedSpoofVideoStreamsPatch.onStreamResponseReadStart(buf)
            }
            after { param ->
                val buf = param.args.firstOrNull() as? ByteBuffer
                SharedSpoofVideoStreamsPatch.onStreamResponseRead(buf)
                checkStreamResponse(param.thisObject)
            }
        }

        listOf(CronetDataSourceReadFingerprint, CronetDataSourceReadBufferFingerprint).forEach { fp ->
            fp.hookMethod {
                before { param ->
                    checkStreamResponse(param.thisObject)
                }
            }
            fp.hookMethod(internalReadHook)
        }
    }

    runCatching {
        ::nerdsStatsVideoFormatBuilderMethod.hookMethod {
            after { param ->
                param.result = SharedSpoofVideoStreamsPatch.appendSpoofedClient(param.result as? String)
            }
        }
    }

    runCatching {
        HlsCurrentTimeFingerprint.hookMethod {
            after { param ->
                val current = param.result as? Boolean ?: return@after
                param.result = SharedSpoofVideoStreamsPatch.fixHLSCurrentTime(current)
            }
        }
    }

    runCatching {
        val sabrMethod = ::mediaFetchSabrMethod.method
        val enumCls = sabrMethod.returnType
        val sabrEnum = enumCls.enumConstants?.firstOrNull {
            (it as Enum<*>).name == "DISABLED_BY_SABR_STREAMING_URI"
        }
        val videoIdField = ::videoStreamingDataIdField.field.apply { isAccessible = true }

        if (sabrEnum != null) {
            ::mediaFetchSabrMethod.hookMethod {
                before { param ->
                    val streamingData = param.args.getOrNull(1) ?: return@before
                    val videoId = videoIdField.get(streamingData) as? String ?: return@before
                    if (SharedSpoofVideoStreamsPatch.disableSABR(videoId)) {
                        param.result = sabrEnum
                    }
                }
            }
        }
    }

    runCatching {
        ::mediaSessionFlagMethods.dexMethodList.forEach {
            it.hookMethod {
                after { param ->
                    param.result = SharedSpoofVideoStreamsPatch.useMediaSessionFeatureFlag(param.result as Boolean)
                }
            }
        }
    }

    if (is_21_35_or_greater) {
        runCatching {
            listOf(
                ::softwareAv1FeatureFlagMethod to { orig: Any -> YouTubeSpoofVideoStreamsPatch.useSoftwareAv1(orig as Boolean) },
                ::softwareAv1MaxSizeMethod to { orig: Any -> YouTubeSpoofVideoStreamsPatch.getSoftwareAv1MaxSize(orig as Int) },
                ::softwareAv1AppConfigMethod to { orig: Any -> YouTubeSpoofVideoStreamsPatch.useSoftwareAv1(orig as Boolean) },
            ).forEach { (methodProp, transform) ->
                methodProp.hookMethod {
                    after { param ->
                        val orig = param.result ?: return@after
                        param.result = transform(orig)
                    }
                }
            }

            // Only the config of the video is changed, which is the first boolean field read.
            val firstBoolField = ::softwareAv1VideoConfigBoolField.field.apply { isAccessible = true }
            ::softwareAv1VideoConfigMethod.hookMethod {
                before { param ->
                    val target = param.thisObject ?: return@before
                    val orig = firstBoolField.getBoolean(target)
                    val updated = YouTubeSpoofVideoStreamsPatch.useSoftwareAv1(orig)
                    if (updated != orig) {
                        firstBoolField.setBoolean(target, updated)
                    }
                }
            }

            // Note: Do not hook Integer.valueOf(int) via Xposed/LSPosed; boxing MethodHookParam.args
            // invokes Integer.valueOf(int) inside the hook dispatcher and causes StackOverflowError.
        }.onFailure {
            PatcherLog.info(it) { "SpoofVideoStreams: Software AV1 hook skipped" }
        }
    }
}

private val softwareAv1FeatureFlagMethod = findMethodDirect {
    SoftwareAv1ConditionsFingerprint.instructionMatches[1].instruction.methodRef!!
}

private val softwareAv1MaxSizeMethod = findMethodDirect {
    SoftwareAv1ConditionsFingerprint.instructionMatches[2].instruction.methodRef!!
}

private val softwareAv1AppConfigMethod = findMethodDirect {
    SoftwareAv1ConditionsFingerprint.instructionMatches[3].instruction.methodRef!!
}

private val softwareAv1VideoConfigMethod = findMethodDirect {
    SoftwareAv1ConditionsFingerprint.instructionMatches.last().instruction.methodRef!!
}

private val softwareAv1VideoConfigBoolField = findFieldDirect {
    val m = SoftwareAv1ConditionsFingerprint.instructionMatches.last().instruction.methodRef!!
    Fingerprint(
        definingClass = "L" + m.className.replace('.', '/') + ";",
        name = m.name,
        returnType = "Z",
        parameters = emptyList(),
        filters = listOf(fieldAccess(opcode = Opcode.IGET_BOOLEAN))
    ).instructionMatches.first().instruction.fieldRef!!
}

private object SoftwareAv1ConditionsFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("L", "L", "L", "Ljava/lang/StringBuilder;"),
    filters = listOf(
        methodCall(definingClass = "Landroidx/media3/decoder/av1/Dav1dLibrary;", name = "isAvailable"),
        methodCall(returnType = "Z", parameters = listOf()),
        methodCall(returnType = "I", parameters = listOf()),
        methodCall(returnType = "Z", parameters = listOf()),
        fieldAccess(opcode = Opcode.IGET_BOOLEAN),
        methodCall(returnType = "Z", parameters = listOf())
    )
)

private object SoftwareAv1FrameRateFingerprint : Fingerprint(
    filters = listOf(
        literal(45831672L),
        methodCall(
            definingClass = "Ljava/lang/Integer;",
            name = "valueOf",
            parameters = listOf("I"),
            location = MatchAfterWithin(12)
        )
    )
)
