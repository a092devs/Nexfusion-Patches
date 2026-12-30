package io.github.a092devs.nexfusion.morphe.music.interaction.crossfade

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import app.morphe.extension.music.patches.CrossfadePatch
import app.morphe.extension.music.settings.preference.CrossfadeCurvePreference
import app.morphe.extension.shared.Logger
import io.github.a092devs.nexfusion.PatchExecutor
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.compat.XC_MethodHook
import io.github.a092devs.nexfusion.compat.XposedHelpers
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.music.misc.settings.PreferenceScreen
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.ListPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.NonInteractivePreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.PreferenceScreenPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.SwitchPreference
import io.github.a092devs.nexfusion.morphe.shared.misc.settings.preference.screenInfoPreferenceCategory
import io.github.a092devs.nexfusion.patch
import org.luckypray.dexkit.query.enums.StringMatchType
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.lang.reflect.Proxy
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.CopyOnWriteArraySet

private val sabrCloseMethods = io.github.a092devs.nexfusion.morphe.findMethodListDirect {
    findClass {
        matcher {
            superClass("com.google.android.libraries.youtube.media.interfaces.PlaybackControllerCallbacks")
        }
    }.flatMap { cls ->
        cls.findMethod {
            matcher {
                name = "close"
                returnType = "void"
                paramCount = 0
            }
        }
    }
}

private val playerParamBuilderMethod = io.github.a092devs.nexfusion.morphe.findMethodDirect {
    findMethod {
        matcher {
            paramCount(min = 13)
        }
    }.firstOrNull {
        val p = it.paramTypeNames
        p.size >= 13 &&
            p[0] == "java.lang.String" &&
            (p[1] == "byte[]" || p[1] == "[B") &&
            p[2] == "java.lang.String" &&
            p[3] == "java.lang.String" &&
            p[4] == "int" &&
            it.returnTypeName !in setOf(
                "void", "boolean", "byte", "short", "char", "int", "long", "float", "double",
            )
    } ?: error("Crossfade: PlayerParameterBuilder not found")
}

private const val EXO_PLAYER_TYPE = "androidx.media3.exoplayer.ExoPlayer"
private const val TIME_BAR_CLASS = "com.google.android.apps.youtube.music.player.ui.controls.MusicPlaybackControlsTimeBar"
private const val MUSIC_ACTIVITY_CLASS = "com.google.android.apps.youtube.music.activities.MusicActivity"

private val stopVideoMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "void"
            usingStrings(listOf("MedialibPlayer.stopVideo()"), StringMatchType.StartsWith)
        }
    }.first()
}

private val playNextInQueueMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "void"
            usingStrings("gapless.seek.next", "playNextInQueue.")
        }
    }.first()
}

private val pauseVideoMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "void"
            paramTypes("int")
            usingStrings(listOf("MedialibPlayer.pauseVideo()"), StringMatchType.StartsWith)
        }
    }.first()
}

private val playVideoMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "void"
            usingStrings("playVideo", "MedialibPlayer.playVideo()")
        }
    }.first()
}

private val exoPlayerImplSeekToMethod = findMethodDirect {
    findMethod {
        matcher {
            declaredClass {
                interfaces { add { className = EXO_PLAYER_TYPE } }
            }
            usingStrings("ExoPlayerImpl", "seekTo ignored because an ad is playing")
        }
    }.first()
}

private val loopStateAdapterMethod = findMethodDirect {
    findMethod {
        matcher {
            returnType = "void"
            paramTypes("java.lang.Object")
            usingStrings(listOf("attempted to update repeat mode but media session was null"), StringMatchType.StartsWith)
        }
    }.first()
}

private val handleDismissWatchEventMethod = findMethodDirect {
    findMethod {
        matcher {
            name = "handleDismissWatchEvent"
            returnType = "void"
            paramCount = 1
        }
    }.first()
}

private val medialibSeekToMethod = findMethodDirect {
    findMethod {
        matcher {
            usingStrings(listOf("MedialibPlayer.seekTo"), StringMatchType.StartsWith)
        }
    }.first()
}

private val mdxPerformClickMethod = findMethodDirect {
    findMethod {
        matcher {
            name = "performClick"
            returnType = "boolean"
            usingStrings("MdxMediaRouteButton")
        }
    }.firstOrNull() ?: findMethod {
        matcher {
            name = "performClick"
            declaredClass {
                className("MdxMediaRouteButton", StringMatchType.Contains)
            }
        }
    }.first()
}

private val loadVideoMethod = findMethodDirect {
    val stopCls = stopVideoMethod(this).declaredClass!!
    stopCls.methods.first { m ->
        m.returnType?.name == "void" &&
            m.usingStrings.any { it.startsWith("MedialibPlayer.loadVideo(") }
    }
}

private val medialibPlayNextMethod = findMethodDirect {
    val stopCls = stopVideoMethod(this).declaredClass!!
    stopCls.methods.first { m ->
        m.returnType?.name == "void" &&
            m.paramCount == 0 &&
            m.usingStrings.any { it.contains("playNextInQueue") }
    }
}

private val playerFactoryMethod = findMethodDirect {
    val coordName = playNextInQueueMethod(this).className
    findMethod {
        matcher {
            returnType = EXO_PLAYER_TYPE
            paramCount = 3
            paramTypes(coordName, null, "int")
        }
    }.first()
}

