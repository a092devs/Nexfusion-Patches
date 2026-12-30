/*
 * Copyright 2026 NexFusion contributors
 */

package io.github.a092devs.nexfusion.morphe.music.video.quality

import app.morphe.extension.music.patches.RememberVideoQualityPatch
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XC_MethodHook.MethodHookParam
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchFirst
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import java.lang.reflect.Modifier

private object VideoQualityFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    parameters = listOf("I", "L", "Ljava/lang/String;", "Z", "L"),
)

private val videoQualityItemOnClickMethod = findMethodDirect {
    val qDesc = VideoQualityFingerprint.run().declaredClass!!.descriptor
    Fingerprint(
        name = "onItemClick",
        returnType = "V",
        parameters = listOf(
            "Landroid/widget/AdapterView;",
            "Landroid/view/View;",
            "I",
            "J",
        ),
        filters = listOf(
            fieldAccess(opcode = Opcode.IGET, definingClass = qDesc, type = "I"),
            methodCall(
                opcode = Opcode.INVOKE_INTERFACE,
                parameters = listOf("I"),
                returnType = "V",
                location = MatchAfterImmediately(),
            ),
        ),
    ).run()
}

private val videoQualityMenuSetQualitiesMethod = findMethodDirect {
    val qDesc = VideoQualityFingerprint.run().declaredClass!!.descriptor
    val fp = Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf("[$qDesc", "I", "Z"),
        filters = listOf(
            fieldAccess(
                opcode = Opcode.IPUT_OBJECT,
                definingClass = "this",
                type = "[$qDesc",
                location = MatchFirst(),
            ),
            fieldAccess(
                opcode = Opcode.IPUT,
                definingClass = "this",
                type = "I",
                location = MatchAfterImmediately(),
            ),
            fieldAccess(
                opcode = Opcode.IPUT_BOOLEAN,
                definingClass = "this",
                type = "Z",
                location = MatchAfterImmediately(),
            ),
        ),
    )
    fp.run()
}

private object PlaybackStartParametersToStringFingerprint : Fingerprint(
    name = "toString",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
    filters = listOf(string(", initialPlaybackVideoQualityFixedResolution=")),
)

private val initialQualityResolutionField = findFieldDirect {
    val m = PlaybackStartParametersToStringFingerprint.run()
    val cls = m.declaredClass!!
    cls.fields.first { !Modifier.isStatic(it.modifiers) && it.typeName.contains("Optional") }
}

private object PlaybackStartParametersConstructorFingerprint : Fingerprint(
    classFingerprint = PlaybackStartParametersToStringFingerprint,
    name = "<init>",
)

private val qualityResolutionField = findFieldDirect {
    val qDesc = VideoQualityFingerprint.run().declaredClass!!.descriptor
    Fingerprint(
        name = "onItemClick",
        returnType = "V",
        parameters = listOf("Landroid/widget/AdapterView;", "Landroid/view/View;", "I", "J"),
        filters = listOf(
            fieldAccess(opcode = Opcode.IGET, definingClass = qDesc, type = "I"),
            methodCall(opcode = Opcode.INVOKE_INTERFACE, parameters = listOf("I"), returnType = "V", location = MatchAfterImmediately()),
        ),
    ).also { it.run() }.instructionMatches[0].instruction.fieldRef!!
}

private val setQualityListenerMethod = findMethodDirect {
    val qDesc = VideoQualityFingerprint.run().declaredClass!!.descriptor
    Fingerprint(
        name = "onItemClick",
        returnType = "V",
        parameters = listOf("Landroid/widget/AdapterView;", "Landroid/view/View;", "I", "J"),
        filters = listOf(
            fieldAccess(opcode = Opcode.IGET, definingClass = qDesc, type = "I"),
            methodCall(opcode = Opcode.INVOKE_INTERFACE, parameters = listOf("I"), returnType = "V", location = MatchAfterImmediately()),
        ),
    ).also { it.run() }.instructionMatches[1].instruction.methodRef!!
}

private val menuQualitiesField = findFieldDirect {
    val qDesc = VideoQualityFingerprint.run().declaredClass!!.descriptor
    Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf("[$qDesc", "I", "Z"),
        filters = listOf(
            fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = "[$qDesc", location = MatchFirst()),
            fieldAccess(opcode = Opcode.IPUT, definingClass = "this", type = "I", location = MatchAfterImmediately()),
            fieldAccess(opcode = Opcode.IPUT_BOOLEAN, definingClass = "this", type = "Z", location = MatchAfterImmediately()),
        ),
    ).also { it.run() }.instructionMatches[0].instruction.fieldRef!!
}

