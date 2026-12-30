package io.github.a092devs.nexfusion.morphe.music.interaction.playlisttracktap

import app.morphe.extension.music.patches.PlaylistTrackTapPatch as ExtPlaylistTrackTap
import app.morphe.extension.shared.Logger
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.StringComparisonType
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.music.misc.settings.SettingsHook
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import java.lang.reflect.Modifier

internal object CommandResolverFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "Ljava/util/Map;"),
    filters = listOf(
        methodCall(
            definingClass = "Ljava/util/concurrent/Executor;",
            name = "execute",
        ),
        string("Unknown command not resolved", StringComparisonType.CONTAINS),
    ),
)

internal object WatchEndpointCommandBuilderFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "L",
    parameters = listOf(
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "I",
        "F",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Z",
    ),
    filters = listOf(
        fieldAccess(opcode = Opcode.SGET_OBJECT),
        methodCall(name = "createBuilder", opcode = Opcode.INVOKE_VIRTUAL),
        fieldAccess(opcode = Opcode.IPUT_OBJECT, type = "Ljava/lang/String;"),
        fieldAccess(opcode = Opcode.IPUT_OBJECT, type = "Ljava/lang/String;"),
        fieldAccess(opcode = Opcode.IPUT_BOOLEAN),
        fieldAccess(opcode = Opcode.IPUT, type = "I"),
        fieldAccess(opcode = Opcode.IPUT, type = "I"),
        fieldAccess(opcode = Opcode.SGET_OBJECT),
        fieldAccess(opcode = Opcode.SGET_OBJECT),
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, returnType = "V", parameters = listOf("L", "Ljava/lang/Object;")),
    ),
)

internal object QueueAddEndpointCommandFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("L", "Ljava/util/Map;"),
    filters = listOf(
        fieldAccess(opcode = Opcode.SGET_OBJECT),
    ),
    strings = listOf("Move performed instead of add while casting."),
)

private val watchEndpointDefaultInstanceField = findFieldDirect {
    WatchEndpointCommandBuilderFingerprint.instructionMatches[0].instruction.fieldRef!!
}

private val playlistIdField = findFieldDirect {
    WatchEndpointCommandBuilderFingerprint.instructionMatches[3].instruction.fieldRef!!
}

private val presenceBitsField = findFieldDirect {
    WatchEndpointCommandBuilderFingerprint.instructionMatches[5].instruction.fieldRef!!
}

private val playlistIndexField = findFieldDirect {
    WatchEndpointCommandBuilderFingerprint.instructionMatches[6].instruction.fieldRef!!
}

private val commandDefaultInstanceField = findFieldDirect {
    WatchEndpointCommandBuilderFingerprint.instructionMatches[7].instruction.fieldRef!!
}

private val watchEndpointExtensionField = findFieldDirect {
    WatchEndpointCommandBuilderFingerprint.instructionMatches[8].instruction.fieldRef!!
}

private val setExtensionMethod = findMethodDirect {
    WatchEndpointCommandBuilderFingerprint.instructionMatches[9].instruction.methodRef!!
}

private val queueAddEndpointExtensionField = findFieldDirect {
    QueueAddEndpointCommandFingerprint.instructionMatches.first().instruction.fieldRef!!
}