private val playerSetVolumeDexMethod = findMethodDirect {
    val exoCls = findClass {
        matcher { className = EXO_PLAYER_TYPE }
    }.first()
    val playerIfaceName = exoCls.interfaces.firstOrNull()?.name ?: EXO_PLAYER_TYPE
    val exoImplName = exoPlayerImplSeekToMethod(this).className
    val candidates = findMethod {
        matcher {
            declaredClass = exoImplName
            returnType = "void"
            paramTypes("float")
        }
    }
    val ifaceCandidates = findMethod {
        matcher {
            declaredClass = playerIfaceName
            returnType = "void"
            paramTypes("float")
        }
    }
    val ifaceNames = ifaceCandidates.map { it.name }.toSet()
    val matching = candidates.filter { it.name in ifaceNames }
    matching.firstOrNull { m -> m.name == "setVolume" }
        ?: matching.firstOrNull { m ->
            // setPlaybackSpeed constructs PlaybackParameters; setVolume does not.
            m.invokes.none { inv -> inv.declaredClassName.contains("PlaybackParameters") }
        }
        ?: ifaceCandidates.first()
}

private val exoReleaseImplMethod = findMethodDirect {
    val implCls = findClass {
        matcher {
            interfaces { add { className = EXO_PLAYER_TYPE } }
            usingStrings("ExoPlayerImpl", "seekTo ignored because an ad is playing")
        }
    }.first()
    implCls.methods.firstOrNull { m ->
        m.returnType?.name == "void" && m.paramCount == 0 &&
            (m.name == "release" || m.usingStrings.any { it.contains("Release ") })
    } ?: implCls.methods.first { m ->
        m.returnType?.name == "void" && m.paramCount == 0 &&
            m.invokes.any { it.returnType?.name == "void" && it.paramTypes.map { p -> p.name } == listOf("java.lang.Runnable") }
    }
}

private val exoReleaseMethod = findMethodDirect {
    val implRel = exoReleaseImplMethod(this)
    findMethod {
        matcher {
            declaredClass = EXO_PLAYER_TYPE
            name = implRel.name
            returnType = "void"
            paramCount = 0
        }
    }.firstOrNull() ?: implRel
}

private val exoReleasePostsAnalyticsMethod = findMethodDirect {
    exoReleaseImplMethod(this).invokes.first { m ->
        m.returnType?.name == "void" &&
            m.paramTypes.map { it.name } == listOf("java.lang.Runnable")
    }
}

private object CrossfadeRuntimeBridge {
    private val proxyCache = Collections.synchronizedMap(WeakHashMap<Any, Any>())
    private val proxyToReal = Collections.synchronizedMap(WeakHashMap<Any, Any>())

    fun unwrap(obj: Any?): Any? = if (obj == null) null else proxyToReal[obj] ?: obj

    fun wrap(target: Any?, iface: Class<*>, dispatcher: (Method, Array<out Any?>?) -> Any?): Any? {
        if (target == null) return null
        if (iface.isInstance(target)) return target
        proxyCache[target]?.let { cached ->
            if (iface.isInstance(cached)) return cached
        }
        val proxy = Proxy.newProxyInstance(iface.classLoader, arrayOf(iface)) { _, method, args ->
            if (method.declaringClass == Any::class.java) {
                return@newProxyInstance when (method.name) {
                    "equals" -> target == unwrap(args?.getOrNull(0))
                    "hashCode" -> System.identityHashCode(target)
                    "toString" -> target.toString()
                    else -> null
                }
            }
            dispatcher(method, args)
        }
        proxyCache[target] = proxy
        proxyToReal[proxy] = target
        return proxy
    }
}

private val sharedStateImplMethod = findMethodDirect {
    val coordName = playNextInQueueMethod(this).className
    val factoryData = playerFactoryMethod(this)
    val exoFieldTypes = setOf(EXO_PLAYER_TYPE, factoryData.paramTypes[1].name)
    val candidates = factoryData.usingFields
        .map { it.field }
        .filter { it.declaredClassName == coordName && it.typeName !in exoFieldTypes }
        .map { it.typeName }
        .distinct()
    val targetType = candidates.firstOrNull { tn ->
        val cd = findClass { matcher { className = tn } }.firstOrNull()
        cd != null && !Modifier.isInterface(cd.modifiers) &&
            cd.superClass?.let { Modifier.isAbstract(it.modifiers) } == true
    } ?: candidates.first { tn ->
        val impl = findClass { matcher { interfaces { add { className = tn } } } }.firstOrNull()
        impl != null && impl.superClass?.let { Modifier.isAbstract(it.modifiers) } == true
    }
    val implCls = findClass { matcher { className = targetType } }.firstOrNull()?.let { cd ->
        if (Modifier.isInterface(cd.modifiers)) {
            findClass { matcher { interfaces { add { className = targetType } } } }
                .first { !Modifier.isInterface(it.modifiers) && !Modifier.isAbstract(it.modifiers) }
        } else cd
    }!!
    implCls.methods.first()
}

