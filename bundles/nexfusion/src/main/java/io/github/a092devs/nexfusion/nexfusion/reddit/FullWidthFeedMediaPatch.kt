package io.github.a092devs.nexfusion.nexfusion.reddit

import app.morphe.extension.reddit.patches.FullWidthFeedMediaPatch
import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.hookMethod
import io.github.a092devs.nexfusion.morphe.Fingerprint
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchAfterWithin
import io.github.a092devs.nexfusion.morphe.InstructionLocation.MatchFirst
import io.github.a092devs.nexfusion.morphe.Opcode
import io.github.a092devs.nexfusion.morphe.fieldAccess
import io.github.a092devs.nexfusion.morphe.findMethodListDirect
import io.github.a092devs.nexfusion.morphe.string
import io.github.a092devs.nexfusion.patch

private object FeedPostStyleToStringFingerprint : Fingerprint(
    name = "toString",
    returnType = "Ljava/lang/String;",
    filters = listOf(
        string(", mediaInsetEnabled="),
        fieldAccess(
            opcode = Opcode.IGET_BOOLEAN,
            definingClass = "this",
            type = "Z",
            location = MatchAfterWithin(3),
        ),
    ),
)

private val MediaInsetGetters = findMethodListDirect {
    val styleClass = FeedPostStyleToStringFingerprint().declaredClass!!
    val field = FeedPostStyleToStringFingerprint.instructionMatches.last().instruction.fieldRef!!
    val getterName = Fingerprint(
        definingClass = "L${styleClass.name.replace('.', '/')};",
        returnType = "Z",
        parameters = listOf(),
        filters = listOf(
            fieldAccess(
                reference = field,
                opcode = Opcode.IGET_BOOLEAN,
                location = MatchFirst(),
            ),
        ),
    )().name
    val superName = styleClass.superClass?.name ?: return@findMethodListDirect emptyList()
    findMethod {
        matcher {
            name(getterName)
            returnType("Z")
            paramCount(0)
        }
    }.filter { m -> m.declaredClass?.superClass?.name == superName }
}

val FullWidthFeedMedia = patch(
    name = "Full width feed media",
    description = "Adds an option to show feed images and videos edge to edge.",
    use = false,
) {
    dependsOn(RedditSettings)

    runCatching {
        ::MediaInsetGetters.dexMethodList.forEach { method ->
            method.hookMethod {
                after { param ->
                    val enabled = param.result as? Boolean ?: return@after
                    param.result = FullWidthFeedMediaPatch.isFeedMediaInsetEnabled(enabled)
                }
            }
        }
    }.onFailure { PatcherLog.info(it) { "Reddit FullWidthFeedMedia: mediaInsetEnabled skipped" } }
}
