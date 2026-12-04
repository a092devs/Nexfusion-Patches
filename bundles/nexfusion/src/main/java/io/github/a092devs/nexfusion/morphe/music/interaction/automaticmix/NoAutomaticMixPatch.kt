package io.github.a092devs.nexfusion.morphe.music.interaction.automaticmix

import app.morphe.extension.music.patches.NoAutomaticMixPatch
import com.google.protobuf.MessageLite
import io.github.a092devs.nexfusion.createProxy
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.patch
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier

private val playbackStartDescriptorToStringMethod = findMethodDirect {
    findMethod {
        matcher {
            name = "toString"
            returnType = "java.lang.String"
            usingStrings("PlaybackStartDescriptor:")
        }
    }.first()
}

private val playbackStartVideoIdMethod = findMethodDirect {
    val psToString = playbackStartDescriptorToStringMethod(this)
    psToString.invokes
        .filter { it.declaredClassName == psToString.className && it.paramCount == 0 && it.returnType?.name == "java.lang.String" }
        .distinctBy { it.name }[0]
}

private val playbackStartPlaylistIdMethod = findMethodDirect {
    val psToString = playbackStartDescriptorToStringMethod(this)
    psToString.invokes
        .filter { it.declaredClassName == psToString.className && it.paramCount == 0 && it.returnType?.name == "java.lang.String" }
        .distinctBy { it.name }[1]
}

private val queueLoadMethod = findMethodDirect {
    val cls = findClass {
        matcher {
            methods {
                add {
                    name = "<clinit>"
                    usingStrings("com/google/android/apps/youtube/music/player/queue/MusicPlaybackQueue")
                }
            }
        }
    }.first()
    cls.methods.first { m ->
        !Modifier.isStatic(m.modifiers) &&
            Modifier.isPublic(m.modifiers) &&
            m.returnType?.name == "void" &&
            m.paramCount == 3 &&
            m.invokes.any { it.className == "java.util.List" && it.name == "isEmpty" } &&
            m.invokes.any { it.className == "java.lang.Math" && it.name == "max" }
    }
}

private val queueWatchReplyMethod = findMethodDirect {
    val loadData = queueLoadMethod(this)
    val cls = loadData.declaredClass!!
    val loadName = loadData.name
    cls.methods.first { m ->
        !Modifier.isStatic(m.modifiers) &&
            Modifier.isPublic(m.modifiers) &&
            m.returnType?.name == "void" &&
            m.paramCount == 2 &&
            m.invokes.any { it.declaredClassName == cls.name && it.name == loadName }
    }
}

private val watchReplyEventConstructorMethod = findMethodDirect {
    val startType = playbackStartDescriptorToStringMethod(this).className
    val replyType = queueWatchReplyMethod(this).paramTypes[0].name
    findMethod {
        matcher {
            name = "<init>"
            paramTypes(startType, replyType)
        }
    }.first()
}

private val queueRestoreMethod = findMethodDirect {
    val cls = queueLoadMethod(this).declaredClass!!
    cls.methods.first { m ->
        !Modifier.isStatic(m.modifiers) &&
            m.paramTypes.map { it.name }.take(3) == listOf("java.util.List", "java.util.List", "int") &&
            m.paramCount == 4
    }
}

