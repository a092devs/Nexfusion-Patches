package io.github.a092devs.nexfusion.morphe.youtube.video.quality

import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.accessFlags
import io.github.a092devs.nexfusion.morphe.anyInstruction
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findFieldFromToString
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.fingerprint
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.opcodes
import io.github.a092devs.nexfusion.morphe.parameters
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.resourceMappings
import io.github.a092devs.nexfusion.morphe.returns
import io.github.a092devs.nexfusion.morphe.string

internal const val FIXED_RESOLUTION_STRING = ", initialPlaybackVideoQualityFixedResolution="

/**
 * Client ABR state of the SABR requests sent while the video plays (upstream 3731d97f6).
 */
internal const val CLIENT_ABR_STATE_CLASS =
    "Lcom/google/android/apps/youtube/proto/ClientAbrStateOuterClass\$ClientAbrState;"

internal object ClientAbrStateFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = CLIENT_ABR_STATE_CLASS,
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = CLIENT_ABR_STATE_CLASS,
            type = "Lcom/google/android/apps/youtube/proto/streaming/MediaCapabilitiesOuterClass\$MediaCapabilities;"
        )
    )
)

internal object PlaybackStartParametersToStringFingerprint : Fingerprint(
    name = "toString",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
    filters = listOf(
        string(FIXED_RESOLUTION_STRING)
    )
)

val InitialResolutionField = findFieldDirect {
    PlaybackStartParametersToStringFingerprint().findFieldFromToString(FIXED_RESOLUTION_STRING)
}

val PlaybackStartParametersInit = findMethodDirect {
    Fingerprint(
        classFingerprint = PlaybackStartParametersToStringFingerprint,
        name = "<init>",
        filters = listOf(
            fieldAccess(
                opcode = Opcode.IPUT_OBJECT,
                reference = InitialResolutionField()
            )
        )
    )()
}

val videoQualityItemOnClickParentFingerprint = fingerprint {
    returns("V")
    strings("VIDEO_QUALITIES_MENU_BOTTOM_SHEET_FRAGMENT")
}

/**
 * Resolves to class found in [videoQualityItemOnClickFingerprint].
 */
val videoQualityItemOnClickFingerprint = fingerprint {
    classFingerprint(videoQualityItemOnClickParentFingerprint)
    methodMatcher { name = "onItemClick" }
}

val videoQualityBottomSheetListFragmentTitle
    get() = resourceMappings[
        "layout",
        "video_quality_bottom_sheet_list_fragment_title",
    ]

val videoQualityMenuViewInflateFingerprint = findMethodListDirect {
    // two matches in versions 20.43.32
    // one match in versions <=v20.42.xx
    findMethod {
        matcher {
            accessFlags(AccessFlags.PUBLIC, AccessFlags.FINAL)
            returns("L")
            parameters("L", "L", "L")
            opcodes(
                Opcode.INVOKE_SUPER,
                Opcode.CONST,
                Opcode.CONST_4,
                Opcode.INVOKE_VIRTUAL,
                Opcode.MOVE_RESULT_OBJECT,
                Opcode.CONST,
                Opcode.INVOKE_VIRTUAL,
                Opcode.MOVE_RESULT_OBJECT,
                Opcode.CONST_16,
                Opcode.INVOKE_VIRTUAL,
                Opcode.CONST,
                Opcode.INVOKE_VIRTUAL,
                Opcode.MOVE_RESULT_OBJECT,
                Opcode.CHECK_CAST,
            )
            literal { videoQualityBottomSheetListFragmentTitle }
        }
    }
}

val ShowVideoQualityQuickMenuFingerprint = findMethodListDirect {
    val matcher = Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        strings = listOf("VIDEO_QUALITIES_QUICK_MENU_BOTTOM_SHEET_FRAGMENT"),
        filters = listOf(
            opcode(Opcode.MOVE_RESULT),
            opcode(
                opcode = Opcode.IF_NEZ,
                location = MatchAfterWithin(3)
            ),
            methodCall(
                opcode = Opcode.INVOKE_VIRTUAL,
                name = "getSupportFragmentManager",
                location = MatchAfterWithin(3)
            ),
            methodCall(
                opcode = Opcode.INVOKE_VIRTUAL,
                parameters = listOf("L", "Ljava/lang/String;"),
                returnType = "V",
                location = MatchAfterWithin(5)
            )
        )
    ).buildMethodMatcher()
    findMethod { matcher(matcher) }
}

internal object ShortsQualityMenuFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf("Z"),
    returnType = "V",
    filters = listOf(
        fieldAccess( // If the menu has qualities to select.
            opcode = Opcode.IGET_BOOLEAN,
            definingClass = "this",
            type = "Z"
        ),
        resourceLiteral(
            type = ResourceType.STRING,
            name = "video_quality_unavailable_announcement"
        )
    )
)

