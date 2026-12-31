package io.github.a092devs.nexfusion.morphe.music.layout.subscriptions

import app.morphe.extension.music.patches.subscriptions.SubscriptionsFeedPatch
import app.morphe.extension.music.shared.BrowseClient
import app.morphe.extension.shared.Logger
import com.google.common.util.concurrent.ListenableFuture
import com.google.protobuf.MessageLite
import io.github.a092devs.nexfusion.compat.XC_MethodReplacement
import io.github.a092devs.nexfusion.compat.XposedBridge
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.literal
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.asBundleMessageLite
import io.github.a092devs.nexfusion.morphe.shared.misc.proto.parseWithHostRegistry
import io.github.a092devs.nexfusion.patch
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

private object BrowseRequestCallsFingerprint : Fingerprint(
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_VIRTUAL, parameters = emptyList(), returnType = "L"),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
        string("FEplaylist_filter_search", location = MatchAfterImmediately()),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = listOf("Ljava/lang/String;"),
            returnType = "V",
            location = MatchAfterImmediately(),
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = emptyList(),
            returnType = "V",
            location = MatchAfterImmediately(),
        ),
        methodCall(
            opcode = Opcode.INVOKE_VIRTUAL,
            parameters = listOf("L", "Ljava/util/concurrent/Executor;"),
            returnType = "Lcom/google/common/util/concurrent/ListenableFuture;",
        ),
    ),
)

private val browseResponseTabsMethod = findMethodDirect {
    findMethod {
        matcher {
            paramCount = 0
            usingNumbers(58_173_949L)
        }
    }.first { !it.isConstructor && it.returnTypeName != "void" }
}

private val createRequestMethod = findMethodDirect {
    BrowseRequestCallsFingerprint.instructionMatches[0].instruction.methodRef!!
}
private val setBrowseIdMethod = findMethodDirect {
    BrowseRequestCallsFingerprint.instructionMatches[3].instruction.methodRef!!
}
private val initializeTrackingMethod = findMethodDirect {
    BrowseRequestCallsFingerprint.instructionMatches[4].instruction.methodRef!!
}
private val sendRequestMethod = findMethodDirect {
    BrowseRequestCallsFingerprint.instructionMatches.last().instruction.methodRef!!
}

private val browseRequestFieldsFp = findMethodDirect {
    val reqDescriptor = createRequestMethod().returnType!!.descriptor
    Fingerprint(
        definingClass = reqDescriptor,
        returnType = "Ljava/lang/String;",
        parameters = emptyList(),
        filters = listOf(
            string("browseId"),
            fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Ljava/lang/String;", location = MatchAfterWithin(2)),
            string("continuation"),
            fieldAccess(opcode = Opcode.IGET_OBJECT, type = "Ljava/lang/String;", location = MatchAfterWithin(2)),
        ),
    ).also { it.matchAll() }.let { fp ->
        browseIdFieldCache = fp.instructionMatches[1].instruction.fieldRef!!
        continuationFieldCache = fp.instructionMatches.last().instruction.fieldRef!!
        fp()
    }
}

@Volatile
private var browseIdFieldCache: org.luckypray.dexkit.result.FieldData? = null
@Volatile
private var continuationFieldCache: org.luckypray.dexkit.result.FieldData? = null

private val browseIdField = findFieldDirect {
    browseRequestFieldsFp()
    browseIdFieldCache!!
}
private val continuationField = findFieldDirect {
    browseRequestFieldsFp()
    continuationFieldCache!!
}

private val continuationRequestMethod = findMethodDirect {
    val clientName = createRequestMethod().declaredClassName
    val candidates = findMethod {
        matcher {
            declaredClass = clientName
            returnType = "void"
            paramCount = 3
        }
    }
    val reqMethod = candidates.firstOrNull { m ->
        val insns = m.instructions
        val castIdx = insns.indexOfFirst { it.opcode == Opcode.CHECK_CAST.opCode }
        castIdx >= 0 && insns.drop(castIdx + 1).any { it.opcode == Opcode.NEW_INSTANCE.opCode }
    } ?: candidates.first()

    val readerName = reqMethod.paramTypeNames[1]
    continuationRowsMethodCache = findMethod {
        matcher {
            declaredClass = readerName
            returnType = "void"
            paramTypes("java.lang.Object")
        }
    }.first()

    val reqInsns = reqMethod.instructions
    val castIdx = reqInsns.indexOfFirst { it.opcode == Opcode.CHECK_CAST.opCode }
    val cbClassName = reqInsns.drop(castIdx + 1)
        .first { it.opcode == Opcode.NEW_INSTANCE.opCode }
        .classRef!!.name
    continuationCallbackMethodCache = findMethod {
        matcher {
            declaredClass = cbClassName
            returnType = "void"
            paramTypes("java.lang.Object")
        }
    }.first { m ->
        m.instructions.any { it.opcode == Opcode.INVOKE_INTERFACE.opCode }
    }.instructions
        .first { it.opcode == Opcode.INVOKE_INTERFACE.opCode }
        .methodRef!!
    reqMethod
}