val PlaylistTrackTap = patch(
    name = "Playlist track tap action",
    description = "Adds an option to play only the tapped track of a playlist or album, " +
        "or to add it to the queue, instead of replacing the queue with the whole playlist.",
    use = false,
) {
    dependsOn(SettingsHook)

    PreferenceScreen.PLAYER.addPreferences(
        ListPreference("morphe_music_playlist_track_tap_action"),
    )

    runCatching {
        val watchEndpointDefault = ::watchEndpointDefaultInstanceField.field.apply { isAccessible = true }.get(null)
        val watchEndpointClass = watchEndpointDefault.javaClass
        val playlistIdF = ::playlistIdField.field.apply { isAccessible = true }
        val presenceBitsF = ::presenceBitsField.field.apply { isAccessible = true }
        val playlistIndexF = ::playlistIndexField.field.apply { isAccessible = true }

        val commandDefault = ::commandDefaultInstanceField.field.apply { isAccessible = true }.get(null)
        val commandClass = commandDefault.javaClass
        val watchExt = ::watchEndpointExtensionField.field.apply { isAccessible = true }.get(null)
        val setExt = ::setExtensionMethod.method.apply { isAccessible = true }
        val extendableBuilderClass = setExt.declaringClass
        val extParamType = setExt.parameterTypes[0]
        val getExt = extendableBuilderClass.declaredMethods.firstOrNull {
            it.returnType == Any::class.java &&
                it.parameterTypes.size == 1 &&
                it.parameterTypes[0] == extParamType
        }?.apply { isAccessible = true } ?: error("Missing getExtension on ${extendableBuilderClass.name}")

        val queueAddExt = ::queueAddEndpointExtensionField.field.apply { isAccessible = true }.get(null)
        val queueAddClass = ::queueAddEndpointExtensionField.field.declaringClass
        val queueAddDefault = queueAddClass.declaredFields.firstOrNull {
            Modifier.isStatic(it.modifiers) && it.type == queueAddClass
        }?.apply { isAccessible = true }?.get(null)

        val messageClass = generateSequence<Class<*>>(commandClass) { it.superclass }
            .firstOrNull { cls -> cls.declaredMethods.any { it.name == "toBuilder" && it.parameterCount == 0 } }
            ?: commandClass.superclass!!
        val toBuilderMethod = messageClass.getMethod("toBuilder")
        val createBuilderMethod = messageClass.getMethod("createBuilder")
        val toByteArrayMethod = messageClass.getMethod("toByteArray")
        val builderClass = toBuilderMethod.returnType
        val copyOnWriteMethod = builderClass.getMethod("copyOnWrite")
        val buildMethod = builderClass.getMethod("build")
        val instanceField = builderClass.getField("instance")
        val parseFromMethod = queueAddDefault?.let {
            messageClass.getMethod("parseFrom", messageClass, ByteArray::class.java)
        }

        CommandResolverFingerprint.hookMethod {
            before { param ->
                val rawCommand = param.args.firstOrNull() ?: return@before
                if (!commandClass.isInstance(rawCommand)) return@before
                val wrapper = object : ExtPlaylistTrackTap.Command {
                    override fun patch_getWatchEndpoint(): Any? {
                        val b = toBuilderMethod.invoke(rawCommand)
                        val ep = getExt.invoke(b, watchExt)
                        return if (ep === watchEndpointDefault) null else ep
                    }

                    override fun patch_serializeWatchEndpoint(watchEndpoint: Any): ByteArray {
                        return toByteArrayMethod.invoke(watchEndpoint) as ByteArray
                    }

                    override fun patch_createSingleTrackCommand(watchEndpoint: Any): Any {
                        val epBuilder = toBuilderMethod.invoke(watchEndpoint)
                        copyOnWriteMethod.invoke(epBuilder)
                        val epInstance = instanceField.get(epBuilder)
                        if (watchEndpointClass.isInstance(epInstance)) {
                            playlistIdF.set(epInstance, "")
                            playlistIndexF.setInt(epInstance, 0)
                            val bits = presenceBitsF.getInt(epInstance)
                            presenceBitsF.setInt(epInstance, bits and -7)
                        }
                        val newEp = buildMethod.invoke(epBuilder)

                        val cmdBuilder = toBuilderMethod.invoke(rawCommand)
                        setExt.invoke(cmdBuilder, watchExt, newEp)
                        return buildMethod.invoke(cmdBuilder)
                    }

                    override fun patch_createQueueAddCommand(queueAddEndpoint: ByteArray): Any {
                        val parsed = parseFromMethod?.invoke(null, queueAddDefault, queueAddEndpoint)
                            ?: return rawCommand
                        val cmdBuilder = createBuilderMethod.invoke(commandDefault)
                        setExt.invoke(cmdBuilder, queueAddExt, parsed)
                        return buildMethod.invoke(cmdBuilder)
                    }

                    override fun patch_createReplacementTrackCommand(watchEndpoint: ByteArray): Any {
                        val parsed = parseFromMethod?.invoke(null, watchEndpointDefault, watchEndpoint)
                            ?: return rawCommand
                        val cmdBuilder = createBuilderMethod.invoke(commandDefault)
                        setExt.invoke(cmdBuilder, watchExt, parsed)
                        return buildMethod.invoke(cmdBuilder)
                    }
                }
                val overridden = ExtPlaylistTrackTap.overrideCommand(wrapper)
                if (commandClass.isInstance(overridden)) {
                    param.args[0] = overridden
                }
            }
        }
    }.onFailure {
        Logger.printInfo { "PlaylistTrackTap: CommandResolver hook failed" + ": " + it.message }
    }
}