internal val ShortsQualityAvailableField = findFieldDirect {
    val cls = ShortsQualityMenuFingerprint().declaredClass!!
    ShortsQualityMenuFingerprint().usingFields.first {
        it.field.declaredClassName == cls.name && it.field.typeName == "boolean"
    }.field
}

internal object QualityMenuConstructorFingerprint : Fingerprint(
    classFingerprint = ShortsQualityMenuFingerprint,
    name = "<init>",
    filters = listOf(
        methodCall(definingClass = "Ljava/lang/Object;", name = "<init>")
    )
)

internal object QualityListMenuFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    filters = listOf(
        string("VIDEO_QUALITIES_MENU_BOTTOM_SHEET_FRAGMENT")
    )
)

internal object QualityListMenuViewFingerprint : Fingerprint(
    classFingerprint = QualityListMenuFingerprint,
    returnType = "Landroid/view/View;",
    parameters = listOf("Landroid/view/LayoutInflater;", "Landroid/view/ViewGroup;", "Landroid/os/Bundle;"),
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_INTERFACE,
            returnType = "Landroid/view/View;",
            parameters = listOf("Landroid/view/LayoutInflater;", "Landroid/view/ViewGroup;", "Landroid/os/Bundle;")
        )
    )
)

internal object QualityListStyleFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("[L", "I", "Z"),
    filters = listOf(
        string("menu_item_video_quality"),
        fieldAccess(
            opcode = Opcode.IPUT,
            type = "I"
        ),
        opcode(Opcode.IF_NE, location = MatchAfterImmediately()),
        opcode(Opcode.NEW_INSTANCE, location = MatchAfterImmediately()),
        opcode(Opcode.NEW_INSTANCE, location = MatchAfterWithin(4))
    )
)

internal val QualityMenuControllerStyleField = findFieldDirect {
    val cls = QualityListStyleFingerprint().declaredClass!!
    val ctor = cls.findMethod { matcher { name = "<init>" } }.single()
    ctor.usingFields.first {
        it.field.declaredClassName == cls.name && it.field.typeName == "int"
    }.field
}

internal val QualityMenuStyleCheckMethod = findMethodDirect {
    val cls = QualityListStyleFingerprint().declaredClass!!
    cls.findMethod {
        matcher {
            modifiers = java.lang.reflect.Modifier.STATIC
            returnType = "boolean"
            paramTypes("int", "boolean")
        }
    }.single()
}

internal object SheetWindowLayoutFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(definingClass = "Landroid/app/Dialog;", name = "getWindow"),
        methodCall(definingClass = "Landroid/content/res/TypedArray;", name = "getDimension"),
        methodCall(definingClass = "Landroid/view/Window;", name = "setLayout"),
        methodCall(definingClass = "Landroid/view/Window;", name = "setBackgroundDrawable")
    )
)

internal object VideoQualitySettingEnumFingerprint : Fingerprint(
    name = "<clinit>",
    filters = listOf(
        string("VIDEO_QUALITY_SETTING_ADVANCED_MENU"),
        fieldAccess(
            opcode = Opcode.SPUT_OBJECT,
            definingClass = "this",
            location = MatchAfterWithin(5)
        )
    )
)

internal val VideoQualityAdvancedMenuField = findFieldDirect {
    VideoQualitySettingEnumFingerprint.instructionMatches.last().instruction.fieldRef!!
}

internal val VideoQualitySettingMethod = findMethodDirect {
    val settingType = "L${VideoQualityAdvancedMenuField(this).declaredClassName.replace('.', '/')};"
    Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = settingType,
        parameters = listOf("Ljava/lang/String;"),
        filters = listOf(
            methodCall(
                definingClass = "Ljava/util/Map;",
                name = "get"
            ),
            checkCast(settingType)
        )
    )()
}

internal object LastSelectedVideoQualityConstructorFingerprint : Fingerprint(
    name = "<init>",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    parameters = listOf("L", "I", "L"),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IPUT_WIDE,
            definingClass = "this",
            type = "J"
        ),
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this",
            type = "Ljava/lang/String;"
        ),
        string("last_playback_start_timestamp"),
        fieldAccess(
            opcode = Opcode.IPUT_WIDE,
            definingClass = "this",
            type = "J"
        ),
        fieldAccess(
            opcode = Opcode.IPUT,
            definingClass = "this",
            type = "I"
        ),
        fieldAccess(
            opcode = Opcode.IPUT,
            definingClass = "this",
            type = "I"
        )
    )
)

internal val LastSelectedSelectedTimeField = findFieldDirect {
    LastSelectedVideoQualityConstructorFingerprint.instructionMatches[0].instruction.fieldRef!!
}