@Volatile
private var continuationRowsMethodCache: org.luckypray.dexkit.result.MethodData? = null
@Volatile
private var continuationCallbackMethodCache: org.luckypray.dexkit.result.MethodData? = null

private val continuationRowsMethod = findMethodDirect {
    continuationRequestMethod()
    continuationRowsMethodCache!!
}
private val continuationCallbackMethod = findMethodDirect {
    continuationRequestMethod()
    continuationCallbackMethodCache!!
}

val SubscriptionsFeed = patch(
    description = "Adds a page with the new videos and releases of the subscribed artists.",
) {
    runCatching {
        val createReq = ::createRequestMethod.method.apply { isAccessible = true }
        val setBrowseId = ::setBrowseIdMethod.method.apply { isAccessible = true }
        val initTracking = ::initializeTrackingMethod.method.apply { isAccessible = true }
        val sendReq = ::sendRequestMethod.method.apply { isAccessible = true }
        val browseField = ::browseIdField.field.apply { isAccessible = true }
        val contField = ::continuationField.field.apply { isAccessible = true }

        val hostMsgLiteClass = classLoader.loadClass("com.google.protobuf.MessageLite")
        val responseClass = ::browseResponseTabsMethod.method.declaringClass
        val responseMsgField = responseClass.declaredFields.first {
            hostMsgLiteClass.isAssignableFrom(it.type)
        }.apply { isAccessible = true }
        val messageClass = responseMsgField.type
        val responseCtor = responseClass.getDeclaredConstructor(messageClass).apply { isAccessible = true }

        val rawResponseMap = Collections.synchronizedMap(WeakHashMap<BrowseClient.Response, Any>())
        fun wrapResponse(raw: Any): BrowseClient.Response {
            val wrapper = BrowseClient.Response { asBundleMessageLite(responseMsgField.get(raw))!! }
            rawResponseMap[wrapper] = raw
            return wrapper
        }

        fun wrapFutureToResponse(rawFuture: Any): ListenableFuture<BrowseClient.Response> {
            val addListenerM = rawFuture.javaClass.getMethod("addListener", Runnable::class.java, Executor::class.java)
            val cancelM = rawFuture.javaClass.getMethod("cancel", Boolean::class.javaPrimitiveType)
            val isCancelledM = rawFuture.javaClass.getMethod("isCancelled")
            val isDoneM = rawFuture.javaClass.getMethod("isDone")
            val getM = rawFuture.javaClass.getMethod("get")
            val getTimeoutM = rawFuture.javaClass.getMethod("get", Long::class.javaPrimitiveType, TimeUnit::class.java)
            return object : ListenableFuture<BrowseClient.Response> {
                override fun addListener(listener: Runnable, executor: Executor) { addListenerM.invoke(rawFuture, listener, executor) }
                override fun cancel(mayInterruptIfRunning: Boolean) = cancelM.invoke(rawFuture, mayInterruptIfRunning) as Boolean
                override fun isCancelled() = isCancelledM.invoke(rawFuture) as Boolean
                override fun isDone() = isDoneM.invoke(rawFuture) as Boolean
                override fun get(): BrowseClient.Response = wrapResponse(getM.invoke(rawFuture)!!)
                override fun get(timeout: Long, unit: TimeUnit): BrowseClient.Response = wrapResponse(getTimeoutM.invoke(rawFuture, timeout, unit)!!)
            }
        }

        fun wrapFutureToRaw(respFuture: ListenableFuture<BrowseClient.Response>): Any =
            Proxy.newProxyInstance(classLoader, arrayOf(sendReq.returnType)) { proxy, method, args ->
                when (method.name) {
                    "addListener" -> respFuture.addListener(args!![0] as Runnable, args[1] as Executor)
                    "equals" -> proxy === args!![0]
                    "hashCode" -> System.identityHashCode(proxy)
                    "get" -> {
                        val r = try {
                            if (args == null || args.isEmpty()) respFuture.get()
                            else respFuture.get(args[0] as Long, args[1] as TimeUnit)
                        } catch (e: InvocationTargetException) {
                            throw e.targetException
                        }
                        rawResponseMap[r] ?: r
                    }
                    else -> try {
                        method.invoke(respFuture, *args.orEmpty())
                    } catch (e: InvocationTargetException) {
                        throw e.targetException
                    }
                }
            }

        val clientProxies = Collections.synchronizedMap(WeakHashMap<Any, BrowseClient>())
        fun wrapClient(rawClient: Any): BrowseClient =
            clientProxies.getOrPut(rawClient) {
                object : BrowseClient {
                    override fun patch_requestBrowse(browseId: String, executor: Executor): ListenableFuture<BrowseClient.Response> {
                        val req = createReq.invoke(rawClient)
                        setBrowseId.invoke(req, browseId)
                        initTracking.invoke(req)
                        return wrapFutureToResponse(XposedBridge.invokeOriginalMethod(sendReq, rawClient, arrayOf(req, executor))!!)
                    }

                    override fun patch_requestBrowseContinuation(continuation: String, executor: Executor): ListenableFuture<BrowseClient.Response> {
                        val req = createReq.invoke(rawClient)
                        contField.set(req, continuation)
                        initTracking.invoke(req)
                        return wrapFutureToResponse(XposedBridge.invokeOriginalMethod(sendReq, rawClient, arrayOf(req, executor))!!)
                    }
                }
            }

        val createRespMethod = SubscriptionsFeedPatch::class.java.getDeclaredMethod("createResponse", ByteArray::class.java)
        XposedBridge.hookMethod(
            createRespMethod,
            object : XC_MethodReplacement() {
                override fun replaceHookedMethod(param: MethodHookParam): Any {
                    val bytes = param.args[0] as ByteArray
                    val msg = parseWithHostRegistry(classLoader, messageClass, bytes)
                        ?: error("Failed to parse BrowseResponse message")
                    val raw = responseCtor.newInstance(msg)
                    return wrapResponse(raw)
                }
            },
        )

        runCatching {
            val contReqMethod = ::continuationRequestMethod.method.apply { isAccessible = true }
            val readRows = ::continuationRowsMethod.method.apply { isAccessible = true }
            val cbMethod = ::continuationCallbackMethod.method.apply { isAccessible = true }

            val deliverRowsMethod = SubscriptionsFeedPatch::class.java.getDeclaredMethod(
                "deliverRows",
                Any::class.java,
                Any::class.java,
                BrowseClient.Response::class.java,
            )
            XposedBridge.hookMethod(
                deliverRowsMethod,
                object : XC_MethodReplacement() {
                    override fun replaceHookedMethod(param: MethodHookParam): Any? {
                        val rowsReader = param.args[0]
                        val callback = param.args[1]
                        val response = param.args[2] as BrowseClient.Response
                        val raw = rawResponseMap[response] ?: return null
                        readRows.invoke(rowsReader, raw)
                        cbMethod.invoke(callback, raw)
                        return null
                    }
                },
            )

            contReqMethod.hookMethod {
                before { param ->
                    val receiver = param.thisObject ?: return@before
                    val req = param.args.getOrNull(0) ?: return@before
                    val continuation = contField.get(req) as? String
                    val rowsReader = param.args.getOrNull(1) ?: return@before
                    val callback = param.args.getOrNull(2) ?: return@before
                    if (SubscriptionsFeedPatch.loadRows(wrapClient(receiver), continuation, rowsReader, callback)) {
                        param.result = null
                    }
                }
            }
        }.onFailure {
            Logger.printDebug { "SubscriptionsFeed: continuation hook skipped: ${it.message}" }
        }

        val inIntercept = ThreadLocal.withInitial { false }
        sendReq.hookMethod {
            before { param ->
                if (inIntercept.get() == true) return@before
                val receiver = param.thisObject ?: return@before
                val req = param.args.getOrNull(0) ?: return@before
                val browseId = browseField.get(req) as? String
                inIntercept.set(true)
                try {
                    val future = SubscriptionsFeedPatch.getPage(wrapClient(receiver), browseId)
                    if (future != null) {
                        param.result = wrapFutureToRaw(future)
                    }
                } finally {
                    inIntercept.set(false)
                }
            }
        }
    }.onFailure {
        Logger.printException({ "SubscriptionsFeed: hook failed" }, it)
    }
}
