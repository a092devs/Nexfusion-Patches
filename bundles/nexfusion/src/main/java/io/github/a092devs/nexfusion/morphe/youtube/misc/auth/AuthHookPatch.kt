package io.github.a092devs.nexfusion.morphe.youtube.misc.auth

import app.morphe.extension.shared.innertube.utils.AuthUtils
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterImmediately
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchFirst
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findFieldDirect
import io.github.a092devs.nexfusion.morphe.findMethodDirect
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.opcode
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_02_or_greater
import io.github.a092devs.nexfusion.morphe.youtube.misc.request.addBuildRequestHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.request.buildRequestPatch
import io.github.a092devs.nexfusion.patch

private const val GET_PAGE_ID_STRING = ", getPageId="
private const val IS_INCOGNITO_STRING = ", isIncognito="

internal object AccountIdentityToStringFingerprint : Fingerprint(
    name = "toString",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
    strings = listOf(
        GET_PAGE_ID_STRING,
        IS_INCOGNITO_STRING
    )
)

internal val PageIdField = findFieldDirect {
    Fingerprint(
        classFingerprint = AccountIdentityToStringFingerprint,
        name = "toString",
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "Ljava/lang/String;",
        parameters = listOf(),
        filters = listOf(
            string(GET_PAGE_ID_STRING),
            fieldAccess(
                opcode = Opcode.IGET_OBJECT,
                definingClass = "this",
                type = "Ljava/lang/String;",
                location = MatchAfterWithin(6)
            )
        )
    ).instructionMatches.last().instruction.fieldRef!!
}

internal val IncognitoStatusField = findFieldDirect {
    Fingerprint(
        classFingerprint = AccountIdentityToStringFingerprint,
        name = "toString",
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        returnType = "Ljava/lang/String;",
        parameters = listOf(),
        filters = listOf(
            string(IS_INCOGNITO_STRING),
            fieldAccess(
                opcode = Opcode.IGET_BOOLEAN,
                definingClass = "this",
                type = "Z",
                location = MatchAfterWithin(6)
            )
        )
    ).instructionMatches.last().instruction.fieldRef!!
}

internal val PageIdMethod = findMethodDirect {
    Fingerprint(
        classFingerprint = AccountIdentityToStringFingerprint,
        returnType = "Ljava/lang/String;",
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        parameters = listOf(),
        filters = listOf(
            fieldAccess(
                opcode = Opcode.IGET_OBJECT,
                name = PageIdField().name,
                location = MatchFirst()
            ),
            opcode(
                opcode = Opcode.RETURN_OBJECT,
                location = MatchAfterImmediately()
            )
        )
    ).matchAll().first().method
}

internal val IsEmptyPageIdMethod = findMethodDirect {
    Fingerprint(
        classFingerprint = AccountIdentityToStringFingerprint,
        returnType = "Z",
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        parameters = listOf(),
        filters = listOf(
            fieldAccess(
                opcode = Opcode.IGET_OBJECT,
                name = PageIdField().name,
                location = MatchFirst()
            ),
            string(
                string = "",
                location = MatchAfterImmediately()
            ),
            methodCall(
                opcode = Opcode.INVOKE_VIRTUAL,
                smali = "Ljava/lang/String;->equals(Ljava/lang/Object;)Z",
                location = MatchAfterImmediately()
            )
        )
    ).matchAll().first().method
}

internal val IncognitoStatusMethods = findMethodListDirect {
    Fingerprint(
        classFingerprint = AccountIdentityToStringFingerprint,
        returnType = "Z",
        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
        parameters = listOf(),
        filters = listOf(
            fieldAccess(
                opcode = Opcode.IGET_BOOLEAN,
                name = IncognitoStatusField().name,
                location = MatchFirst()
            ),
            opcode(
                opcode = Opcode.RETURN,
                location = MatchAfterImmediately()
            )
        )
    ).matchAll().map { it.method }
}

/* unused */
val authHookPatch = patch(
    description = "Hook to get the parameters required for account authentication.",
) {
    dependsOn(
        buildRequestPatch,
        VersionCheck,
    )

    ::PageIdMethod.hookMethod {
        after {
            AuthUtils.setPageId(it.result as? String)
        }
    }

    if (is_21_02_or_greater) {
        val pageIdField = ::PageIdField.field
        ::IsEmptyPageIdMethod.hookMethod {
            after {
                AuthUtils.setPageId(pageIdField.get(it.thisObject) as? String)
            }
        }
    }

    ::IncognitoStatusMethods.dexMethodList.forEach {
        it.hookMethod {
            after { param ->
                AuthUtils.setIncognitoStatus(param.result as Boolean)
            }
        }
    }

    addBuildRequestHook(AuthUtils::setRequestHeaders)
}
