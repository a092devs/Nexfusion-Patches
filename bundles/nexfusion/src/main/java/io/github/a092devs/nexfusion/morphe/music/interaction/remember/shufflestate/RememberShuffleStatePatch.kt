package io.github.a092devs.nexfusion.morphe.music.interaction.remember.shufflestate

import app.morphe.extension.music.patches.RememberShuffleStatePatch
import app.morphe.extension.shared.Logger
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.music.video.information.MusicVideoInformation
import io.github.a092devs.nexfusion.morphe.music.video.information.musicVideoIdHooks
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import java.lang.ref.WeakReference

internal object ShuffleOnClickFingerprint : Fingerprint(
    name = "onClick",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Landroid/view/View;"),
    filters = listOf(literal(45468L))
)

internal object ShuffleEnumFingerprint : Fingerprint(
    name = "<clinit>",
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        string("SHUFFLE_OFF"),
        string("SHUFFLE_ALL"),
        string("SHUFFLE_DISABLED")
    )
)

internal object ShuffleEnumValuesFingerprint : Fingerprint(
    classFingerprint = ShuffleEnumFingerprint,
    name = "values",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    parameters = listOf()
)

private val replaceQueueContentsParameters = listOf("Ljava/util/List;", "Ljava/util/List;", "I", "L")

internal object ReplaceQueueContentsFingerprint : Fingerprint(
    returnType = "V",
    parameters = replaceQueueContentsParameters,
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this"),
        string("Trying to call replaceQueueContents on a non replaceable queue."),
        methodCall(opcode = Opcode.INVOKE_INTERFACE, parameters = replaceQueueContentsParameters)
    )
)

internal val ReplaceQueueField = findFieldDirect {
    ReplaceQueueContentsFingerprint.instructionMatches.first().instruction.fieldRef!!
}

internal val SetQueueMethod = findMethodDirect {
    val queueField = ReplaceQueueField(this)
    val queueFieldType = "L${queueField.typeName.replace('.', '/')};"
    val queueDefClass = "L${queueField.declaredClassName.replace('.', '/')};"
    Fingerprint(
        definingClass = queueDefClass,
        returnType = "V",
        filters = listOf(
            fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = queueFieldType),
            fieldAccess(opcode = Opcode.IPUT_OBJECT, definingClass = "this", type = queueFieldType)
        )
    )()
}

internal val ClearQueueMethod = findMethodDirect {
    val queueField = ReplaceQueueField(this)
    val queueFieldType = "L${queueField.typeName.replace('.', '/')};"
    val queueDefClass = "L${queueField.declaredClassName.replace('.', '/')};"
    Fingerprint(
        definingClass = queueDefClass,
        returnType = "V",
        parameters = listOf(),
        filters = listOf(
            fieldAccess(opcode = Opcode.IGET_OBJECT, definingClass = "this", type = queueFieldType),
            methodCall(
                definingClass = queueFieldType,
                returnType = "V",
                opcodes = listOf(Opcode.INVOKE_INTERFACE),
                location = MatchAfterImmediately()
            )
        )
    )()
}

