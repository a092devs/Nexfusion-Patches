package io.github.a092devs.nexfusion.morphe.youtube.misc.request

import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.patch

internal object BuildRequestFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Lorg/chromium/net/UrlRequest",
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            name = "newUrlRequestBuilder",
            parameters = listOf(
                "Ljava/lang/String;",
                $$"Lorg/chromium/net/UrlRequest$Callback;",
                "Ljava/util/concurrent/Executor;"
            )
        ),
        methodCall(
            smali = "Lorg/chromium/net/UploadDataProviders;->create([B)Lorg/chromium/net/UploadDataProvider;",
            location = MatchAfterWithin(6)
        ),
        methodCall(
            opcode = Opcode.INVOKE_INTERFACE,
            smali = "Ljava/util/Map;->entrySet()Ljava/util/Set;",
            location = MatchAfterWithin(10)
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            name = "ordinal"
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            name = "setPriority"
        )
    )
)

private val requestHooks = mutableListOf<(url: String, headers: Map<String, String>) -> Unit>()
private val headerTransformHooks = mutableListOf<(url: String, headers: Map<String, String>) -> Map<String, String>?>()
private val requestBodyHooks = mutableListOf<(url: String, headers: Map<String, String>, body: ByteArray?) -> Unit>()

internal fun addBuildRequestHook(hook: (url: String, headers: Map<String, String>) -> Unit) {
    requestHooks += hook
}

internal fun addBuildRequestHeaderTransformHook(hook: (url: String, headers: Map<String, String>) -> Map<String, String>?) {
    headerTransformHooks += hook
}

internal fun addBuildRequestBodyHook(hook: (url: String, headers: Map<String, String>, body: ByteArray?) -> Unit) {
    requestBodyHooks += hook
}

/* unused */
val buildRequestPatch = patch(
    description = "Provides shared Cronet request builder hooks.",
) {
    BuildRequestFingerprint.hookMethod {
        before { param ->
            if (requestHooks.isEmpty() && headerTransformHooks.isEmpty() && requestBodyHooks.isEmpty()) return@before
            val url = param.args.firstOrNull { it is String } as? String ?: return@before
            val headersIndex = param.args.indexOfFirst { it is Map<*, *> }
            if (headersIndex < 0) return@before
            @Suppress("UNCHECKED_CAST")
            var headers = param.args[headersIndex] as? Map<String, String> ?: return@before
            requestHooks.forEach { it(url, headers) }
            if (headerTransformHooks.isNotEmpty()) {
                for (transform in headerTransformHooks) {
                    val updated = transform(url, headers)
                    if (updated != null && updated !== headers) {
                        headers = updated
                        param.args[headersIndex] = updated
                    }
                }
            }
            if (requestBodyHooks.isNotEmpty()) {
                val body = param.args.firstOrNull { it is ByteArray } as? ByteArray
                requestBodyHooks.forEach { it(url, headers, body) }
            }
        }
    }
}