val NoAutomaticMix = patch(
    name = "No automatic mix",
    description = "Adds an option to play a single song without filling the queue with a mix. " +
        "The mix becomes autoplay songs instead, so the autoplay setting decides whether it plays.",
) {
    PreferenceScreen.PLAYER.addPreferences(
        SwitchPreference("morphe_music_no_automatic_mix", summary = true),
    )

    runCatching {
        val videoIdMethod: Method = ::playbackStartVideoIdMethod.method.apply { isAccessible = true }
        val playlistIdMethod: Method = ::playbackStartPlaylistIdMethod.method.apply { isAccessible = true }

        fun wrapPlaybackStart(target: Any): NoAutomaticMixPatch.PlaybackStart =
            target.createProxy { impl ->
                object : NoAutomaticMixPatch.PlaybackStart {
                    override fun patch_getVideoId(): String = videoIdMethod.invoke(impl.get()) as? String ?: ""
                    override fun patch_getPlaylistId(): String = playlistIdMethod.invoke(impl.get()) as? String ?: ""
                }
            }

        val loadMethod = ::queueLoadMethod.method
        val queueCls = loadMethod.declaringClass
        val parsedSongsCls = loadMethod.parameterTypes[1]

        val songsField: Field = parsedSongsCls.declaredFields.first {
            !Modifier.isStatic(it.modifiers) && List::class.java.isAssignableFrom(it.type)
        }.apply { isAccessible = true }
        val currentIndexField: Field = parsedSongsCls.declaredFields.first {
            !Modifier.isStatic(it.modifiers) && it.type == Int::class.javaPrimitiveType
        }.apply { isAccessible = true }

        val getLaneSizeM = queueCls.declaredMethods.first {
            !Modifier.isStatic(it.modifiers) && it.returnType == Int::class.javaPrimitiveType &&
                it.parameterTypes.contentEquals(arrayOf(Int::class.javaPrimitiveType))
        }.apply { isAccessible = true }
        val removeFromLaneM = queueCls.declaredMethods.first {
            !Modifier.isStatic(it.modifiers) && it.returnType == Void.TYPE &&
                it.parameterTypes.contentEquals(arrayOf(Int::class.javaPrimitiveType, Int::class.javaPrimitiveType, Int::class.javaPrimitiveType))
        }.apply { isAccessible = true }
        val addToLaneM = queueCls.declaredMethods.first {
            !Modifier.isStatic(it.modifiers) && it.returnType == Void.TYPE && it.parameterCount == 3 &&
                it.parameterTypes[0] == Int::class.javaPrimitiveType &&
                it.parameterTypes[1] == Int::class.javaPrimitiveType &&
                Collection::class.java.isAssignableFrom(it.parameterTypes[2])
        }.apply { isAccessible = true }

        val autoplayHasMixField = queueCls.declaredFields.first {
            !Modifier.isStatic(it.modifiers) && it.type == Boolean::class.javaPrimitiveType
        }.apply { isAccessible = true }

        val endlessObservableField = queueCls.declaredFields.firstOrNull { f ->
            !Modifier.isStatic(f.modifiers) && !f.type.isPrimitive &&
                f.type.methods.any { m ->
                    !Modifier.isStatic(m.modifiers) && m.returnType == Void.TYPE &&
                        m.parameterTypes.contentEquals(arrayOf(Any::class.java))
                } &&
                f.type.name.contains("Subject", ignoreCase = true)
        }?.apply { isAccessible = true }
        val endlessSetMethod = endlessObservableField?.type?.methods?.firstOrNull {
            !Modifier.isStatic(it.modifiers) && it.returnType == Void.TYPE &&
                it.parameterTypes.contentEquals(arrayOf(Any::class.java))
        }?.apply { isAccessible = true }

        fun wrapParsedSongs(target: Any): NoAutomaticMixPatch.ParsedSongs =
            target.createProxy { impl ->
                object : NoAutomaticMixPatch.ParsedSongs {
                    @Suppress("UNCHECKED_CAST")
                    override fun patch_getSongs(): MutableList<Any> = songsField.get(impl.get()) as MutableList<Any>
                    override fun patch_getCurrentIndex(): Int = currentIndexField.getInt(impl.get())
                }
            }

        fun wrapQueue(target: Any): NoAutomaticMixPatch.Queue =
            target.createProxy { impl ->
                object : NoAutomaticMixPatch.Queue {
                    override fun patch_getLaneSize(lane: Int): Int = getLaneSizeM.invoke(impl.get(), lane) as Int
                    override fun patch_removeFromLane(lane: Int, start: Int, count: Int) {
                        removeFromLaneM.invoke(impl.get(), lane, start, count)
                    }
                    override fun patch_addToLane(lane: Int, index: Int, songs: MutableCollection<*>?) {
                        addToLaneM.invoke(impl.get(), lane, index, songs)
                    }
                    override fun patch_setAutoplayLaneHasMix(hasMix: Boolean) {
                        autoplayHasMixField.setBoolean(impl.get(), hasMix)
                    }
                    override fun patch_setEndless(endless: Boolean) {
                        val obs = endlessObservableField?.get(impl.get()) ?: return
                        endlessSetMethod?.invoke(obs, java.lang.Boolean.valueOf(endless))
                    }
                }
            }

        ::watchReplyEventConstructorMethod.hookMethod {
            before { param ->
                val ps = param.args.getOrNull(0) ?: return@before
                val reply = param.args.getOrNull(1) ?: return@before
                NoAutomaticMixPatch.onWatchReply(wrapPlaybackStart(ps), reply)
            }
        }

        ::queueWatchReplyMethod.hookMethod {
            before { param ->
                NoAutomaticMixPatch.onWatchReplyLoading(param.args.getOrNull(0))
            }
        }

        ::queueLoadMethod.hookMethod {
            before { param ->
                val reply = param.args.getOrNull(0) as? MessageLite ?: return@before
                val parsed = param.args.getOrNull(1) ?: return@before
                NoAutomaticMixPatch.moveMixToAutoplay(wrapQueue(param.thisObject), reply, wrapParsedSongs(parsed))
            }
            after { param ->
                NoAutomaticMixPatch.onWatchReplyLoaded(wrapQueue(param.thisObject))
            }
        }
    }
}
