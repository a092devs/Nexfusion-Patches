package io.github.a092devs.nexfusion.morphe.youtube.misc.litho.rendernext

import app.morphe.extension.youtube.patches.ForceRenderNextPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.methodCall
import io.github.a092devs.nexfusion.morphe.setExtensionIsPatchIncluded
import io.github.a092devs.nexfusion.morphe.youtube.insertLiteralOverride
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.VersionCheck
import io.github.a092devs.nexfusion.morphe.youtube.misc.playservice.is_21_50_or_greater
import io.github.a092devs.nexfusion.patch

private object RenderNextEnablementCheckFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf("[B", "I", "I", "Z"),
)

private object RenderNextEnablementCheckResultFingerprint : Fingerprint(
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_STATIC, parameters = listOf("[B", "I", "I", "Z")),
        methodCall(opcode = Opcode.INVOKE_STATIC, returnType = "Z", location = MatchAfterWithin(2)),
    )
)

val ForceRenderNext = patch(
    description = "Adds an option to draw the layout components with RenderNext instead of Litho."
) {
    dependsOn(VersionCheck)
    if (!is_21_50_or_greater) return@patch

    setExtensionIsPatchIncluded(ForceRenderNextPatch::class.java)

    insertLiteralOverride(45649743L, ForceRenderNextPatch::forceRenderNextUi)
    insertLiteralOverride(45649742L, ForceRenderNextPatch::forceRenderNextUi)
    insertLiteralOverride(45900114L, ForceRenderNextPatch::disableRenderTextEngineFlag)

    runCatching {
        RenderNextEnablementCheckFingerprint.hookMethod {
            after { param ->
                val result = param.result as? Boolean ?: return@after
                param.result = ForceRenderNextPatch.forceRenderNextElement(result)
            }
        }
    }.onFailure { PatcherLog.info(it) { "ForceRenderNext: enablement hook skipped" } }
}