internal val LastSelectedVideoIdField = findFieldDirect {
    LastSelectedVideoQualityConstructorFingerprint.instructionMatches[1].instruction.fieldRef!!
}

internal val LastSelectedPlaybackStartTimeField = findFieldDirect {
    LastSelectedVideoQualityConstructorFingerprint.instructionMatches[3].instruction.fieldRef!!
}

internal val LastSelectedResolutionField = findFieldDirect {
    LastSelectedVideoQualityConstructorFingerprint.instructionMatches[4].instruction.fieldRef!!
}

internal val LastSelectedDirectionField = findFieldDirect {
    LastSelectedVideoQualityConstructorFingerprint.instructionMatches[5].instruction.fieldRef!!
}

private fun videoQualityConstraintFingerprint(
    lastSelectedType: String,
    settingDefiningClass: String,
    settingMethodName: String,
) = Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf("Z", "L", "Ljava/lang/String;", "L"),
    filters = listOf(
        methodCall(returnType = lastSelectedType),
        methodCall(
            definingClass = settingDefiningClass,
            name = settingMethodName
        )
    )
)

internal val VideoQualityConstraintMethod = findMethodDirect {
    val lastSelectedType = "L${LastSelectedResolutionField(this).declaredClassName.replace('.', '/')};"
    val setting = VideoQualitySettingMethod(this)
    val settingClass = "L${setting.declaredClassName.replace('.', '/')};"
    videoQualityConstraintFingerprint(lastSelectedType, settingClass, setting.name)()
}

internal val VideoQualityConstraintGetLastSelectedMethod = findMethodDirect {
    val lastSelectedType = "L${LastSelectedResolutionField(this).declaredClassName.replace('.', '/')};"
    val setting = VideoQualitySettingMethod(this)
    val settingClass = "L${setting.declaredClassName.replace('.', '/')};"
    videoQualityConstraintFingerprint(lastSelectedType, settingClass, setting.name)
        .instructionMatches[0].instruction.methodRef!!
}

internal object MorpheVideoIdParentFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "[L",
    parameters = listOf("L"),
    filters = listOf(
        literal(524288L)
    )
)

internal object MorpheVideoIdFingerprint : Fingerprint(
    classFingerprint = MorpheVideoIdParentFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_INTERFACE, returnType = "Ljava/lang/String;"),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
        anyInstruction(
            methodCall(definingClass = "Ljava/util/Map;", name = "put"),
            methodCall(
                opcode = Opcode.INVOKE_VIRTUAL,
                returnType = "V",
                parameters = listOf("Ljava/lang/String;", "L")
            ),
            location = MatchAfterWithin(6)
        ),
        opcode(Opcode.RETURN_VOID, location = MatchAfterImmediately())
    )
)

internal val PlayingVideoCpnMethod = findMethodDirect {
    MorpheVideoIdFingerprint()
}

internal val PlayingVideoCpnField = findFieldDirect {
    val vidMethod = PlayingVideoCpnMethod(this)
    val defClass = "L${vidMethod.declaredClassName.replace('.', '/')};"
    val paramType = "L${vidMethod.paramTypeNames.first().replace('.', '/')};"
    Fingerprint(
        definingClass = defClass,
        name = vidMethod.name,
        returnType = "V",
        parameters = listOf(paramType),
        filters = listOf(
            fieldAccess(
                opcode = Opcode.IGET_OBJECT,
                definingClass = paramType,
                type = "Ljava/lang/String;"
            ),
            fieldAccess(
                opcode = Opcode.IPUT_OBJECT,
                definingClass = "this",
                type = "Ljava/lang/String;",
                location = MatchAfterImmediately()
            )
        )
    ).instructionMatches[1].instruction.fieldRef!!
}

internal object PlaybackControllerSetVideoFormatsFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf("Z"),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            definingClass = "this",
            type = "Lcom/google/android/libraries/youtube/media/interfaces/PlaybackController;"
        ),
        opcode(Opcode.IF_NEZ, location = MatchAfterImmediately()),
        opcode(Opcode.IF_EQZ, location = MatchAfterWithin(3)),
        opcode(Opcode.SGET_OBJECT, location = MatchAfterImmediately())
    )
)

internal object AsyncMediaFetchControllerSetVideoFormatsFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("L", "Z"),
    filters = listOf(
        literal(45779716L)
    )
)

internal object QualityPlaybackStartDescriptorToStringFingerprint : Fingerprint(
    name = "toString",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/String;",
    filters = listOf(
        methodCall(smali = "Ljava/util/Locale;->getDefault()Ljava/util/Locale;"),
        methodCall(returnType = "Ljava/lang/String;", parameters = listOf()),
        string("PlaybackStartDescriptor:\n  VideoId:%s\n  PlaylistId:%s\n  Index:%d\n  VideoIds:%s")
    )
)