private val analyticsImplMethod = findMethodDirect {
    val exoImpl = exoPlayerImplSeekToMethod(this).declaredClass!!
    val coordName = playNextInQueueMethod(this).className
    val coordCls = findClass { matcher { className = coordName } }.first()
    val exoFieldTypes = exoImpl.fields.map { it.typeName }.toSet()
    val implCls = coordCls.fields
        .asSequence()
        .filter { f ->
            !Modifier.isStatic(f.modifiers) &&
                f.typeName != EXO_PLAYER_TYPE &&
                f.typeName != "boolean" && f.typeName != "int" && f.typeName != "long" &&
                f.typeName != "float" && f.typeName != "double" &&
                !f.typeName.startsWith("java.") &&
                !f.typeName.startsWith("android.") &&
                !f.typeName.startsWith("androidx.") &&
                f.typeName in exoFieldTypes
        }
        .mapNotNull { f ->
            val cd = findClass { matcher { className = f.typeName } }.firstOrNull() ?: return@mapNotNull null
            if (Modifier.isInterface(cd.modifiers)) {
                findClass { matcher { interfaces { add { className = f.typeName } } } }
                    .firstOrNull { !Modifier.isInterface(it.modifiers) && !Modifier.isAbstract(it.modifiers) }
            } else cd
        }
        .first { cd -> cd.fields.any { it.typeName == EXO_PLAYER_TYPE } || cd.methods.size > 10 }
    implCls.methods.first()
}

