package io.github.a092devs.nexfusion.morphe.youtube.interaction.onthego

import app.morphe.extension.youtube.patches.onthego.OnTheGoFilter
import app.morphe.extension.youtube.patches.onthego.OnTheGoPatch
import com.google.protobuf.MessageLite
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.newInstance
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.hookElement
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.youtube.misc.commandrouter.CommandRouterExecuteCommandFingerprint
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_05_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_49_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.patch

private object OnTheGoSkipToNextActionFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
    strings = listOf("com.google.android.youtube.SKIP_TO_NEXT"),
)

private val onTheGoStateClass = findMethodDirect {
    val skipToNextClass = OnTheGoSkipToNextActionFingerprint.run().declaredClass!!
    val superCls = skipToNextClass.superClass!!.descriptor
    val ctor = Fingerprint(
        definingClass = superCls,
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
        name = "<init>",
    ).run()
    val stateDesc = ctor.paramTypes.first().descriptor
    Fingerprint(
        definingClass = stateDesc,
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
        name = "<init>",
        filters = listOf(
            methodCall(smali = "Ljava/lang/Object;-><init>()V"),
            newInstance("Ljava/util/concurrent/atomic/AtomicBoolean;"),
        ),
    ).run()
}

private val onTheGoStateSetter = findMethodDirect {
    val stateDesc = onTheGoStateClass(this).declaredClass!!.descriptor
    Fingerprint(
        definingClass = stateDesc,
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "V",
        parameters = listOf("Z"),
        filters = listOf(
            methodCall(smali = "Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V"),
            methodCall(
                smali = "Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;",
                location = MatchAfterWithin(4),
            ),
        ),
    ).run()
}

private val onTheGoStateGetter = findMethodDirect {
    val stateDesc = onTheGoStateClass(this).declaredClass!!.descriptor
    if (is_21_49_or_greater) {
        Fingerprint(
            definingClass = stateDesc,
            accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
            returnType = "Z",
            parameters = listOf(),
            filters = listOf(
                methodCall(smali = "Ljava/util/concurrent/atomic/AtomicBoolean;->get()Z"),
                fieldAccess(opcode = Opcode.IGET_BOOLEAN, location = MatchAfterWithin(5)),
            ),
        ).run()
    } else {
        Fingerprint(
            definingClass = stateDesc,
            accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
            returnType = "Z",
            parameters = listOf(),
            filters = listOf(
                methodCall(smali = "Ljava/util/concurrent/atomic/AtomicBoolean;->get()Z"),
            ),
        ).run()
    }
}

private object SeekLengthConstructorFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    returnType = "V",
    parameters = listOf("L", "Lj$/util/Optional;"),
    filters = listOf(
        literal(10),
        methodCall(name = "ofSeconds", location = MatchAfterWithin(1)),
        methodCall(
            smali = "Lj$/util/Optional;->orElse(Ljava/lang/Object;)Ljava/lang/Object;",
            location = MatchAfterWithin(2),
        ),
        fieldAccess(
            opcode = Opcode.IPUT_OBJECT,
            definingClass = "this",
            location = MatchAfterWithin(3),
        ),
    ),
)

private val seekLengthField = findFieldDirect {
    SeekLengthConstructorFingerprint.instructionMatches.last().instruction.fieldRef!!
}

private val seekLengthToMillisMethod = findMethodDirect {
    val durationClass = SeekLengthConstructorFingerprint.instructionMatches[1].instruction.methodRef!!.className
    findMethod {
        matcher {
            declaredClass(durationClass)
            name("toMillis")
            returnType("long")
            paramCount(0)
        }
    }.single()
}

val onTheGoPatch = patch(
    name = "On-the-go player",
    description = "Adds an option to open a panel with large playback controls from the On-the-go item of the video player menu.",
    use = false,
) {
    dependsOn(VersionCheck)

    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_on_the_go", summary = true),
    )

    hookElement(OnTheGoPatch::onElementLoaded)
    addLithoFilter(OnTheGoFilter())
    io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded(OnTheGoPatch::class.java)

    try {
        CommandRouterExecuteCommandFingerprint.hookMethod {
            before { param ->
                val cmd = param.args.getOrNull(0) as? MessageLite ?: return@before
                if (OnTheGoPatch.onCommand(cmd)) {
                    param.result = null
                }
            }
        }
    } catch (t: Throwable) {
        PatcherLog.info(t) { "OnTheGo: CommandRouter hook skipped" }
    }

    if (is_21_05_or_greater) {
        try {
            val setter = ::onTheGoStateSetter.method.apply { isAccessible = true }
            val getter = ::onTheGoStateGetter.method.apply { isAccessible = true }

            ::onTheGoStateClass.hookMethod {
                after { param ->
                    val stateObj = param.thisObject ?: return@after
                    OnTheGoPatch.setOnTheGoState(object : OnTheGoPatch.OnTheGoState {
                        override fun patch_setOnTheGoActive(active: Boolean) {
                            setter.invoke(stateObj, active)
                        }

                        override fun patch_isOnTheGoActive(): Boolean {
                            return getter.invoke(stateObj) as? Boolean ?: false
                        }
                    })
                }
            }
        } catch (t: Throwable) {
            PatcherLog.info(t) { "OnTheGo: OnTheGoState hook skipped" }
        }

        try {
            val field = ::seekLengthField.field.apply { isAccessible = true }
            val toMillis = ::seekLengthToMillisMethod.method.apply { isAccessible = true }

            SeekLengthConstructorFingerprint.hookMethod {
                after { param ->
                    val obj = param.thisObject ?: return@after
                    OnTheGoPatch.setSeekLength(object : OnTheGoPatch.SeekLength {
                        override fun patch_getSeekLengthMilliseconds(): Long {
                            val duration = field.get(obj) ?: return 10_000L
                            return (toMillis.invoke(duration) as? Long) ?: 10_000L
                        }
                    })
                }
            }
        } catch (t: Throwable) {
            PatcherLog.info(t) { "OnTheGo: SeekLength hook skipped" }
        }
    }
}