val RememberShuffleState = patch(
    name = "Remember shuffle state",
    description = "Adds an option to remember the shuffle state when playing a new track or playlist.",
    use = false,
) {
    dependsOn(
        SettingsHook,
        MusicVideoInformation,
    )

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_remember_shuffle_state")
    )

    try {
        val enumClass = ShuffleEnumValuesFingerprint.method.declaringClass
        val onClickMethod = ShuffleOnClickFingerprint.method
        val stateField = onClickMethod.declaringClass.declaredFields
            .firstOrNull { f ->
                f.type.declaredMethods.any { it.returnType == enumClass && it.parameterCount == 0 }
            }?.apply { isAccessible = true }

        val getStateMethod = stateField?.type?.declaredMethods
            ?.firstOrNull { it.returnType == enumClass && it.parameterCount == 0 }
            ?.apply { isAccessible = true }

        var shuffleControllerRef: WeakReference<Any?>? = null
        val shuffleEnumConstants = enumClass.enumConstants
        val shuffleMethod = stateField?.type?.declaredMethods
            ?.firstOrNull { m ->
                m.returnType == Void.TYPE && m.parameterCount == 0
            }

        ShuffleOnClickFingerprint.hookMethod {
            after { param ->
                val target = stateField?.get(param.thisObject) ?: return@after
                shuffleControllerRef = WeakReference(target)
                val state = getStateMethod?.invoke(target) as? Enum<*>
                if (state != null) {
                    RememberShuffleStatePatch.saveShuffleState(state)
                }
            }
        }

        // Capture shuffle controller on view construction too, before user taps shuffle.
        val queueSizeMethod = stateField?.type?.declaredMethods?.firstOrNull { m ->
            m.parameterCount == 1 && m.parameterTypes[0] == Int::class.javaPrimitiveType &&
                List::class.java.isAssignableFrom(m.returnType)
        }?.apply { isAccessible = true }
        val queueManagerField = stateField?.type?.declaredFields?.firstOrNull { f ->
            f.type.declaredMethods.any { m ->
                m.parameterCount == 1 && m.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    List::class.java.isAssignableFrom(m.returnType)
            }
        }?.apply { isAccessible = true }
        val queueListGetter = queueManagerField?.type?.declaredMethods?.firstOrNull { m ->
            m.parameterCount == 1 && m.parameterTypes[0] == Int::class.javaPrimitiveType &&
                List::class.java.isAssignableFrom(m.returnType)
        }?.apply { isAccessible = true }

        val enumSetter = stateField?.type?.declaredMethods?.firstOrNull { m ->
            m.returnType == Void.TYPE && m.parameterTypes.size == 1 && m.parameterTypes[0] == enumClass
        }?.apply { isAccessible = true }
        val shuffleAll = shuffleEnumConstants?.getOrNull(1)

        fun registerShuffleController(target: Any) {
            shuffleControllerRef = WeakReference(target)
            runCatching {
                RememberShuffleStatePatch.setShuffleController(object : RememberShuffleStatePatch.ShuffleController {
                    override fun patch_getQueueSize(): Int {
                        if (queueManagerField != null && queueListGetter != null) {
                            val qm = queueManagerField.get(target) ?: return 0
                            val list = queueListGetter.invoke(qm, 0) as? Collection<*>
                            return list?.size ?: 0
                        }
                        if (queueSizeMethod != null) {
                            val list = queueSizeMethod.invoke(target, 0) as? Collection<*>
                            return list?.size ?: 0
                        }
                        return 0
                    }

                    override fun patch_shuffleTracks() {
                        if (shuffleAll != null && enumSetter != null) {
                            enumSetter.invoke(target, shuffleAll)
                        } else if (shuffleMethod != null) {
                            shuffleMethod.isAccessible = true
                            shuffleMethod.invoke(target)
                        }
                    }
                })
            }
        }

        onClickMethod.declaringClass.declaredConstructors.forEach { ctor ->
            ctor.hookMethod {
                after { param ->
                    val target = stateField?.get(param.thisObject)
                    if (target != null) {
                        registerShuffleController(target)
                    }
                }
            }
        }

        // Hook RememberShuffleStatePatch.shuffleTracks() to trigger shuffle via the captured controller.
        val shuffleTracksMethod = RememberShuffleStatePatch::class.java.getDeclaredMethod("shuffleTracks")
        io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
            shuffleTracksMethod,
            object : io.github.a092devs.nexfusion.compat.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val controller = shuffleControllerRef?.get() ?: run {
                        param.result = false
                        return
                    }
                    val current = getStateMethod?.invoke(controller) as? Enum<*>
                    if (current != null && current.ordinal == 1) {
                        param.result = true
                        return
                    }
                    val shuffleAll = shuffleEnumConstants?.getOrNull(1)
                    if (shuffleAll != null && enumSetter != null) {
                        enumSetter.invoke(controller, shuffleAll)
                        param.result = true
                    } else if (shuffleMethod != null) {
                        shuffleMethod.isAccessible = true
                        shuffleMethod.invoke(controller)
                        param.result = true
                    } else {
                        param.result = false
                    }
                }
            }
        )
    } catch (t: Throwable) {
        Logger.printInfo { "RememberShuffleState: ShuffleOnClick hook failed" + ": " + t.message }
    }

    runCatching {
        ::SetQueueMethod.hookMethod {
            after { RememberShuffleStatePatch.onQueueReplaced() }
        }
        ReplaceQueueContentsFingerprint.hookMethod {
            before { RememberShuffleStatePatch.onQueueReplaced() }
        }
        ::ClearQueueMethod.hookMethod {
            before { RememberShuffleStatePatch.onQueueCleared() }
        }
    }

    musicVideoIdHooks.add { videoId ->
        RememberShuffleStatePatch.applySavedShuffleState(videoId)
    }
}