private class CrossfadeEnvironment(
    private val classLoader: ClassLoader,
    executor: PatchExecutor,
) {
    private val exoPlayerCls = classLoader.loadClass(EXO_PLAYER_TYPE)
    private val coordinatorCls = with(executor) { ::playNextInQueueMethod.method }.declaringClass
    private val exoImplCls = with(executor) { ::exoPlayerImplSeekToMethod.method }.declaringClass
    private val medialibCls = with(executor) { ::stopVideoMethod.method }.declaringClass
    private val factoryMethod: Method = with(executor) { ::playerFactoryMethod.method }.apply { isAccessible = true }
    private val factoryCls = factoryMethod.declaringClass
    private val sharedStateCls: Class<*> = with(executor) { ::sharedStateImplMethod.member }.declaringClass
    private val analyticsImplCls: Class<*> = with(executor) { ::analyticsImplMethod.member }.declaringClass
    private val loadVideoReflect: Method = with(executor) { ::loadVideoMethod.method }.apply { isAccessible = true }
    private val pauseVideoReflect: Method = with(executor) { ::pauseVideoMethod.method }.apply { isAccessible = true }
    private val playNextReflect: Method = with(executor) { ::medialibPlayNextMethod.method }.apply { isAccessible = true }
    private val releaseMethod: Method = with(executor) { ::exoReleaseMethod.method }.apply { isAccessible = true }

    private val coordinatorAccessCls = CrossfadePatch.PlayerCoordinatorAccess::class.java
    private val exoPlayerAccessCls = CrossfadePatch.ExoPlayerAccess::class.java
    private val sessionAccessCls = CrossfadePatch.SessionAccess::class.java
    private val factoryAccessCls = CrossfadePatch.PlayerFactoryAccess::class.java
    private val sharedStateAccessCls = CrossfadePatch.SharedStateAccess::class.java
    private val sharedCallbackAccessCls = CrossfadePatch.SharedCallbackAccess::class.java
    private val videoSurfaceAccessCls = CrossfadePatch.VideoSurfaceAccess::class.java
    private val medialibAccessCls = CrossfadePatch.MedialibPlayerAccess::class.java
    private val delegateAccessCls = CrossfadePatch.DelegateAccess::class.java

    private val coordinatorExoField: Field = coordinatorCls.declaredFields.first {
        it.type == exoPlayerCls
    }.apply { isAccessible = true }

    private val coordinatorSessionField: Field = coordinatorCls.declaredFields.first { f ->
        !Modifier.isStatic(f.modifiers) &&
            f.type.declaredFields.any { it.type == factoryCls }
    }.apply { isAccessible = true }

    private val sessionFactoryField: Field = coordinatorSessionField.type.declaredFields.first {
        it.type == factoryCls
    }.apply { isAccessible = true }

    private val coordinatorLoadControlField: Field = run {
        val lcType = factoryMethod.parameterTypes[1]
        coordinatorCls.declaredFields.firstOrNull { !Modifier.isStatic(it.modifiers) && lcType.isAssignableFrom(it.type) }
            ?: coordinatorCls.declaredFields.first { !Modifier.isStatic(it.modifiers) && it.type == lcType }
    }.apply { isAccessible = true }

    private val coordinatorSharedStateField: Field
    private val coordinatorAnalyticsField: Field
    private val sharedStateGuardField: Field?
    private val sharedStateTimelineField: Field?
    private val analyticsPlayerField: Field?
    private val analyticsClockField: Field?
    private val exoAnalyticsField: Field?
    private val exoClockField: Field?
    private val analyticsAddListenerMethod: Method?
    private val coordinatorAnalyticsListenerFields: List<Field>
    private val coordinatorAudioOffloadListenerField: Field?
    private val exoAudioOffloadSetField: Field?
    private val exoListenerSetField: Field?
    private val exoListenerSetInnerField: Field?
    private val exoListenerRemoveMethod: Method?
    private val videoSurfaceField: Field?
    private val videoSurfaceExoField: Field?
    private val coordinatorVolumeField: Field?
    private val medialibChainField: Field?

    private val playerInterfaceCls = exoPlayerCls.interfaces.firstOrNull()
    private val getPlaybackStateMethod = findExoMethod("getPlaybackState")
    private val getCurrentPosMethod = findExoMethod("getCurrentPosition")
    private val getDurationMethod = findExoMethod("getDuration")
    private val setVolumeMethod = findExoMethod("setVolume", Float::class.javaPrimitiveType!!)
        ?: runCatching {
            val dm = with(executor) { ::playerSetVolumeDexMethod.method }
            exoPlayerCls.getMethod(dm.name, Float::class.javaPrimitiveType!!).apply { isAccessible = true }
        }.getOrNull()
        ?: playerInterfaceCls?.methods?.firstOrNull {
            it.returnType == Void.TYPE && it.parameterCount == 1 && it.parameterTypes[0] == Float::class.javaPrimitiveType
        }?.apply { isAccessible = true }
    private val setPlayWhenReadyMethod = findExoMethod("setPlayWhenReady", Boolean::class.javaPrimitiveType!!)
        ?: playerInterfaceCls?.methods?.firstOrNull {
            it.returnType == Void.TYPE && it.parameterCount == 1 && it.parameterTypes[0] == Boolean::class.javaPrimitiveType
        }?.apply { isAccessible = true }
    private val setVideoSurfaceMethod = findExoMethod("setVideoSurface", Surface::class.java)
        ?: playerInterfaceCls?.methods?.firstOrNull {
            it.returnType == Void.TYPE && it.parameterCount == 1 && it.parameterTypes[0] == Surface::class.java
        }?.apply { isAccessible = true }
    private val seekToMethod = findExoMethod("seekTo", Long::class.javaPrimitiveType!!)
        ?: playerInterfaceCls?.methods?.firstOrNull {
            it.returnType == Void.TYPE && it.parameterCount == 1 && it.parameterTypes[0] == Long::class.javaPrimitiveType
        }?.apply { isAccessible = true }

    private fun findExoMethod(name: String, vararg params: Class<*>): Method? =
        runCatching { exoPlayerCls.getMethod(name, *params).apply { isAccessible = true } }.getOrNull()

    init {
        coordinatorAnalyticsField = coordinatorCls.declaredFields.first { f ->
            !Modifier.isStatic(f.modifiers) &&
                f.type != Any::class.java &&
                f.type != exoPlayerCls &&
                f.type.isAssignableFrom(analyticsImplCls) &&
                exoImplCls.declaredFields.any { ef -> !Modifier.isStatic(ef.modifiers) && ef.type == f.type }
        }.apply { isAccessible = true }

        coordinatorSharedStateField = coordinatorCls.declaredFields.first { f ->
            !Modifier.isStatic(f.modifiers) &&
                f.type != Any::class.java &&
                f.type != coordinatorSessionField.type &&
                f.type != coordinatorExoField.type &&
                f.type != coordinatorLoadControlField.type &&
                f.type != coordinatorAnalyticsField.type &&
                f.type.isAssignableFrom(sharedStateCls)
        }.apply { isAccessible = true }

        sharedStateGuardField = run {
            var sc: Class<*>? = sharedStateCls.superclass
            var found: Field? = null
            while (sc != null && sc != Any::class.java) {
                if (Modifier.isAbstract(sc.modifiers)) {
                    found = sc.declaredFields.firstOrNull { !Modifier.isStatic(it.modifiers) }
                    if (found != null) break
                }
                sc = sc.superclass
            }
            found?.apply { isAccessible = true }
        }

        val libTypes = setOf(
            Any::class.java, String::class.java, List::class.java, Map::class.java,
            Set::class.java, ArrayList::class.java, HashMap::class.java,
            android.util.SparseArray::class.java, Handler::class.java, Looper::class.java,
            CopyOnWriteArraySet::class.java,
        )
        sharedStateTimelineField = sharedStateCls.declaredFields.firstOrNull { f ->
            !Modifier.isStatic(f.modifiers) && !f.type.isPrimitive && f.type !in libTypes
        }?.apply { isAccessible = true }

        val analyticsType = coordinatorAnalyticsField.type
        val allAnalyticsFields = generateSequence(analyticsImplCls) { it.superclass }
            .takeWhile { it != Any::class.java }
            .flatMap { it.declaredFields.asSequence() }
            .filter { !Modifier.isStatic(it.modifiers) }
            .toList()

        analyticsPlayerField = allAnalyticsFields.firstOrNull { f ->
            f.type != Any::class.java && f.type.isInterface && f.type.isAssignableFrom(exoPlayerCls)
        }?.apply { isAccessible = true }
            ?: allAnalyticsFields.firstOrNull { f ->
                f.type != Any::class.java && f.type.isInterface
            }?.apply { isAccessible = true }

        analyticsClockField = allAnalyticsFields.firstOrNull { f ->
            f != analyticsPlayerField &&
                f.type != Any::class.java &&
                f.type != List::class.java &&
                f.type != coordinatorSessionField.type &&
                (f.type.isInterface || Modifier.isAbstract(f.type.modifiers)) &&
                exoImplCls.declaredFields.any { ef -> !Modifier.isStatic(ef.modifiers) && ef.type == f.type }
        }?.apply { isAccessible = true }
            ?: allAnalyticsFields.firstOrNull { f ->
                f != analyticsPlayerField &&
                    f.type != Any::class.java &&
                    f.type != List::class.java &&
                    f.type != coordinatorSessionField.type &&
                    (f.type.isInterface || Modifier.isAbstract(f.type.modifiers))
            }?.apply { isAccessible = true }

        exoAnalyticsField = exoImplCls.declaredFields.firstOrNull {
            !Modifier.isStatic(it.modifiers) && it.type == analyticsType
        }?.apply { isAccessible = true }

        exoClockField = analyticsClockField?.let { cf ->
            exoImplCls.declaredFields.firstOrNull { !Modifier.isStatic(it.modifiers) && it.type == cf.type }
                ?.apply { isAccessible = true }
        }

        exoAudioOffloadSetField = generateSequence(exoImplCls) { it.superclass }
            .takeWhile { it != Any::class.java }
            .flatMap { it.declaredFields.asSequence() }
            .firstOrNull { it.type == CopyOnWriteArraySet::class.java }
            ?.apply { isAccessible = true }

        val coordFields = coordinatorCls.declaredFields.filter { !Modifier.isStatic(it.modifiers) }
        val offloadAdd = exoImplCls.declaredMethods.firstOrNull { m ->
            !Modifier.isStatic(m.modifiers) &&
                m.returnType == Void.TYPE &&
                m.parameterCount == 1 &&
                coordFields.any { f -> m.parameterTypes[0].isAssignableFrom(f.type) }
        }
        coordinatorAudioOffloadListenerField = offloadAdd?.let { m ->
            coordFields.firstOrNull { f ->
                f.type != exoPlayerCls && f.type != analyticsType && m.parameterTypes[0].isAssignableFrom(f.type)
            }?.apply { isAccessible = true }
        }

        exoListenerSetField = exoImplCls.declaredFields.firstOrNull { f ->
            !Modifier.isStatic(f.modifiers) &&
                !f.type.isPrimitive &&
                f.type != CopyOnWriteArraySet::class.java &&
                f.type.declaredFields.any { !Modifier.isStatic(it.modifiers) && it.type == CopyOnWriteArraySet::class.java } &&
                f.type.declaredMethods.any { m -> !Modifier.isStatic(m.modifiers) && m.returnType == Void.TYPE && m.parameterCount == 1 && m.parameterTypes[0] == Any::class.java }
        }?.apply { isAccessible = true }

        exoListenerSetInnerField = exoListenerSetField?.type?.declaredFields?.firstOrNull {
            !Modifier.isStatic(it.modifiers) && it.type == CopyOnWriteArraySet::class.java
        }?.apply { isAccessible = true }
        exoListenerRemoveMethod = exoListenerSetField?.type?.declaredMethods?.firstOrNull { m ->
            !Modifier.isStatic(m.modifiers) && m.returnType == Void.TYPE && m.parameterCount == 1 && m.parameterTypes[0] == Any::class.java
        }?.apply { isAccessible = true }

        val addListenerM = analyticsType.methods.firstOrNull { m ->
            !Modifier.isStatic(m.modifiers) &&
                m.returnType == Void.TYPE &&
                m.parameterCount == 1 &&
                m.parameterTypes[0].isInterface &&
                m.parameterTypes[0] != Any::class.java &&
                coordFields.any { f ->
                    f.type != exoPlayerCls && f.type != analyticsType && m.parameterTypes[0].isAssignableFrom(f.type)
                }
        }
        analyticsAddListenerMethod = addListenerM?.apply { isAccessible = true }
        coordinatorAnalyticsListenerFields = addListenerM?.let { m ->
            coordFields.filter { f ->
                f.type != exoPlayerCls && f.type != analyticsType && m.parameterTypes[0].isAssignableFrom(f.type)
            }.onEach { it.isAccessible = true }
        }.orEmpty()

        videoSurfaceField = coordinatorCls.declaredFields.firstOrNull { f ->
            !Modifier.isStatic(f.modifiers) &&
                f.type != coordinatorSessionField.type &&
                f.type != coordinatorExoField.type &&
                f.type != coordinatorLoadControlField.type &&
                f.type != coordinatorSharedStateField.type &&
                f.type != coordinatorAnalyticsField.type &&
                !f.type.isInterface &&
                f.type.declaredFields.any { it.type == exoPlayerCls }
        }?.apply { isAccessible = true }
        videoSurfaceExoField = videoSurfaceField?.type?.declaredFields?.firstOrNull { it.type == exoPlayerCls }
            ?.apply { isAccessible = true }

        coordinatorVolumeField = coordinatorCls.declaredFields.firstOrNull { f ->
            !Modifier.isStatic(f.modifiers) && f.type == Float::class.javaPrimitiveType
        }?.apply { isAccessible = true }

        medialibChainField = medialibCls.declaredFields.firstOrNull { f ->
            !Modifier.isStatic(f.modifiers) && !f.type.isPrimitive && f.type != Any::class.java && f.type != String::class.java
        }?.apply { isAccessible = true }
    }

    fun wrapCoordinator(target: Any?): Any? =
        CrossfadeRuntimeBridge.wrap(target, coordinatorAccessCls) { method, args ->
            when (method.name) {
                "patch_getExoPlayer" -> wrapExoPlayer(coordinatorExoField.get(target))
                "patch_setExoPlayer" -> coordinatorExoField.set(target, CrossfadeRuntimeBridge.unwrap(args?.getOrNull(0)))
                "patch_getSession" -> wrapSession(coordinatorSessionField.get(target))
                "patch_getLoadControl" -> coordinatorLoadControlField.get(target)
                "patch_getSharedState" -> wrapSharedState(coordinatorSharedStateField.get(target))
                "patch_getSharedCallback" -> wrapSharedCallback(coordinatorAnalyticsField.get(target))
                "patch_getVideoSurface" -> wrapVideoSurface(videoSurfaceField?.get(target))
                "patch_getVolume" -> coordinatorVolumeField?.getFloat(target) ?: 1f
                "patch_getCoordinatorListener" -> coordinatorAudioOffloadListenerField?.get(target)
                "patch_setPlayerWithBindings" -> {
                    val realPlayer = CrossfadeRuntimeBridge.unwrap(args?.getOrNull(0))
                    val addMethod = analyticsAddListenerMethod
                    if (realPlayer != null && exoAnalyticsField != null && coordinatorAnalyticsListenerFields.isNotEmpty() && addMethod != null) {
                        val ac = exoAnalyticsField.get(realPlayer)
                        if (ac != null) {
                            for (listenerField in coordinatorAnalyticsListenerFields) {
                                val listener = listenerField.get(target) ?: continue
                                runCatching { addMethod.invoke(ac, listener) }
                            }
                        }
                    }
                    coordinatorExoField.set(target, realPlayer)
                    null
                }
                else -> null
            }
        }

    fun wrapExoPlayer(target: Any?): Any? =
        CrossfadeRuntimeBridge.wrap(target, exoPlayerAccessCls) { method, args ->
            when (method.name) {
                "patch_getPlaybackState" -> getPlaybackStateMethod?.invoke(target) ?: 1
                "patch_getCurrentPosition" -> getCurrentPosMethod?.invoke(target) ?: 0L
                "patch_getDuration" -> getDurationMethod?.invoke(target) ?: 0L
                "patch_setVolume" -> setVolumeMethod?.invoke(target, args?.get(0) as Float)
                "patch_setPlayWhenReady" -> setPlayWhenReadyMethod?.invoke(target, args?.get(0) as Boolean)
                "patch_setVideoSurface" -> setVideoSurfaceMethod?.invoke(target, args?.get(0))
                "patch_seekTo" -> seekToMethod?.invoke(target, args?.get(0) as Long)
                "patch_release" -> releaseMethod.invoke(target)
                "patch_getListenerSet" -> {
                    val ls = exoListenerSetField?.get(target)
                    if (ls != null && exoListenerSetInnerField != null) exoListenerSetInnerField.get(ls) else null
                }
                "patch_setDltCallback" -> exoClockField?.set(target, CrossfadeRuntimeBridge.unwrap(args?.getOrNull(0)))
                "patch_addDirectListener" -> {
                    @Suppress("UNCHECKED_CAST")
                    (exoAudioOffloadSetField?.get(target) as? CopyOnWriteArraySet<Any?>)?.add(args?.getOrNull(0))
                }
                "patch_removeDirectListener" -> {
                    @Suppress("UNCHECKED_CAST")
                    (exoAudioOffloadSetField?.get(target) as? CopyOnWriteArraySet<Any?>)?.remove(args?.getOrNull(0))
                }
                "patch_detachCwhFromEventDispatch" -> {
                    val ls = exoListenerSetField?.get(target)
                    val ac = exoAnalyticsField?.get(target)
                    if (ls != null && ac != null && exoListenerRemoveMethod != null) {
                        exoListenerRemoveMethod.invoke(ls, ac)
                    }
                }
                else -> null
            }
        }

    private fun wrapSession(target: Any?): Any? =
        CrossfadeRuntimeBridge.wrap(target, sessionAccessCls) { method, _ ->
            when (method.name) {
                "patch_getFactory" -> wrapFactory(sessionFactoryField.get(target))
                else -> null
            }
        }

    private fun wrapFactory(target: Any?): Any? =
        CrossfadeRuntimeBridge.wrap(target, factoryAccessCls) { method, args ->
            when (method.name) {
                "patch_createPlayer" -> {
                    val coord = CrossfadeRuntimeBridge.unwrap(args?.getOrNull(0))
                    val lc = args?.getOrNull(1)
                    val flags = (args?.getOrNull(2) as? Int) ?: 0
                    val guard = sharedStateGuardField
                    if (coord != null && guard != null) {
                        val ss = coordinatorSharedStateField.get(coord)
                        if (ss != null) runCatching { guard.set(ss, null) }
                    }
                    val player = factoryMethod.invoke(target, coord, lc, flags)
                    wrapExoPlayer(player)
                }
                else -> null
            }
        }

    private fun wrapSharedState(target: Any?): Any? =
        CrossfadeRuntimeBridge.wrap(target, sharedStateAccessCls) { method, args ->
            when (method.name) {
                "patch_getTimeline" -> sharedStateTimelineField?.get(target)
                "patch_setTimeline" -> sharedStateTimelineField?.set(target, CrossfadeRuntimeBridge.unwrap(args?.getOrNull(0)))
                else -> null
            }
        }

    private fun wrapSharedCallback(target: Any?): Any? =
        CrossfadeRuntimeBridge.wrap(target, sharedCallbackAccessCls) { method, args ->
            when (method.name) {
                "patch_getCqb" -> analyticsPlayerField?.get(target)
                "patch_setCqb" -> analyticsPlayerField?.set(target, CrossfadeRuntimeBridge.unwrap(args?.getOrNull(0)))
                "patch_getDlt" -> analyticsClockField?.get(target)
                "patch_setDlt" -> analyticsClockField?.set(target, CrossfadeRuntimeBridge.unwrap(args?.getOrNull(0)))
                else -> null
            }
        }

    private fun wrapVideoSurface(target: Any?): Any? =
        CrossfadeRuntimeBridge.wrap(target, videoSurfaceAccessCls) { method, args ->
            when (method.name) {
                "patch_setPlayerReference" -> videoSurfaceExoField?.set(target, CrossfadeRuntimeBridge.unwrap(args?.getOrNull(0)))
                else -> null
            }
        }

    fun wrapMedialib(target: Any?): Any? =
        CrossfadeRuntimeBridge.wrap(target, medialibAccessCls) { method, args ->
            when (method.name) {
                "patch_getPlayerChain" -> wrapPlayerChainNode(medialibChainField?.get(target))
                "patch_playNextInQueue" -> playNextReflect.invoke(target)
                "patch_loadVideoWith" -> loadVideoReflect.invoke(target, args?.getOrNull(0))
                "patch_pauseVideo" -> pauseVideoReflect.invoke(target, args?.getOrNull(0) as Int)
                else -> null
            }
        }

    private fun wrapPlayerChainNode(target: Any?): Any? {
        if (target == null) return null
        if (coordinatorCls.isInstance(target)) return wrapCoordinator(target)
        val chainType = medialibChainField?.type ?: return target
        val delegateField = generateSequence(target.javaClass as Class<*>?) { it.superclass }
            .takeWhile { it != Any::class.java }
            .flatMap { it.declaredFields.asSequence() }
            .firstOrNull { !Modifier.isStatic(it.modifiers) && it.type == chainType }
            ?.apply { isAccessible = true }
            ?: return target
        return CrossfadeRuntimeBridge.wrap(target, delegateAccessCls) { method, _ ->
            when (method.name) {
                "patch_getDelegate" -> wrapPlayerChainNode(delegateField.get(target))
                else -> null
            }
        }
    }
}

