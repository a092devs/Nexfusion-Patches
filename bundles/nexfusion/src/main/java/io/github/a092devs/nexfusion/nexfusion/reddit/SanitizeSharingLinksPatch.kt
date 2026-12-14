package io.github.a092devs.nexfusion.nexfusion.reddit

import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.newInstance
import io.github.a092devs.nexfusion.patch

private const val SHORT_URL_ERROR_CLASS =
    "Lcom/reddit/sharing/data/source/remote/RemoteGqlSharingDataSource\$ShortUrlError;"

internal object GetShortUrlFingerprint : Fingerprint(
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/String;", "Lkotlin/coroutines/jvm/internal/ContinuationImpl;"),
    filters = listOf(
        newInstance("Lcom/reddit/sharing/data/source/remote/RemoteGqlSharingDataSource\$getShortUrl\$1;"),
        fieldAccess(
            opcode = Opcode.SGET_OBJECT,
            definingClass = SHORT_URL_ERROR_CLASS,
            name = "UNKNOWN_ERROR",
        ),
        methodCall(
            opcode = Opcode.INVOKE_DIRECT,
            name = "<init>",
            location = MatchAfterImmediately(),
        ),
    ),
)

private val unknownErrorField = findFieldDirect {
    GetShortUrlFingerprint.instructionMatches[1].instruction.fieldRef!!
}

// Ported from MorpheApp/morphe-patches (GPL-3.0).
val SanitizeSharingLinks = patch(
    name = "Sanitize Reddit sharing links",
    description = "Removes tracking query parameters from shared links.",
    use = false,
) {
    runCatching {
        ShareLinkFormatterFingerprint.hookMethod {
            before { param ->
                val url = app.morphe.extension.reddit.patches.SanitizeSharingLinksPatch
                    .changeShareDomain(param.args[0] as? String)
                param.args[0] = url
                if (app.morphe.extension.reddit.patches.SanitizeSharingLinksPatch.stripQueryParameters()) {
                    param.result = url
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "NexFusion: Reddit share-link formatter anchor not found" }
    }

    runCatching {
        val unknownError = ::unknownErrorField.field.apply { isAccessible = true }.get(null)
        val errorCtor = unknownError.javaClass.enclosingClass?.declaredClasses?.firstNotNullOfOrNull { cls ->
            cls.declaredConstructors.singleOrNull {
                it.parameterCount == 1 && it.parameterTypes[0] == unknownError.javaClass
            }
        }?.apply { isAccessible = true }
        if (errorCtor != null) {
            GetShortUrlFingerprint.hookMethod {
                before { param ->
                    if (app.morphe.extension.reddit.patches.SanitizeSharingLinksPatch.disableShortLinks()) {
                        param.result = errorCtor.newInstance(unknownError)
                    }
                }
            }
        }
    }.onFailure {
        PatcherLog.info(it) { "NexFusion: Reddit GetShortUrl anchor not found" }
    }
}
