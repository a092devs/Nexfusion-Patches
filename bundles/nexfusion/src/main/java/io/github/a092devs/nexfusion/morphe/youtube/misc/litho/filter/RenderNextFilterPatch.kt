package io.github.a092devs.nexfusion.morphe.youtube.misc.litho.filter

import app.morphe.extension.shared.patches.components.RenderNextFilterPatch
import io.github.a092devs.nexfusion.morphe.AccessFlags
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.scopedHook
import org.luckypray.dexkit.wrap.DexMethod

internal object RenderNextEnablementCheckFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    returnType = "Z",
    filters = listOf(
        string("Failed to read Element proto passed in to RenderNextEnablementCheck: ")
    )
)

internal fun renderNextEnablementCheckCallFingerprint(checkClass: String, checkName: String) = Fingerprint(
    filters = listOf(
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            parameters = listOf("[B", "I", "I", "Z")
        ),
        methodCall(
            opcode = Opcode.INVOKE_STATIC,
            definingClass = checkClass,
            name = checkName,
            returnType = "Z",
            location = MatchAfterWithin(2)
        )
    )
)

internal val renderNextEnablementCallers = findMethodListDirect {
    val check = RenderNextEnablementCheckFingerprint()
    val checkClassDescriptor = "L${check.declaredClassName.replace('.', '/')};"
    renderNextEnablementCheckCallFingerprint(checkClassDescriptor, check.methodName)
        .matchAll()
        .map { it.method }
}

internal val renderNextNewInputMethod = findMethodListDirect {
    val check = RenderNextEnablementCheckFingerprint()
    val checkClassDescriptor = "L${check.declaredClassName.replace('.', '/')};"
    renderNextEnablementCheckCallFingerprint(checkClassDescriptor, check.methodName)
        .matchAll()
        .map { it.instructionMatches.first().instruction.methodRef!! }
        .distinctBy { it.descriptor }
}

internal val RenderNextFilter = patch(
    description = "Draws the elements that a Litho filter hides with Litho instead of RenderNext."
) {
    runCatching {
        val enablementCheck = RenderNextEnablementCheckFingerprint.method

        // 20.26 checks the bytes of the element directly.
        if (enablementCheck.parameterTypes.firstOrNull() == ByteArray::class.java) {
            RenderNextEnablementCheckFingerprint.hookMethod {
                before { param ->
                    param.args[0] = RenderNextFilterPatch.getRenderNextElement(param.args[0] as? ByteArray)
                }
            }
            return@patch
        }

        // Later versions pass a CodedInputStream created from the element bytes.
        val newInputMember = ::renderNextNewInputMethod.dexMethodList.firstOrNull()?.toMember()
            ?: return@patch
        ::renderNextEnablementCallers.dexMethodList.forEach { caller ->
            caller.hookMethod(scopedHook(newInputMember) {
                before { param ->
                    val orig = param.args[0] as? ByteArray ?: return@before
                    val filtered = RenderNextFilterPatch.getRenderNextElement(orig)
                    if (filtered !== orig) {
                        param.args[0] = filtered
                        param.args[1] = 0
                        param.args[2] = filtered.size
                    }
                }
            })
        }
    }
}