private val menuQualityIndexField = findFieldDirect {
    val qDesc = VideoQualityFingerprint.run().declaredClass!!.descriptor
    Fingerprint(
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf("[$qDesc", "I", "Z"),
        filters = listOf(
            fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = "[$qDesc", location = MatchFirst()),
            fieldAccess(opcode = Opcode.IPUT, definingClass = "this", type = "I", location = MatchAfterImmediately()),
            fieldAccess(opcode = Opcode.IPUT_BOOLEAN, definingClass = "this", type = "Z", location = MatchAfterImmediately()),
        ),
    ).also { it.run() }.instructionMatches[1].instruction.fieldRef!!
}

val RememberVideoQuality = patch(
    name = "Remember video quality",
    description = "Remembers the last selected video quality and applies default quality on Wi-Fi and mobile networks.",
    use = false,
) {
    runCatching {
        MusicVideoIdFingerprint.memberOrNull?.let { member ->
            XposedBridge.hookMethod(member, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val videoId = param.args.firstOrNull { it is String } as? String ?: return
                    RememberVideoQualityPatch.newVideoStarted(videoId)
                }
            })
        }
    }.onFailure { PatcherLog.info(it) { "NexFusion YT Music: Remember video quality hook skipped" } }

    try {
        val initField = ::initialQualityResolutionField.field.apply { isAccessible = true }
        PlaybackStartParametersConstructorFingerprint.hookMethod {
            after { param ->
                val obj = param.thisObject ?: return@after
                @Suppress("UNCHECKED_CAST")
                val orig = initField.get(obj) as? `j$`.util.Optional<Int> ?: return@after
                val updated = RememberVideoQualityPatch.getInitialVideoQuality(orig)
                if (updated !== orig) {
                    initField.set(obj, updated)
                }
            }
        }
    } catch (t: Throwable) {
        PatcherLog.info(t) { "YTMusic: getInitialVideoQuality hook skipped" }
    }

    try {
        val resField = ::qualityResolutionField.field.apply { isAccessible = true }
        val qualityCls = resField.declaringClass
        val nameField = qualityCls.declaredFields.single { it.type == String::class.java }.apply { isAccessible = true }
        val setQualityMethod = ::setQualityListenerMethod.method.apply { isAccessible = true }
        val qualitiesField = ::menuQualitiesField.field.apply { isAccessible = true }
        val qualityIndexField = ::menuQualityIndexField.field.apply { isAccessible = true }
        val menuCls = qualitiesField.declaringClass
        val listenerField = menuCls.declaredFields.single {
            !Modifier.isStatic(it.modifiers) && it.type == setQualityMethod.declaringClass
        }.apply { isAccessible = true }

        fun wrapQuality(q: Any): RememberVideoQualityPatch.VideoQualityInterface =
            object : RememberVideoQualityPatch.VideoQualityInterface {
                override fun patch_getResolution(): Int = resField.getInt(q)
                override fun patch_getQualityName(): String = nameField.get(q) as? String ?: ""
            }

        ::videoQualityMenuSetQualitiesMethod.hookMethod {
            before { param ->
                val rawArr = param.args.getOrNull(0) as? Array<*> ?: return@before
                val index = param.args.getOrNull(1) as? Int ?: return@before
                val menuObj = param.thisObject ?: return@before
                val wrappedArr = Array(rawArr.size) { i ->
                    rawArr[i]?.let { wrapQuality(it) }
                }
                val menuWrapper = object : RememberVideoQualityPatch.VideoQualityMenuInterface {
                    override fun patch_setQuality(resolution: Int) {
                        val listener = listenerField.get(menuObj) ?: return
                        setQualityMethod.invoke(listener, resolution)
                    }

                    override fun patch_getQualities(): Array<RememberVideoQualityPatch.VideoQualityInterface?>? {
                        val arr = qualitiesField.get(menuObj) as? Array<*> ?: return null
                        return Array(arr.size) { i -> arr[i]?.let { wrapQuality(it) } }
                    }

                    override fun patch_getQualityIndex(): Int = qualityIndexField.getInt(menuObj)
                }
                param.args[1] = RememberVideoQualityPatch.setVideoQuality(wrappedArr, menuWrapper, index)
            }
        }

        ::videoQualityItemOnClickMethod.hookMethod {
            before { param ->
                val adapterView = param.args.getOrNull(0) as? android.widget.AdapterView<*> ?: return@before
                val pos = param.args.getOrNull(2) as? Int ?: return@before
                val item = adapterView.adapter?.getItem(pos) ?: return@before
                if (qualityCls.isInstance(item)) {
                    RememberVideoQualityPatch.userChangedQuality(resField.getInt(item))
                }
            }
        }
    } catch (t: Throwable) {
        PatcherLog.info(t) { "YTMusic: setVideoQuality hook skipped" }
    }
}
