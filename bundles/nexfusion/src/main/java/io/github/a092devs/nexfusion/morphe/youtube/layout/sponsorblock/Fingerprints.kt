package io.github.a092devs.nexfusion.morphe.youtube.layout.sponsorblock

import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.OpcodesFilter
import io.github.a092devs.nexfusion.morphe.ResourceType
import io.github.a092devs.nexfusion.morphe.checkCast
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findClassDirect
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.resourceLiteral
import io.github.a092devs.nexfusion.morphe.resourceMappings
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.shared.seekbarFingerprint

internal object AppendTimeFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(
        "Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;"
    ),
    filters = OpcodesFilter.opcodesToFilters(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.CHECK_CAST,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT,
    ),
)

val SponsorBarRect = findFieldDirect {
    val clazz = seekbarFingerprint().declaredClass!!
    clazz.findMethod {
        matcher {
            addInvoke {
                name = "invalidate"
                paramTypes("android.graphics.Rect")
            }
        }
    }.single().usingFields.last { it.field.typeName == "android.graphics.Rect" }.field
}


val inset_overlay_view_layout get() = resourceMappings["id", "inset_overlay_view_layout"]

val controlsOverlayFingerprint = findMethodDirect {
    findMethod {
        matcher {
            addUsingNumber(inset_overlay_view_layout)
            paramCount = 0
            returnType = "void"
        }
    }.single()
}

internal object AdProgressTextViewVisibilityFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Z"),
    filters = listOf(
        fieldAccess(
            opcode = Opcode.IGET_OBJECT,
            type = "Ljava/lang/Object;"
        ),
        opcode(opcode = Opcode.CHECK_CAST, location = MatchAfterWithin(4)),
    ),
    custom = {
        addInvoke {
            descriptor =
                "Lcom/google/android/libraries/youtube/ads/player/ui/AdProgressTextView;->setVisibility(I)V"
        }
    }
)

val AdProgressTextField = findFieldDirect {
    AdProgressTextViewVisibilityFingerprint.instructionMatches[0].instruction.fieldRef!!
}

internal object TimelineMarkerFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    name = "toString",
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
    strings = listOf("TimelineMarker[title=", ", startMillis=", ", endMillis="),
)

internal object TimelineMarkersArrayFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "[L",
    parameters = listOf("L"),
    filters = listOf(
        checkCast(type = "[L"),
        opcode(Opcode.RETURN_OBJECT),
    ),
)

internal object TimelineMarkerStoreConstructorFingerprint : Fingerprint(
    classFingerprint = TimelineMarkersArrayFingerprint,
    name = "<init>",
    returnType = "V",
    filters = listOf(
        opcode(Opcode.RETURN_VOID),
    ),
)

internal object SetTimelineMarkersFingerprint : Fingerprint(
    classFingerprint = TimelineMarkersArrayFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Ljava/lang/String;", "L", "L"),
    filters = listOf(
        methodCall(smali = "Lj$/util/DesugarCollections;->synchronizedMap(Ljava/util/Map;)Ljava/util/Map;"),
    ),
)

internal object SetTimelineMarkersVisibleFingerprint : Fingerprint(
    classFingerprint = TimelineMarkersArrayFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Z"),
    filters = listOf(
        opcode(Opcode.IF_EQZ),
    ),
)

internal object ClearTimelineMarkersFingerprint : Fingerprint(
    classFingerprint = TimelineMarkersArrayFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(smali = "Ljava/util/Deque;->clear()V"),
    ),
)

internal val chapterMarkerEnumField = findFieldDirect {
    val enumType = TimelineMarkersArrayFingerprint().paramTypes[0].name
    findMethod {
        matcher {
            declaredClass(enumType)
            name("<clinit>")
            usingStrings("CHAPTER")
        }
    }.single().usingFields.first { it.field.typeSign.contains(enumType.substringAfterLast('.')) }.field
}

internal val timelineMarkerConstructorMethod = findMethodDirect {
    val markerCls = TimelineMarkerFingerprint().declaredClass!!.name
    findMethod {
        matcher {
            declaredClass(markerCls)
            name("<init>")
            paramTypes("long", "long", "int", "java.lang.CharSequence", null)
        }
    }.single()
}

internal val timelineMarkerListClass = findClassDirect {
    SetTimelineMarkersFingerprint().paramTypes[2]
}

internal val timelineMarkerListConstructorMethod = findMethodDirect {
    val listCls = SetTimelineMarkersFingerprint().paramTypes[2].name
    findMethod {
        matcher {
            declaredClass(listCls)
            name("<init>")
            paramTypes("java.util.List")
        }
    }.single()
}

internal val timelineMarkerListField = findFieldDirect {
    val listCls = SetTimelineMarkersFingerprint().paramTypes[2].name
    findMethod {
        matcher {
            declaredClass(listCls)
            name("<init>")
            paramTypes("java.util.List")
        }
    }.single().usingFields.first().field
}

internal val timelineMarkerTitleField = findFieldDirect {
    TimelineMarkerFingerprint().usingFields.first { it.field.typeSign == "Ljava/lang/CharSequence;" }.field
}

internal val timelineMarkerStartMillisField = findFieldDirect {
    TimelineMarkerFingerprint().usingFields.filter { it.field.typeSign == "J" }[0].field
}

internal val timelineMarkerEndMillisField = findFieldDirect {
    TimelineMarkerFingerprint().usingFields.filter { it.field.typeSign == "J" }[1].field
}

internal val chapterTitleUpdateMethod = findMethodDirect {
    val enumDesc = TimelineMarkersArrayFingerprint().paramTypes[0].descriptor
    findMethod {
        matcher {
            returnType("void")
            paramTypes(enumDesc)
            addInvoke {
                declaredClass("j$.util.Optional")
                name("empty")
            }
            addInvoke {
                declaredClass("android.text.TextUtils")
                name("isEmpty")
            }
        }
    }.single()
}

internal val chapterListConstructorMethod = findMethodDirect {
    val enumDesc = TimelineMarkersArrayFingerprint().paramTypes[0].descriptor
    val updateMethod = findMethod {
        matcher {
            returnType("void")
            paramTypes(enumDesc)
            addInvoke {
                declaredClass("j$.util.Optional")
                name("empty")
            }
            addInvoke {
                declaredClass("android.text.TextUtils")
                name("isEmpty")
            }
        }
    }.single()
    val chapterListOwnerDesc = updateMethod.usingFields.first {
        it.field.typeSign.startsWith("L")
    }.field.declaredClass!!.name
    findMethod {
        matcher {
            declaredClass(chapterListOwnerDesc)
            name("<init>")
            paramTypes("java.util.List", "java.util.List", null)
        }
    }.single()
}

internal object ChapterTitleControllerFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Landroid/view/View;"),
    filters = listOf(
        resourceLiteral(ResourceType.ID, "time_bar_chapter_title"),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, name = "findViewById", location = MatchAfterWithin(3)),
    ),
)