private val sleepTimerStateSetterMethod = findMethodDirect {
    val sleepStateFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
        name = "<clinit>",
        strings = listOf("INACTIVE", "ACTIVE_TIMER", "ACTIVE_END_OF_TRACK"),
    )
    val sleepStateDesc = sleepStateFp.run().declaredClass!!.descriptor
    val sleepGetterFp = io.github.a092devs.nexfusion.morphe.Fingerprint(
        returnType = sleepStateDesc,
        parameters = listOf(),
        filters = listOf(
            io.github.a092devs.nexfusion.morphe.fieldAccess(
                opcode = io.github.a092devs.nexfusion.morphe.Opcode.SGET_OBJECT,
                definingClass = sleepStateDesc,
                type = sleepStateDesc,
            ),
        ),
    )
    io.github.a092devs.nexfusion.morphe.Fingerprint(
        classFingerprint = sleepGetterFp,
        returnType = "V",
        parameters = listOf(sleepStateDesc),
    ).run()
}

private val audioVideoToggleMethod = findMethodDirect {
    io.github.a092devs.nexfusion.morphe.Fingerprint(
        name = "handleToggle",
        returnType = "V",
        strings = listOf("AudioVideoMode"),
    ).run()
}

val Crossfade = patch(
    name = "Crossfade",
    description = "Adds a true dual-player crossfade between consecutive tracks.",
    use = false,
) {
    dependsOn(io.github.a092devs.nexfusion.morphe.music.misc.mediasession.MediaSessionHook)

    PreferenceScreen.PLAYER.addPreferences(
        PreferenceScreenPreference(
            key = "morphe_music_crossfade_screen",
            sorting = PreferenceScreenPreference.Sorting.UNSORTED,
            preferences = setOf(
                SwitchPreference("morphe_music_crossfade_enabled"),
                ListPreference("morphe_music_crossfade_curve"),
                NonInteractivePreference(
                    key = "morphe_music_crossfade_curve_preview",
                    summaryKey = null,
                    tag = CrossfadeCurvePreference::class.java,
                ),
                ListPreference("morphe_music_crossfade_duration"),
                SwitchPreference("morphe_music_crossfade_on_skip", summary = true),
                SwitchPreference("morphe_music_crossfade_on_auto_advance", summary = true),
                SwitchPreference("morphe_music_crossfade_session_control", summary = true),
                SwitchPreference("morphe_music_crossfade_on_seek", summary = true),
                ListPreference("morphe_music_crossfade_seek_duration"),
                SwitchPreference("morphe_music_crossfade_pause_fade", summary = true),
                SwitchPreference("morphe_music_crossfade_resume_fade", summary = true),
                ListPreference("morphe_music_crossfade_pause_fade_duration"),
                screenInfoPreferenceCategory(
                    key = "morphe_music_crossfade_about",
                    preferences = setOf(
                        NonInteractivePreference("morphe_music_crossfade_about_how"),
                        NonInteractivePreference("morphe_music_crossfade_about_quirks"),
                        NonInteractivePreference("morphe_music_crossfade_about_unsupported"),
                    ),
                ),
            ),
        ),
    )

    runCatching {
        val env = CrossfadeEnvironment(classLoader, this)

        ::stopVideoMethod.hookMethod {
            before { param ->
                val wrapped = env.wrapMedialib(param.thisObject) ?: return@before
                val reason = param.args[0] as? Int ?: 0
                if (CrossfadePatch.onBeforeStopVideo(wrapped, reason)) {
                    param.result = null
                }
            }
        }

        ::handleDismissWatchEventMethod.hookMethod {
            before { CrossfadePatch.onQueueDismissed() }
        }

        ::medialibSeekToMethod.hookMethod {
            before { param ->
                val wrapped = env.wrapMedialib(param.thisObject) ?: return@before
                val pos = param.args[0] as? Long ?: 0L
                CrossfadePatch.onBeforeSeekTo(wrapped, pos)
            }
        }

        runCatching {
            val timeBarSuper = classLoader.loadClass(TIME_BAR_CLASS).superclass
            XposedHelpers.findAndHookMethod(
                timeBarSuper,
                "onTouchEvent",
                MotionEvent::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val v = param.thisObject as? View ?: return
                        val ev = param.args[0] as? MotionEvent ?: return
                        CrossfadePatch.onTimeBarTouch(v, ev)
                    }
                },
            )
        }

        runCatching {
            ::mdxPerformClickMethod.hookMethod {
                before { param ->
                    val v = param.thisObject as? View ?: return@before
                    if (CrossfadePatch.onCastButtonClick(v)) {
                        param.result = true
                    }
                }
            }
        }

        ::playNextInQueueMethod.hookMethod {
            before { param ->
                val wrapped = env.wrapCoordinator(param.thisObject) ?: return@before
                if (CrossfadePatch.onBeforePlayNext(wrapped)) {
                    param.result = null
                }
            }
        }

        ::pauseVideoMethod.hookMethod {
            before { param ->
                val wrapped = env.wrapMedialib(param.thisObject) ?: return@before
                val reason = param.args[0] as? Int ?: 0
                if (CrossfadePatch.onBeforePauseVideo(wrapped, reason)) {
                    param.result = null
                }
            }
        }

        ::playVideoMethod.hookMethod {
            before { param ->
                val wrapped = env.wrapMedialib(param.thisObject) ?: return@before
                CrossfadePatch.onPlayVideo(wrapped)
            }
        }

        ::loadVideoMethod.hookMethod {
            before { param ->
                val wrapped = env.wrapMedialib(param.thisObject) ?: return@before
                CrossfadePatch.onBeforeLoadVideo(wrapped, param.args[0])
            }
        }

        ::loopStateAdapterMethod.hookMethod {
            before { param ->
                CrossfadePatch.onLoopStateChanged(param.args[0])
            }
        }

        listOf("onStart", "onStop", "onDestroy").forEach { lifecycleName ->
            runCatching {
                XposedHelpers.findAndHookMethod(
                    MUSIC_ACTIVITY_CLASS,
                    classLoader,
                    lifecycleName,
                    object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            when (lifecycleName) {
                                "onStart" -> CrossfadePatch.onActivityStart()
                                "onStop" -> CrossfadePatch.onActivityStop()
                                "onDestroy" -> CrossfadePatch.onActivityDestroy()
                            }
                        }
                    },
                )
            }
        }

        runCatching {
            val inExoRelease = ThreadLocal.withInitial { false }
            ::exoReleaseImplMethod.hookMethod {
                before { inExoRelease.set(true) }
                after { inExoRelease.set(false) }
            }
            ::exoReleasePostsAnalyticsMethod.hookMethod {
                before { param ->
                    if (inExoRelease.get() != true) return@before
                    val runnable = param.args.getOrNull(0) as? Runnable ?: return@before
                    param.args[0] = CrossfadePatch.filterAnalyticsRelease(runnable)
                }
            }
        }

        // SABR playback close hook & player request videoId hook.
        runCatching {
            ::sabrCloseMethods.dexMethodList.forEach { closeMethod ->
                closeMethod.hookMethod {
                    before { param ->
                        if (CrossfadePatch.onBeforeClosePlayback(param.thisObject)) {
                            param.result = null
                        }
                    }
                }
            }
        }

        runCatching {
            ::playerParamBuilderMethod.hookMethod {
                before { param ->
                    val videoId = param.args.getOrNull(0) as? String ?: return@before
                    CrossfadePatch.onPlayerRequest(videoId)
                }
            }
        }

        try {
            ::sleepTimerStateSetterMethod.hookMethod {
                before { param ->
                    CrossfadePatch.onSleepTimerStateChanged(param.args.getOrNull(0))
                }
            }
        } catch (t: Throwable) {
            PatcherLog.info(t) { "Crossfade: SleepTimerStateSetter hook skipped" }
        }

        try {
            ::audioVideoToggleMethod.method.declaringClass.declaredConstructors.maxByOrNull { it.parameterCount }?.let { ctor ->
                io.github.a092devs.nexfusion.compat.XposedBridge.hookMethod(
                    ctor,
                    object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            CrossfadePatch.onNbaCreated(param.thisObject)
                        }
                    },
                )
            }
        } catch (t: Throwable) {
            PatcherLog.info(t) { "Crossfade: onNbaCreated hook skipped" }
        }

    }.onFailure { t ->
        PatcherLog.error(t) { "Crossfade: hook installation failed" }
    }
}
