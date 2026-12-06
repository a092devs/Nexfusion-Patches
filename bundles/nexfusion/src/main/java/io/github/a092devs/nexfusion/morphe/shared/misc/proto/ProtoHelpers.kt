package io.github.a092devs.nexfusion.morphe.shared.misc.proto

import com.google.protobuf.MessageLite
import java.lang.reflect.Modifier
import java.lang.reflect.Proxy

internal fun asBundleMessageLite(obj: Any?): MessageLite? {
    if (obj == null) return null
    if (obj is MessageLite) return obj
    val bytes = runCatching {
        obj.javaClass.getMethod("toByteArray").invoke(obj) as? ByteArray
    }.getOrNull() ?: return null
    return Proxy.newProxyInstance(
        MessageLite::class.java.classLoader,
        arrayOf(MessageLite::class.java),
    ) { _, method, _ ->
        if (method.name == "toByteArray") bytes else null
    } as MessageLite
}

internal fun parseWithHostRegistry(
    classLoader: ClassLoader,
    hostProtoClass: Class<*>,
    bytes: ByteArray,
): Any? {
    val regClass = runCatching {
        classLoader.loadClass("com.google.protobuf.ExtensionRegistryLite")
    }.getOrNull() ?: return null
    val reg = runCatching {
        regClass.getMethod("getGeneratedRegistry").invoke(null)
    }.getOrNull() ?: return null

    // 1) Try getParserForType().parseFrom(byte[], ExtensionRegistryLite)
    runCatching {
        val defaultInstance = hostProtoClass.declaredFields.firstOrNull {
            Modifier.isStatic(it.modifiers) && it.type == hostProtoClass
        }?.apply { isAccessible = true }?.get(null)
        val parser = hostProtoClass.getMethod("getParserForType").invoke(defaultInstance)
        if (parser != null) {
            return parser.javaClass.getMethod("parseFrom", ByteArray::class.java, regClass)
                .invoke(parser, bytes, reg)
        }
    }

    // 2) R8-safe fallback: walk superclasses to GeneratedMessageLite and find static parse(gml, byte[], reg) -> gml
    return runCatching {
        val defaultInstance = hostProtoClass.declaredFields.firstOrNull {
            Modifier.isStatic(it.modifiers) && it.type == hostProtoClass
        }?.apply { isAccessible = true }?.get(null) ?: return@runCatching null
        var gmlClass: Class<*>? = hostProtoClass.superclass
        while (gmlClass != null && gmlClass != Any::class.java) {
            val parseMethod = gmlClass.declaredMethods.firstOrNull { m ->
                Modifier.isStatic(m.modifiers) &&
                    m.returnType == gmlClass &&
                    m.parameterTypes.size == 3 &&
                    m.parameterTypes[0] == gmlClass &&
                    m.parameterTypes[1] == ByteArray::class.java &&
                    m.parameterTypes[2] == regClass
            }?.apply { isAccessible = true }
            if (parseMethod != null) {
                return@runCatching parseMethod.invoke(null, defaultInstance, bytes, reg)
            }
            gmlClass = gmlClass.superclass
        }
        null
    }.getOrNull()
}