internal val PlaybackStartDescriptorVideoIdMethod = findMethodDirect {
    QualityPlaybackStartDescriptorToStringFingerprint.instructionMatches[1].instruction.methodRef!!
}

internal val PlaybackStartParametersInitialResolutionMethod = findMethodDirect {
    val initRes = InitialResolutionField(this)
    Fingerprint(
        returnType = "Ljava/lang/Integer;",
        parameters = listOf(),
        filters = listOf(
            fieldAccess(
                opcode = Opcode.IGET_OBJECT,
                reference = initRes
            ),
            methodCall(definingClass = "Lj$/util/Optional;", name = "orElse"),
            checkCast("Ljava/lang/Integer;")
        )
    )()
}

internal val PlayerPlaybackStartDescriptorPlayerField = findFieldDirect {
    val initResMethod = PlaybackStartParametersInitialResolutionMethod(this)
    val descriptorType = "L${QualityPlaybackStartDescriptorToStringFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        definingClass = "L${initResMethod.declaredClassName.replace('.', '/')};",
        filters = listOf(
            fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this"),
            methodCall(returnType = descriptorType, parameters = listOf(), location = MatchAfterImmediately())
        )
    ).instructionMatches[0].instruction.fieldRef!!
}

internal val PlayerPlaybackStartDescriptorMethod = findMethodDirect {
    val initResMethod = PlaybackStartParametersInitialResolutionMethod(this)
    val descriptorType = "L${QualityPlaybackStartDescriptorToStringFingerprint().declaredClass!!.name.replace('.', '/')};"
    Fingerprint(
        definingClass = "L${initResMethod.declaredClassName.replace('.', '/')};",
        filters = listOf(
            fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this"),
            methodCall(returnType = descriptorType, parameters = listOf(), location = MatchAfterImmediately())
        )
    ).instructionMatches[1].instruction.methodRef!!
}

private fun qualityMenuSelectedFingerprint(dexkit: org.luckypray.dexkit.DexKitBridge): Fingerprint {
    val settingType = "L${VideoQualityAdvancedMenuField(dexkit).declaredClassName.replace('.', '/')};"
    val eventClass = Fingerprint(
        name = "<init>",
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
        filters = listOf(
            fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = settingType),
            literal(-2)
        )
    ).let { with(dexkit) { it().declaredClass!!.name } }
    val eventType = "L${eventClass.replace('.', '/')};"
    return Fingerprint(
        filters = listOf(
            methodCall(definingClass = "Lj$/util/Optional;", name = "orElse"),
            fieldAccess(opcode = Opcode.IGET, definingClass = eventType, type = "I", location = MatchAfterWithin(8)),
            methodCall(definingClass = "Lj$/util/stream/Stream;", name = "filter", location = MatchAfterWithin(8)),
            methodCall(definingClass = "Lj$/util/Optional;", name = "orElse", location = MatchAfterWithin(5)),
            fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = eventType, type = settingType)
        )
    )
}

internal val QualityMenuSelectedQualityMethod = findMethodDirect {
    qualityMenuSelectedFingerprint(this)()
}

internal val QualityMenuEventResField = findFieldDirect {
    qualityMenuSelectedFingerprint(this).instructionMatches[1].instruction.fieldRef!!
}

internal val QualityMenuEventSettingField = findFieldDirect {
    qualityMenuSelectedFingerprint(this).instructionMatches.last().instruction.fieldRef!!
}

internal object OfflineVideoStreamUriFingerprint : Fingerprint(
    filters = listOf(
        literal(45368475),
        literal(18000000)
    )
)

internal object OfflineVideoLookupFingerprint : Fingerprint(
    classFingerprint = OfflineVideoStreamUriFingerprint,
    filters = listOf(
        methodCall(
            definingClass = "Lcom/google/common/util/concurrent/ListenableFuture;",
            name = "get"
        )
    )
)

internal object OfflineVideoOriginFingerprint : Fingerprint(
    name = "<clinit>",
    strings = listOf("AUTO_OFFLINE", "EMERGENCY_BUFFER")
)

internal val OfflineVideoOriginField = findFieldDirect {
    val originEnumType = "L${OfflineVideoOriginFingerprint().declaredClass!!.name.replace('.', '/')};"
    val lookupReturnType = "L${OfflineVideoLookupFingerprint().returnTypeName.replace('.', '/')};"
    Fingerprint(
        definingClass = lookupReturnType,
        name = "<init>",
        filters = listOf(
            fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = originEnumType)
        )
    ).instructionMatches.first().instruction.fieldRef!!
}
